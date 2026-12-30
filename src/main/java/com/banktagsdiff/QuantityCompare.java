package com.banktagsdiff;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
enum QuantityCompare {
	AT_LEAST("at least", "\u2265"),
	AT_MOST("at most", "\u2264"),
	EXACTLY("exactly", "=");

	private final String label;
	/** Shown on the slot in the side panel. */
	private final String symbol;

	boolean test(int actual, int wanted) {
		switch (this) {
			case AT_LEAST:
				return actual >= wanted;
			case AT_MOST:
				return actual <= wanted;
			default:
				return actual == wanted;
		}
	}
}
