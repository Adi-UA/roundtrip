package com.roundtrip.gametest;

import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.boomerang.BoomerangItem;
import com.roundtrip.boomerang.rules.ExpandRules;
import com.roundtrip.guide.GuideBook;
import com.roundtrip.registry.ModEnchantments;
import com.roundtrip.registry.ModEntities;
import com.roundtrip.registry.ModGameRules;
import com.roundtrip.registry.ModItems;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shared in-world GameTests verifying registration, gamerules, throwing, stackable disc juggling,
 * mob frost hits, and original-slot catching inside a real Minecraft server.
 */
public final class BoomerangGameTests {
  public static final String NAMESPACE = "roundtrip-gametest";

  private BoomerangGameTests() {}

  public static Map<ResourceLocation, Consumer<GameTestHelper>> tests() {
    final Map<ResourceLocation, Consumer<GameTestHelper>> map = new LinkedHashMap<>();
    map.put(id("items_and_guide_book_registered"), BoomerangGameTests::itemsAndGuideBookRegistered);
    map.put(id("all_recipes_loaded_on_server"), BoomerangGameTests::allRecipesLoadedOnServer);
    map.put(
        id("tier_range_progression_scales_upward"),
        BoomerangGameTests::tierRangeProgressionScalesUpward);
    map.put(
        id("aether_disc_solar_burst_expands_and_returns"),
        BoomerangGameTests::aetherDiscSolarBurstExpandsAndReturns);
    map.put(
        id("tideglass_disc_tidal_vortex_pulls_mobs_and_returns"),
        BoomerangGameTests::tideglassDiscTidalVortexPullsMobsAndReturns);
    map.put(
        id("jade_chakram_blink_teleports_player_safely"),
        BoomerangGameTests::jadeChakramBlinkTeleportsPlayerSafely);
    map.put(
        id("dual_wield_throws_and_special_priority"),
        BoomerangGameTests::dualWieldThrowsAndSpecialPriority);
    map.put(
        id("gamerules_have_expected_defaults"), BoomerangGameTests::gamerulesHaveExpectedDefaults);
    map.put(
        id("enchantments_fit_only_durable_boomerangs"),
        BoomerangGameTests::enchantmentsFitOnlyDurableBoomerangs);
    map.put(
        id("survival_anvil_enchants_boomerangs_and_rejects_discs"),
        BoomerangGameTests::survivalAnvilEnchantsBoomerangsAndRejectsDiscs);
    map.put(
        id("smite_deals_bonus_damage_to_undead"),
        BoomerangGameTests::smiteDealsBonusDamageToUndead);
    map.put(
        id("bane_of_arthropods_deals_bonus_damage_and_slows_spiders"),
        BoomerangGameTests::baneOfArthropodsDealsBonusDamageAndSlowsSpiders);
    map.put(
        id("durable_boomerang_has_no_sword_bonus"),
        BoomerangGameTests::durableBoomerangHasNoSwordBonus);
    map.put(id("gamerules_stay_within_bounds"), BoomerangGameTests::gamerulesStayWithinBounds);
    map.put(
        id("wooden_boomerang_throws_and_returns"),
        BoomerangGameTests::woodenBoomerangThrowsAndReturns);
    map.put(id("light_disc_stack_juggles_and_merges"), BoomerangGameTests::lightDiscStackJuggles);
    map.put(
        id("light_disc_bounces_off_wall_and_returns"), BoomerangGameTests::lightDiscBouncesOffWall);
    map.put(
        id("disc_bounces_off_wall_and_floor_corner_without_tunneling"),
        BoomerangGameTests::discDoesNotTunnelThroughFloor);
    map.put(id("ice_boomerang_damages_and_chills_mob"), BoomerangGameTests::iceBoomerangChillsMob);
    return map;
  }

  private static ResourceLocation id(final String name) {
    return new ResourceLocation(NAMESPACE, name);
  }

  private static void itemsAndGuideBookRegistered(final GameTestHelper helper) {
    assertValueEqual(
        helper, new ItemStack(ModItems.WOODEN_BOOMERANG).getMaxStackSize(), 1, "wood stack");
    assertValueEqual(
        helper, new ItemStack(ModItems.PRISMARINE_DISC).getMaxStackSize(), 3, "prismarine stack");
    assertValueEqual(
        helper, new ItemStack(ModItems.LIGHT_DISC).getMaxStackSize(), 5, "light disc stack");
    final ItemStack guide = GuideBook.create();
    helper.assertTrue(
        WrittenBookItem.makeSureTagIsValid(guide.getTag()), "guide book has written content");
    assertValueEqual(
        helper, WrittenBookItem.getPageCount(guide), GuideBook.PAGE_COUNT, "guide page count");
    helper.assertTrue(
        !guide.getTag().getString(WrittenBookItem.TAG_TITLE).isBlank(), "guide book has title");
    helper.assertTrue(
        !guide.getTag().getString(WrittenBookItem.TAG_AUTHOR).isBlank(), "guide book has author");
    helper.succeed();
  }

  private static void allRecipesLoadedOnServer(final GameTestHelper helper) {
    final List<String> recipeIds =
        List.of(
            "wooden_boomerang",
            "enchanted_boomerang",
            "ice_boomerang",
            "flamarang",
            "thorn_chakram",
            "prismarine_disc",
            "light_disc",
            "guide_book");
    final var recipes = helper.getLevel().getRecipeManager();
    for (final String recipeId : recipeIds) {
      helper.assertTrue(
          recipes.byKey(Roundtrip.id(recipeId)).isPresent(),
          "Recipe failed to load on server: " + recipeId);
    }

    final var rawGuide = recipes.byKey(Roundtrip.id("guide_book")).orElseThrow();
    helper.assertTrue(rawGuide instanceof CraftingRecipe, "guide_book must be a CraftingRecipe");
    final CraftingRecipe guideRecipe = (CraftingRecipe) rawGuide;
    final AbstractContainerMenu placeholderMenu =
        new AbstractContainerMenu(null, 0) {
          @Override
          public ItemStack quickMoveStack(final Player player, final int slot) {
            return ItemStack.EMPTY;
          }

          @Override
          public boolean stillValid(final Player player) {
            return true;
          }
        };
    final TransientCraftingContainer validGrid =
        new TransientCraftingContainer(placeholderMenu, 3, 1);
    validGrid.setItem(0, new ItemStack(Items.BOOK));
    validGrid.setItem(1, new ItemStack(Items.OAK_PLANKS));
    validGrid.setItem(2, new ItemStack(Items.STICK));
    final TransientCraftingContainer missingStick =
        new TransientCraftingContainer(placeholderMenu, 3, 1);
    missingStick.setItem(0, new ItemStack(Items.BOOK));
    missingStick.setItem(1, new ItemStack(Items.OAK_PLANKS));
    helper.assertTrue(
        guideRecipe.matches(validGrid, helper.getLevel()),
        "guide_book recipe must match Book + Planks + Stick");
    helper.assertTrue(
        !guideRecipe.matches(missingStick, helper.getLevel()),
        "guide_book recipe must reject incomplete ingredients");
    final ItemStack crafted = guideRecipe.assemble(validGrid, helper.getLevel().registryAccess());
    helper.assertTrue(
        ItemStack.isSameItemSameTags(crafted, GuideBook.create()),
        "crafted Roundtrip Guide must match GuideBook.create()");
    helper.succeed();
  }

  private static void aetherDiscSolarBurstExpandsAndReturns(final GameTestHelper helper) {
    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 start = helper.absoluteVec(new Vec3(4.5, 2.0, 2.5));
    player.setPos(start.x, start.y, start.z);
    player.setYRot(0.0F);
    player.setXRot(0.0F);
    player.getInventory().selected = 0;
    player.getInventory().setItem(0, new ItemStack(ModItems.LIGHT_DISC, 1));

    final LivingEntity target = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 5));
    final float initialHealth = target.getHealth();

    ModItems.LIGHT_DISC.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    final List<BoomerangEntity> spawned = nearbyBoomerangs(helper, start);
    assertValueEqual(helper, spawned.size(), 1, "one Aether Disc launched");

    final BoomerangEntity disc = spawned.get(0);
    helper.assertTrue(disc.triggerSolarBurst(helper.getLevel(), player), "Solar Burst triggered");
    helper.assertTrue(disc.isExpanded(), "disc marked expanded");
    helper.assertTrue(!disc.canSolarBurst(), "disc cannot trigger Solar Burst twice in one throw");

    helper.succeedWhen(
        () -> {
          helper.assertTrue(
              target.getHealth() < initialHealth && !target.isAlive(),
              "Solar Burst must one-shot a nearby mob at climax");
          helper.assertTrue(
              player.getInventory().getItem(0).is(ModItems.LIGHT_DISC),
              "expanded Aether Disc returned cleanly to slot 0");
        });
  }

  private static void tideglassDiscTidalVortexPullsMobsAndReturns(final GameTestHelper helper) {
    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 start = helper.absoluteVec(new Vec3(4.5, 2.0, 2.5));
    player.setPos(start.x, start.y, start.z);
    player.setYRot(0.0F);
    player.setXRot(0.0F);
    player.getInventory().selected = 0;
    player.getInventory().setItem(0, new ItemStack(ModItems.PRISMARINE_DISC, 1));

    // Spawn off the direct throw axis so direct flight cannot hit the cow; only the vortex can.
    final LivingEntity target = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(7, 2, 5));
    final float initialHealth = target.getHealth();

    ModItems.PRISMARINE_DISC.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    final List<BoomerangEntity> spawned = nearbyBoomerangs(helper, start);
    assertValueEqual(helper, spawned.size(), 1, "one Tideglass Disc launched");

    final BoomerangEntity disc = spawned.get(0);
    final Vec3 vortexCenter = disc.position();
    final double initialDist = target.position().distanceTo(vortexCenter);
    helper.assertTrue(disc.triggerTidalVortex(helper.getLevel(), player), "Tidal Vortex triggered");
    helper.assertTrue(disc.isExpanded(), "Tideglass Disc marked expanded during vortex");
    helper.assertTrue(!disc.canTidalVortex(), "Tidal Vortex cannot trigger twice in one throw");

    final AtomicBoolean pulledInward = new AtomicBoolean(false);
    helper.onEachTick(
        () -> {
          if (target.position().distanceTo(vortexCenter) < initialDist - 0.15) {
            pulledInward.set(true);
          }
        });

    helper.succeedWhen(
        () -> {
          helper.assertTrue(target.getHealth() < initialHealth, "mob took vortex splash damage");
          helper.assertTrue(
              target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "vortex must apply Slowness");
          helper.assertTrue(pulledInward.get(), "vortex must pull off-axis mob inward");
          helper.assertTrue(
              player.getInventory().getItem(0).is(ModItems.PRISMARINE_DISC),
              "Tideglass Disc returned cleanly to slot 0");
        });
  }

  private static void jadeChakramBlinkTeleportsPlayerSafely(final GameTestHelper helper) {
    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 start = helper.absoluteVec(new Vec3(4.5, 2.0, 2.5));
    player.setPos(start.x, start.y, start.z);
    player.setYRot(0.0F);
    player.setXRot(0.0F);
    player.getInventory().selected = 1;
    player.getInventory().setItem(1, new ItemStack(ModItems.THORN_CHAKRAM));

    ModItems.THORN_CHAKRAM.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    final List<BoomerangEntity> spawned = nearbyBoomerangs(helper, start);
    assertValueEqual(helper, spawned.size(), 1, "one Jade Chakram launched");
    final BoomerangEntity chakram = spawned.get(0);

    helper.runAfterDelay(
        3,
        () -> {
          final double movedDist = chakram.position().distanceTo(start);
          helper.assertTrue(movedDist > 2.0, "Jade Chakram flew forward before blink");
          helper.assertTrue(
              chakram.triggerJadeBlink(helper.getLevel(), player), "Jade Blink succeeded");
          helper.assertTrue(
              player.position().distanceTo(start) > 2.0, "player teleported to chakram location");
          helper.assertTrue(
              player.getInventory().getItem(1).is(ModItems.THORN_CHAKRAM),
              "Jade Chakram returned to slot 1 on blink");
          helper.succeed();
        });
  }

  private static void tierRangeProgressionScalesUpward(final GameTestHelper helper) {
    final double wood = ((BoomerangItem) ModItems.WOODEN_BOOMERANG).stats().maxRangeBlocks();
    final double enchanted =
        ((BoomerangItem) ModItems.ENCHANTED_BOOMERANG).stats().maxRangeBlocks();
    final double ice = ((BoomerangItem) ModItems.ICE_BOOMERANG).stats().maxRangeBlocks();
    final double prismarine = ((BoomerangItem) ModItems.PRISMARINE_DISC).stats().maxRangeBlocks();
    final double flamarang = ((BoomerangItem) ModItems.FLAMARANG).stats().maxRangeBlocks();
    final double thorn = ((BoomerangItem) ModItems.THORN_CHAKRAM).stats().maxRangeBlocks();
    final double light = ((BoomerangItem) ModItems.LIGHT_DISC).stats().maxRangeBlocks();

    helper.assertTrue(wood <= 10.0, "early-game wood range should stay compact, got " + wood);
    helper.assertTrue(light >= 22.0, "endgame light disc should keep long reach, got " + light);
    helper.assertTrue(
        wood < enchanted
            && enchanted < ice
            && ice < prismarine
            && prismarine < flamarang
            && flamarang < thorn
            && thorn < light,
        "weapon ranges must form a strict upward progression ladder");
    helper.succeed();
  }

  private static void gamerulesHaveExpectedDefaults(final GameTestHelper helper) {
    final ServerLevel level = helper.getLevel();
    assertValueEqual(helper, ModGameRules.DAMAGE_MULTIPLIER_PERCENT.get(level), 100, "damage %");
    assertValueEqual(helper, ModGameRules.RANGE_MULTIPLIER_PERCENT.get(level), 100, "range %");
    assertValueEqual(helper, ModGameRules.MAX_BOUNCE_CAP.get(level), 8, "bounce cap");
    helper.succeed();
  }

  private static void gamerulesStayWithinBounds(final GameTestHelper helper) {
    final ServerLevel level = helper.getLevel();
    final var damageRule =
        level.getGameRules().getRule(ModGameRules.DAMAGE_MULTIPLIER_PERCENT.key());
    damageRule.set(0, level.getServer());
    final int damageLow = damageRule.get();
    damageRule.set(9999, level.getServer());
    final int damageHigh = damageRule.get();
    damageRule.set(100, level.getServer());

    final var rangeRule = level.getGameRules().getRule(ModGameRules.RANGE_MULTIPLIER_PERCENT.key());
    rangeRule.set(0, level.getServer());
    final int rangeLow = rangeRule.get();
    rangeRule.set(9999, level.getServer());
    final int rangeHigh = rangeRule.get();
    rangeRule.set(100, level.getServer());

    final var bounceRule = level.getGameRules().getRule(ModGameRules.MAX_BOUNCE_CAP.key());
    bounceRule.set(-3, level.getServer());
    final int bounceLow = bounceRule.get();
    bounceRule.set(99, level.getServer());
    final int bounceHigh = bounceRule.get();
    bounceRule.set(8, level.getServer());

    assertValueEqual(helper, damageLow, 10, "damage % below the minimum");
    assertValueEqual(helper, damageHigh, 500, "damage % above the maximum");
    assertValueEqual(helper, rangeLow, 25, "range % below the minimum");
    assertValueEqual(helper, rangeHigh, 300, "range % above the maximum");
    assertValueEqual(helper, bounceLow, 0, "bounce cap below the minimum");
    assertValueEqual(helper, bounceHigh, 16, "bounce cap above the maximum");
    helper.succeed();
  }

  private static void enchantmentsFitOnlyDurableBoomerangs(final GameTestHelper helper) {
    final List<Enchantment> accepted =
        List.of(
            Enchantments.SHARPNESS,
            Enchantments.SMITE,
            Enchantments.BANE_OF_ARTHROPODS,
            Enchantments.KNOCKBACK,
            Enchantments.FIRE_ASPECT,
            Enchantments.MOB_LOOTING,
            Enchantments.UNBREAKING,
            Enchantments.MENDING,
            ModEnchantments.WINDTHROW,
            ModEnchantments.RICOCHET);
    for (final ItemStack boomerang : durableBoomerangStacks()) {
      helper.assertTrue(boomerang.isEnchantable(), "boomerang works at the enchanting table");
      for (final Enchantment enchantment : accepted) {
        helper.assertTrue(
            enchantment.canEnchant(boomerang),
            "boomerang should accept " + enchantment.getDescriptionId());
      }
      helper.assertTrue(
          !Enchantments.DEPTH_STRIDER.canEnchant(boomerang), "boomerang refuses Depth Strider");
    }
    for (final ItemStack disc : stackableDiscStacks()) {
      helper.assertTrue(!disc.isEnchantable(), "disc is refused by the enchanting table");
      for (final Enchantment enchantment : accepted) {
        helper.assertTrue(
            !enchantment.canEnchant(disc), "disc should refuse " + enchantment.getDescriptionId());
      }
      helper.assertTrue(!Enchantments.DEPTH_STRIDER.canEnchant(disc), "disc refuses Depth Strider");
    }
    final ItemStack sword = new ItemStack(Items.IRON_SWORD);
    helper.assertTrue(!ModEnchantments.WINDTHROW.canEnchant(sword), "sword refuses Windthrow");
    helper.assertTrue(!ModEnchantments.RICOCHET.canEnchant(sword), "sword refuses Ricochet");
    helper.succeed();
  }

  private static void survivalAnvilEnchantsBoomerangsAndRejectsDiscs(final GameTestHelper helper) {
    final Player survivalPlayer = helper.makeMockSurvivalPlayer();

    final ItemStack enchantedChakram =
        combineInAnvil(
            survivalPlayer,
            new ItemStack(ModItems.THORN_CHAKRAM),
            EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.SMITE, 3)));
    helper.assertTrue(
        !enchantedChakram.isEmpty()
            && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SMITE, enchantedChakram) == 3,
        "Survival anvil must apply Smite III book to Jade Chakram");

    final ItemStack rejectedDepthStrider =
        combineInAnvil(
            survivalPlayer,
            new ItemStack(ModItems.WOODEN_BOOMERANG),
            EnchantedBookItem.createForEnchantment(
                new EnchantmentInstance(Enchantments.DEPTH_STRIDER, 3)));
    helper.assertTrue(
        rejectedDepthStrider.isEmpty(),
        "Survival anvil must reject Depth Strider on durable boomerangs");

    for (final ItemStack disc :
        List.of(
            new ItemStack(ModItems.PRISMARINE_DISC, 1),
            new ItemStack(ModItems.PRISMARINE_DISC, 3),
            new ItemStack(ModItems.LIGHT_DISC, 1),
            new ItemStack(ModItems.LIGHT_DISC, 5))) {
      final ItemStack rejectedWindthrow =
          combineInAnvil(
              survivalPlayer,
              disc.copy(),
              EnchantedBookItem.createForEnchantment(
                  new EnchantmentInstance(ModEnchantments.WINDTHROW, 3)));
      final ItemStack rejectedSmite =
          combineInAnvil(
              survivalPlayer,
              disc.copy(),
              EnchantedBookItem.createForEnchantment(
                  new EnchantmentInstance(Enchantments.SMITE, 3)));
      helper.assertTrue(
          rejectedWindthrow.isEmpty() && rejectedSmite.isEmpty(),
          "Survival anvil must reject books on unenchantable stackable discs");
    }
    helper.succeed();
  }

  private static void smiteDealsBonusDamageToUndead(final GameTestHelper helper) {
    helper.setBlock(new BlockPos(2, 1, 5), Blocks.STONE);
    helper.setBlock(new BlockPos(2, 5, 5), Blocks.STONE);
    helper.setBlock(new BlockPos(6, 1, 5), Blocks.STONE);

    final LivingEntity undead =
        helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(2, 2, 5));
    final LivingEntity control =
        helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(6, 2, 5));
    final float undeadStart = undead.getHealth();
    final float controlStart = control.getHealth();

    final ItemStack undeadWeapon = new ItemStack(ModItems.WOODEN_BOOMERANG);
    undeadWeapon.enchant(Enchantments.SMITE, 3);
    final ItemStack controlWeapon = new ItemStack(ModItems.WOODEN_BOOMERANG);
    controlWeapon.enchant(Enchantments.SMITE, 3);

    final Player undeadThrower = spawnThrower(helper, new Vec3(2.5, 2.0, 2.5), undeadWeapon);
    final Player controlThrower = spawnThrower(helper, new Vec3(6.5, 2.0, 2.5), controlWeapon);

    ModItems.WOODEN_BOOMERANG.use(helper.getLevel(), undeadThrower, InteractionHand.MAIN_HAND);
    ModItems.WOODEN_BOOMERANG.use(helper.getLevel(), controlThrower, InteractionHand.MAIN_HAND);

    helper.succeedWhen(
        () -> {
          final float undeadDamage = undeadStart - undead.getHealth();
          final float controlDamage = controlStart - control.getHealth();
          helper.assertTrue(
              Math.abs(undeadDamage - 12.5F) < 0.01F,
              "Smite III Wooden Boomerang must deal 12.5 damage to undead, got " + undeadDamage);
          helper.assertTrue(
              Math.abs(controlDamage - 5.0F) < 0.01F,
              "Smite III Wooden Boomerang must deal base 5.0 damage to non-undead, got "
                  + controlDamage);
        });
  }

  private static void baneOfArthropodsDealsBonusDamageAndSlowsSpiders(final GameTestHelper helper) {
    helper.setBlock(new BlockPos(2, 2, 5), Blocks.STONE);
    helper.setBlock(new BlockPos(6, 1, 5), Blocks.STONE);

    final LivingEntity spider =
        helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(2, 3, 5));
    final LivingEntity control =
        helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(6, 2, 5));
    final float spiderStart = spider.getHealth();
    final float controlStart = control.getHealth();

    final ItemStack spiderWeapon = new ItemStack(ModItems.WOODEN_BOOMERANG);
    spiderWeapon.enchant(Enchantments.BANE_OF_ARTHROPODS, 3);
    final ItemStack controlWeapon = new ItemStack(ModItems.WOODEN_BOOMERANG);
    controlWeapon.enchant(Enchantments.BANE_OF_ARTHROPODS, 3);

    final Player spiderThrower = spawnThrower(helper, new Vec3(2.5, 2.0, 2.5), spiderWeapon);
    final Player controlThrower = spawnThrower(helper, new Vec3(6.5, 2.0, 2.5), controlWeapon);

    ModItems.WOODEN_BOOMERANG.use(helper.getLevel(), spiderThrower, InteractionHand.MAIN_HAND);
    ModItems.WOODEN_BOOMERANG.use(helper.getLevel(), controlThrower, InteractionHand.MAIN_HAND);

    helper.succeedWhen(
        () -> {
          final float spiderDamage = spiderStart - spider.getHealth();
          final float controlDamage = controlStart - control.getHealth();
          helper.assertTrue(
              Math.abs(spiderDamage - 12.5F) < 0.01F,
              "Bane III Wooden Boomerang must deal 12.5 damage to spider, got " + spiderDamage);
          helper.assertTrue(
              Math.abs(controlDamage - 5.0F) < 0.01F,
              "Bane III Wooden Boomerang must deal base 5.0 damage to non-arthropod, got "
                  + controlDamage);
          final MobEffectInstance slowness = spider.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
          helper.assertTrue(
              slowness != null
                  && slowness.getAmplifier() == 3
                  && slowness.getDuration() >= 25
                  && slowness.getDuration() <= 50,
              "Bane III must apply Slowness IV (30-50 ticks) to spiders");
          helper.assertTrue(
              !control.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
              "Bane of Arthropods must not apply Slowness to non-arthropods");
        });
  }

  private static ItemStack combineInAnvil(
      final Player player, final ItemStack left, final ItemStack right) {
    final AnvilMenu anvil = new AnvilMenu(0, player.getInventory());
    anvil.getSlot(0).set(left);
    anvil.getSlot(1).set(right);
    anvil.createResult();
    return anvil.getSlot(2).getItem().copy();
  }

  private static List<ItemStack> durableBoomerangStacks() {
    return List.of(
        new ItemStack(ModItems.WOODEN_BOOMERANG),
        new ItemStack(ModItems.ENCHANTED_BOOMERANG),
        new ItemStack(ModItems.ICE_BOOMERANG),
        new ItemStack(ModItems.FLAMARANG),
        new ItemStack(ModItems.THORN_CHAKRAM));
  }

  private static List<ItemStack> stackableDiscStacks() {
    return List.of(new ItemStack(ModItems.PRISMARINE_DISC), new ItemStack(ModItems.LIGHT_DISC));
  }

  private static Player spawnThrower(
      final GameTestHelper helper, final Vec3 relPos, final ItemStack stack) {
    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 pos = helper.absoluteVec(relPos);
    player.setPos(pos.x, pos.y, pos.z);
    player.setYRot(0.0F);
    player.setXRot(0.0F);
    player.getInventory().selected = 0;
    player.getInventory().setItem(0, stack);
    return player;
  }

  private static void durableBoomerangHasNoSwordBonus(final GameTestHelper helper) {
    final ItemStack boomerang = new ItemStack(ModItems.WOODEN_BOOMERANG);
    helper.assertTrue(
        boomerang.getAttributeModifiers(EquipmentSlot.MAINHAND).isEmpty(),
        "boomerang adds no melee attributes");
    assertValueEqual(
        helper,
        boomerang.getDestroySpeed(Blocks.COBWEB.defaultBlockState()),
        1.0F,
        "cobweb mining speed");
    assertValueEqual(helper, boomerang.getMaxDamage(), 180, "wooden boomerang durability");
    helper.succeed();
  }

  private static void woodenBoomerangThrowsAndReturns(final GameTestHelper helper) {
    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 start = helper.absoluteVec(new Vec3(4.5, 2.0, 4.5));
    player.setPos(start.x, start.y, start.z);
    player.setYRot(0.0F);
    player.setXRot(0.0F);
    player.getInventory().selected = 2;
    player.getInventory().setItem(2, new ItemStack(ModItems.WOODEN_BOOMERANG));

    ModItems.WOODEN_BOOMERANG.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    helper.assertTrue(player.getInventory().getItem(2).isEmpty(), "slot 2 emptied on throw");
    helper.assertTrue(
        player.getCooldowns().isOnCooldown(ModItems.WOODEN_BOOMERANG),
        "throw cooldown must apply even when throwing a 1-count boomerang");
    helper.assertTrue(!nearbyBoomerangs(helper, start).isEmpty(), "boomerang entity spawned");

    helper.succeedWhen(
        () ->
            helper.assertTrue(
                player.getInventory().getItem(2).is(ModItems.WOODEN_BOOMERANG),
                "boomerang returned to original slot 2"));
  }

  private static void lightDiscStackJuggles(final GameTestHelper helper) {
    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 start = helper.absoluteVec(new Vec3(4.5, 2.0, 4.5));
    player.setPos(start.x, start.y, start.z);
    player.setYRot(0.0F);
    player.setXRot(0.0F);
    player.getInventory().selected = 0;
    player.getInventory().setItem(0, new ItemStack(ModItems.LIGHT_DISC, 5));

    ModItems.LIGHT_DISC.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    ModItems.LIGHT_DISC.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    assertValueEqual(
        helper, player.getInventory().getItem(0).getCount(), 3, "3 discs left in hand");
    assertValueEqual(helper, nearbyBoomerangs(helper, start).size(), 2, "2 discs airborne at once");

    helper.succeedWhen(
        () ->
            assertValueEqual(
                helper,
                player.getInventory().getItem(0).getCount(),
                5,
                "all 5 discs merged back into slot 0"));
  }

  private static void lightDiscBouncesOffWall(final GameTestHelper helper) {
    // Build a solid stone wall at z = 7 and throw a Light Disc at an angle (-30 deg) into it.
    for (int x = 1; x <= 7; x++) {
      for (int y = 1; y <= 4; y++) {
        helper.setBlock(new BlockPos(x, y, 7), Blocks.STONE);
      }
    }

    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 start = helper.absoluteVec(new Vec3(3.5, 2.0, 2.5));
    player.setPos(start.x, start.y, start.z);
    player.setYRot(-30.0F);
    player.setXRot(0.0F);
    player.getInventory().selected = 1;
    player.getInventory().setItem(1, new ItemStack(ModItems.LIGHT_DISC, 1));

    ModItems.LIGHT_DISC.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    helper.assertTrue(player.getInventory().getItem(1).isEmpty(), "disc left slot 1 on throw");

    final AtomicBoolean reflectedOffWall = new AtomicBoolean(false);
    final double wallZ = helper.absoluteVec(new Vec3(0.0, 0.0, 7.0)).z;
    helper.onEachTick(
        () -> {
          for (final BoomerangEntity entity : nearbyBoomerangs(helper, start)) {
            final Vec3 vel = entity.getDeltaMovement();
            if (entity.getZ() >= wallZ - 2.0 && vel.z < -0.2 && vel.x > 0.15) {
              reflectedOffWall.set(true);
            }
          }
        });

    helper.succeedWhen(
        () -> {
          helper.assertTrue(
              reflectedOffWall.get(), "Light Disc must reflect off the stone wall at an angle");
          helper.assertTrue(
              player.getInventory().getItem(1).is(ModItems.LIGHT_DISC),
              "angled bouncing Light Disc returned cleanly to slot 1");
        });
  }

  private static void discDoesNotTunnelThroughFloor(final GameTestHelper helper) {
    // Build a solid stone floor at y = 1 and a wall at z = 6, then throw downward at the corner.
    for (int x = 0; x <= 8; x++) {
      for (int z = 0; z <= 8; z++) {
        helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
      }
      for (int y = 2; y <= 5; y++) {
        helper.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
      }
    }

    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 start = helper.absoluteVec(new Vec3(4.5, 2.0, 2.5));
    final double floorTopY = helper.absoluteVec(new Vec3(0.0, 2.0, 0.0)).y;
    player.setPos(start.x, start.y, start.z);
    player.setYRot(-20.0F);
    player.setXRot(35.0F); // Aim sharply down into the wall-floor corner.
    player.getInventory().selected = 1;
    player.getInventory().setItem(1, new ItemStack(ModItems.LIGHT_DISC, 1));

    ModItems.LIGHT_DISC.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

    final AtomicBoolean tunneled = new AtomicBoolean(false);
    helper.onEachTick(
        () -> {
          for (final BoomerangEntity entity : nearbyBoomerangs(helper, start)) {
            if (entity.getY() < floorTopY - 0.5) {
              tunneled.set(true);
              helper.fail("bouncing disc tunneled below floor: y=" + entity.getY());
            }
          }
        });

    helper.succeedWhen(
        () -> {
          helper.assertTrue(!tunneled.get(), "bouncing disc must never tunnel below floor");
          helper.assertTrue(
              player.getInventory().getItem(1).is(ModItems.LIGHT_DISC),
              "corner-bouncing Light Disc returned cleanly to slot 1");
        });
  }

  private static void iceBoomerangChillsMob(final GameTestHelper helper) {
    helper.setBlock(new BlockPos(4, 1, 6), Blocks.STONE);
    helper.setBlock(new BlockPos(7, 1, 5), Blocks.STONE);
    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 start = helper.absoluteVec(new Vec3(4.5, 2.0, 2.5));
    player.setPos(start.x, start.y, start.z);
    player.setYRot(0.0F); // faces +Z
    player.setXRot(0.0F);
    player.getInventory().selected = 0;
    player.getInventory().setItem(0, new ItemStack(ModItems.ICE_BOOMERANG));

    final LivingEntity target = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 6));
    final LivingEntity bystander =
        helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(7, 2, 5));
    final float initialHealth = target.getHealth();
    final float bystanderHealth = bystander.getHealth();

    ModItems.ICE_BOOMERANG.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

    helper.succeedWhen(
        () -> {
          helper.assertTrue(
              target.getHealth() < initialHealth, "cow took damage from Ice Boomerang");
          helper.assertTrue(
              target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "cow received frost slowness effect");
          assertValueEqual(
              helper,
              bystander.getHealth(),
              bystanderHealth,
              "off-axis bystander outside blade radius");
        });
  }

  private static void dualWieldThrowsAndSpecialPriority(final GameTestHelper helper) {
    final Player player = helper.makeMockSurvivalPlayer();
    final Vec3 start = helper.absoluteVec(new Vec3(4.5, 2.0, 2.5));
    player.setPos(start.x, start.y, start.z);
    player.setYRot(0.0F);
    player.setXRot(0.0F);
    player.getInventory().selected = 0;
    player.getInventory().setItem(0, new ItemStack(ModItems.LIGHT_DISC, 1));
    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.THORN_CHAKRAM, 1));

    // Throw Aether Disc from mainhand and Jade Chakram from offhand simultaneously.
    ModItems.LIGHT_DISC.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    ModItems.THORN_CHAKRAM.use(helper.getLevel(), player, InteractionHand.OFF_HAND);

    helper.assertTrue(player.getMainHandItem().isEmpty(), "mainhand Aether Disc should launch");
    helper.assertTrue(player.getOffhandItem().isEmpty(), "offhand Jade Chakram should launch");

    helper.runAfterDelay(
        4,
        () -> {
          final List<BoomerangEntity> discs = nearbyBoomerangs(helper, start);
          helper.assertTrue(discs.size() == 2, "both dual-wielded boomerangs should be airborne");

          assertValueEqual(
              helper,
              ExpandRules.triggerForOwner(helper.getLevel(), player),
              1,
              "first ability press must trigger Aether Solar Burst");
          helper.assertTrue(
              player.position().distanceTo(start) < 0.25,
              "Solar Burst must not accidentally trigger Jade Blink teleport");
          assertValueEqual(
              helper,
              ExpandRules.triggerForOwner(helper.getLevel(), player),
              0,
              "immediate spam press must be throttled");
        });

    helper.runAfterDelay(
        4 + (int) ExpandRules.REQUEST_THROTTLE_TICKS,
        () -> {
          assertValueEqual(
              helper,
              ExpandRules.triggerForOwner(helper.getLevel(), player),
              1,
              "second ability press must trigger Jade Blink");
          helper.assertTrue(
              player.position().distanceTo(start) > 1.0, "player teleported to Jade Chakram");
          helper.assertTrue(
              player.getOffhandItem().is(ModItems.THORN_CHAKRAM),
              "offhand Jade Chakram returned cleanly to offhand slot");
        });

    helper.succeedWhen(
        () -> {
          helper.assertTrue(
              player.getInventory().getItem(0).is(ModItems.LIGHT_DISC),
              "mainhand Aether Disc returned cleanly to slot 0");
          helper.assertTrue(
              player.getOffhandItem().is(ModItems.THORN_CHAKRAM),
              "offhand Jade Chakram stayed in offhand slot");
        });
  }

  private static <T> void assertValueEqual(
      final GameTestHelper helper, final T actual, final T expected, final String name) {
    helper.assertTrue(
        expected.equals(actual), "Expected " + name + " to be " + expected + ", was " + actual);
  }

  private static List<BoomerangEntity> nearbyBoomerangs(
      final GameTestHelper helper, final Vec3 center) {
    return helper
        .getLevel()
        .getEntities(ModEntities.BOOMERANG, AABB.ofSize(center, 16.0, 8.0, 16.0), e -> true);
  }
}
