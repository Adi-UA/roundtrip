package com.roundtrip.boomerang;

import com.roundtrip.boomerang.rules.CatchRules;
import com.roundtrip.boomerang.rules.ExpandRules;
import com.roundtrip.boomerang.rules.FlightRules;
import com.roundtrip.boomerang.rules.FlightRules.Phase;
import com.roundtrip.boomerang.rules.FlightRules.State;
import com.roundtrip.boomerang.rules.ImpactRules;
import com.roundtrip.registry.ModEntities;
import com.roundtrip.registry.ModGameRules;
import com.roundtrip.registry.ModItems;
import com.roundtrip.registry.ModSounds;
import com.roundtrip.registry.ModTags;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Thin Minecraft entity representing a boomerang or spinning disc in flight. Delegates trajectory
 * math to {@link FlightRules}, mob hits to {@link ImpactRules}, and inventory return to {@link
 * CatchRules}.
 */
public class BoomerangEntity extends Entity {
  private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK =
      SynchedEntityData.defineId(BoomerangEntity.class, EntityDataSerializers.ITEM_STACK);
  private static final EntityDataAccessor<Boolean> DATA_EXPANDED =
      SynchedEntityData.defineId(BoomerangEntity.class, EntityDataSerializers.BOOLEAN);
  private static final EntityDataAccessor<Integer> DATA_BURST_AGE =
      SynchedEntityData.defineId(BoomerangEntity.class, EntityDataSerializers.INT);
  private static final EntityDataAccessor<Boolean> DATA_CAUGHT =
      SynchedEntityData.defineId(BoomerangEntity.class, EntityDataSerializers.BOOLEAN);

  private static final double LAUNCH_EYE_OFFSET_Y = 0.15;
  private static final double RETURN_HAND_OFFSET_Y = 0.35;
  private static final double SAFETY_TETHER_BLOCKS = 64.0;
  private static final double WINDTHROW_RANGE_PER_LEVEL = 0.20;
  private static final double WINDTHROW_SPEED_PER_LEVEL = 0.12;
  private static final double BLADE_HIT_RADIUS = 0.35;
  private static final double BLADE_VERTICAL_HIT_TOLERANCE = 0.45;
  private static final double MIN_OUTBOUND_SPEED_SQR = 1e-9;
  private static final double WALL_PUSH_OFF = 0.14;
  private static final double BLADE_Y_OFFSET = 0.15;
  private static final double MAX_SAFE_SPEED = 4.0;
  private static final int MAX_WINDTHROW_LEVEL = 10;
  private static final int MAX_RICOCHET_LEVEL = 16;
  private static final int MAX_BOUNCE_SUBSTEPS = 3;
  private static final int CATCH_GLIDE_TICKS = 2;
  private static final int OFFLINE_OWNER_CHECK_INTERVAL = 20;
  private static final int INTERPOLATION_STEPS = 1;
  private static final int MAX_BURST_VFX_TICKS = 28;
  private static final double EXPANDED_RENDER_DISTANCE_SQR = 128.0 * 128.0;

  private static Consumer<BoomerangEntity> clientTickEffect = ignored -> {};

  /**
   * Registers the client-only particle trail callback without coupling common to client classes.
   */
  public static void registerClientTickEffect(final Consumer<BoomerangEntity> effect) {
    clientTickEffect = Objects.requireNonNull(effect, "effect must not be null");
  }

  @Nullable private UUID ownerId;
  @Nullable private LivingEntity cachedOwner;
  private int preferredSlot = CatchRules.NO_PREFERRED_SLOT;
  private boolean returnItem = true;
  private int catchGlideTicksRemaining = -1;
  private int burstHoldTicksRemaining = 0;
  private int offlineLookupCooldown = 0;
  private boolean clippedThroughSolidBlock = false;
  @Nullable private Vec3 clientBurstOrigin;
  @Nullable private State flightState;
  @Nullable private BoomerangStats effectiveStats;
  private final Map<UUID, Integer> lastHitTickByMob = new HashMap<>();
  private Vec3 lerpTarget = Vec3.ZERO;
  private int lerpStepsRemaining = 0;

  public BoomerangEntity(final EntityType<? extends BoomerangEntity> type, final Level level) {
    super(type, level);
    this.noPhysics = true;
  }

  public static BoomerangEntity launch(
      final ServerLevel level,
      final LivingEntity thrower,
      final ItemStack weaponStack,
      final BoomerangStats baseStats,
      final int preferredSlot,
      final boolean returnItem) {
    final BoomerangEntity entity = new BoomerangEntity(ModEntities.BOOMERANG, level);
    final Vec3 origin = thrower.getEyePosition().subtract(0.0, LAUNCH_EYE_OFFSET_Y, 0.0);
    final Vec3 look = thrower.getLookAngle();
    final BoomerangStats tuned = applyWorldAndEnchantmentModifiers(level, weaponStack, baseStats);

    entity.moveTo(origin.x, origin.y, origin.z, 0.0F, 0.0F);
    entity.entityData.set(DATA_ITEM_STACK, weaponStack.copyWithCount(1));
    entity.ownerId = thrower.getUUID();
    entity.cachedOwner = thrower;
    entity.preferredSlot = preferredSlot;
    entity.returnItem = returnItem;
    entity.effectiveStats = tuned;
    entity.flightState = FlightRules.launch(toPure(origin), toPure(look), tuned);
    entity.setDeltaMovement(toMc(entity.flightState.velocity()));
    return entity;
  }

  public ItemStack renderedItem() {
    final ItemStack synced = this.entityData.get(DATA_ITEM_STACK);
    return synced.isEmpty() ? new ItemStack(ModItems.WOODEN_BOOMERANG) : synced;
  }

  public boolean isOwnedBy(final UUID playerId) {
    return ownerId != null && ownerId.equals(playerId);
  }

  public boolean isExpanded() {
    return this.entityData.get(DATA_EXPANDED);
  }

  public int burstAgeTicks() {
    return this.entityData.get(DATA_BURST_AGE);
  }

  public boolean isCaughtVisualOnly() {
    return this.entityData.get(DATA_CAUGHT);
  }

  @Override
  public boolean shouldRenderAtSqrDistance(final double distanceSqr) {
    if (isExpanded()) {
      return distanceSqr < EXPANDED_RENDER_DISTANCE_SQR;
    }
    return super.shouldRenderAtSqrDistance(distanceSqr);
  }

  @Nullable
  public Vec3 clientBurstOrigin() {
    return clientBurstOrigin;
  }

  public boolean canSolarBurst() {
    return !isExpanded() && catchGlideTicksRemaining < 0 && renderedItem().is(ModItems.LIGHT_DISC);
  }

  public boolean canTidalVortex() {
    return !isExpanded()
        && catchGlideTicksRemaining < 0
        && renderedItem().is(ModItems.PRISMARINE_DISC);
  }

  public boolean canJadeBlink() {
    return !isRemoved()
        && catchGlideTicksRemaining < 0
        && !clippedThroughSolidBlock
        && renderedItem().is(ModItems.THORN_CHAKRAM);
  }

  /**
   * Triggers a Tideglass Disc Tidal Vortex, pulling nearby mobs inward and immediately snapping the
   * disc into returning flight.
   */
  public boolean triggerTidalVortex(final ServerLevel level, final LivingEntity owner) {
    if (!canTidalVortex()) {
      return false;
    }
    ensureInitialized(level);
    this.entityData.set(DATA_EXPANDED, true);
    this.entityData.set(DATA_BURST_AGE, 1);
    this.burstHoldTicksRemaining = ExpandRules.TIDAL_VORTEX_HOLD_TICKS;
    this.flightState =
        new State(
            flightState.position(),
            flightState.velocity(),
            Phase.RETURNING,
            flightState.distanceTraveled(),
            flightState.bounceCount(),
            flightState.mobHitCount(),
            false);
    ExpandRules.playAnticipationCue(level, position(), false);
    return true;
  }

  /**
   * Teleports {@code owner} safely to this airborne Jade Chakram's position, resets fall distance,
   * unleashes the arrival slash + dash beam, returns the chakram to hand, and discards the entity.
   */
  public boolean triggerJadeBlink(final ServerLevel level, final LivingEntity owner) {
    if (!canJadeBlink() || owner.level() != level) {
      return false;
    }
    ensureInitialized(level);
    final Vec3 safeDest = ExpandRules.findSafeBlinkDestination(level, owner, position());
    if (safeDest == null) {
      return false;
    }
    final Vec3 origin = owner.position();
    owner.stopRiding();
    owner.resetFallDistance();
    owner.teleportTo(safeDest.x, safeDest.y, safeDest.z);
    ExpandRules.applyJadeBlink(level, owner, effectiveStats, origin, safeDest);
    returnIfReturnable(owner);
    discard();
    return true;
  }

  /**
   * Expands an airborne Aether Disc, delegates the AoE burst to {@link ExpandRules}, suspends
   * briefly for the shockwave swell, and snaps the disc into returning flight.
   */
  public boolean triggerSolarBurst(final ServerLevel level, final LivingEntity owner) {
    if (!canSolarBurst()) {
      return false;
    }
    ensureInitialized(level);
    this.entityData.set(DATA_EXPANDED, true);
    this.entityData.set(DATA_BURST_AGE, 1);
    this.burstHoldTicksRemaining = ExpandRules.SOLAR_BURST_HOLD_TICKS;
    this.flightState =
        new State(
            flightState.position(),
            flightState.velocity(),
            Phase.RETURNING,
            flightState.distanceTraveled(),
            flightState.bounceCount(),
            flightState.mobHitCount(),
            false);
    ExpandRules.playAnticipationCue(level, position(), true);
    return true;
  }

  /** Widened while a burst is active so its rings stay drawn when the blade is off screen. */
  @Override
  public AABB getBoundingBoxForCulling() {
    final AABB base = super.getBoundingBoxForCulling();
    if (!isExpanded()) {
      return base.inflate(1.5);
    }
    return clientBurstOrigin != null
        ? base.inflate(1.5).minmax(AABB.ofSize(clientBurstOrigin, 56.0, 48.0, 56.0))
        : base.inflate(28.0);
  }

  /**
   * Glides to each server position over one tick, pairing with updateInterval(1) so flight stays
   * smooth without lagging behind server hit registration.
   */
  @Override
  public void lerpTo(
      final double x,
      final double y,
      final double z,
      final float yRot,
      final float xRot,
      final int steps) {
    if (steps <= 0) {
      setPos(x, y, z);
      lerpStepsRemaining = 0;
      return;
    }
    lerpTarget = new Vec3(x, y, z);
    lerpStepsRemaining = INTERPOLATION_STEPS;
  }

  @Override
  public double lerpTargetX() {
    return lerpStepsRemaining > 0 ? lerpTarget.x : getX();
  }

  @Override
  public double lerpTargetY() {
    return lerpStepsRemaining > 0 ? lerpTarget.y : getY();
  }

  @Override
  public double lerpTargetZ() {
    return lerpStepsRemaining > 0 ? lerpTarget.z : getZ();
  }

  @Override
  protected void defineSynchedData(final SynchedEntityData.Builder builder) {
    builder.define(DATA_ITEM_STACK, new ItemStack(ModItems.WOODEN_BOOMERANG));
    builder.define(DATA_EXPANDED, false);
    builder.define(DATA_BURST_AGE, 0);
    builder.define(DATA_CAUGHT, false);
  }

  @Override
  public void tick() {
    super.tick();
    if (!(level() instanceof ServerLevel serverLevel)) {
      if (lerpStepsRemaining > 0) {
        setPos(position().lerp(lerpTarget, 1.0 / lerpStepsRemaining));
        lerpStepsRemaining--;
      }
      // Anchor the burst VFX at the exact detonation spot so it stays grounded while the disc
      // returns.
      if (isExpanded() && clientBurstOrigin == null) {
        clientBurstOrigin = position();
      }
      clientTickEffect.accept(this);
      return;
    }

    ensureInitialized(serverLevel);
    if (ownerId == null) {
      dropIfReturnable(serverLevel);
      discard();
      return;
    }

    final LivingEntity owner = resolveOwner(serverLevel);
    // Thrower logged out while chunk stayed loaded: wait safely for reconnect instead of dropping.
    if (owner == null) {
      return;
    }

    final Vec3 handTarget = owner.getEyePosition().subtract(0.0, RETURN_HAND_OFFSET_Y, 0.0);
    // Item is already returned once catch glide starts; finish visual glide and any active burst.
    if (catchGlideTicksRemaining >= 0) {
      if (isExpanded()) {
        final int nextBurstAge = burstAgeTicks() + 1;
        this.entityData.set(DATA_BURST_AGE, nextBurstAge);
        final boolean isAether = renderedItem().is(ModItems.LIGHT_DISC);
        if (nextBurstAge == ExpandRules.CLIMAX_DELAY_TICKS) {
          if (isAether) {
            ExpandRules.applySolarBurst(serverLevel, this, owner, effectiveStats, lastHitTickByMob);
          } else {
            ExpandRules.applyTidalVortex(
                serverLevel, this, owner, effectiveStats, lastHitTickByMob);
          }
        } else if (nextBurstAge == ExpandRules.TAIL_DELAY_TICKS) {
          ExpandRules.playHarmonicTail(serverLevel, position(), isAether);
        }
      }
      if (catchGlideTicksRemaining > 0) {
        if (!owner.isAlive() || isOwnerOutOfReach(serverLevel, owner)) {
          discard();
          return;
        }
        setPos(handTarget.x, handTarget.y, handTarget.z);
        setDeltaMovement(Vec3.ZERO);
        catchGlideTicksRemaining--;
        return;
      }
      // Blade is back in hand; keep the world-anchored burst alive until its fade completes.
      this.entityData.set(DATA_CAUGHT, true);
      if (!isExpanded() || burstAgeTicks() >= MAX_BURST_VFX_TICKS) {
        discard();
      }
      return;
    }

    if (!owner.isAlive()) {
      dropIfReturnable(serverLevel);
      discard();
      return;
    }
    if (isOwnerOutOfReach(serverLevel, owner)) {
      returnIfReturnable(owner);
      discard();
      return;
    }

    if (isExpanded()) {
      final int nextBurstAge = burstAgeTicks() + 1;
      this.entityData.set(DATA_BURST_AGE, nextBurstAge);
      final boolean isAether = renderedItem().is(ModItems.LIGHT_DISC);
      // Beat 2: Synchronize AoE detonation + impact transient with the visual climax flash.
      if (nextBurstAge == ExpandRules.CLIMAX_DELAY_TICKS) {
        if (isAether) {
          ExpandRules.applySolarBurst(serverLevel, this, owner, effectiveStats, lastHitTickByMob);
        } else {
          ExpandRules.applyTidalVortex(serverLevel, this, owner, effectiveStats, lastHitTickByMob);
        }
      } else if (nextBurstAge == ExpandRules.TAIL_DELAY_TICKS) {
        // Beat 3: Shimmering harmonic decay tail as rings cool and dissipate.
        ExpandRules.playHarmonicTail(serverLevel, position(), isAether);
      }
    }
    // Brief dramatic mid-air suspension while Solar Burst / Tidal Vortex swells and radiates.
    if (burstHoldTicksRemaining > 0) {
      burstHoldTicksRemaining--;
      setDeltaMovement(Vec3.ZERO);
      return;
    }

    final Vec3 prevPos = position();
    if (flightState.phase() == Phase.OUTBOUND) {
      advanceOutboundWithBounces(serverLevel, owner);
    } else {
      flightState =
          FlightRules.step(
              flightState, toPure(handTarget), toPure(owner.getDeltaMovement()), effectiveStats);
      final Vec3 nextPos = toMc(flightState.position());
      if (!clippedThroughSolidBlock
          && renderedItem().is(ModItems.THORN_CHAKRAM)
          && serverLevel
                  .clip(
                      new ClipContext(
                          prevPos,
                          nextPos,
                          ClipContext.Block.COLLIDER,
                          ClipContext.Fluid.NONE,
                          this))
                  .getType()
              == HitResult.Type.BLOCK) {
        clippedThroughSolidBlock = true;
      }
      handleMobCollisions(serverLevel, owner, prevPos, nextPos);
      setPos(nextPos.x, nextPos.y, nextPos.z);
      setDeltaMovement(toMc(flightState.velocity()));
    }

    if (flightState.caught()) {
      returnIfReturnable(owner);
      setPos(handTarget.x, handTarget.y, handTarget.z);
      setDeltaMovement(Vec3.ZERO);
      catchGlideTicksRemaining = CATCH_GLIDE_TICKS;
    }
  }

  @Override
  public boolean hurt(final DamageSource source, final float amount) {
    return false;
  }

  @Override
  protected void readAdditionalSaveData(final CompoundTag tag) {
    final ItemStack saved = ItemStack.parseOptional(registryAccess(), tag.getCompound("Item"));
    if (!saved.isEmpty()) {
      this.entityData.set(DATA_ITEM_STACK, saved.copyWithCount(1));
    }
    this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    this.preferredSlot =
        tag.contains("PreferredSlot", Tag.TAG_ANY_NUMERIC)
            ? tag.getInt("PreferredSlot")
            : CatchRules.NO_PREFERRED_SLOT;
    this.returnItem = readBooleanOrTrue(tag, "ReturnItem");
    this.clippedThroughSolidBlock =
        tag.contains("ClippedThroughBlock", Tag.TAG_ANY_NUMERIC)
            && tag.getBoolean("ClippedThroughBlock");

    final boolean savedReturning = readBooleanOrTrue(tag, "Returning");
    final Vec3 safeMotion = clampMotion(getDeltaMovement());
    setDeltaMovement(safeMotion);
    final boolean forceReturn = savedReturning || safeMotion.lengthSqr() < MIN_OUTBOUND_SPEED_SQR;
    final double rawDistance = tag.getDouble("Distance");
    final double distance = Double.isFinite(rawDistance) ? Math.max(0.0, rawDistance) : 0.0;
    final int bounces = Math.max(0, tag.getInt("Bounces"));
    final int mobHits = Math.max(0, tag.getInt("MobHits"));
    this.flightState =
        new State(
            toPure(position()),
            toPure(safeMotion),
            forceReturn ? Phase.RETURNING : Phase.OUTBOUND,
            distance,
            bounces,
            mobHits,
            false);
  }

  @Override
  protected void addAdditionalSaveData(final CompoundTag tag) {
    tag.put("Item", renderedItem().save(registryAccess()));
    if (ownerId != null) {
      tag.putUUID("Owner", ownerId);
    }
    tag.putInt("PreferredSlot", preferredSlot);
    tag.putBoolean("ReturnItem", returnItem);
    tag.putBoolean("ClippedThroughBlock", clippedThroughSolidBlock);
    if (flightState != null) {
      tag.putBoolean("Returning", flightState.phase() == Phase.RETURNING);
      tag.putDouble("Distance", flightState.distanceTraveled());
      tag.putInt("Bounces", flightState.bounceCount());
      tag.putInt("MobHits", flightState.mobHitCount());
    }
  }

  private static boolean readBooleanOrTrue(final CompoundTag tag, final String key) {
    return !tag.contains(key, Tag.TAG_ANY_NUMERIC) || tag.getBoolean(key);
  }

  private void ensureInitialized(final ServerLevel level) {
    if (effectiveStats == null) {
      final ItemStack stack = renderedItem();
      final BoomerangStats base =
          stack.getItem() instanceof BoomerangItem item
              ? item.stats()
              : ((BoomerangItem) ModItems.WOODEN_BOOMERANG).stats();
      effectiveStats = applyWorldAndEnchantmentModifiers(level, stack, base);
    }
    if (flightState == null) {
      flightState =
          new State(
              toPure(position()), toPure(getDeltaMovement()), Phase.RETURNING, 0.0, 0, 0, false);
    }
  }

  @Nullable
  private LivingEntity resolveOwner(final ServerLevel level) {
    if (cachedOwner != null && !cachedOwner.isRemoved()) {
      offlineLookupCooldown = 0;
      return cachedOwner;
    }
    if (offlineLookupCooldown > 0) {
      offlineLookupCooldown--;
      return null;
    }
    final Player inLevel = level.getPlayerByUUID(ownerId);
    if (inLevel != null) {
      cachedOwner = inLevel;
      return inLevel;
    }
    final Entity entityInLevel = level.getEntity(ownerId);
    if (entityInLevel instanceof LivingEntity living) {
      cachedOwner = living;
      return living;
    }
    final Player onServer = level.getServer().getPlayerList().getPlayer(ownerId);
    cachedOwner = onServer;
    if (onServer == null) {
      offlineLookupCooldown = OFFLINE_OWNER_CHECK_INTERVAL;
    }
    return onServer;
  }

  private boolean isOwnerOutOfReach(final ServerLevel level, final LivingEntity owner) {
    return owner.level() != level || owner.position().distanceTo(position()) > SAFETY_TETHER_BLOCKS;
  }

  private void returnIfReturnable(final LivingEntity owner) {
    if (!returnItem) {
      return;
    }
    returnItem = false;
    if (!(owner instanceof Player player)) {
      return;
    }
    final ItemStack synced = this.entityData.get(DATA_ITEM_STACK);
    if (!synced.isEmpty()) {
      CatchRules.returnToPlayer(player, synced, preferredSlot);
    }
  }

  private void dropIfReturnable(final ServerLevel level) {
    if (!returnItem) {
      return;
    }
    returnItem = false;
    final ItemStack synced = this.entityData.get(DATA_ITEM_STACK);
    if (!synced.isEmpty()) {
      CatchRules.dropAt(level, position(), synced);
    }
  }

  private void advanceOutboundWithBounces(final ServerLevel level, final LivingEntity owner) {
    double remainingFraction = 1.0;
    for (int substep = 0; substep < MAX_BOUNCE_SUBSTEPS && remainingFraction > 1e-3; substep++) {
      final Vec3 from = toMc(flightState.position());
      final Vec3 fullVelocity = toMc(flightState.velocity());
      final Vec3 stepVec = fullVelocity.scale(remainingFraction);
      final double stepLen = stepVec.length();
      if (stepLen < 1e-6) {
        break;
      }

      final BlockHitResult hit =
          level.clip(
              new ClipContext(
                  from,
                  from.add(stepVec),
                  ClipContext.Block.COLLIDER,
                  ClipContext.Fluid.NONE,
                  this));

      if (hit.getType() != HitResult.Type.BLOCK) {
        final Vec3 to = from.add(stepVec);
        handleMobCollisions(level, owner, from, to);
        final Phase previousPhase = flightState.phase();
        if (remainingFraction >= 0.999) {
          flightState =
              FlightRules.step(flightState, toPure(owner.getEyePosition()), effectiveStats);
        } else {
          final double nextDist = flightState.distanceTraveled() + stepLen;
          final Phase nextPhase =
              nextDist >= effectiveStats.maxRangeBlocks() ? Phase.RETURNING : flightState.phase();
          flightState =
              new State(
                  toPure(to),
                  flightState.velocity(),
                  nextPhase,
                  nextDist,
                  flightState.bounceCount(),
                  flightState.mobHitCount(),
                  false);
        }
        final Vec3 finalPos = toMc(flightState.position());
        setPos(finalPos.x, finalPos.y, finalPos.z);
        setDeltaMovement(toMc(flightState.velocity()));
        if (previousPhase == Phase.OUTBOUND && flightState.phase() == Phase.RETURNING) {
          spawnApexBurst(level, finalPos);
        }
        return;
      }

      final Vec3 hitPos = hit.getLocation();
      handleMobCollisions(level, owner, from, hitPos);
      final double traveled = hitPos.distanceTo(from);
      final double consumedFraction = Math.min(remainingFraction, traveled / fullVelocity.length());
      remainingFraction -= consumedFraction;

      final Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
      final Vec3 bounceOrigin = hitPos.add(normal.scale(WALL_PUSH_OFF));
      final State atWall =
          new State(
              toPure(bounceOrigin),
              flightState.velocity(),
              flightState.phase(),
              flightState.distanceTraveled() + traveled,
              flightState.bounceCount(),
              flightState.mobHitCount(),
              false);
      flightState = FlightRules.onBlockHit(atWall, toPure(normal), effectiveStats);
      setPos(bounceOrigin.x, bounceOrigin.y, bounceOrigin.z);
      setDeltaMovement(toMc(flightState.velocity()));

      spawnBounceSparks(level, bounceOrigin);
      level.playSound(
          null,
          bounceOrigin.x,
          bounceOrigin.y,
          bounceOrigin.z,
          ModSounds.BOOMERANG_BOUNCE,
          SoundSource.PLAYERS,
          0.95F,
          1.0F + level.getRandom().nextFloat() * 0.2F);

      if (flightState.phase() == Phase.RETURNING) {
        return;
      }
    }
  }

  private void spawnApexBurst(final ServerLevel level, final Vec3 pos) {
    final var item = renderedItem().getItem();
    if (item == ModItems.WOODEN_BOOMERANG) {
      return;
    }
    final int count = item == ModItems.LIGHT_DISC ? 10 : 6;
    final double spread = item == ModItems.LIGHT_DISC ? 0.22 : 0.14;
    final double speed = item == ModItems.LIGHT_DISC ? 0.12 : 0.06;
    level.sendParticles(
        tierParticle(item, ParticleTypes.GLOW),
        pos.x,
        pos.y + BLADE_Y_OFFSET,
        pos.z,
        count,
        spread,
        0.10,
        spread,
        speed);
  }

  private void spawnBounceSparks(final ServerLevel level, final Vec3 pos) {
    final var item = renderedItem().getItem();
    final int count = item == ModItems.LIGHT_DISC ? 10 : 8;
    final double speed = item == ModItems.LIGHT_DISC ? 0.16 : 0.12;
    level.sendParticles(
        tierParticle(item, ParticleTypes.CRIT),
        pos.x,
        pos.y,
        pos.z,
        count,
        0.12,
        0.12,
        0.12,
        speed);
  }

  private static ParticleOptions tierParticle(
      final net.minecraft.world.item.Item item, final ParticleOptions fallback) {
    if (item == ModItems.LIGHT_DISC) {
      return ParticleTypes.END_ROD;
    }
    if (item == ModItems.FLAMARANG) {
      return ParticleTypes.FLAME;
    }
    if (item == ModItems.ICE_BOOMERANG) {
      return ParticleTypes.SNOWFLAKE;
    }
    if (item == ModItems.THORN_CHAKRAM) {
      return ParticleTypes.HAPPY_VILLAGER;
    }
    if (item == ModItems.PRISMARINE_DISC || item == ModItems.ENCHANTED_BOOMERANG) {
      return ParticleTypes.GLOW;
    }
    return fallback;
  }

  private void handleMobCollisions(
      final ServerLevel level, final LivingEntity owner, final Vec3 from, final Vec3 to) {
    final Vec3 fromCenter = from.add(0.0, BLADE_Y_OFFSET, 0.0);
    final Vec3 toCenter = to.add(0.0, BLADE_Y_OFFSET, 0.0);
    final AABB broadPhase =
        new AABB(fromCenter, toCenter)
            .inflate(
                BLADE_HIT_RADIUS + 0.5, BLADE_VERTICAL_HIT_TOLERANCE + 0.5, BLADE_HIT_RADIUS + 0.5);
    final List<LivingEntity> candidates =
        level.getEntitiesOfClass(
            LivingEntity.class,
            broadPhase,
            mob -> mob != owner && mob.isAlive() && !mob.isSpectator());

    for (final LivingEntity mob : candidates) {
      final AABB expandedMob =
          mob.getBoundingBox()
              .inflate(BLADE_HIT_RADIUS, BLADE_VERTICAL_HIT_TOLERANCE, BLADE_HIT_RADIUS);
      if (!expandedMob.contains(fromCenter) && expandedMob.clip(fromCenter, toCenter).isEmpty()) {
        continue;
      }
      if (!ImpactRules.canHitMob(lastHitTickByMob, mob.getUUID(), tickCount)) {
        continue;
      }
      final boolean damaged =
          ImpactRules.applyHit(
              level,
              this,
              owner,
              mob,
              renderedItem(),
              effectiveStats,
              toMc(flightState.velocity()));
      if (damaged) {
        lastHitTickByMob.put(mob.getUUID(), tickCount);
        flightState = FlightRules.onMobHit(flightState, effectiveStats);
      }
    }
  }

  private static BoomerangStats applyWorldAndEnchantmentModifiers(
      final ServerLevel level, final ItemStack stack, final BoomerangStats base) {
    final int rangePercent = ModGameRules.RANGE_MULTIPLIER_PERCENT.get(level);
    final int bounceCap = ModGameRules.MAX_BOUNCE_CAP.get(level);
    final int windthrow =
        Math.clamp(
            ImpactRules.enchantmentLevel(level, stack, ModTags.WINDTHROW), 0, MAX_WINDTHROW_LEVEL);
    final int ricochet =
        Math.clamp(
            ImpactRules.enchantmentLevel(level, stack, ModTags.RICOCHET), 0, MAX_RICOCHET_LEVEL);

    final double speedScale = 1.0 + windthrow * WINDTHROW_SPEED_PER_LEVEL;
    final double rangeScale =
        (rangePercent / 100.0) * (1.0 + windthrow * WINDTHROW_RANGE_PER_LEVEL);
    final int effectiveBounces = Math.min(base.maxBounces() + ricochet, bounceCap);

    return new BoomerangStats(
        Math.min(base.launchSpeed() * speedScale, MAX_SAFE_SPEED),
        Math.min(base.returnSpeed() * speedScale, MAX_SAFE_SPEED),
        base.maxRangeBlocks() * rangeScale,
        base.damage(),
        base.knockback(),
        effectiveBounces,
        base.pierceCount(),
        base.maxStackSize(),
        base.durability(),
        base.hitEffect());
  }

  private static Vec3 clampMotion(final Vec3 motion) {
    if (!Double.isFinite(motion.x) || !Double.isFinite(motion.y) || !Double.isFinite(motion.z)) {
      return Vec3.ZERO;
    }
    final double lenSqr = motion.lengthSqr();
    if (lenSqr > MAX_SAFE_SPEED * MAX_SAFE_SPEED) {
      return motion.scale(MAX_SAFE_SPEED / Math.sqrt(lenSqr));
    }
    return motion;
  }

  private static FlightRules.Vec3 toPure(final Vec3 v) {
    return new FlightRules.Vec3(v.x, v.y, v.z);
  }

  private static Vec3 toMc(final FlightRules.Vec3 v) {
    return new Vec3(v.x(), v.y(), v.z());
  }
}
