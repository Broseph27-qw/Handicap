package de.handicaprad;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Merkt sich die aktiven Handicaps und setzt sie um. */
public final class Effects {
	private static final Map<Handicap, Integer> ACTIVE = new EnumMap<>(Handicap.class);
	private static final Path BACKUP = FabricLoader.getInstance().getConfigDir().resolve("handicaprad-backup.properties");
	private static int ticks;

	public static int level(Handicap h) {
		return ACTIVE.getOrDefault(h, 0);
	}

	public static boolean has(Handicap h) {
		return level(h) > 0;
	}

	public static Map<Handicap, Integer> active() {
		return ACTIVE;
	}

	public static void add(Minecraft mc, Handicap h) {
		backup(mc);
		ACTIVE.merge(h, 1, Integer::sum);
		switch (h) {
			case FOV -> mc.options.fov().set(Math.max(30, mc.options.fov().get() - 10));
			case AD_TAUSCH -> {
				InputConstants.Key left = KeyMappingHelper.getBoundKeyOf(mc.options.keyLeft);
				InputConstants.Key right = KeyMappingHelper.getBoundKeyOf(mc.options.keyRight);
				bind(mc.options.keyLeft, right);
				bind(mc.options.keyRight, left);
			}
			default -> { }
		}
	}

	private static void bind(KeyMapping mapping, InputConstants.Key key) {
		mapping.setKey(key);
		KeyMapping.releaseAll();
		KeyMapping.resetMapping();
	}

	/** Kamera wackeln lassen. */
	public static void endTick(Minecraft mc) {
		if (mc.player == null || mc.gui.screen() != null) return;
		if (has(Handicap.BETRUNKEN)) {
			ticks++;
			mc.player.turn(Math.sin(ticks * 0.13) * 6.0, Math.cos(ticks * 0.09) * 3.0);
		}
	}

	/** Sichert die Einstellungen, damit nach einem Absturz nichts verstellt bleibt. */
	private static void backup(Minecraft mc) {
		if (Files.exists(BACKUP)) return;
		Properties p = new Properties();
		p.setProperty("fov", String.valueOf(mc.options.fov().get()));
		p.setProperty("left", mc.options.keyLeft.saveString());
		p.setProperty("right", mc.options.keyRight.saveString());
		try (Writer out = Files.newBufferedWriter(BACKUP)) {
			p.store(out, "HandicapRad");
		} catch (IOException e) {
			throw new IllegalStateException("Backup fehlgeschlagen", e);
		}
	}

	public static void reset(Minecraft mc) {
		ACTIVE.clear();
		KeyMapping.releaseAll();
		if (!Files.exists(BACKUP)) return;
		Properties p = new Properties();
		try (Reader in = Files.newBufferedReader(BACKUP)) {
			p.load(in);
			mc.options.fov().set(Integer.parseInt(p.getProperty("fov")));
			bind(mc.options.keyLeft, InputConstants.getKey(p.getProperty("left")));
			bind(mc.options.keyRight, InputConstants.getKey(p.getProperty("right")));
			mc.options.save();
		} catch (IOException e) {
			throw new IllegalStateException("Wiederherstellen fehlgeschlagen", e);
		}
		try {
			Files.delete(BACKUP);
		} catch (IOException ignored) {
		}
	}
}
