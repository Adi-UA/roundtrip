package com.roundtrip.guide;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.WrittenBookItem;

/**
 * Builds the lore-friendly Roundtrip Guide as a vanilla written book with translatable pages so it
 * works natively across Fabric and Forge in every language.
 */
public final class GuideBook {
  public static final int PAGE_COUNT = 6;
  public static final String TITLE = "Roundtrip Guide";
  public static final String AUTHOR = "Roundtrip";

  private GuideBook() {}

  public static ItemStack create() {
    final ListTag pages = new ListTag();
    for (int page = 1; page <= PAGE_COUNT; page++) {
      final Component text = Component.translatable("book.roundtrip.guide.page." + page);
      pages.add(StringTag.valueOf(Component.Serializer.toJson(text)));
    }
    final ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
    final CompoundTag tag = book.getOrCreateTag();
    tag.putString(WrittenBookItem.TAG_TITLE, TITLE);
    tag.putString(WrittenBookItem.TAG_AUTHOR, AUTHOR);
    tag.put(WrittenBookItem.TAG_PAGES, pages);
    tag.putBoolean(WrittenBookItem.TAG_RESOLVED, true);
    // Vanilla shows custom item names in italics unless told otherwise.
    book.setHoverName(
        Component.translatable("item.roundtrip.guide_book")
            .withStyle(style -> style.withItalic(false)));
    return book;
  }
}
