package com.mowmaster.projectcookbook.Food;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

/**
 * Eating food gives its effects (FoodEffects), and what the food effects that aren't just attributes do:
 *   Stone Skin   physical damage cut      Thorns       hurts attackers         Fungal   Poison, Mining Fatigue, Slowness can't take hold
 *   Insight      more experience          Gathering    items drift in          Photosynthesis, Green Thumb   their ticks
 *   Quarrying, Lumbering, Digging, Reaping   one kind of tool faster          Tool Sense   the right tool comes to hand
 *   Purifying    harmful effects half as long                                  Second Wind  a heal when health runs low
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class FoodEffectEvents {
    private FoodEffectEvents() {}

    /** Anything eaten or drunk. getItem() is the stack as it was before eating (plates call FoodEffects.eat themselves). */
    @SubscribeEvent
    public static void onFinishUsingItem(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack eaten = event.getItem();
        if (!eaten.has(DataComponents.CONSUMABLE)) return;
        FoodEffects.eat(player, eaten);
    }

    private static int level(LivingEntity entity, Holder<MobEffect> effect) {
        MobEffectInstance instance = entity.getEffect(effect);
        return instance == null ? 0 : instance.getAmplifier() + 1;
    }

    // Stone Skin: physical damage (anything armour can stop) cut 15% a level, up to 60%
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        int stone = level(event.getEntity(), PCMobEffects.STONE_SKIN);
        if (stone > 0 && !event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            event.setAmount(event.getAmount() * (1 - Math.min(0.6F, 0.15F * stone)));
        }
    }

    // Thorns: whoever hits you takes half a heart a level back (not thorns from thorns)
    @SubscribeEvent
    public static void onDamageDealt(LivingDamageEvent.Post event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        // Second Wind: dropping below a third of your health heals 2 hearts a level, and it's used up
        int secondWind = level(victim, PCMobEffects.SECOND_WIND);
        if (secondWind > 0 && victim.isAlive() && victim.getHealth() < victim.getMaxHealth() / 3.0F) {
            victim.heal(4.0F * secondWind);
            victim.removeEffect(PCMobEffects.SECOND_WIND);
        }
        if (event.getHealthDamage() <= 0 || !(source.getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        int thorns = level(victim, PCMobEffects.THORNS);
        if (thorns > 0 && !source.is(DamageTypes.THORNS) && victim.level() instanceof ServerLevel level) {
            attacker.hurtServer(level, level.damageSources().thorns(victim), thorns);
        }
    }

    private static boolean fungalImmune(MobEffect effect) {
        return effect == MobEffects.POISON.value() || effect == MobEffects.MINING_FATIGUE.value() || effect == MobEffects.SLOWNESS.value();
    }

    // Fungal: Poison, Mining Fatigue and Slowness can't take hold
    // Set while Purifying adds its shortened copy, so that copy isn't shortened again
    private static final ThreadLocal<Boolean> PURIFYING = ThreadLocal.withInitial(() -> false);

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        MobEffectInstance incoming = event.getEffectInstance();
        if (entity.hasEffect(PCMobEffects.FUNGAL) && fungalImmune(incoming.getEffect().value())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            return;
        }
        // Purifying: a harmful effect takes hold for half as long
        if (entity.hasEffect(PCMobEffects.PURIFYING) && !incoming.getEffect().value().isBeneficial() && !incoming.isInfiniteDuration()
                && incoming.getDuration() > 1 && !PURIFYING.get()) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            PURIFYING.set(true);
            try {
                entity.addEffect(new MobEffectInstance(incoming.getEffect(), Math.max(1, incoming.getDuration() / 2), incoming.getAmplifier(),
                        incoming.isAmbient(), incoming.isVisible(), incoming.showIcon()), event.getEffectSource());
            } finally {
                PURIFYING.set(false);
            }
        }
    }

    // ---- Grains: tools ----

    // Quarrying, Lumbering, Digging, Reaping: their tool, on what it's for, 25% faster a level
    @SubscribeEvent
    public static void onBreakSpeed(net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        ItemStack tool = player.getMainHandItem();
        BlockState state = event.getState();
        int level = 0;
        if (tool.is(net.minecraft.tags.ItemTags.PICKAXES) && state.is(BlockTags.MINEABLE_WITH_PICKAXE)) level = level(player, PCMobEffects.QUARRYING);
        else if (tool.is(net.minecraft.tags.ItemTags.AXES) && state.is(BlockTags.MINEABLE_WITH_AXE)) level = level(player, PCMobEffects.LUMBERING);
        else if (tool.is(net.minecraft.tags.ItemTags.SHOVELS) && state.is(BlockTags.MINEABLE_WITH_SHOVEL)) level = level(player, PCMobEffects.DIGGING);
        else if (tool.is(net.minecraft.tags.ItemTags.HOES) && state.is(BlockTags.MINEABLE_WITH_HOE)) level = level(player, PCMobEffects.REAPING);
        if (level > 0) event.setNewSpeed(event.getNewSpeed() * (1.0F + 0.25F * level));
    }

    // Tool Sense: starting to break a block switches to the hotbar tool that mines it fastest (and gets its drops)
    @SubscribeEvent
    public static void onStartBreaking(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START
                || !(event.getEntity() instanceof ServerPlayer player) || !player.hasEffect(PCMobEffects.TOOL_SENSE)) {
            return;
        }
        BlockState state = player.level().getBlockState(event.getPos());
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        int best = inventory.getSelectedSlot();
        float bestSpeed = toolSpeed(inventory.getItem(best), state);
        for (int slot = 0; slot < net.minecraft.world.entity.player.Inventory.getSelectionSize(); slot++) {
            float speed = toolSpeed(inventory.getItem(slot), state);
            if (speed > bestSpeed) {
                best = slot;
                bestSpeed = speed;
            }
        }
        if (best != inventory.getSelectedSlot()) {
            inventory.setSelectedSlot(best);
            // The client chooses the held slot; tell it about the change
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket(best));
        }
    }

    // How fast a stack mines the block (0 if the block needs a tool and this one won't get its drops)
    private static float toolSpeed(ItemStack stack, BlockState state) {
        if (state.requiresCorrectToolForDrops() && !stack.isCorrectToolForDrops(state)) return 0;
        return stack.getDestroySpeed(state);
    }

    // Tool Sense: a tool that breaks is replaced by another of the same from the inventory (next tick, once it's gone)
    @SubscribeEvent
    public static void onToolBroke(net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() == null || !player.hasEffect(PCMobEffects.TOOL_SENSE)) return;
        ItemStack broken = event.getOriginal();
        net.minecraft.world.InteractionHand hand = event.getHand();
        net.minecraft.server.MinecraftServer server = player.level().getServer();
        server.schedule(new net.minecraft.server.TickTask(server.getTickCount() + 1, () -> {
            if (!player.getItemInHand(hand).isEmpty()) return;
            net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack spare = inventory.getItem(slot);
                if (!spare.isEmpty() && spare.is(broken.getItem()) && spare != player.getItemInHand(hand)) {
                    player.setItemInHand(hand, spare.copy());
                    inventory.setItem(slot, ItemStack.EMPTY);
                    return;
                }
            }
        }));
    }

    // An effect a player gets for the first time unlocks in the cookbook's Effects tab (if food can give it)
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof ServerPlayer player) FoodEffects.discover(player, event.getEffectInstance().getEffect());
    }

    // Insight: a quarter more experience a level
    @SubscribeEvent
    public static void onXpChange(PlayerXpEvent.XpChange event) {
        int insight = level(event.getEntity(), PCMobEffects.INSIGHT);
        if (insight > 0 && event.getAmount() > 0) event.setAmount(Math.round(event.getAmount() * (1 + 0.25F * insight)));
    }

    // ---- Ticks ----

    /** Gathering: items and experience within 3 blocks (a block more a level) drift in. */
    public static void gatherTick(ServerLevel level, LivingEntity entity, int amplifier) {
        double radius = 3 + amplifier;
        Vec3 centre = entity.position().add(0, entity.getBbHeight() / 2, 0);
        for (Entity loose : level.getEntities(entity, entity.getBoundingBox().inflate(radius), other -> other instanceof ItemEntity || other instanceof ExperienceOrb)) {
            Vec3 pull = centre.subtract(loose.position());
            if (pull.lengthSqr() < 1) continue;
            Vec3 step = pull.normalize().scale(0.06);
            loose.push(step.x, step.y, step.z);
            loose.needsSync = true;
        }
    }

    /** Photosynthesis: in sunlight half a heart; under cover a player is fed a little instead. */
    public static void photosynthesisTick(ServerLevel level, LivingEntity entity, int amplifier) {
        BlockPos head = BlockPos.containing(entity.getEyePosition());
        if (level.canSeeSky(head)) {
            if (level.isBrightOutside() && !level.isRainingAt(head) && entity.getHealth() < entity.getMaxHealth()) entity.heal(1.0F);
        } else if (entity instanceof Player player) {
            player.getFoodData().eat(1, 0.5F);
        }
    }

    /** Green Thumb: a crop within 4 blocks (a block more a level) grows a step. */
    public static void greenThumbTick(ServerLevel level, LivingEntity entity, int amplifier) {
        RandomSource random = entity.getRandom();
        int r = 4 + amplifier;
        BlockPos center = entity.blockPosition();
        for (int attempt = 0; attempt < 8; attempt++) {
            BlockPos pos = center.offset(random.nextInt(r * 2 + 1) - r, random.nextInt(5) - 2, random.nextInt(r * 2 + 1) - r);
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.CROPS) && state.isRandomlyTicking()) {
                state.randomTick(level, pos, random);
                return;
            }
        }
    }
}
