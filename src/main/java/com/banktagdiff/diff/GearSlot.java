package com.banktagdiff.diff;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.EquipmentInventorySlot;

/**
 * An equipment slot and its position in the default bank tag layout.
 */
@Getter
@RequiredArgsConstructor
public enum GearSlot {
	HEAD(EquipmentInventorySlot.HEAD, 1),
	CAPE(EquipmentInventorySlot.CAPE, 8),
	AMULET(EquipmentInventorySlot.AMULET, 9),
	AMMO(EquipmentInventorySlot.AMMO, 10),
	WEAPON(EquipmentInventorySlot.WEAPON, 16),
	BODY(EquipmentInventorySlot.BODY, 17),
	SHIELD(EquipmentInventorySlot.SHIELD, 18),
	LEGS(EquipmentInventorySlot.LEGS, 25),
	GLOVES(EquipmentInventorySlot.GLOVES, 32),
	BOOTS(EquipmentInventorySlot.BOOTS, 33),
	RING(EquipmentInventorySlot.RING, 34);

	private final EquipmentInventorySlot slot;
	private final int position;
}
