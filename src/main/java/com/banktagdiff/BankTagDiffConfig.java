package com.banktagdiff;

import com.banktagdiff.highlight.FillStyle;
import com.banktagdiff.highlight.OutlineStyle;
import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(BankTagDiffConfig.GROUP)
public interface BankTagDiffConfig extends Config {
	String GROUP = "banktagdiff";

	@ConfigSection(name = "Outline", description = "The line drawn around a differing item", position = 3)
	String OUTLINE_SECTION = "outline";

	@ConfigSection(name = "Fill", description = "The color drawn over or behind a differing item", position = 4)
	String FILL_SECTION = "fill";

	@ConfigItem(keyName = "showSidePanel", name = "Show side panel button", description = "Adds the Bank Tag Diff button to the sidebar. Without it, the equipment and inventory checks cannot be changed.", position = 0)
	default boolean showSidePanel() {
		return true;
	}

	@ConfigItem(keyName = "shiftForMenu", name = "Shift right-click for options", description = "Only add this plugin's options to the right-click menus in the bank while shift is held", position = 1)
	default boolean shiftForMenu() {
		return true;
	}

	@ConfigItem(keyName = "chatMessages", name = "Chat messages", description = "Say in the chat when highlighting is turned on or off for a tag tab", position = 2)
	default boolean chatMessages() {
		return true;
	}

	@ConfigItem(keyName = "enableOutline", name = "Enable outline", description = "Outline differing items", section = OUTLINE_SECTION, position = 0)
	default boolean enableOutline() {
		return true;
	}

	@ConfigItem(keyName = "outlineStyle", name = "Style", description = "Shape of the outline", section = OUTLINE_SECTION, position = 1)
	default OutlineStyle outlineStyle() {
		return OutlineStyle.ITEM_SILHOUETTE;
	}

	@Alpha
	@ConfigItem(keyName = "highlightColor", name = "Color", description = "Color of the outline", section = OUTLINE_SECTION, position = 2)
	default Color outlineColor() {
		return new Color(255, 0, 0, 160);
	}

	@Range(min = 1, max = 5)
	@ConfigItem(keyName = "borderWidth", name = "Width", description = "Thickness of the outline", section = OUTLINE_SECTION, position = 3)
	default int outlineWidth() {
		return 1;
	}

	@ConfigItem(keyName = "enableFill", name = "Enable fill", description = "Fill differing items", section = FILL_SECTION, position = 0)
	default boolean enableFill() {
		return true;
	}

	@ConfigItem(keyName = "fillStyle", name = "Style", description = "Which part of the slot is filled", section = FILL_SECTION, position = 1)
	default FillStyle fillStyle() {
		return FillStyle.ITEM_SILHOUETTE;
	}

	@Alpha
	@ConfigItem(keyName = "fillColor", name = "Color", description = "Color of the fill", section = FILL_SECTION, position = 2)
	default Color fillColor() {
		return new Color(255, 0, 0, 66);
	}
}
