package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Cookbook.CookbookCategory;
import com.mowmaster.projectcookbook.Cookbook.CookbookRecipe;
import com.mowmaster.projectcookbook.Cooking.CookPreference;
import com.mowmaster.projectcookbook.Cooking.CookwareItem;
import com.mowmaster.projectcookbook.Cooking.CookwareType;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCCooking;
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
import net.minecraft.world.item.TooltipFlag;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Draws the cookbook, and says what a click on it hits. Used by the side view (CookbookHud) and the clickable screen
 * (CookbookScreen), so they look the same. Everything is in "book pixels": (0, 0) is the top-left of the bookmarks and
 * the book is WIDTH x TOTAL_HEIGHT; callers move and scale the drawing.
 *
 *   [all][meat][fish]...      "All Recipes", then a bookmark per category, along the top
 *   The list: the bookmark's dishes as icons over both pages (hover one for its name), a spread at a time.
 *   A recipe, first spread: the finished dish and what eating it does (its tooltip) on the left; its ingredients on
 *     the right (those you carry ticked, those with their own recipe a link). Later spreads: its steps, in order, left
 *     page then right. Footer: Back (to the recipe followed here from, or the list), "Find" (outlines nearby containers
 *     holding its ingredients), the page arrows, "Cook this" (choose it, then right-click cookware with the book).
 *
 * What's open (bookmark, list spread, recipe and its spread, the recipes followed to get there) is kept here, so the
 * side view shows whatever was last opened in the screen.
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
    private static final int CONTENT_BOTTOM = FOOTER_Y - 2;

    private static final int TAB_W = 24;
    private static final int TAB_GAP = 2;
    private static final int TABS_X = 12;

    // The list: a grid of icons on each page
    private static final int CELL = 18;
    private static final int COLS = PAGE_W / CELL;
    private static final int GRID_TOP = PAGE_TOP + 14;
    private static final int ROWS = (CONTENT_BOTTOM - GRID_TOP) / CELL;
    private static final int PER_PAGE = COLS * ROWS;
    private static final int PER_SPREAD = PER_PAGE * 2;
    private static final int GRID_X = (PAGE_W - COLS * CELL) / 2;

    // A recipe's rows (ingredients, steps)
    private static final int ROW_H = 18;
    private static final int RIGHT_ROWS_TOP = PAGE_TOP + 14;

    private static final int COVER = 0xFF6B3F1F;
    private static final int COVER_EDGE = 0xFF3F2410;
    private static final int TAB_OFF = 0xFFB89A6A;
    private static final int TAB_ON = 0xFFF3E9D2;
    private static final int PAPER = 0xFFF3E9D2;
    private static final int PAPER_EDGE = 0xFFD8C8A4;
    private static final int SLOT = 0xFFE4D6B6;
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
    private static int listSpread = 0;
    private static @Nullable Item recipe;
    /** The recipe's spread: 0 the dish and its ingredients, 1 on its steps. */
    private static int recipeSpread = 0;
    private static final Deque<Item> history = new ArrayDeque<>();

    /** The recipe open in the book, or null. */
    public static @Nullable Item openRecipe() {
        return recipe;
    }

    /** The page keys, or scrolling: the list's spread, or the open recipe's. */
    public static void turn(int direction) {
        if (recipe != null) recipeSpread = Math.floorMod(recipeSpread + direction, recipeSpreads());
        else listSpread = Math.floorMod(listSpread + direction, listSpreads());
    }

    private static int listSpreads() {
        return Math.max(1, (dishes().size() + PER_SPREAD - 1) / PER_SPREAD);
    }

    /** The dish and ingredients, then as many spreads as its steps take (two pages each). */
    private static int recipeSpreads() {
        CookbookRecipe open = recipe == null ? null : CookbookRecipe.of(recipe);
        if (open == null) return 1;
        int pages = methodPages(Minecraft.getInstance().font, steps(recipe, open)).size();
        return 1 + Math.max(1, (pages + 1) / 2);
    }

    /** Text width beside a step's number and icon. */
    private static final int STEP_TEXT_W = PAGE_W - 36;

    /** A step's height: its text wrapped in full (at least an icon's height). */
    private static int stepHeight(Font font, MethodStep step) {
        return Math.max(STEP_H, font.split(step.text(), STEP_TEXT_W).size() * 9 + 4);
    }

    /** The method laid out on pages: each page the steps that fit down it, every step's text in full. */
    private static List<List<Integer>> methodPages(Font font, List<MethodStep> steps) {
        List<List<Integer>> pages = new ArrayList<>();
        List<Integer> page = new ArrayList<>();
        int y = RIGHT_ROWS_TOP;
        for (int i = 0; i < steps.size(); i++) {
            int height = stepHeight(font, steps.get(i));
            if (!page.isEmpty() && y + height > CONTENT_BOTTOM) {
                pages.add(page);
                page = new ArrayList<>();
                y = RIGHT_ROWS_TOP;
            }
            page.add(i);
            y += height;
        }
        if (!page.isEmpty()) pages.add(page);
        return pages;
    }

    // ---- bookmarks ----

    /** The bookmarks in order: All Recipes (null), then each category. */
    private static List<@Nullable CookbookCategory> tabs() {
        List<@Nullable CookbookCategory> tabs = new ArrayList<>();
        tabs.add(null);
        tabs.addAll(List.of(CookbookCategory.values()));
        return tabs;
    }

    private static ItemStack tabIcon(@Nullable CookbookCategory tab) {
        return tab == null ? new ItemStack(PCCooking.COOKBOOK.get()) : tab.icon();
    }

    private static Component tabTitle(@Nullable CookbookCategory tab) {
        return tab == null ? Component.translatable(KEY + "all") : tab.title();
    }

    private static List<Item> dishes() {
        return category == null ? CookbookRecipe.allDishes(Minecraft.getInstance().player) : CookbookRecipe.dishes(category, Minecraft.getInstance().player);
    }

    // ---- what a click hits ----

    public sealed interface Hit permits Tab, Entry, Prev, Next, Link, Back, Choose, Find {}
    public record Tab(@Nullable CookbookCategory category) implements Hit {}
    public record Entry(Item dish) implements Hit {}
    public record Prev() implements Hit {}
    public record Next() implements Hit {}
    public record Link(Item dish) implements Hit {}
    public record Back() implements Hit {}
    public record Choose(Item dish) implements Hit {}
    /** "Find": outline the containers nearby holding its ingredients (the screen asks the server). */
    public record Find(Item dish) implements Hit {}

    /** What's at this point (book pixels), or null. */
    public static @Nullable Hit hit(Font font, double x, double y) {
        List<@Nullable CookbookCategory> tabs = tabs();
        for (int i = 0; i < tabs.size(); i++) {
            int tx = TABS_X + i * (TAB_W + TAB_GAP);
            if (x >= tx && x < tx + TAB_W && y >= 0 && y < TABS_H) return new Tab(tabs.get(i));
        }
        if (y >= FOOTER_Y && y < FOOTER_Y + 10) {
            if (recipe == null) {
                if (listSpreads() > 1 && x >= LEFT_X && x < LEFT_X + 12) return new Prev();
                if (listSpreads() > 1 && x >= RIGHT_X + PAGE_W - 12 && x < RIGHT_X + PAGE_W) return new Next();
                return null;
            }
            if (x >= LEFT_X && x < LEFT_X + 40) return new Back();
            if (recipeSpread == 0 && x >= LEFT_X + PAGE_W - 40 && x < LEFT_X + PAGE_W) return new Find(recipe);
            if (recipeSpread > 0 && x >= LEFT_X + PAGE_W - 12 && x < LEFT_X + PAGE_W) return new Prev();
            if (recipeSpread < recipeSpreads() - 1 && x >= RIGHT_X && x < RIGHT_X + (recipeSpread == 0 ? 50 : 12)) return new Next();
            if (x >= RIGHT_X + PAGE_W - 56 && x < RIGHT_X + PAGE_W) return new Choose(recipe);
            return null;
        }
        if (recipe == null) {
            Item dish = entryAt(x, y);
            return dish != null ? new Entry(dish) : null;
        }
        CookbookRecipe open = CookbookRecipe.of(recipe);
        if (open == null) return null;
        if (recipeSpread == 0) {
            for (int i = 0; i < open.steps().size(); i++) {
                int sy = RIGHT_ROWS_TOP + i * ROW_H;
                if (sy + ROW_H > CONTENT_BOTTOM) break;
                if (x >= RIGHT_X && x < RIGHT_X + PAGE_W && y >= sy && y < sy + ROW_H) {
                    Item link = linkOf(open.steps().get(i));
                    if (link != null) return new Link(link);
                }
            }
        }
        return null;
    }

    /** The dish whose icon is at this point in the list, or null. */
    private static @Nullable Item entryAt(double x, double y) {
        List<Item> dishes = dishes();
        int first = listSpread * PER_SPREAD;
        for (int page = 0; page < 2; page++) {
            int pageX = (page == 0 ? LEFT_X : RIGHT_X) + GRID_X;
            if (x < pageX || x >= pageX + COLS * CELL || y < GRID_TOP || y >= GRID_TOP + ROWS * CELL) continue;
            int index = first + page * PER_PAGE + (int) ((y - GRID_TOP) / CELL) * COLS + (int) ((x - pageX) / CELL);
            return index < dishes.size() ? dishes.get(index) : null;
        }
        return null;
    }

    /** The dish an ingredient's own recipe makes, if it has one (a link), or null. */
    private static @Nullable Item linkOf(CookbookRecipe.Step step) {
        ItemStack icon = step.icon();
        return !icon.isEmpty() && icon.getItem() != recipe && CookbookRecipe.of(icon.getItem()) != null ? icon.getItem() : null;
    }

    /** Does what a click hit (on the client). The screen sends Choose to the server itself. */
    public static void apply(Hit hit) {
        switch (hit) {
            case Tab tab -> {
                category = tab.category();
                listSpread = 0;
                recipe = null;
                history.clear();
            }
            case Entry entry -> {
                recipe = entry.dish();
                recipeSpread = 0;
                history.clear();
            }
            case Prev prev -> turn(-1);
            case Next next -> turn(1);
            case Link link -> {
                if (recipe != null) history.push(recipe);
                recipe = link.dish();
                recipeSpread = 0;
            }
            case Back back -> {
                recipe = history.isEmpty() ? null : history.pop();
                recipeSpread = 0;
            }
            case Choose choose -> {}
            case Find find -> {}
        }
    }

    /**
     * The tooltip for what's under the mouse (the screen shows it), or null: a dish's name in the list, or an ingredient's
     * whole line on a recipe (cut short on the page when it's long).
     */
    public static @Nullable Component hovered(double x, double y) {
        if (recipe == null) {
            Item dish = entryAt(x, y);
            return dish == null ? null : new ItemStack(dish).getHoverName();
        }
        CookbookRecipe open = CookbookRecipe.of(recipe);
        if (open == null || recipeSpread != 0 || x < RIGHT_X || x >= RIGHT_X + PAGE_W) return null;
        for (int i = 0; i < open.steps().size(); i++) {
            int sy = RIGHT_ROWS_TOP + i * ROW_H;
            if (y >= sy && y < sy + ROW_H) {
                CookbookRecipe.Step step = open.steps().get(i);
                Component label = Component.translatable(KEY + (step.substitutes() ? "step_any" : "step"), step.count(), step.icon(tick()).getHoverName());
                return step.key() ? label : Component.translatable(KEY + "optional", label);
            }
        }
        return null;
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
        CookbookRecipe open = recipe == null ? null : CookbookRecipe.of(recipe);
        if (recipe == null || open == null) {
            recipe = null;
            drawList(graphics, font, hover);
        } else {
            if (recipeSpread >= recipeSpreads()) recipeSpread = 0;
            if (recipeSpread == 0) drawDish(graphics, font, recipe, open, hover);
            else drawSteps(graphics, font, recipe, open);
            drawRecipeFooter(graphics, font, recipe, hover, chosen);
        }
    }

    private static void paper(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PAPER_EDGE);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, PAPER);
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
        int spreads = listSpreads();
        if (listSpread >= spreads) listSpread = spreads - 1;
        centred(graphics, font, tabTitle(category), LEFT_X + PAGE_W / 2, PAGE_TOP + 2, INK);
        centred(graphics, font, Component.translatable(KEY + "count", dishes.size()), RIGHT_X + PAGE_W / 2, PAGE_TOP + 2, FADED);
        if (dishes.isEmpty()) graphics.textWithWordWrap(font, Component.translatable(KEY + "none"), LEFT_X + 4, GRID_TOP + 4, PAGE_W - 8, FADED, false);
        int first = listSpread * PER_SPREAD;
        for (int page = 0; page < 2; page++) {
            int pageX = (page == 0 ? LEFT_X : RIGHT_X) + GRID_X;
            for (int i = 0; i < PER_PAGE; i++) {
                int index = first + page * PER_PAGE + i;
                if (index >= dishes.size()) break;
                int x = pageX + (i % COLS) * CELL, y = GRID_TOP + (i / COLS) * CELL;
                Item dish = dishes.get(index);
                graphics.fill(x, y, x + CELL - 1, y + CELL - 1, SLOT);
                if (hover instanceof Entry entry && entry.dish() == dish) graphics.fill(x, y, x + CELL - 1, y + CELL - 1, HOVER);
                graphics.item(new ItemStack(dish), x + 1, y + 1);
            }
        }
        if (spreads > 1) {
            centred(graphics, font, Component.translatable(KEY + "page", listSpread + 1, spreads), WIDTH / 2, FOOTER_Y + 1, FADED);
            graphics.text(font, "<", LEFT_X + 3, FOOTER_Y + 1, hover instanceof Prev ? LINK : INK, false);
            graphics.text(font, ">", RIGHT_X + PAGE_W - 8, FOOTER_Y + 1, hover instanceof Next ? LINK : INK, false);
        }
    }

    /** First spread: the dish and what it does on the left, its ingredients on the right. */
    private static void drawDish(GuiGraphicsExtractor graphics, Font font, Item item, CookbookRecipe open, @Nullable Hit hover) {
        ItemStack dish = new ItemStack(item);
        // The dish, drawn large
        graphics.pose().pushMatrix();
        graphics.pose().translate(LEFT_X + PAGE_W / 2.0F - 16, PAGE_TOP + 2);
        graphics.pose().scale(2.0F, 2.0F);
        graphics.item(dish, 0, 0);
        graphics.pose().popMatrix();
        int y = PAGE_TOP + 38;
        for (FormattedCharSequence line : font.split(dish.getHoverName(), PAGE_W - 6)) {
            graphics.text(font, line, LEFT_X + PAGE_W / 2 - font.width(line) / 2, y, INK, false);
            y += 9;
        }
        y += 2;
        graphics.text(font, Component.translatable(KEY + "station", open.station().displayName()), LEFT_X + 3, y, FADED, false);
        graphics.text(font, Component.translatable(KEY + "servings", open.servings()), LEFT_X + 3, y + 10, FADED, false);
        y += 22;
        // What eating it does: its tooltip below the name
        for (Component line : effects(dish)) {
            for (FormattedCharSequence part : font.split(line, PAGE_W - 6)) {
                if (y + 9 > CONTENT_BOTTOM) break;
                graphics.text(font, part, LEFT_X + 3, y, INK, false);
                y += 9;
            }
        }

        // The ingredients: ticked if you carry enough, a link if they have their own recipe
        graphics.text(font, Component.translatable(KEY + "ingredients"), RIGHT_X + 3, PAGE_TOP + 2, INK, false);
        Player player = Minecraft.getInstance().player;
        for (int i = 0; i < open.steps().size(); i++) {
            CookbookRecipe.Step step = open.steps().get(i);
            int sy = RIGHT_ROWS_TOP + i * ROW_H;
            if (sy + ROW_H > CONTENT_BOTTOM) break;
            // A step taking any of several items (a tag) shows each in turn, "or similar"
            ItemStack icon = step.icon(tick());
            Item link = linkOf(step);
            if (link != null && hover instanceof Link hit && hit.dish() == link) graphics.fill(RIGHT_X, sy, RIGHT_X + PAGE_W, sy + ROW_H, HOVER);
            graphics.item(icon, RIGHT_X + 2, sy + 1);
            Component label = Component.translatable(KEY + (step.substitutes() ? "step_any" : "step"), step.count(), icon.getHoverName());
            if (!step.key()) label = Component.translatable(KEY + "optional", label);
            graphics.text(font, clip(font, label, PAGE_W - 34), RIGHT_X + 21, sy + 5, link != null ? LINK : step.key() ? INK : FADED, false);
            if (player != null && carried(player, step) >= step.count()) graphics.text(font, "✔", RIGHT_X + PAGE_W - 9, sy + 5, HAVE, false);
        }
        // The liquid it cooks in, after the ingredients
        if (open.liquid().isPresent()) {
            int sy = RIGHT_ROWS_TOP + open.steps().size() * ROW_H;
            if (sy + ROW_H <= CONTENT_BOTTOM) {
                var liquid = open.liquid().get();
                graphics.item(com.mowmaster.projectcookbook.Cooking.Cooktop.liquidItem(liquid.id()), RIGHT_X + 2, sy + 1);
                graphics.text(font, clip(font, Component.translatable(KEY + "liquid", liquid.units(), liquid.name()), PAGE_W - 24), RIGHT_X + 21, sy + 5, INK, false);
            }
        }
    }

    /** What eating it does: its tooltip, without its name. */
    private static List<Component> effects(ItemStack dish) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return List.of();
        List<Component> lines = new ArrayList<>(dish.getTooltipLines(Item.TooltipContext.of(minecraft.level), minecraft.player, TooltipFlag.NORMAL));
        if (!lines.isEmpty()) lines.removeFirst();
        return lines;
    }

    // ---- steps ----

    private static final int STEP_H = 20;

    /** One step of the method: what to use (an icon, or empty) and what to do. */
    private record MethodStep(ItemStack icon, Component text) {}

    /** The method, in order: get the cookware ready, add each ingredient, cook, take it out. */
    private static List<MethodStep> steps(Item dish, CookbookRecipe open) {
        List<MethodStep> steps = new ArrayList<>();
        String station = open.station().getSerializedName();
        steps.add(new MethodStep(stationIcon(open.station()), Component.translatable(KEY + "method.ready." + station)));
        for (CookbookRecipe.Step step : open.steps()) {
            ItemStack icon = step.icon(tick());
            Component text = Component.translatable(KEY + (step.substitutes() ? "method.add_any" : "method.add"), step.count(), icon.getHoverName());
            if (!step.key()) text = Component.translatable(KEY + "optional", text);
            steps.add(new MethodStep(icon, text));
        }
        // The liquid
        open.liquid().ifPresent(liquid -> steps.add(new MethodStep(com.mowmaster.projectcookbook.Cooking.Cooktop.liquidItem(liquid.id()),
                Component.translatable(KEY + "method.pour", liquid.units(), liquid.name()))));
        // How long: food cooked by degrees says which it's best at
        CookPreference preference = open.steps().isEmpty() ? null : CookPreference.of(open.steps().getFirst().icon().typeHolder());
        Component cook = open.station() == CookbookRecipe.Station.CUTTING_BOARD ? Component.translatable(KEY + "method.chop", open.work())
                : open.station() == CookbookRecipe.Station.MIXING_BOWL ? Component.translatable(KEY + "method.mix", open.work())
                : open.station() == CookbookRecipe.Station.HOOK || open.station() == CookbookRecipe.Station.SMOKER ? Component.translatable(KEY + "method.hang")
                : preference != null
                ? Component.translatable(KEY + "method.cook_to", Component.translatable(KEY + "degree." + preference.preferred().getSerializedName()))
                : Component.translatable(KEY + "method.cook");
        steps.add(new MethodStep(ItemStack.EMPTY, cook));
        steps.add(new MethodStep(new ItemStack(dish), Component.translatable(KEY + "method.serve")));
        return steps;
    }

    private static ItemStack stationIcon(CookbookRecipe.Station station) {
        CookwareType type = switch (station) {
            case SKILLET -> CookwareType.PAN;
            case POT -> CookwareType.POT;
            case STOCK_POT -> CookwareType.STOCK_POT;
            default -> null;
        };
        if (station == CookbookRecipe.Station.CUTTING_BOARD) return new ItemStack(PCCooking.CUTTING_BOARD_ITEM.get());
        if (station == CookbookRecipe.Station.MIXING_BOWL) return new ItemStack(PCCooking.MIXING_BOWL_ITEM.get());
        if (type == null) return ItemStack.EMPTY;
        for (var cookware : PCCooking.allCookware()) {
            if (cookware.get() instanceof CookwareItem item && item.type() == type) return new ItemStack(item);
        }
        return ItemStack.EMPTY;
    }

    /** Later spreads: the steps, numbered, down the left page and then the right. */
    private static void drawSteps(GuiGraphicsExtractor graphics, Font font, Item dish, CookbookRecipe open) {
        List<MethodStep> steps = steps(dish, open);
        List<List<Integer>> pages = methodPages(font, steps);
        centred(graphics, font, Component.translatable(KEY + "method"), LEFT_X + PAGE_W / 2, PAGE_TOP + 2, INK);
        for (int side = 0; side < 2; side++) {
            int pageIndex = (recipeSpread - 1) * 2 + side;
            if (pageIndex >= pages.size()) return;
            int pageX = side == 0 ? LEFT_X : RIGHT_X;
            int y = RIGHT_ROWS_TOP;
            for (int index : pages.get(pageIndex)) {
                MethodStep step = steps.get(index);
                List<FormattedCharSequence> lines = font.split(step.text(), STEP_TEXT_W);
                int height = stepHeight(font, step);
                graphics.text(font, (index + 1) + ".", pageX + 2, y + 5, FADED, false);
                if (!step.icon().isEmpty()) graphics.item(step.icon(), pageX + 14, y + 1);
                int textY = y + (lines.size() > 1 ? 1 : 5);
                for (int line = 0; line < lines.size(); line++) graphics.text(font, lines.get(line), pageX + 33, textY + line * 9, INK, false);
                y += height;
            }
        }
    }

    private static void drawRecipeFooter(GuiGraphicsExtractor graphics, Font font, Item dish, @Nullable Hit hover, @Nullable Identifier chosen) {
        graphics.text(font, Component.translatable(KEY + "back"), LEFT_X + 3, FOOTER_Y + 1, hover instanceof Back ? LINK : INK, false);
        int spreads = recipeSpreads();
        if (recipeSpread > 0) graphics.text(font, "<", LEFT_X + PAGE_W - 8, FOOTER_Y + 1, hover instanceof Prev ? LINK : INK, false);
        else {
            Component find = Component.translatable(KEY + "find");
            graphics.text(font, find, LEFT_X + PAGE_W - 3 - font.width(find), FOOTER_Y + 1, hover instanceof Find ? LINK : INK, false);
        }
        if (recipeSpread < spreads - 1) graphics.text(font, ">", RIGHT_X + 3, FOOTER_Y + 1, hover instanceof Next ? LINK : INK, false);
        if (recipeSpread == 0 && spreads > 1) {
            Component method = Component.translatable(KEY + "to_method");
            graphics.text(font, method, RIGHT_X + 12, FOOTER_Y + 1, hover instanceof Next ? LINK : FADED, false);
        }
        boolean isChosen = chosen != null && chosen.equals(BuiltInRegistries.ITEM.getKey(dish));
        Component choose = Component.translatable(KEY + (isChosen ? "chosen" : "choose"));
        graphics.text(font, choose, RIGHT_X + PAGE_W - 3 - font.width(choose), FOOTER_Y + 1, isChosen ? CHOSEN : hover instanceof Choose ? LINK : INK, false);
    }

    /** Game time, for icons that cycle (0 with no level). */
    private static long tick() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null ? minecraft.level.getGameTime() : 0;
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
