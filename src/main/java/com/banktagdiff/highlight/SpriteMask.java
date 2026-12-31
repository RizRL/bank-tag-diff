package com.banktagdiff.highlight;

/**
 * Pixel operations on item sprites, given as rows of ARGB values.
 */
final class SpriteMask {
	private SpriteMask() {
	}

	/** Which pixels are not fully transparent. */
	static boolean[] opaque(int[] pixels) {
		boolean[] mask = new boolean[pixels.length];
		for (int i = 0; i < pixels.length; ++i) {
			mask[i] = pixels[i] >>> 24 != 0;
		}
		return mask;
	}

	/** Thickens a mask by the given number of pixels up, down, left and right. */
	static boolean[] dilate(boolean[] mask, int width, int radius) {
		boolean[] result = mask.clone();
		int height = mask.length / width;
		for (int i = 0; i < mask.length; ++i) {
			if (!mask[i]) {
				continue;
			}

			int x = i % width;
			int y = i / width;
			for (int offset = 1; offset <= radius; ++offset) {
				if (x >= offset) {
					result[i - offset] = true;
				}
				if (x + offset < width) {
					result[i + offset] = true;
				}
				if (y >= offset) {
					result[i - offset * width] = true;
				}
				if (y + offset < height) {
					result[i + offset * width] = true;
				}
			}
		}
		return result;
	}

	/**
	 * Colors the pixels which are in the mask, or those outside it when inverted. Pixels which differ between the two
	 * sprites are left clear, so that the stack size drawn on an item stays readable.
	 *
	 * @param plain    the item sprite without its stack size
	 * @param numbered the item sprite with its stack size
	 */
	static int[] paint(boolean[] mask, boolean invert, int argb, int[] plain, int[] numbered) {
		int[] pixels = new int[mask.length];
		for (int i = 0; i < mask.length; ++i) {
			if (mask[i] != invert && plain[i] == numbered[i]) {
				pixels[i] = argb;
			}
		}
		return pixels;
	}
}
