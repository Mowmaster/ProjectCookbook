package com.mowmaster.projectcookbook.Cookbook;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Global loot modifier (projectcookbook:regional_cookbooks, data/projectcookbook/loot_modifiers): adds a regional cookbook
 * to a chest's loot (its condition says which chests, and how often). Opened by a player, only one teaching recipes
 * they haven't learned (none if they know them all); filled any other way (a hopper minecart, a loot generator), any.
 */
public class RegionalCookbookLoot extends LootModifier {
    public static final MapCodec<RegionalCookbookLoot> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, RegionalCookbookLoot::new));

    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PCReferences.MODID);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<RegionalCookbookLoot>> TYPE = SERIALIZERS.register("regional_cookbooks", () -> CODEC);

    public static void register(IEventBus eventBus) {
        SERIALIZERS.register(eventBus);
    }

    public RegionalCookbookLoot(Optional<Holder<LootItemCondition>> condition, int priority) {
        super(condition, priority);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        Entity opener = context.getOptional(LootContextParams.THIS_ENTITY);
        List<RegionalCookbookItem> books = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof RegionalCookbookItem book)) continue;
            // A player already knowing its recipes doesn't find it again
            if (opener instanceof Player player && CookbookKnowledge.of(player).groups().contains(book.group())) continue;
            books.add(book);
        }
        if (!books.isEmpty()) generatedLoot.add(new ItemStack(books.get(context.getRandom().nextInt(books.size()))));
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return TYPE.get();
    }
}
