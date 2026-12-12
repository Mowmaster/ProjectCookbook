package com.mowmaster.projectcookbook.Apiarist;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A hive's state for the reading HUD's paper, while a player holds a smoker and looks at a hive (or an apiary under
 * one). What we know of hives is only on the server, so the client asks (Request, twice a second;
 * Client/HiveReadingClient) and the server answers with the lines to show (Answer), which wait here for the paper.
 */
public final class HiveReadings {
    private HiveReadings() {}

    private static final double MAX_DISTANCE = 16.0;

    // ---- The last answer (client) ----

    private static @Nullable BlockPos answeredPos;
    private static List<Component> answeredLines = List.of();

    public static List<Component> linesFor(@Nullable BlockPos pos) {
        return pos != null && pos.equals(answeredPos) ? answeredLines : List.of();
    }

    /** The hive or apiary the player is looking at, or null. Works on both sides. */
    public static @Nullable BlockPos lookedAt(Player player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = player.level().getBlockState(pos);
        return state.getBlock() instanceof BeehiveBlock || state.getBlock() instanceof ApiaryBlock ? pos : null;
    }

    /** Whether a player holds a smoker (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().getItem() instanceof SmokerItem || player.getOffhandItem().getItem() instanceof SmokerItem;
    }

    /**
     * The paper's lines for a hive and the apiaries stacked under it, whichever of them is looked at: the hive first (its
     * honey and how it's doing), then each apiary down the stack with its honey. The one being looked at is marked.
     */
    public static List<Component> describe(Level level, BlockPos pos) {
        String key = "hive." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        BlockState state = level.getBlockState(pos);
        BlockPos hive = state.getBlock() instanceof ApiaryBlock ? ApiaryBlock.hiveAbove(level, pos) : pos;
        if (hive == null) {
            // An apiary under no hive
            lines.add(name(Component.translatable("block." + PCReferences.MODID + ".apiary"), true));
            lines.add(Component.translatable(key + "apiary_honey", state.getValue(ApiaryBlock.HONEY), ApiaryBlock.MAX_HONEY).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("apiary." + PCReferences.MODID + ".no_hive").withStyle(ChatFormatting.RED));
            return lines;
        }
        // The hive
        BlockState hiveState = level.getBlockState(hive);
        lines.add(name(hiveState.getBlock().getName(), hive.equals(pos)));
        lines.add(Component.translatable(key + "honey", hiveState.getValue(BeehiveBlock.HONEY_LEVEL), BeehiveBlock.MAX_HONEY_LEVELS).withStyle(ChatFormatting.GOLD));
        lines.addAll(HiveConditions.of(level, hive).describe());
        HiveRecords.Hive record = HiveRecords.get(level, hive);
        long smokeLeft = record != null ? record.smokedUntil() - level.getGameTime() : 0;
        if (smokeLeft > 0) lines.add(Component.translatable(key + "smoked", smokeLeft / 20).withStyle(ChatFormatting.AQUA));
        else if (!Smokable.campfireSmoked(level, hive)) lines.add(Component.translatable(key + "not_smoked").withStyle(ChatFormatting.YELLOW));
        // Its apiaries, top to bottom
        BlockPos at = hive.below();
        for (int i = 1; i <= ApiaryBlock.MAX_STACK; i++) {
            BlockState apiary = level.getBlockState(at);
            if (!(apiary.getBlock() instanceof ApiaryBlock)) break;
            lines.add(name(Component.translatable(key + "apiary_n", i), at.equals(pos)).copy()
                    .append(Component.translatable(key + "apiary_n_honey", apiary.getValue(ApiaryBlock.HONEY), ApiaryBlock.MAX_HONEY).withStyle(ChatFormatting.GOLD)));
            at = at.below();
        }
        return lines;
    }

    /**
     * The top HUD's lines for a hive or apiary (Hud: compact): its honey (the client has it), and whether the hive's been
     * smoked (from the server's answer, once it's come).
     */
    public static List<com.mowmaster.projectcookbook.Hud.HudLine> compact(Level level, BlockPos pos) {
        String key = "hive." + PCReferences.MODID + ".";
        List<com.mowmaster.projectcookbook.Hud.HudLine> lines = new ArrayList<>();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ApiaryBlock) {
            lines.add(com.mowmaster.projectcookbook.Hud.HudLine.of(Component.translatable(key + "apiary_honey", state.getValue(ApiaryBlock.HONEY), ApiaryBlock.MAX_HONEY).withStyle(ChatFormatting.GOLD)));
        } else if (state.hasProperty(BeehiveBlock.HONEY_LEVEL)) {
            lines.add(com.mowmaster.projectcookbook.Hud.HudLine.of(Component.translatable(key + "honey", state.getValue(BeehiveBlock.HONEY_LEVEL), BeehiveBlock.MAX_HONEY_LEVELS).withStyle(ChatFormatting.GOLD)));
        }
        for (Component line : linesFor(pos)) {
            if (line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translatable
                    && (translatable.getKey().equals(key + "smoked") || translatable.getKey().equals(key + "not_smoked"))) {
                // Just "Smoked" or "Not smoked" here (the paper has the seconds left and the warning)
                boolean smoked = translatable.getKey().equals(key + "smoked");
                lines.add(com.mowmaster.projectcookbook.Hud.HudLine.of(Component.translatable(key + (smoked ? "compact_smoked" : "compact_not_smoked"))
                        .withStyle(smoked ? ChatFormatting.AQUA : ChatFormatting.YELLOW)));
            }
        }
        return lines;
    }

    /** A block's name in the list: marked (yellow, with an arrow) if it's the one looked at. */
    private static Component name(Component name, boolean lookedAt) {
        return lookedAt ? Component.literal("\u25B6 ").append(name).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                : name.copy().withStyle(ChatFormatting.WHITE);
    }

    // ---- Payloads ----

    public record Request(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PCReferences.MODID, "hive_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Request::pos, Request::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(Request request, IPayloadContext context) {
            Player player = context.player();
            BlockPos pos = request.pos();
            if (!isHeld(player) || player.distanceToSqr(Vec3.atCenterOf(pos)) > MAX_DISTANCE * MAX_DISTANCE || !player.level().isLoaded(pos)) return;
            BlockState state = player.level().getBlockState(pos);
            if (!(state.getBlock() instanceof BeehiveBlock) && !(state.getBlock() instanceof ApiaryBlock)) return;
            context.reply(new Answer(pos, describe(player.level(), pos)));
        }
    }

    public record Answer(BlockPos pos, List<Component> lines) implements CustomPacketPayload {
        public static final Type<Answer> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PCReferences.MODID, "hive_answer"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Answer> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Answer::pos,
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(32)), Answer::lines,
                Answer::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(Answer answer, IPayloadContext context) {
            answeredPos = answer.pos();
            answeredLines = List.copyOf(answer.lines());
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Request.TYPE, Request.STREAM_CODEC, Request::handle);
        registrar.playToClient(Answer.TYPE, Answer.STREAM_CODEC, Answer::handle);
    }
}
