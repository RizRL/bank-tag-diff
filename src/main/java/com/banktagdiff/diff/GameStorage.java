package com.banktagdiff.diff;

import java.util.Arrays;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.EnumID;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ParamID;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.plugins.banktags.tabs.Layout;

/**
 * The contents of the rune pouch and quiver, and which layout positions stand
 * for them.
 * <p>
 * Only used on the client thread.
 */
@Singleton
public class GameStorage {
	private static final int[] RUNE_VARBITS = {
			VarbitID.RUNE_POUCH_TYPE_1, VarbitID.RUNE_POUCH_TYPE_2, VarbitID.RUNE_POUCH_TYPE_3,
			VarbitID.RUNE_POUCH_TYPE_4, VarbitID.RUNE_POUCH_TYPE_5, VarbitID.RUNE_POUCH_TYPE_6 };
	private static final int[] AMOUNT_VARBITS = {
			VarbitID.RUNE_POUCH_QUANTITY_1, VarbitID.RUNE_POUCH_QUANTITY_2, VarbitID.RUNE_POUCH_QUANTITY_3,
			VarbitID.RUNE_POUCH_QUANTITY_4, VarbitID.RUNE_POUCH_QUANTITY_5, VarbitID.RUNE_POUCH_QUANTITY_6 };

	@Inject
	private Client client;

	@Inject
	private ItemManager itemManager;

	/** @return the quiver and rune pouch positions which a layout uses as such */
	public Set<Integer> positions(Layout layout) {
		return LayoutSlots.storagePositions(
				position -> {
					int itemId = layout.getItemAtPos(position);
					return itemId > -1 ? itemManager.canonicalize(itemId) : -1;
				},
				this::isQuiver,
				GameStorage::isRunePouch,
				this::isRune);
	}

	/** @return the runes in the rune pouch, or null if no rune pouch is carried */
	public Item[] runes() {
		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		if (inventory == null || Arrays.stream(inventory.getItems()).noneMatch(item -> isRunePouch(item.getId()))) {
			return null;
		}

		Item[] runes = new Item[RUNE_VARBITS.length];
		for (int i = 0; i < runes.length; ++i) {
			int runeId = client.getVarbitValue(RUNE_VARBITS[i]);
			int amount = client.getVarbitValue(AMOUNT_VARBITS[i]);
			if (runeId > 0 && amount > 0) {
				runes[i] = new Item(client.getEnum(EnumID.RUNEPOUCH_RUNE).getIntValue(runeId), amount);
			}
		}
		return runes;
	}

	/**
	 * @return the ammo in the quiver, or null if it is empty or no quiver is worn
	 *         or carried
	 */
	public Item quiverAmmo() {
		int itemId = client.getVarpValue(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO);
		int amount = client.getVarpValue(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT);
		return itemId > 0 && amount > 0 && hasQuiver() ? new Item(itemId, amount) : null;
	}

	/**
	 * @return whether a var change may have changed the contents of the rune pouch
	 *         or quiver
	 */
	public static boolean isContentsChange(VarbitChanged event) {
		int varbit = event.getVarbitId();
		if (varbit == -1) {
			return event.getVarpId() == VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO
					|| event.getVarpId() == VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT;
		}
		return Arrays.stream(RUNE_VARBITS).anyMatch(id -> id == varbit)
				|| Arrays.stream(AMOUNT_VARBITS).anyMatch(id -> id == varbit);
	}

	private boolean hasQuiver() {
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		Item cape = worn == null ? null : worn.getItem(EquipmentInventorySlot.CAPE.getSlotIdx());
		if (cape != null && cape.getId() > -1 && isQuiver(cape.getId())) {
			return true;
		}

		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		return inventory != null && Arrays.stream(inventory.getItems())
				.anyMatch(item -> item.getId() > -1 && isQuiver(item.getId()));
	}

	private boolean isQuiver(int itemId) {
		return itemManager.getItemComposition(itemId).getIntValue(ParamID.QUIVER_AMMO_AVAILABLE) == 1;
	}

	private static boolean isRunePouch(int itemId) {
		return ItemVariationMapping.getVariations(ItemID.BH_RUNE_POUCH).contains(itemId)
				|| ItemVariationMapping.getVariations(ItemID.DIVINE_RUNE_POUCH).contains(itemId);
	}

	private boolean isRune(int itemId) {
		return Arrays.stream(client.getEnum(EnumID.RUNEPOUCH_RUNE).getIntVals()).anyMatch(id -> id == itemId);
	}
}
