package com.banktagsdiff;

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

	private final Map<Integer, Integer> layout = new HashMap<>();
	private final LayoutRules rules = new LayoutRules();
	private Set<GearSlot> ignoredGearSlots = Collections.emptySet();
	private boolean checkEquipment = true;
	private boolean checkInventory = true;

	private Set<Integer> mismatches(Item[] equipment, Item[] inventory) {
		return DiffCalculator.builder()
			.layout(position -> layout.getOrDefault(position, -1))
			.canonicalize(id -> id == NOTED_SWORD ? SWORD : id)
			.variation(id -> id == GLORY_1 ? GLORY_4 : id)
			.rules(rules)
			.ignoredGearSlots(ignoredGearSlots)
			.checkEquipment(checkEquipment)
			.checkInventory(checkInventory)
			.build()
			.mismatches(equipment, inventory);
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
	public void ignoredAndDisabledSlots() {
		layout.put(4, SWORD);
		layout.put(GearSlot.HEAD.getPosition(), SWORD);

		rules.getIgnoredPositions().add(4);
		assertEquals(positions(1), mismatches(null, null));

		ignoredGearSlots = Collections.singleton(GearSlot.HEAD);
		assertTrue(mismatches(null, null).isEmpty());

		rules.getIgnoredPositions().clear();
		ignoredGearSlots = Collections.emptySet();
		checkEquipment = false;
		assertEquals(positions(4), mismatches(null, null));
		checkEquipment = true;
		checkInventory = false;
		assertEquals(positions(1), mismatches(null, null));
	}
}
