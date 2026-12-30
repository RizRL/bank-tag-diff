package com.banktagdiff;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.AsyncBufferedImage;

/**
 * Builds and caches the highlight images which follow the shape of an item.
 * Only used on the client thread.
 */
@Singleton
class HighlightImages {
	@Inject
	private ItemManager itemManager;

	/**
	 * Keyed by everything an image depends on, so that it never has to be cleared
	 * when the config changes.
	 */
	private final Cache<List<Object>, BufferedImage> images = CacheBuilder.newBuilder()
			.maximumSize(200)
			.build();

	BufferedImage outline(int itemId, int quantity, int width, Color color) {
		int argb = color.getRGB();
		List<Object> key = List.of(itemId, quantity, OutlineStyle.ITEM_SILHOUETTE, width, argb);
		BufferedImage image = images.getIfPresent(key);
		if (image == null) {
			BufferedImage outline = itemManager.getItemOutline(itemId, quantity, Color.WHITE);
			image = create(itemId, quantity, outline, width - 1, false, argb);
			images.put(key, image);
		}
		return image;
	}

	/**
	 * @param style either of the styles which follow the shape of the item
	 */
	BufferedImage fill(int itemId, int quantity, FillStyle style, Color color) {
		int argb = color.getRGB();
		List<Object> key = List.of(itemId, quantity, style, argb);
		BufferedImage image = images.getIfPresent(key);
		if (image == null) {
			image = create(itemId, quantity, null, 0, style == FillStyle.BACKGROUND, argb);
			images.put(key, image);
		}
		return image;
	}

	/**
	 * @param shape the image to take the shape from, or null to use the item sprite
	 * @return an image which is filled in once the item sprites have loaded
	 */
	private BufferedImage create(int itemId, int quantity, BufferedImage shape, int dilation, boolean invert,
			int argb) {
		boolean numbers = quantity > 1 || quantity == 1 && itemManager.getItemComposition(itemId).isStackable();
		AsyncBufferedImage plain = itemManager.getImage(itemId, quantity, false);
		AsyncBufferedImage numbered = itemManager.getImage(itemId, quantity, numbers);
		int width = plain.getWidth();
		int height = plain.getHeight();
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

		Runnable paint = () -> {
			int[] plainPixels = pixels(plain);
			boolean[] mask = SpriteMask.opaque(shape == null ? plainPixels : pixels(shape));
			int[] painted = SpriteMask.paint(SpriteMask.dilate(mask, width, dilation), invert, argb,
					plainPixels, pixels(numbered));
			image.setRGB(0, 0, width, height, painted, 0, width);
		};
		plain.onLoaded(paint);
		numbered.onLoaded(paint);
		return image;
	}

	private static int[] pixels(BufferedImage image) {
		return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
	}
}
