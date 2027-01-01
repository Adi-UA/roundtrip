package com.roundtrip.fabric.cinematic;

import com.roundtrip.boomerang.BoomerangItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Weapon;

/**
 * Marks boomerangs as weapons while filming, so the Custom Player Animations mod plays its
 * full-body weapon swings on every throw. Normal play and tests never see this change.
 */
public final class CinematicWeaponSwings implements ModInitializer {
  @Override
  public void onInitialize() {
    if (!Boolean.getBoolean("roundtrip.cinematic")) {
      return;
    }
    final ItemAttributeModifiers melee =
        ItemAttributeModifiers.builder()
            .add(
                Attributes.ATTACK_DAMAGE,
                new AttributeModifier(
                    Item.BASE_ATTACK_DAMAGE_ID, 1.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND)
            .build();
    DefaultItemComponentEvents.MODIFY.register(
        context ->
            context.modify(
                item -> item instanceof BoomerangItem,
                (components, item) -> {
                  components.set(DataComponents.WEAPON, new Weapon(0));
                  components.set(DataComponents.ATTRIBUTE_MODIFIERS, melee);
                }));
  }
}
