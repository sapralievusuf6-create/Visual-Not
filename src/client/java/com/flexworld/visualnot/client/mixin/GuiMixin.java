package com.flexworld.visualnot.client.mixin;

import com.flexworld.visualnot.client.HudRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
	@Inject(method = "render", at = @At("TAIL"))
	private void visualnot$renderHud(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
		HudRenderer.render(graphics, Minecraft.getInstance(), false);
	}
}
