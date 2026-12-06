package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A dairy thermometer. Held, it reads on MowLib's reading HUD a jar of milk or cream (how it's setting, what it'll be),
 * a butter churn or a cheese press. Not looking at one, it explains dairy.
 */
public class DairyThermometerItem extends Item implements IReadableItem {
    public DairyThermometerItem(Properties properties) {
        super(properties);
    }

    /** Whether a player holds one (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCDairy.DAIRY_THERMOMETER.get()) || player.getOffhandItem().is(PCDairy.DAIRY_THERMOMETER.get());
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockEntity at = level.getBlockEntity(blockHit.getBlockPos());
            if (at instanceof FermentingJarBlockEntity jar && jar.dairy() != null) return ReadingPaper.of(jar.dairyReadings());
            if (at instanceof ButterChurnBlockEntity churn) return ReadingPaper.of(churn.readings());
            if (at instanceof CheesePressBlockEntity press) return ReadingPaper.of(press.readings());
        }
        String key = "thermometer." + PCReferences.MODID + ".";
        return ReadingPaper.of(List.of(
                Component.translatable("item." + PCReferences.MODID + ".dairy_thermometer").withStyle(ChatFormatting.BOLD),
                Component.translatable(key + "look").withStyle(ChatFormatting.GRAY),
                Component.translatable(key + "milk"),
                Component.translatable(key + "culture"),
                Component.translatable(key + "strain"),
                Component.translatable(key + "butter"),
                Component.translatable(key + "cheese"),
                Component.translatable(key + "age")));
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        return true;
    }
}
