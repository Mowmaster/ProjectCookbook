package com.mowmaster.projectcookbook.Skills;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Skill levels and what they do. A skill has 15 levels (0 to 14), shown as a mastery tier with 1 to 3 stars
 * (Novice, Apprentice, Journeyman, Expert, Master), one step per quality grade. What a skill makes is capped at quality
 * level (skill level + 2): a Novice makes up to Poor 3 stars (what basic tools give anyway), a Master 1 star can reach
 * Masterwork 3 stars. Equipment still caps it too (quality tools), so the best food needs both.
 */
public final class Skills {
    private Skills() {}

    public static final int MAX_LEVEL = QualityTier.MAX_LEVEL;
    /** The quality cap is this many grades above the skill level. */
    public static final int CAP_HEAD_START = 2;

    private static final String[] TIERS = {"novice", "apprentice", "journeyman", "expert", "master"};

    /** Experience needed to go from a level to the next: 40, then growing (about 8,500 in all to Master 3 stars). */
    public static int xpForNext(int level) {
        return Math.round(40.0F * (float) Math.pow(level + 1, 1.5));
    }

    /** Total experience to reach a level. */
    public static int xpToReach(int level) {
        int total = 0;
        for (int i = 0; i < level; i++) total += xpForNext(i);
        return total;
    }

    public static int levelFor(int xp) {
        int level = 0;
        while (level < MAX_LEVEL && xp >= xpToReach(level + 1)) level++;
        return level;
    }

    /** How far through the current level (0 to 1; 1 at the top level). */
    public static float progress(int xp) {
        int level = levelFor(xp);
        if (level >= MAX_LEVEL) return 1.0F;
        return (float) (xp - xpToReach(level)) / xpForNext(level);
    }

    /** "Journeyman ★★☆". */
    public static MutableComponent tierName(int level) {
        int tier = Math.min(TIERS.length - 1, level / QualityTier.GRADES);
        int stars = level % QualityTier.GRADES + 1;
        return Component.translatable("skill." + PCReferences.MODID + ".tier." + TIERS[tier])
                .append(" " + "★".repeat(stars) + "☆".repeat(QualityTier.GRADES - stars));
    }

    public static SkillData data(Player player) {
        return player.getData(PCAttachments.SKILLS);
    }

    public static int level(Player player, Skill skill) {
        return data(player).level(skill);
    }

    /** The best quality this player makes with a skill. */
    public static int qualityCap(Player player, Skill skill) {
        return Math.min(QualityTier.MAX_LEVEL, level(player, skill) + CAP_HEAD_START);
    }

    /** Lowers a made item's quality to what the player's skill allows. Returns the same stack. */
    public static ItemStack cap(ItemStack stack, Player player, Skill skill) {
        if (stack.isEmpty() || !stack.has(PCDataComponents.QUALITY.get())) return stack;
        int cap = qualityCap(player, skill);
        if (QualityHelper.getLevel(stack) > cap) QualityHelper.withLevel(stack, cap);
        return stack;
    }

    /** Gives experience (server side); says so on a new level. */
    public static void award(Player player, Skill skill, int amount) {
        if (amount <= 0 || !(player instanceof ServerPlayer serverPlayer)) return;
        SkillData data = data(player);
        int before = data.level(skill);
        data.setXp(skill, data.xp(skill) + amount);
        int after = data.level(skill);
        player.syncData(PCAttachments.SKILLS);
        if (after > before) {
            serverPlayer.sendSystemMessage(Component.translatable("skill." + PCReferences.MODID + ".level_up", skill.displayName(), tierName(after).withStyle(ChatFormatting.GOLD))
                    .withStyle(ChatFormatting.GREEN));
            serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.4F);
        }
    }

    /** Sets a skill to the start of a level (commands). */
    public static void setLevel(Player player, Skill skill, int level) {
        data(player).setXp(skill, xpToReach(Math.clamp(level, 0, MAX_LEVEL)));
        player.syncData(PCAttachments.SKILLS);
    }
}
