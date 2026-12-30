package com.banktagsdiff;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.Data;

/**
 * The saved rules of one tag tab.
 */
@Data
class LayoutRules {
	/** Keyed by canonical item id, so that rules follow an item when it is dragged. */
	private Map<Integer, ItemRule> items = new HashMap<>();
	/** Layout positions which are never highlighted. */
	private Set<Integer> ignoredPositions = new HashSet<>();

	boolean isEmpty() {
		return items.isEmpty() && ignoredPositions.isEmpty();
	}
}
