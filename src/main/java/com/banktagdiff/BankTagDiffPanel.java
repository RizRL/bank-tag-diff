package com.banktagdiff;

import com.banktagdiff.diff.LayoutSlots;
import com.banktagdiff.rules.ItemRule;
import com.banktagdiff.rules.LayoutRules;
import com.banktagdiff.rules.QuantityCompare;
import com.banktagdiff.rules.RuleStore;
import com.banktagdiff.ui.LayoutView;
import com.banktagdiff.ui.SlotLabel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import javax.swing.border.EmptyBorder;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.PluginErrorPanel;

/**
 * Side panel which shows the equipment and inventory of the open tag tab's layout, and edits its settings. Changes are
 * saved on the client thread; the plugin then hands back a new view.
 */
class BankTagDiffPanel extends PluginPanel {
	private static final int EQUIPMENT_ROWS = 5;
	private static final int EQUIPMENT_COLUMNS = 3;
	private static final Dimension ICON_SIZE = new Dimension(36, 32);
	private static final String ANYWHERE_SYMBOL = "\u2194";
	// the RuneScape fonts lack some of the marker symbols, so those use another
	private static final String HELP = "<html>Left-click or drag across slots to ignore or stop ignoring them.<br>"
			+ "Right-click an item to change its rules.<br><br>"
			+ "<font face='Dialog'>*</font> any variation<br>"
			+ "<font face='Dialog'>\u2265 \u2264 =</font> dose or stack size checked<br>"
			+ "<font face='Dialog'>\u2194</font> may be anywhere in the inventory<br>"
			+ "<font face='Dialog'>!</font> must be worn<br>"
			+ "Dimmed and struck through: ignored</html>";

	private final ItemManager itemManager;
	private final ClientThread clientThread;
	private final RuleStore ruleStore;
	private final JPanel content = new JPanel();
	/** The positions covered by the current left drag, or null while there is none. */
	private Set<Integer> painted;
	/** Whether the current drag ignores slots, or stops ignoring them. */
	private boolean paintIgnored;
	/** A view which arrived during a drag, to be shown once it ends. */
	private LayoutView deferredView;
	private boolean viewDeferred;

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

	/** @param view the open tag tab, or null if none is open */
	void display(LayoutView view) {
		// rebuilding would remove the slot which the mouse is being dragged from
		if (painted != null) {
			deferredView = view;
			viewDeferred = true;
			return;
		}

		content.removeAll();
		if (view == null) {
			addRow(emptyState("No tag tab open", "Open a tag tab in your bank."));
		} else {
			addLayout(view);
		}
		content.revalidate();
		content.repaint();
	}

	private void addLayout(LayoutView view) {
		String tag = view.getTag();
		addRow(header(view));
		if (!view.isHasLayout()) {
			addRow(emptyState("No layout", "This tag tab has no layout."));
			return;
		}

		JCheckBox highlight = checkBox("Enable diff highlight", view.getRules().isEnabled(),
				enabled -> ruleStore.setEnabled(tag, enabled));
		highlight.setToolTipText(
				"Highlight items in the layout which differ from your equipment and inventory.");
		addRow(highlight);
		if (!view.getRules().isEnabled()) {
			return;
		}

		LayoutRules rules = view.getRules();

		JCheckBox checkGear = checkBox("Check gear", rules.isCheckEquipment(),
				check -> ruleStore.update(tag, r -> r.setCheckEquipment(check)));
		checkGear.setToolTipText(
				"Highlight gear in the layout which is not worn, and ammo which is not in your quiver.");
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
				"Highlight inventory items and runes which are not in your inventory or rune pouch.");
		addRow(checkInventory);

		addRow(title("Gear"));
		addRow(grid(view, 0, EQUIPMENT_COLUMNS, EQUIPMENT_ROWS, !rules.isCheckEquipment()));
		if (view.getItems().keySet().stream().anyMatch(LayoutSlots::isRunePouchPosition)) {
			addRow(title("Rune pouch"));
			addRow(grid(view, LayoutSlots.RUNE_POUCH_POSITION, LayoutSlots.RUNE_POUCH_SIZE, 1,
					!rules.isCheckInventory()));
		}
		addRow(title("Inventory"));
		addRow(grid(view, LayoutSlots.INVENTORY_COLUMN, LayoutSlots.INVENTORY_WIDTH, LayoutSlots.INVENTORY_ROWS,
				!rules.isCheckInventory()));
	}

	private void addRow(JComponent component) {
		component.setAlignmentX(Component.LEFT_ALIGNMENT);
		content.add(component);
		content.add(Box.createVerticalStrut(6));
	}

	/** The icon and name of the tag tab, with help for the slots below it. */
	private JPanel header(LayoutView view) {
		JPanel header = new JPanel(new BorderLayout(8, 0));
		header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		header.setBorder(new EmptyBorder(6, 8, 6, 8));

		JLabel icon = new JLabel();
		icon.setPreferredSize(ICON_SIZE);
		itemManager.getImage(view.getIconItemId()).addTo(icon);
		header.add(icon, BorderLayout.WEST);

		JLabel name = new JLabel(view.getTag());
		name.setFont(FontManager.getRunescapeBoldFont());
		name.setForeground(Color.WHITE);
		// a long name is cut short
		name.setToolTipText(view.getTag());
		header.add(name, BorderLayout.CENTER);

		// the help is about the slots, so only show it along with them
		if (view.isHasLayout() && view.getRules().isEnabled()) {
			JLabel help = new JLabel("?");
			help.setFont(FontManager.getRunescapeBoldFont());
			help.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			help.setBorder(new EmptyBorder(0, 4, 0, 2));
			help.setToolTipText(HELP);
			header.add(help, BorderLayout.EAST);
		}
		return header;
	}

	private static PluginErrorPanel emptyState(String title, String description) {
		PluginErrorPanel panel = new PluginErrorPanel();
		panel.setContent(title, description);
		return panel;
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

	private JPanel grid(LayoutView view, int firstPosition, int columns, int rows, boolean unchecked) {
		JPanel grid = new JPanel(new GridBagLayout());
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.insets = new Insets(1, 1, 1, 1);

		for (int row = 0; row < rows; ++row) {
			for (int column = 0; column < columns; ++column) {
				int position = firstPosition + row * LayoutSlots.ROW_WIDTH + column;
				// the quiver and rune pouch positions only have a slot while the view has an item for them
				if (LayoutSlots.isMapped(position) || view.getItems().containsKey(position)) {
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
		// an empty slot has no rule, so use a blank one
		ItemRule rule = item == null ? new ItemRule()
				: view.getRules().getItems().getOrDefault(item.getItemId(), new ItemRule());

		List<String> notes = new ArrayList<>();
		String marker = describeRule(rule, position, notes);
		if (ignored) {
			notes.add("ignored");
		}

		SlotLabel label = new SlotLabel(position, marker, ignored, unchecked);
		if (item != null) {
			itemManager.getImage(item.getItemId()).addTo(label);
		}
		String name = item == null ? "Empty slot" : item.getName();
		label.setToolTipText(notes.isEmpty() ? name : name + " (" + String.join(", ", notes) + ")");
		label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		label.setComponentPopupMenu(menu(view, position, item, rule, ignored));
		MouseAdapter mouse = slotMouseListener(view.getTag(), label);
		label.addMouseListener(mouse);
		label.addMouseMotionListener(mouse);
		return label;
	}

	/**
	 * Describes what a rule changes about the slot at a position.
	 *
	 * @param notes receives a description of each change, for the tooltip
	 * @return the symbols to draw on the slot
	 */
	private static String describeRule(ItemRule rule, int position, List<String> notes) {
		boolean inventory = LayoutSlots.isInventoryPosition(position);
		String marker = "";
		if (rule.isVariations()) {
			marker += "*";
			notes.add("any variation");
		}
		if (rule.getDoseCompare() != null) {
			marker += rule.getDoseCompare().getSymbol() + rule.getDoses();
			notes.add("doses " + rule.getDoseCompare().getLabel() + " " + rule.getDoses());
		}
		if (rule.getCompare() != null) {
			marker += rule.getCompare().getSymbol();
			notes.add("stack " + rule.getCompare().getLabel() + " " + rule.getQuantity());
		}
		if (rule.isAnySlot() && inventory) {
			marker += ANYWHERE_SYMBOL;
			notes.add("anywhere in inventory");
		}
		if (rule.getCarried() != null && !inventory && !LayoutSlots.isRunePouchPosition(position)) {
			marker += rule.getCarried() ? ANYWHERE_SYMBOL : "!";
			notes.add(rule.getCarried() ? "may be in inventory" : "must be worn");
		}
		return marker;
	}

	/**
	 * Highlights a slot under the mouse. A left click toggles whether it is ignored, and dragging on from there gives the
	 * same setting to each slot passed over. The changes are saved together when the button is released.
	 */
	private MouseAdapter slotMouseListener(String tag, SlotLabel label) {
		return new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				label.setBackground(ColorScheme.DARKER_GRAY_HOVER_COLOR);
			}

			@Override
			public void mouseExited(MouseEvent e) {
				label.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			}

			@Override
			public void mousePressed(MouseEvent e) {
				// a popup trigger can be a left click, such as with control on macOS
				if (SwingUtilities.isLeftMouseButton(e) && !e.isPopupTrigger()) {
					painted = new HashSet<>();
					paintIgnored = !label.isIgnored();
					paint(label);
				}
			}

			@Override
			public void mouseDragged(MouseEvent e) {
				if (painted == null || !SwingUtilities.isLeftMouseButton(e)) {
					return;
				}

				// drag events all go to the slot the button was pressed on, so find the one under the mouse
				Point point = SwingUtilities.convertPoint(label, e.getPoint(), content);
				Component target = SwingUtilities.getDeepestComponentAt(content, point.x, point.y);
				if (target instanceof SlotLabel && content.getVisibleRect().contains(point)) {
					paint((SlotLabel) target);
				}
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				if (SwingUtilities.isLeftMouseButton(e)) {
					finishPainting(tag);
				}
			}
		};
	}

	private void paint(SlotLabel label) {
		painted.add(label.getPosition());
		label.setIgnored(paintIgnored);
	}

	/** Ends a drag, and saves what it covered. */
	private void finishPainting(String tag) {
		if (painted == null) {
			return;
		}

		Set<Integer> positions = painted;
		boolean ignored = paintIgnored;
		painted = null;
		if (viewDeferred) {
			viewDeferred = false;
			display(deferredView);
		}
		clientThread.invoke(() -> ruleStore.setIgnored(tag, positions, ignored));
	}

	private JPopupMenu menu(LayoutView view, int position, LayoutView.SlotItem item, ItemRule rule, boolean ignored) {
		String tag = view.getTag();
		JPopupMenu menu = new JPopupMenu();

		if (item != null) {
			int itemId = item.getItemId();
			JCheckBoxMenuItem variations = new JCheckBoxMenuItem("Match variations",
					rule.isVariations());
			variations.addActionListener(e -> {
				boolean value = variations.isSelected();
				clientThread.invoke(() -> ruleStore.updateItem(tag, itemId, r -> r.setVariations(value)));
			});
			menu.add(variations);

			if (item.isDosed()) {
				for (QuantityCompare compare : QuantityCompare.FOR_DOSES) {
					String current = rule.getDoseCompare() == compare ? " (" + rule.getDoses() + ")" : "";
					JMenuItem option = new JMenuItem("Doses " + compare.getLabel() + current + "...");
					option.addActionListener(e -> promptNumber(
							"Highlight " + item.getName() + " unless the doses are " + compare.getLabel() + ":",
							value -> ruleStore.updateItem(tag, itemId, r -> r.requireDoses(compare, value))));
					menu.add(option);
				}
			}

			if (LayoutSlots.isInventoryPosition(position)) {
				JCheckBoxMenuItem anySlot = new JCheckBoxMenuItem("Anywhere in inventory",
						rule.isAnySlot());
				anySlot.addActionListener(e -> {
					boolean value = anySlot.isSelected();
					clientThread.invoke(() -> ruleStore.updateItem(tag, itemId, r -> r.setAnySlot(value)));
				});
				menu.add(anySlot);
			} else if (!LayoutSlots.isRunePouchPosition(position)) {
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
					String current = rule.getCompare() == compare ? " (" + rule.getQuantity() + ")" : "";
					JMenuItem option = new JMenuItem("Stack " + compare.getLabel() + current + "...");
					option.addActionListener(e -> promptNumber(
							"Highlight " + item.getName() + " unless the stack is " + compare.getLabel() + ":",
							value -> ruleStore.updateItem(tag, itemId, r -> r.requireStack(compare, value))));
					menu.add(option);
				}
			}

			if (!rule.isDefault()) {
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

	/** @param save run on the client thread with the number entered */
	private void promptNumber(String message, IntConsumer save) {
		String input = JOptionPane.showInputDialog(this, message, "Bank Tag Diff",
				JOptionPane.PLAIN_MESSAGE);
		if (input == null) {
			return;
		}

		QuantityCompare.parseQuantity(input)
				.ifPresent(value -> clientThread.invoke(() -> save.accept(value)));
	}
}
