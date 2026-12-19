package com.flexworld.visualnot.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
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
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			double scale = HudConfig.getScale();
			for (HudConfig.Widget widget : HudConfig.Widget.values()) {
				HudConfig.Position position = HudConfig.getPosition(widget);
				if (event.x() >= position.x && event.x() <= position.x + widget.width * scale
						&& event.y() >= position.y && event.y() <= position.y + widget.height * scale) {
					dragging = widget;
					dragOffsetX = event.x() - position.x;
					dragOffsetY = event.y() - position.y;
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (dragging != null && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			double scale = HudConfig.getScale();
			double x = Math.max(0, Math.min(width - dragging.width * scale, event.x() - dragOffsetX));
			double y = Math.max(0, Math.min(height - dragging.height * scale, event.y() - dragOffsetY));
			HudConfig.setPosition(dragging, x, y);
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			dragging = null;
			HudConfig.save();
			return true;
		}
		return super.mouseReleased(event);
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
