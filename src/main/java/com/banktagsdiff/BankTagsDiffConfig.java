package com.banktagsdiff;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(BankTagsDiffConfig.GROUP)
public interface BankTagsDiffConfig extends Config {
	String GROUP = "banktagsdiff";
	String ENABLED_TABS = "enabledTabs";

	@ConfigSection(name = "Highlight", description = "How differences are drawn", position = 1)
	String HIGHLIGHT_SECTION = "highlight";

	@ConfigItem(keyName = ENABLED_TABS, name = "Highlighted tag tabs", description = "Comma separated names of tag tabs to highlight. The side panel, or right-clicking a tag tab with a layout, also toggles this. The layout must have equipment on the left and inventory on the right.", position = 0)
	default String enabledTabs() {
		return "";
	}

	@ConfigItem(keyName = "highlightStyle", name = "Style", description = "How to highlight a differing item", section = HIGHLIGHT_SECTION, position = 0)
	default HighlightStyle highlightStyle() {
		return HighlightStyle.BOX;
	}

	@Alpha
	@ConfigItem(keyName = "highlightColor", name = "Color", description = "Color of the highlight", section = HIGHLIGHT_SECTION, position = 1)
	default Color highlightColor() {
		return new Color(255, 0, 0, 160);
	}

	@Range(min = 1, max = 8)
	@ConfigItem(keyName = "borderWidth", name = "Box width", description = "Line width of the box style", section = HIGHLIGHT_SECTION, position = 2)
	default int borderWidth() {
		return 2;
	}
}
