package com.banktagdiff.diff;

/**
 * Where the player's equipment and inventory sit in the default bank tag layout. This mirrors the "Default" auto layout
 * of the core Bank Tags plugin: equipment in the left three columns, inventory in the right four.
 */
public final class LayoutSlots {
	public static final int ROW_WIDTH = 8;
	public static final int INVENTORY_SIZE = 28;
	public static final int INVENTORY_WIDTH = 4;
	public static final int INVENTORY_ROWS = INVENTORY_SIZE / INVENTORY_WIDTH;
	/** The first column of the inventory. */
	public static final int INVENTORY_COLUMN = 4;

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
