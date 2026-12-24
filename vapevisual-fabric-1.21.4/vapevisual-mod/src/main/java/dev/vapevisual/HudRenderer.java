package dev.vapevisual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.Vec3d;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Real in-game HUD for the modules that can be drawn with plain 2D HUD rendering.
 * Every module in the menu has its settings saved, but only the modules below render in game for now.
 */
public final class HudRenderer {
	private HudRenderer() { }

	private static final int[] FPS_HISTORY = new int[60];
	private static int fpsPos = 0;
	private static int tickCount = 0;

	public static void tick(MinecraftClient mc) {
		if (++tickCount % 5 == 0) {
			FPS_HISTORY[fpsPos] = mc.getCurrentFps();
			fpsPos = (fpsPos + 1) % FPS_HISTORY.length;
		}
	}

	public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.options.hudHidden) return;
		if (mc.currentScreen instanceof VapeScreen) return;

		int sw = mc.getWindow().getScaledWidth();
		int sh = mc.getWindow().getScaledHeight();

		for (Module m : ModuleManager.ALL) {
			if (!m.enabled) continue;
			switch (m.name) {
				case "CoordsHUD" -> coords(ctx, mc, m, sw, sh);
				case "Clock" -> clock(ctx, mc, m, sw, sh);
				case "FPSGraph" -> fps(ctx, mc, m);
				case "PingBar" -> ping(ctx, mc, m);
				case "Speedometer" -> speed(ctx, mc, m, sw, sh);
				case "Compass" -> compass(ctx, mc, m, sw);
				case "ModList" -> modList(ctx, mc, sw);
				case "Keystrokes" -> keys(ctx, mc, m, sh);
				default -> { }
			}
		}
	}

	private static int tint(Module m) {
		return m.color(0, 0xCFE4FF);
	}

	private static int alpha(Module m) {
		return 40 + (int) (m.num("alpha", 50) * 1.6);
	}

	private static void coords(DrawContext c, MinecraftClient mc, Module m, int sw, int sh) {
		String dir = mc.player.getHorizontalFacing().asString();
		String s = String.format("XYZ  %d / %d / %d", (int) Math.floor(mc.player.getX()), (int) Math.floor(mc.player.getY()), (int) Math.floor(mc.player.getZ()));
		if (m.bool("dir", true)) s += "  " + dir.toUpperCase();
		int w = mc.textRenderer.getWidth(s) + 12;
		int x = 6, y = sh - 52;
		Gfx.glass(c, x, y, w, 16, 6, tint(m), alpha(m));
		c.drawText(mc.textRenderer, s, x + 6, y + 4, 0xFFFFFFFF, true);
	}

	private static void clock(DrawContext c, MinecraftClient mc, Module m, int sw, int sh) {
		String s = LocalTime.now().format(DateTimeFormatter.ofPattern(m.bool("secs", true) ? "HH:mm:ss" : "HH:mm"));
		int w = mc.textRenderer.getWidth(s) + 14;
		int x = sw - w - 6, y = 6;
		Gfx.glass(c, x, y, w, 18, 7, tint(m), alpha(m));
		c.drawText(mc.textRenderer, s, x + 7, y + 5, 0xFFFFFFFF, true);
	}

	private static void fps(DrawContext c, MinecraftClient mc, Module m) {
		int w = 92, h = 36, x = 6, y = 6;
		Gfx.glass(c, x, y, w, h, 6, tint(m), alpha(m));
		int good = 0xFF000000 | m.color(0, 0x7FE8FF), bad = 0xFF000000 | m.color(1, 0xFF4D6A);
		for (int i = 0; i < FPS_HISTORY.length; i++) {
			int v = FPS_HISTORY[(fpsPos + i) % FPS_HISTORY.length];
			int bh = Math.max(1, Math.min(18, v * 18 / 200));
			int bx = x + 4 + i * 84 / FPS_HISTORY.length;
			c.fill(bx, y + h - 4 - bh, bx + 1, y + h - 4, v < 60 ? bad : good);
		}
		c.drawText(mc.textRenderer, mc.getCurrentFps() + " FPS", x + 5, y + 4, 0xFFFFFFFF, true);
	}

	private static void ping(DrawContext c, MinecraftClient mc, Module m) {
		int ms = 0;
		if (mc.getNetworkHandler() != null) {
			PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
			if (e != null) ms = e.getLatency();
		}
		int lv = ms < 60 ? 4 : ms < 90 ? 3 : ms < 130 ? 2 : 1;
		int col = 0xFF000000 | (lv >= 3 ? m.color(0, 0x34E889) : m.color(1, 0xFF4D6A));
		int x = 6, y = 48, w = 58, h = 16;
		Gfx.glass(c, x, y, w, h, 6, 0xCFE4FF, alpha(m));
		for (int i = 0; i < 4; i++) {
			int bh = 3 + i * 2;
			c.fill(x + 5 + i * 4, y + h - 3 - bh, x + 8 + i * 4, y + h - 3, i < lv ? col : 0x55FFFFFF);
		}
		c.drawText(mc.textRenderer, ms + "ms", x + 24, y + 4, 0xFFFFFFFF, true);
	}

	private static void speed(DrawContext c, MinecraftClient mc, Module m, int sw, int sh) {
		Vec3d v = mc.player.getVelocity();
		String s = String.format("%.1f b/s", Math.sqrt(v.x * v.x + v.z * v.z) * 20.0);
		int w = mc.textRenderer.getWidth(s) + 12;
		int x = sw - w - 6, y = sh - 52;
		Gfx.glass(c, x, y, w, 16, 6, tint(m), alpha(m));
		c.drawText(mc.textRenderer, s, x + 6, y + 4, 0xFF000000 | m.color(1, 0xFF5A8A), true);
	}

	private static void compass(DrawContext c, MinecraftClient mc, Module m, int sw) {
		String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
		float yaw = ((mc.player.getYaw() % 360) + 360) % 360;
		int w = 160, h = 18, x = (sw - w) / 2, y = 6;
		Gfx.glass(c, x, y, w, h, 6, tint(m), alpha(m));
		c.enableScissor(x + 2, y, x + w - 2, y + h);
		for (int i = 0; i < 8; i++) {
			float a = i * 45f - yaw;
			a = ((a + 540f) % 360f) - 180f;
			int px = x + w / 2 + (int) (a * (w / 140f));
			String d = dirs[i];
			c.drawText(mc.textRenderer, d, px - mc.textRenderer.getWidth(d) / 2, y + 5, d.equals("N") ? 0xFFFF6A6A : 0xFFFFFFFF, true);
		}
		c.disableScissor();
		c.fill(x + w / 2, y + h - 4, x + w / 2 + 1, y + h - 1, 0xFF000000 | m.color(1, 0xFF7AB6));
		if (m.bool("deg", true)) {
			String d = Math.round(yaw) + "°";
			c.drawText(mc.textRenderer, d, x + w / 2 - mc.textRenderer.getWidth(d) / 2, y + h + 2, 0xFFFFFFFF, true);
		}
	}

	private static void modList(DrawContext c, MinecraftClient mc, int sw) {
		List<String> names = new ArrayList<>();
		for (Module m : ModuleManager.ALL) if (m.enabled && !m.name.equals("ModList")) names.add(m.name);
		names.sort((a, b) -> mc.textRenderer.getWidth(b) - mc.textRenderer.getWidth(a));
		int y = 30;
		for (String n : names) {
			int w = mc.textRenderer.getWidth(n) + 8;
			if (y > mc.getWindow().getScaledHeight() - 40) break;
			Gfx.glass(c, sw - w - 6, y, w, 11, 3, 0x101018, 150);
			c.drawText(mc.textRenderer, n, sw - w - 2, y + 2, 0xFFFFFFFF, true);
			y += 12;
		}
	}

	private static void keys(DrawContext c, MinecraftClient mc, Module m, int sh) {
		int x0 = 6, y0 = sh / 2 - 20, s = 18;
		key(c, mc, m, x0 + s + 2, y0, s, "W", mc.options.forwardKey.isPressed());
		key(c, mc, m, x0, y0 + s + 2, s, "A", mc.options.leftKey.isPressed());
		key(c, mc, m, x0 + s + 2, y0 + s + 2, s, "S", mc.options.backKey.isPressed());
		key(c, mc, m, x0 + 2 * s + 4, y0 + s + 2, s, "D", mc.options.rightKey.isPressed());
		Gfx.glass(c, x0, y0 + 2 * s + 4, 3 * s + 4, 8, 3, tint(m), mc.options.jumpKey.isPressed() ? 200 : alpha(m));
	}

	private static void key(DrawContext c, MinecraftClient mc, Module m, int x, int y, int s, String l, boolean down) {
		Gfx.glass(c, x, y, s, s, 4, down ? m.color(1, 0x7FE8FF) : tint(m), down ? 200 : alpha(m));
		c.drawText(mc.textRenderer, l, x + s / 2 - mc.textRenderer.getWidth(l) / 2, y + s / 2 - 4, 0xFFFFFFFF, true);
	}
}
