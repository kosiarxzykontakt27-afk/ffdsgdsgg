package dev.vapevisual;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Glass-style module menu: sidebar with categories, 2-column module tiles, settings page per module. */
public class VapeScreen extends Screen {
	private static final int[] PAL = {
			0x000000, 0x1A1A1F, 0x3A3A42, 0x6D6D7A, 0xA3A3B0, 0xD8D8E0, 0xFFFFFF, 0xFF3B30,
			0xFF7A1A, 0xFFC21A, 0xFFE95A, 0xB6F542, 0x34E889, 0x18D1C4, 0x2FA8FF, 0x2D62FF,
			0x6A4DFF, 0xA64DFF, 0xE04DFF, 0xFF4DB8, 0xCFE4FF, 0xFFC2DD, 0xC8FFE3, 0xFFE08A};
	private static final String[] ANIMS = {"Flash", "Zoom", "Fade"};

	private static int lastCat = 0;

	private int cat = lastCat;
	private Module open = null;
	private double scroll = 0;
	private double maxScroll = 0;
	private Setting dragging = null;
	private int dragX, dragW;
	private final long openedAt = System.currentTimeMillis();

	private static final class Hit {
		int x, y, w, h;
		Runnable left, right;
		Setting slider;
		boolean scrolled;
	}

	private final List<Hit> hits = new ArrayList<>();

	// window geometry (recomputed every frame)
	private int wx, wy, ww, wh, sbw = 104, cx, cy, cw, ch;

	public VapeScreen() {
		super(Text.literal("vapevisual"));
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		ModuleManager.save();
	}

	private Hit hit(int x, int y, int w, int h, boolean scrolled, Runnable left, Runnable right) {
		Hit hh = new Hit();
		hh.x = x; hh.y = y; hh.w = w; hh.h = h; hh.scrolled = scrolled; hh.left = left; hh.right = right;
		hits.add(hh);
		return hh;
	}

	private void layout() {
		ww = Math.min(width - 16, 640);
		wh = Math.min(height - 16, 380);
		wx = (width - ww) / 2;
		wy = (height - wh) / 2;
		cx = wx + sbw + 10;
		cy = wy + 34;
		cw = ww - sbw - 20;
		ch = wh - 44;
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		hits.clear();
		layout();
		long el = System.currentTimeMillis() - openedAt;
		float p = Math.min(1f, el / 380f);
		float e = 1f - (float) Math.pow(1f - p, 3);
		String anim = ModuleManager.openAnimation;

		ctx.fill(0, 0, width, height, Gfx.argb(0x000000, (int) (120 * e)));
		// white fog behind the window
		ctx.fill(0, 0, width, height, Gfx.argb(0xFFFFFF, (int) (22 * e)));

		var ms = ctx.getMatrices();
		ms.push();
		if (anim.equals("Zoom")) {
			float s = 0.86f + 0.14f * e;
			ms.translate(width / 2f, height / 2f, 0);
			ms.scale(s, s, 1f);
			ms.translate(-width / 2f, -height / 2f, 0);
		}
		int a = (int) (235 * e);
		Gfx.glass(ctx, wx, wy, ww, wh, 10, 0x05060A, a);
		drawSidebar(ctx, mx, my);
		drawContent(ctx, mx, my);
		ms.pop();

		if (anim.equals("Flash") && p < 1f) {
			ctx.fill(0, 0, width, height, Gfx.argb(0xFFFFFF, (int) (170 * (1f - e))));
		}
	}

	private void drawSidebar(DrawContext ctx, int mx, int my) {
		Gfx.glass(ctx, wx + 6, wy + 6, sbw, wh - 12, 8, 0x000000, 120);
		// angular "FS" logo
		ctx.getMatrices().push();
		ctx.getMatrices().translate(wx + 16, wy + 14, 0);
		ctx.getMatrices().scale(2f, 2f, 1f);
		ctx.drawText(textRenderer, "§lFS", 0, 0, 0xFFFFFFFF, false);
		ctx.getMatrices().pop();
		ctx.drawText(textRenderer, "vapevisual", wx + 16, wy + 34, 0xFFB8B8C4, false);

		for (int i = 0; i < ModuleManager.CATEGORIES.length; i++) {
			final int idx = i;
			int bx = wx + 12, by = wy + 54 + i * 26, bw = sbw - 12, bh = 22;
			boolean sel = i == cat;
			boolean hov = Gfx.inside(mx, my, bx, by, bw, bh);
			Gfx.glass(ctx, bx, by, bw, bh, 6, 0xFFFFFF, sel ? 70 : hov ? 36 : 12);
			String name = ModuleManager.CATEGORIES[i];
			ctx.drawText(textRenderer, name, bx + 8, by + 7, sel ? 0xFFFFFFFF : 0xFFC8C8D4, false);
			if (i < 4) {
				String n = String.valueOf(ModuleManager.inCategory(name).size());
				ctx.drawText(textRenderer, n, bx + bw - 6 - textRenderer.getWidth(n), by + 7, 0xFF9090A0, false);
			}
			hit(bx, by, bw, bh, false, () -> { cat = idx; lastCat = idx; open = null; scroll = 0; }, null);
		}
		ctx.drawText(textRenderer, "Right Shift", wx + 14, wy + wh - 20, 0xFF70707C, false);
	}

	private void drawContent(DrawContext ctx, int mx, int my) {
		String catName = ModuleManager.CATEGORIES[cat];
		String title = open != null ? open.name : catName;
		ctx.getMatrices().push();
		ctx.getMatrices().translate(cx, wy + 10, 0);
		ctx.getMatrices().scale(1.5f, 1.5f, 1f);
		ctx.drawText(textRenderer, title, 0, 0, 0xFFFFFFFF, false);
		ctx.getMatrices().pop();
		String sub = open != null ? open.category + " › " + open.name + " • module settings" : (cat == 4 ? "Global options" : ModuleManager.inCategory(catName).size() + " modules");
		ctx.drawText(textRenderer, sub, cx, wy + 24, 0xFF8A8A98, false);

		if (open != null) {
			int bx = cx + cw - 46, by = wy + 10;
			boolean hov = Gfx.inside(mx, my, bx, by, 46, 16);
			Gfx.glass(ctx, bx, by, 46, 16, 6, 0xFFFFFF, hov ? 70 : 36);
			ctx.drawText(textRenderer, "‹ Back", bx + 8, by + 4, 0xFFFFFFFF, false);
			hit(bx, by, 46, 16, false, () -> { open = null; scroll = 0; }, null);
		}

		ctx.enableScissor(cx - 2, cy, cx + cw + 2, cy + ch);
		int endY;
		if (cat == 4) endY = drawConfig(ctx, mx, my);
		else if (open != null) endY = drawSettings(ctx, mx, my, open);
		else endY = drawTiles(ctx, mx, my, ModuleManager.inCategory(catName));
		ctx.disableScissor();

		maxScroll = Math.max(0, endY + scroll - (cy + ch));
		if (scroll > maxScroll) scroll = maxScroll;
		if (maxScroll > 0) {
			int th = Math.max(16, (int) (ch * (double) ch / (ch + maxScroll)));
			int ty = cy + (int) ((ch - th) * (scroll / maxScroll));
			ctx.fill(cx + cw + 3, ty, cx + cw + 5, ty + th, 0x66FFFFFF);
		}
	}

	private int drawTiles(DrawContext ctx, int mx, int my, List<Module> list) {
		int gap = 6, tw = (cw - gap) / 2, th = 40;
		int y = cy - (int) scroll;
		for (int i = 0; i < list.size(); i++) {
			final Module m = list.get(i);
			int x = cx + (i % 2) * (tw + gap);
			y = cy - (int) scroll + (i / 2) * (th + gap);
			boolean hov = Gfx.inside(mx, my, x, y, tw, th) && my >= cy && my < cy + ch;
			Gfx.glass(ctx, x, y, tw, th, 8, m.enabled ? 0xDDEBFF : 0xFFFFFF, m.enabled ? 60 : hov ? 34 : 18);
			ctx.drawText(textRenderer, m.name, x + 8, y + 7, 0xFFFFFFFF, false);
			ctx.drawText(textRenderer, textRenderer.trimToWidth(m.description, tw - 58), x + 8, y + 20, 0xFF9A9AA8, false);
			// toggle pill
			int px = x + tw - 30, py = y + 8;
			Gfx.round(ctx, px, py, 22, 11, 5, m.enabled ? 0xFF34E889 : 0xFF4A4A55);
			Gfx.round(ctx, px + (m.enabled ? 12 : 1), py + 1, 9, 9, 4, 0xFFFFFFFF);
			ctx.drawText(textRenderer, "›", x + tw - 12, y + 24, 0xFF8A8A98, false);
			hit(x, y, tw, th, true, () -> m.enabled = !m.enabled, () -> { open = m; scroll = 0; });
		}
		int rows = (list.size() + 1) / 2;
		return cy - (int) scroll + rows * (th + gap);
	}

	private int drawSettings(DrawContext ctx, int mx, int my, Module m) {
		int y = cy - (int) scroll;
		int rowH = 20;
		int lx = cx + 4, rx = cx + cw * 45 / 100, rw = cw - (rx - cx) - 8;

		// enabled
		ctx.drawText(textRenderer, "Enabled", lx, y + 6, 0xFFFFFFFF, false);
		toggleBox(ctx, rx, y + 4, m.enabled);
		hit(rx, y + 2, 28, 14, true, () -> m.enabled = !m.enabled, null);
		y += rowH + 2;

		for (final Setting s : m.settings) {
			ctx.drawText(textRenderer, s.label, lx, y + 6, 0xFFD6D6E0, false);
			switch (s.type) {
				case SLIDER -> {
					int tx = rx, tw = rw - 30;
					ctx.fill(tx, y + 9, tx + tw, y + 12, 0x44FFFFFF);
					int fw = (int) (tw * s.num / 100.0);
					ctx.fill(tx, y + 9, tx + fw, y + 12, 0xFFFFFFFF);
					Gfx.round(ctx, tx + fw - 3, y + 6, 7, 9, 3, 0xFFFFFFFF);
					String v = String.valueOf((int) Math.round(s.num));
					ctx.drawText(textRenderer, v, tx + tw + 6, y + 6, 0xFFC8C8D4, false);
					Hit h = hit(tx - 2, y + 2, tw + 4, 16, true, null, null);
					h.slider = s;
					h.left = () -> { dragging = s; dragX = tx; dragW = tw; setSlider(s, mx, tx, tw); };
				}
				case TOGGLE -> {
					toggleBox(ctx, rx, y + 4, s.bool);
					hit(rx, y + 2, 28, 14, true, () -> s.bool = !s.bool, null);
				}
				case OPTION -> {
					int n = s.options.length, bw = Math.max(34, Math.min(70, (rw - 4) / Math.max(1, n)));
					int bx = rx;
					for (int i = 0; i < n; i++) {
						final int idx = i;
						boolean sel = i == s.opt;
						Gfx.glass(ctx, bx, y + 2, bw - 2, 15, 6, 0xFFFFFF, sel ? 85 : 22);
						String o = textRenderer.trimToWidth(s.options[i], bw - 8);
						ctx.drawText(textRenderer, o, bx + (bw - 2 - textRenderer.getWidth(o)) / 2, y + 6, sel ? 0xFFFFFFFF : 0xFFB0B0BC, false);
						hit(bx, y + 2, bw - 2, 15, true, () -> s.opt = idx, null);
						bx += bw;
					}
				}
				case COLOR -> {
					Gfx.round(ctx, rx, y + 3, 28, 13, 4, 0xFF000000 | s.rgb);
					ctx.fill(rx, y + 3, rx + 28, y + 4, 0x55FFFFFF);
					ctx.drawText(textRenderer, String.format("#%06X", s.rgb), rx + 34, y + 6, 0xFFB0B0BC, false);
					hit(rx, y + 3, 28, 13, true, () -> s.rgb = nextColor(s.rgb, 1), () -> s.rgb = nextColor(s.rgb, -1));
				}
			}
			y += rowH;
		}

		if (!m.presets.isEmpty()) {
			y += 8;
			ctx.drawText(textRenderer, "LOOKS  (" + m.presets.size() + " presets)", lx, y, 0xFF8A8A98, false);
			y += 14;
			int cols = 3, gap = 5, bw = (cw - 8 - gap * (cols - 1)) / cols;
			for (int i = 0; i < m.presets.size(); i++) {
				final int idx = i;
				int bx = cx + 4 + (i % cols) * (bw + gap);
				int by = y + (i / cols) * 20;
				boolean hov = Gfx.inside(mx, my, bx, by, bw, 17) && my >= cy && my < cy + ch;
				Gfx.glass(ctx, bx, by, bw, 17, 6, 0xFFFFFF, hov ? 60 : 24);
				String nm = textRenderer.trimToWidth(m.presetNames.get(i), bw - 8);
				ctx.drawText(textRenderer, nm, bx + (bw - textRenderer.getWidth(nm)) / 2, by + 5, 0xFFFFFFFF, false);
				hit(bx, by, bw, 17, true, () -> m.applyPreset(idx), null);
			}
			y += ((m.presets.size() + cols - 1) / cols) * 20;
		}
		if (m.settings.isEmpty() && m.presets.isEmpty()) {
			ctx.drawText(textRenderer, "This module has no settings yet.", lx, y + 8, 0xFF8A8A98, false);
			y += 24;
		}
		return y + 6;
	}

	private int drawConfig(DrawContext ctx, int mx, int my) {
		int y = cy - (int) scroll + 4;
		ctx.drawText(textRenderer, "Menu key", cx + 4, y + 6, 0xFFFFFFFF, false);
		ctx.drawText(textRenderer, "Right Shift (change it in Options > Controls > vapevisual)", cx + 90, y + 6, 0xFFB0B0BC, false);
		y += 24;
		ctx.drawText(textRenderer, "Open animation", cx + 4, y + 6, 0xFFFFFFFF, false);
		for (int i = 0; i < ANIMS.length; i++) {
			final String an = ANIMS[i];
			int bx = cx + 100 + i * 56;
			boolean sel = ModuleManager.openAnimation.equals(an);
			Gfx.glass(ctx, bx, y + 2, 52, 16, 6, 0xFFFFFF, sel ? 85 : 22);
			ctx.drawText(textRenderer, an, bx + (52 - textRenderer.getWidth(an)) / 2, y + 6, 0xFFFFFFFF, false);
			hit(bx, y + 2, 52, 16, true, () -> ModuleManager.openAnimation = an, null);
		}
		y += 28;
		int on = 0;
		for (Module m : ModuleManager.ALL) if (m.enabled) on++;
		ctx.drawText(textRenderer, on + " of " + ModuleManager.ALL.size() + " modules enabled", cx + 4, y + 6, 0xFFB0B0BC, false);
		y += 22;
		Gfx.glass(ctx, cx + 4, y, 120, 18, 6, 0xFF4D6A, 60);
		ctx.drawText(textRenderer, "Disable all modules", cx + 14, y + 5, 0xFFFFFFFF, false);
		hit(cx + 4, y, 120, 18, true, () -> { for (Module m : ModuleManager.ALL) m.enabled = false; }, null);
		y += 30;
		ctx.drawText(textRenderer, "Settings are saved to config/vapevisual.json when you close the menu.", cx + 4, y, 0xFF70707C, false);
		y += 14;
		ctx.drawText(textRenderer, "In game these modules render today: CoordsHUD, Clock, FPSGraph, PingBar,", cx + 4, y, 0xFF70707C, false);
		y += 11;
		ctx.drawText(textRenderer, "Speedometer, Compass, ModList, Keystrokes. The rest keep their settings only.", cx + 4, y, 0xFF70707C, false);
		return y + 14;
	}

	private void toggleBox(DrawContext ctx, int x, int y, boolean on) {
		Gfx.round(ctx, x, y, 26, 12, 5, on ? 0xFF34E889 : 0xFF4A4A55);
		Gfx.round(ctx, x + (on ? 15 : 1), y + 1, 10, 10, 4, 0xFFFFFFFF);
	}

	private int nextColor(int cur, int dir) {
		int idx = -1;
		for (int i = 0; i < PAL.length; i++) if (PAL[i] == cur) idx = i;
		if (idx < 0) idx = 0;
		return PAL[Math.floorMod(idx + dir, PAL.length)];
	}

	private void setSlider(Setting s, double mx, int tx, int tw) {
		s.num = Math.max(0, Math.min(100, (mx - tx) / tw * 100.0));
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (!Gfx.inside(mx, my, h.x, h.y, h.w, h.h)) continue;
			if (h.scrolled && (my < cy || my >= cy + ch)) continue;
			Runnable r = button == 1 ? h.right : h.left;
			if (r == null && button == 1) r = h.left != null && h.slider == null ? h.left : null;
			if (r != null) {
				if (h.slider != null) { dragging = h.slider; dragX = h.x + 2; dragW = h.w - 4; setSlider(dragging, mx, dragX, dragW); }
				else r.run();
				return true;
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		if (dragging != null) {
			setSlider(dragging, mx, dragX, dragW);
			return true;
		}
		return super.mouseDragged(mx, my, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		dragging = null;
		return super.mouseReleased(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
		scroll = Math.max(0, Math.min(maxScroll, scroll - vertical * 22));
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
			close();
			return true;
		}
		if (keyCode == GLFW.GLFW_KEY_ESCAPE && open != null) {
			open = null;
			scroll = 0;
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
}
