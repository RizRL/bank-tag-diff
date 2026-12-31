package com.banktagdiff.rules;

import lombok.Data;

/**
 * How a layout item is compared with the item the player holds.
 */
@Data
public class ItemRule {
	/** Accept any variation of the item, such as another charge or dose. */
	private boolean variations;
	/** Accept the item in any inventory slot, instead of only the matching one. */
	private boolean anySlot;
	/** Whether this item as gear may be carried instead of worn, or null to follow the tag tab's setting. */
	private Boolean carried;
	/** Null when the stack size is not checked. */
	private QuantityCompare compare;
	private int quantity;
	/** Null when the doses are not checked. Only set together with variations. */
	private QuantityCompare doseCompare;
	private int doses;

	/** A dose check only means something while other doses are accepted, so it is dropped with the variations. */
	public void setVariations(boolean variations) {
		this.variations = variations;
		if (!variations) {
			doseCompare = null;
		}
	}

	public void requireStack(QuantityCompare compare, int quantity) {
		this.compare = compare;
		this.quantity = quantity;
	}

	public void requireDoses(QuantityCompare compare, int doses) {
		variations = true;
		doseCompare = compare;
		this.doses = doses;
	}

	public boolean isDefault() {
		return !variations && !anySlot && carried == null && compare == null && doseCompare == null;
	}
}
