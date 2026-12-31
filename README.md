# Bank Tag Diff

Highlights items in a Bank Tag layout which differ from your equipment and inventory, so you can fix your loadout before leaving the bank. Requires the built-in **Bank Tags** plugin.

![Highlighted items in a bank layout](docs/bank-highlight.png)

## Usage

1. Give a tag tab a layout with equipment on the left and inventory on the right, as Bank Tags'
   "Auto layout: Default" does.
2. Shift-right-click the tag tab and choose **Enable diff highlight**, or tick it in the side panel.

Rune pouch runes and quiver ammo are compared too, where Bank Tags' default layout puts them: the first four
positions of the row below the equipment, and the position right of the helmet. The layout must also contain the rune
pouch or quiver itself.

Zig-zag and hand-arranged layouts will give meaningless highlights.

## Side panel

Shows the open tab's equipment and inventory. Once highlighting is enabled, choose what is checked, left-click or drag
across slots to ignore them, or right-click an item to edit its rules. Empty equipment and inventory slots can be ignored too, and stay
ignored when an item is later put there.

![The Bank Tag Diff side panel](docs/side-panel.png)

| Mark | Meaning |
| --- | --- |
| `*` | Any variation |
| `≥` `≤` with a number | Dose or charge check |
| `≥` `≤` `=` alone | Stack size check |
| `↔` | Anywhere in inventory |
| `!` | Must be worn |

## Item rules

Right-click an item in the side panel, or shift-right-click it in the bank and open **Diff rules**, to:

- accept any variation (charge, dose, etc.)
- require a minimum or maximum number of doses or charges
- accept it anywhere in the inventory
- allow gear to be carried, or require it to be worn
- require a stack size
- ignore the slot

Highlight colors and styles are set in the plugin config.

## Limitations

- Item rules are shared by every copy of an item, so a rune's stack size rule applies in both the pouch and inventory.
- Empty layout slots are never highlighted.

## AI Disclosure

This disclosure is human-written, however this plugin was written by Claude Code via the VSCode plugin. No AI art is used (the side panel icon is drawn via code).
