package dev.vapevisual;

import net.minecraft.client.gui.DrawContext;

/** Small drawing helpers for the glass look. */
public final class Gfx {
	private Gfx() { }

	public static int argb(int rgb, int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
	}

	/** Filled rounded rectangle (radius is approximated with row insets). */
	public static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
		if (w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
			c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
			c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
		}
		c.fill(x, y + r, x + w, y + h - r, color);
	}

	/** Frosted glass panel: tinted translucent body plus a light rim and top glint. */
	public static void glass(DrawContext c, int x, int y, int w, int h, int r, int tint, int alpha) {
		round(c, x, y, w, h, r, argb(tint, alpha));
		int rim = 0x40FFFFFF;
		c.fill(x + r, y, x + w - r, y + 1, rim);
		c.fill(x + r, y + h - 1, x + w - r, y + h, 0x22FFFFFF);
		c.fill(x, y + r, x + 1, y + h - r, 0x30FFFFFF);
		c.fill(x + w - 1, y + r, x + w, y + h - r, 0x30FFFFFF);
		c.fill(x + r, y + 1, x + w - r, y + 2, 0x18FFFFFF);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
