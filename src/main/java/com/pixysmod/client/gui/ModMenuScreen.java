package com.pixysmod.client.gui;

import com.pixysmod.client.module.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

public class ModMenuScreen extends BaseScreen {
	private static final int ROW = 36;

	public ModMenuScreen() {
		super("Pixy's Mod");
	}

	private int panelHeight() {
		return 46 + Module.ALL.size() * ROW;
	}

	private int left() {
		return (width - WIDTH) / 2;
	}

	private int top() {
		return (height - panelHeight()) / 2;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		int x = left(), y = top();
		panel(g, x, y, panelHeight(), "Pixy's Mod", "Utilities & quality of life");
		int rowY = y + 40;
		for (Module m : Module.ALL) {
			boolean hover = inside(mx, my, x + 8, rowY, WIDTH - 16, ROW - 4);
			rounded(g, x + 8, rowY, WIDTH - 16, ROW - 4, hover ? CARD_HOVER : CARD);
			g.text(font, ui(m.name()), x + 16, rowY + 6, TEXT, false);
			g.text(font, ui(m.description()), x + 16, rowY + 18, MUTED, false);

			if (m.settings() != null) {
				gearButton(g, x + WIDTH - 64, rowY + 7, mx, my);
			}
			toggle(g, x + WIDTH - 42, rowY + 9, 28, 14, m.enabled().getAsBoolean());
			rowY += ROW;
		}
		super.extractRenderState(g, mx, my, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) return super.mouseClicked(event, doubleClick);
		int x = left(), rowY = top() + 40;
		for (Module m : Module.ALL) {
			if (m.settings() != null && inside(event.x(), event.y(), x + WIDTH - 64, rowY + 7, 18, 18)) {
				minecraft.setScreen(m.settings().apply(this));
				return true;
			}
			if (inside(event.x(), event.y(), x + 8, rowY, WIDTH - 16, ROW - 4)) {
				m.setEnabled().accept(!m.enabled().getAsBoolean());
				return true;
			}
			rowY += ROW;
		}
		return super.mouseClicked(event, doubleClick);
	}
}
