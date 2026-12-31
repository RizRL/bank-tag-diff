# Bank Tag Diff

Highlights items in a Bank Tag layout which differ from your current equipment and inventory, so you can see what is
wrong with your loadout before leaving the bank.

Requires the built-in **Bank Tags** plugin.

<!-- Screenshot: add docs/bank-highlight.png, then replace this comment with
     ![Highlighted items in a bank layout](docs/bank-highlight.png) -->

## Usage

1. Give a tag tab a layout with equipment on the left and inventory on the right. The "Auto layout: Default" option
   of Bank Tags produces this from what you are wearing and carrying.
2. Open the tab and tick **Enable diff highlight** in the Bank Tag Diff side panel, or right-click the tag tab
   and choose **Enable diff highlight**.
3. Each layout item which is not in the matching slot is highlighted, unless an item rule says otherwise.

Highlighting is off until enabled, because a layout does not record how it was arranged. Zig-zag and hand arranged
layouts will give meaningless highlights.

## Side panel

While a tag tab is open in the bank, the side panel shows the equipment and inventory of its layout. Once
highlighting is enabled you can turn the gear or inventory check off for that tab, allow gear to be carried in the
inventory instead of worn, left-click a slot to ignore or stop ignoring it, and right-click an item to edit its rules.
Hover the **?** beside the tab name for a reminder.

<!-- Screenshot: add docs/side-panel.png, then replace this comment with
     ![The Bank Tag Diff side panel](docs/side-panel.png) -->

A slot shows `*` when any variation is accepted, `≥` or `≤` with a number when the doses are checked, `≥`, `≤` or
`=` alone when the stack size is checked, and `↔` when the item may be anywhere in the inventory. A gear item shows
`!` when it must be worn although the tab allows carried gear.
Ignored slots are dimmed and struck through.

The side panel button can be hidden with **Show side panel button** in the plugin config. Highlighting and item rules
are still available from the right-click menus, but the equipment and inventory checks can only be changed in the panel.

To keep the bank's right-click menus short, this plugin's options there only appear while shift is held. Turn off
**Shift right-click for options** in the plugin config to always show them.

A chat message confirms when highlighting is turned on or off for a tag tab. Turn off **Chat messages** in the plugin
config to hide it.

## Highlight appearance

The outline and fill are turned on and styled separately in the plugin config, each with its own color and
transparency.

| Setting | Options |
| --- | --- |
| Outline style | Box, Corner Brackets, Item Silhouette |
| Outline width | 1 to 5 |
| Fill style | Box, Background Only, Item Silhouette |

## Item rules

Right-click an item in the side panel, or in a highlighted layout in the bank under **Diff rules**, to:

- accept any variation of the item, such as another charge or dose
- require at least or at most a number of doses or charges, for items whose name ends in one, such as
  `Prayer potion(4)`; this also accepts variations
- accept the item anywhere in the inventory instead of only in its own slot; each item you carry counts for one layout
  slot, so three sharks in the layout need three sharks
- let a gear item be carried in the inventory instead of worn, or require it to be worn, overriding the tab's
  **Gear may be in inventory** setting (gear items only); choosing what the tab already does removes the override
- require a stack size of at least, at most or exactly a number (stackable items only)
- ignore that slot

Section checks, **Gear may be in inventory** and ignored slots are saved per tag tab. With that option on, an
inventory item counts for either an inventory slot or a gear slot, not both. Item rules apply to every copy of the item
in that tag tab. Noted items count as the unnoted item.

## Saved settings

Everything is kept in the RuneLite config, with one JSON value for the settings of each layout. Each RuneLite profile
has its own settings.

To use them on another computer, log in to a RuneLite account on both, turn on sync for the profile in the profiles
panel, and install the plugin on both. Bank Tags' tabs and layouts sync along with them.

- Renaming a tag tab keeps its settings. Deleting the tab deletes them, as does merging the tab into another one.
- Removing an item from a layout drops that item's rule, and emptying a slot stops it being ignored. Moving an item
  keeps its rule.
- Turning a tag tab's layout off keeps the settings for when it is turned on again.

## Limitations

- Only equipment and inventory are compared, not the rune pouch or quiver.
- Empty layout slots are never highlighted.
- A tag tab renamed or deleted while this plugin is off does not take its settings with it.
