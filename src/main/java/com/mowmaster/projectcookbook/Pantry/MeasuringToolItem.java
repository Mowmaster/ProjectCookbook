package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * A measuring spoon or cup: it measures BASE units of an ingredient (a unit is an item). Left-click a kitchen
 * container (Pantry) with it empty to scoop: it comes up heaped, SCOOP units (sneaking: level, BASE units). Right-click
 * levels a heaped one off to its measure, then pours a level one back; sneak-right-click pours it all back. Set down on a block with a right-click, as a bottle is. Held, it reads the container looked at.
 * Its model shows it empty, levelled or heaped (custom_model_data's first float: 0, 1, 2), the fill in the
 * ingredient's colour (its first colour).
 */
public class MeasuringToolItem extends Item implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    private final int baseUnits;
    private final int scoopUnits;

    public MeasuringToolItem(int baseUnits, int scoopUnits, Properties properties) {
        super(properties);
        this.baseUnits = baseUnits;
        this.scoopUnits = scoopUnits;
    }

    /** Whether a player holds a measuring spoon or cup (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().getItem() instanceof MeasuringToolItem || player.getOffhandItem().getItem() instanceof MeasuringToolItem;
    }

    public int baseUnits() {
        return baseUnits;
    }

    public int scoopUnits() {
        return scoopUnits;
    }

    public static PantryContents contents(ItemStack stack) {
        return Pantry.contentsOf(stack);
    }

    public static void setContents(ItemStack stack, PantryContents contents) {
        if (contents.isEmpty()) {
            stack.remove(PCDataComponents.PANTRY_CONTENTS.get());
            stack.remove(DataComponents.CUSTOM_MODEL_DATA);
            return;
        }
        stack.set(PCDataComponents.PANTRY_CONTENTS.get(), contents);
        int state = stack.getItem() instanceof MeasuringToolItem tool && contents.units() > tool.baseUnits ? 2 : 1;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) state), List.of(), List.of(), List.of(0xFF000000 | contents.color())));
    }

    /** Set down on top of a block, as a bottle is. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        return PantryItemEntity.place(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        String key = "pantry." + PCReferences.MODID + ".";
        tooltip.accept(Component.translatable(key + "measures", baseUnits, scoopUnits).withStyle(ChatFormatting.GRAY));
        PantryContents contents = contents(stack);
        if (!contents.isEmpty()) {
            Item item = contents.item().get();
            tooltip.accept(Component.translatable(key + (contents.units() > baseUnits ? "heaped" : "levelled"), contents.units(), item.getName(new ItemStack(item))).withStyle(ChatFormatting.GOLD));
        }
    }

    // ---- The reading HUD: the container looked at ----

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        PantryContainer container = lookedAt(level, player);
        String key = "pantry." + PCReferences.MODID + ".";
        if (container != null) {
            List<Component> lines = new java.util.ArrayList<>(Pantry.readings(container));
            // What's in the spoon or cup held
            PantryContents held = contents(stack);
            lines.add(held.isEmpty() ? Component.translatable(key + "tool_empty", stack.getHoverName()).withStyle(ChatFormatting.DARK_GRAY)
                    : Component.translatable(key + (held.units() > baseUnits ? "tool_heaped" : "tool_level"), stack.getHoverName(), held.units(),
                    held.item().get().getName(new ItemStack(held.item().get()))).withStyle(ChatFormatting.GRAY));
            return ReadingPaper.of(lines);
        }
        // Not looking at a kitchen container: nothing (how it's used is in the cookbook's Tools)
        return null;
    }

    /** How the measuring tools are used (the cookbook's Tools tab). */
    public static List<Component> howTo() {
        String key = "pantry." + PCReferences.MODID + ".";
        return List.of(
                Component.translatable(key + "title").withStyle(ChatFormatting.BOLD),
                Component.translatable(key + "look").withStyle(ChatFormatting.GRAY),
                Component.translatable(key + "help_scoop"),
                Component.translatable(key + "help_level"),
                Component.translatable(key + "help_pour"),
                Component.translatable(key + "help_jars"),
                Component.translatable(key + "help_label"));
    }

    /** The kitchen container the player looks at: a set-down jar, a jar on a rack, a canister or a bag. */
    public static @Nullable PantryContainer lookedAt(Level level, Player player) {
        double reach = player.blockInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(reach));
        HitResult block = player.pick(reach, 1.0F, false);
        double blockDistance = block.getType() == HitResult.Type.MISS ? reach * reach : block.getLocation().distanceToSqr(eye);
        AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, eye, end, box, e -> e instanceof PantryItemEntity, blockDistance);
        if (entity != null && entity.getEntity() instanceof PantryItemEntity placed && placed.container() != null) return placed.container();
        if (block instanceof BlockHitResult blockHit && block.getType() == HitResult.Type.BLOCK) {
            var at = level.getBlockEntity(blockHit.getBlockPos());
            if (at instanceof PantryContainer container) return container;
            // A jar on a spice rack: the one aimed at
            if (at instanceof SpiceRackBlockEntity rack) return rack.container(SpiceRackBlock.slotAt(level.getBlockState(blockHit.getBlockPos()), blockHit.getBlockPos(), block.getLocation()));
        }
        return null;
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "pantry";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public @Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        // The spice in what's looked at, and how much
        PantryContainer container = lookedAt(level, player);
        return container == null ? null : com.mowmaster.projectcookbook.Hud.HudLine.fromPaper(Pantry.readings(container), 1);
    }
}
