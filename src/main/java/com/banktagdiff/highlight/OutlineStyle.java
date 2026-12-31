package com.banktagdiff.highlight;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum OutlineStyle {
	BOX("Box"),
	CORNER_BRACKETS("Corner Brackets"),
	ITEM_SILHOUETTE("Item Silhouette");

	private final String label;

	@Override
	public String toString() {
		return label;
	}
}
