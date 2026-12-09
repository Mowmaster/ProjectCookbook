package com.mowmaster.projectcookbook.Pantry;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * The clicks on a kitchen container, the same wherever it is (a set-down jar, a jar on a rack, a canister, a bag).
 * Right-click puts in, left-click takes out:
 * <ul>
 * <li>an ingredient: right-click puts the held stack in;</li>
 * <li>empty-handed: left-click takes one out (sneak: a stack);</li>
 * <li>a measuring tool: empty, left-click scoops it heaped (sneak: level); filled, right-click levels it off, then
 *     pours it back (sneak: pours it all back);</li>
 * <li>a spice jar held on a canister or bag: right-click empties it in, left-click fills it;</li>
 * <li>a bottle label: right-click labels it; shears: right-click takes the label off.</li>
 * </ul>
 * Each returns whether it did something (or, on the client, would): the caller then swings and, for a left-click,
 * stops the block being broken.
 */
public final class PantryClicks {
    private PantryClicks() {}

    /** A right-click with this held. */
    public static boolean use(PantryContainer container, Player player, ItemStack held, Level level, Vec3 at, boolean labels) {
        boolean server = !level.isClientSide();
        if (held.getItem() instanceof MeasuringToolItem) {
            if (MeasuringToolItem.contents(held).isEmpty()) return false;
            if (server && (player.isShiftKeyDown() ? Pantry.pourBack(container, held) : Pantry.levelOrPour(container, held))) sound(level, at, 1.6F);
            return true;
        }
        if (held.getItem() instanceof SpiceJarItem && container.takesBulk()) {
            // A jar emptied into a canister or bag
            PantryContents jar = SpiceJarItem.contents(held);
            if (jar.isEmpty() || !Pantry.accepts(container, jar.item().get())) return false;
            if (server) {
                ItemStack one = held.getCount() > 1 ? held.split(1) : held;
                int moved = Pantry.insert(container, jar.item().get(), jar.units(), jar.quality());
                SpiceJarItem.setContents(one, jar.minus(moved));
                if (one != held && !player.getInventory().add(one)) Block.popResource(level, BlockPos.containing(at), one);
                sound(level, at, 1.4F);
            }
            return true;
        }
        if (labels && Pantry.isLabel(held)) {
            if (container.label() != null) return false;
            if (server && Pantry.label(container)) held.consume(1, player);
            return true;
        }
        if (labels && Pantry.isShears(held)) {
            if (container.label() == null) return false;
            if (server) {
                ItemStack label = Pantry.unlabel(container);
                if (!player.getInventory().add(label)) Block.popResource(level, BlockPos.containing(at), label);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.5F, 1.4F);
            }
            return true;
        }
        if (PantryIngredient.of(held) != null) {
            if (!Pantry.accepts(container, held.getItem()) || Pantry.room(container) <= 0) return false;
            if (server) {
                Pantry.insertStack(container, held);
                sound(level, at, 1.6F);
            }
            return true;
        }
        return false;
    }

    /** A left-click with this held. */
    public static boolean hit(PantryContainer container, Player player, ItemStack held, Level level, Vec3 at) {
        boolean server = !level.isClientSide();
        if (held.getItem() instanceof MeasuringToolItem) {
            if (!MeasuringToolItem.contents(held).isEmpty() || container.contents().isEmpty()) return false;
            if (server && Pantry.scoop(container, held, !player.isShiftKeyDown())) level.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 0.3F, 1.6F);
            return true;
        }
        if (held.getItem() instanceof SpiceJarItem jarItem && container.takesBulk()) {
            // A jar filled from a canister or bag
            PantryContents in = container.contents();
            PantryContents jar = SpiceJarItem.contents(held);
            if (in.isEmpty() || !jar.canMix(in.item().get()) || jar.units() >= jarItem.capacity()) return false;
            PantryLabel label = SpiceJarItem.label(held);
            if (label != null && !label.allows(in.item().get())) return false;
            if (server) {
                ItemStack one = held.getCount() > 1 ? held.split(1) : held;
                int moved = Math.min(jarItem.capacity() - jar.units(), in.units());
                SpiceJarItem.setContents(one, jar.plus(in.item().get(), moved, in.quality()));
                if (label != null && label.filter().isEmpty()) SpiceJarItem.setLabel(one, new PantryLabel(in.item()));
                container.setContents(in.minus(moved));
                if (one != held && !player.getInventory().add(one)) Block.popResource(level, BlockPos.containing(at), one);
                sound(level, at, 1.2F);
            }
            return true;
        }
        if (held.isEmpty()) {
            if (container.contents().isEmpty()) return false;
            if (server) {
                ItemStack taken = Pantry.take(container, player.isShiftKeyDown() ? 64 : 1);
                if (!taken.isEmpty()) {
                    if (!player.getInventory().add(taken)) Block.popResource(level, BlockPos.containing(at), taken);
                    level.playSound(null, at.x, at.y, at.z, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.4F);
                }
            }
            return true;
        }
        return false;
    }

    private static void sound(Level level, Vec3 at, float pitch) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_PLACE, SoundSource.PLAYERS, 0.4F, pitch);
    }
}
