package com.flexworld.visualnot.client;

import com.flexworld.visualnot.VisualNot;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

public class VisualNotClient implements ClientModInitializer {
	static final org.slf4j.Logger LOGGER = VisualNot.LOGGER;
	private static final Map<Feature, Boolean> ENABLED = new EnumMap<>(Feature.class);
	private static final Map<Feature, Integer> LAST_ALERT = new EnumMap<>(Feature.class);
	private static KeyMapping openMenuKey;
	private static boolean leftMouseWasDown;
	private static boolean rightMouseWasDown;
	private static int ticks;

	static {
		for (Feature feature : Feature.values()) {
			ENABLED.put(feature, true);
			LAST_ALERT.put(feature, -1000);
		}
		HudConfig.load(ENABLED);
	}

	@Override
	public void onInitializeClient() {
		openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.visualnot.open_menu",
				InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT,
				new KeyMapping.Category(VisualNot.id("visualnot"))));
		ClientTickEvents.END_CLIENT_TICK.register(VisualNotClient::onClientTick);
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof PauseScreen) {
				Screens.getButtons(screen).add(Button.builder(Component.literal("Visual-Not"),
						button -> client.setScreen(new SafetyMenuScreen()))
						.bounds((screen.width - 200) / 2, Math.max(0, screen.height - 32), 200, 24)
						.build());
			}
		});
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommandManager.literal("visualnot").executes(context -> {
					Minecraft client = Minecraft.getInstance();
					client.execute(() -> client.setScreen(new SafetyMenuScreen()));
					return 1;
				})));
		VisualNot.LOGGER.info("VisualNot safety tools initialized");
	}

	private static void onClientTick(Minecraft client) {
		recordMouseClicks(client);

		if (openMenuKey.consumeClick() && client.player != null && client.screen == null) {
			client.setScreen(new SafetyMenuScreen());
		}
		ticks++;

		if (client.player == null || client.level == null) {
			return;
		}

		Player player = client.player;
		if (isEnabled(Feature.NEARBY_PLAYER)) {
			Player nearest = client.level.players().stream()
					.filter(other -> other != player && other.distanceToSqr(player) <= 64.0)
					.min((first, second) -> Double.compare(first.distanceToSqr(player), second.distanceToSqr(player)))
					.orElse(null);
			if (nearest != null && alertReady(Feature.NEARBY_PLAYER, 60)) {
				alert(client, "Рядом игрок: " + nearest.getName().getString());
				return;
			}
		}

		if (isEnabled(Feature.FALLING) && player.getDeltaMovement().y < -0.5 && player.fallDistance >= 4.0F
				&& alertReady(Feature.FALLING, 40)) {
			alert(client, "Опасное падение! Ищите воду или безопасное место.");
			return;
		}

		if (isEnabled(Feature.HEALTH) && player.getHealth() <= 6.0F && alertReady(Feature.HEALTH, 60)) {
			alert(client, "Мало здоровья! Осталось меньше трёх сердец.");
			return;
		}

		if (isEnabled(Feature.ARMOR) && hasNearlyBrokenArmor(player) && alertReady(Feature.ARMOR, 200)) {
			alert(client, "Одна из частей брони почти сломана.");
			return;
		}

		if (isEnabled(Feature.TOTEM) && !player.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.TOTEM_OF_UNDYING)
				&& hasTotemInInventory(player) && alertReady(Feature.TOTEM, 200)) {
			alert(client, "Тотем в инвентаре — поместите его в левую руку.");
		}
	}

	private static void recordMouseClicks(Minecraft client) {
		long window = client.getWindow().handle();
		boolean leftMouseDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		boolean rightMouseDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

		if (leftMouseDown && !leftMouseWasDown) {
			HudRenderer.recordClick(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		}
		if (rightMouseDown && !rightMouseWasDown) {
			HudRenderer.recordClick(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		}

		leftMouseWasDown = leftMouseDown;
		rightMouseWasDown = rightMouseDown;
	}

	private static boolean isEnabled(Feature feature) {
		return Boolean.TRUE.equals(ENABLED.get(feature));
	}

	public static boolean isFeatureEnabled(Feature feature) {
		return isEnabled(feature);
	}

	private static void setFeatureEnabled(Feature feature, boolean enabled) {
		ENABLED.put(feature, enabled);
		HudConfig.save();
	}

	private static boolean alertReady(Feature feature, int cooldown) {
		if (ticks - LAST_ALERT.get(feature) < cooldown) {
			return false;
		}
		LAST_ALERT.put(feature, ticks);
		return true;
	}

	private static void alert(Minecraft client, String message) {
		client.player.displayClientMessage(Component.literal("§e[VisualNot] §f" + message), true);
	}

	private static boolean hasNearlyBrokenArmor(Player player) {
		for (EquipmentSlot slot : new EquipmentSlot[] {
				EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
		}) {
			ItemStack armor = player.getItemBySlot(slot);
			if (!armor.isEmpty() && armor.isDamageableItem()) {
				int remaining = armor.getMaxDamage() - armor.getDamageValue();
				if (remaining <= Math.max(5, armor.getMaxDamage() / 10)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean hasTotemInInventory(Player player) {
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			if (player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
				return true;
			}
		}
		return false;
	}

	public enum Feature {
		NEARBY_PLAYER("Игрок рядом", "Предупреждает, если другой игрок приблизился ближе чем на 8 блоков."),
		FALLING("Опасное падение", "Предупреждает при быстром падении; автоматическую установку воды мод не выполняет."),
		HEALTH("Низкое здоровье", "Предупреждает, когда остаётся не больше трёх сердец."),
		ARMOR("Прочность брони", "Предупреждает, если любая надетая часть брони почти сломана."),
		TOTEM("Тотем", "Напоминает положить тотем из инвентаря в левую руку."),
		INFO_HUD("Инфо-панель FPS/CPS/MS/GPS", "Показывает FPS, CPS, задержку MS и координаты с направлением."),
		FIGHT_HUD("Анализатор боя", "Показывает имя, здоровье и дистанцию до существа под прицелом."),
		ARMOR_HUD("Броня и расходники", "Показывает прочность брони, тотемы и золотые яблоки в инвентаре."),
		LOW_FIRE("Маленький огонь", "Опускает экранный эффект огня, сохраняя обзор в центре экрана."),
		SMALL_ITEMS("Маленькие предметы", "Уменьшает отображение оружия, щита, тотема и яблок в руках.");

		private final String title;
		private final String description;

		Feature(String title, String description) {
			this.title = title;
			this.description = description;
		}
	}

	private static final class SafetyMenuScreen extends Screen {
		private static final int PANEL_COLOR = 0xF0181C28;
		private Button scaleButton;
		private Feature selected = Feature.NEARBY_PLAYER;
		private int panelLeft;
		private int panelTop;
		private int panelWidth;
		private int buttonHeight;

		private SafetyMenuScreen() {
			super(Component.literal("VisualNot — безопасность"));
		}

		@Override
		protected void init() {
			panelWidth = Math.min(600, width - 24);
			panelLeft = (width - panelWidth) / 2;
			int buttonWidth = (panelWidth - 36) / 2;
			buttonHeight = 28;
			int rows = (Feature.values().length + 1) / 2;
			int panelHeight = 134 + rows * (buttonHeight + 4) + 60;
			panelTop = Math.max(4, (height - panelHeight) / 2);
			int buttonTop = panelTop + 72;

			Feature[] features = Feature.values();
			for (int i = 0; i < features.length; i++) {
				Feature feature = features[i];
				int column = i % 2;
				int row = i / 2;
				Button button = Button.builder(buttonMessage(feature), pressed -> {
					selected = feature;
					setFeatureEnabled(feature, !isEnabled(feature));
					pressed.setMessage(buttonMessage(feature));
				}).bounds(panelLeft + 12 + column * (buttonWidth + 8),
						buttonTop + row * (buttonHeight + 4), buttonWidth, buttonHeight).build();
				addRenderableWidget(button);
			}

			int controlsTop = buttonTop + rows * (buttonHeight + 4) + 2;
			addRenderableWidget(Button.builder(Component.literal("−"), button -> {
				HudConfig.setScale(HudConfig.getScale() - 0.1);
				scaleButton.setMessage(scaleMessage());
			}).bounds(panelLeft + 12, controlsTop, 42, 26).build());
			scaleButton = Button.builder(scaleMessage(), button -> {
				HudConfig.setScale(HudConfig.getScale() + 0.1);
				button.setMessage(scaleMessage());
			}).bounds(panelLeft + 58, controlsTop, 150, 26).build();
			addRenderableWidget(scaleButton);
			addRenderableWidget(Button.builder(Component.literal("+"), button -> {
				HudConfig.setScale(HudConfig.getScale() + 0.1);
				scaleButton.setMessage(scaleMessage());
			}).bounds(panelLeft + 214, controlsTop, 42, 26).build());
			addRenderableWidget(Button.builder(Component.literal("Редактировать HUD (Перетаскивание)"),
					button -> Minecraft.getInstance().setScreen(new HudEditorScreen(this)))
					.bounds(panelLeft + 12, controlsTop + 32, panelWidth - 24, 28).build());
		}

		private Component buttonMessage(Feature feature) {
			String label = switch (feature) {
				case INFO_HUD -> "Инфо-панель";
				case ARMOR_HUD -> "Броня и расходники";
				case LOW_FIRE -> "Маленький огонь";
				case SMALL_ITEMS -> "Маленькие предметы";
				default -> feature.title;
			};
			return Component.literal((isEnabled(feature) ? "ВКЛ  •  " : "ВЫКЛ  •  ") + label);
		}

		private Component scaleMessage() {
			return Component.literal(String.format(java.util.Locale.ROOT, "Масштаб HUD  %.1fx", HudConfig.getScale()));
		}

		@Override
		public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
			graphics.fill(0, 0, width, height, 0xB9000000);
			int panelBottom = Math.min(height - 8,
					panelTop + 134 + ((Feature.values().length + 1) / 2) * (buttonHeight + 4) + 60);
			graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, Math.min(height - 8, panelBottom), PANEL_COLOR);
			graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 3, 0xFF63D6C5);
			graphics.drawCenteredString(font, "VISUALNOT  /  HUD И БЕЗОПАСНОСТЬ", width / 2, panelTop + 12, 0xFFFFFFFF);

			int textY = panelTop + 31;
			for (var line : font.split(Component.literal(selected.description), panelWidth - 28)) {
				graphics.drawCenteredString(font, line, width / 2, textY, 0xFFCFD7E6);
				textY += 10;
			}

			super.render(graphics, mouseX, mouseY, delta);
			graphics.drawCenteredString(font, "Esc — закрыть", width / 2, panelBottom - 14, 0xFF9BA8BA);
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
				onClose();
				return true;
			}
			return super.keyPressed(event);
		}

		@Override
		public void onClose() {
			Minecraft.getInstance().setScreen(null);
		}

		@Override
		public boolean isPauseScreen() {
			return false;
		}
	}
}
