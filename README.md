# Bank Tag Diff

Highlights items in a Bank Tag layout which differ from your current equipment and inventory, so you can see what is
wrong with your loadout before leaving the bank.

Requires the built-in **Bank Tags** plugin.

## Usage

1. Give a tag tab a layout with equipment on the left and inventory on the right. The "Auto layout: Default" option
   of Bank Tags produces this from what you are wearing and carrying.
2. Right-click the tag tab and choose **Enable diff highlight**.
3. Open the tab. Each layout item which is not in the matching slot is highlighted.

Highlighting is off until enabled, because a layout does not record how it was arranged. Zig-zag and hand arranged
layouts will give meaningless highlights.

## Item rules

Right-click an equipment or inventory item in a highlighted layout and open **Diff check** to:

- accept any variation of the item, such as another charge or dose
- require a stack size of at least, at most or exactly a number
- ignore that slot

Item rules apply to every copy of the item in that tag tab. Noted items count as the unnoted item.

## Limitations

- Only equipment and inventory are compared, not the rune pouch or quiver.
- Empty layout slots are never highlighted.
- Renaming a tag tab loses its highlight setting and rules.
