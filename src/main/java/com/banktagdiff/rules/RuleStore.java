package com.banktagdiff.rules;

import com.banktagdiff.BankTagDiffConfig;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Text;

/**
 * Persists the settings of each tag tab's layout, as one JSON config value per layout. Keeping them in the config means
 * that they belong to the RuneLite profile and are carried by its cloud sync, as Bank Tags' own layouts are.
 * <p>
 * Only used on the client thread.
 */
@Slf4j
@Singleton
public class RuleStore {
	private static final String RULES_PREFIX = "rules_";

	@Inject
	private ConfigManager configManager;

	@Inject
	private Gson gson;

	@Inject
	private ChatMessageManager chatMessageManager;

	@Inject
	private BankTagDiffConfig config;

	/** The profile in use. Read by whichever thread posts config changes. */
	private volatile long profileId;

	/** To be called at start up and after each profile switch. */
	public void loadProfile() {
		profileId = configManager.getProfile().getId();
	}

	/** @return false during a switch to another profile, until it has been loaded */
	public boolean isCurrentProfile() {
		return configManager.getProfile().getId() == profileId;
	}

	public boolean isEnabled(String tag) {
		return get(tag).isEnabled();
	}

	/** @return the settings of a tag tab, as a new object each time */
	public LayoutRules get(String tag) {
		String json = configManager.getConfiguration(BankTagDiffConfig.GROUP, key(tag));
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

	/** Applies a change to the settings of a tag tab and saves them. */
	public void update(String tag, Consumer<LayoutRules> change) {
		LayoutRules rules = get(tag);
		change.accept(rules);
		save(tag, rules);
	}

	/** Turns highlighting on or off for a tag tab, and says so in the chat if wanted. */
	public void setEnabled(String tag, boolean enabled) {
		update(tag, rules -> rules.setEnabled(enabled));

		if (config.chatMessages()) {
			chatMessageManager.queue(QueuedMessage.builder()
					.type(ChatMessageType.CONSOLE)
					.value("Diff highlight " + (enabled ? "enabled" : "disabled") + " for tag tab '" + tag + "'.")
					.build());
		}
	}

	public void updateItem(String tag, int itemId, Consumer<ItemRule> change) {
		update(tag, rules -> changeItem(rules, itemId, change));
	}

	/** Choosing what the tag tab already does removes the item's override, so that it follows the tab again. */
	public void setCarried(String tag, int itemId, boolean carried) {
		update(tag, rules -> changeItem(rules, itemId,
				rule -> rule.setCarried(carried == rules.isGearInInventory() ? null : carried)));
	}

	public void clearItem(String tag, int itemId) {
		update(tag, rules -> rules.getItems().remove(itemId));
	}

	public void setIgnored(String tag, int position, boolean ignored) {
		setIgnored(tag, Collections.singleton(position), ignored);
	}

	public void setIgnored(String tag, Set<Integer> positions, boolean ignored) {
		update(tag, rules -> {
			if (ignored) {
				rules.getIgnoredPositions().addAll(positions);
			} else {
				rules.getIgnoredPositions().removeAll(positions);
			}
		});
	}

	/** Drops settings which no longer apply to the saved layout. */
	public void prune(String tag, int[] layout, IntUnaryOperator canonicalize) {
		LayoutRules rules = get(tag);
		if (rules.prune(layout, canonicalize)) {
			save(tag, rules);
		}
	}

	/**
	 * Follows Bank Tags renaming or deleting a tag tab, going by how its list of tabs changed. Bank Tags does either to
	 * one tab at a time, so any other change is left alone.
	 */
	public void onTabsChanged(String oldTabs, String newTabs) {
		if (oldTabs == null || newTabs == null) {
			return;
		}

		Set<String> removed = tabs(oldTabs);
		Set<String> added = tabs(newTabs);
		Set<String> kept = new HashSet<>(removed);
		kept.retainAll(added);
		removed.removeAll(kept);
		added.removeAll(kept);
		if (removed.size() != 1 || added.size() > 1) {
			return;
		}

		String oldName = removed.iterator().next();
		String json = configManager.getConfiguration(BankTagDiffConfig.GROUP, key(oldName));
		if (json == null) {
			// nothing to move, and anything under the new name may have arrived with it from another computer
			return;
		}

		if (!added.isEmpty()) {
			configManager.setConfiguration(BankTagDiffConfig.GROUP, key(added.iterator().next()), json);
		}
		configManager.unsetConfiguration(BankTagDiffConfig.GROUP, key(oldName));
	}

	private void save(String tag, LayoutRules rules) {
		if (rules.isDefault()) {
			configManager.unsetConfiguration(BankTagDiffConfig.GROUP, key(tag));
		} else {
			configManager.setConfiguration(BankTagDiffConfig.GROUP, key(tag), gson.toJson(rules));
		}
	}

	/** Changes the rule of one item, creating it if needed and dropping it if it no longer does anything. */
	private static void changeItem(LayoutRules rules, int itemId, Consumer<ItemRule> change) {
		ItemRule rule = rules.getItems().computeIfAbsent(itemId, id -> new ItemRule());
		change.accept(rule);
		if (rule.isDefault()) {
			rules.getItems().remove(itemId);
		}
	}

	private static Set<String> tabs(String csv) {
		return Text.fromCSV(csv).stream().map(Text::standardize).collect(Collectors.toSet());
	}

	private static String key(String tag) {
		return RULES_PREFIX + Text.standardize(tag);
	}
}
