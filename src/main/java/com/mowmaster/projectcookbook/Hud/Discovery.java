package com.mowmaster.projectcookbook.Hud;

import com.mowmaster.projectcookbook.Cookbook.CookbookItem;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Whether a player has found the mod yet (projectcookbook:discovered): once they've held the cookbook (opening it means
 * holding it) or one of its tools, or crafted one. Until then the mod keeps quiet: no extra tooltip lines
 * (Client/PCTooltipEvents) and no creative tabs (PCCreativeTabs, rebuilt by Client/DiscoveryClient when it changes).
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class Discovery {
    private Discovery() {}

    /** This client's player has found the mod (set by Client/DiscoveryClient; the creative tabs read it). */
    public static volatile boolean clientDiscovered;

    public static boolean isDiscovered(Player player) {
        Boolean found = player.getExistingDataOrNull(PCAttachments.DISCOVERED);
        return found != null && found;
    }

    /**
     * Whether what broke a block is a player who has found the mod: our seeds, cuttings and saplings only drop for them
     * (not for leaves decaying, or anything else breaking it).
     */
    public static boolean foundBy(net.minecraft.world.entity.@org.jspecify.annotations.Nullable Entity breaker) {
        return breaker instanceof Player player && isDiscovered(player);
    }

    /** Whether holding or crafting this finds the mod: the cookbook, or a tool with readings. */
    public static boolean reveals(ItemStack stack) {
        return stack.getItem() instanceof CookbookItem || stack.getItem() instanceof IToolHud;
    }

    public static void discover(ServerPlayer player) {
        if (isDiscovered(player)) return;
        player.setData(PCAttachments.DISCOVERED, true);
        player.syncData(PCAttachments.DISCOVERED);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || isDiscovered(player)) return;
        if (reveals(player.getMainHandItem()) || reveals(player.getOffhandItem())) discover(player);
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && reveals(event.getCrafting())) discover(player);
    }
}
