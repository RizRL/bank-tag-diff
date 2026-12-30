package com.banktagsdiff;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.EquipmentInventorySlot;

/**
 * An equipment slot and its position in the default bank tag layout.
 */
@Getter
@RequiredArgsConstructor
public enum GearSlot {
	HEAD("Head", EquipmentInventorySlot.HEAD, 1),
	CAPE("Cape", EquipmentInventorySlot.CAPE, 8),
	AMULET("Amulet", EquipmentInventorySlot.AMULET, 9),
	AMMO("Ammo", EquipmentInventorySlot.AMMO, 10),
	WEAPON("Weapon", EquipmentInventorySlot.WEAPON, 16),
	BODY("Body", EquipmentInventorySlot.BODY, 17),
	SHIELD("Shield", EquipmentInventorySlot.SHIELD, 18),
	LEGS("Legs", EquipmentInventorySlot.LEGS, 25),
	GLOVES("Gloves", EquipmentInventorySlot.GLOVES, 32),
	BOOTS("Boots", EquipmentInventorySlot.BOOTS, 33),
	RING("Ring", EquipmentInventorySlot.RING, 34);

	private final String label;
	private final EquipmentInventorySlot slot;
	private final int position;

	@Override
	public String toString() {
		return label;
	}
}
