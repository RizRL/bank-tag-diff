package com.banktagdiff.rules;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import lombok.Data;
import net.runelite.api.gameval.ItemID;

/**
 * The saved settings of one tag tab's layout, stored as JSON.
 */
@Data
public class LayoutRules {
	/** Whether the layout is highlighted at all. */
	private boolean enabled;
	private boolean checkEquipment = true;
	private boolean checkInventory = true;
	/** Accept a gear item which is carried instead of worn, unless the item's own rule says otherwise. */
	private boolean gearInInventory;
	/** Keyed by canonical item id, so that rules follow an item when it is dragged. */
	private Map<Integer, ItemRule> items = new HashMap<>();
	/** Layout positions which are never highlighted. */
	private Set<Integer> ignoredPositions = new HashSet<>();

	/** @return whether a gear item may be carried instead of worn */
	public boolean mayBeCarried(int itemId) {
		ItemRule rule = items.get(itemId);
		return rule == null || rule.getCarried() == null ? gearInInventory : rule.getCarried();
	}

	public boolean isDefault() {
		return !enabled && checkEquipment && checkInventory && !gearInInventory && items.isEmpty()
				&& ignoredPositions.isEmpty();
	}

	/**
	 * Drops the settings of slots which are now empty, and of items which are no longer in the layout. A layout without
	 * any items is left alone, as Bank Tags saves one before filling it when a layout is turned on.
	 *
	 * @param layout       the saved item id of each layout position, or -1
	 * @param canonicalize maps an item id to the id which rules are keyed by
	 * @return whether anything was dropped
	 */
	public boolean prune(int[] layout, IntUnaryOperator canonicalize) {
		Set<Integer> positions = new HashSet<>();
		Set<Integer> itemIds = new HashSet<>();
		for (int position = 0; position < layout.length; ++position) {
			if (layout[position] > -1 && layout[position] != ItemID.BANK_FILLER) {
				positions.add(position);
				itemIds.add(canonicalize.applyAsInt(layout[position]));
			}
		}
		if (positions.isEmpty()) {
			return false;
		}

		// both must run, so no short circuit
		return ignoredPositions.retainAll(positions) | items.keySet().retainAll(itemIds);
	}
}
