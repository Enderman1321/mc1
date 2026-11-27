package com.myvisuals.mixin;

import com.myvisuals.Config;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wizualna "dramatyczna smierc": podczas animacji smierci cialo robi podskok i obrot.
 * require = 0 sprawia, ze przy niezgodnosci wersji mixin sie po prostu wylaczy zamiast
 * wywalac gre.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Inject(method = "setupTransforms", at = @At("TAIL"), require = 0)
    private void myvisuals$dramaticDeath(LivingEntityRenderState state, MatrixStack matrices,
                                         float bodyYaw, float baseHeight, CallbackInfo ci) {
        if (state.deathTime <= 0f || !Config.get().ragdoll) return;

        float t = Math.min(state.deathTime, 20f) / 20f;          // 0..1 w czasie animacji smierci
        float ease = 1f - (1f - t) * (1f - t);                    // szybki start, wyhamowanie
        float bounce = (float) Math.sin(t * Math.PI) * 0.7f;      // podskok w gore i opadniecie

        matrices.translate(0f, bounce, 0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ease * 420f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(ease * 35f));
    }
}
