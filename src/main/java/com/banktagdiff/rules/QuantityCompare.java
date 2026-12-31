package com.banktagdiff.rules;

import java.text.ParseException;
import java.util.List;
import java.util.OptionalInt;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.client.util.QuantityFormatter;

@Getter
@RequiredArgsConstructor
public enum QuantityCompare {
	AT_LEAST("at least", "\u2265"),
	AT_MOST("at most", "\u2264"),
	EXACTLY("exactly", "=");

	/** The comparisons offered for doses. */
	public static final List<QuantityCompare> FOR_DOSES = List.of(AT_LEAST, AT_MOST);

	private final String label;
	/** Shown on the slot in the side panel. */
	private final String symbol;

	public boolean test(int actual, int wanted) {
		switch (this) {
			case AT_LEAST:
				return actual >= wanted;
			case AT_MOST:
				return actual <= wanted;
			default:
				return actual == wanted;
		}
	}

	/**
	 * Reads a number entered for a comparison, such as "10k".
	 *
	 * @return the number, capped at the largest int, or empty if it is negative or not a number
	 */
	public static OptionalInt parseQuantity(String input) {
		try {
			long number = QuantityFormatter.parseQuantity(input.trim());
			return number < 0 ? OptionalInt.empty() : OptionalInt.of((int) Math.min(number, Integer.MAX_VALUE));
		} catch (ParseException e) {
			return OptionalInt.empty();
		}
	}
}
