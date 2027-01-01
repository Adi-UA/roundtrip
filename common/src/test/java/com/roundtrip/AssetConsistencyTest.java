package com.roundtrip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.roundtrip.guide.GuideBook;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * Verifies every weapon has matching models, 16x16 CC0 textures, recipes, translations, sound
 * files, and artist credit in CREDITS.md so broken resources are caught before launching Minecraft.
 */
final class AssetConsistencyTest {
  private static final Path RESOURCES = Path.of("common/src/main/resources");
  private static final Path ASSETS = RESOURCES.resolve("assets/roundtrip");
  private static final Path DATA = RESOURCES.resolve("data/roundtrip");

  private static final List<String> WEAPONS =
      List.of(
          "wooden_boomerang",
          "enchanted_boomerang",
          "ice_boomerang",
          "flamarang",
          "thorn_chakram",
          "prismarine_disc",
          "light_disc");

  @Test
  void everyWeaponHasModelsTextureRecipeTranslationAndCredit() throws IOException {
    final JsonObject lang = readJson(ASSETS.resolve("lang/en_us.json"));
    final String credits = Files.readString(Path.of("CREDITS.md"));

    for (final String weapon : WEAPONS) {
      assertTrue(
          Files.exists(ASSETS.resolve("items/" + weapon + ".json")),
          "Missing item definition for " + weapon);
      assertTrue(
          Files.exists(ASSETS.resolve("models/item/" + weapon + ".json")),
          "Missing item model for " + weapon);
      final Path texture = ASSETS.resolve("textures/item/" + weapon + ".png");
      assertTrue(Files.exists(texture), "Missing texture PNG for " + weapon);
      assertTransparentSprite(texture, weapon);
      assertTrue(
          Files.exists(DATA.resolve("recipe/" + weapon + ".json")),
          "Missing recipe JSON for " + weapon);
      assertTrue(lang.has("item.roundtrip." + weapon), "Missing en_us translation for " + weapon);
      assertTrue(
          credits.contains("textures/item/" + weapon + ".png"),
          "Missing CREDITS.md entry for " + weapon);
    }
  }

  @Test
  void everySoundEventMapsToAnExistingOggAndCredit() throws IOException {
    final JsonObject sounds = readJson(ASSETS.resolve("sounds.json"));
    final String credits = Files.readString(Path.of("CREDITS.md"));

    for (final Map.Entry<String, JsonElement> entry : sounds.entrySet()) {
      final JsonObject event = entry.getValue().getAsJsonObject();
      for (final JsonElement soundEl : event.getAsJsonArray("sounds")) {
        final String soundId = soundEl.getAsString().replace("roundtrip:", "");
        assertTrue(
            Files.exists(ASSETS.resolve("sounds/" + soundId + ".ogg")),
            "Missing OGG file for sound " + soundId);
        assertTrue(
            credits.contains("sounds/" + soundId + ".ogg"),
            "Missing CREDITS.md entry for sound " + soundId);
      }
    }
  }

  @Test
  void guidebookPagesAndEnchantmentsHaveTranslations() throws IOException {
    final JsonObject lang = readJson(ASSETS.resolve("lang/en_us.json"));

    assertTrue(lang.has("item.roundtrip.guide_book"));
    for (int page = 1; page <= GuideBook.PAGE_COUNT; page++) {
      assertTrue(
          lang.has("book.roundtrip.guide.page." + page),
          "Missing guidebook page " + page + " in en_us.json");
    }
    assertTrue(Files.exists(DATA.resolve("enchantment/windthrow.json")));
    assertTrue(Files.exists(DATA.resolve("enchantment/ricochet.json")));
    assertTrue(lang.has("enchantment.roundtrip.windthrow"));
    assertTrue(lang.has("enchantment.roundtrip.ricochet"));
  }

  @Test
  void allThreeLoadersDeclareRoundtripModIdAndApacheLicense() throws IOException {
    final JsonObject fabricMod = readJson(Path.of("fabric/src/main/resources/fabric.mod.json"));
    assertEquals(Roundtrip.MOD_ID, fabricMod.get("id").getAsString());
    assertEquals("Apache-2.0", fabricMod.get("license").getAsString());

    final String neoforgeToml =
        Files.readString(Path.of("neoforge/src/main/resources/META-INF/neoforge.mods.toml"));
    assertTrue(neoforgeToml.contains("modId = \"roundtrip\""));
    assertTrue(neoforgeToml.contains("license = \"Apache-2.0\""));

    final String forgeToml =
        Files.readString(Path.of("forge/src/main/resources/META-INF/mods.toml"));
    assertTrue(forgeToml.contains("modId = \"roundtrip\""));
    assertTrue(forgeToml.contains("license = \"Apache-2.0\""));
  }

  private static void assertTransparentSprite(final Path png, final String weapon)
      throws IOException {
    final BufferedImage image = ImageIO.read(png.toFile());
    assertTrue(image != null, "Unreadable PNG for " + weapon);
    assertTrue(image.getColorModel().hasAlpha(), "Sprite lacks alpha channel: " + weapon);
    final int cornerAlpha = (image.getRGB(0, 0) >>> 24) & 0xFF;
    assertEquals(
        0, cornerAlpha, "Top-left corner should be transparent (no opaque box): " + weapon);
    final Set<Integer> opaqueColors = new HashSet<>();
    for (int y = 0; y < image.getHeight(); y++) {
      for (int x = 0; x < image.getWidth(); x++) {
        final int argb = image.getRGB(x, y);
        if (((argb >>> 24) & 0xFF) >= 128) {
          opaqueColors.add(argb & 0xFFFFFF);
        }
      }
    }
    assertTrue(
        opaqueColors.size() <= 16,
        "Sprite has too many colors (" + opaqueColors.size() + ") for crisp pixel art: " + weapon);
  }

  private static JsonObject readJson(final Path path) throws IOException {
    return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
  }
}
