package com.pixysmod.client.gui;

import com.pixysmod.client.Config;
import com.pixysmod.client.module.Highlighter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

public class HighlighterScreen extends BaseScreen {
	private static final int HEIGHT = 204;
	private static final int TRACK_X = 80;
	private static final int TRACK_W = 168;
	private static final String[] LABELS = {"Hue", "Saturation", "Brightness"};
	// hue, saturation, brightness
	private static final float[][] PRESETS = {
			{Config.DEFAULT_HUE, Config.DEFAULT_SATURATION, Config.DEFAULT_BRIGHTNESS}, // orchid
			{0.50f, 0.75f, 1f},  // aqua
			{0.12f, 0.80f, 1f},  // gold
			{0.36f, 0.70f, 1f},  // mint
			{0.73f, 0.50f, 1f},  // lavender
			{0.00f, 0.75f, 1f},  // coral red
			{0.00f, 0.00f, 1f}   // white
	};

	private final Screen parent;
	private int dragging = -1;

	public HighlighterScreen(Screen parent) {
		super("Highlighter");
		this.parent = parent;
	}

	private int left() {
		return (width - WIDTH) / 2;
	}

	private int top() {
		return (height - HEIGHT) / 2;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		int x = left(), y = top();
		Config c = Config.get();
		panel(g, x, y, HEIGHT, "Highlighter", "Colour");
		rounded(g, x + WIDTH - 52, y + 9, 40, 18, 0xFF000000 | Highlighter.color());

		float[] values = {c.hue, c.saturation, c.brightness};
		for (int i = 0; i < 3; i++) {
			int sy = y + 44 + i * 24;
			g.text(font, ui(LABELS[i]), x + 12, sy + 2, TEXT, false);
			for (int px = 0; px < TRACK_W; px++) {
				float t = px / (float) (TRACK_W - 1);
				int rgb = switch (i) {
					case 0 -> Highlighter.rgb(t, 1f, 1f);
					case 1 -> Highlighter.rgb(c.hue, t, c.brightness);
					default -> Highlighter.rgb(c.hue, c.saturation, t);
				};
				g.fill(x + TRACK_X + px, sy, x + TRACK_X + px + 1, sy + 12, 0xFF000000 | rgb);
			}
			int handle = x + TRACK_X + Math.round(values[i] * (TRACK_W - 1));
			round(g, handle - 4, sy - 2, 8, 16, 4, 0x60000000);
			round(g, handle - 3, sy - 1, 6, 14, 3, TEXT);
		}

		g.text(font, ui("Presets"), x + 12, y + 124, TEXT, false);
		for (int i = 0; i < PRESETS.length; i++) {
			float[] p = PRESETS[i];
			rounded(g, x + TRACK_X + i * 24, y + 120, 20, 16, 0xFF000000 | Highlighter.rgb(p[0], p[1], p[2]));
		}

		g.text(font, ui("Opacity " + Math.round(c.opacity * 100) + "%"), x + 12, y + 152, TEXT, false);
		int colour = Highlighter.color();
		for (int px = 0; px < TRACK_W; px++) {
			int alpha = Math.round(255f * px / (TRACK_W - 1));
			g.fill(x + TRACK_X + px, y + 150, x + TRACK_X + px + 1, y + 162, alpha << 24 | colour);
		}
		ring(g, x + TRACK_X, y + 150, TRACK_W, 12, 2, OUTLINE);
		int knob = x + TRACK_X + Math.round(c.opacity * (TRACK_W - 1));
		round(g, knob - 4, y + 148, 8, 16, 4, 0x60000000);
		round(g, knob - 3, y + 149, 6, 14, 3, TEXT);

		button(g, "Reset colour", x + 12, y + 174, 114, mx, my);
		button(g, "Back", x + 134, y + 174, 114, mx, my);
		super.extractRenderState(g, mx, my, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) return super.mouseClicked(event, doubleClick);
		double mx = event.x(), my = event.y();
		int x = left(), y = top();
		for (int i = 0; i < 3; i++) {
			if (inside(mx, my, x + TRACK_X - 3, y + 42 + i * 24, TRACK_W + 6, 16)) {
				dragging = i;
				slide(mx);
				return true;
			}
		}
		for (int i = 0; i < PRESETS.length; i++) {
			if (inside(mx, my, x + TRACK_X + i * 24, y + 120, 20, 16)) {
				apply(PRESETS[i]);
				return true;
			}
		}
		if (inside(mx, my, x + TRACK_X - 3, y + 147, TRACK_W + 6, 18)) {
			dragging = 3;
			slide(mx);
		} else if (inside(mx, my, x + 12, y + 174, 114, 18)) {
			apply(PRESETS[0]);
			Config.get().opacity = 0.6f;
		} else if (inside(mx, my, x + 134, y + 174, 114, 18)) {
			onClose();
		} else {
			return super.mouseClicked(event, doubleClick);
		}
		return true;
	}

	private void apply(float[] hsb) {
		Config c = Config.get();
		c.hue = hsb[0];
		c.saturation = hsb[1];
		c.brightness = hsb[2];
	}

	private void slide(double mx) {
		float t = (float) Math.clamp((mx - left() - TRACK_X) / (TRACK_W - 1), 0.0, 1.0);
		Config c = Config.get();
		if (dragging == 0) c.hue = t;
		else if (dragging == 1) c.saturation = t;
		else if (dragging == 2) c.brightness = t;
		else if (dragging == 3) c.opacity = t;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging < 0) return super.mouseDragged(event, dx, dy);
		slide(event.x());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = -1;
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
