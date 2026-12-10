package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Cookbook.CookbookItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.Optional;

/**
 * The cookbook opened for clicking (right-click it): bookmarks, the recipe list (icons, named on hover; scroll or the
 * arrows for its spreads), a recipe's spreads (scroll or the arrows), its ingredients' own recipes and Back, and "Cook this" to choose it (sent to the server: the book in
 * this hand keeps it; click again to un-choose). Drawn by CookbookBook, as the side view is. The game keeps running.
 */
public class CookbookScreen extends Screen {
    private final InteractionHand hand;
    private int left;
    private int top;

    public CookbookScreen(InteractionHand hand) {
        super(net.minecraft.network.chat.Component.translatable("item.projectcookbook.cookbook"));
        this.hand = hand;
    }

    public static void open(InteractionHand hand) {
        Minecraft.getInstance().gui.setScreen(new CookbookScreen(hand));
    }

    @Override
    protected void init() {
        left = (width - CookbookBook.WIDTH) / 2;
        top = (height - CookbookBook.TOTAL_HEIGHT) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private ItemStack book() {
        return minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getItemInHand(hand);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        ItemStack book = book();
        if (!(book.getItem() instanceof CookbookItem)) {
            onClose();
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(left, top);
        CookbookBook.draw(graphics, font, mouseX - left, mouseY - top, CookbookItem.selected(book));
        graphics.pose().popMatrix();
        // A dish's name over its icon in the list
        net.minecraft.network.chat.Component hovered = CookbookBook.hovered(mouseX - left, mouseY - top);
        if (hovered != null) graphics.setTooltipForNextFrame(hovered, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        CookbookBook.Hit hit = CookbookBook.hit(font, event.x() - left, event.y() - top);
        if (hit == null) return super.mouseClicked(event, doubleClick);
        if (hit instanceof CookbookBook.Choose choose) {
            var dish = BuiltInRegistries.ITEM.getKey(choose.dish());
            boolean already = dish.equals(CookbookItem.selected(book()));
            ClientPacketDistributor.sendToServer(new CookbookItem.Select(hand == InteractionHand.OFF_HAND, already ? Optional.empty() : Optional.of(dish)));
        }
        if (hit instanceof CookbookBook.Find find) {
            ClientPacketDistributor.sendToServer(new com.mowmaster.projectcookbook.Cookbook.CookbookLocate.Locate(BuiltInRegistries.ITEM.getKey(find.dish())));
        }
        CookbookBook.apply(hit);
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1.0F));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) CookbookBook.turn(scrollY > 0 ? -1 : 1);
        return true;
    }
}
