package com.flexworld.visualnot.client.mixin;

import com.flexworld.visualnot.client.VisualNotClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
	@Inject(method = "renderFire", at = @At("HEAD"))
	private static void visualnot$lowerFire(PoseStack poseStack, CallbackInfo callbackInfo) {
		if (VisualNotClient.isFeatureEnabled(VisualNotClient.Feature.LOW_FIRE)) {
			poseStack.pushPose();
			poseStack.translate(0.0F, -0.35F, 0.0F);
		}
	}

	@Inject(method = "renderFire", at = @At("TAIL"))
	private static void visualnot$restoreFirePose(PoseStack poseStack, CallbackInfo callbackInfo) {
		if (VisualNotClient.isFeatureEnabled(VisualNotClient.Feature.LOW_FIRE)) {
			poseStack.popPose();
		}
	}
}
