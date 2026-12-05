package com.mowmaster.projectcookbook.Apiarist;

import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * How a hive is doing, for its honey's quality and how much a harvest gives (ApiaristEvents): the flowers around it
 * (one kind for a flower honey: the more of it the better; mixed: the more kinds the better), sky over it (good), how
 * open it is (air on more of its sides and top is better), a storm (bad: the bees are angry whatever you do), monsters
 * near it (bad), how well cared for its tagged bees are (good), and whether it's smoked (by a campfire under it or a smoker; not smoked, the bees come out angry).
 */
public record HiveConditions(@Nullable Identifier flower, int flowerCount, int kinds, boolean sky, int openSides,
                             boolean storm, int monsters, boolean campfire, boolean smoked, int bees, int capacity, boolean sluggish, float care) {
    public static final int FLOWER_RADIUS = 5;
    public static final int MONSTER_RADIUS = 8;

    public static HiveConditions of(Level level, BlockPos pos) {
        Identifier flower = HiveRecords.dominantFlower(level, pos);
        Block flowerBlock = flower != null ? BuiltInRegistries.BLOCK.getValue(flower) : null;
        Set<Block> kinds = new HashSet<>();
        int count = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-FLOWER_RADIUS, -2, -FLOWER_RADIUS), pos.offset(FLOWER_RADIUS, 2, FLOWER_RADIUS))) {
            BlockState state = level.getBlockState(at);
            if (!state.is(BlockTags.FLOWERS)) continue;
            kinds.add(state.getBlock());
            if (state.getBlock() == flowerBlock) count++;
        }
        int open = 0;
        for (Direction direction : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP}) {
            if (level.getBlockState(pos.relative(direction)).isAir()) open++;
        }
        int monsters = level.getEntitiesOfClass(Monster.class, new AABB(pos).inflate(MONSTER_RADIUS)).size();
        boolean campfire = CampfireBlock.isSmokeyPos(level, pos);
        boolean smoked = campfire || HiveRecords.isSmokedBySmoker(level, pos);
        int bees = level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.BeehiveBlockEntity hive ? hive.getOccupantCount() : 0;
        int capacity = ExpandedHiveBlockEntity.BASE_CAPACITY;
        boolean sluggish = false;
        if (level.getBlockEntity(pos) instanceof ExpandedHiveBlockEntity expanded) {
            capacity = expanded.capacity();
            sluggish = expanded.isSluggish();
        }
        return new HiveConditions(flower, count, kinds.size(), level.canSeeSky(pos.above()), open, level.isThundering() && level.isRainingAt(pos.above()),
                monsters, campfire, smoked, bees, capacity, sluggish, HiveRecords.averageCare(level, pos));
    }

    /** Whether the bees come out angry when it's harvested. */
    public boolean angry() {
        return storm || !smoked;
    }

    /** Whether all's well enough for an Apiarist's extra honey and combs (smoked, no storm, no monsters). */
    public boolean calm() {
        return smoked && !storm && monsters == 0;
    }

    /** The honey's quality before the harvester's skill caps it. */
    public int quality() {
        int base = flower != null ? flowerCount / 3 : Math.max(kinds - 1, 0);
        base = Math.min(base, AnimalCare.MAX_QUALITY);
        if (sky) base++;
        if (openSides >= 4) base++;
        else if (openSides <= 1) base--;
        if (storm) base -= 2;
        if (monsters > 0) base--;
        if (!smoked) base -= 2;
        // Well cared-for (tagged) bees make better honey: up to 2 levels more
        if (care >= 0) base += Math.round(care / 4.0F);
        return Mth.clamp(base, 0, AnimalCare.MAX_QUALITY + 2);
    }

    /** A report of it (when it's smoked with a smoker). */
    public List<Component> describe() {
        String key = "hive." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(flower != null
                ? Component.translatable(key + "flower", FlowerHoney.flowerName(flower), flowerCount).withStyle(ChatFormatting.GOLD)
                : Component.translatable(key + "wildflower", kinds).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(key + "open", openSides, sky ? Component.translatable(key + "sky") : Component.translatable(key + "no_sky"))
                .withStyle(sky && openSides >= 4 ? ChatFormatting.GREEN : openSides <= 1 ? ChatFormatting.RED : ChatFormatting.GRAY));
        if (storm) lines.add(Component.translatable(key + "storm").withStyle(ChatFormatting.RED));
        if (monsters > 0) lines.add(Component.translatable(key + "monsters", monsters).withStyle(ChatFormatting.RED));
        if (campfire) lines.add(Component.translatable(key + "campfire").withStyle(ChatFormatting.YELLOW));
        if (sluggish) lines.add(Component.translatable(key + "sluggish").withStyle(ChatFormatting.RED));
        lines.add(Component.translatable(key + "bees", bees, capacity).withStyle(ChatFormatting.GRAY));
        if (care >= 0) lines.add(Component.translatable(key + "care", com.mowmaster.projectcookbook.Quality.QualityTier.describe(Math.round(care))).withStyle(ChatFormatting.GRAY));
        return lines;
    }
}
