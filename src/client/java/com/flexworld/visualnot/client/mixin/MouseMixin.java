package com.flexworld.visualnot.client.mixin;

import com.flexworld.visualnot.client.HudRenderer;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseMixin {
	@Inject(method = "onPress", at = @At("HEAD"))
	private void visualnot$recordClick(long window, int button, int action, int modifiers, CallbackInfo callbackInfo) {
		if (action == 1) {
			HudRenderer.recordClick(button);
		}
	}
}
