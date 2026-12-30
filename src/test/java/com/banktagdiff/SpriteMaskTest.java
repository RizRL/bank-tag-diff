package com.banktagdiff;

import org.junit.Test;

import com.banktagdiff.SpriteMask;

import static org.junit.Assert.assertArrayEquals;

public class SpriteMaskTest {
	@Test
	public void dilatesInFourDirectionsWithoutWrapping() {
		boolean[] mask = {
				false, false, false,
				true, false, false,
				false, false, false,
		};
		assertArrayEquals(new boolean[] {
				true, false, false,
				true, true, false,
				true, false, false,
		}, SpriteMask.dilate(mask, 3, 1));
		assertArrayEquals(mask, SpriteMask.dilate(mask, 3, 0));
	}

	@Test
	public void paintsInsideOrOutsideTheShape() {
		boolean[] mask = SpriteMask.opaque(new int[] { 0xff000001, 0 });
		int[] sprite = { 0xff000001, 0 };
		assertArrayEquals(new int[] { 5, 0 }, SpriteMask.paint(mask, false, 5, sprite, sprite));
		assertArrayEquals(new int[] { 0, 5 }, SpriteMask.paint(mask, true, 5, sprite, sprite));
	}

	@Test
	public void leavesStackSizeClear() {
		boolean[] mask = { true, true };
		assertArrayEquals(new int[] { 5, 0 }, SpriteMask.paint(mask, false, 5, new int[] { 1, 1 }, new int[] { 1, 2 }));
	}
}
