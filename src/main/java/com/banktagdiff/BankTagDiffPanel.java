package com.banktagdiff;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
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
import javax.swing.SwingUtilities;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.QuantityFormatter;

/**
 * Side panel which shows the equipment and inventory of the open tag tab's
 * layout, and edits its settings. Changes are
 * saved on the client thread; the plugin then hands back a new view.
 */
class BankTagDiffPanel extends PluginPanel {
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
	private BankTagDiffPanel(ItemManager itemManager, ClientThread clientThread, RuleStore ruleStore) {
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

		addRow(checkBox("Enable diff highlight", view.getRules().isEnabled(),
				enabled -> ruleStore.setEnabled(tag, enabled)));
		if (!view.getRules().isEnabled()) {
			return;
		}

		LayoutRules rules = view.getRules();

		JCheckBox checkGear = checkBox("Check gear", rules.isCheckEquipment(),
				check -> ruleStore.update(tag, r -> r.setCheckEquipment(check)));
		checkGear.setToolTipText(
				"Highlight gear in the layout which is not worn.");
		addRow(checkGear);

		JCheckBox carried = checkBox("Gear may be in inventory", rules.isGearInInventory(),
				allow -> ruleStore.update(tag, r -> r.setGearInInventory(allow)));
		carried.setToolTipText(
				"Do not highlight gear which is carried instead of worn. Right-click a gear item to override this.");
		carried.setEnabled(rules.isCheckEquipment());
		addRow(carried);

		JCheckBox checkInventory = checkBox("Check inventory", rules.isCheckInventory(),
				check -> ruleStore.update(tag, r -> r.setCheckInventory(check)));
		checkInventory.setToolTipText(
				"Highlight inventory items in the layout which are not in your inventory.");
		addRow(checkInventory);

		addRow(text("Left-click an item to ignore/unignore the slot."));
		addRow(text("Right-click an item to change its rules."));
		addRow(title("Gear"));
		addRow(grid(view, 0, EQUIPMENT_COLUMNS, EQUIPMENT_ROWS, !rules.isCheckEquipment()));
		addRow(title("Inventory"));
		addRow(grid(view, INVENTORY_COLUMN, ROW_WIDTH - INVENTORY_COLUMN, ROWS, !rules.isCheckInventory()));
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

	private static JPanel title(String text) {
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeBoldFont());
		return centered(label);
	}

	/** Keeps a component at its own size in the middle of the panel. */
	private static JPanel centered(JComponent component) {
		JPanel wrapper = new JPanel(new GridBagLayout());
		wrapper.add(component);
		return wrapper;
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

		return centered(grid);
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
		if (rule != null && rule.getDoseCompare() != null) {
			marker += rule.getDoseCompare().getSymbol() + rule.getDoses();
			notes.add("doses " + rule.getDoseCompare().getLabel() + " " + rule.getDoses());
		}
		if (rule != null && rule.getCompare() != null) {
			marker += rule.getCompare().getSymbol();
			notes.add("stack " + rule.getCompare().getLabel() + " " + rule.getQuantity());
		}
		if (rule != null && rule.isAnySlot() && LayoutSlots.isInventoryPosition(position)) {
			marker += "\u2194";
			notes.add("anywhere in inventory");
		}
		if (rule != null && rule.getCarried() != null && !LayoutSlots.isInventoryPosition(position)) {
			marker += rule.getCarried() ? "\u2194" : "!";
			notes.add(rule.getCarried() ? "may be in inventory" : "must be worn");
		}
		if (ignored) {
			notes.add("ignored");
		}

		SlotLabel label = new SlotLabel(marker, ignored, unchecked);
		if (item != null) {
			itemManager.getImage(item.getItemId()).addTo(label);
			label.setToolTipText(
					notes.isEmpty() ? item.getName() : item.getName() + " (" + String.join(", ", notes) + ")");
		}
		// an empty slot is never highlighted, so it only needs a menu to undo an
		// earlier ignore
		if (item != null || ignored) {
			label.setComponentPopupMenu(menu(view, position, item, rule, ignored));
			label.addMouseListener(new MouseAdapter() {
				@Override
				public void mousePressed(MouseEvent e) {
					// a popup trigger can be a left click, such as with control on macOS
					if (SwingUtilities.isLeftMouseButton(e) && !e.isPopupTrigger()) {
						clientThread.invoke(() -> ruleStore.setIgnored(view.getTag(), position, !ignored));
					}
				}
			});
		}
		return label;
	}

	private JPopupMenu menu(LayoutView view, int position, LayoutView.SlotItem item, ItemRule rule, boolean ignored) {
		String tag = view.getTag();
		JPopupMenu menu = new JPopupMenu();

		if (item != null) {
			int itemId = item.getItemId();
			JCheckBoxMenuItem variations = new JCheckBoxMenuItem("Match variations",
					rule != null && rule.isVariations());
			variations.addActionListener(e -> {
				boolean value = variations.isSelected();
				clientThread.invoke(() -> ruleStore.updateItem(tag, itemId, r -> r.setVariations(value)));
			});
			menu.add(variations);

			if (item.isDosed()) {
				for (QuantityCompare compare : new QuantityCompare[] { QuantityCompare.AT_LEAST,
						QuantityCompare.AT_MOST }) {
					String current = rule != null && rule.getDoseCompare() == compare ? " (" + rule.getDoses() + ")"
							: "";
					JMenuItem option = new JMenuItem("Doses " + compare.getLabel() + current + "...");
					option.addActionListener(e -> promptNumber(
							"Highlight " + item.getName() + " unless the doses are " + compare.getLabel() + ":",
							value -> ruleStore.updateItem(tag, itemId, r -> r.requireDoses(compare, value))));
					menu.add(option);
				}
			}

			if (LayoutSlots.isInventoryPosition(position)) {
				JCheckBoxMenuItem anySlot = new JCheckBoxMenuItem("Anywhere in inventory",
						rule != null && rule.isAnySlot());
				anySlot.addActionListener(e -> {
					boolean value = anySlot.isSelected();
					clientThread.invoke(() -> ruleStore.updateItem(tag, itemId, r -> r.setAnySlot(value)));
				});
				menu.add(anySlot);
			} else {
				JCheckBoxMenuItem carried = new JCheckBoxMenuItem("May be in inventory",
						view.getRules().mayBeCarried(itemId));
				carried.addActionListener(e -> {
					boolean value = carried.isSelected();
					clientThread.invoke(() -> ruleStore.setCarried(tag, itemId, value));
				});
				menu.add(carried);
			}

			if (item.isStackable()) {
				for (QuantityCompare compare : QuantityCompare.values()) {
					String current = rule != null && rule.getCompare() == compare ? " (" + rule.getQuantity() + ")" : "";
					JMenuItem option = new JMenuItem("Stack " + compare.getLabel() + current + "...");
					option.addActionListener(e -> promptNumber(
							"Highlight " + item.getName() + " unless the stack is " + compare.getLabel() + ":",
							value -> ruleStore.updateItem(tag, itemId, r -> r.requireStack(compare, value))));
					menu.add(option);
				}
			}

			if (rule != null) {
				JMenuItem clear = new JMenuItem("Clear item rule");
				clear.addActionListener(e -> clientThread.invoke(() -> ruleStore.clearItem(tag, itemId)));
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

	/**
	 * @param save run on the client thread with the number entered
	 */
	private void promptNumber(String message, IntConsumer save) {
		String input = JOptionPane.showInputDialog(this, message);
		if (input == null) {
			return;
		}

		long number;
		try {
			number = QuantityFormatter.parseQuantity(input.trim());
		} catch (ParseException e) {
			return;
		}

		if (number >= 0) {
			int value = (int) Math.min(number, Integer.MAX_VALUE);
			clientThread.invoke(() -> save.accept(value));
		}
	}
}
