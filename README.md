# Bank Tag Diff

Highlights items in a Bank Tag layout which differ from your current equipment and inventory, so you can see what is
wrong with your loadout before leaving the bank.

Requires the built-in **Bank Tags** plugin.

## Usage

1. Give a tag tab a layout with equipment on the left and inventory on the right. The "Auto layout: Default" option
   of Bank Tags produces this from what you are wearing and carrying.
2. Open the tab and tick **Enable diff highlight** in the Bank Tag Diff side panel, or right-click the tag tab
   and choose **Enable diff highlight**.
3. Each layout item which is not in the matching slot is highlighted.

Highlighting is off until enabled, because a layout does not record how it was arranged. Zig-zag and hand arranged
layouts will give meaningless highlights.

## Side panel

While a tag tab is open in the bank, the side panel shows the equipment and inventory of its layout. Once
highlighting is enabled you can turn the equipment or inventory check off for that tab, and right-click an item
to edit its rules.

A slot shows `*` when any variation is accepted, and `\u2265`, `\u2264` or `=` when the stack size is checked.
Ignored slots are dimmed and struck through.

The side panel button can be hidden with **Show side panel button** in the plugin config. Highlighting and item rules
are still available from the right-click menus, but the equipment and inventory checks can only be changed in the panel.

## Highlight appearance

The outline and fill are turned on and styled separately in the plugin config, each with its own color.

| Setting | Options |
| --- | --- |
| Outline style | Box, Corner Brackets, Item Silhouette |
| Outline width | 1 to 5 |
| Fill style | Box, Background Only, Item Silhouette |
| Fill opacity | 0 to 255 |

## Item rules

Right-click an item in the side panel, or in a highlighted layout in the bank under **Diff check**, to:

- accept any variation of the item, such as another charge or dose
- require a stack size of at least, at most or exactly a number
- ignore that slot

Section checks and ignored slots are saved per tag tab. Item rules apply to every copy of the item in that tag tab. Noted items count as the unnoted item.

## Limitations

- Only equipment and inventory are compared, not the rune pouch or quiver.
- Empty layout slots are never highlighted.
- Renaming a tag tab loses its highlight setting, section checks and rules.
