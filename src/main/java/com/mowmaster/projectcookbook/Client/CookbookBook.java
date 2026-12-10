package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Cookbook.CookbookCategory;
import com.mowmaster.projectcookbook.Cookbook.CookbookRecipe;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Draws the cookbook, and says what a click on it hits. Used by the side view (CookbookHud) and the clickable screen
 * (CookbookScreen), so they look the same. Everything is in "book pixels": (0, 0) is the top-left of the bookmarks and
 * the book is WIDTH x TOTAL_HEIGHT; callers move and scale the drawing.
 *
 *   [all][meat][fish]...                      "All Recipes", then a bookmark per category, along the top
 *   +------------------+------------------+
 *   | the bookmark's   | the open recipe:  |    left: the recipes under the bookmark, a page at a time
 *   | recipes          | where it's cooked,|    right: the dish, its station and servings, and its ingredients (those
 *   |                  | its ingredients   |           you carry ticked, those with their own recipe a link), Back,
 *   | <  1/2  >        | Back    Cook this |           and "Cook this" to choose it for the cookware
 *   +------------------+------------------+
 *
 * What's open (bookmark, list page, recipe, the recipes followed to get there) is kept here, so the side view shows
 * whatever was last opened in the screen.
 */
public final class CookbookBook {
    private CookbookBook() {}

    public static final int WIDTH = 256;
    private static final int TABS_H = 22;
    public static final int TOTAL_HEIGHT = 202;
    private static final int COVER_TOP = TABS_H;

    private static final int PAGE_W = 114;
    private static final int PAGE_TOP = COVER_TOP + 8;
    private static final int PAGE_BOTTOM = TOTAL_HEIGHT - 8;
    private static final int LEFT_X = 10;
    private static final int RIGHT_X = WIDTH - 10 - PAGE_W;
    private static final int FOOTER_Y = PAGE_BOTTOM - 12;

    private static final int TAB_W = 24;
    private static final int TAB_GAP = 2;
    private static final int TABS_X = 12;

    private static final int LIST_TOP = PAGE_TOP + 14;
    private static final int ROW_H = 18;
    private static final int ROWS = (FOOTER_Y - 2 - LIST_TOP) / ROW_H;

    private static final int COVER = 0xFF6B3F1F;
    private static final int COVER_EDGE = 0xFF3F2410;
    private static final int TAB_OFF = 0xFFB89A6A;
    private static final int TAB_ON = 0xFFF3E9D2;
    private static final int PAPER = 0xFFF3E9D2;
    private static final int PAPER_EDGE = 0xFFD8C8A4;
    private static final int INK = 0xFF3B2A1A;
    private static final int FADED = 0xFF8B7A63;
    private static final int LINK = 0xFF2F5FA8;
    private static final int HAVE = 0xFF2E7D32;
    private static final int HOVER = 0x33000000;
    private static final int CHOSEN = 0xFFB8860B;

    private static final String KEY = "cookbook." + PCReferences.MODID + ".";

    // ---- what's open ----
    /** The bookmark open: a category, or null for All Recipes (the first bookmark). */
    private static @Nullable CookbookCategory category = null;
    private static int listPage = 0;
    private static @Nullable Item recipe;
    private static final Deque<Item> history = new ArrayDeque<>();

    /** The recipe open in the book, or null. */
    public static @Nullable Item openRecipe() {
        return recipe;
    }

    /** The page keys, or scrolling: the recipe list's page. */
    public static void turn(int direction) {
        int pages = pages(dishes().size());
        listPage = Math.floorMod(listPage + direction, pages);
    }

    private static int pages(int count) {
        return Math.max(1, (count + ROWS - 1) / ROWS);
    }

    // ---- what a click hits ----

    public sealed interface Hit permits Tab, Row, Prev, Next, Link, Back, Choose {}
    public record Tab(@Nullable CookbookCategory category) implements Hit {}
    public record Row(Item dish) implements Hit {}
    public record Prev() implements Hit {}
    public record Next() implements Hit {}
    public record Link(Item dish) implements Hit {}
    public record Back() implements Hit {}
    public record Choose(Item dish) implements Hit {}

    /** What's at this point (book pixels), or null. */
    public static @Nullable Hit hit(Font font, double x, double y) {
        List<@Nullable CookbookCategory> tabs = tabs();
        for (int i = 0; i < tabs.size(); i++) {
            int tx = TABS_X + i * (TAB_W + TAB_GAP);
            if (x >= tx && x < tx + TAB_W && y >= 0 && y < TABS_H) return new Tab(tabs.get(i));
        }
        List<Item> dishes = dishes();
        int first = listPage * ROWS;
        for (int i = 0; i < ROWS && first + i < dishes.size(); i++) {
            int ry = LIST_TOP + i * ROW_H;
            if (x >= LEFT_X && x < LEFT_X + PAGE_W && y >= ry && y < ry + ROW_H) return new Row(dishes.get(first + i));
        }
        if (y >= FOOTER_Y && y < FOOTER_Y + 10) {
            if (x >= LEFT_X && x < LEFT_X + 12) return new Prev();
            if (x >= LEFT_X + PAGE_W - 12 && x < LEFT_X + PAGE_W) return new Next();
            if (recipe != null && !history.isEmpty() && x >= RIGHT_X && x < RIGHT_X + 40) return new Back();
            if (recipe != null && x >= RIGHT_X + PAGE_W - 56 && x < RIGHT_X + PAGE_W) return new Choose(recipe);
        }
        if (recipe != null) {
            CookbookRecipe open = CookbookRecipe.of(recipe);
            if (open != null) {
                int top = stepsTop(font);
                for (int i = 0; i < open.steps().size(); i++) {
                    int sy = top + i * ROW_H;
                    if (sy + ROW_H > FOOTER_Y) break;
                    if (x >= RIGHT_X && x < RIGHT_X + PAGE_W && y >= sy && y < sy + ROW_H) {
                        ItemStack icon = open.steps().get(i).icon();
                        if (!icon.isEmpty() && CookbookRecipe.of(icon.getItem()) != null && icon.getItem() != recipe) return new Link(icon.getItem());
                    }
                }
            }
        }
        return null;
    }

    /** Does what a click hit (on the client). The screen sends Choose to the server itself. */
    public static void apply(Hit hit) {
        switch (hit) {
            case Tab tab -> {
                category = tab.category();
                listPage = 0;
            }
            case Row row -> {
                recipe = row.dish();
                history.clear();
            }
            case Prev prev -> turn(-1);
            case Next next -> turn(1);
            case Link link -> {
                if (recipe != null) history.push(recipe);
                recipe = link.dish();
            }
            case Back back -> recipe = history.isEmpty() ? recipe : history.pop();
            case Choose choose -> {}
        }
    }

    // ---- drawing ----

    /** Draws the whole book. mouseX/Y in book pixels (-1 when not clickable); chosen: the recipe chosen on the book. */
    public static void draw(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY, @Nullable Identifier chosen) {
        drawTabs(graphics);
        graphics.fill(0, COVER_TOP, WIDTH, TOTAL_HEIGHT, COVER_EDGE);
        graphics.fill(2, COVER_TOP + 2, WIDTH - 2, TOTAL_HEIGHT - 2, COVER);
        paper(graphics, LEFT_X - 2, PAGE_TOP - 4, PAGE_W + 4, PAGE_BOTTOM - PAGE_TOP + 6);
        paper(graphics, RIGHT_X - 2, PAGE_TOP - 4, PAGE_W + 4, PAGE_BOTTOM - PAGE_TOP + 6);
        Hit hover = mouseX < 0 ? null : hit(font, mouseX, mouseY);
        drawList(graphics, font, hover);
        drawRecipe(graphics, font, hover, chosen);
    }

    private static void paper(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PAPER_EDGE);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, PAPER);
    }

    /** The bookmarks in order: All Recipes (null), then each category. */
    private static List<@Nullable CookbookCategory> tabs() {
        List<@Nullable CookbookCategory> tabs = new java.util.ArrayList<>();
        tabs.add(null);
        tabs.addAll(List.of(CookbookCategory.values()));
        return tabs;
    }

    private static ItemStack tabIcon(@Nullable CookbookCategory tab) {
        return tab == null ? new ItemStack(com.mowmaster.projectcookbook.Registry.PCCooking.COOKBOOK.get()) : tab.icon();
    }

    private static Component tabTitle(@Nullable CookbookCategory tab) {
        return tab == null ? Component.translatable(KEY + "all") : tab.title();
    }

    private static List<Item> dishes() {
        return category == null ? CookbookRecipe.allDishes() : CookbookRecipe.dishes(category);
    }

    private static void drawTabs(GuiGraphicsExtractor graphics) {
        List<@Nullable CookbookCategory> tabs = tabs();
        for (int i = 0; i < tabs.size(); i++) {
            boolean on = tabs.get(i) == category;
            int x = TABS_X + i * (TAB_W + TAB_GAP);
            int top = on ? 0 : 3;
            graphics.fill(x, top, x + TAB_W, COVER_TOP + 2, COVER_EDGE);
            graphics.fill(x + 1, top + 1, x + TAB_W - 1, COVER_TOP + 2, on ? TAB_ON : TAB_OFF);
            graphics.item(tabIcon(tabs.get(i)), x + (TAB_W - 16) / 2, top + 3);
        }
    }

    private static void drawList(GuiGraphicsExtractor graphics, Font font, @Nullable Hit hover) {
        List<Item> dishes = dishes();
        int pages = pages(dishes.size());
        if (listPage >= pages) listPage = pages - 1;
        centred(graphics, font, tabTitle(category), LEFT_X + PAGE_W / 2, PAGE_TOP + 2, INK);
        if (dishes.isEmpty()) {
            graphics.textWithWordWrap(font, Component.translatable(KEY + "none"), LEFT_X + 4, LIST_TOP + 4, PAGE_W - 8, FADED, false);
        }
        int first = listPage * ROWS;
        for (int i = 0; i < ROWS && first + i < dishes.size(); i++) {
            Item dish = dishes.get(first + i);
            int y = LIST_TOP + i * ROW_H;
            if (hover instanceof Row row && row.dish() == dish || dish == recipe) graphics.fill(LEFT_X, y, LEFT_X + PAGE_W, y + ROW_H, HOVER);
            ItemStack stack = new ItemStack(dish);
            graphics.item(stack, LEFT_X + 2, y + 1);
            graphics.text(font, clip(font, stack.getHoverName(), PAGE_W - 24), LEFT_X + 21, y + 5, INK, false);
        }
        if (pages > 1) {
            centred(graphics, font, Component.translatable(KEY + "page", listPage + 1, pages), LEFT_X + PAGE_W / 2, FOOTER_Y + 1, FADED);
            graphics.text(font, "<", LEFT_X + 3, FOOTER_Y + 1, hover instanceof Prev ? LINK : INK, false);
            graphics.text(font, ">", LEFT_X + PAGE_W - 8, FOOTER_Y + 1, hover instanceof Next ? LINK : INK, false);
        }
    }

    /** Where the ingredient rows start on the recipe page, under the name, station and servings. */
    private static int stepsTop(Font font) {
        if (recipe == null) return PAGE_TOP;
        int nameLines = Math.min(2, font.split(new ItemStack(recipe).getHoverName(), PAGE_W - 24).size());
        return PAGE_TOP + 2 + Math.max(18, nameLines * 9 + 2) + 22 + 11;
    }

    private static void drawRecipe(GuiGraphicsExtractor graphics, Font font, @Nullable Hit hover, @Nullable Identifier chosen) {
        CookbookRecipe open = recipe == null ? null : CookbookRecipe.of(recipe);
        if (recipe == null || open == null) {
            graphics.textWithWordWrap(font, Component.translatable(KEY + "pick"), RIGHT_X + 4, PAGE_TOP + 4, PAGE_W - 8, FADED, false);
            return;
        }
        // The dish
        ItemStack dish = new ItemStack(recipe);
        graphics.item(dish, RIGHT_X + 2, PAGE_TOP + 2);
        List<FormattedCharSequence> name = font.split(dish.getHoverName(), PAGE_W - 24);
        for (int i = 0; i < Math.min(2, name.size()); i++) graphics.text(font, name.get(i), RIGHT_X + 21, PAGE_TOP + 3 + i * 9, INK, false);
        int y = PAGE_TOP + 2 + Math.max(18, Math.min(2, name.size()) * 9 + 2);
        graphics.text(font, Component.translatable(KEY + "station", open.station().displayName()), RIGHT_X + 3, y, FADED, false);
        graphics.text(font, Component.translatable(KEY + "servings", open.servings()), RIGHT_X + 3, y + 10, FADED, false);
        graphics.text(font, Component.translatable(KEY + "ingredients"), RIGHT_X + 3, y + 22, INK, false);

        // The ingredients: ticked if you carry enough, a link if they have their own recipe
        Player player = Minecraft.getInstance().player;
        int top = stepsTop(font);
        for (int i = 0; i < open.steps().size(); i++) {
            CookbookRecipe.Step step = open.steps().get(i);
            int sy = top + i * ROW_H;
            if (sy + ROW_H > FOOTER_Y) break;
            ItemStack icon = step.icon();
            boolean link = !icon.isEmpty() && CookbookRecipe.of(icon.getItem()) != null && icon.getItem() != recipe;
            if (hover instanceof Link hit && hit.dish() == icon.getItem()) graphics.fill(RIGHT_X, sy, RIGHT_X + PAGE_W, sy + ROW_H, HOVER);
            graphics.item(icon, RIGHT_X + 2, sy + 1);
            Component label = Component.translatable(KEY + "step", step.count(), icon.getHoverName());
            if (!step.key()) label = Component.translatable(KEY + "optional", label);
            int color = link ? LINK : step.key() ? INK : FADED;
            graphics.text(font, clip(font, label, PAGE_W - 34), RIGHT_X + 21, sy + 5, color, false);
            if (player != null && carried(player, step) >= step.count()) graphics.text(font, "✔", RIGHT_X + PAGE_W - 9, sy + 5, HAVE, false);
        }

        // Back, and choosing it to cook
        if (!history.isEmpty()) graphics.text(font, Component.translatable(KEY + "back"), RIGHT_X + 3, FOOTER_Y + 1, hover instanceof Back ? LINK : INK, false);
        boolean isChosen = chosen != null && chosen.equals(BuiltInRegistries.ITEM.getKey(recipe));
        Component choose = Component.translatable(KEY + (isChosen ? "chosen" : "choose"));
        graphics.text(font, choose, RIGHT_X + PAGE_W - 3 - font.width(choose), FOOTER_Y + 1, isChosen ? CHOSEN : hover instanceof Choose ? LINK : INK, false);
    }

    /** How many of a step's ingredient the player carries. */
    private static int carried(Player player, CookbookRecipe.Step step) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && step.ingredient().test(stack)) count += stack.getCount();
        }
        return count;
    }

    /** Ink on paper: centred on x, no shadow. */
    private static void centred(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
        graphics.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    /** Text cut to fit a width, with "..." if it was cut. */
    private static FormattedCharSequence clip(Font font, Component text, int width) {
        if (font.width(text) <= width) return text.getVisualOrderText();
        return net.minecraft.locale.Language.getInstance().getVisualOrder(
                net.minecraft.network.chat.FormattedText.composite(font.substrByWidth(text, width - font.width("...")), net.minecraft.network.chat.FormattedText.of("...")));
    }
}
