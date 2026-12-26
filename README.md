# Fashionscape

[![Active Installs](http://img.shields.io/endpoint?url=https://api.runelite.net/pluginhub/shields/installs/plugin/fashionscape)](https://runelite.net/plugin-hub/show/fashionscape)
[![Plugin Rank](http://img.shields.io/endpoint?url=https://api.runelite.net/pluginhub/shields/rank/plugin/fashionscape)](https://runelite.net/plugin-hub/show/fashionscape)

RuneLite plugin that enables cosmetic changes to your character's equipped items, base models, colours, and more. Other
players can't see the changes this plugin makes; the intention is to provide a tool for players to preview what
different combinations of models look like on them.

***Disclaimer:*** This plugin isn't intended to be on all the time. Use at your own risk in dangerous areas of the game.
Your animations may only be correct while your character is idle.

## Update 2026 December: randomizer

The randomizer now has its own panel with more controls and options.

* The randomizer button opens the panel instead of randomizing directly. **Right-click** the button to randomize
  without opening it.
* The randomizer now follows your search filters. This replaces the "exclude members items" setting: set the membership
  filter to f2p if you want the old behaviour. You can turn off "Use search filters" to include every item.
* Locks have moved to the randomizer panel, and they now only affect the randomizer. You can change, clear, or undo locked
  slots here. Locks reset when you restart the client.
* **Right-click** a slot or colour in the "Locks" section to reroll only that lock/colour.
* The randomizer settings moved from the plugin config to the panel's "Options" section. "Intelligence" is now called
  "Depth", and you can choose whether to randomize items, base models, and colours.
* A new **timer** option can randomize for you every few seconds.
* Randomizing is now more efficient, and you can now undo up to 20 changes (previously 10).
* "Soft clear" has been removed, since clearing no longer affects locks.

See the [changelog](https://github.com/equirs/fashionscape-plugin/blob/master/CHANGELOG.md) for earlier updates.

## User guide

All the UI lives in a dedicated side panel. If the plugin is on, you'll find it near the bottom of the list (beneath
notes). Look for the dress form:

![Panel icon](icon.png)

The panel has a row of button controls, and below it, three tabs: items, base, and search.

![Top buttons](github-res/top_buttons.png)

#### Top controls

The buttons are, in order from left to right:

* Undo and redo last action (these are only enabled if you can perform them)
* A randomizer button, which opens the randomizer panel under the buttons (see "Randomizer" below). Right-click it to
  randomize without opening the panel.
* A loadouts button, which opens your saved loadouts over the tabs (see "Loadouts" below). It stays
  highlighted while the view is open.
* Clear button, which undoes everything you're wearing with the plugin.

#### Items tab

![Items tab](github-res/items_panel.png)

"Items" shows every item you're wearing via the plugin. Note that certain slots, like ammo, are not shown because no
items equipped in those slots change your appearance. Each item shows an icon that can be clicked to bring up a search
for new items in that slot. You can also clear out each slot with the "x" button on the right. If nothing is set in a
slot, it will display **"Not set"**, and you will see whatever your character is actually wearing in-game. If you'd like
to override what you're wearing to display nothing, this is possible by selecting **"Nothing"** in the search results
(note: this is only possible for certain item slots).

#### Base tab

![Base tab](github-res/base_panel.png)

"Base" is similar to "items", only this tab allows changing your character's base models and colours, essentially
combining every makeover NPC into one. The icons in this tab have a rounded border indicating the colour you've swapped
to (if you haven't changed the colour, it will show up as light gray). Note that torso+arms and hair+jaw slot colours
are connected, so changing one always changes the other. There is no search feature for these slots since there aren't
as many options; instead, **clicking the icon** brings up a dropdown to browse the colour/model options available. Also,
if you're seeing that the plugin is failing to fetch, you may **right-click the icon** to set the model to "nothing"
(this is intentionally obscure since you'll only need to do this if the plugin's requests are failing). Right-clicking
the icon a second time will toggle the model back to "not set".

There is also an option to change your character's icon (the ones used in Barbarian Assault and Soul Wars).
While these are technically items, their mechanics function more like base models, and the UI for this slot works
like all the others in "base".

#### Search tab

![Search tab](github-res/search_tab.png)

Here you can search for equipment to try on (by name or by [item ID](https://oldschool.runescape.wiki/w/Item_IDs)).
The results will update as you type.

The two buttons under the search bar show and hide the **slots** and **filters** sections. The slots button shows
which slot you're browsing. The filters button shows how many filters are active.

* Slots: pick an equipment slot, or "all" to search every slot.
* Filters: membership, has combat stats, tradeable (on the Grand Exchange), and value. For GE price or high alch
  value, enter a min and/or max, such as `10k` or `1.5m`. "Reset filters" sets every filter back to "any".
  Filters are saved between sessions.

Leaving the search bar empty shows every result for the selected slot. Searching an exact item ID always shows that
item, regardless of slot / filters. Hovering over an item will show a preview of what it looks like on your character.
When clicked, the item will update and will display as part of your outfit. If the item is already worn, clicking it
again removes it.

There are four sorting options:

* Default, which roughly orders results by release date (it actually just goes by item IDs; close enough)
* Alphabetical, pretty self-explanatory
* GE price, most valuable first. Prices are shown for each result where available.
* Colour match, which uses aggregated, area-weighted Euclidean colour distances of the "best-matching" colours for that
  result compared to the colours of all the items currently worn (excluding the slot you're currently browsing). With
  this option selected, you can also see the colour-coded percent match for that item.

#### Loadouts

Changes you make within the plugin can be stored as loadouts. These are saved to your RuneLite config.

* "+" saves your current look as a new loadout.
* Click a loadout to apply it. Like other changes, you can undo applying a loadout.
* The arrows and "x" in the top right reorder and delete loadouts. Reordering is only an option in "Custom"
  sort.
* **Right-click** a loadout to update it with your current look, rename it, or copy it to the clipboard.
* "Load current equipment" imports whatever you're wearing in-game.
* The "..." menu imports loadouts from the clipboard or from files, and can export all of them to one file. Imports
  accept both the new format and the legacy .txt format.

Each loadout shows some item icons, or base model names if it contains no items. A bar along the bottom shows any
colours you've set. Base models saved on a differently-gendered character are converted when they're applied.

#### Randomizer

The randomizer button opens a panel under the top buttons. **"Randomize"** gives each unlocked slot a random item or
base model, and shuffles your unlocked colours.

The randomizer only picks items that are shown for your search filters. For example, set the membership filter to f2p to
randomize only free-to-play items. While any filter is active, a line under "Randomize" shows how many filters you've
set. Click it to open the filters.

**Locks** keep parts of your look as they are when you randomize. Click "Locks" to expand the menu:

* Slot locks: one toggle per slot. Locked toggles show a lock in the corner.
* Colour locks: one swatch per colour, filled with your current colour.
* The "x" at the end of each row unlocks everything in that row.
* **Right-click** a slot, the jaw icon, or a colour to reroll just that one, even if it's locked.

Locks only affect the randomizer. You can still change, clear, or undo locked slots yourself. Locks reset when you
restart the client.

<details>
  <summary>Neat things you can do with locks:</summary>

* Lock the shield slot and randomize with weapons unlocked. All weapon results will be one-handed.
* Lock your player's hair/beard and randomize. All the head slot results will leave your hair and/or beard showing. A
  similar approach works for the arms slot and torso items.

</details>

Open **"Options"** to modify the randomizer behaviour:

* Depth: higher depths compare more random items on colour, which makes the results look more "matchy". "Cursed" picks
  the worst match instead.
* Randomize items, base models (including the icon slot), and colours: uncheck any of these to leave that part of your
  look unchanged when randomizing.
* Use search filters: if unchecked, the randomizer will consider every item. Otherwise, it will only consider results
  that match your filters.
* Randomize every N seconds: keeps randomizing on a timer (3 seconds at the fastest). The randomizer button turns orange
  while the timer runs. It stops when you randomize manually, click the clear button, log out, or if there's nothing
  left to randomize.

#### Configuration

There is a right-click option to **"copy-fashion"** on other players, which imports their entire look on your character,
including items, colours, and (if your genders match) base models. Since many other plugins provide player menu entries,
this feature can be toggled off.

## FAQ

Q: Isn't this hacking? Am I gonna get banned?

A: Again, other players can not see your outfits, and nothing is being sent to the server via this plugin. Using it is
not functionally affecting the game, so it's no different from other purely aesthetic plugins like resource packs.

Q: Why is it changing my character's arms / (facial) hair?

A: The client has no way of telling what your character's base models look like unless you reveal them, so it's using
some default models. The easiest fix is to un-equip your head- and torso-slot items once. You can re-equip your items
after doing this, and after you've done it once on your account, it shouldn't happen again.

Q: My animations mess up when I equip (...). Why?

Idle animations are currently the only scenario supported for now (after all, real fashionscapers are usually idle). If
you want to transmog your weapons and run around with them, I highly recommend trying out
the [weapon animation replacer](https://github.com/geheur/weapon-animation-replacer), which is also available on the
RuneLite plugin hub.

Q: Such-and-such item isn't showing up or looks janky, why?

If you notice some items look buggy or don't have the correct idle animation, please let me know by filing an issue
(note that I may take some time after a game update to fix my own data).

Feature suggestions, bug reports, and pull requests are all welcome. Please keep in mind that this plugin is intended to
be a tool for discovery and planning, and features that extend beyond that will probably not be implemented.
