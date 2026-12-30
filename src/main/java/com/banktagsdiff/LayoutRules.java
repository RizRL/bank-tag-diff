package com.banktagsdiff;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.Data;

/**
 * The saved settings of one tag tab.
 */
@Data
class LayoutRules {
	private boolean checkEquipment = true;
	private boolean checkInventory = true;
	/** Accept a gear item which is carried instead of worn, unless the item's own rule says otherwise. */
	private boolean gearInInventory;
	/** Keyed by canonical item id, so that rules follow an item when it is dragged. */
	private Map<Integer, ItemRule> items = new HashMap<>();
	/** Layout positions which are never highlighted. */
	private Set<Integer> ignoredPositions = new HashSet<>();

	/** @return whether a gear item may be carried instead of worn */
	boolean mayBeCarried(int itemId) {
		ItemRule rule = items.get(itemId);
		return rule == null || rule.getCarried() == null ? gearInInventory : rule.getCarried();
	}

	boolean isDefault() {
		return checkEquipment && checkInventory && !gearInInventory && items.isEmpty() && ignoredPositions.isEmpty();
	}
}
