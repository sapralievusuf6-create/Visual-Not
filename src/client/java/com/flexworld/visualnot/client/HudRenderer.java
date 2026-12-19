package com.flexworld.visualnot.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

public final class HudRenderer {
	private static final int PANEL = 0xD91A202C;
	private static final int ACCENT = 0xFF63D6C5;
	private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
	private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();

	private HudRenderer() {
	}

	public static void recordClick(int button) {
		if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
			long now = System.currentTimeMillis();
			Deque<Long> clicks = button == GLFW.GLFW_MOUSE_BUTTON_LEFT ? LEFT_CLICKS : RIGHT_CLICKS;
			clicks.addLast(now);
			pruneClicks(clicks, now);
		}
	}

	public static void render(GuiGraphics graphics, Minecraft client, boolean editor) {
		if (client.player == null || (!editor && client.screen instanceof HudEditorScreen)) {
			return;
		}
		for (HudConfig.Widget widget : HudConfig.Widget.values()) {
			if (!editor && !VisualNotClient.isFeatureEnabled(featureFor(widget))) {
				continue;
			}
			renderWidget(graphics, client, widget, editor);
		}
	}

	static boolean isFeatureEnabled(HudConfig.Widget widget) {
		return VisualNotClient.isFeatureEnabled(featureFor(widget));
	}

	private static VisualNotClient.Feature featureFor(HudConfig.Widget widget) {
		return switch (widget) {
			case INFO -> VisualNotClient.Feature.INFO_HUD;
			case FIGHT -> VisualNotClient.Feature.FIGHT_HUD;
			case ARMOR -> VisualNotClient.Feature.ARMOR_HUD;
		};
	}

	private static void renderWidget(GuiGraphics graphics, Minecraft client, HudConfig.Widget widget, boolean editor) {
		HudConfig.Position position = HudConfig.getPosition(widget);
		double scale = HudConfig.getScale();
		graphics.pose().pushMatrix();
		graphics.pose().translate((float) position.x, (float) position.y);
		graphics.pose().scale((float) scale, (float) scale);
		graphics.fill(0, 0, widget.width, widget.height, PANEL);
		graphics.fill(0, 0, 2, widget.height, ACCENT);
		if (editor) {
			graphics.fill(0, 0, widget.width, 1, ACCENT);
			graphics.fill(0, widget.height - 1, widget.width, widget.height, ACCENT);
		}
		switch (widget) {
			case INFO -> renderInfo(graphics, client);
			case FIGHT -> renderFight(graphics, client);
			case ARMOR -> renderArmor(graphics, client);
		}
		graphics.pose().popMatrix();
	}

	private static void renderInfo(GuiGraphics graphics, Minecraft client) {
		Player player = client.player;
		int latency = -1;
		if (client.getConnection() != null) {
			PlayerInfo info = client.getConnection().getPlayerInfo(player.getUUID());
			if (info != null) {
				latency = info.getLatency();
			}
		}
		String ping = "MS " + (latency < 0 ? "--" : latency);
		graphics.drawString(client.font, "FPS " + client.getFps(), 8, 7, 0xFFFFFFFF);
		graphics.drawString(client.font, "L " + clickCount(LEFT_CLICKS), 82, 7, 0xFFFFFFFF);
		graphics.drawString(client.font, "R " + clickCount(RIGHT_CLICKS), 128, 7, 0xFFFFFFFF);
		graphics.drawString(client.font, ping, 8, 22, 0xFFFFFFFF);
		graphics.drawString(client.font, String.format(java.util.Locale.ROOT, "GPS X %.1f Y %.1f Z %.1f  %s",
				player.getX(), player.getY(), player.getZ(), direction(player)), 8, 33, 0xFFCFD7E6);
	}

	private static void renderFight(GuiGraphics graphics, Minecraft client) {
		Entity target = null;
		HitResult hit = client.hitResult;
		if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity living && living.isAlive()) {
			target = living;
		}
		graphics.drawString(client.font, "TARGET & FIGHT HUD", 8, 6, ACCENT);
		if (target instanceof LivingEntity living) {
			graphics.drawString(client.font, living.getDisplayName(), 8, 19, 0xFFFFFFFF);
			String health = String.format(java.util.Locale.ROOT, "%.1f / %.1f ❤",
					living.getHealth(), living.getMaxHealth());
			graphics.drawString(client.font, health, 8, 32, 0xFFFF7777);
			graphics.drawString(client.font, String.format(java.util.Locale.ROOT, "%.1f m", client.player.distanceTo(living)),
					108, 32, 0xFFCFD7E6);
		} else {
			graphics.drawString(client.font, "Цель не выбрана", 8, 24, 0xFFCFD7E6);
		}
	}

	private static void renderArmor(GuiGraphics graphics, Minecraft client) {
		Player player = client.player;
		graphics.drawString(client.font, "БРОНЯ / РАСХОДНИКИ", 8, 6, ACCENT);
		int x = 8;
		for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[] {
				net.minecraft.world.entity.EquipmentSlot.HEAD,
				net.minecraft.world.entity.EquipmentSlot.CHEST,
				net.minecraft.world.entity.EquipmentSlot.LEGS,
				net.minecraft.world.entity.EquipmentSlot.FEET
		}) {
			ItemStack stack = player.getItemBySlot(slot);
			String durability = stack.isEmpty() || !stack.isDamageableItem() ? "--"
					: Integer.toString(Math.max(0, stack.getMaxDamage() - stack.getDamageValue()));
			graphics.drawString(client.font, durability, x, 21, 0xFFFFFFFF);
			x += 34;
		}
		int goldenApples = count(player, Items.GOLDEN_APPLE) + count(player, Items.ENCHANTED_GOLDEN_APPLE);
		graphics.drawString(client.font, "Тотемы " + count(player, Items.TOTEM_OF_UNDYING)
				+ "  Золотые яблоки " + goldenApples, 8, 35, 0xFFCFD7E6);
	}

	private static int count(Player player, net.minecraft.world.item.Item item) {
		int total = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(item)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	private static int clickCount(Deque<Long> clicks) {
		long now = System.currentTimeMillis();
		pruneClicks(clicks, now);
		return clicks.size();
	}

	private static void pruneClicks(Deque<Long> clicks, long now) {
		while (!clicks.isEmpty() && now - clicks.peekFirst() >= 1000L) {
			clicks.removeFirst();
		}
	}

	private static String direction(Player player) {
		return switch (player.getDirection()) {
			case NORTH -> "N";
			case SOUTH -> "S";
			case WEST -> "W";
			case EAST -> "E";
			default -> "?";
		};
	}
}
