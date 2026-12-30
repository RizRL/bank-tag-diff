package com.banktagsdiff;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum HighlightStyle {
	OUTLINE("Item outline"),
	BOX("Box"),
	FILL("Fill");

	private final String label;

	@Override
	public String toString() {
		return label;
	}
}
