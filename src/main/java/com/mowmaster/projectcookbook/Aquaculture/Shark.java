package com.mowmaster.projectcookbook.Aquaculture;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AgeableWaterCreature;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A shark: a hunter of the open ocean. Built on the dolphin (its body, swimming and animation), but it breathes water
 * (no surfacing; it drowns on land), plays with no one and brings no treasure. It hunts fish, squid and anything
 * swimming nearby, players included, and is a predator to fish farms (projectcookbook:fish_predators). Butchered, it
 * gives shark fins (for shark fin soup) and shark meat.
 */
public class Shark extends Dolphin {
    public Shark(EntityType<? extends Shark> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Dolphin.createAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.MOVEMENT_SPEED, 1.4)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 10));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // Anyone swimming close by (not on land or in a boat)
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                (target, level) -> target.isInWater() && !target.isPassenger()));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractFish.class, 20, true, false, null));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, AgeableWaterCreature.class, 40, true, false,
                (target, level) -> !(target instanceof Shark) && !(target instanceof Dolphin)));
    }

    /** Breathes water as a fish does: never needs the surface; drowns on land. */
    @Override
    protected void handleAirSupply(int air) {
        if (!isAlive()) return;
        if (isInWater()) {
            setAirSupply(getMaxAirSupply());
            return;
        }
        setAirSupply(air - 1);
        if (getAirSupply() <= -20) {
            setAirSupply(0);
            if (level() instanceof ServerLevel server) hurtServer(server, damageSources().drown(), 2.0F);
        }
    }

    /** No treats, no treasure. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public Dolphin getBreedOffspring(ServerLevel level, net.minecraft.world.entity.AgeableMob partner) {
        return null;
    }
}
