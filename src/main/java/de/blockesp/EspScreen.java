package de.blockesp;

import net.minecraft.block.Block;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public class EspScreen extends Screen {
	private static final int ROW = 22;
	private static final int ACCENT = 0xFF33E6FF;

	private final List<Block> results = new ArrayList<>();
	private TextFieldWidget search;
	private String query = "";
	private double scroll;
	private int left, top, panelWidth, panelHeight, listTop, listBottom;

	public EspScreen() {
		super(Text.literal("Block ESP"));
	}

	@Override
	protected void init() {
		panelWidth = Math.min(380, width - 16);
		panelHeight = height - 24;
		left = (width - panelWidth) / 2;
		top = 12;

		int inner = panelWidth - 16;
		search = new TextFieldWidget(textRenderer, left + 8, top + 22, inner, 18, Text.literal("Suche"));
		search.setPlaceholder(Text.literal("Block suchen... (Name oder ID)"));
		search.setText(query);
		search.setChangedListener(text -> {
			query = text;
			scroll = 0;
			filter();
		});
		addDrawableChild(search);
		setInitialFocus(search);

		int third = (inner - 8) / 3;
		int x1 = left + 8, x2 = x1 + third + 4, x3 = x2 + third + 4;
		int row1 = top + panelHeight - 50, row2 = top + panelHeight - 26;
		Config config = Config.get();

		toggle(x1, row1, third, () -> "ESP: " + onOff(config.enabled), () -> config.enabled = !config.enabled);
		toggle(x2, row1, third, () -> "Tracer: " + onOff(config.tracers), () -> config.tracers = !config.tracers);
		toggle(x3, row1, third, () -> "Füllung: " + onOff(config.fill), () -> config.fill = !config.fill);
		toggle(x1, row2, third, () -> "Radius: " + config.radius + " Chunks", () -> {
			config.radius = config.radius >= 16 ? 2 : config.radius + 2;
			Scanner.reset();
		});
		toggle(x2, row2, third, () -> "Alle Erze", () -> {
			for (Block block : Registries.BLOCK) {
				String path = Registries.BLOCK.getId(block).getPath();
				if (path.endsWith("_ore") || path.equals("ancient_debris")) {
					config.blocks.putIfAbsent(Registries.BLOCK.getId(block).toString(), Config.defaultColor(block));
				}
			}
			Scanner.reset();
			filter();
		});
		toggle(x3, row2, third, () -> "Alle abwählen", () -> {
			config.blocks.clear();
			Scanner.reset();
			filter();
		});

		listTop = top + 46;
		listBottom = top + panelHeight - 56;
		filter();
	}

	private void toggle(int x, int y, int w, Supplier<String> label, Runnable action) {
		addDrawableChild(ButtonWidget.builder(Text.literal(label.get()), button -> {
			action.run();
			button.setMessage(Text.literal(label.get()));
			Config.save();
		}).dimensions(x, y, w, 20).build());
	}

	private static String onOff(boolean value) {
		return value ? "§aAN" : "§cAUS";
	}

	private static boolean selected(Block block) {
		return Config.get().blocks.containsKey(Registries.BLOCK.getId(block).toString());
	}

	/** Ausgewaehlte Bloecke stehen oben, danach alphabetisch. */
	private void filter() {
		String needle = query.trim().toLowerCase(Locale.ROOT);
		results.clear();
		for (Block block : Registries.BLOCK) {
			if (block.getDefaultState().isAir()) continue;
			String name = block.getName().getString().toLowerCase(Locale.ROOT);
			String id = Registries.BLOCK.getId(block).toString();
			if (needle.isEmpty() || name.contains(needle) || id.contains(needle)) results.add(block);
		}
		results.sort(Comparator.<Block, Boolean>comparing(b -> !selected(b))
				.thenComparing(b -> b.getName().getString()));
		clampScroll();
	}

	private void clampScroll() {
		double max = Math.max(0, results.size() * ROW - (listBottom - listTop));
		scroll = Math.max(0, Math.min(scroll, max));
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(0, 0, width, height, 0x70000000);
		context.fill(left, top, left + panelWidth, top + panelHeight, 0xF0121620);
		context.fill(left, top, left + panelWidth, top + 2, ACCENT);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawTextWithShadow(textRenderer, "Block ESP", left + 8, top + 9, ACCENT);
		String count = Config.get().blocks.size() + " ausgewählt";
		context.drawTextWithShadow(textRenderer, count,
				left + panelWidth - 8 - textRenderer.getWidth(count), top + 9, 0xFFAAAAAA);

		context.enableScissor(left + 8, listTop, left + panelWidth - 8, listBottom);
		int first = (int) (scroll / ROW);
		for (int i = first; i < results.size(); i++) {
			int y = listTop + i * ROW - (int) scroll;
			if (y >= listBottom) break;
			drawRow(context, results.get(i), y, mouseX, mouseY);
		}
		context.disableScissor();
	}

	private void drawRow(DrawContext context, Block block, int y, int mouseX, int mouseY) {
		int x1 = left + 8, x2 = left + panelWidth - 8;
		String id = Registries.BLOCK.getId(block).toString();
		Integer color = Config.get().blocks.get(id);
		boolean hover = mouseX >= x1 && mouseX < x2 && mouseY >= Math.max(y, listTop)
				&& mouseY < Math.min(y + ROW, listBottom);

		context.fill(x1, y + 1, x2, y + ROW - 1, color != null ? 0x5033E6FF : hover ? 0x30FFFFFF : 0x18FFFFFF);

		Item item = block.asItem();
		if (item != Items.AIR) {
			context.drawItem(new ItemStack(item), x1 + 3, y + 3);
		} else {
			context.fill(x1 + 5, y + 5, x1 + 17, y + 17, 0xFF000000 | Config.defaultColor(block));
		}

		context.drawTextWithShadow(textRenderer, block.getName(), x1 + 24, y + 3, 0xFFFFFFFF);
		context.drawTextWithShadow(textRenderer, id, x1 + 24, y + 12, 0xFF777777);

		if (color != null) {
			// Farbfeld: anklicken wechselt die Farbe
			context.fill(x2 - 19, y + 4, x2 - 5, y + 18, 0xFFFFFFFF);
			context.fill(x2 - 18, y + 5, x2 - 6, y + 17, 0xFF000000 | color);
		}
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double x = click.x(), y = click.y();
		int x1 = left + 8, x2 = left + panelWidth - 8;
		if (click.button() == 0 && x >= x1 && x < x2 && y >= listTop && y < listBottom) {
			int index = (int) ((y - listTop + (int) scroll) / ROW);
			if (index >= 0 && index < results.size()) {
				Block block = results.get(index);
				String id = Registries.BLOCK.getId(block).toString();
				Config config = Config.get();
				Integer color = config.blocks.get(id);

				if (color != null && x >= x2 - 20) {
					config.blocks.put(id, nextColor(color));
				} else {
					if (color == null) config.blocks.put(id, Config.defaultColor(block));
					else config.blocks.remove(id);
					Scanner.reset();
				}
				// Liste bewusst nicht neu sortieren, damit nichts unter der Maus wegspringt
				Config.save();
				return true;
			}
		}
		return super.mouseClicked(click, doubled);
	}

	private static int nextColor(int current) {
		for (int i = 0; i < Config.PALETTE.length; i++) {
			if (Config.PALETTE[i] == current) return Config.PALETTE[(i + 1) % Config.PALETTE.length];
		}
		return Config.PALETTE[0];
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		scroll -= vertical * ROW * 2;
		clampScroll();
		return true;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
