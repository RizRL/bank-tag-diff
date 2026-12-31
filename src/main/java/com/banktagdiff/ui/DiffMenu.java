package com.banktagdiff.ui;

import com.banktagdiff.BankTagDiffConfig;
import com.banktagdiff.diff.Doses;
import com.banktagdiff.diff.GameStorage;
import com.banktagdiff.diff.LayoutSlots;
import com.banktagdiff.rules.ItemRule;
import com.banktagdiff.rules.LayoutRules;
import com.banktagdiff.rules.QuantityCompare;
import com.banktagdiff.rules.RuleStore;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.KeyCode;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.chatbox.ChatboxPanelManager;
import net.runelite.client.plugins.banktags.BankTagsService;
import net.runelite.client.plugins.banktags.tabs.Layout;
import net.runelite.client.util.Text;

/**
 * The right-click options on tag tabs and on the items of a highlighted layout.
 * These only change this plugin's config.
 */
@Singleton
public class DiffMenu {
	/** Option the core Bank Tags plugin puts on tag tabs which have a layout. */
	private static final String DISABLE_LAYOUT = "Disable layout";
	private static final String EXAMINE = "Examine";

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ItemManager itemManager;

	@Inject
	private ChatboxPanelManager chatboxPanelManager;

	@Inject
	private BankTagsService bankTagsService;

	@Inject
	private RuleStore ruleStore;

	@Inject
	private GameStorage storage;

	@Inject
	private BankTagDiffConfig config;

	public void onMenuEntryAdded(MenuEntryAdded event) {
		if (event.getActionParam1() != InterfaceID.Bankmain.ITEMS_CONTAINER
				|| !DISABLE_LAYOUT.equals(event.getOption())
				|| !menuAllowed()) {
			return;
		}

		String tag = Text.removeTags(event.getTarget());
		boolean enabled = ruleStore.isEnabled(tag);
		// index 1 is just above Cancel, so the left click action is unchanged
		client.getMenu().createMenuEntry(1)
				.setOption(enabled ? "Disable diff highlight" : "Enable diff highlight")
				.setTarget(event.getTarget())
				.setType(MenuAction.RUNELITE)
				.onClick(e -> ruleStore.setEnabled(tag, !enabled));
	}

	public void onMenuOpened(MenuOpened event) {
		String tag = bankTagsService.getActiveTag();
		Layout layout = bankTagsService.getActiveLayout();
		if (tag == null || layout == null || !ruleStore.isEnabled(tag) || !menuAllowed()) {
			return;
		}

		// entries are listed from the bottom of the menu upwards
		MenuEntry[] entries = event.getMenuEntries();
		MenuEntry item = null;
		// just above Cancel, for an item without an Examine option
		int index = 1;
		for (int i = 0; i < entries.length; ++i) {
			if (entries[i].getParam1() != InterfaceID.Bankmain.ITEMS) {
				continue;
			}

			item = entries[i];
			if (EXAMINE.equals(item.getOption())) {
				// just above Examine, which leaves Bank Tags' Edit-tags above this
				index = i + 1;
				break;
			}
		}
		if (item == null) {
			return;
		}

		int position = item.getParam0();
		int itemId = layout.getItemAtPos(position);
		if (itemId > -1 && (LayoutSlots.isMapped(position) || storage.positions(layout).contains(position))) {
			addItemMenu(index, tag, position, itemManager.canonicalize(itemId), item.getTarget());
		}
	}

	/** Whether to add to the menu being opened, going by the shift setting. */
	private boolean menuAllowed() {
		return !config.shiftForMenu() || client.isKeyPressed(KeyCode.KC_SHIFT);
	}

	private void addItemMenu(int index, String tag, int position, int itemId, String target) {
		LayoutRules rules = ruleStore.get(tag);
		ItemRule rule = rules.getItems().getOrDefault(itemId, new ItemRule());
		boolean ignored = rules.getIgnoredPositions().contains(position);

		Menu menu = client.getMenu().createMenuEntry(index)
				.setOption("Diff rules")
				.setTarget(target)
				.setType(MenuAction.RUNELITE)
				.createSubMenu();

		addOption(menu, "Match variations: " + (rule.isVariations() ? "on" : "off"),
				() -> ruleStore.updateItem(tag, itemId, r -> r.setVariations(!r.isVariations())));

		if (Doses.of(itemManager.getItemComposition(itemId).getName()) != -1) {
			for (QuantityCompare compare : QuantityCompare.FOR_DOSES) {
				String current = rule.getDoseCompare() == compare ? " (" + rule.getDoses() + ")" : "";
				addOption(menu, "Doses " + compare.getLabel() + current,
						() -> promptNumber(itemId, "the doses are " + compare.getLabel(),
								value -> ruleStore.updateItem(tag, itemId, r -> r.requireDoses(compare, value))));
			}
		}

		if (LayoutSlots.isInventoryPosition(position)) {
			addOption(menu, "Anywhere in inventory: " + (rule.isAnySlot() ? "on" : "off"),
					() -> ruleStore.updateItem(tag, itemId, r -> r.setAnySlot(!r.isAnySlot())));
		} else if (!LayoutSlots.isRunePouchPosition(position)) {
			boolean carried = rules.mayBeCarried(itemId);
			addOption(menu, "May be in inventory: " + (carried ? "on" : "off"),
					() -> ruleStore.setCarried(tag, itemId, !carried));
		}

		if (itemManager.getItemComposition(itemId).isStackable()) {
			for (QuantityCompare compare : QuantityCompare.values()) {
				String current = rule.getCompare() == compare ? " (" + rule.getQuantity() + ")" : "";
				addOption(menu, "Stack " + compare.getLabel() + current,
						() -> promptNumber(itemId, "the stack is " + compare.getLabel(),
								value -> ruleStore.updateItem(tag, itemId, r -> r.requireStack(compare, value))));
			}
		}

		if (!rule.isDefault()) {
			addOption(menu, "Clear item rule", () -> ruleStore.clearItem(tag, itemId));
		}

		addOption(menu, ignored ? "Stop ignoring slot" : "Ignore slot",
				() -> ruleStore.setIgnored(tag, position, !ignored));
	}

	private static void addOption(Menu menu, String option, Runnable action) {
		// inserting at 0 lists the options from top to bottom in the order they are
		// added
		menu.createMenuEntry(0)
				.setOption(option)
				.setType(MenuAction.RUNELITE)
				.onClick(e -> action.run());
	}

	/**
	 * @param condition what the item must satisfy to not be highlighted
	 * @param save      run on the client thread with the number entered
	 */
	private void promptNumber(int itemId, String condition, IntConsumer save) {
		String name = itemManager.getItemComposition(itemId).getName();
		chatboxPanelManager.openTextInput("Highlight " + name + " unless " + condition + ":")
				.addCharValidator(c -> "0123456789kmb".indexOf(Character.toLowerCase(c)) != -1)
				.onDone((Consumer<String>) input -> clientThread.invoke(
						() -> QuantityCompare.parseQuantity(input).ifPresent(save)))
				.build();
	}
}
