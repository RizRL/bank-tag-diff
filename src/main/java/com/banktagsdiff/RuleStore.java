package com.banktagsdiff;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Text;

/**
 * Persists which tag tabs are highlighted, and the rules of each.
 */
@Slf4j
@Singleton
class RuleStore {
	private static final String RULES_PREFIX = "rules_";

	@Inject
	private ConfigManager configManager;

	@Inject
	private BankTagsDiffConfig config;

	@Inject
	private Gson gson;

	boolean isEnabled(String tag) {
		String name = Text.standardize(tag);
		return Text.fromCSV(config.enabledTabs()).stream()
			.anyMatch(enabled -> Text.standardize(enabled).equals(name));
	}

	void setEnabled(String tag, boolean enabled) {
		String name = Text.standardize(tag);
		List<String> tabs = new ArrayList<>(Text.fromCSV(config.enabledTabs()));
		tabs.removeIf(tab -> Text.standardize(tab).equals(name));
		if (enabled) {
			tabs.add(name);
		}
		configManager.setConfiguration(BankTagsDiffConfig.GROUP, BankTagsDiffConfig.ENABLED_TABS, Text.toCSV(tabs));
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

	void save(String tag, LayoutRules rules) {
		if (rules.isEmpty()) {
			configManager.unsetConfiguration(BankTagsDiffConfig.GROUP, key(tag));
		} else {
			configManager.setConfiguration(BankTagsDiffConfig.GROUP, key(tag), gson.toJson(rules));
		}
	}

	private static String key(String tag) {
		return RULES_PREFIX + Text.standardize(tag);
	}
}
