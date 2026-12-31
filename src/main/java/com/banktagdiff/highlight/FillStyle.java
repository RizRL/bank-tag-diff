package com.banktagdiff.highlight;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum FillStyle {
	BOX("Box"),
	BACKGROUND("Background Only"),
	ITEM_SILHOUETTE("Item Silhouette");

	private final String label;

	@Override
	public String toString() {
		return label;
	}
}
