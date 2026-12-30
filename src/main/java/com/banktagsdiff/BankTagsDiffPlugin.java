package com.banktagsdiff;

import com.google.inject.Provides;
import java.util.Collections;
import java.util.Set;
import javax.inject.Inject;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ScriptID;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.plugins.banktags.BankTagsService;
import net.runelite.client.plugins.banktags.tabs.Layout;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
	name = "Bank Tag Diff",
	description = "Highlights items in a Bank Tag layout which differ from your equipment and inventory",
	tags = {"bank", "tag", "layout", "highlight", "diff", "loadout"}
)
@PluginDependency(BankTagsPlugin.class)
public class BankTagsDiffPlugin extends Plugin {
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private BankTagsDiffConfig config;

	@Inject
	private ItemManager itemManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private BankTagsService bankTagsService;

	@Inject
	private RuleStore ruleStore;

	@Inject
	private DiffMenu diffMenu;

	@Inject
	private DiffOverlay overlay;

	/** Positions in the open layout to highlight. Updated on events so that the overlay only has to look them up. */
	@Getter
	private Set<Integer> mismatches = Collections.emptySet();

	@Override
	protected void startUp() {
		overlayManager.add(overlay);
		clientThread.invokeLater(this::recompute);
	}

	@Override
	protected void shutDown() {
		overlayManager.remove(overlay);
		mismatches = Collections.emptySet();
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event) {
		// the bank has been rebuilt, after Bank Tags has applied the layout
		if (event.getScriptId() == ScriptID.BANKMAIN_FINISHBUILDING) {
			recompute();
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event) {
		if (event.getContainerId() == InventoryID.WORN || event.getContainerId() == InventoryID.INV) {
			recompute();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event) {
		if (BankTagsDiffConfig.GROUP.equals(event.getGroup()) || BankTagsPlugin.CONFIG_GROUP.equals(event.getGroup())) {
			clientThread.invoke(this::recompute);
		}
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event) {
		diffMenu.onMenuEntryAdded(event);
	}

	@Subscribe
	public void onMenuOpened(MenuOpened event) {
		diffMenu.onMenuOpened(event);
	}

	private void recompute() {
		String tag = bankTagsService.getActiveTag();
		Layout layout = bankTagsService.getActiveLayout();
		if (tag == null || layout == null || !ruleStore.isEnabled(tag)) {
			mismatches = Collections.emptySet();
			return;
		}

		mismatches = DiffCalculator.builder()
			.layout(layout::getItemAtPos)
			.canonicalize(itemManager::canonicalize)
			.variation(ItemVariationMapping::map)
			.rules(ruleStore.load(tag))
			.ignoredGearSlots(config.ignoredGearSlots())
			.checkEquipment(config.checkEquipment())
			.checkInventory(config.checkInventory())
			.build()
			.mismatches(items(InventoryID.WORN), items(InventoryID.INV));
	}

	private Item[] items(int containerId) {
		ItemContainer container = client.getItemContainer(containerId);
		return container == null ? null : container.getItems();
	}

	@Provides
	BankTagsDiffConfig provideConfig(ConfigManager configManager) {
		return configManager.getConfig(BankTagsDiffConfig.class);
	}
}
