package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCFarming;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * A compost bag: holds compost like a bundle (right-click compost onto it, or it onto compost, in an inventory; right-
 * click it onto an empty slot to take a stack back out). How much a player can put in is 100 per Farming level (at
 * least 100), but anyone can use what's in it: right-click farmland to work one into that block, or hold it in the off
 * hand while using a Cookbook hoe to spread it over the hoe's area. It can be dyed.
 */
public class CompostBagItem extends Item {
    public static final int PER_LEVEL = 100;
    /** For the fullness bar (the most any player can fill one). */
    private static final int MOST = PER_LEVEL * Skills.MAX_LEVEL;

    public CompostBagItem(Properties properties) {
        super(properties);
    }

    public static CompostBagContents contents(ItemStack bag) {
        return bag.getOrDefault(PCDataComponents.COMPOST_BAG.get(), CompostBagContents.EMPTY);
    }

    public static void setContents(ItemStack bag, CompostBagContents contents) {
        if (contents.isEmpty()) bag.remove(PCDataComponents.COMPOST_BAG.get());
        else bag.set(PCDataComponents.COMPOST_BAG.get(), contents);
    }

    /** How much compost this player can fill a bag up to. */
    public static int capacity(Player player) {
        return PER_LEVEL * Math.max(1, Skills.level(player, Skill.FARMING));
    }

    /** Puts as much of a compost stack into the bag as this player can. Returns how many went in. */
    private static int insert(ItemStack bag, ItemStack compost, Player player) {
        CompostBagContents contents = contents(bag);
        int room = capacity(player) - contents.total();
        int count = Math.min(room, compost.getCount());
        if (count <= 0) return 0;
        setContents(bag, contents.add(CompostItem.contents(compost), count));
        compost.shrink(count);
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        return count;
    }

    /** Takes a stack (up to 64 of the next kind) out of the bag, or empty. */
    private static ItemStack takeStack(ItemStack bag, Player player) {
        CompostBagContents contents = contents(bag);
        CompostContents next = contents.next();
        if (next == null) return ItemStack.EMPTY;
        int count = Math.min(64, contents.nextCount());
        setContents(bag, contents.remove(count));
        ItemStack compost = new ItemStack(PCFarming.COMPOST.get(), count);
        compost.set(PCDataComponents.COMPOST.get(), next);
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        return compost;
    }

    /** The bag on the cursor, right-clicked onto a slot: compost goes in, or an empty slot gets a stack out. */
    @Override
    public boolean overrideStackedOnOther(ItemStack bag, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) return false;
        ItemStack other = slot.getItem();
        if (other.getItem() instanceof CompostItem) {
            insert(bag, other, player);
            slot.setChanged();
            return true;
        }
        if (other.isEmpty() && !contents(bag).isEmpty()) {
            ItemStack taken = takeStack(bag, player);
            ItemStack left = slot.safeInsert(taken);
            if (!left.isEmpty()) setContents(bag, contents(bag).add(CompostItem.contents(left), left.getCount()));
            return true;
        }
        return false;
    }

    /** Something on the cursor right-clicked onto the bag: compost goes in, or an empty cursor gets a stack out. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack bag, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess carried) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (other.getItem() instanceof CompostItem) {
            insert(bag, other, player);
            return true;
        }
        if (other.isEmpty() && !contents(bag).isEmpty()) {
            carried.set(takeStack(bag, player));
            return true;
        }
        return false;
    }

    /** Right-click farmland: works one compost from the bag into that block. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos farmland = Soil.farmlandAt(level, context.getClickedPos());
        ItemStack bag = context.getItemInHand();
        CompostContents next = contents(bag).next();
        if (farmland == null || next == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!CompostItem.apply(level, farmland, next, 0)) return InteractionResult.FAIL;
        setContents(bag, contents(bag).remove(1));
        Player player = context.getPlayer();
        if (player != null) Skills.award(player, Skill.FARMING, 1);
        level.playSound(null, farmland, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 0.8F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    /** For the Cookbook hoe: the compost this bag gives next, or null. */
    public static @Nullable CompostContents next(ItemStack bag) {
        return contents(bag).next();
    }

    /** For the Cookbook hoe: one compost used. */
    public static void useOne(ItemStack bag) {
        setContents(bag, contents(bag).remove(1));
    }

    /** "Compost: 340 (you can fill it to 500)" */
    public static Component describe(ItemStack bag, @Nullable Player player) {
        CompostBagContents contents = contents(bag);
        Component line = Component.translatable("tooltip." + PCReferences.MODID + ".compost_bag", contents.total()).withStyle(ChatFormatting.GRAY);
        if (player == null) return line;
        return line.copy().append(Component.translatable("tooltip." + PCReferences.MODID + ".compost_bag_room", capacity(player)).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack bag) {
        return !contents(bag).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack bag) {
        return Math.min(13, Math.max(1, Math.round(13.0F * contents(bag).total() / MOST)));
    }

    @Override
    public int getBarColor(ItemStack bag) {
        return 0x8B5A2B;
    }
}
