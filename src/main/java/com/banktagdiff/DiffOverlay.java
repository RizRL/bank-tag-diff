package com.banktagdiff;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

class DiffOverlay extends WidgetItemOverlay {
	/** Longest arm of a corner bracket. */
	private static final int CORNER_LENGTH = 8;

	private final BankTagDiffPlugin plugin;
	private final BankTagDiffConfig config;
	private final HighlightImages images;

	@Inject
	private DiffOverlay(BankTagDiffPlugin plugin, BankTagDiffConfig config, HighlightImages images) {
		this.plugin = plugin;
		this.config = config;
		this.images = images;
		showOnBank();
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem) {
		Widget widget = widgetItem.getWidget();
		if (widget.getId() != InterfaceID.Bankmain.ITEMS || !plugin.getMismatches().contains(widget.getIndex())) {
			return;
		}

		Rectangle bounds = widgetItem.getCanvasBounds();
		// the outline goes on top of the fill
		if (config.enableFill()) {
			fill(graphics, itemId, widgetItem.getQuantity(), bounds);
		}
		if (config.enableOutline()) {
			outline(graphics, itemId, widgetItem.getQuantity(), bounds);
		}
	}

	private void fill(Graphics2D graphics, int itemId, int quantity, Rectangle bounds) {
		Color base = config.fillColor();
		int opacity = Math.max(0, Math.min(255, config.fillOpacity()));
		Color color = new Color(base.getRed(), base.getGreen(), base.getBlue(), opacity);

		FillStyle style = config.fillStyle();
		if (style == FillStyle.BOX) {
			graphics.setColor(color);
			graphics.fill(bounds);
		} else {
			graphics.drawImage(images.fill(itemId, quantity, style, color), bounds.x, bounds.y, null);
		}
	}

	private void outline(Graphics2D graphics, int itemId, int quantity, Rectangle bounds) {
		Color color = config.outlineColor();
		int width = config.outlineWidth();
		graphics.setColor(color);

		switch (config.outlineStyle()) {
			case ITEM_SILHOUETTE:
				graphics.drawImage(images.outline(itemId, quantity, width, color), bounds.x, bounds.y, null);
				break;
			case CORNER_BRACKETS:
				corners(graphics, bounds, width);
				break;
			default:
				graphics.setStroke(new BasicStroke(width));
				// keep the whole line inside the item's bounds
				graphics.drawRect(bounds.x + width / 2, bounds.y + width / 2, bounds.width - width,
						bounds.height - width);
				break;
		}
	}

	/**
	 * Draws the arms as rectangles which do not overlap, so that a translucent
	 * color stays even.
	 */
	private static void corners(Graphics2D graphics, Rectangle bounds, int width) {
		int length = Math.min(CORNER_LENGTH, Math.min(bounds.width, bounds.height) / 3);
		int right = bounds.x + bounds.width;
		int bottom = bounds.y + bounds.height;

		graphics.fillRect(bounds.x, bounds.y, length, width);
		graphics.fillRect(right - length, bounds.y, length, width);
		graphics.fillRect(bounds.x, bottom - width, length, width);
		graphics.fillRect(right - length, bottom - width, length, width);

		graphics.fillRect(bounds.x, bounds.y + width, width, length - width);
		graphics.fillRect(right - width, bounds.y + width, width, length - width);
		graphics.fillRect(bounds.x, bottom - length, width, length - width);
		graphics.fillRect(right - width, bottom - length, width, length - width);
	}
}
