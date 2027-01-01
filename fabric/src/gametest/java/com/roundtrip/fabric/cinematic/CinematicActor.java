package com.roundtrip.fabric.cinematic;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.boomerang.BoomerangItem;
import com.roundtrip.boomerang.rules.CatchRules;
import com.roundtrip.registry.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns and choreographs Mannequin hero fighters (with armor, held glowing weapons, and automatic
 * ArmRingsLayer rendering) as well as cinematic mob squads for Roundtrip showcase scenes.
 */
public final class CinematicActor {
  /** Brisker than a normal zombie (0.23) so chases read clearly in a short clip. */
  private static final double CHASE_SPEED = 0.30;

  /** Vanilla players move about this far per tick when sprinting. */
  private static final double SPRINT_SPEED = 0.28;

  /** Ticks between the start of an arm swing and the moment the boomerang leaves the hand. */
  private static final int SWING_LEAD_TICKS = 3;

  /** Slower than the vanilla 6-tick swing, so the whole throw reads on camera. */
  private static final SwingAnimation THROW_SWING =
      new SwingAnimation(SwingAnimationType.WHACK, 10);

  private CinematicActor() {}

  /** Spawns a dressed Mannequin fighter facing {@code lookTarget} and holding {@code weapon}. */
  public static Mannequin spawnFighter(
      final ServerLevel level,
      final Vec3 pos,
      final Vec3 lookTarget,
      final Item weapon,
      final Item chestplate,
      final Item leggings,
      final Item boots) {
    final Mannequin actor = Mannequin.create(EntityTypes.MANNEQUIN, level);
    actor.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
    aimAt(actor, lookTarget);
    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
    if (chestplate != Items.AIR) {
      actor.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chestplate));
    }
    if (leggings != Items.AIR) {
      actor.setItemSlot(EquipmentSlot.LEGS, new ItemStack(leggings));
    }
    if (boots != Items.AIR) {
      actor.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
    }
    level.addFreshEntity(actor);
    return actor;
  }

  /** Rotates {@code actor} smoothly to aim directly at {@code worldTarget}. */
  public static void aimAt(final LivingEntity actor, final Vec3 worldTarget) {
    final Vec3 delta = worldTarget.subtract(actor.getEyePosition());
    final double horiz = Math.hypot(delta.x, delta.z);
    final float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
    final float pitch = (float) Math.toDegrees(-Math.atan2(delta.y, Math.max(1e-5, horiz)));
    actor.setYRot(yaw);
    actor.setYHeadRot(yaw);
    actor.setYBodyRot(yaw);
    actor.setXRot(pitch);
  }

  /** Drops {@code actor} into a coiled crouch pose for pre-throw anticipation weight. */
  public static void crouchAnticipate(final Mannequin actor, final boolean crouching) {
    actor.setPose(crouching ? Pose.CROUCHING : Pose.STANDING);
  }

  /** Starts the arm swing just ahead of each of {@code throwTicks}; call every tick. */
  public static void swingAheadOfThrows(
      final Mannequin actor, final int tick, final int... throwTicks) {
    for (final int throwTick : throwTicks) {
      if (tick == throwTick - SWING_LEAD_TICKS) {
        actor.swing(InteractionHand.MAIN_HAND, THROW_SWING, true);
      }
    }
  }

  /**
   * Launches a real {@link BoomerangEntity} horizontally at chest height toward {@code
   * worldTarget}'s X/Z coordinates, ignoring {@code worldTarget.y} so leaping actors stay level.
   */
  public static BoomerangEntity throwLevel(
      final ServerLevel level,
      final Mannequin actor,
      final BoomerangItem weapon,
      final Vec3 worldTarget,
      final float throwPitch) {
    final Vec3 levelTarget =
        new Vec3(worldTarget.x, actor.getEyePosition().y - 0.15, worldTarget.z);
    return throwWeaponAt(level, actor, weapon, levelTarget, throwPitch);
  }

  /** Launches a boomerang on the exact line to {@code worldTarget}, for throws up or down. */
  public static BoomerangEntity throwWeaponAt(
      final ServerLevel level,
      final Mannequin actor,
      final BoomerangItem weapon,
      final Vec3 worldTarget,
      final float throwPitch) {
    actor.setPose(Pose.STANDING);
    aimAt(actor, worldTarget);
    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
    actor.swing(InteractionHand.MAIN_HAND, THROW_SWING, true);
    final BoomerangEntity entity =
        BoomerangEntity.launch(
            level,
            actor,
            new ItemStack(weapon),
            weapon.stats(),
            CatchRules.NO_PREFERRED_SLOT,
            false);
    level.addFreshEntity(entity);
    level.playSound(
        null,
        actor.getX(),
        actor.getY(),
        actor.getZ(),
        ModSounds.BOOMERANG_THROW,
        SoundSource.PLAYERS,
        0.9F,
        throwPitch);
    return entity;
  }

  /** Gives {@code actor} an athletic step/leap velocity toward {@code destination}. */
  public static void leapToward(
      final LivingEntity actor,
      final Vec3 destination,
      final double horizSpeed,
      final double yVel) {
    final Vec3 dir = destination.subtract(actor.position());
    final double horiz = Math.hypot(dir.x, dir.z);
    if (horiz > 1e-4) {
      actor.setDeltaMovement((dir.x / horiz) * horizSpeed, yVel, (dir.z / horiz) * horizSpeed);
      actor.syncVelocity = true;
    }
  }

  /** Runs {@code actor} one tick toward {@code destination}; call every tick to keep moving. */
  public static void runToward(
      final LivingEntity actor, final Vec3 destination, final double blocksPerTick) {
    final Vec3 dir = destination.subtract(actor.position());
    final double horiz = Math.hypot(dir.x, dir.z);
    if (!actor.onGround() || horiz < blocksPerTick) {
      actor.setSprinting(false);
      return;
    }
    actor.setSprinting(blocksPerTick >= SPRINT_SPEED);
    final double scale = blocksPerTick / horiz;
    actor.setDeltaMovement(dir.x * scale, actor.getDeltaMovement().y, dir.z * scale);
  }

  /** Dresses {@code actor} in a matching trimmed chestplate, leggings, and boots. */
  public static void equipTrimmedArmor(
      final Mannequin actor,
      final Item chestplate,
      final Item leggings,
      final Item boots,
      final ResourceKey<TrimMaterial> material,
      final ResourceKey<TrimPattern> pattern) {
    final ArmorTrim trim =
        new ArmorTrim(
            actor.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL).getOrThrow(material),
            actor.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN).getOrThrow(pattern));
    actor.setItemSlot(EquipmentSlot.CHEST, trimmed(chestplate, trim));
    actor.setItemSlot(EquipmentSlot.LEGS, trimmed(leggings, trim));
    actor.setItemSlot(EquipmentSlot.FEET, trimmed(boots, trim));
  }

  private static ItemStack trimmed(final Item armor, final ArmorTrim trim) {
    final ItemStack stack = new ItemStack(armor);
    stack.set(DataComponents.TRIM, trim);
    return stack;
  }

  /** Spawns a Creeper that runs at {@code target}. */
  public static Creeper spawnCreeper(
      final ServerLevel level, final Vec3 pos, final LivingEntity target) {
    final Creeper creeper = new Creeper(EntityTypes.CREEPER, level);
    creeper.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
    sendAfter(creeper, target);
    level.addFreshEntity(creeper);
    return creeper;
  }

  /** Spawns a sun-safe iron-armored Skeleton that fights {@code target}. */
  public static Skeleton spawnArmoredSkeleton(
      final ServerLevel level, final Vec3 pos, final LivingEntity target) {
    final Skeleton skel = new Skeleton(EntityTypes.SKELETON, level);
    skel.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
    skel.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
    skel.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
    skel.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
    sendAfter(skel, target);
    level.addFreshEntity(skel);
    return skel;
  }

  /** Spawns a sun-safe Zombie that chases {@code target}. */
  public static Zombie spawnZombie(
      final ServerLevel level, final Vec3 pos, final LivingEntity target, final boolean armored) {
    final Zombie zombie = new Zombie(EntityTypes.ZOMBIE, level);
    zombie.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
    zombie.setItemSlot(
        EquipmentSlot.HEAD, new ItemStack(armored ? Items.IRON_HELMET : Items.CHAINMAIL_HELMET));
    if (armored) {
      zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
    }
    sendAfter(zombie, target);
    level.addFreshEntity(zombie);
    return zombie;
  }

  /** Spawns a trident-bearing Drowned that chases {@code target}. */
  public static Drowned spawnDrowned(
      final ServerLevel level, final Vec3 pos, final LivingEntity target) {
    final Drowned drowned = new Drowned(EntityTypes.DROWNED, level);
    drowned.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
    drowned.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.TURTLE_HELMET));
    drowned.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TRIDENT));
    sendAfter(drowned, target);
    level.addFreshEntity(drowned);
    return drowned;
  }

  private static void sendAfter(final Mob mob, final LivingEntity target) {
    mob.setPersistenceRequired();
    aimAt(mob, target.getEyePosition());
    mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(CHASE_SPEED);
    mob.setTarget(target);
  }
}
