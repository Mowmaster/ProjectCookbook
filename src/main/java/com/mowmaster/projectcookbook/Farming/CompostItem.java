package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Compost from a compost bin (projectcookbook:compost says what it adds). Right-click advanced farmland, or a crop
 * growing in it, to work one into the soil; or hold it in the off hand while using a Cookbook hoe on farmland to spread
 * it over an area.
 */
public class CompostItem extends Item {
    public CompostItem(Properties properties) {
        super(properties);
    }

    public static CompostContents contents(ItemStack stack) {
        return stack.getOrDefault(PCDataComponents.COMPOST.get(), CompostContents.BALANCED);
    }

    /** Works compost into one block of advanced soil (with a bonus to each nutrient it adds). False if it can't take it. */
    public static boolean apply(Level level, BlockPos farmland, CompostContents compost, int bonus) {
        SoilData soil = Soil.get(level, farmland);
        if (soil == null || soil.isFullFor(compost.nitrogen(), compost.phosphorus(), compost.potassium())) return false;
        int n = compost.nitrogen() > 0 ? compost.nitrogen() + bonus : 0;
        int p = compost.phosphorus() > 0 ? compost.phosphorus() + bonus : 0;
        int k = compost.potassium() > 0 ? compost.potassium() + bonus : 0;
        Soil.update(level, farmland, current -> current.add(n, p, k));
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, farmland.getX() + 0.5, farmland.getY() + 1.05, farmland.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.0);
        }
        return true;
    }

    /** "+20 N  +4 P": what one adds. */
    public static net.minecraft.network.chat.Component describe(CompostContents compost) {
        net.minecraft.network.chat.MutableComponent text = net.minecraft.network.chat.Component.empty();
        String key = "compost." + com.mowmaster.projectcookbook.PCReferences.MODID + ".";
        if (compost.nitrogen() > 0) text.append(net.minecraft.network.chat.Component.translatable(key + "nitrogen", compost.nitrogen()).withStyle(net.minecraft.ChatFormatting.GREEN)).append(" ");
        if (compost.phosphorus() > 0) text.append(net.minecraft.network.chat.Component.translatable(key + "phosphorus", compost.phosphorus()).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)).append(" ");
        if (compost.potassium() > 0) text.append(net.minecraft.network.chat.Component.translatable(key + "potassium", compost.potassium()).withStyle(net.minecraft.ChatFormatting.GOLD));
        return text;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos farmland = Soil.farmlandAt(level, context.getClickedPos());
        if (farmland == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (!apply(level, farmland, contents(stack), 0)) return InteractionResult.FAIL;
        stack.consume(1, player);
        if (player != null) Skills.award(player, Skill.FARMING, 1);
        level.playSound(null, farmland, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 0.8F, 1.0F);
        return InteractionResult.SUCCESS;
    }
}
