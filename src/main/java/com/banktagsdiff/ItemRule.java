package com.banktagsdiff;

import lombok.Data;

/**
 * How a layout item is compared with the item the player holds.
 */
@Data
class ItemRule {
	/** Accept any variation of the item, such as another charge or dose. */
	private boolean variations;
	/** Null when the stack size is not checked. */
	private QuantityCompare compare;
	private int quantity;

	boolean isDefault() {
		return !variations && compare == null;
	}
}
