package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Butchery.CarcassMob;
import com.mowmaster.projectcookbook.Cooking.Cooktop;
import com.mowmaster.projectcookbook.Cooking.CookwareItem;
import com.mowmaster.projectcookbook.Cooking.CookwareMaterial;
import com.mowmaster.projectcookbook.Cooking.CookwareType;
import com.mowmaster.projectcookbook.Butchery.HangingCarcassEntity;
import com.mowmaster.projectcookbook.Husbandry.FatteningFeed;
import com.mowmaster.projectcookbook.Food.FreshState;
import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.Food.Temperature;
import com.mowmaster.projectcookbook.Nutrition.FoodGroup;
import com.mowmaster.projectcookbook.Nutrition.FoodGroups;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.DishData;
import com.mowmaster.projectcookbook.Plating.Garnish;
import com.mowmaster.projectcookbook.Plating.PlateItem;
import com.mowmaster.projectcookbook.Plating.PlateContents;
import com.mowmaster.projectcookbook.Plating.Serving;
import com.mowmaster.projectcookbook.Plating.ServingDishContents;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Quality.QualityTool;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Quality, food group and tool lines, right under the item name. */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public class PCTooltipEvents {
    private static final String PREFIX = "tooltip." + PCReferences.MODID + ".";

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        // Until the player has found the mod (held the cookbook or a tool: Hud/Discovery), it keeps quiet: no lines of
        // ours, and our items show just their names
        if (event.getEntity() != null && !com.mowmaster.projectcookbook.Hud.Discovery.isDiscovered(event.getEntity())) {
            if (BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(PCReferences.MODID) && event.getToolTip().size() > 1) {
                Component name = event.getToolTip().getFirst();
                event.getToolTip().clear();
                event.getToolTip().add(name);
            }
            return;
        }
        List<Component> lines = new ArrayList<>();

        // Only stacks that have a quality; plain vanilla items (Poor by default) don't get the line.
        Integer quality = stack.get(PCDataComponents.QUALITY.get());
        if (quality != null) {
            lines.add(Component.translatable(PREFIX + "quality", QualityTier.describe(quality)).withStyle(ChatFormatting.GRAY));
        }

        FoodGroups groups = stack.typeHolder().getData(PCDataMaps.FOOD_GROUPS);
        if (groups != null && !groups.values().isEmpty()) {
            MutableComponent list = Component.empty();
            boolean first = true;
            for (Map.Entry<FoodGroup, Float> entry : groups.values().entrySet()) {
                if (!first) list.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
                list.append(entry.getKey().displayName());
                first = false;
            }
            lines.add(Component.translatable(PREFIX + "food_groups", list).withStyle(ChatFormatting.GRAY));
        }

        // Smoked (or being smoked): its smoke, flavour and how it came out
        com.mowmaster.projectcookbook.Smoking.SmokedFood smoked = stack.get(PCDataComponents.SMOKED.get());
        if (smoked != null) lines.addAll(smoked.describe());
        // Wood chips: what their smoke is like in a smoker box
        if (stack.is(com.mowmaster.projectcookbook.Registry.PCArborist.WOOD_CHIPS.get()) && stack.has(PCDataComponents.WOOD.get())) {
            lines.add(Component.translatable(PREFIX + "smoker_box_chips").withStyle(ChatFormatting.DARK_GRAY));
        }

        // A fattened animal's carcass
        Integer fatness = stack.get(PCDataComponents.FATNESS.get());
        if (fatness != null) {
            lines.add(Component.translatable(PREFIX + "fatness", HangingCarcassEntity.fatnessDots(fatness)).withStyle(ChatFormatting.GOLD));
        }

        // Fattening feed: which animals it's for
        FatteningFeed feed = stack.typeHolder().getData(PCDataMaps.FATTENING_FEEDS);
        if (feed != null && !feed.animals().isEmpty()) {
            MutableComponent animals = Component.empty();
            for (int i = 0; i < feed.animals().size(); i++) {
                if (i > 0) animals.append(", ");
                animals.append(feed.animals().get(i).getDescription());
            }
            lines.add(Component.translatable(PREFIX + "fattening_feed", animals).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(PREFIX + "fattening_feed_how").withStyle(ChatFormatting.DARK_GRAY));
        }

        QualityTool tool = stack.typeHolder().getData(PCDataMaps.QUALITY_TOOLS);
        if (tool != null) {
            lines.add(Component.translatable(PREFIX + "tool_max_quality", QualityTier.describe(tool.maxLevel())).withStyle(ChatFormatting.GRAY));
            if (tool.bonus() > 0) {
                lines.add(Component.translatable(PREFIX + "tool_bonus", tool.bonus()).withStyle(ChatFormatting.GRAY));
            }
        }

        // Warm or chilled
        FreshState fresh = stack.get(PCDataComponents.FRESH.get());
        if (fresh != null) {
            Level level = event.getEntity() != null ? event.getEntity().level() : null;
            long gameTime = level != null ? level.getGameTime() : 0;
            if (fresh.isActive(gameTime)) lines.add(freshLine(fresh, gameTime));
        }

        // A served plate: what's on it
        PlateContents plated = stack.get(PCDataComponents.PLATE_CONTENTS.get());
        if (plated != null) {
            Level world = event.getEntity() != null ? event.getEntity().level() : null;
            for (Serving serving : plated.servings()) {
                if (serving.isFinished()) continue;
                ItemStack food = serving.foodStack();
                MutableComponent name = Component.empty().append(food.getHoverName().copy().withStyle(ChatFormatting.WHITE));
                Integer foodQuality = food.get(PCDataComponents.QUALITY.get());
                if (foodQuality != null) name.append(" ").append(QualityTier.describe(foodQuality));
                lines.add(Component.translatable(PREFIX + (serving.portion() ? "plate_portion" : "plate_food"), name).withStyle(ChatFormatting.GRAY));
                FreshState foodFresh = food.get(PCDataComponents.FRESH.get());
                if (foodFresh != null && world != null && foodFresh.isActive(world.getGameTime())) {
                    lines.add(Component.literal("  ").append(freshLine(foodFresh, world.getGameTime())));
                }
            }
            plated.garnish().ifPresent(g -> lines.add(Component.translatable(PREFIX + "plate_garnish", g.create().getHoverName()).withStyle(ChatFormatting.GRAY)));
        }
        if (PlateItem.isDirty(stack)) {
            lines.add(Component.translatable(PREFIX + "dirty_plate").withStyle(ChatFormatting.DARK_GRAY));
        }

        // Cookware: what it's like, and what a hot one picked up off a burner has in it
        CookwareItem cookware = CookwareItem.of(stack);
        if (cookware != null) {
            CookwareMaterial material = cookware.material();
            lines.add(Component.translatable(PREFIX + "cookware_heat_up", material.heatUpTicks() / 20).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(PREFIX + "cookware_retention", material.retentionTicks(0) * cookware.type().retentionMultiplier() / 20).withStyle(ChatFormatting.GRAY));
            // Room: slots (and how much each holds), and liquid for pots
            lines.add(Component.translatable(PREFIX + "cookware_slots", cookware.type().slots(material), cookware.type().slotUnits()).withStyle(ChatFormatting.GRAY));
            if (cookware.type().isPot()) lines.add(Component.translatable(PREFIX + "cookware_liquid", cookware.type().liquidUnits(material),
                    cookware.type().liquidUnits(material) / com.mowmaster.projectcookbook.Cooking.PotLiquidSource.BUCKET).withStyle(ChatFormatting.GRAY));
            if (!material.canBurnFood()) lines.add(Component.translatable(PREFIX + "cookware_never_burns").withStyle(ChatFormatting.DARK_PURPLE));
            if (cookware.type() == CookwareType.PAN) {
                lines.add(Cooktop.seasoningText(material, Cooktop.seasoningOf(stack)));
                lines.add(Component.translatable(PREFIX + (material.isNonStick() ? "cookware_non_stick" : "cookware_seasoning_how")).withStyle(ChatFormatting.DARK_GRAY));
            }
            Cooktop carried = stack.get(PCDataComponents.COOKTOP.get());
            if (carried != null) {
                Level world = event.getEntity() != null ? event.getEntity().level() : null;
                float heat = world != null ? carried.carriedHeat(world.getGameTime(), cookware.type(), material) : carried.heat();
                lines.add(Cooktop.heatText(heat));
                for (var slot : carried.pan()) lines.add(Component.literal("  ").append(slot.input().create().getHoverName()).append(" ").append(slot.progressBar()).withStyle(ChatFormatting.GRAY));
                if (carried.potResult() != null) lines.add(Component.literal("  ").append(carried.potResult().create().getHoverName()).withStyle(ChatFormatting.GRAY));
                else if (!carried.potIngredients().isEmpty()) lines.add(Component.translatable(PREFIX + "cookware_ingredients", carried.potIngredients().size()).withStyle(ChatFormatting.GRAY));
            }
        }

        // Compost: what it adds to the soil
        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Farming.CompostItem) {
            lines.add(Component.translatable(PREFIX + "compost", com.mowmaster.projectcookbook.Farming.CompostItem.describe(
                    com.mowmaster.projectcookbook.Farming.CompostItem.contents(stack))).withStyle(ChatFormatting.GRAY));
        }

        // Cooked by degrees: rare, medium or well done
        com.mowmaster.projectcookbook.Cooking.CookPreference.Degree degree = stack.get(PCDataComponents.DONENESS.get());
        if (degree != null) lines.add(Component.translatable("doneness." + PCReferences.MODID + "." + degree.getSerializedName())
                .withStyle(degree == com.mowmaster.projectcookbook.Cooking.CookPreference.Degree.RARE ? ChatFormatting.RED
                        : degree == com.mowmaster.projectcookbook.Cooking.CookPreference.Degree.MEDIUM ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GREEN));

        // A pot dish made stronger or weaker than its recipe (Cookbook/DishStrength)
        Map<Identifier, Float> strength = stack.get(PCDataComponents.DISH_STRENGTH.get());
        if (strength != null && !strength.isEmpty()) {
            float overall = com.mowmaster.projectcookbook.Cookbook.DishStrength.overall(strength);
            if (!com.mowmaster.projectcookbook.Cookbook.DishStrength.isAsAsked(overall)) lines.add(Component.translatable(PREFIX + (overall >= 1.0F ? "dish_hearty" : "dish_watery"), Math.round(overall * 100))
                    .withStyle(overall >= 1.0F ? ChatFormatting.GREEN : ChatFormatting.BLUE));
        }

        // Made with goat's (or mare's, or sheep's) milk (Food/DishMilk)
        com.mowmaster.projectcookbook.Dairy.MilkKind dishMilk = stack.get(PCDataComponents.DISH_MILK.get());
        if (dishMilk != null) lines.add(Component.translatable(PREFIX + "dish_milk", dishMilk.displayName()).withStyle(ChatFormatting.GRAY));

        // What eating it does (Food/FoodEffects)
        Level eatingWorld = event.getEntity() != null ? event.getEntity().level() : null;
        Component foodEffects = com.mowmaster.projectcookbook.Food.FoodEffects.describe(stack, eatingWorld);
        if (foodEffects != null) lines.add(foodEffects);

        // Cooked in too much oil
        if (stack.has(PCDataComponents.GREASY.get())) lines.add(Component.translatable(PREFIX + "greasy").withStyle(ChatFormatting.GOLD));

        // A carcass: which animal
        CarcassMob carcassMob = stack.get(PCDataComponents.CARCASS.get());
        if (carcassMob != null && carcassMob.entityType() != null) {
            Component animal = carcassMob.entityType().getDescription();
            lines.add((carcassMob.baby() ? Component.translatable("carcass." + PCReferences.MODID + ".young", animal) : animal.copy()).withStyle(ChatFormatting.GRAY));
        }

        // A carried serving dish
        ServingDishContents carriedDish = stack.get(PCDataComponents.SERVING_DISH_CONTENTS.get());
        if (carriedDish != null) {
            lines.add(Component.translatable(PREFIX + "serving_dish_contents", carriedDish.dish().create().getHoverName(), carriedDish.portionsLeft()).withStyle(ChatFormatting.GRAY));
        }

        // Plates: presentation
        if (stack.getItem() instanceof PlateItem plate) {
            lines.add(Component.translatable(PREFIX + "presentation", plate.tier().presentation()).withStyle(ChatFormatting.GRAY));
            if (plate.tier().isEdible()) lines.add(Component.translatable(PREFIX + "edible_plate").withStyle(ChatFormatting.DARK_GRAY));
        }

        Garnish garnish = stack.typeHolder().getData(PCDataMaps.GARNISHES);
        if (garnish != null) {
            lines.add(Component.translatable(PREFIX + "garnish", garnish.presentation()).withStyle(ChatFormatting.GRAY));
        }

        DishData dish = stack.typeHolder().getData(PCDataMaps.DISHES);
        if (dish != null) {
            lines.add(Component.translatable(PREFIX + "dish", dish.portions()).withStyle(ChatFormatting.GRAY));
        }

        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Arborist.CaskItem || stack.getItem() instanceof com.mowmaster.projectcookbook.Arborist.WoodPartItem) {
            Identifier wood = com.mowmaster.projectcookbook.Arborist.WoodItems.wood(stack);
            if (wood != null) lines.addAll(com.mowmaster.projectcookbook.Arborist.WoodTypes.describe(wood, false, true));
            if (stack.getItem() instanceof com.mowmaster.projectcookbook.Arborist.CaskItem) {
                lines.add(Component.translatable(PREFIX + "cask_capacity", com.mowmaster.projectcookbook.Arborist.CaskBlock.CAPACITY / 1000).withStyle(ChatFormatting.DARK_GRAY));
            }
        }

        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Arborist.WoodChipsItem) {
            Identifier wood = com.mowmaster.projectcookbook.Arborist.WoodChipsItem.wood(stack);
            if (wood != null) lines.addAll(com.mowmaster.projectcookbook.Arborist.WoodTypes.describe(wood, true, false));
        }

        com.mowmaster.projectcookbook.Brewing.Drink drink = stack.get(PCDataComponents.DRINK.get());
        if (drink != null) {
            Level clientLevel = net.minecraft.client.Minecraft.getInstance().level;
            long today = clientLevel != null ? com.mowmaster.projectcookbook.Brewing.Ageing.today(clientLevel) : 0L;
            if (stack.getItem() instanceof com.mowmaster.projectcookbook.Brewing.GlassItem) {
                // A glass: just what it is, how long it aged, and what it does
                lines.addAll(com.mowmaster.projectcookbook.Brewing.GlassItem.describe(stack, today));
            } else {
                com.mowmaster.projectcookbook.Brewing.BottleLabel label = stack.get(PCDataComponents.BOTTLE_LABEL.get());
                if (label != null && label.text().isPresent()) lines.add(drink.name().copy().withStyle(ChatFormatting.WHITE));
                lines.addAll(drink.describe(today));
                Integer amount = stack.get(PCDataComponents.DRINK_AMOUNT.get());
                if (amount != null) lines.add(Component.translatable(PREFIX + "bottle_amount", amount, com.mowmaster.projectcookbook.Brewing.DrinkContainers.BOTTLE).withStyle(ChatFormatting.GRAY));
            }
        }

        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Brewing.GlassItem && drink == null) {
            lines.addAll(com.mowmaster.projectcookbook.Brewing.GlassItem.describe(stack, 0L));
        }
        // Dairy: whose milk, and a cheese wheel's age
        com.mowmaster.projectcookbook.Dairy.MilkKind milkKind = stack.get(PCDataComponents.MILK_KIND.get());
        if (milkKind != null) lines.add(Component.translatable(PREFIX + "milk_kind", milkKind.displayName()).withStyle(ChatFormatting.GRAY));
        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Dairy.CheeseWheelItem) {
            Level dairyLevel = net.minecraft.client.Minecraft.getInstance().level;
            lines.addAll(com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.describe(stack, dairyLevel != null ? com.mowmaster.projectcookbook.Brewing.Ageing.today(dairyLevel) : 0L));
        }
        // Fishing: a tackle box's bait, a rod's tier, bait
        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Aquaculture.Fishing.TackleBoxItem) {
            lines.addAll(com.mowmaster.projectcookbook.Aquaculture.Fishing.TackleBoxItem.describe(stack));
        }
        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Aquaculture.Fishing.TieredRodItem rod) {
            var tier = rod.tier();
            lines.add(Component.translatable("fishing." + PCReferences.MODID + ".rod_stats", Math.round(tier.zoneBonus() * 100), Math.round(tier.catchRate() * 100), tier.lureTicks() / 20.0F, tier.luck()).withStyle(ChatFormatting.GRAY));
        }
        com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait bait = com.mowmaster.projectcookbook.Aquaculture.Fishing.TackleBoxItem.bait(stack);
        if (bait != null) lines.add(Component.translatable("fishing." + PCReferences.MODID + ".bait", bait.lureTicks() / 20.0F, bait.luck()).withStyle(ChatFormatting.DARK_AQUA));
        Component honey = com.mowmaster.projectcookbook.Apiarist.FlowerHoney.describe(stack);
        if (honey != null) lines.add(honey);
        Integer hiveCapacity = stack.get(PCDataComponents.HIVE_CAPACITY.get());
        if (hiveCapacity != null) lines.add(Component.translatable(PREFIX + "hive_capacity", hiveCapacity).withStyle(ChatFormatting.GOLD));
        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Apiarist.SmokerItem smoker) {
            lines.add(Component.translatable(PREFIX + "smoker_fuel", com.mowmaster.projectcookbook.Apiarist.SmokerItem.fuel(stack), smoker.tier().capacity()).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(PREFIX + "smoker_time", smoker.tier().smokeTicks() / 20).withStyle(ChatFormatting.DARK_GRAY));
        }

        com.mowmaster.projectcookbook.Brewing.Wort wort = stack.get(PCDataComponents.WORT.get());
        if (wort != null) lines.addAll(wort.describe());

        com.mowmaster.projectcookbook.Brewing.BrewSpice spice = stack.typeHolder().getData(PCDataMaps.BREW_SPICES);
        if (spice != null) {
            lines.add(Component.translatable(PREFIX + "brew_spice", Component.translatable("flavor." + PCReferences.MODID + "." + spice.note())).withStyle(ChatFormatting.GOLD));
        }

        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Farming.CompostBagItem) {
            lines.add(com.mowmaster.projectcookbook.Farming.CompostBagItem.describe(stack, event.getEntity()));
            com.mowmaster.projectcookbook.Farming.CompostContents next = com.mowmaster.projectcookbook.Farming.CompostBagItem.next(stack);
            if (next != null) lines.add(Component.translatable(PREFIX + "compost_bag_next", com.mowmaster.projectcookbook.Farming.CompostItem.describe(next)).withStyle(ChatFormatting.GRAY));
        }

        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Farming.WateringCanItem) {
            lines.add(com.mowmaster.projectcookbook.Farming.WateringCanItem.waterLine(stack));
        }

        // Seed genes (from crop sticks): "Genes: GGYHWX", and what they do with shift held
        com.mowmaster.projectcookbook.Farming.CropGenes genes = stack.get(PCDataComponents.SEED_GENES.get());
        if (genes != null) {
            lines.add(Component.translatable(PREFIX + "genes", genes.describe()).withStyle(ChatFormatting.GRAY));
            if (net.minecraft.client.Minecraft.getInstance().hasShiftDown()) {
                for (com.mowmaster.projectcookbook.Farming.Gene gene : com.mowmaster.projectcookbook.Farming.Gene.values()) {
                    int count = genes.count(gene);
                    if (count > 0) lines.add(Component.literal("  " + count + "× ").append(gene.displayName())
                            .append(Component.translatable(PREFIX + "gene." + gene.name().toLowerCase()).withStyle(ChatFormatting.DARK_GRAY)));
                }
            }
        }

        if (!lines.isEmpty()) {
            List<Component> tooltip = event.getToolTip();
            tooltip.addAll(Math.min(1, tooltip.size()), lines);
        }
    }

    /** "Warm (2:30)" / "Chilled (3:10)" / "Fresh from the oven" */
    private static Component freshLine(FreshState fresh, long gameTime) {
        boolean hot = fresh.temperature() == Temperature.HOT;
        long seconds = Freshness.secondsLeft(fresh, gameTime);
        Component text = seconds < 0
                ? Component.translatable(PREFIX + "fresh_from_oven")
                : Component.translatable(PREFIX + (hot ? "warm" : "chilled"), String.format("%d:%02d", seconds / 60, seconds % 60));
        return Component.empty().append(text).withStyle(hot ? ChatFormatting.GOLD : ChatFormatting.AQUA);
    }
}
