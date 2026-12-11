package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.mowlib.tint.IColorableBlock;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fermenting jar (FermentingJarBlockEntity has the brew). Right-click with: a water bucket; honey (or another brew
 * sugar), or a bucket of wort for beer; wheat in plain water to malt it (taken out with a left-click once sprouted); yeast (a yeast log or a fermented spider eye) to start it fermenting; fruit after primary fermentation; a
 * filter cloth to finish it (and again to refine an aged wine); glass bottles or a bucket to draw it off; a bottle or
 * bucket of a finished drink to pour it in; a clay ball to seal a clay jar over a wine (empty-handed opens it). Sneak empty-handed to pour it all away. A hydrometer reads
 * it. Its liquid is drawn in the brew's colour (MowLib tinting, tintindex 0) at its fill level (LEVEL).
 */
public class FermentingJarBlock extends BaseEntityBlock implements IColorableBlock, com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 8);
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 14.0, 13.0);

    public FermentingJarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FermentingJarBlockEntity(pos, state);
    }

    @Override
    public boolean usesTintBlockEntity() {
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("jar." + PCReferences.MODID + "." + key));
    }

    private static void give(Player player, InteractionHand hand, ItemStack stack, ItemStack result) {
        if (player.getAbilities().instabuild) return;
        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, result);
        else if (!player.getInventory().add(result)) Block.popResource(player.level(), player.blockPosition(), result);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FermentingJarBlockEntity jar)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        boolean server = !level.isClientSide();

        // Dairy: milk or cream in, cultures, salt, straining, skimming and serving (Dairy/DairyBatch)
        InteractionResult dairy = com.mowmaster.projectcookbook.Dairy.DairyJar.use(jar, stack, level, pos, player, hand);
        if (dairy != null) return dairy;
        // Vinegar: a finished brew souring (a mother of vinegar, or paper over it), turned drinks, drawing it off (Fermenting/VinegarBatch)
        InteractionResult vinegar = com.mowmaster.projectcookbook.Fermenting.VinegarJar.use(jar, stack, level, pos, player, hand);
        if (vinegar != null) return vinegar;
        // Fish: fish sauce or brined fish, salt, drawing the sauce off (Fermenting/FishBatch)
        InteractionResult fish = com.mowmaster.projectcookbook.Fermenting.FishJar.use(jar, stack, level, pos, player, hand);
        if (fish != null) return fish;
        // Grain: kvass, boza and tarhana (Fermenting/GrainBatch)
        InteractionResult grain = com.mowmaster.projectcookbook.Fermenting.GrainJar.use(jar, stack, level, pos, player, hand);
        if (grain != null) return grain;
        // Pickles: vinegar or a brine, then vegetables (Fermenting/PickleBatch)
        InteractionResult pickles = com.mowmaster.projectcookbook.Fermenting.PickleJar.use(jar, stack, level, pos, player, hand);
        if (pickles != null) return pickles;
        // Wort (beer)
        if (stack.is(PCBrewing.WORT_BUCKET.get())) {
            Wort wort = WortBucketItem.wort(stack);
            if (wort == null || !jar.canAddBase() || jar.room() < FermentingJarBlockEntity.BUCKET) return InteractionResult.FAIL;
            if (server) {
                if (!jar.addWort(wort, QualityHelper.getLevel(stack))) {
                    say(player, "wrong_brew");
                    return InteractionResult.FAIL;
                }
                give(player, hand, stack, new ItemStack(Items.BUCKET));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            return InteractionResult.SUCCESS;
        }
        // Wheat into plain water: malting
        if (stack.is(Items.WHEAT) && jar.canAddGrain()) {
            if (server) {
                jar.addGrain(QualityHelper.getLevel(stack));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.3F, 1.5F);
            }
            return InteractionResult.SUCCESS;
        }
        // Water
        if (stack.is(Items.WATER_BUCKET)) {
            if (!jar.canAddBase() || jar.room() < FermentingJarBlockEntity.BUCKET) return InteractionResult.FAIL;
            if (server) {
                jar.addWater(FermentingJarBlockEntity.BUCKET);
                give(player, hand, stack, new ItemStack(Items.BUCKET));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        // Sugar (honey...)
        BrewSugar sugar = stack.typeHolder().getData(PCDataMaps.BREW_SUGARS);
        if (sugar != null) {
            if (!jar.canAddBase() || jar.room() < sugar.volume()) return InteractionResult.FAIL;
            if (server) {
                if (!jar.addSugar(sugar, QualityHelper.getLevel(stack), net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()),
                        com.mowmaster.projectcookbook.Apiarist.FlowerHoney.flower(stack))) {
                    say(player, "wrong_brew");
                    return InteractionResult.FAIL;
                }
                net.minecraft.world.item.ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
                ItemStack left = remainder != null ? remainder.create() : ItemStack.EMPTY;
                give(player, hand, stack, left);
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        // Yeast
        Yeast yeast = Yeast.of(stack);
        if (yeast != null) {
            if (!jar.canAddYeast()) return InteractionResult.FAIL;
            if (server) {
                RandomSource random = level.getRandom();
                boolean took = jar.addYeast(yeast, player, random);
                stack.consume(1, player);
                say(player, took ? "yeast_took" : "yeast_failed");
                if (took) Skills.award(player, Skill.BREWING, 2);
                level.playSound(null, pos, took ? SoundEvents.BREWING_STAND_BREW : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        // Fruit
        BrewFruit fruit = stack.typeHolder().getData(PCDataMaps.BREW_FRUITS);
        if (fruit != null) {
            Identifier id = stack.typeHolder().unwrapKey().map(key -> key.identifier()).orElse(null);
            if (id == null || !jar.canAddFruit(id) || jar.room() < fruit.volume()) return InteractionResult.FAIL;
            if (server) {
                jar.addFruit(id, fruit, QualityHelper.getLevel(stack));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        // Seal a clay jar over a finished wine (clay ball), to rest it
        if (stack.is(Items.CLAY_BALL) && jar.canSeal()) {
            if (server) {
                jar.seal();
                stack.consume(1, player);
                say(player, "sealed");
                level.playSound(null, pos, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
            return InteractionResult.SUCCESS;
        }
        // Pour a finished drink in (to move or mix it)
        Drink poured = stack.get(com.mowmaster.projectcookbook.Registry.PCDataComponents.DRINK.get());
        if (poured != null && (stack.is(PCBrewing.DRINK_BUCKET.get()) || DrinkContainers.isPourable(stack))) {
            boolean bucket = stack.is(PCBrewing.DRINK_BUCKET.get());
            int amount = bucket ? FermentingJarBlockEntity.BUCKET : DrinkContainers.amount(stack);
            if (!jar.canPourIn(poured, amount)) {
                if (server) say(player, "cant_pour");
                return InteractionResult.FAIL;
            }
            if (server) {
                jar.pourIn(poured, amount, Ageing.today(level));
                give(player, hand, stack, bucket ? new ItemStack(Items.BUCKET) : DrinkContainers.emptied(stack));
                level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        // Filter: a brew that's done fermenting, or a wine again after ageing (refining it)
        if (stack.is(PCBrewing.FILTER_CLOTH.get()) && jar.canRefine(Ageing.today(level))) {
            if (server) {
                jar.refine();
                stack.consume(1, player);
                say(player, "refined");
                Skills.award(player, Skill.BREWING, 3);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(PCBrewing.FILTER_CLOTH.get())) {
            if (!jar.canFilter()) {
                if (server) say(player, "not_ready");
                return InteractionResult.FAIL;
            }
            if (server) {
                int pomace = jar.filter(player);
                if (pomace > 0) Block.popResource(level, pos.above(), new ItemStack(PCBrewing.POMACE.get(), pomace));
                stack.consume(1, player);
                Skills.award(player, Skill.BREWING, 3);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            return InteractionResult.SUCCESS;
        }
        // Bottle it (or pour a glass: the last of it too, if it won't fill a bottle), or take a bucket of it (to fill a cask)
        if ((DrinkContainers.isEmpty(stack) || stack.is(Items.BUCKET)) && jar.stage() == FermentingJarBlockEntity.Stage.FILTERED) {
            boolean bucket = stack.is(Items.BUCKET);
            int amount = bucket ? FermentingJarBlockEntity.BUCKET : Math.min(DrinkContainers.capacity(stack), jar.volume());
            if (server) {
                Drink drink = amount > 0 ? jar.draw(amount) : null;
                if (drink == null) return InteractionResult.FAIL;
                give(player, hand, stack, bucket ? DrinkBucketItem.of(drink) : DrinkContainers.fill(stack, drink, amount, Ageing.today(level)));
                level.playSound(null, pos, bucket ? SoundEvents.BUCKET_FILL : SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Empty-handed: opens a sealed clay jar. Sneak empty-handed: pours the brew away. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof FermentingJarBlockEntity sealed && sealed.stage() == FermentingJarBlockEntity.Stage.SEALED) {
            if (!level.isClientSide()) {
                sealed.unseal();
                say(player, "unsealed");
                level.playSound(null, pos, SoundEvents.DECORATED_POT_BREAK, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        if (!player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof FermentingJarBlockEntity jar) || jar.stage() == FermentingJarBlockEntity.Stage.EMPTY) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            jar.empty();
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }

    // Left-click takes out what's done: brined fish, tarhana, pickles, malt (or says it isn't ready yet)
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof FermentingJarBlockEntity jar)) return false;
        FermentingJarBlockEntity.Stage stage = jar.stage();
        return stage == FermentingJarBlockEntity.Stage.FISH || stage == FermentingJarBlockEntity.Stage.GRAIN
                || stage == FermentingJarBlockEntity.Stage.PICKLE || stage == FermentingJarBlockEntity.Stage.MALTING;
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FermentingJarBlockEntity jar)) return;
        if (com.mowmaster.projectcookbook.Fermenting.FishJar.useEmpty(jar, level, pos, player) != null) return;
        if (com.mowmaster.projectcookbook.Fermenting.GrainJar.useEmpty(jar, level, pos, player) != null) return;
        if (com.mowmaster.projectcookbook.Fermenting.PickleJar.useEmpty(jar, level, pos, player) != null) return;
        if (jar.stage() == FermentingJarBlockEntity.Stage.MALTING) {
            ItemStack malt = jar.takeMalt();
            if (malt.isEmpty()) {
                say(player, "malt_not_ready");
                return;
            }
            if (!player.getInventory().add(malt)) Block.popResource(level, pos, malt);
            Skills.award(player, Skill.BREWING, 1);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
    }

    /** Bubbles while it ferments. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof FermentingJarBlockEntity jar
                && (jar.stage() == FermentingJarBlockEntity.Stage.PRIMARY || jar.stage() == FermentingJarBlockEntity.Stage.FRUIT) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 0.75, pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, 0.02, 0);
        }
    }
}
