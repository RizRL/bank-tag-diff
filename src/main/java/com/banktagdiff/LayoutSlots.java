package com.banktagdiff;

/**
 * Where the player's equipment and inventory sit in the default bank tag
 * layout. This mirrors the "Default" auto
 * layout of the core Bank Tags plugin: equipment in the left three columns,
 * inventory in the right four.
 */
final class LayoutSlots {
	static final int INVENTORY_SIZE = 28;

	private static final int ROW_WIDTH = 8;
	private static final int INVENTORY_WIDTH = 4;
	private static final int INVENTORY_COLUMN = 4;

	private LayoutSlots() {
	}

	static int inventoryPosition(int inventorySlot) {
		return inventorySlot / INVENTORY_WIDTH * ROW_WIDTH + INVENTORY_COLUMN + inventorySlot % INVENTORY_WIDTH;
	}

	static boolean isInventoryPosition(int position) {
		return position >= 0
				&& position < INVENTORY_SIZE / INVENTORY_WIDTH * ROW_WIDTH
				&& position % ROW_WIDTH >= INVENTORY_COLUMN;
	}

	static boolean isMapped(int position) {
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
