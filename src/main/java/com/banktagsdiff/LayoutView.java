package com.banktagsdiff;

import java.util.Map;
import lombok.Value;

/**
 * What the side panel shows of the open tag tab. Built on the client thread and compared by value, so that the panel
 * is only rebuilt when something it shows has changed.
 */
@Value
class LayoutView {
	String tag;
	boolean hasLayout;
	boolean enabled;
	LayoutRules rules;
	/** The layout items in equipment and inventory positions, keyed by position. */
	Map<Integer, SlotItem> items;

	@Value
	static class SlotItem {
		/** Canonical item id. */
		int itemId;
		String name;

		boolean isDosed() {
			return Doses.of(name) != -1;
		}
	}
}
