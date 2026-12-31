package com.banktagdiff.diff;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the doses, or charges, which the game puts at the end of an item name, such as "Prayer potion(4)".
 */
public final class Doses {
	private static final Pattern SUFFIX = Pattern.compile("\\((\\d{1,6})\\)$");

	private Doses() {
	}

	/** @return the number of doses, or -1 if the name does not end in one */
	public static int of(String name) {
		Matcher matcher = SUFFIX.matcher(name);
		return matcher.find() ? Integer.parseInt(matcher.group(1)) : -1;
	}
}
