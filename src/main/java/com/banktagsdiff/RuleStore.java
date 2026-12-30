package com.banktagsdiff;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Text;

/**
 * Persists which tag tabs are highlighted, and the settings of each.
 */
@Slf4j
@Singleton
class RuleStore {
	private static final String RULES_PREFIX = "rules_";

	@Inject
	private ConfigManager configManager;

	@Inject
	private Gson gson;

	boolean isEnabled(String tag) {
		String name = Text.standardize(tag);
		return enabledTabs().stream()
			.anyMatch(enabled -> Text.standardize(enabled).equals(name));
	}

	void setEnabled(String tag, boolean enabled) {
		String name = Text.standardize(tag);
		List<String> tabs = new ArrayList<>(enabledTabs());
		tabs.removeIf(tab -> Text.standardize(tab).equals(name));
		if (enabled) {
			tabs.add(name);
		}
		configManager.setConfiguration(BankTagsDiffConfig.GROUP, BankTagsDiffConfig.ENABLED_TABS, Text.toCSV(tabs));
	}

	/** Not a config item, as it is edited from the side panel and menus. */
	private List<String> enabledTabs() {
		String csv = configManager.getConfiguration(BankTagsDiffConfig.GROUP, BankTagsDiffConfig.ENABLED_TABS);
		return csv == null ? Collections.emptyList() : Text.fromCSV(csv);
	}

	LayoutRules load(String tag) {
		String json = configManager.getConfiguration(BankTagsDiffConfig.GROUP, key(tag));
		if (json != null) {
			try {
				LayoutRules rules = gson.fromJson(json, LayoutRules.class);
				if (rules != null) {
					return rules;
				}
			} catch (JsonParseException e) {
				log.warn("Ignoring unreadable rules for tag tab {}", tag, e);
			}
		}
		return new LayoutRules();
	}

	/** Loads the settings of a tag tab, applies a change to them and saves them. */
	void update(String tag, Consumer<LayoutRules> change) {
		LayoutRules rules = load(tag);
		change.accept(rules);
		if (rules.isDefault()) {
			configManager.unsetConfiguration(BankTagsDiffConfig.GROUP, key(tag));
		} else {
			configManager.setConfiguration(BankTagsDiffConfig.GROUP, key(tag), gson.toJson(rules));
		}
	}

	void updateItem(String tag, int itemId, Consumer<ItemRule> change) {
		update(tag, rules -> {
			ItemRule rule = rules.getItems().computeIfAbsent(itemId, id -> new ItemRule());
			change.accept(rule);
			if (rule.isDefault()) {
				rules.getItems().remove(itemId);
			}
		});
	}

	/** Choosing what the tag tab already does removes the item's override, so that it follows the tab again. */
	void setCarried(String tag, int itemId, boolean carried) {
		update(tag, rules -> {
			ItemRule rule = rules.getItems().computeIfAbsent(itemId, id -> new ItemRule());
			rule.setCarried(carried == rules.isGearInInventory() ? null : carried);
			if (rule.isDefault()) {
				rules.getItems().remove(itemId);
			}
		});
	}

	void clearItem(String tag, int itemId) {
		update(tag, rules -> rules.getItems().remove(itemId));
	}

	void setIgnored(String tag, int position, boolean ignored) {
		update(tag, rules -> {
			if (ignored) {
				rules.getIgnoredPositions().add(position);
			} else {
				rules.getIgnoredPositions().remove(position);
			}
		});
	}

	private static String key(String tag) {
		return RULES_PREFIX + Text.standardize(tag);
	}
}
