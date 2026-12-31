package com.banktagdiff.ui;

import com.banktagdiff.diff.Doses;
import com.banktagdiff.rules.LayoutRules;
import java.util.Map;
import lombok.Value;

/**
 * What the side panel shows of the open tag tab. Built on the client thread and compared by value, so that the panel
 * is only rebuilt when something it shows has changed.
 */
@Value
public class LayoutView {
	String tag;
	/** The item Bank Tags shows on the tab. */
	int iconItemId;
	boolean hasLayout;
	LayoutRules rules;
	/** The layout items in equipment and inventory positions, keyed by position. */
	Map<Integer, SlotItem> items;

	@Value
	public static class SlotItem {
		/** Canonical item id. */
		int itemId;
		String name;
		boolean stackable;

		public boolean isDosed() {
			return Doses.of(name) != -1;
		}
	}
}
