package com.mowmaster.projectcookbook.Husbandry;

import com.mowmaster.mowlib.display.IMobDisplayHolder;
import com.mowmaster.mowlib.display.MobDisplay;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * The animal a guide scene shows on a GuideAnimalBlock (drawn by Client/GuideAnimalRenderer). Its data:
 * <ul>
 * <li>"mob": a MowLib MobDisplay ({"type": "minecraft:cow", "facing": "fixed", "yaw": 45, "age": "baby", "size": 1.5,
 *     "sheep_color": "black"})</li>
 * <li>"variant": a cow, pig or chicken variant ("minecraft:cold", "minecraft:warm"; temperate if left out)</li>
 * <li>"tagged": shows the Animal Tag on its ear</li>
 * </ul>
 * A scene's "data" step changes only the keys it gives, so {"tagged": true} tags an animal already standing there.
 */
public class GuideAnimalBlockEntity extends BlockEntity implements IMobDisplayHolder {
    private @Nullable MobDisplay mob;
    private @Nullable Identifier variant;
    private boolean tagged;

    public GuideAnimalBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.GUIDE_ANIMAL.get(), pos, state);
    }

    @Override
    public @Nullable MobDisplay getMobDisplay() {
        return mob;
    }

    /** Stands on the bottom of its block (the block itself is invisible). */
    @Override
    public double getMobDisplayHeight() {
        return 0.0;
    }

    public @Nullable Identifier variant() {
        return variant;
    }

    public boolean tagged() {
        return tagged;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        mob = input.read("mob", MobDisplay.CODEC).orElse(null);
        variant = input.read("variant", Identifier.CODEC).orElse(null);
        tagged = input.getBooleanOr("tagged", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("mob", MobDisplay.CODEC, mob);
        output.storeNullable("variant", Identifier.CODEC, variant);
        output.putBoolean("tagged", tagged);
    }
}
