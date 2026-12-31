package com.banktagdiff.diff;

import com.banktagdiff.rules.ItemRule;
import com.banktagdiff.rules.LayoutRules;
import com.banktagdiff.rules.QuantityCompare;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DiffCalculatorTest {
	private static final int SWORD = 100;
	private static final int NOTED_SWORD = 101;
	private static final int GLORY_4 = 200;
	private static final int GLORY_1 = 201;
	private static final int RUNE = 300;
	private static final int POUCH = 400;
	private static final int QUIVER = 500;
	private static final int ARROW = 600;

	private final Map<Integer, Integer> layout = new HashMap<>();
	private final LayoutRules rules = new LayoutRules();

	private Set<Integer> mismatches(Item[] equipment, Item[] inventory) {
		return mismatches(equipment, inventory, null, null);
	}

	private Set<Integer> mismatches(Item[] equipment, Item[] inventory, Item[] runes, Item ammo) {
		return DiffCalculator.builder()
				.layout(position -> layout.getOrDefault(position, -1))
				.canonicalize(id -> id == NOTED_SWORD ? SWORD : id)
				.variation(id -> id == GLORY_1 ? GLORY_4 : id)
				.doses(id -> id == GLORY_4 ? 4 : id == GLORY_1 ? 1 : -1)
				.rules(rules)
				.storagePositions(LayoutSlots.storagePositions(position -> layout.getOrDefault(position, -1),
						id -> id == QUIVER, id -> id == POUCH, id -> id == RUNE))
				.build()
				.mismatches(equipment, inventory, runes, ammo);
	}

	private static Item[] items(Item... items) {
		return items;
	}

	private static Set<Integer> positions(Integer position) {
		return Collections.singleton(position);
	}

	@Test
	public void inventoryGrid() {
		assertEquals(4, LayoutSlots.inventoryPosition(0));
		assertEquals(7, LayoutSlots.inventoryPosition(3));
		assertEquals(12, LayoutSlots.inventoryPosition(4));
		assertEquals(55, LayoutSlots.inventoryPosition(27));
		assertTrue(LayoutSlots.isMapped(55));
		assertTrue(LayoutSlots.isMapped(GearSlot.RING.getPosition()));
		assertFalse(LayoutSlots.isMapped(2));
		assertFalse(LayoutSlots.isMapped(3));
		assertFalse(LayoutSlots.isMapped(40));
		assertFalse(LayoutSlots.isMapped(60));
	}

	@Test
	public void matchingItemIsNotHighlighted() {
		layout.put(4, SWORD);
		assertTrue(mismatches(null, items(new Item(SWORD, 1))).isEmpty());
		assertTrue(mismatches(null, items(new Item(NOTED_SWORD, 1))).isEmpty());
	}

	@Test
	public void missingOrMisplacedItemIsHighlighted() {
		layout.put(4, SWORD);
		assertEquals(positions(4), mismatches(null, null));
		assertEquals(positions(4), mismatches(null, items(new Item(-1, 0), new Item(SWORD, 1))));
		assertEquals(positions(4), mismatches(items(new Item(SWORD, 1)), null));
	}

	@Test
	public void equipmentUsesGearSlot() {
		layout.put(GearSlot.WEAPON.getPosition(), SWORD);
		Item[] worn = new Item[GearSlot.WEAPON.getSlot().getSlotIdx() + 1];
		assertEquals(positions(16), mismatches(worn, null));
		worn[GearSlot.WEAPON.getSlot().getSlotIdx()] = new Item(SWORD, 1);
		assertTrue(mismatches(worn, null).isEmpty());
	}

	@Test
	public void emptyAndUnmappedPositionsAreNotHighlighted() {
		layout.put(3, SWORD);
		layout.put(56, SWORD);
		layout.put(4, ItemID.BANK_FILLER);
		assertTrue(mismatches(null, items(new Item(RUNE, 1))).isEmpty());
	}

	@Test
	public void variationsOnlyMatchWithRule() {
		layout.put(4, GLORY_4);
		assertEquals(positions(4), mismatches(null, items(new Item(GLORY_1, 1))));

		ItemRule rule = new ItemRule();
		rule.setVariations(true);
		rules.getItems().put(GLORY_4, rule);
		assertTrue(mismatches(null, items(new Item(GLORY_1, 1))).isEmpty());
		assertEquals(positions(4), mismatches(null, items(new Item(SWORD, 1))));
	}

	@Test
	public void stackSizeComparisons() {
		layout.put(4, RUNE);
		ItemRule rule = new ItemRule();
		rule.setQuantity(10);
		rules.getItems().put(RUNE, rule);

		assertStack(QuantityCompare.AT_LEAST, false, true, true);
		assertStack(QuantityCompare.AT_MOST, true, true, false);
		assertStack(QuantityCompare.EXACTLY, false, true, false);
	}

	private void assertStack(QuantityCompare compare, boolean below, boolean equal, boolean above) {
		rules.getItems().get(RUNE).setCompare(compare);
		assertEquals(below, mismatches(null, items(new Item(RUNE, 9))).isEmpty());
		assertEquals(equal, mismatches(null, items(new Item(RUNE, 10))).isEmpty());
		assertEquals(above, mismatches(null, items(new Item(RUNE, 11))).isEmpty());
	}

	@Test
	public void doseComparisons() {
		layout.put(4, GLORY_4);
		ItemRule rule = new ItemRule();
		rule.requireDoses(QuantityCompare.AT_LEAST, 2);
		rules.getItems().put(GLORY_4, rule);
		assertTrue(mismatches(null, items(new Item(GLORY_4, 1))).isEmpty());
		assertEquals(positions(4), mismatches(null, items(new Item(GLORY_1, 1))));

		rule.requireDoses(QuantityCompare.AT_MOST, 2);
		assertEquals(positions(4), mismatches(null, items(new Item(GLORY_4, 1))));
		assertTrue(mismatches(null, items(new Item(GLORY_1, 1))).isEmpty());

		rule.setVariations(false);
		assertTrue(rule.isDefault());
	}

	@Test
	public void anywhereInInventory() {
		layout.put(4, SWORD);
		ItemRule rule = new ItemRule();
		rule.setAnySlot(true);
		rules.getItems().put(SWORD, rule);

		assertTrue(mismatches(null, items(new Item(RUNE, 1), new Item(SWORD, 1))).isEmpty());
		assertEquals(positions(4), mismatches(null, items(new Item(RUNE, 1))));
		assertEquals(positions(4), mismatches(items(new Item(SWORD, 1)), null));
	}

	@Test
	public void eachHeldItemCountsOnce() {
		layout.put(4, SWORD);
		layout.put(5, SWORD);
		ItemRule rule = new ItemRule();
		rule.setAnySlot(true);
		rules.getItems().put(SWORD, rule);

		assertEquals(positions(5), mismatches(null, items(new Item(SWORD, 1))));
		assertEquals(positions(4), mismatches(null, items(new Item(-1, 0), new Item(SWORD, 1))));
		assertTrue(mismatches(null, items(new Item(-1, 0), new Item(-1, 0), new Item(SWORD, 1), new Item(SWORD, 1)))
				.isEmpty());
	}

	@Test
	public void itemInItsOwnSlotIsNotCountedAgain() {
		layout.put(4, GLORY_1);
		layout.put(5, GLORY_4);
		ItemRule anywhere = new ItemRule();
		anywhere.setAnySlot(true);
		anywhere.setVariations(true);
		rules.getItems().put(GLORY_4, anywhere);

		assertEquals(positions(5), mismatches(null, items(new Item(GLORY_1, 1))));
	}

	@Test
	public void anywhereClaimsMoveToMakeRoom() {
		layout.put(4, GLORY_4);
		layout.put(5, GLORY_1);
		ItemRule any = new ItemRule();
		any.setAnySlot(true);
		any.setVariations(true);
		rules.getItems().put(GLORY_4, any);
		ItemRule strict = new ItemRule();
		strict.setAnySlot(true);
		rules.getItems().put(GLORY_1, strict);

		assertTrue(mismatches(null, items(new Item(GLORY_1, 1), new Item(GLORY_4, 1))).isEmpty());
	}

	@Test
	public void gearMayBeCarried() {
		layout.put(GearSlot.WEAPON.getPosition(), SWORD);
		Item[] carried = items(new Item(RUNE, 1), new Item(SWORD, 1));
		assertEquals(positions(16), mismatches(null, carried));

		rules.setGearInInventory(true);
		assertFalse(rules.isDefault());
		assertTrue(mismatches(null, carried).isEmpty());
		assertEquals(positions(16), mismatches(null, items(new Item(RUNE, 1))));

		rules.setCheckInventory(false);
		assertTrue(mismatches(null, carried).isEmpty());
	}

	@Test
	public void carriedGearIsNotAlsoAnInventoryItem() {
		layout.put(GearSlot.WEAPON.getPosition(), SWORD);
		layout.put(4, SWORD);
		rules.setGearInInventory(true);
		assertEquals(positions(16), mismatches(null, items(new Item(SWORD, 1))));
		assertTrue(mismatches(null, items(new Item(SWORD, 1), new Item(SWORD, 1))).isEmpty());

		ItemRule rule = new ItemRule();
		rule.setAnySlot(true);
		rules.getItems().put(SWORD, rule);
		assertEquals(positions(16), mismatches(null, items(new Item(-1, 0), new Item(SWORD, 1))));
	}

	@Test
	public void itemRuleOverridesCarriedGear() {
		layout.put(GearSlot.WEAPON.getPosition(), SWORD);
		Item[] carried = items(new Item(SWORD, 1));
		ItemRule rule = new ItemRule();
		rules.getItems().put(SWORD, rule);

		rule.setCarried(true);
		assertFalse(rule.isDefault());
		assertTrue(mismatches(null, carried).isEmpty());

		rules.setGearInInventory(true);
		rule.setCarried(false);
		assertFalse(rule.isDefault());
		assertEquals(positions(16), mismatches(null, carried));

		rule.setCarried(null);
		assertTrue(mismatches(null, carried).isEmpty());
	}

	@Test
	public void runePouchHoldsRunesInAnyOrder() {
		layout.put(4, POUCH);
		layout.put(40, RUNE);
		Item[] inventory = items(new Item(POUCH, 1));

		assertEquals(positions(40), mismatches(null, inventory));
		assertTrue(mismatches(null, inventory, items(null, new Item(RUNE, 5)), null).isEmpty());

		ItemRule rule = new ItemRule();
		rule.requireStack(QuantityCompare.AT_LEAST, 10);
		rules.getItems().put(RUNE, rule);
		assertEquals(positions(40), mismatches(null, inventory, items(new Item(RUNE, 5)), null));

		rules.setCheckInventory(false);
		assertTrue(mismatches(null, inventory).isEmpty());
	}

	@Test
	public void runePositionsNeedAPouchInTheLayout() {
		layout.put(40, RUNE);
		assertTrue(mismatches(null, null).isEmpty());

		layout.put(4, POUCH);
		layout.put(41, SWORD);
		assertEquals(positions(40), mismatches(null, items(new Item(POUCH, 1))));
	}

	@Test
	public void quiverAmmoIsGear() {
		layout.put(GearSlot.CAPE.getPosition(), QUIVER);
		layout.put(LayoutSlots.QUIVER_POSITION, ARROW);
		rules.getIgnoredPositions().add(GearSlot.CAPE.getPosition());

		assertEquals(positions(2), mismatches(null, null));
		assertTrue(mismatches(null, null, null, new Item(ARROW, 1)).isEmpty());
		assertEquals(positions(2), mismatches(null, items(new Item(ARROW, 1))));

		rules.setGearInInventory(true);
		assertTrue(mismatches(null, items(new Item(ARROW, 1))).isEmpty());

		rules.setGearInInventory(false);
		rules.setCheckEquipment(false);
		assertTrue(mismatches(null, null).isEmpty());
	}

	@Test
	public void quiverPositionNeedsAQuiverInTheLayout() {
		layout.put(LayoutSlots.QUIVER_POSITION, ARROW);
		assertTrue(mismatches(null, null).isEmpty());
	}

	@Test
	public void dosesAreReadFromNames() {
		assertEquals(4, Doses.of("Prayer potion(4)"));
		assertEquals(8, Doses.of("Ring of dueling(8)"));
		assertEquals(-1, Doses.of("Amulet of glory"));
		assertEquals(-1, Doses.of("Berserker ring (i)"));
	}

	@Test
	public void ignoredAndUncheckedSlots() {
		layout.put(4, SWORD);
		layout.put(GearSlot.HEAD.getPosition(), SWORD);

		rules.getIgnoredPositions().add(4);
		assertEquals(positions(1), mismatches(null, null));

		rules.getIgnoredPositions().clear();
		rules.setCheckEquipment(false);
		assertEquals(positions(4), mismatches(null, null));
		rules.setCheckEquipment(true);
		rules.setCheckInventory(false);
		assertEquals(positions(1), mismatches(null, null));
	}

	@Test
	public void pruneDropsRulesOfRemovedItemsButKeepsIgnoredSlots() {
		rules.getIgnoredPositions().add(4);
		rules.getIgnoredPositions().add(5);
		rules.getItems().put(SWORD, new ItemRule());
		rules.getItems().put(RUNE, new ItemRule());

		assertTrue(rules.prune(new int[] { -1, -1, -1, -1, NOTED_SWORD, ItemID.BANK_FILLER },
				id -> id == NOTED_SWORD ? SWORD : id));
		assertEquals(Set.of(4, 5), rules.getIgnoredPositions());
		assertEquals(positions(SWORD), rules.getItems().keySet());
		assertFalse(rules.prune(new int[] { -1, -1, -1, -1, SWORD }, id -> id));
	}

	@Test
	public void pruneLeavesSettingsAloneWhileTheLayoutHasNoItems() {
		rules.getIgnoredPositions().add(4);
		assertFalse(rules.prune(new int[0], id -> id));
		assertFalse(rules.prune(new int[] { -1, -1 }, id -> id));
		assertEquals(positions(4), rules.getIgnoredPositions());
	}

	@Test
	public void savedRulesWithoutSectionSettingsCheckBoth() {
		LayoutRules saved = new Gson().fromJson("{\"ignoredPositions\":[4]}", LayoutRules.class);
		assertTrue(saved.isCheckEquipment());
		assertTrue(saved.isCheckInventory());
		assertFalse(saved.isDefault());
		assertTrue(new LayoutRules().isDefault());
	}
}
