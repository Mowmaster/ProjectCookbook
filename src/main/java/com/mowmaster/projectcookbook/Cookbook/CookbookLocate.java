package com.mowmaster.projectcookbook.Cookbook;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlockEntity;
import com.mowmaster.projectcookbook.Pantry.PantryContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.List;

/**
 * "Find ingredients" in the cookbook: the client asks for a recipe (Locate), the server looks through the containers
 * within RADIUS blocks of the player (anything with an item handler, kitchen containers, cabinets and counters) for
 * any of its ingredients, and answers with where they are (Found), which the client outlines for a while
 * (Client/CookbookClient, MowLib's TimedOutlines).
 */
public final class CookbookLocate {
    private CookbookLocate() {}

    public static final int RADIUS = 12;
    private static final int MAX_FOUND = 64;

    public record Locate(Identifier dish) implements CustomPacketPayload {
        public static final Type<Locate> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PCReferences.MODID, "cookbook_locate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Locate> STREAM_CODEC = StreamCodec.composite(Identifier.STREAM_CODEC, Locate::dish, Locate::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(Locate locate, IPayloadContext context) {
            Player player = context.player();
            if (!(player.level() instanceof ServerLevel level)) return;
            if (!(player.getMainHandItem().getItem() instanceof CookbookItem) && !(player.getOffhandItem().getItem() instanceof CookbookItem)) return;
            CookbookRecipe recipe = CookbookRecipe.of(locate.dish());
            if (recipe == null) return;
            context.reply(new Found(find(level, player.blockPosition(), recipe)));
        }
    }

    public record Found(List<BlockPos> places) implements CustomPacketPayload {
        public static final Type<Found> TYPE = new Type<>(Identifier.fromNamespaceAndPath(PCReferences.MODID, "cookbook_found"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Found> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_FOUND)), Found::places, Found::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(Found found, IPayloadContext context) {
            com.mowmaster.projectcookbook.Client.CookbookClient.showFound(found.places());
        }
    }

    /** The containers near here holding any of the recipe's ingredients. */
    private static List<BlockPos> find(ServerLevel level, BlockPos center, CookbookRecipe recipe) {
        List<BlockPos> found = new ArrayList<>();
        int minX = SectionPos.blockToSectionCoord(center.getX() - RADIUS), maxX = SectionPos.blockToSectionCoord(center.getX() + RADIUS);
        int minZ = SectionPos.blockToSectionCoord(center.getZ() - RADIUS), maxZ = SectionPos.blockToSectionCoord(center.getZ() + RADIUS);
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity blockEntity : List.copyOf(chunk.getBlockEntities().values())) {
                    BlockPos pos = blockEntity.getBlockPos();
                    if (Math.abs(pos.getX() - center.getX()) > RADIUS || Math.abs(pos.getY() - center.getY()) > RADIUS
                            || Math.abs(pos.getZ() - center.getZ()) > RADIUS) continue;
                    if (holds(level, blockEntity, recipe)) found.add(pos.immutable());
                    if (found.size() >= MAX_FOUND) return found;
                }
            }
        }
        return found;
    }

    private static boolean holds(ServerLevel level, BlockEntity blockEntity, CookbookRecipe recipe) {
        if (blockEntity instanceof PantryContainer container) {
            return container.contents().item().map(item -> wanted(recipe, new ItemStack(item))).orElse(false);
        }
        if (blockEntity instanceof KitchenFurnitureBlockEntity furniture) {
            for (ItemStack stack : furniture.slots()) if (wanted(recipe, stack)) return true;
            return false;
        }
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, blockEntity.getBlockPos(), null);
        if (handler == null) return false;
        for (int slot = 0; slot < handler.size(); slot++) {
            ItemResource resource = handler.getResource(slot);
            if (!resource.isEmpty() && handler.getAmountAsLong(slot) > 0 && wanted(recipe, resource.toStack())) return true;
        }
        return false;
    }

    private static boolean wanted(CookbookRecipe recipe, ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (CookbookRecipe.Step step : recipe.steps()) if (step.ingredient().test(stack)) return true;
        return false;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(Locate.TYPE, Locate.STREAM_CODEC, Locate::handle);
        registrar.playToClient(Found.TYPE, Found.STREAM_CODEC, Found::handle);
    }
}
