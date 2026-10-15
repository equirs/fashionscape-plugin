package eq.uirs.fashionscape.core.randomizer;

import eq.uirs.fashionscape.colors.ColorScorer;
import eq.uirs.fashionscape.core.Diff;
import eq.uirs.fashionscape.core.SlotInfo;
import eq.uirs.fashionscape.core.filter.FilterStore;
import eq.uirs.fashionscape.core.filter.ItemFilters;
import eq.uirs.fashionscape.core.filter.ItemProperties;
import eq.uirs.fashionscape.core.layer.Layers;
import eq.uirs.fashionscape.core.layer.Locks;
import eq.uirs.fashionscape.core.model.ModelInfo;
import eq.uirs.fashionscape.core.utils.KitUtil;
import eq.uirs.fashionscape.core.utils.ListUtil;
import eq.uirs.fashionscape.data.color.ColorType;
import eq.uirs.fashionscape.data.color.Colorable;
import eq.uirs.fashionscape.data.kit.JawIcon;
import eq.uirs.fashionscape.data.kit.JawKit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;
import net.runelite.api.kit.KitType;
import net.runelite.client.game.ItemManager;

/**
 * Randomizes the outfit, or rerolls one slot, the jaw icon or one color. Call on the client thread.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class Randomizer
{
	// the chance of trying an icon when not matching on color
	private static final double ICON_CHANCE = 0.67;
	// icons only show when they match the outfit this closely
	private static final double ICON_MIN_SCORE = 0.75;

	private final Layers layers;
	private final Locks locks;
	private final ColorScorer colorScorer;
	private final ItemManager itemManager;
	private final ItemPool itemPool;
	private final FilterStore filterStore;
	private final RandomizerSettings settings;

	private final Random random = new Random();

	/**
	 * Randomizes every unlocked part of the outfit, as settings allow
	 */
	public Diff shuffle()
	{
		if (settings.getDepth() != RandomizerDepth.NONE)
		{
			computeFixedColorScores();
		}
		Diff diff = Diff.empty();
		// first, try to occupy all unlocked slots with items
		List<SlotInfo> slottedItems = settings.isItems() ? findItems() : new ArrayList<>();
		for (SlotInfo item : slottedItems)
		{
			diff = Diff.merge(layers.set(item.getSlot(), item, false), diff);
		}

		// next, try to occupy remaining slots with random kits (no color scoring since they're recolor-able).
		// a kit would replace the item in its slot, so kits keep away from items that aren't being randomized
		List<SlotInfo> occupiedItems = settings.isItems() ? slottedItems :
			new ArrayList<>(layers.getVirtualModels().getItems().getAll().values());
		for (SlotInfo kit : findKits(occupiedItems))
		{
			diff = Diff.merge(layers.set(kit.getSlot(), kit, false), diff);
		}

		JawIcon icon = findIcon();
		if (icon != null)
		{
			diff = Diff.merge(layers.setIcon(icon, false), diff);
		}

		// lastly, shuffle the player's base model colors
		for (Map.Entry<ColorType, Colorable> entry : findColors().entrySet())
		{
			ColorType colorType = entry.getKey();
			diff = Diff.merge(layers.setColor(colorType, entry.getValue().getColorId(colorType), false), diff);
		}
		return diff;
	}

	/**
	 * Picks a new item for the slot, or a new base model if no item fits. Unlike a shuffle, ignores the slot's own
	 * lock.
	 */
	public Diff rerollSlot(KitType slot)
	{
		prepareRerollScores();
		// jaw items are icons, which reroll separately
		SlotInfo pick = settings.isItems() && slot != KitType.JAW ? rerollItem(slot) : null;
		if (pick == null && settings.isBaseModels())
		{
			pick = rerollKit(slot);
		}
		return pick != null ? layers.set(slot, pick, false) : Diff.empty();
	}

	// ignores the icon lock
	public Diff rerollIcon()
	{
		if (!settings.isBaseModels())
		{
			return Diff.empty();
		}
		prepareRerollScores();
		JawIcon current = layers.getVirtualModels().getIcon();
		List<JawIcon> icons = iconCandidates();
		icons.remove(current != null ? current : JawIcon.NOTHING);
		if (icons.isEmpty())
		{
			return Diff.empty();
		}
		RandomizerDepth depth = settings.getDepth();
		// CURSED picks the worst match instead
		int multiplier = depth == RandomizerDepth.CURSED ? -1 : 1;
		JawIcon pick = depth == RandomizerDepth.NONE ? randomOf(icons) : icons.stream()
			.max(Comparator.comparingDouble(i -> multiplier * iconScore(i)))
			.orElse(icons.get(0));
		return layers.setIcon(pick, false);
	}

	// ignores the color's lock
	public Diff rerollColor(ColorType type)
	{
		if (!settings.isColors())
		{
			return Diff.empty();
		}
		prepareRerollScores();
		Integer currentId = layers.getVirtualModels().getColors().get(type);
		Colorable pick = pickColor(type, currentId);
		return pick != null ? layers.setColor(type, pick.getColorId(type), false) : Diff.empty();
	}

	// shuffles score against the parts of the outfit that won't change: locked ones and those not being randomized
	private void computeFixedColorScores()
	{
		ModelInfo info = layers.getVirtualModels();
		Map<KitType, Integer> fixedItems = info.getItems().getAll().values().stream()
			.filter(i -> locks.contains(i.getSlot()) || !settings.isItems())
			.collect(Collectors.toMap(SlotInfo::getSlot, SlotInfo::getItemId));
		boolean iconFixed = locks.isIcon() || !settings.isBaseModels();
		if (iconFixed && info.getIcon() != null && info.getIcon() != JawIcon.NOTHING)
		{
			// consider only the icon part of the model, not the built-in facial hair
			Integer iconItemId = JawKit.NO_JAW.getIconItemId(info.getIcon());
			if (iconItemId != null)
			{
				fixedItems.put(KitType.JAW, iconItemId);
			}
		}
		Map<ColorType, Colorable> fixedColors = info.getColors().getAllColorable().entrySet().stream()
			.filter(e -> locks.getColor(e.getKey()) || !settings.isColors())
			.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
		colorScorer.setPlayerInfo(fixedItems, fixedColors);
	}

	// rerolls score against everything else in the outfit
	private void prepareRerollScores()
	{
		if (settings.getDepth() != RandomizerDepth.NONE)
		{
			colorScorer.updatePlayerInfo();
		}
	}

	private List<SlotInfo> findItems()
	{
		List<KitType> remainingItemSlots = Arrays.stream(KitType.values())
			.filter(s -> !locks.contains(s))
			.collect(Collectors.toList());
		Collections.shuffle(remainingItemSlots, random);
		List<SlotInfo> result = new ArrayList<>();
		while (!remainingItemSlots.isEmpty())
		{
			KitType slot = remainingItemSlots.remove(0);
			// skip jaw items, as these are handled later as icons
			if (slot == KitType.JAW)
			{
				continue;
			}
			// items can only hide slots that are still open
			SlotInfo bestMatch = pickItem(slot, itemCheck(slot, new HashSet<>(remainingItemSlots)));
			if (bestMatch == null)
			{
				continue;
			}
			result.add(bestMatch);
			// also remove slots that the match hides
			bestMatch.getHidden().forEach(remainingItemSlots::remove);
			colorScorer.addPlayerInfo(bestMatch.getSlot(), bestMatch.getItemId());
		}
		return result;
	}

	// the item may hide any slot that isn't locked
	@Nullable
	private SlotInfo rerollItem(KitType slot)
	{
		SlotInfo current = layers.getVirtualModels().getItems().get(slot);
		Predicate<SlotInfo> check = itemCheck(slot, EnumSet.allOf(KitType.class))
			.and(item -> !item.equals(current));
		return pickItem(slot, check);
	}

	// returns a check for items that only hide open slots, pass the filters and don't conflict with other locks
	private Predicate<SlotInfo> itemCheck(KitType slot, Set<KitType> openSlots)
	{
		ItemFilters filters = activeFilters();
		// the lock check only varies by hidden slots while layers stay unchanged
		Map<Set<KitType>, Boolean> allowedByHidden = new HashMap<>();
		return item -> {
			Set<KitType> hidden = item.getHidden();
			boolean hidesOnlyOpenSlots = openSlots.containsAll(hidden);
			return hidesOnlyOpenSlots && matchesFilters(item.getItemId(), filters) &&
				allowedByHidden.computeIfAbsent(hidden, h -> fitsOtherLocks(slot, item));
		};
	}

	// ignores the slot's own lock, which shuffles never pick for and rerolls override
	private boolean fitsOtherLocks(KitType slot, SlotInfo info)
	{
		Set<KitType> conflicts = locks.conflictingSlots(slot, info);
		conflicts.remove(slot);
		return conflicts.isEmpty();
	}

	// compares a random sample of items, sized by depth. Returns null if no item passes the check
	@Nullable
	private SlotInfo pickItem(KitType slot, Predicate<SlotInfo> check)
	{
		RandomizerDepth depth = settings.getDepth();
		List<SlotInfo> candidates = ListUtil.takeRandomMatches(itemPool.inSlot(slot), depth.getCandidates(), check,
			random);
		if (candidates.isEmpty())
		{
			return null;
		}
		// CURSED picks the worst match instead
		int multiplier = depth == RandomizerDepth.CURSED ? -1 : 1;
		SlotInfo best = candidates.get(0);
		double bestScore = Double.NEGATIVE_INFINITY;
		for (SlotInfo candidate : candidates)
		{
			double score = multiplier * colorScorer.score(candidate.getItemId(), slot);
			if (score > bestScore)
			{
				best = candidate;
				bestScore = score;
			}
		}
		return best;
	}

	private List<SlotInfo> findKits(List<SlotInfo> existingItems)
	{
		List<SlotInfo> result = new ArrayList<>();
		Integer gender = layers.getGender();
		if (gender == null || !settings.isBaseModels())
		{
			return result;
		}
		for (KitType slot : KitType.values())
		{
			// kit id doesn't matter, just need to check if kit is allowed for current locks
			boolean allowed = locks.isAllowed(slot, SlotInfo.kit(0, slot));
			boolean shown = existingItems.stream().noneMatch(item -> item.getSlot() == slot || item.hides(slot));
			List<SlotInfo> candidates = kitCandidates(slot, gender);
			if (allowed && shown && !candidates.isEmpty())
			{
				result.add(randomOf(candidates));
			}
		}
		return result;
	}

	@Nullable
	private SlotInfo rerollKit(KitType slot)
	{
		Integer gender = layers.getGender();
		// kit id doesn't matter, just need to check the other locks
		if (gender == null || !fitsOtherLocks(slot, SlotInfo.kit(0, slot)))
		{
			return null;
		}
		Integer currentKitId = layers.getVirtualModels().getKits().get(slot);
		List<SlotInfo> candidates = kitCandidates(slot, gender).stream()
			.filter(k -> !Objects.equals(k.getKitId(), currentKitId))
			.collect(Collectors.toList());
		return candidates.isEmpty() ? null : randomOf(candidates);
	}

	// only kits applicable to the gender
	private static List<SlotInfo> kitCandidates(KitType slot, int gender)
	{
		return KitUtil.KIT_TYPE_TO_KITS.getOrDefault(slot, new ArrayList<>()).stream()
			.filter(k -> !k.isHidden() && k.getKitId(gender) != null && k != JawKit.NO_JAW)
			.map(k -> SlotInfo.kit(k, gender))
			.collect(Collectors.toList());
	}

	// returns null to leave the icon as is
	@Nullable
	private JawIcon findIcon()
	{
		if (locks.isIcon() || !settings.isBaseModels())
		{
			return null;
		}
		List<JawIcon> icons = iconCandidates();
		RandomizerDepth depth = settings.getDepth();
		if (depth == RandomizerDepth.NONE || depth == RandomizerDepth.CURSED)
		{
			return random.nextDouble() < ICON_CHANCE ? randomOf(icons) : JawIcon.NOTHING;
		}
		return icons.stream()
			.filter(i -> iconScore(i) > ICON_MIN_SCORE)
			.max(Comparator.comparingDouble(this::iconScore))
			.orElse(JawIcon.NOTHING);
	}

	// icons that pass the filters. "No icon" has no item, so it always passes
	private List<JawIcon> iconCandidates()
	{
		ItemFilters filters = activeFilters();
		return Arrays.stream(JawIcon.values())
			.filter(i -> {
				Integer itemId = JawKit.NO_JAW.getIconItemId(i);
				return itemId == null || matchesFilters(itemId, filters);
			})
			.collect(Collectors.toList());
	}

	private double iconScore(JawIcon icon)
	{
		Integer itemId = JawKit.NO_JAW.getIconItemId(icon);
		return itemId != null ? colorScorer.score(itemId, KitType.JAW) : 0;
	}

	private Map<ColorType, Colorable> findColors()
	{
		Map<ColorType, Colorable> result = new HashMap<>();
		if (!settings.isColors())
		{
			return result;
		}
		for (ColorType colorType : ColorType.values())
		{
			if (locks.getColor(colorType))
			{
				continue;
			}
			Colorable best = pickColor(colorType, null);
			if (best != null)
			{
				result.put(colorType, best);
				colorScorer.addPlayerColor(colorType, best);
			}
		}
		return result;
	}

	// compares a random sample of colors, sized by depth. Returns null if only the excluded color exists
	@Nullable
	private Colorable pickColor(ColorType type, @Nullable Integer excludedId)
	{
		List<Colorable> colorables = Arrays.stream(type.getColorables())
			.filter(c -> !Objects.equals(c.getColorId(type), excludedId))
			.collect(Collectors.toList());
		if (colorables.isEmpty())
		{
			return null;
		}
		Collections.shuffle(colorables, random);
		RandomizerDepth depth = settings.getDepth();
		int multiplier = depth == RandomizerDepth.CURSED ? -1 : 1;
		return colorables.stream()
			.limit(colorSampleSize(depth, colorables.size()))
			.max(Comparator.comparingDouble(c -> colorScorer.score(c, type) * multiplier))
			.orElse(colorables.get(0));
	}

	private static int colorSampleSize(RandomizerDepth depth, int colorCount)
	{
		switch (depth)
		{
			case LOW:
				return Math.max(1, colorCount / 4);
			case MODERATE:
			case CURSED:
				return Math.max(1, colorCount / 2);
			case HIGH:
				return colorCount;
			default:
				return 1;
		}
	}

	private ItemFilters activeFilters()
	{
		return settings.isUseFilters() ? filterStore.get() : ItemFilters.DEFAULT;
	}

	private boolean matchesFilters(int itemId, ItemFilters filters)
	{
		return filters.matches(() -> ItemProperties.of(itemManager.getItemComposition(itemId), itemManager));
	}

	private <T> T randomOf(List<T> options)
	{
		return options.get(random.nextInt(options.size()));
	}
}
