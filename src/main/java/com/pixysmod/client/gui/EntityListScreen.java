package com.pixysmod.client.gui;

import com.pixysmod.client.Config;
import com.pixysmod.client.module.BlockFinder;
import com.pixysmod.client.module.Highlighter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Searchable two-column picker with one tab for entities and one for blocks. */
public class EntityListScreen extends BaseScreen {
	private static final int CELL_W = 117;
	private static final int ROW = 20;
	private static final int SWITCH_X = 88;
	private static final int SWITCH_W = 50;
	private static final int TAB_W = 60;
	private static final String[] TABS = {"Entités", "Blocs"};

	private record Choice(String id, String name) {
	}

	/** Remembered between openings. */
	private static int tab;

	private final Screen parent;
	private final List<Choice> entities = new ArrayList<>();
	private final List<Choice> blocks = new ArrayList<>();
	private List<Choice> shown = new ArrayList<>();
	private EditBox search;
	private String query = "";
	/** Scroll in pixels: where we are heading, and where the list is drawn. */
	private float target;
	private float position;
	private long lastFrame = System.nanoTime();
	private boolean dragging;
	private int count;

	public EntityListScreen(Screen parent) {
		super("Highlighter");
		this.parent = parent;
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			String id = Highlighter.id(type);
			// Living things, plus minecarts, ender pearls and wind charges
			if (DefaultAttributes.hasSupplier(type) || id.endsWith("minecart") || id.equals("minecraft:ender_pearl")
					|| id.endsWith("wind_charge")) {
				entities.add(new Choice(id, type.getDescription().getString()));
			}
		}
		for (Block block : BuiltInRegistries.BLOCK) {
			if (block.defaultBlockState().isAir()) continue;
			blocks.add(new Choice(BuiltInRegistries.BLOCK.getKey(block).toString(), block.getName().getString()));
		}
		entities.sort(Comparator.comparing(Choice::name));
		blocks.sort(Comparator.comparing(Choice::name));
	}

	private Set<String> selected() {
		return tab == 0 ? Config.get().targets : Config.get().blocks;
	}

	private int left() {
		return (width - WIDTH) / 2;
	}

	private int panelHeight() {
		return Math.min(height - 16, 270);
	}

	private int top() {
		return (height - panelHeight()) / 2;
	}

	private int listTop() {
		return top() + 80;
	}

	private int listHeight() {
		return panelHeight() - 88;
	}

	private int maxScroll() {
		return Math.max(0, (shown.size() + 1) / 2 * ROW - listHeight());
	}

	private int barHeight() {
		int content = Math.max(listHeight(), (shown.size() + 1) / 2 * ROW);
		return Math.max(20, listHeight() * listHeight() / content);
	}

	@Override
	protected void init() {
		search = new EditBox(font, left() + 18, top() + 63, WIDTH - 36, 12, Component.literal("Search"));
		search.setBordered(false);
		search.setHint(ui("Search..."));
		search.setValue(query);
		search.setResponder(text -> {
			query = text;
			target = position = 0;
			filter();
		});
		addRenderableWidget(search);
		setInitialFocus(search);
		filter();
		refreshCount();
	}

	private void filter() {
		String q = query.toLowerCase(Locale.ROOT).trim();
		shown = (tab == 0 ? entities : blocks).stream()
				.filter(c -> c.name().toLowerCase(Locale.ROOT).contains(q) || c.id().contains(q))
				.toList();
	}

	private void refreshCount() {
		count = tab == 0 ? Highlighter.loadedCount() : BlockFinder.count();
	}

	@Override
	public void tick() {
		refreshCount();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		int x = left(), y = top();
		panel(g, x, y, panelHeight(), "Highlighter", (tab == 0 ? "Selected and loaded: " : "Blocks found: ") + count);
		gearButton(g, x + WIDTH - 30, y + 9, mx, my);
		toggle(g, x + WIDTH - SWITCH_X, y + 10, SWITCH_W, 16, Config.get().highlighter);

		for (int t = 0; t < TABS.length; t++) {
			int tx = x + 8 + t * TAB_W;
			boolean active = t == tab;
			g.centeredText(font, ui(TABS[t]), tx + TAB_W / 2, y + 40, active || inside(mx, my, tx, y + 36, TAB_W, 18) ? TEXT : MUTED);
			if (active) round(g, tx + 10, y + 51, TAB_W - 20, 2, 1, accent());
		}

		round(g, x + 8, y + 58, WIDTH - 16, 18, 9, CARD);
		ring(g, x + 8, y + 58, WIDTH - 16, 18, 9, 0x24FFFFFF);

		button(g, "Tout désélectionner", x + WIDTH - 118, y + 36, 110, mx, my);

		// Ease towards the target, at the same speed whatever the frame rate
		long now = System.nanoTime();
		float seconds = Math.min(0.1f, (now - lastFrame) / 1e9f);
		lastFrame = now;
		target = Math.clamp(target, 0, maxScroll());
		position += (target - position) * (float) (1 - Math.exp(-14 * seconds));

		int lt = listTop(), lh = listHeight();
		boolean overList = inside(mx, my, x, lt, WIDTH, lh);
		g.enableScissor(x + 6, lt, x + WIDTH - 6, lt + lh);
		g.pose().pushMatrix();
		g.pose().translate(0, -position);
		int first = (int) (position / ROW) * 2;
		int end = Math.min(shown.size(), first + (lh / ROW + 2) * 2);
		// All the glass first, then one new stratum so text sits on top of it
		for (int i = first; i < end; i++) {
			int cx = cellX(i), cy = cellY(i);
			boolean hover = overList && inside(mx, my + position, cx, cy, CELL_W, ROW - 2);
			drop(g, cx, cy, CELL_W, ROW - 2, 8f, 2, hover ? 0xFFFFFF : 0x000000, hover ? 0.15f : 0.2f);
		}
		g.nextStratum();
		for (int i = first; i < end; i++) {
			boolean on = selected().contains(shown.get(i).id());
			drop(g, cellX(i) + CELL_W - 17, cellY(i) + 3, 12, 12, 4f, 3, on ? accent() : 0xFFFFFF, on ? 0.9f : 0.05f);
		}
		g.nextStratum();
		for (int i = first; i < end; i++) {
			g.text(font, ui(fit(shown.get(i).name(), CELL_W - 24)), cellX(i) + 5, cellY(i) + 5, TEXT, true);
		}
		g.pose().popMatrix();
		g.disableScissor();

		if (maxScroll() > 0) {
			int barX = x + WIDTH - 9;
			int barY = lt + Math.round((lh - barHeight()) * position / maxScroll());
			round(g, barX, lt, 4, lh, 2, CARD);
			round(g, barX, barY, 4, barHeight(), 2, accent());
		}
		super.extractRenderState(g, mx, my, delta);
	}

	private String fit(String text, int max) {
		while (!text.isEmpty() && font.width(ui(text)) > max) {
			text = text.substring(0, text.length() - 1);
		}
		return text;
	}

	private int cellX(int i) {
		return left() + 8 + (i % 2) * (CELL_W + 4);
	}

	private int cellY(int i) {
		return listTop() + i / 2 * ROW;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) return super.mouseClicked(event, doubleClick);
		double mx = event.x(), my = event.y();
		if (inside(mx, my, left() + WIDTH - 30, top() + 9, 18, 18)) {
			minecraft.setScreen(new HighlighterScreen(this));
			return true;
		}
		if (inside(mx, my, left() + WIDTH - SWITCH_X, top() + 10, SWITCH_W, 16)) {
			Config.get().highlighter = !Config.get().highlighter;
			return true;
		}
		for (int t = 0; t < TABS.length; t++) {
			if (inside(mx, my, left() + 8 + t * TAB_W, top() + 36, TAB_W, 18)) {
				tab = t;
				target = position = 0;
				search.setValue("");
				filter();
				refreshCount();
				return true;
			}
		}
		if (inside(mx, my, left() + WIDTH - 118, top() + 36, 110, 18)) {
			selected().clear();
			if (tab == 1) BlockFinder.reset();
			refreshCount();
			return true;
		}
		if (maxScroll() > 0 && inside(mx, my, left() + WIDTH - 11, listTop(), 9, listHeight())) {
			dragging = true;
			drag(my);
			return true;
		}
		if (inside(mx, my, left(), listTop(), WIDTH, listHeight())) {
			for (int i = 0; i < shown.size(); i++) {
				if (inside(mx, my + position, cellX(i), cellY(i), CELL_W, ROW - 2)) {
					String id = shown.get(i).id();
					if (!selected().remove(id)) selected().add(id);
					if (tab == 1) BlockFinder.reset();
					refreshCount();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void drag(double my) {
		double part = (my - listTop() - barHeight() / 2.0) / Math.max(1, listHeight() - barHeight());
		target = (float) (Math.clamp(part, 0.0, 1.0) * maxScroll());
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (!dragging) return super.mouseDragged(event, dx, dy);
		drag(event.y());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		target = Math.clamp(target - (float) scrollY * ROW * 2, 0, maxScroll());
		return true;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
