package de.handicaprad;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class HandicapRad implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("handicaprad", "main"));
		KeyMapping spin = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.handicaprad.spin", InputConstants.KEY_9, category));
		KeyMapping reset = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.handicaprad.reset", InputConstants.KEY_8, category));

		ClientLifecycleEvents.CLIENT_STARTED.register(Effects::reset);
		ClientLifecycleEvents.CLIENT_STOPPING.register(Effects::reset);

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null) return;
			while (spin.consumeClick()) Wheel.start(mc);
			while (reset.consumeClick()) {
				Wheel.cancel();
				Effects.reset(mc);
			}
			Wheel.tick(mc);
			Effects.endTick(mc);
		});

		hide(VanillaHudElements.CROSSHAIR, Handicap.KEIN_FADENKREUZ);
		hide(VanillaHudElements.HEALTH_BAR, Handicap.KEINE_HERZEN);
		hide(VanillaHudElements.HOTBAR, Handicap.KEINE_HOTBAR);

		// Unter dem HUD, damit Hotbar und Herzen lesbar bleiben
		HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("handicaprad", "vision"), (g, delta) -> drawVision(g));

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("handicaprad", "overlay"), (g, delta) -> {
			drawList(g);
			Wheel.draw(g, delta.getGameTimeDeltaPartialTick(false));
		});
	}

	private static void hide(Identifier element, Handicap handicap) {
		HudElementRegistry.replaceElement(element, original -> (g, delta) -> {
			if (!Effects.has(handicap)) original.extractRenderState(g, delta);
		});
	}

	private static void drawVision(GuiGraphicsExtractor g) {
		int level = Effects.level(Handicap.TUNNEL);
		if (level == 0) return;
		// Hochformat: Balken links und rechts, je Seite 14 %, 20 % oder 26 %
		int bar = g.guiWidth() * (8 + 6 * level) / 100;
		g.fill(0, 0, bar, g.guiHeight(), 0xFF000000);
		g.fill(g.guiWidth() - bar, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
	}

	private static void drawList(GuiGraphicsExtractor g) {
		var font = Minecraft.getInstance().font;
		int y = 5;
		for (Map.Entry<Handicap, Integer> e : Effects.active().entrySet()) {
			String text = e.getKey().title + (e.getValue() > 1 ? " x" + e.getValue() : "");
			g.text(font, text, 5, y, 0xFFFF5555);
			y += 10;
		}
	}
}
