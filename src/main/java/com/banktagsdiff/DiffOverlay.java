package com.banktagsdiff;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

class DiffOverlay extends WidgetItemOverlay {
	private final BankTagsDiffPlugin plugin;
	private final BankTagsDiffConfig config;
	private final ItemManager itemManager;

	@Inject
	private DiffOverlay(BankTagsDiffPlugin plugin, BankTagsDiffConfig config, ItemManager itemManager) {
		this.plugin = plugin;
		this.config = config;
		this.itemManager = itemManager;
		showOnBank();
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem) {
		Widget widget = widgetItem.getWidget();
		if (widget.getId() != InterfaceID.Bankmain.ITEMS || !plugin.getMismatches().contains(widget.getIndex())) {
			return;
		}

		Rectangle bounds = widgetItem.getCanvasBounds();
		switch (config.highlightStyle()) {
			case OUTLINE:
				graphics.drawImage(itemManager.getItemOutline(itemId, widgetItem.getQuantity(), config.highlightColor()),
					bounds.x, bounds.y, null);
				break;
			case FILL:
				graphics.setColor(config.highlightColor());
				graphics.fill(bounds);
				break;
			default:
				int width = config.borderWidth();
				graphics.setColor(config.highlightColor());
				graphics.setStroke(new BasicStroke(width));
				// keep the whole line inside the item's bounds
				graphics.drawRect(bounds.x + width / 2, bounds.y + width / 2, bounds.width - width, bounds.height - width);
				break;
		}
	}
}
