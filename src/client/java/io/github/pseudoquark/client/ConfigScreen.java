package io.github.pseudoquark.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.pseudoquark.*;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import io.github.pseudoquark.client.Draw;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.*;

/** Every feature with its switch, its options and a note on when a change takes effect. */
public class ConfigScreen extends Screen {
	private final Screen parent;
	private Rows rows;
	private String filter = "";
	/** Of the switch or box under the pointer. */
	private List<Component> tip;

	public ConfigScreen(Screen parent) {
		super(new TranslatableComponent("pseudoquark.config.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		EditBox search = new Widgets.HintBox(font, width / 2 - 100, 20, 200, 16, new TranslatableComponent("pseudoquark.search"));
		search.setValue(filter);
		search.setResponder(s -> {
			filter = s;
			rows.fill();
		});
		// the list paints the strips above and below itself, so it comes first
		rows = addRenderableWidget(new Rows());
		addRenderableWidget(search);
		rows.fill();
		addRenderableWidget(new Button(width / 2 - 75, height - 25, 150, 20, CommonComponents.GUI_DONE, b -> onClose()));
	}

	@Override
	public void render(PoseStack pose, int mouseX, int mouseY, float partial) {
		Draw g = new Draw(pose);
		tip = null;
		renderBackground(pose);
		super.render(pose, mouseX, mouseY, partial);
		g.drawCenteredString(font, title, width / 2, 7, -1);
		if (minecraft.level != null && !minecraft.hasSingleplayerServer()) g.drawCenteredString(font, new TranslatableComponent("pseudoquark.config.remote"), width / 2, height - 36, 0xFFFFD040);
		// last, so nothing covers it
		if (tip != null && rows.isMouseOver(mouseX, mouseY)) renderComponentTooltip(pose, tip, mouseX, mouseY);
	}

	@Override
	public void onClose() {
		Features.save();
		if (minecraft.getSingleplayerServer() != null) minecraft.getSingleplayerServer().execute(() -> Net.broadcast(minecraft.getSingleplayerServer()));
		if (minecraft.level != null) minecraft.levelRenderer.allChanged();
		minecraft.setScreen(parent);
	}

	private static Component state(boolean on) {
		return new TranslatableComponent(on ? "pseudoquark.config.on" : "pseudoquark.config.off").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
	}

	private static MutableComponent label(Features.Feature f, String k) {
		String key = "option.pseudoquark." + f.id + "." + k;
		return net.minecraft.locale.Language.getInstance().has(key) ? new TranslatableComponent(key) : new TextComponent(k.replace('_', ' '));
	}

	private class Rows extends ContainerObjectSelectionList<Row> {
		Rows() {
			super(ConfigScreen.this.minecraft, ConfigScreen.this.width, ConfigScreen.this.height, 42, ConfigScreen.this.height - 40, 22);
		}

		@Override
		public int getRowWidth() {
			return 320;
		}

		@Override
		protected int getScrollbarPosition() {
			return getRowRight() + 10;
		}

		void fill() {
			List<Row> out = new ArrayList<>();
			String category = null, needle = filter.toLowerCase(Locale.ROOT);
			for (Features.Feature f : Features.all()) {
				Component name = new TranslatableComponent("feature.pseudoquark." + f.id);
				if (!f.id.contains(needle) && !name.getString().toLowerCase(Locale.ROOT).contains(needle)) continue;
				if (!f.category.equals(category)) out.add(new Row(new TranslatableComponent("category.pseudoquark." + (category = f.category)).withStyle(ChatFormatting.BOLD, ChatFormatting.YELLOW), 0, List.of(), null));
				List<Component> tip = List.of(name, new TextComponent(f.id), new TranslatableComponent("pseudoquark.config.side." + f.side), new TranslatableComponent("pseudoquark.config." + f.reload).withStyle(ChatFormatting.GRAY));
				Button toggle = Widgets.button(0, 0, 44, 18, state(f.enabled), null, b -> {
					f.enabled = !f.enabled;
					b.setMessage(state(f.enabled));
				});
				out.add(new Row(name, 0, List.of(toggle), tip));
				f.options.forEach((k, v) -> {
					if (f.flags.contains(k)) {
						Button flag = Widgets.button(0, 0, 44, 18, state(v != 0), null, b -> {
							f.options.put(k, f.options.get(k) != 0 ? 0 : 1);
							b.setMessage(state(f.options.get(k) != 0));
						});
						out.add(new Row(label(f, k).withStyle(ChatFormatting.GRAY), 14, List.of(flag), tip));
						return;
					}
					EditBox box = new EditBox(font, 0, 0, 60, 16, new TextComponent(k));
					box.setMaxLength(9);
					box.setValue(Integer.toString(v));
					box.setResponder(s -> {
						try {
							f.options.put(k, Integer.parseInt(s.trim()));
							box.setTextColor(EditBox.DEFAULT_TEXT_COLOR);
						} catch (NumberFormatException e) {
							box.setTextColor(0xFFFF5555);
						}
					});
					out.add(new Row(label(f, k).withStyle(ChatFormatting.GRAY), 14, List.of(box), tip));
				});
				f.texts.forEach((k, v) -> {
					EditBox box = new EditBox(font, 0, 0, 160, 16, new TextComponent(k));
					box.setMaxLength(2000);
					box.setValue(v);
					box.setResponder(s -> {
						f.texts.put(k, s.trim());
						box.setTextColor(AttackThrough.known(s) ? EditBox.DEFAULT_TEXT_COLOR : 0xFFFF5555);
					});
					out.add(new Row(label(f, k).withStyle(ChatFormatting.GRAY), 14, List.of(box), tip));
				});
			}
			replaceEntries(out);
			setScrollAmount(0);
		}
	}

	private class Row extends ContainerObjectSelectionList.Entry<Row> {
		private final Component label;
		private final int indent;
		private final List<AbstractWidget> widgets;

		private final List<Component> about;

		Row(Component label, int indent, List<AbstractWidget> widgets, List<Component> about) {
			this.about = about;
			this.label = label;
			this.indent = indent;
			this.widgets = widgets;
		}

		@Override
		public void render(PoseStack pose, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float partial) {
			new Draw(pose).drawString(font, label, left + indent, top + height / 2 - 4, -1);
			for (AbstractWidget w : widgets) {
				w.x = left + width - w.getWidth();
				w.y = top + (height - w.getHeight()) / 2;
				w.render(pose, mouseX, mouseY, partial);
				if (w.isMouseOver(mouseX, mouseY)) tip = about;
			}
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return widgets;
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return widgets;
		}
	}
}
