package com.roundtrip.guide;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * Builds the lore-friendly Roundtrip Guide as a vanilla written book with translatable pages so it
 * works natively across Fabric, NeoForge, and Forge in every language.
 */
public final class GuideBook {
  public static final int PAGE_COUNT = 6;
  public static final String TITLE = "Roundtrip Guide";
  public static final String AUTHOR = "Roundtrip";

  private GuideBook() {}

  public static ItemStack create() {
    final List<Filterable<Component>> pages =
        IntStream.rangeClosed(1, PAGE_COUNT)
            .mapToObj(
                page ->
                    Filterable.<Component>passThrough(
                        Component.translatable("book.roundtrip.guide.page." + page)))
            .toList();
    final ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
    book.set(
        DataComponents.WRITTEN_BOOK_CONTENT,
        new WrittenBookContent(Filterable.passThrough(TITLE), AUTHOR, 0, pages, true));
    book.set(DataComponents.ITEM_NAME, Component.translatable("item.roundtrip.guide_book"));
    return book;
  }
}
