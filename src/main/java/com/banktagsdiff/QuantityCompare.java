package com.banktagsdiff;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
enum QuantityCompare {
	AT_LEAST("at least"),
	AT_MOST("at most"),
	EXACTLY("exactly");

	private final String label;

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
