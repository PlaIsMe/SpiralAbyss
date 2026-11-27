package com.pla.spiral_abyss.fabric.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pla.spiral_abyss.client.renderer.AbyssSkyEffects;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class AbyssSkyMixin {
    @Shadow private ClientLevel level;
    @Shadow private int ticks;

    // Fabric's registered sky renderer always cancels the normal sky pass, even if it draws nothing.
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void spiralAbyss$renderSky(PoseStack pose, Matrix4f projection, float partialTick,
                                       Camera camera, boolean foggy, Runnable setupFog, CallbackInfo ci) {
        if (level.effects() instanceof AbyssSkyEffects sky
                && sky.renderSky(level, ticks, partialTick, pose, camera, projection, foggy, setupFog)) {
            ci.cancel();
        }
    }
}
