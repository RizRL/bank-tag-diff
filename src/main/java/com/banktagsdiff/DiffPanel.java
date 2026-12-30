package com.banktagsdiff;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.QuantityFormatter;

/**
 * Side panel which shows the equipment and inventory of the open tag tab's layout, and edits its settings. Changes are
 * saved on the client thread; the plugin then hands back a new view.
 */
class DiffPanel extends PluginPanel {
	private static final int ROW_WIDTH = 8;
	private static final int ROWS = 7;
	private static final int EQUIPMENT_ROWS = 5;
	private static final int EQUIPMENT_COLUMNS = 3;
	private static final int INVENTORY_COLUMN = 4;

	private final ItemManager itemManager;
	private final ClientThread clientThread;
	private final RuleStore ruleStore;
	private final JPanel content = new JPanel();

	@Inject
	private DiffPanel(ItemManager itemManager, ClientThread clientThread, RuleStore ruleStore) {
		this.itemManager = itemManager;
		this.clientThread = clientThread;
		this.ruleStore = ruleStore;
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		setLayout(new BorderLayout());
		add(content, BorderLayout.NORTH);
		display(null);
	}

	/**
	 * @param view the open tag tab, or null if none is open
	 */
	void display(LayoutView view) {
		content.removeAll();
		if (view == null) {
			addRow(text("Open a tag tab in your bank."));
		} else {
			addLayout(view);
		}
		content.revalidate();
		content.repaint();
	}

	private void addLayout(LayoutView view) {
		String tag = view.getTag();
		addRow(new JLabel(tag));
		if (!view.isHasLayout()) {
			addRow(text("This tag tab has no layout."));
			return;
		}

		addRow(checkBox("Enable diff highlight", view.isEnabled(),
			enabled -> ruleStore.setEnabled(tag, enabled)));
		if (!view.isEnabled()) {
			return;
		}

		LayoutRules rules = view.getRules();
		addRow(checkBox("Check equipment", rules.isCheckEquipment(),
			check -> ruleStore.update(tag, r -> r.setCheckEquipment(check))));
		addRow(grid(view, 0, EQUIPMENT_COLUMNS, EQUIPMENT_ROWS, !rules.isCheckEquipment()));
		addRow(checkBox("Check inventory", rules.isCheckInventory(),
			check -> ruleStore.update(tag, r -> r.setCheckInventory(check))));
		addRow(grid(view, INVENTORY_COLUMN, ROW_WIDTH - INVENTORY_COLUMN, ROWS, !rules.isCheckInventory()));
		addRow(text("Right-click an item to change its rules."));
	}

	private void addRow(JComponent component) {
		component.setAlignmentX(Component.LEFT_ALIGNMENT);
		content.add(component);
		content.add(Box.createVerticalStrut(6));
	}

	private static JLabel text(String text) {
		// wraps the text to the width of the panel
		return new JLabel("<html><body style='width: 140px'>" + text + "</body></html>");
	}

	private JCheckBox checkBox(String label, boolean selected, Consumer<Boolean> change) {
		JCheckBox box = new JCheckBox(label, selected);
		box.addActionListener(e -> {
			boolean value = box.isSelected();
			clientThread.invoke(() -> change.accept(value));
		});
		return box;
	}

	private JPanel grid(LayoutView view, int firstColumn, int columns, int rows, boolean unchecked) {
		JPanel grid = new JPanel(new GridBagLayout());
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.insets = new Insets(1, 1, 1, 1);

		for (int row = 0; row < rows; ++row) {
			for (int column = 0; column < columns; ++column) {
				int position = row * ROW_WIDTH + firstColumn + column;
				if (LayoutSlots.isMapped(position)) {
					constraints.gridx = column;
					constraints.gridy = row;
					grid.add(slot(view, position, unchecked), constraints);
				}
			}
		}

		// keep the grid at its own size instead of stretching it across the panel
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.add(grid, BorderLayout.WEST);
		return wrapper;
	}

	private SlotLabel slot(LayoutView view, int position, boolean unchecked) {
		LayoutView.SlotItem item = view.getItems().get(position);
		boolean ignored = view.getRules().getIgnoredPositions().contains(position);
		ItemRule rule = item == null ? null : view.getRules().getItems().get(item.getItemId());

		String marker = "";
		List<String> notes = new ArrayList<>();
		if (rule != null && rule.isVariations()) {
			marker += "*";
			notes.add("any variation");
		}
		if (rule != null && rule.getCompare() != null) {
			marker += rule.getCompare().getSymbol();
			notes.add("stack " + rule.getCompare().getLabel() + " " + rule.getQuantity());
		}
		if (ignored) {
			notes.add("ignored");
		}

		SlotLabel label = new SlotLabel(marker, ignored, unchecked);
		if (item != null) {
			itemManager.getImage(item.getItemId()).addTo(label);
			label.setToolTipText(notes.isEmpty() ? item.getName() : item.getName() + " (" + String.join(", ", notes) + ")");
		}
		// an empty slot is never highlighted, so it only needs a menu to undo an earlier ignore
		if (item != null || ignored) {
			label.setComponentPopupMenu(menu(view.getTag(), position, item, rule, ignored));
		}
		return label;
	}

	private JPopupMenu menu(String tag, int position, LayoutView.SlotItem item, ItemRule rule, boolean ignored) {
		JPopupMenu menu = new JPopupMenu();

		if (item != null) {
			int itemId = item.getItemId();
			JCheckBoxMenuItem variations = new JCheckBoxMenuItem("Match variations", rule != null && rule.isVariations());
			variations.addActionListener(e -> {
				boolean value = variations.isSelected();
				clientThread.invoke(() -> ruleStore.updateItem(tag, itemId, r -> r.setVariations(value)));
			});
			menu.add(variations);

			for (QuantityCompare compare : QuantityCompare.values()) {
				String current = rule != null && rule.getCompare() == compare ? " (" + rule.getQuantity() + ")" : "";
				JMenuItem option = new JMenuItem("Stack " + compare.getLabel() + current + "...");
				option.addActionListener(e -> promptQuantity(tag, item, compare));
				menu.add(option);
			}

			if (rule != null) {
				JMenuItem clear = new JMenuItem("Clear item rule");
				clear.addActionListener(e -> clientThread.invoke(() -> ruleStore.updateItem(tag, itemId, r -> {
					r.setVariations(false);
					r.setCompare(null);
				})));
				menu.add(clear);
			}
			menu.addSeparator();
		}

		JCheckBoxMenuItem ignore = new JCheckBoxMenuItem("Ignore slot", ignored);
		ignore.addActionListener(e -> {
			boolean value = ignore.isSelected();
			clientThread.invoke(() -> ruleStore.setIgnored(tag, position, value));
		});
		menu.add(ignore);
		return menu;
	}

	private void promptQuantity(String tag, LayoutView.SlotItem item, QuantityCompare compare) {
		String input = JOptionPane.showInputDialog(this,
			"Highlight " + item.getName() + " unless the stack is " + compare.getLabel() + ":");
		if (input == null) {
			return;
		}

		long quantity;
		try {
			quantity = QuantityFormatter.parseQuantity(input.trim());
		} catch (ParseException e) {
			return;
		}

		if (quantity >= 0) {
			int value = (int) Math.min(quantity, Integer.MAX_VALUE);
			clientThread.invoke(() -> ruleStore.updateItem(tag, item.getItemId(), r -> {
				r.setCompare(compare);
				r.setQuantity(value);
			}));
		}
	}
}
