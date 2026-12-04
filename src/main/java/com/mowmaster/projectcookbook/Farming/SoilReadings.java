package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Soil info for the reading HUD's paper. Soil is only on the server, so while a player holds the Guide to Farming or a
 * Cookbook hoe and looks at farmland or a crop, the client asks (Request, twice a second; Client/SoilReadingClient) and
 * the server answers with the lines to show (Answer, from Soil.describe), which wait here for the paper to read.
 */
public final class SoilReadings {
    private SoilReadings() {}

    private static final String VERSION = "1";
    /** Furthest a player can ask about (blocks). */
    private static final double MAX_DISTANCE = 16.0;

    // ---- The last answer (client) ----

    private static @Nullable BlockPos answeredPos;
    private static List<Component> answeredLines = List.of();

    /** The lines for a farmland position, if the server has answered about it. */
    public static List<Component> linesFor(@Nullable BlockPos farmland) {
        return farmland != null && farmland.equals(answeredPos) ? answeredLines : List.of();
    }

    /** The farmland the player is looking at (or under the crop they're looking at), or null. Works on both sides. */
    public static @Nullable BlockPos lookedAtFarmland(Player player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) return null;
        return Soil.farmlandAt(player.level(), blockHit.getBlockPos());
    }

    /** What the soil HUD asks the server about: a log being looked at (its tree), or the farmland (lookedAtFarmland). */
    public static @Nullable BlockPos lookedAtReadable(Player player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && com.mowmaster.projectcookbook.Arborist.Trees.isLog(player.level().getBlockState(blockHit.getBlockPos()))) {
            return blockHit.getBlockPos();
        }
        return lookedAtFarmland(player);
    }

    /** What the paper shows for the block being looked at: a compost bin's state (the client has it), or the soil. */
    public static List<Component> lookedAtLines(Player player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && player.level().getBlockEntity(blockHit.getBlockPos()) instanceof CompostBinBlockEntity bin) {
            return bin.statusLines();
        }
        return linesFor(lookedAtReadable(player));
    }

    /** Whether a player holds something that reads soil (the guide, or a Cookbook hoe). */
    public static boolean readsSoil(Player player) {
        return GuideToFarmingItem.isHeld(player) || player.getMainHandItem().getItem() instanceof CookbookHoeItem || player.getOffhandItem().getItem() instanceof CookbookHoeItem
                || player.getMainHandItem().getItem() instanceof WateringCanItem
                || player.getMainHandItem().getItem() instanceof com.mowmaster.projectcookbook.Arborist.CookbookAxeItem;
    }

    // ---- Payloads ----

    public record Request(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PCReferences.MODID, "soil_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Request::pos, Request::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(Request request, IPayloadContext context) {
            Player player = context.player();
            BlockPos pos = request.pos();
            if (!readsSoil(player) || player.distanceToSqr(Vec3.atCenterOf(pos)) > MAX_DISTANCE * MAX_DISTANCE || !player.level().isLoaded(pos)) return;
            context.reply(new Answer(pos, Soil.describe(player.level(), pos, player)));
        }
    }

    public record Answer(BlockPos pos, List<Component> lines) implements CustomPacketPayload {
        public static final Type<Answer> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PCReferences.MODID, "soil_answer"));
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
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(Request.TYPE, Request.STREAM_CODEC, Request::handle);
        registrar.playToClient(Answer.TYPE, Answer.STREAM_CODEC, Answer::handle);
    }
}
