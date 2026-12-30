# Bank Tag Diff

Bank Tag Layout Diff highlights items in a default Bank Tag layout which differ from the current loadout/inventory.

## Key features

- Customizable visual settings for the highlight applied.
- Toggle functionality on/off for individual layouts, so highlights only appear when wanted.
- Fuzzy checks for items, so that stacks of items can be checked for quantity (greater/less/equal).

## Expected behavior

- When a Bank Tag tab is selected, check if the tag has a layout, and that the layout is NOT zig-zag.
- If the tag is a default layout (i.e. not zig-zag), then check if highlighting is enabled for this layout.
- If highlighting is enabled, then compare each item in each layout slot to its corresponding real slot on the player.
- Any items in the layout which are not found in that slot on the player are highlighted.
- Settings for this layout can be further tweaked in plugin config panel (fuzzy/slot ignore/etc).

## Implementation details

- Toggle highlighting on/off by right-clicking a Bank Tag tab and selecting the option, or by adding the Bank Tag tab name to the list exposed in the plugin config panel.
- Edit the highlight applied in the plugin config panel.
- Fuzzy checks can be added by right-clicking the item in the Tag Tab Layout.

## Reference plugins

- [Bank Tags]: the core plugin we're dependent on, which allows for the creation of Tag Tabs and Tag Tab Layouts.
- [Bank Tag Layouts](https://github.com/geheur/bank-tag-custom-layouts): a plugin built on top of Bank Tags. A great code example of how to build features on top of an existing plugin.
- [Bank Highlighter](https://github.com/Evamist/Bank-Highlighter): allows for highlighting items in the bank interface, a great code example of how to apply a highlight to a bank interface item.
- [Inventory Interaction Highlight](https://github.com/mcclana5/inventory-interaction-highlight): exposes highlighting options for hover in the plugin config panel, a great code example of how to allow for highlight customization.
- [Inventory Setups](https://github.com/dillydill123/inventory-setups): has highlighting functionality in its plugin config panel, but doesn't apply highlights to the bank interface. Notably, Inventory Setups also has fuzzy detection. A great code example of how to implement a proper fuzzy search, compare layout items to current equipment and inventory, and implement a display of gear/inventory to edit.

## Architectural notes

- Bank Tags and its layout settings is the source of truth for comparison to the current player equipment and inventory.
- Inventory Setups uses JSON as its import/export format, while Bank Tags uses a comma-separated string. Inventory Setups has the functionality to export its settings as a Bank Tag tab, which we should examine when implementing fuzzy search and saving configurations per-layout.
