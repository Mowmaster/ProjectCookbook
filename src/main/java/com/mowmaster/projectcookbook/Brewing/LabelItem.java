package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.PCReferences;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A bottle label (BottleLabel). Right-click it to write on it (Client/LabelScreen): the text names it, for free, as an
 * anvil would. Dye it in crafting; craft it with a bottle of a drink to label the bottle.
 */
public class LabelItem extends Item {
    public static final int MAX_LENGTH = 50;

    public LabelItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) com.mowmaster.projectcookbook.Client.LabelScreen.open(player.getItemInHand(hand), hand);
        return InteractionResult.SUCCESS;
    }

    // ---- The text, sent from the screen ----

    /** Writes this on the label in this hand (blank: wipes it). */
    public record Write(boolean offhand, String text) implements CustomPacketPayload {
        public static final Type<Write> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PCReferences.MODID, "write_label"));
        public static final StreamCodec<ByteBuf, Write> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Write::offhand,
                ByteBufCodecs.stringUtf8(MAX_LENGTH), Write::text,
                Write::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(Write write, IPayloadContext context) {
            Player player = context.player();
            ItemStack stack = player.getItemInHand(write.offhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            if (!(stack.getItem() instanceof LabelItem)) return;
            String text = write.text().strip();
            if (text.length() > MAX_LENGTH) text = text.substring(0, MAX_LENGTH);
            if (text.isEmpty()) stack.remove(DataComponents.CUSTOM_NAME);
            else stack.set(DataComponents.CUSTOM_NAME, Component.literal(text));
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Write.TYPE, Write.STREAM_CODEC, Write::handle);
    }
}
