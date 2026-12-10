package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;
import com.mowmaster.mowlib.tint.IColorableBlock;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Kitchen furniture with a door (KitchenFurnitureBlockEntity): a cabinet (two shelves) or a counter (one, with a stone
 * top), 4 slots to a shelf. Right-click to open the door; while it's open, right-click a slot with something to put it
 * in (a stack at a time) and left-click a slot to take it out (one, or a stack sneaking: PantryEvents); right-click
 * empty-handed to close it. Open, its shape is hollow (the frame, back and shelves), so a click lands on the shelf or
 * wall where something is kept. Its front faces the placer.
 * Two of the same placed side by side, facing the same way, join as a pair, as chests do (sneak to place one without
 * joining, or sneak-place against the side of one to join it): their doors hinge on the outside, open out from
 * between them, and open and close together. TYPE says which of a pair it is: LEFT has its partner clockwise of its
 * facing (its door hinged on the other side), RIGHT counter-clockwise.
 * Dyeable with MowLib's dyeing while the door is shut (KitchenFurnitureBlockEntity keeps the colours): the body, the door
 * and, on a counter, the stone top, each on its own (TintRegion). Undyed, a surface shows its usual texture; once dyed,
 * its DYED_ property switches it to a greyscale texture tinted the colour (the blockstate is multipart, by surface:
 * block/storage/parts/<name>_<body|top|door...>[_dyed]).
 */
public class KitchenFurnitureBlock extends BaseEntityBlock implements IColorableBlock {
    public static final EnumProperty<ChestType> TYPE = BlockStateProperties.CHEST_TYPE;
    /** Whether each surface has been dyed (and so shows its tintable texture). DYED_TOP is only ever set on a counter. */
    public static final BooleanProperty DYED_BODY = BooleanProperty.create("dyed_body");
    public static final BooleanProperty DYED_DOOR = BooleanProperty.create("dyed_door");
    public static final BooleanProperty DYED_TOP = BooleanProperty.create("dyed_top");

    /** The dyeable surfaces; a model face's tintindex is its region's ordinal. */
    public enum TintRegion {
        BODY(DYED_BODY), DOOR(DYED_DOOR), TOP(DYED_TOP);

        private final BooleanProperty dyed;

        TintRegion(BooleanProperty dyed) {
            this.dyed = dyed;
        }

        public BooleanProperty dyed() {
            return dyed;
        }
    }

    public enum Style {
        CABINET(2), COUNTER(1);

        private final int shelves;

        Style(int shelves) {
            this.shelves = shelves;
        }

        public int shelves() {
            return shelves;
        }
    }

    private final Style style;

    public KitchenFurnitureBlock(Style style, Properties properties) {
        super(properties);
        this.style = style;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.OPEN, false).setValue(TYPE, ChestType.SINGLE)
                .setValue(DYED_BODY, false).setValue(DYED_DOOR, false).setValue(DYED_TOP, false));
    }

    public Style style() {
        return style;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.OPEN, TYPE, DYED_BODY, DYED_DOOR, DYED_TOP);
    }

    // ---- dyeing (MowLib: IColorableBlock, colours in KitchenFurnitureBlockEntity) ----

    @Override
    public int getTintRegionCount() {
        return style == Style.COUNTER ? 3 : 2;
    }

    /** The surface clicked: the shut door's face, a counter's stone top, else the body. */
    @Override
    public int getTintRegion(BlockState state, BlockHitResult hit) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Vec3 model = RackLayout.toModel(facing, hit.getBlockPos(), hit.getLocation()).scale(16.0);
        if (style == Style.COUNTER && model.y >= 12.0) return TintRegion.TOP.ordinal();
        double doorTop = style == Style.COUNTER ? 11.0 : 15.0;
        if (!state.getValue(BlockStateProperties.OPEN) && model.z <= 1.01 && model.x >= 1.0 && model.x <= 15.0 && model.y >= 1.0 && model.y <= doorTop) {
            return TintRegion.DOOR.ordinal();
        }
        return TintRegion.BODY.ordinal();
    }

    /** Its own block entity keeps the colours (with what's inside). */
    @Override
    public boolean usesTintBlockEntity() {
        return false;
    }

    // ---- pairs (as ChestBlock) ----

    /** The side its partner is on (only meaningful when paired). */
    public static Direction partnerSide(BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return state.getValue(TYPE) == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
    }

    /** The facing of an unpaired one of these on that side, or null. */
    private @Nullable Direction candidateFacing(Level level, BlockPos pos, Direction side) {
        BlockState there = level.getBlockState(pos.relative(side));
        return there.is(this) && there.getValue(TYPE) == ChestType.SINGLE ? there.getValue(BlockStateProperties.HORIZONTAL_FACING) : null;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection().getOpposite();
        ChestType type = ChestType.SINGLE;
        boolean sneaking = context.isSecondaryUseActive();
        Direction clicked = context.getClickedFace();
        // Sneak-placed against the side of one: joins it, facing its way
        if (clicked.getAxis().isHorizontal() && sneaking) {
            Direction partnerFacing = candidateFacing(level, pos, clicked.getOpposite());
            if (partnerFacing != null && partnerFacing.getAxis() != clicked.getAxis()) {
                facing = partnerFacing;
                type = facing.getCounterClockWise() == clicked.getOpposite() ? ChestType.RIGHT : ChestType.LEFT;
            }
        }
        // Otherwise joins one beside it facing the same way
        if (type == ChestType.SINGLE && !sneaking) {
            if (facing == candidateFacing(level, pos, facing.getClockWise())) type = ChestType.LEFT;
            else if (facing == candidateFacing(level, pos, facing.getCounterClockWise())) type = ChestType.RIGHT;
        }
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing).setValue(TYPE, type);
    }

    /** Becomes the other half when one joins it; single again when its partner goes. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        if (neighborState.is(this) && direction.getAxis().isHorizontal()) {
            ChestType theirs = neighborState.getValue(TYPE);
            if (state.getValue(TYPE) == ChestType.SINGLE && theirs != ChestType.SINGLE
                    && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == neighborState.getValue(BlockStateProperties.HORIZONTAL_FACING)
                    && partnerSide(neighborState) == direction.getOpposite()) {
                return state.setValue(TYPE, theirs.getOpposite()).setValue(BlockStateProperties.OPEN, neighborState.getValue(BlockStateProperties.OPEN));
            }
        } else if (state.getValue(TYPE) != ChestType.SINGLE && partnerSide(state) == direction) {
            return state.setValue(TYPE, ChestType.SINGLE);
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        return mirror == Mirror.NONE ? turned : turned.setValue(TYPE, turned.getValue(TYPE).getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KitchenFurnitureBlockEntity(pos, state);
    }

    // ---- the door ----

    /** Opens or closes it, and its partner with it. */
    private static void setOpen(Level level, BlockPos pos, BlockState state, boolean open) {
        level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, open), Block.UPDATE_ALL);
        if (state.getValue(TYPE) != ChestType.SINGLE) {
            BlockPos partnerPos = pos.relative(partnerSide(state));
            BlockState partner = level.getBlockState(partnerPos);
            if (partner.is(state.getBlock()) && partner.getValue(TYPE) == state.getValue(TYPE).getOpposite()) {
                level.setBlock(partnerPos, partner.setValue(BlockStateProperties.OPEN, open), Block.UPDATE_ALL);
            }
        }
        level.playSound(null, pos, open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.1F);
    }

    // ---- slots ----

    /**
     * The slot at a point on it (a hit location), as its model is drawn (facing north, the door at z 0): left or right
     * (x below or above 8 pixels), front or back (z below or above 8), and for a cabinet the lower or upper shelf (y
     * below or above 7.75: the top of the shelf is the upper shelf's floor). Matches KitchenFurnitureRenderer.
     */
    public static int slotAt(BlockState state, BlockPos pos, Vec3 hit) {
        Direction facing = state.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH);
        Vec3 model = RackLayout.toModel(facing, pos, hit);
        int column = model.x < 0.5 ? 0 : 1;
        int depth = model.z < 0.5 ? 0 : 1;
        boolean cabinet = state.getBlock() instanceof KitchenFurnitureBlock furniture && furniture.style() == Style.CABINET;
        int shelf = cabinet && model.y >= 7.75 / 16.0 ? 1 : 0;
        return shelf * KitchenFurnitureBlockEntity.PER_SHELF + column * 2 + depth;
    }

    // ---- shape: hollow while open, so clicks reach the shelves ----

    private static final java.util.Map<Direction, VoxelShape> CABINET_OPEN = new java.util.EnumMap<>(Direction.class);
    private static final java.util.Map<Direction, VoxelShape> COUNTER_OPEN = new java.util.EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape frame = Shapes.or(
                    RackLayout.shape(facing, 0, 0, 0, 16, 1, 16),      // floor
                    RackLayout.shape(facing, 0, 1, 0, 1, 16, 16),      // sides
                    RackLayout.shape(facing, 15, 1, 0, 16, 16, 16),
                    RackLayout.shape(facing, 1, 1, 15, 15, 16, 16));   // back
            CABINET_OPEN.put(facing, Shapes.or(frame,
                    RackLayout.shape(facing, 1, 15, 0, 15, 16, 15),    // top
                    RackLayout.shape(facing, 1, 7.5, 1, 15, 8, 15)));  // shelf
            COUNTER_OPEN.put(facing, Shapes.or(frame,
                    RackLayout.shape(facing, 1, 11, 0, 15, 16, 15)));  // the stone top and its board
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(BlockStateProperties.OPEN)) return Shapes.block();
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return (style == Style.CABINET ? CABINET_OPEN : COUNTER_OPEN).get(facing);
    }

    /** Solid to walk into, open or not. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    /** Closed: dyes it (with a dye) or opens it. Open: puts the held stack into the space clicked (if it isn't something that goes in: closes it). */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof KitchenFurnitureBlockEntity furniture)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!state.getValue(BlockStateProperties.OPEN)) {
            // Shut: a dye colours the surface clicked
            InteractionResult dyed = tryDyeBlock(stack, state, level, pos, player, hit);
            if (dyed != InteractionResult.TRY_WITH_EMPTY_HAND) return dyed;
            if (!level.isClientSide()) setOpen(level, pos, state, true);
            return InteractionResult.SUCCESS;
        }
        if (!KitchenFurnitureBlockEntity.fits(stack)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            int moved = furniture.insert(slotAt(state, pos, hit.getLocation()), stack);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.5F, 1.3F);
            } else {
                player.sendOverlayMessage(Component.translatable("kitchen_furniture." + PCReferences.MODID + ".full"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Empty-handed: opens or closes the door. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) setOpen(level, pos, state, !state.getValue(BlockStateProperties.OPEN));
        return InteractionResult.SUCCESS;
    }
}
