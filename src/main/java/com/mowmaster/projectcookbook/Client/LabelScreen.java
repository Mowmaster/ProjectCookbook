package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Brewing.LabelItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Writing on a bottle label (LabelItem): a text box, and Done. */
public class LabelScreen extends Screen {
    private final InteractionHand hand;
    private final String current;
    private EditBox text;

    private LabelScreen(InteractionHand hand, String current) {
        super(Component.translatable("screen." + PCReferences.MODID + ".label"));
        this.hand = hand;
        this.current = current;
    }

    public static void open(ItemStack label, InteractionHand hand) {
        Component name = label.get(DataComponents.CUSTOM_NAME);
        Minecraft.getInstance().gui.setScreen(new LabelScreen(hand, name != null ? name.getString() : ""));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 20;
        text = new EditBox(font, x, y, 200, 20, title);
        text.setMaxLength(LabelItem.MAX_LENGTH);
        text.setValue(current);
        addRenderableWidget(text);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> done()).bounds(x, y + 26, 200, 20).build());
        setInitialFocus(text);
    }

    private void done() {
        ClientPacketDistributor.sendToServer(new LabelItem.Write(hand == InteractionHand.OFF_HAND, text.getValue()));
        onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isConfirmation()) {
            done();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.text(font, title, width / 2 - font.width(title) / 2, height / 2 - 34, 0xFFFFFFFF, true);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
