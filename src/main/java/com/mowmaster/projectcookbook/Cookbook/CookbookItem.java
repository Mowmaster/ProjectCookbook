package com.mowmaster.projectcookbook.Cookbook;

import com.mowmaster.mowlib.paging.IPageable;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * The cookbook: every recipe a cook knows (CookbookRecipe), under bookmarks (CookbookCategory).
 *   held in either hand    the open page shows at the side of the screen (Client/CookbookHud); the page keys turn it
 *   right-click            opens it for clicking (Client/CookbookScreen): bookmarks, the recipe list, a recipe's page
 *                          (its ingredients link to their own recipes; Back returns), and choosing a recipe to cook
 * The chosen recipe is kept on the book (SELECTED_RECIPE). Right-click a skillet or pot on a stove with the book to follow
 * it there: the next ingredient it wants floats over the cookware (Cooktop.nextIngredient); sneak-right-click to stop.
 * What's open in the book is kept on the client (Client/CookbookBook), so the side view shows what was last opened.
 */
public class CookbookItem extends Item implements IPageable, com.mowmaster.mowlib.reading.IReadableItem {
    public CookbookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) com.mowmaster.projectcookbook.Client.CookbookScreen.open(hand);
        return InteractionResult.SUCCESS;
    }

    /** The recipe chosen in this book (the dish's id), or null. */
    public static @Nullable Identifier selected(ItemStack book) {
        return book.get(PCDataComponents.SELECTED_RECIPE.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        Identifier dish = selected(stack);
        if (dish == null) return;
        net.minecraft.core.registries.BuiltInRegistries.ITEM.get(dish).ifPresent(item -> tooltip.accept(
                Component.translatable("cookbook." + PCReferences.MODID + ".cooking", new ItemStack(item).getHoverName()).withStyle(ChatFormatting.GOLD)));
    }

    // ---- following a recipe at a station (cutting board, mixing bowl...) ----

    private static void message(Player player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("stove." + PCReferences.MODID + "." + key, args));
    }

    /**
     * The recipe chosen in this book, if it's made at this station and the player knows it (server side; tells them
     * otherwise), or null.
     */
    public static @Nullable Identifier chosenFor(Player player, ItemStack book, CookbookRecipe.Station station) {
        Identifier dish = selected(book);
        CookbookRecipe recipe = dish == null ? null : CookbookRecipe.of(dish);
        if (dish == null || recipe == null || !recipe.knownBy(player, dish)) {
            message(player, "guide_choose");
            return null;
        }
        if (recipe.station() != station) {
            message(player, "guide_wrong_station", recipe.station().displayName());
            return null;
        }
        net.minecraft.core.registries.BuiltInRegistries.ITEM.get(dish).ifPresent(item -> message(player, "guide_following", new ItemStack(item).getHoverName()));
        return dish;
    }

    /** A followed recipe was made: the cook's cookbooks that had it chosen let it go. */
    public static void completed(Player player, Identifier dish, ItemStack made) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack book = player.getInventory().getItem(slot);
            if (book.getItem() instanceof CookbookItem && dish.equals(selected(book))) book.remove(PCDataComponents.SELECTED_RECIPE.get());
        }
        message(player, "guide_complete", made.getHoverName());
    }

    // ---- page keys: they turn the book's open pages, which are kept on the client ----

    @Override
    public int getPageCount(ItemStack stack) {
        return 1;
    }

    @Override
    public int getPage(ItemStack stack) {
        return 0;
    }

    @Override
    public void setPage(ItemStack stack, int page) {}

    @Override
    public void turnHeld(ItemStack stack, int direction, Player player) {
        if (player.level().isClientSide()) com.mowmaster.projectcookbook.Client.CookbookBook.turn(direction);
    }

    @Override
    public boolean showsHeldPageMessages(ItemStack stack) {
        return false;
    }

    // ---- choosing a recipe, sent from the screen ----

    /** Chooses a recipe (a dish's id) in the book in this hand, or (empty) clears it. */
    public record Select(boolean offhand, Optional<Identifier> dish) implements CustomPacketPayload {
        public static final Type<Select> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PCReferences.MODID, "cookbook_select"));
        public static final StreamCodec<ByteBuf, Select> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Select::offhand,
                ByteBufCodecs.optional(Identifier.STREAM_CODEC), Select::dish,
                Select::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(Select select, IPayloadContext context) {
            ItemStack book = context.player().getItemInHand(select.offhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            if (!(book.getItem() instanceof CookbookItem)) return;
            CookbookRecipe recipe = select.dish().map(CookbookRecipe::of).orElse(null);
            if (recipe != null && recipe.knownBy(context.player(), select.dish().get())) book.set(PCDataComponents.SELECTED_RECIPE.get(), select.dish().get());
            else book.remove(PCDataComponents.SELECTED_RECIPE.get());
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Select.TYPE, Select.STREAM_CODEC, Select::handle);
    }

    // ---- The reading HUD: held, it reads what the cooking tools read (keeping them as they are) ----

    /** Whether a player holds a cookbook (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().getItem() instanceof CookbookItem || player.getOffhandItem().getItem() instanceof CookbookItem;
    }

    /** The left side is the cookbook's own (Client/CookbookHud): no paper. What it reads goes in the top HUD (compactReadings). */
    @Override
    public com.mowmaster.mowlib.reading.@Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        return null;
    }

    /**
     * What's looked at, as its tool reads it, in the top HUD (Client/CompactHud): a fermenting jar, a pot of a preserve or
     * fruit drying (Preserver's Notebook); a jar of milk or cream, the churn, the press or a set-down cheese wheel (dairy
     * thermometer); a brewing jar, cask or still (hydrometer); a kitchen container (measuring tools). Null when it's none
     * of them.
     */
    public static java.util.@Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compactReadings(Level level, Player player) {
        com.mowmaster.mowlib.reading.ReadingPaper paper = com.mowmaster.projectcookbook.Preserving.PreserversNotebookItem.readTarget(level, player);
        if (paper != null) return com.mowmaster.projectcookbook.Hud.HudLine.fromPaper(paper.lines(), 2);
        paper = com.mowmaster.projectcookbook.Dairy.DairyThermometerItem.readTarget(level, player);
        if (paper != null) return com.mowmaster.projectcookbook.Hud.HudLine.fromPaper(paper.lines(), 2);
        java.util.List<Component> brewing = com.mowmaster.projectcookbook.Brewing.HydrometerItem.compactTarget(level, player);
        if (brewing != null) return brewing.stream().map(com.mowmaster.projectcookbook.Hud.HudLine::of).toList();
        com.mowmaster.projectcookbook.Pantry.PantryContainer container = com.mowmaster.projectcookbook.Pantry.MeasuringToolItem.lookedAt(level, player);
        if (container != null) return com.mowmaster.projectcookbook.Hud.HudLine.fromPaper(com.mowmaster.projectcookbook.Pantry.Pantry.readings(container), 1);
        return null;
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Its own HUD (Client/CookbookHud) has the left side: no paper or tooltip there
        return false;
    }
}
