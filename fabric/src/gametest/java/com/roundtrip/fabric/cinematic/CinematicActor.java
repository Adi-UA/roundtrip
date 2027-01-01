package com.roundtrip.fabric.cinematic;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.boomerang.BoomerangItem;
import com.roundtrip.boomerang.rules.CatchRules;
import com.roundtrip.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns and choreographs Mannequin hero fighters (with armor, held glowing weapons, and automatic
 * ArmRingsLayer rendering) as well as cinematic mob squads for Roundtrip showcase scenes.
 */
public final class CinematicActor {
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

  /** Launches a real {@link BoomerangEntity} from {@code actor} aimed at {@code worldTarget}. */
  public static BoomerangEntity throwWeapon(
      final ServerLevel level,
      final Mannequin actor,
      final BoomerangItem weapon,
      final Vec3 worldTarget,
      final float throwPitch) {
    actor.setPose(Pose.STANDING);
    // Keep throw level at chest height so leaping actors never fire straight into the floor.
    final Vec3 levelTarget =
        new Vec3(worldTarget.x, actor.getEyePosition().y - 0.15, worldTarget.z);
    aimAt(actor, levelTarget);
    actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
    actor.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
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

  /** Spawns a sun-safe iron-armored Skeleton facing {@code lookTarget}. */
  public static Skeleton spawnArmoredSkeleton(
      final ServerLevel level, final Vec3 pos, final Vec3 lookTarget) {
    final Skeleton skel = new Skeleton(EntityTypes.SKELETON, level);
    skel.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
    aimAt(skel, lookTarget);
    skel.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
    skel.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
    skel.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
    configureMob(skel);
    level.addFreshEntity(skel);
    return skel;
  }

  /** Spawns a sun-safe Zombie facing {@code lookTarget}. */
  public static Zombie spawnZombie(
      final ServerLevel level, final Vec3 pos, final Vec3 lookTarget, final boolean armored) {
    final Zombie zombie = new Zombie(EntityTypes.ZOMBIE, level);
    zombie.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
    aimAt(zombie, lookTarget);
    zombie.setItemSlot(
        EquipmentSlot.HEAD, new ItemStack(armored ? Items.IRON_HELMET : Items.CHAINMAIL_HELMET));
    if (armored) {
      zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
    }
    configureMob(zombie);
    level.addFreshEntity(zombie);
    return zombie;
  }

  /** Spawns a trident-bearing Drowned facing {@code lookTarget}. */
  public static Drowned spawnDrowned(
      final ServerLevel level, final Vec3 pos, final Vec3 lookTarget) {
    final Drowned drowned = new Drowned(EntityTypes.DROWNED, level);
    drowned.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
    aimAt(drowned, lookTarget);
    drowned.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.TURTLE_HELMET));
    drowned.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TRIDENT));
    configureMob(drowned);
    level.addFreshEntity(drowned);
    return drowned;
  }

  private static void configureMob(final Mob mob) {
    mob.setPersistenceRequired();
    mob.setNoAi(true);
  }
}
