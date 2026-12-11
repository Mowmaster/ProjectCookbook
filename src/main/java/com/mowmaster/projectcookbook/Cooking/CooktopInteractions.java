package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Right-clicks on a burner, shared by stoves and oven/warmers. With a pan or pot: set it down (hot cookware brings its
 * food back). With food: fry it, or add it to the pot. Water and other liquids pour into the pot (a bucket or bottle
 * scoops water back out); a bowl serves stew. Left-click takes food out of the pan, or a pot dish that needs no
 * bowl, or the pot's last ingredient. Sneak and left-click to pick the pan or pot up, food and all.
 */
public final class CooktopInteractions {
    private CooktopInteractions() {}

    public static void message(Player player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("stove." + PCReferences.MODID + "." + key, args));
    }

    public static void give(Player player, ItemStack stack, Level level, BlockPos pos) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) Block.popResource(level, pos.above(), stack);
    }

    /** Follows the recipe chosen in a cookbook in this cookware, if it's cooked in it; sneaking stops following. */
    private static void follow(Cooktop cooktop, ItemStack book, Player player) {
        if (player.isShiftKeyDown()) {
            cooktop.setGuide(null);
            message(player, "guide_cleared");
            return;
        }
        net.minecraft.resources.Identifier dish = com.mowmaster.projectcookbook.Cookbook.CookbookItem.selected(book);
        com.mowmaster.projectcookbook.Cookbook.CookbookRecipe recipe = dish == null ? null : com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.of(dish);
        if (dish == null || recipe == null || !recipe.knownBy(player, dish)) {
            message(player, "guide_choose");
            return;
        }
        if (!cooktop.suits(recipe.station())) {
            message(player, "guide_wrong_station", recipe.station().displayName());
            return;
        }
        // One recipe to a pan or pot at a time: clear the one it's following first
        net.minecraft.resources.Identifier following = cooktop.guide();
        if (following != null) {
            Component name = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(following).map(item -> new ItemStack(item).getHoverName()).orElse(Component.literal(following.toString()));
            message(player, following.equals(dish) ? "guide_already" : "guide_busy", name);
            return;
        }
        cooktop.setGuide(dish);
        net.minecraft.core.registries.BuiltInRegistries.ITEM.get(dish).ifPresent(item -> message(player, "guide_following", new ItemStack(item).getHoverName()));
    }

    public static InteractionResult useItem(CooktopHolder holder, ItemStack stack, Level level, BlockPos pos, Player player) {
        if (!holder.cooktopUsable()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        Cooktop cooktop = holder.cooktop();

        // A cookbook: follow the recipe chosen in it here (sneaking: stop following)
        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Cookbook.CookbookItem) {
            if (!cooktop.hasCookware()) {
                if (!level.isClientSide()) message(player, "guide_no_cookware");
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                follow(cooktop, stack, player);
                holder.changed();
            }
            return InteractionResult.SUCCESS;
        }

        // Set a pan or pot down
        if (stack.getItem() instanceof CookwareItem) {
            if (cooktop.hasCookware()) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                // The handle points toward whoever set it down
                cooktop.setCookware(stack, player.getDirection().getOpposite(), level);
                stack.consume(1, player);
                holder.changed();
                level.playSound(null, pos, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Oil the pan (a gold pan doesn't need it)
        if (stack.is(PCCooking.COOKING_OIL.get()) && cooktop.type() == CookwareType.PAN) {
            if (!cooktop.canOil()) {
                if (!level.isClientSide()) message(player, cooktop.material().isNonStick() ? "non_stick" : "fully_seasoned");
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                cooktop.oil();
                stack.consume(1, player);
                give(player, new ItemStack(Items.GLASS_BOTTLE), level, pos);
                holder.changed();
                level.playSound(null, pos, SoundEvents.HONEY_DRINK.value(), SoundSource.BLOCKS, 0.6F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }

        // Fry (following a skillet recipe: only its ingredients)
        if (cooktop.canFry(stack) && cooktop.guideRefuses(stack)) {
            if (!level.isClientSide()) {
                net.minecraft.resources.Identifier guide = cooktop.guide();
                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(guide).ifPresent(item -> message(player, "guide_not_ingredient", new ItemStack(item).getHoverName()));
            }
            return InteractionResult.FAIL;
        }
        if (cooktop.canFry(stack)) {
            if (!level.isClientSide()) {
                cooktop.addToPan(stack, level.getRandom());
                stack.consume(1, player);
                holder.changed();
                level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 0.3F, 1.8F);
            }
            return InteractionResult.SUCCESS;
        }

        // Pour water (or another liquid) into the pot
        if (cooktop.canPourIn(stack)) {
            if (!level.isClientSide()) {
                ItemStack leftover = cooktop.pourIn(stack);
                stack.consume(1, player);
                give(player, leftover, level, pos);
                holder.changed();
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Scoop liquid back out, any liquid (empty bucket or glass bottle)
        if (cooktop.isPot() && (stack.is(Items.BUCKET) || stack.is(Items.GLASS_BOTTLE)) && !cooktop.isPotReady()) {
            if (!level.isClientSide()) {
                ItemStack filled = cooktop.scoopOut(stack);
                if (filled.isEmpty()) return InteractionResult.FAIL;
                stack.consume(1, player);
                give(player, filled, level, pos);
                holder.changed();
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Serve stew into a bowl
        if (cooktop.isPotReady() && !cooktop.potContainer().isEmpty() && ItemStack.isSameItem(stack, cooktop.potContainer())) {
            if (!level.isClientSide()) {
                ItemStack served = cooked(cooktop, cooktop.servePot(level), player);
                stack.consume(1, player);
                give(player, served, level, pos);
                holder.changed();
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            return InteractionResult.SUCCESS;
        }

        // Hops and spices into a pot of wort: when they go in decides what they give the beer
        com.mowmaster.projectcookbook.Brewing.BrewAddition.Timing timing = cooktop.additionTiming(stack);
        if (timing != null) {
            if (!level.isClientSide()) {
                cooktop.addBrewAddition(stack, timing);
                stack.consume(1, player);
                holder.changed();
                message(player, "hops_" + timing.getSerializedName());
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.3F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        // A measuring tool or spice jar over a pot: pours what's in it in, a unit at a time
        if (cooktop.isPot() && com.mowmaster.projectcookbook.Pantry.StationPantry.isMeasure(stack)) {
            ItemStack first = com.mowmaster.projectcookbook.Pantry.StationPantry.pourable(stack);
            if (first.isEmpty() || !cooktop.canAddToPot(first)) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                int poured = com.mowmaster.projectcookbook.Pantry.StationPantry.pour(player, stack, one -> {
                    if (!cooktop.canAddToPot(one)) return false;
                    cooktop.addToPot(one);
                    return true;
                });
                if (poured > 0) {
                    holder.changed();
                    level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.5F, 1.6F);
                }
            }
            return InteractionResult.SUCCESS;
        }

        // Add to the pot
        if (cooktop.canAddToPot(stack)) {
            if (!level.isClientSide()) {
                cooktop.addToPot(stack);
                // A bottle or bowl it came in comes back (vinegar's bottle, tomato sauce's)
                net.minecraft.world.item.ItemStackTemplate container = stack.getCraftingRemainder();
                stack.consume(1, player);
                if (container != null) give(player, container.create(), level, pos);
                holder.changed();
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.3F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Right-click empty-handed: a finished pot that needs a container says so (taking out is a left-click: take). */
    public static InteractionResult useEmpty(CooktopHolder holder, Level level, BlockPos pos, Player player) {
        Cooktop cooktop = holder.cooktop();
        if (!holder.cooktopUsable() || !cooktop.hasCookware()) return InteractionResult.PASS;
        if (cooktop.type() != CookwareType.PAN && cooktop.isPotReady() && !cooktop.potContainer().isEmpty() && cooktop.potDoneness() != Doneness.BURNT) {
            if (!level.isClientSide()) message(player, "need_container", cooktop.potContainer().getHoverName());
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    /** Whether a left-click takes something off this burner: the pan or pot (sneaking), or food from it. */
    public static boolean canTake(CooktopHolder holder, Player player) {
        Cooktop cooktop = holder.cooktop();
        if (!holder.cooktopUsable() || !cooktop.hasCookware()) return false;
        if (player.isSecondaryUseActive()) return true;
        if (cooktop.type() == CookwareType.PAN) return !cooktop.pan().isEmpty();
        return cooktop.isPotReady() || !cooktop.potIngredients().isEmpty();
    }

    /**
     * Left-click (server): sneaking picks the pan or pot up, with whatever's in it; otherwise food comes out of the pan, a
     * finished dish that needs no container (or burnt mess) out of the pot, or before it's done the last ingredient.
     */
    public static void take(CooktopHolder holder, Level level, BlockPos pos, Player player) {
        Cooktop cooktop = holder.cooktop();
        if (!holder.cooktopUsable() || !cooktop.hasCookware()) return;

        if (player.isSecondaryUseActive()) {
            give(player, cooktop.takeCookware(level), level, pos);
            holder.changed();
            level.playSound(null, pos, SoundEvents.LANTERN_BREAK, SoundSource.BLOCKS, 0.6F, 1.2F);
            return;
        }

        if (cooktop.type() == CookwareType.PAN) {
            if (cooktop.pan().isEmpty()) return;
            ItemStack taken = cooktop.takeFromPan(level);
            holder.changed();
            if (taken.isEmpty() && cooktop.wasStuck()) {
                // Stuck to the pan: it comes loose, but not out
                message(player, "stuck");
                level.playSound(null, pos, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 0.6F, 1.0F);
            } else {
                give(player, cooked(cooktop, taken, player), level, pos);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
            }
            return;
        }

        if (cooktop.isPotReady()) {
            if (!cooktop.potContainer().isEmpty() && cooktop.potDoneness() != Doneness.BURNT) {
                message(player, "need_container", cooktop.potContainer().getHoverName());
                return;
            }
            give(player, cooked(cooktop, cooktop.servePot(level), player), level, pos);
            holder.changed();
            return;
        }
        if (!cooktop.potIngredients().isEmpty()) {
            give(player, cooktop.takeLastIngredient(), level, pos);
            holder.changed();
        }
    }

    /** Food off a burner: no better than the cook's Cooking skill allows, and experience for how well it was done. */
    private static ItemStack cooked(Cooktop cooktop, ItemStack food, Player player) {
        Doneness doneness = cooktop.takeLastDoneness();
        if (doneness != null) Skills.award(player, Skill.COOKING, doneness.skillXp());
        if (doneness != null && doneness != Doneness.COOKING && doneness != Doneness.BURNT) completeRecipe(cooktop, food, player);
        return Skills.cap(food, player, Skill.COOKING);
    }

    /**
     * The dish of the cookbook recipe followed here came out cooked: the recipe is done. The cookware stops following it,
     * and the cook's cookbooks that had it chosen let it go.
     */
    private static void completeRecipe(Cooktop cooktop, ItemStack food, Player player) {
        net.minecraft.resources.Identifier guide = cooktop.guide();
        if (guide == null || food.isEmpty() || !guide.equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(food.getItem()))) return;
        cooktop.setGuide(null);
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack book = player.getInventory().getItem(slot);
            if (book.getItem() instanceof com.mowmaster.projectcookbook.Cookbook.CookbookItem && guide.equals(com.mowmaster.projectcookbook.Cookbook.CookbookItem.selected(book))) {
                book.remove(com.mowmaster.projectcookbook.Registry.PCDataComponents.SELECTED_RECIPE.get());
            }
        }
        message(player, "guide_complete", food.getHoverName());
    }

    /** Steam, sparkles or smoke from the food depending on how it's doing; sizzling and bubbling. A well seasoned pan glints. */
    public static void animate(Cooktop cooktop, Level level, BlockPos pos, RandomSource random) {
        if (cooktop.sparkles() && random.nextFloat() < 0.15F) {
            level.addParticle(ParticleTypes.WAX_ON, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6, pos.getY() + 1.08, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6, 0, 0.02, 0);
        }
        // A hot pot of liquid boils: bubbles popping on its surface, and on high heat puffs of steam out of the top
        if (cooktop.isPot() && cooktop.heatFactor() > 0) {
            float surface = cooktop.potSurface();
            CookwareType type = cooktop.type();
            if (surface > 0.0F && type != null) {
                double sy = pos.getY() + 1.0 + surface / 16.0 + 0.02;
                int bubbles = cooktop.heat() >= 1.0F ? 3 : 1;
                for (int i = 0; i < bubbles; i++) {
                    if (random.nextFloat() < 0.7F) {
                        level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.4, sy,
                                pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.4, 0, 0.01, 0);
                    }
                }
                if (cooktop.heat() > 1.05F && random.nextFloat() < 0.3F) {
                    double rim = pos.getY() + 1.0 + type.rimHeight() / 16.0;
                    for (int i = 0; i < 4; i++) {
                        level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3, rim,
                                pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.02, 0.08 + random.nextDouble() * 0.04, (random.nextDouble() - 0.5) * 0.02);
                    }
                    if (random.nextFloat() < 0.3F) level.playLocalSound(pos.getX() + 0.5, rim, pos.getZ() + 0.5, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.15F, 1.8F, false);
                }
            }
        }

        Doneness doneness = cooktop.worstDoneness();
        if (doneness == null || cooktop.heatFactor() <= 0) return;
        double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
        double top = y + 0.15;
        switch (doneness) {
            case COOKING, RARE, MEDIUM -> {
                level.addParticle(ParticleTypes.WHITE_SMOKE, x + (random.nextDouble() - 0.5) * 0.3, top, z + (random.nextDouble() - 0.5) * 0.3, 0, 0.03, 0);
                if (random.nextFloat() < 0.15F) {
                    level.playLocalSound(x, y, z, cooktop.isPot() ? SoundEvents.BUBBLE_COLUMN_BUBBLE_POP : SoundEvents.FURNACE_FIRE_CRACKLE,
                            SoundSource.BLOCKS, 0.5F, 1.4F + random.nextFloat() * 0.3F, false);
                }
            }
            case PERFECT -> level.addParticle(ParticleTypes.HAPPY_VILLAGER, x + (random.nextDouble() - 0.5) * 0.5, top + 0.1, z + (random.nextDouble() - 0.5) * 0.5, 0, 0, 0);
            case OVERCOOKED -> level.addParticle(ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5) * 0.3, top, z + (random.nextDouble() - 0.5) * 0.3, 0, 0.04, 0);
            case BURNT -> level.addParticle(ParticleTypes.LARGE_SMOKE, x + (random.nextDouble() - 0.5) * 0.3, top, z + (random.nextDouble() - 0.5) * 0.3, 0, 0.05, 0);
        }
    }
}
