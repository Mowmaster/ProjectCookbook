package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.mowlib.tint.IColorableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A fine or exquisite range unit, placed beside its stove (same facing; one each side): a burner one heat below the
 * stove's dial, an oven (top door) at that heat, and a warmer box (bottom door). The body and each door can be dyed
 * their own colour (MowLib tinting: model tintindex 0 body, 1 oven door, 2 warmer door; colours kept by
 * OvenWarmerBlockEntity).
 */
public class DualOvenWarmerBlock extends OvenWarmerBlock implements IColorableBlock {
    public static final int BODY = 0;
    public static final int OVEN_DOOR = 1;
    public static final int WARMER_DOOR = 2;

    public static final BooleanProperty OVEN_OPEN = BooleanProperty.create("oven_open");
    public static final BooleanProperty WARMER_OPEN = BooleanProperty.create("warmer_open");

    public DualOvenWarmerBlock(StoveTier tier, Properties properties) {
        super(tier, properties);
        registerDefaultState(defaultBlockState().setValue(OVEN_OPEN, false).setValue(WARMER_OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OVEN_OPEN, WARMER_OPEN);
    }

    @Override
    public int getTintRegionCount() {
        return 3;
    }

    /** The oven door panel (front, 8 to 14 pixels up), the warmer door panel (1 to 7 up), else the body. */
    @Override
    public int getTintRegion(BlockState state, BlockHitResult hit) {
        if (hit.getDirection() != state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)) return BODY;
        double y = (hit.getLocation().y - hit.getBlockPos().getY()) * 16.0;
        if (y >= 8.0 && y <= 14.0) return OVEN_DOOR;
        if (y >= 1.0 && y <= 7.0) return WARMER_DOOR;
        return BODY;
    }

    @Override
    public boolean usesTintBlockEntity() {
        return false;
    }

    @Override
    public boolean hasCooktop() {
        return true;
    }

    /** The top half of the front is the oven door, the bottom half the warmer's. */
    @Override
    public OvenBox boxAt(BlockState state, BlockHitResult hit, OvenWarmerBlockEntity unit) {
        double y = hit.getLocation().y - hit.getBlockPos().getY();
        return y >= 0.5 ? OvenBox.OVEN : OvenBox.WARMER;
    }

    @Override
    public BooleanProperty door(OvenBox box) {
        return box == OvenBox.OVEN ? OVEN_OPEN : WARMER_OPEN;
    }
}
