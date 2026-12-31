package com.banktagdiff.diff;

import com.banktagdiff.rules.ItemRule;
import com.banktagdiff.rules.LayoutRules;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.stream.IntStream;
import lombok.Builder;
import lombok.Value;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;

/**
 * Finds the layout positions whose item is not in the matching equipment or inventory slot, quiver or rune pouch. Items
 * which the rules allow to be elsewhere in the inventory are only highlighted if they are not there either.
 */
@Builder
public class DiffCalculator {
	private static final Item[] NO_ITEMS = new Item[0];
	/** Owner of an inventory slot which no claim counts for yet. */
	private static final int FREE = -1;
	/** Owner of an inventory slot which already matches its own layout slot. */
	private static final int TAKEN = -2;
	/** Home of a claim for gear, which has no matching inventory slot. */
	private static final int NO_HOME = -1;

	/** Item id at a layout position, or -1. */
	private final IntUnaryOperator layout;
	/** Maps noted, placeholder and worn item ids to the base item id. */
	private final IntUnaryOperator canonicalize;
	/** Maps an item id to the id shared by all of its variations. */
	private final IntUnaryOperator variation;
	/** The doses in an item's name, or -1. */
	private final IntUnaryOperator doses;
	private final LayoutRules rules;
	/** The quiver and rune pouch positions to compare, from {@link LayoutSlots#storagePositions}. */
	@Builder.Default
	private final Set<Integer> storagePositions = Collections.emptySet();

	/** A layout item which any free inventory slot can satisfy. */
	@Value
	private static class Claim {
		int position;
		/** Canonical item id. */
		int wanted;
		/** The inventory slot matching the position, or NO_HOME. */
		int home;
	}

	/**
	 * @param equipment worn items, or null if nothing is worn
	 * @param inventory inventory items, or null if the inventory is empty
	 * @param runes     rune pouch contents, or null if no rune pouch is carried
	 * @param ammo      quiver ammo, or null if it is empty or no quiver is worn or carried
	 */
	public Set<Integer> mismatches(Item[] equipment, Item[] inventory, Item[] runes, Item ammo) {
		Set<Integer> mismatches = new HashSet<>();
		Item[] held = inventory == null ? NO_ITEMS : inventory;
		// the index of the claim each inventory slot counts for, or FREE or TAKEN
		int[] owners = new int[LayoutSlots.INVENTORY_SIZE];
		Arrays.fill(owners, FREE);
		List<Claim> claims = new ArrayList<>();

		if (rules.isCheckInventory()) {
			checkInventory(held, owners, claims, mismatches);
			checkRunePouch(runes == null ? NO_ITEMS : runes, mismatches);
		}
		// gear claims after the inventory, so that an item the inventory layout needs is not counted as gear
		if (rules.isCheckEquipment()) {
			checkEquipment(equipment == null ? NO_ITEMS : equipment, claims, mismatches);
			checkQuiver(new Item[] { ammo }, claims, mismatches);
		}

		for (int index = 0; index < claims.size(); ++index) {
			if (!claim(index, claims, held, owners, new boolean[owners.length])) {
				mismatches.add(claims.get(index).getPosition());
			}
		}

		return mismatches;
	}

	private void checkInventory(Item[] held, int[] owners, List<Claim> claims, Set<Integer> mismatches) {
		for (int slot = 0; slot < LayoutSlots.INVENTORY_SIZE; ++slot) {
			int position = LayoutSlots.inventoryPosition(slot);
			int wanted = wantedAt(position);
			if (wanted == -1) {
				continue;
			}

			ItemRule rule = rules.getItems().get(wanted);
			if (rule != null && rule.isAnySlot()) {
				claims.add(new Claim(position, wanted, slot));
			} else if (matches(wanted, held, slot)) {
				owners[slot] = TAKEN;
			} else {
				mismatches.add(position);
			}
		}

		// items already in their own slot claim first, so that a shortage highlights the slots which are not filled
		claims.sort(Comparator.comparing(claim -> !matches(claim.getWanted(), held, claim.getHome())));
	}

	private void checkEquipment(Item[] worn, List<Claim> claims, Set<Integer> mismatches) {
		for (GearSlot gearSlot : GearSlot.values()) {
			int position = gearSlot.getPosition();
			int wanted = wantedAt(position);
			if (wanted == -1 || matches(wanted, worn, gearSlot.getSlot().getSlotIdx())) {
				continue;
			}

			missingGear(position, wanted, claims, mismatches);
		}
	}

	private void checkQuiver(Item[] ammo, List<Claim> claims, Set<Integer> mismatches) {
		int position = LayoutSlots.QUIVER_POSITION;
		if (!storagePositions.contains(position)) {
			return;
		}

		int wanted = wantedAt(position);
		if (wanted != -1 && !matches(wanted, ammo, 0)) {
			missingGear(position, wanted, claims, mismatches);
		}
	}

	/** Gear which is not equipped may still be allowed in the inventory. */
	private void missingGear(int position, int wanted, List<Claim> claims, Set<Integer> mismatches) {
		if (rules.mayBeCarried(wanted)) {
			claims.add(new Claim(position, wanted, NO_HOME));
		} else {
			mismatches.add(position);
		}
	}

	/** Runes may be in the pouch in any order. */
	private void checkRunePouch(Item[] runes, Set<Integer> mismatches) {
		for (int position : storagePositions) {
			if (!LayoutSlots.isRunePouchPosition(position)) {
				continue;
			}

			int wanted = wantedAt(position);
			if (wanted != -1 && IntStream.range(0, runes.length).noneMatch(slot -> matches(wanted, runes, slot))) {
				mismatches.add(position);
			}
		}
	}

	/**
	 * Finds an inventory item for a claim, so that each held item counts once. Earlier claims are moved to other items
	 * where that makes room, as variation and dose rules let layout items accept overlapping sets.
	 */
	private boolean claim(int index, List<Claim> claims, Item[] held, int[] owners, boolean[] visited) {
		Claim claim = claims.get(index);

		// the matching slot is tried first, then the rest in order
		for (int i = -1; i < owners.length; ++i) {
			int slot = i == -1 ? claim.getHome() : i;
			if (slot == NO_HOME || visited[slot] || owners[slot] == TAKEN || !matches(claim.getWanted(), held, slot)) {
				continue;
			}

			visited[slot] = true;
			if (owners[slot] == FREE || claim(owners[slot], claims, held, owners, visited)) {
				owners[slot] = index;
				return true;
			}
		}
		return false;
	}

	/** @return the canonical id of the item to compare at a position, or -1 if there is nothing to compare */
	private int wantedAt(int position) {
		int wanted = layout.applyAsInt(position);
		if (wanted <= -1 || wanted == ItemID.BANK_FILLER || rules.getIgnoredPositions().contains(position)) {
			return -1;
		}
		return canonicalize.applyAsInt(wanted);
	}

	private boolean matches(int wanted, Item[] items, int slot) {
		Item item = slot < items.length ? items[slot] : null;
		if (item == null || item.getId() <= -1) {
			return false;
		}

		int actual = canonicalize.applyAsInt(item.getId());
		ItemRule rule = rules.getItems().get(wanted);

		if (actual != wanted
				&& (rule == null || !rule.isVariations()
						|| variation.applyAsInt(actual) != variation.applyAsInt(wanted))) {
			return false;
		}
		if (rule == null) {
			return true;
		}

		if (rule.getCompare() != null && !rule.getCompare().test(item.getQuantity(), rule.getQuantity())) {
			return false;
		}
		// a variation without a number, such as uncharged jewellery, has no doses
		return rule.getDoseCompare() == null
				|| rule.getDoseCompare().test(Math.max(0, doses.applyAsInt(actual)), rule.getDoses());
	}
}
