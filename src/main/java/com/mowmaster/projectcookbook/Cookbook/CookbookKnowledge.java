package com.mowmaster.projectcookbook.Cookbook;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The cookbook recipes a player has unlocked beyond those every cook knows (player attachment, kept through death and
 * synced to them): whole groups, from regional cookbooks (RegionalCookbookItem: "italian"), and single recipes, from
 * recipe pages (later: achievements). A locked recipe isn't in their cookbook at all, can't be followed, and isn't
 * cooked by a pot that isn't following it.
 */
public record CookbookKnowledge(Set<String> groups, Set<Identifier> recipes) {
    public static final CookbookKnowledge NONE = new CookbookKnowledge(Set.of(), Set.of());

    public static final Codec<CookbookKnowledge> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().optionalFieldOf("groups", List.of()).forGetter(k -> List.copyOf(k.groups())),
            Identifier.CODEC.listOf().optionalFieldOf("recipes", List.of()).forGetter(k -> List.copyOf(k.recipes()))
    ).apply(instance, (groups, recipes) -> new CookbookKnowledge(Set.copyOf(groups), Set.copyOf(recipes))));
    public static final StreamCodec<RegistryFriendlyByteBuf, CookbookKnowledge> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public static CookbookKnowledge of(Player player) {
        return player.getData(PCAttachments.COOKBOOK_KNOWLEDGE);
    }

    /** Whether a player knows a recipe: every cook does, or they've unlocked its group or it. */
    public static boolean knows(Player player, Identifier dish, CookbookRecipe recipe) {
        if (recipe.unlock().isEmpty()) return true;
        CookbookKnowledge knowledge = of(player);
        return knowledge.groups().contains(recipe.unlock().get()) || knowledge.recipes().contains(dish);
    }

    /** Unlocks a group (server side). False if they already had it. */
    public static boolean learnGroup(Player player, String group) {
        CookbookKnowledge knowledge = of(player);
        if (knowledge.groups().contains(group)) return false;
        Set<String> groups = new HashSet<>(knowledge.groups());
        groups.add(group);
        player.setData(PCAttachments.COOKBOOK_KNOWLEDGE, new CookbookKnowledge(Set.copyOf(groups), knowledge.recipes()));
        player.syncData(PCAttachments.COOKBOOK_KNOWLEDGE);
        return true;
    }

    /** Unlocks a single recipe (server side). False if they already knew it. */
    public static boolean learnRecipe(Player player, Identifier dish) {
        CookbookKnowledge knowledge = of(player);
        if (knowledge.recipes().contains(dish)) return false;
        Set<Identifier> recipes = new HashSet<>(knowledge.recipes());
        recipes.add(dish);
        player.setData(PCAttachments.COOKBOOK_KNOWLEDGE, new CookbookKnowledge(knowledge.groups(), Set.copyOf(recipes)));
        player.syncData(PCAttachments.COOKBOOK_KNOWLEDGE);
        return true;
    }
}
