package com.flexworld.visualnot.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

public final class HudEditorScreen extends Screen {
	private final Screen parent;
	private HudConfig.Widget dragging;
	private double dragOffsetX;
	private double dragOffsetY;

	HudEditorScreen(Screen parent) {
		super(Component.literal("VisualNot — редактор HUD"));
		this.parent = parent;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, width, height, 0x8A000000);
		HudRenderer.render(graphics, Minecraft.getInstance(), true);
		graphics.drawCenteredString(font, "Зажмите виджет и перетащите • масштаб меняется в меню • Esc — назад",
				width / 2, height - 20, 0xFFFFFFFF);
		super.render(graphics, mouseX, mouseY, delta);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			double scale = HudConfig.getScale();
			for (HudConfig.Widget widget : HudConfig.Widget.values()) {
				HudConfig.Position position = HudConfig.getPosition(widget);
				if (mouseX >= position.x && mouseX <= position.x + widget.width * scale
						&& mouseY >= position.y && mouseY <= position.y + widget.height * scale) {
					dragging = widget;
					dragOffsetX = mouseX - position.x;
					dragOffsetY = mouseY - position.y;
					return true;
				}
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
		if (dragging != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			double scale = HudConfig.getScale();
			double x = Math.max(0, Math.min(width - dragging.width * scale, mouseX - dragOffsetX));
			double y = Math.max(0, Math.min(height - dragging.height * scale, mouseY - dragOffsetY));
			HudConfig.setPosition(dragging, x, y);
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (dragging != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			dragging = null;
			HudConfig.save();
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
			Minecraft.getInstance().setScreen(parent);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
