package com.mowmaster.projectcookbook.Foraging;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A knife: a quick, light blade that never wears out and can't be enchanted. It is the foraging tool and HUD item.
 * Right-click a wild plant (projectcookbook:forage) to cut its food and leave the plant, which regrows after a while;
 * breaking the plant with a knife gives a little more, but it's gone. Held, it reads the plant looked at: what it gives,
 * whether it's ready or how long until it regrows, and the best quality you can cut.
 */
public class ForagingKnifeItem extends Item implements IReadableItem {
    public ForagingKnifeItem(Properties properties) {
        super(properties);
    }

    /** Whether a player holds a knife (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().getItem() instanceof ForagingKnifeItem || player.getOffhandItem().getItem() instanceof ForagingKnifeItem;
    }

    /** Main-hand attack damage and speed, as the totals shown in the tooltip (a player's base is 1 damage, 4 speed). */
    public static ItemAttributeModifiers attributes(float damage, float speed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, damage - 1.0F, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, speed - 4.0F, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /** Cuts a wild plant's food, leaving the plant to regrow. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Forage forage = Foraging.forage(state);
        Player player = context.getPlayer();
        if (forage == null || player == null) return InteractionResult.PASS;
        if (!ForageRecords.ready(level, pos)) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("forage." + PCReferences.MODID + ".regrowing", time(ForageRecords.ticksLeft(level, pos))));
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            ItemStack food = Foraging.cut(forage, player, context.getItemInHand(), false, level.getRandom());
            if (!player.getInventory().add(food)) Block.popResource(level, pos, food);
            ForageRecords.cut(level, pos, forage.regrowTicks());
            Skills.award(player, Skill.FORAGING, 1);
            level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.PLAYERS, 0.8F, 1.2F);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.05);
        }
        return InteractionResult.SUCCESS;
    }

    private static String time(long ticks) {
        long seconds = ticks / 20;
        return seconds >= 3600 ? String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60) : String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    // ---- The reading HUD ----

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        String key = "forage." + PCReferences.MODID + ".";
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            Forage forage = Foraging.forage(state);
            if (forage != null) {
                List<Component> lines = new java.util.ArrayList<>();
                lines.add(state.getBlock().getName().copy().withStyle(ChatFormatting.BOLD));
                String yield = forage.min() == forage.max() ? String.valueOf(forage.min()) : forage.min() + "-" + forage.max();
                lines.add(Component.translatable(key + "gives", yield, new ItemStack(forage.result()).getHoverName()).withStyle(ChatFormatting.GOLD));
                long left = ForageRecords.ticksLeft(level, pos);
                lines.add(left <= 0 ? Component.translatable(key + "ready").withStyle(ChatFormatting.GREEN)
                        : Component.translatable(key + "regrowing", time(left)).withStyle(ChatFormatting.YELLOW));
                lines.add(Component.translatable(key + "best", QualityTier.describe(Foraging.bestFor(player, stack))).withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable(key + "break_more").withStyle(ChatFormatting.DARK_GRAY));
                return ReadingPaper.of(lines);
            }
        }
        return ReadingPaper.of(List.of(
                Component.translatable(key + "title").withStyle(ChatFormatting.BOLD),
                Component.translatable(key + "look").withStyle(ChatFormatting.GRAY),
                Component.translatable(key + "cut"),
                Component.translatable(key + "break"),
                Component.translatable(key + "quality", QualityTier.describe(Foraging.bestFor(player, stack))),
                Component.translatable(key + "greens"),
                Component.translatable(key + "mushrooms"),
                Component.translatable(key + "nuts"),
                Component.translatable(key + "shoots")));
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        return true;
    }
}
