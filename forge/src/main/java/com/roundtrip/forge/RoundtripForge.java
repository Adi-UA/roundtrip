package com.roundtrip.forge;

import com.roundtrip.Roundtrip;
import com.roundtrip.registry.ModCreativeTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegisterEvent;

/** Forge entry point for Roundtrip. */
@Mod(Roundtrip.MOD_ID)
public final class RoundtripForge {
  public RoundtripForge(final FMLJavaModLoadingContext context) {
    Roundtrip.init();
    RegisterEvent.getBus(context.getModBusGroup()).addListener(RoundtripForge::register);
  }

  private static void register(final RegisterEvent event) {
    final Runnable registration = Roundtrip.REGISTRATIONS.get(event.getRegistryKey());
    if (registration != null) {
      registration.run();
    }
    if (event.getRegistryKey().equals(Registries.CREATIVE_MODE_TAB)) {
      event.register(
          Registries.CREATIVE_MODE_TAB,
          ModCreativeTab.MAIN.identifier(),
          () ->
              CreativeModeTab.builder()
                  .title(ModCreativeTab.TITLE)
                  .icon(ModCreativeTab::icon)
                  .displayItems(
                      (params, output) -> ModCreativeTab.contents().forEach(output::accept))
                  .build());
    }
  }
}
