package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import java.util.List;

/**
 * What being tipsy (Brewing/TipsyEffect) does to your view and controls: a slight blur at level 1 and more at 2 (our
 * post effects, assets/projectcookbook/post_effect/tipsy_light and tipsy_heavy), the controls back to front from 3, the
 * world turning from 4 (faster from 5).
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class TipsyClient {
    private TipsyClient() {}

    private static final Identifier LIGHT = Identifier.fromNamespaceAndPath(PCReferences.MODID, "tipsy_light");
    private static final Identifier HEAVY = Identifier.fromNamespaceAndPath(PCReferences.MODID, "tipsy_heavy");
    /** Degrees a tick the world turns at level 4, and from level 5. */
    private static final float SLOW_TURN = 0.5F;
    private static final float FAST_TURN = 2.0F;

    /** The local player's tipsy level (1 to 9), or 0. */
    private static int level() {
        LocalPlayer player = Minecraft.getInstance().player;
        MobEffectInstance tipsy = player != null ? player.getEffect(PCMobEffects.TIPSY) : null;
        return tipsy != null ? tipsy.getAmplifier() + 1 : 0;
    }

    /** The blur: kept in the player's post effects (vanilla clears that list at times; we put ours back each tick). */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        int level = level();
        List<Identifier> effects = player.getActivePostEffects();
        Identifier wanted = level == 1 ? LIGHT : level >= 2 ? HEAVY : null;
        if (wanted != LIGHT) effects.remove(LIGHT);
        if (wanted != HEAVY) effects.remove(HEAVY);
        if (wanted != null && !effects.contains(wanted)) effects.add(wanted);
    }

    /** Level 3 on: forward is back, left is right. */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (level() < 3) return;
        var input = event.getInput();
        Input keys = input.keyPresses;
        input.keyPresses = new Input(keys.backward(), keys.forward(), keys.right(), keys.left(), keys.jump(), keys.shift(), keys.sprint());
        input.moveVector = new Vec2(-input.moveVector.x, -input.moveVector.y);
    }

    /** Level 4 on: the world slowly turns (faster from 5). */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        int level = level();
        if (level < 4 || Minecraft.getInstance().level == null) return;
        float time = Minecraft.getInstance().level.getGameTime() + (float) event.getPartialTick();
        event.setRoll(event.getRoll() + (time * (level >= 5 ? FAST_TURN : SLOW_TURN)) % 360.0F);
    }
}
