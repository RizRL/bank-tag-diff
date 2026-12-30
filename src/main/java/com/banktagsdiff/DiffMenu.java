package com.banktagsdiff;

import java.text.ParseException;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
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
import net.runelite.client.util.QuantityFormatter;
import net.runelite.client.util.Text;

/**
 * The right-click options on tag tabs and on the items of a highlighted layout. These only change this plugin's
 * config.
 */
@Singleton
class DiffMenu {
	/** Option the core Bank Tags plugin puts on tag tabs which have a layout. */
	private static final String DISABLE_LAYOUT = "Disable layout";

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

	void onMenuEntryAdded(MenuEntryAdded event) {
		if (event.getActionParam1() != InterfaceID.Bankmain.ITEMS_CONTAINER || !DISABLE_LAYOUT.equals(event.getOption())) {
			return;
		}

		String tag = Text.standardize(event.getTarget());
		boolean enabled = ruleStore.isEnabled(tag);
		// index 1 is just above Cancel, so the left click action is unchanged
		client.getMenu().createMenuEntry(1)
			.setOption(enabled ? "Disable diff highlight" : "Enable diff highlight")
			.setTarget(event.getTarget())
			.setType(MenuAction.RUNELITE)
			.onClick(e -> ruleStore.setEnabled(tag, !enabled));
	}

	void onMenuOpened(MenuOpened event) {
		String tag = bankTagsService.getActiveTag();
		Layout layout = bankTagsService.getActiveLayout();
		if (tag == null || layout == null || !ruleStore.isEnabled(tag)) {
			return;
		}

		for (MenuEntry entry : event.getMenuEntries()) {
			if (entry.getParam1() == InterfaceID.Bankmain.ITEMS) {
				int position = entry.getParam0();
				int itemId = layout.getItemAtPos(position);
				if (itemId > -1 && LayoutSlots.isMapped(position)) {
					addItemMenu(tag, position, itemManager.canonicalize(itemId), entry.getTarget());
				}
				return;
			}
		}
	}

	private void addItemMenu(String tag, int position, int itemId, String target) {
		LayoutRules rules = ruleStore.load(tag);
		ItemRule rule = rules.getItems().getOrDefault(itemId, new ItemRule());
		boolean ignored = rules.getIgnoredPositions().contains(position);

		Menu menu = client.getMenu().createMenuEntry(1)
			.setOption("Diff check")
			.setTarget(target)
			.setType(MenuAction.RUNELITE)
			.createSubMenu();

		addOption(menu, "Match variations: " + (rule.isVariations() ? "on" : "off"),
			() -> update(tag, itemId, r -> r.setVariations(!r.isVariations())));

		for (QuantityCompare compare : QuantityCompare.values()) {
			String current = rule.getCompare() == compare ? " (" + rule.getQuantity() + ")" : "";
			addOption(menu, "Stack " + compare.getLabel() + current,
				() -> promptQuantity(tag, itemId, compare));
		}

		if (!rule.isDefault()) {
			addOption(menu, "Clear item rule", () -> update(tag, itemId, r -> {
				r.setVariations(false);
				r.setCompare(null);
			}));
		}

		addOption(menu, ignored ? "Stop ignoring slot" : "Ignore slot", () -> {
			LayoutRules latest = ruleStore.load(tag);
			if (!latest.getIgnoredPositions().remove(position)) {
				latest.getIgnoredPositions().add(position);
			}
			ruleStore.save(tag, latest);
		});
	}

	private static void addOption(Menu menu, String option, Runnable action) {
		// inserting at 0 lists the options from top to bottom in the order they are added
		menu.createMenuEntry(0)
			.setOption(option)
			.setType(MenuAction.RUNELITE)
			.onClick(e -> action.run());
	}

	private void update(String tag, int itemId, Consumer<ItemRule> change) {
		LayoutRules rules = ruleStore.load(tag);
		ItemRule rule = rules.getItems().computeIfAbsent(itemId, id -> new ItemRule());
		change.accept(rule);
		if (rule.isDefault()) {
			rules.getItems().remove(itemId);
		}
		ruleStore.save(tag, rules);
	}

	private void promptQuantity(String tag, int itemId, QuantityCompare compare) {
		String name = itemManager.getItemComposition(itemId).getName();
		chatboxPanelManager.openTextInput("Highlight " + name + " unless the stack is " + compare.getLabel() + ":")
			.addCharValidator(c -> "0123456789kmb".indexOf(Character.toLowerCase(c)) != -1)
			.onDone((Consumer<String>) input -> clientThread.invoke(() -> setQuantity(tag, itemId, compare, input)))
			.build();
	}

	private void setQuantity(String tag, int itemId, QuantityCompare compare, String input) {
		long quantity;
		try {
			quantity = QuantityFormatter.parseQuantity(input);
		} catch (ParseException e) {
			return;
		}

		update(tag, itemId, rule -> {
			rule.setCompare(compare);
			rule.setQuantity((int) Math.min(quantity, Integer.MAX_VALUE));
		});
	}
}
