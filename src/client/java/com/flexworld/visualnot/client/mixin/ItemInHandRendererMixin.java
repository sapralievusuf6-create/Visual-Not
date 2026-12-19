package com.flexworld.visualnot.client.mixin;

import com.flexworld.visualnot.client.VisualNotClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
	@Inject(method = "renderArmWithItem", at = @At("HEAD"))
	private void visualnot$shrinkHeldItem(AbstractClientPlayer player, float partialTick, float pitch,
			InteractionHand hand, float swingProgress, ItemStack stack, float equippedProgress,
			PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo callbackInfo) {
		if (VisualNotClient.isFeatureEnabled(VisualNotClient.Feature.SMALL_ITEMS) && isSmallItem(stack)) {
			poseStack.pushPose();
			poseStack.translate(0.0F, -0.1F, 0.0F);
			poseStack.scale(0.75F, 0.75F, 0.75F);
		}
	}

	@Inject(method = "renderArmWithItem", at = @At("TAIL"))
	private void visualnot$restoreItemPose(AbstractClientPlayer player, float partialTick, float pitch,
			InteractionHand hand, float swingProgress, ItemStack stack, float equippedProgress,
			PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo callbackInfo) {
		if (VisualNotClient.isFeatureEnabled(VisualNotClient.Feature.SMALL_ITEMS) && isSmallItem(stack)) {
			poseStack.popPose();
		}
	}

	private static boolean isSmallItem(ItemStack stack) {
		return stack.is(Items.SHIELD)
				|| stack.is(Items.TOTEM_OF_UNDYING)
				|| stack.is(Items.GOLDEN_APPLE)
				|| stack.is(Items.ENCHANTED_GOLDEN_APPLE)
				|| stack.is(Items.BOW)
				|| stack.is(Items.CROSSBOW)
				|| stack.is(Items.TRIDENT)
				|| stack.is(Items.MACE)
				|| stack.getItem() instanceof SwordItem
				|| stack.getItem() instanceof AxeItem;
	}
}
