package com.banktagdiff;

import com.banktagdiff.diff.DiffCalculator;
import com.banktagdiff.diff.Doses;
import com.banktagdiff.diff.GameStorage;
import com.banktagdiff.diff.LayoutSlots;
import com.banktagdiff.highlight.DiffOverlay;
import com.banktagdiff.rules.LayoutRules;
import com.banktagdiff.rules.RuleStore;
import com.banktagdiff.ui.DiffMenu;
import com.banktagdiff.ui.LayoutView;
import com.google.inject.Provides;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.ScriptID;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.plugins.banktags.BankTagsService;
import net.runelite.client.plugins.banktags.tabs.Layout;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(name = "Bank Tag Diff", description = "Highlights items in a Bank Tag layout which differ from your equipment and inventory", tags = {
		"bank", "tag", "layout", "highlight", "diff", "compare", "loadout", "gear", "inventory" })
@PluginDependency(BankTagsPlugin.class)
public class BankTagDiffPlugin extends Plugin {
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private BankTagDiffConfig config;

	@Inject
	private ItemManager itemManager;

	@Inject
	private ConfigManager configManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private BankTagsService bankTagsService;

	@Inject
	private RuleStore ruleStore;

	@Inject
	private GameStorage storage;

	@Inject
	private DiffMenu diffMenu;

	@Inject
	private DiffOverlay overlay;

	/**
	 * Positions in the open layout to highlight. Updated on events so that the
	 * overlay only has to look them up.
	 */
	@Getter
	private Set<Integer> mismatches = Collections.emptySet();

	private BankTagDiffPanel panel;
	/**
	 * Null while the plugin is stopped. Only used on the Swing thread, like the
	 * flag below.
	 */
	private NavigationButton navigationButton;
	private boolean navigationShown;
	/** The view last given to the panel. Only used on the client thread. */
	private LayoutView view;

	@Override
	protected void startUp() {
		panel = injector.getInstance(BankTagDiffPanel.class);
		navigationButton = NavigationButton.builder()
				.tooltip("Bank Tag Diff")
				.icon(icon())
				.priority(8)
				.panel(panel)
				.build();
		updateNavigation();
		overlayManager.add(overlay);
		clientThread.invoke(() -> {
			// a new panel shows no tag tab
			view = null;
			ruleStore.loadProfile();
			recompute();
		});
	}

	@Override
	protected void shutDown() {
		overlayManager.remove(overlay);
		clientToolbar.removeNavigation(navigationButton);
		navigationButton = null;
		navigationShown = false;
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
	public void onVarbitChanged(VarbitChanged event) {
		if (GameStorage.isContentsChange(event)) {
			recompute();
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event) {
		boolean bankTags = BankTagsPlugin.CONFIG_GROUP.equals(event.getGroup());
		// a profile switch also changes the tab list, but must not move or delete any
		// settings
		if (bankTags && BankTagsPlugin.TAG_TABS_CONFIG.equals(event.getKey()) && ruleStore.isCurrentProfile()) {
			clientThread.invoke(() -> ruleStore.onTabsChanged(event.getOldValue(), event.getNewValue()));
		}
		if (bankTags || BankTagDiffConfig.GROUP.equals(event.getGroup())) {
			// later, so that Bank Tags has finished making its changes
			clientThread.invokeLater(this::recompute);
			SwingUtilities.invokeLater(this::updateNavigation);
		}
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event) {
		if (event.getGroupId() == InterfaceID.BANKMAIN) {
			// the bank widgets are still loaded while this event is posted
			clientThread.invokeLater(this::recompute);
		}
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event) {
		clientThread.invoke(() -> {
			ruleStore.loadProfile();
			recompute();
		});
		SwingUtilities.invokeLater(this::updateNavigation);
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event) {
		diffMenu.onMenuEntryAdded(event);
	}

	@Subscribe
	public void onMenuOpened(MenuOpened event) {
		diffMenu.onMenuOpened(event);
	}

	/** Adds or removes the side panel button to match the config. */
	private void updateNavigation() {
		if (navigationButton == null || config.showSidePanel() == navigationShown) {
			return;
		}

		navigationShown = !navigationShown;
		if (navigationShown) {
			clientToolbar.addNavigation(navigationButton);
		} else {
			clientToolbar.removeNavigation(navigationButton);
		}
	}

	/** Updates the highlights and the side panel to match the open tag tab. */
	private void recompute() {
		boolean bankOpen = client.getWidget(InterfaceID.Bankmain.ITEMS_CONTAINER) != null;
		String tag = bankOpen ? bankTagsService.getActiveTag() : null;
		if (tag == null) {
			mismatches = Collections.emptySet();
			updatePanel(null);
			return;
		}

		Layout layout = bankTagsService.getActiveLayout();
		pruneRules(tag);
		LayoutRules rules = ruleStore.get(tag);
		Set<Integer> storagePositions = layout == null ? Collections.emptySet() : storage.positions(layout);
		updatePanel(new LayoutView(tag, iconItemId(tag), layout != null, rules, slotItems(layout, storagePositions)));

		if (layout == null || !rules.isEnabled()) {
			mismatches = Collections.emptySet();
			return;
		}

		mismatches = DiffCalculator.builder()
				.layout(layout::getItemAtPos)
				.canonicalize(itemManager::canonicalize)
				.variation(ItemVariationMapping::map)
				.doses(itemId -> Doses.of(itemManager.getItemComposition(itemId).getName()))
				.rules(rules)
				.storagePositions(storagePositions)
				.build()
				.mismatches(items(InventoryID.WORN), items(InventoryID.INV), storage.runes(), storage.quiverAmmo());
	}

	/** The icon chosen for a tag tab, or the spade Bank Tags uses by default. */
	private int iconItemId(String tag) {
		String icon = configManager.getConfiguration(BankTagsPlugin.CONFIG_GROUP,
				BankTagsPlugin.TAG_ICON_PREFIX + Text.standardize(tag));
		if (icon != null) {
			try {
				return Integer.parseInt(icon);
			} catch (NumberFormatException e) {
				log.debug("Invalid icon for tag tab {}: {}", tag, icon);
			}
		}
		return ItemID.SPADE;
	}

	/**
	 * Matches the settings to the layout as saved by Bank Tags, rather than to the
	 * open layout, which may be an auto
	 * layout the player has yet to keep.
	 */
	private void pruneRules(String tag) {
		String saved = configManager.getConfiguration(BankTagsPlugin.CONFIG_GROUP,
				BankTagsPlugin.TAG_LAYOUT_PREFIX + Text.standardize(tag));
		if (saved != null) {
			int[] layout = Text.fromCSV(saved).stream().mapToInt(Integer::parseInt).toArray();
			ruleStore.prune(tag, layout, itemManager::canonicalize);
		}
	}

	private Map<Integer, LayoutView.SlotItem> slotItems(Layout layout, Set<Integer> storagePositions) {
		Map<Integer, LayoutView.SlotItem> items = new HashMap<>();
		if (layout != null) {
			for (int position = 0; position < layout.size(); ++position) {
				int itemId = layout.getItemAtPos(position);
				if (itemId > -1 && itemId != ItemID.BANK_FILLER
						&& (LayoutSlots.isMapped(position) || storagePositions.contains(position))) {
					int canonical = itemManager.canonicalize(itemId);
					ItemComposition composition = itemManager.getItemComposition(canonical);
					items.put(position,
							new LayoutView.SlotItem(canonical, composition.getName(), composition.isStackable()));
				}
			}
		}
		return items;
	}

	private void updatePanel(LayoutView latest) {
		if (!Objects.equals(view, latest)) {
			view = latest;
			BankTagDiffPanel target = panel;
			SwingUtilities.invokeLater(() -> target.display(latest));
		}
	}

	/** A green tick and a red cross, drawn here to avoid shipping an image. */
	private static BufferedImage icon() {
		BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		graphics.setStroke(new BasicStroke(2));
		graphics.setColor(Color.GREEN);
		graphics.drawLine(1, 5, 3, 7);
		graphics.drawLine(3, 7, 7, 2);
		graphics.setColor(Color.RED);
		graphics.drawLine(9, 9, 14, 14);
		graphics.drawLine(14, 9, 9, 14);
		graphics.dispose();
		return image;
	}

	private Item[] items(int containerId) {
		ItemContainer container = client.getItemContainer(containerId);
		return container == null ? null : container.getItems();
	}

	@Provides
	BankTagDiffConfig provideConfig(ConfigManager configManager) {
		return configManager.getConfig(BankTagDiffConfig.class);
	}
}
