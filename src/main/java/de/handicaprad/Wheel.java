package de.handicaprad;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Das Gluecksrad: wird als Overlay gezeichnet. */
public final class Wheel {
	private static final int SPIN_TICKS = 100;
	private static final int SHOW_TICKS = 50;
	private static final int[] COLORS = {0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF00ACC1, 0xFF1E88E5, 0xFF8E24AA, 0xFFD81B60};
	private static final Random RANDOM = new Random();

	private static List<Handicap> entries = List.of();
	private static int tick = -1;
	private static double[] ends = new double[0];
	private static Handicap last;
	private static int winner;
	private static double target;
	private static int lastSegment = -1;

	public static void start(Minecraft mc) {
		if (tick >= 0) return;
		List<Handicap> free = new ArrayList<>();
		for (Handicap h : Handicap.values()) {
			if (Effects.level(h) >= h.max) continue;
			free.add(h);
		}
		if (free.isEmpty()) return;
		// Nie zweimal hintereinander das Gleiche (ausser es ist das letzte uebrige)
		if (free.size() > 1) free.remove(last);
		entries = free;

		// Nach jedem Ziehen halbiert sich das Gewicht dieses Handicaps
		double[] weights = new double[free.size()];
		double total = 0;
		for (int i = 0; i < weights.length; i++) {
			Handicap h = free.get(i);
			weights[i] = h.weight / Math.pow(2, Effects.level(h));
			total += weights[i];
		}
		// Feldgroesse auf dem Rad = echte Wahrscheinlichkeit
		ends = new double[weights.length];
		double sum = 0;
		for (int i = 0; i < weights.length; i++) {
			sum += weights[i];
			ends[i] = 360.0 * sum / total;
		}
		double roll = RANDOM.nextDouble() * total;
		winner = 0;
		while (winner < weights.length - 1 && roll >= weights[winner]) roll -= weights[winner++];
		last = free.get(winner);
		// Drehung, bei der das Gewinnerfeld oben unter dem Zeiger landet
		target = 360 * 6 - (startOf(winner) + ends[winner]) / 2;
		tick = 0;
		lastSegment = -1;
	}

	public static void cancel() {
		tick = -1;
		last = null;
	}

	private static double startOf(int segment) {
		return segment == 0 ? 0 : ends[segment - 1];
	}

	private static double rotation(float partial) {
		double t = Math.min(1.0, (tick + partial) / SPIN_TICKS);
		return target * (1 - Math.pow(1 - t, 3));
	}

	private static int segmentAt(double angle) {
		double a = ((angle % 360) + 360) % 360;
		int segment = 0;
		while (segment < ends.length - 1 && a >= ends[segment]) segment++;
		return segment;
	}

	public static void tick(Minecraft mc) {
		if (tick < 0) return;
		tick++;
		if (tick < SPIN_TICKS) {
			int segment = segmentAt(-rotation(0));
			if (segment != lastSegment) {
				lastSegment = segment;
				mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.6F));
			}
		} else if (tick == SPIN_TICKS) {
			Effects.add(mc, entries.get(winner));
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.6F));
		} else if (tick > SPIN_TICKS + SHOW_TICKS) {
			tick = -1;
		}
	}

	public static void draw(GuiGraphicsExtractor g, float partial) {
		if (tick < 0) return;
		var font = Minecraft.getInstance().font;
		int cx = g.guiWidth() / 2;
		int cy = g.guiHeight() / 2;
		int r = Math.max(40, Math.min(g.guiHeight() / 3, 110));
		double rot = rotation(partial);

		// Kreis Zeile fuer Zeile, gleiche Farben werden zu einem Balken zusammengefasst
		for (int y = -r; y < r; y++) {
			int half = (int) Math.sqrt((double) r * r - (y + 0.5) * (y + 0.5));
			int runStart = -half;
			int runColor = 0;
			for (int x = -half; x <= half; x++) {
				int color = 0;
				if (x < half) {
					// 0 Grad = oben, im Uhrzeigersinn
					double angle = Math.toDegrees(Math.atan2(x + 0.5, -(y + 0.5)));
					int s = segmentAt(angle - rot);
					color = COLORS[entries.get(s).ordinal()];
				}
				if (x == -half) runColor = color;
				if (color != runColor) {
					g.fill(cx + runStart, cy + y, cx + x, cy + y + 1, runColor);
					runStart = x;
					runColor = color;
				}
			}
		}

		// Zeiger
		for (int i = 0; i < 10; i++) {
			g.fill(cx - (10 - i) / 2 - 1, cy - r - 6 + i, cx + (10 - i) / 2 + 1, cy - r - 5 + i, 0xFFFFFFFF);
		}

		int current = segmentAt(-rot);
		long percent = Math.round((ends[current] - startOf(current)) / 3.6);
		String name = entries.get(current).title + " (" + percent + " %)";
		int color = tick >= SPIN_TICKS ? 0xFF55FF55 : 0xFFFFFFFF;
		int width = font.width(name) + 12;
		g.fill(cx - width / 2, cy + r + 6, cx + width / 2, cy + r + 20, 0xC0000000);
		g.centeredText(font, name, cx, cy + r + 9, color);
	}
}
