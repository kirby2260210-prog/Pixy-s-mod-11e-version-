package com.pixysmod.client.gui;

import com.pixysmod.PixySMod;
import com.pixysmod.client.Config;
import com.pixysmod.client.PixySModClient;
import com.pixysmod.client.module.Highlighter;
import main.walksy.lib.core.render.GuiContext;
import main.walksy.lib.core.render.glass.api.GlassStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;

/** Shared look and helpers. */
abstract class BaseScreen extends Screen {
	static final int WIDTH = 260;
	static final int OUTLINE = 0x40FFFFFF;
	static final int OFF = 0x40FFFFFF;
	/** Sub-pixels per GUI pixel, for smooth curves. */
	private static final int FINE = 4;
	static final int CARD = 0x38000000;
	static final int CARD_HOVER = 0x30FFFFFF;
	static final int TEXT = 0xFFFFFFFF;
	static final int MUTED = 0x8CFFFFFF;
	private static final Style FONT = Style.EMPTY.withFont(new FontDescription.Resource(PixySMod.id("ui")));

	/** Text in the mod's own font. */
	static Component ui(String text) {
		return Component.literal(text).withStyle(FONT);
	}

	/** The UI follows the chosen highlight colour. */
	static int accent() {
		return 0xFF000000 | Highlighter.color();
	}

	BaseScreen(String title) {
		super(Component.literal(title));
	}

	/** Live refraction of the game behind the panel, drawn by WalksyLib. */
	private static void waterDrop(GuiGraphicsExtractor g, int x, int y, int w, int h,
			float radius, int layer, boolean hover) {
		boolean small = layer > 0;
		GlassStyle style = GlassStyle.create()
				.blurRadius(6)
				.refractionThickness(small ? 8f : 22f)  // curved drop edge
				.refractionStrength(2f)
				.refractionDispersion(3f)
				.chroma(1f)                    // colours stay as they are
				.toneRange(0f, 0f)             // no brightness remap
				.tint(hover ? 0xFFFFFF : 0x000000, hover ? 0.12f : 0f)
				.glareFactor(0f)
				.fresnelFactor(0f)
				.brightEdge(0f)
				.innerRim(0xFFFFFF, small ? 0.4f : 0.18f, true)  // brighter edge so buttons stand out
				.layer(layer)                  // keeps buttons from merging into the panel
				.standardShadow()
				.exemptFromAppearance()
				.scaled(0.75f);
		if (small) style = style.smoothing(0f);  // neighbours stay separate drops
		GuiContext.graphics(g).glass()
				.position(x, y)
				.size(w, h)
				.cornerRadius(radius)
				.style(style)
				.extract();
		g.nextStratum();
	}

	/** A small glass drop for list cells and checkboxes; amount 0 means clear glass. */
	static void drop(GuiGraphicsExtractor g, int x, int y, int w, int h, float radius, int layer,
			int tint, float amount) {
		GlassStyle style = GlassStyle.create()
				.blurRadius(4)
				.refractionThickness(5f)
				.refractionStrength(2f)
				.chroma(1f)
				.toneRange(0f, 0f)
				.tint(tint & 0xFFFFFF, amount)
				.glareFactor(0f)
				.fresnelFactor(0f)
				.brightEdge(0f)
				.innerRim(0xFFFFFF, 0.35f, true)
				.smoothing(0f)
				.withoutShadows()
				.layer(layer)
				.exemptFromAppearance()
				.scaled(0.75f);
		GuiContext.graphics(g).glass()
				.position(x, y)
				.size(w, h)
				.cornerRadius(radius)
				.style(style)
				.extract();
	}

	/** The game is the background: no vanilla blur or dimming. */
	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
	}

	/** Glass panel with large round corners and a fine outline. */
	void panel(GuiGraphicsExtractor g, int x, int y, int height, String heading, String sub) {
		waterDrop(g, x, y, WIDTH, height, 20f, 0, false);
		g.fill(x + 12, y + 33, x + WIDTH - 12, y + 34, 0x24FFFFFF);
		g.text(font, ui(heading), x + 12, y + 10, TEXT, false);
		g.text(font, ui(sub), x + 12, y + 21, MUTED, false);
	}

	static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		round(g, x, y, w, h, Math.min(6, Math.min(w, h) / 2), color);
	}

	private static void begin(GuiGraphicsExtractor g, int x, int y) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(1f / FINE, 1f / FINE);
	}

	/** How far a row is pushed in by the corner curve. */
	private static int inset(int row, int h, int r) {
		int edge = Math.min(row, h - 1 - row);
		if (edge >= r) return 0;
		double d = r - edge - 0.5;
		return (int) Math.round(r - Math.sqrt(r * r - d * d));
	}

	static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
		int fw = w * FINE, fh = h * FINE, r = radius * FINE;
		begin(g, x, y);
		for (int row = 0; row < r; row++) {
			int in = inset(row, fh, r);
			g.fill(in, row, fw - in, row + 1, color);
			g.fill(in, fh - 1 - row, fw - in, fh - row, color);
		}
		g.fill(0, r, fw, fh - r, color);
		g.pose().popMatrix();
	}

	/** One GUI pixel outline following the same curve. */
	static void ring(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
		int fw = w * FINE, fh = h * FINE, r = radius * FINE, t = FINE / 2;
		begin(g, x, y);
		for (int row = 0; row < fh; row++) {
			int in = inset(row, fh, r);
			if (row < t || row >= fh - t) {
				g.fill(in, row, fw - in, row + 1, color);
				continue;
			}
			int inner = t + inset(row - t, fh - 2 * t, r - t);
			g.fill(in, row, inner, row + 1, color);
			g.fill(fw - inner, row, fw - in, row + 1, color);
		}
		g.pose().popMatrix();
	}

	/** Pill switch with a wide knob. */
	static void toggle(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean on) {
		round(g, x, y, w, h, h / 2, on ? accent() : OFF);
		int kh = h - 4, kw = kh * 3 / 2;
		int kx = on ? x + w - kw - 2 : x + 2;
		// Soft rim keeps the white knob visible on light colours
		round(g, kx - 1, y + 1, kw + 2, kh + 2, (kh + 2) / 2, 0x40000000);
		round(g, kx, y + 2, kw, kh, kh / 2, TEXT);
	}

	/** 18x18 button holding an eight-tooth cog. */
	static void gearButton(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
		waterDrop(g, x, y, 18, 18, 7f, 1, inside(mx, my, x, y, 18, 18));
		int size = 18 * FINE;
		begin(g, x, y);
		for (int py = 0; py < size; py++) {
			int start = -1;
			for (int px = 0; px <= size; px++) {
				double dx = px + 0.5 - size / 2.0, dy = py + 0.5 - size / 2.0;
				double dist = Math.sqrt(dx * dx + dy * dy);
				double tooth = Math.cos(Math.atan2(dy, dx) * 8);
				double outer = tooth > 0.25 ? 29 : 22;
				boolean solid = px < size && dist <= outer && dist >= 10;
				if (solid && start < 0) start = px;
				if (!solid && start >= 0) {
					g.fill(start, py, px, py + 1, TEXT);
					start = -1;
				}
			}
		}
		g.pose().popMatrix();
	}

	void button(GuiGraphicsExtractor g, String label, int x, int y, int w, int mx, int my) {
		waterDrop(g, x, y, w, 18, 9f, 1, inside(mx, my, x, y, w, 18));
		g.centeredText(font, ui(label), x + w / 2, y + 5, TEXT);
	}

	static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (PixySModClient.openGui.matches(event)) {
			minecraft.setScreen(null);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		Config.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
