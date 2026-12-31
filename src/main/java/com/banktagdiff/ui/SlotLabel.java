package com.banktagdiff.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import lombok.Getter;
import net.runelite.client.ui.ColorScheme;

/**
 * One slot of the layout viewer: the item, its rule marker, and whether it is compared at all.
 */
public class SlotLabel extends JLabel {
	private static final Dimension SIZE = new Dimension(42, 38);
	private static final Font MARKER_FONT = new Font(Font.DIALOG, Font.BOLD, 14);
	private static final Color VEIL = new Color(0, 0, 0, 160);

	/** The layout position shown. */
	@Getter
	private final int position;
	private final String marker;
	@Getter
	private boolean ignored;
	private final boolean unchecked;

	/**
	 * @param position  the layout position shown
	 * @param marker    drawn in the bottom right corner
	 * @param ignored   whether this slot is ignored
	 * @param unchecked whether the whole section this slot belongs to is not compared
	 */
	public SlotLabel(int position, String marker, boolean ignored, boolean unchecked) {
		this.position = position;
		this.marker = marker;
		this.ignored = ignored;
		this.unchecked = unchecked;
		setOpaque(true);
		setBackground(ColorScheme.DARKER_GRAY_COLOR);
		setHorizontalAlignment(SwingConstants.CENTER);
		setPreferredSize(SIZE);
	}

	public void setIgnored(boolean ignored) {
		this.ignored = ignored;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D graphics = (Graphics2D) g.create();
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		if (ignored || unchecked) {
			graphics.setColor(VEIL);
			graphics.fillRect(0, 0, getWidth(), getHeight());
		}
		if (ignored) {
			graphics.setColor(ColorScheme.LIGHT_GRAY_COLOR);
			graphics.drawLine(4, getHeight() - 5, getWidth() - 5, 4);
		}

		graphics.setFont(MARKER_FONT);
		FontMetrics metrics = graphics.getFontMetrics();
		int x = getWidth() - metrics.stringWidth(marker) - 2;
		int y = getHeight() - 3;
		graphics.setColor(Color.BLACK);
		graphics.drawString(marker, x + 1, y + 1);
		graphics.setColor(Color.YELLOW);
		graphics.drawString(marker, x, y);
		graphics.dispose();
	}
}
