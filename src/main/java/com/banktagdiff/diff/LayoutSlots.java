package com.banktagdiff.diff;

import java.util.HashSet;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;

/**
 * Where the player's equipment and inventory sit in the default bank tag layout. This mirrors the "Default" auto layout
 * of the core Bank Tags plugin: equipment in the left three columns, inventory in the right four, quiver ammo beside
 * the helmet and rune pouch runes below the equipment.
 */
public final class LayoutSlots {
	public static final int ROW_WIDTH = 8;
	public static final int INVENTORY_SIZE = 28;
	public static final int INVENTORY_WIDTH = 4;
	public static final int INVENTORY_ROWS = INVENTORY_SIZE / INVENTORY_WIDTH;
	/** The first column of the inventory. */
	public static final int INVENTORY_COLUMN = 4;
	public static final int QUIVER_POSITION = 2;
	/** The first of the rune pouch positions, which are side by side. */
	public static final int RUNE_POUCH_POSITION = 40;
	public static final int RUNE_POUCH_SIZE = 4;

	private LayoutSlots() {
	}

	public static int inventoryPosition(int inventorySlot) {
		return inventorySlot / INVENTORY_WIDTH * ROW_WIDTH + INVENTORY_COLUMN + inventorySlot % INVENTORY_WIDTH;
	}

	public static boolean isInventoryPosition(int position) {
		return position >= 0
				&& position < INVENTORY_ROWS * ROW_WIDTH
				&& position % ROW_WIDTH >= INVENTORY_COLUMN;
	}

	public static boolean isRunePouchPosition(int position) {
		return position >= RUNE_POUCH_POSITION && position < RUNE_POUCH_POSITION + RUNE_POUCH_SIZE;
	}

	/**
	 * The quiver and rune pouch positions which a layout uses as such. Without a quiver or rune pouch in the layout, or a
	 * rune in a rune pouch position, anything placed there is just an extra item which is not compared.
	 *
	 * @param layout      canonical item id at a layout position, or -1
	 * @param isQuiver    whether an item holds quiver ammo
	 * @param isRunePouch whether an item is a rune pouch
	 * @param isRune      whether an item can be stored in a rune pouch
	 */
	public static Set<Integer> storagePositions(IntUnaryOperator layout, IntPredicate isQuiver,
			IntPredicate isRunePouch, IntPredicate isRune) {
		boolean quiver = false;
		boolean runePouch = false;
		for (int position = 0; position < INVENTORY_ROWS * ROW_WIDTH; ++position) {
			int itemId = isMapped(position) ? layout.applyAsInt(position) : -1;
			if (itemId > -1) {
				quiver |= isQuiver.test(itemId);
				runePouch |= isRunePouch.test(itemId);
			}
		}

		Set<Integer> positions = new HashSet<>();
		if (quiver) {
			positions.add(QUIVER_POSITION);
		}
		if (runePouch) {
			for (int position = RUNE_POUCH_POSITION; position < RUNE_POUCH_POSITION + RUNE_POUCH_SIZE; ++position) {
				int itemId = layout.applyAsInt(position);
				if (itemId > -1 && isRune.test(itemId)) {
					positions.add(position);
				}
			}
		}
		return positions;
	}

	/** @return whether a position is an equipment or inventory slot */
	public static boolean isMapped(int position) {
		if (isInventoryPosition(position)) {
			return true;
		}

		for (GearSlot gearSlot : GearSlot.values()) {
			if (gearSlot.getPosition() == position) {
				return true;
			}
		}
		return false;
	}
}
