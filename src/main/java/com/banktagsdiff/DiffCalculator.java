package com.banktagsdiff;

import java.util.HashSet;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import lombok.Builder;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;

/**
 * Finds the layout positions whose item is not in the matching equipment or inventory slot.
 */
@Builder
class DiffCalculator {
	private static final Item[] NO_ITEMS = new Item[0];

	/** Item id at a layout position, or -1. */
	private final IntUnaryOperator layout;
	/** Maps noted, placeholder and worn item ids to the base item id. */
	private final IntUnaryOperator canonicalize;
	/** Maps an item id to the id shared by all of its variations. */
	private final IntUnaryOperator variation;
	private final LayoutRules rules;
	private final Set<GearSlot> ignoredGearSlots;
	private final boolean checkEquipment;
	private final boolean checkInventory;

	/**
	 * @param equipment worn items, or null if nothing is worn
	 * @param inventory inventory items, or null if the inventory is empty
	 */
	Set<Integer> mismatches(Item[] equipment, Item[] inventory) {
		Set<Integer> mismatches = new HashSet<>();

		if (checkEquipment) {
			Item[] worn = equipment == null ? NO_ITEMS : equipment;
			for (GearSlot gearSlot : GearSlot.values()) {
				if (!ignoredGearSlots.contains(gearSlot)) {
					check(gearSlot.getPosition(), worn, gearSlot.getSlot().getSlotIdx(), mismatches);
				}
			}
		}

		if (checkInventory) {
			Item[] held = inventory == null ? NO_ITEMS : inventory;
			for (int slot = 0; slot < LayoutSlots.INVENTORY_SIZE; ++slot) {
				check(LayoutSlots.inventoryPosition(slot), held, slot, mismatches);
			}
		}

		return mismatches;
	}

	private void check(int position, Item[] items, int slot, Set<Integer> mismatches) {
		int wanted = layout.applyAsInt(position);
		if (wanted <= -1 || wanted == ItemID.BANK_FILLER || rules.getIgnoredPositions().contains(position)) {
			return;
		}

		Item item = slot < items.length ? items[slot] : null;
		if (item == null || item.getId() <= -1 || !matches(canonicalize.applyAsInt(wanted), item)) {
			mismatches.add(position);
		}
	}

	private boolean matches(int wanted, Item item) {
		int actual = canonicalize.applyAsInt(item.getId());
		ItemRule rule = rules.getItems().get(wanted);

		if (actual != wanted
			&& (rule == null || !rule.isVariations() || variation.applyAsInt(actual) != variation.applyAsInt(wanted))) {
			return false;
		}

		return rule == null || rule.getCompare() == null || rule.getCompare().test(item.getQuantity(), rule.getQuantity());
	}
}
