package eq.uirs.fashionscape.colors;

import eq.uirs.fashionscape.core.CompositionHelper;
import eq.uirs.fashionscape.core.SlotInfo;
import eq.uirs.fashionscape.core.layer.Layers;
import eq.uirs.fashionscape.data.color.ColorType;
import eq.uirs.fashionscape.data.color.Colorable;
import eq.uirs.fashionscape.data.kit.JawIcon;
import eq.uirs.fashionscape.data.kit.JawKit;
import eq.uirs.fashionscape.remote.RemoteData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.PlayerComposition;
import net.runelite.api.kit.KitType;

@Slf4j
@Singleton
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class ColorScorer
{
	private final Layers layers;
	private final CompositionHelper compositionHelper;

	private final Map<KitType, List<ItemColorInfo>> kitColors = new ConcurrentHashMap<>();
	private final Map<ColorType, Colorable> playerColors = new ConcurrentHashMap<>();
	// outfit colors by excluded slot or color type, cleared whenever the outfit changes
	private final Map<Exclusion, Map<Integer, Double>> playerRgbCache = new ConcurrentHashMap<>();

	private Integer gender;

	@Value
	private static class Exclusion
	{
		KitType kit;
		ColorType color;
	}

	@Value
	private static class Score
	{
		// color similarity (scaled 0-1)
		double match;
		// area percentage (0-1) of the match, relative to item or player
		double percentage;
	}

	// this should be called before scoring if relying on current player info
	public void updatePlayerInfo()
	{
		playerRgbCache.clear();
		kitColors.clear();
		PlayerComposition composition = compositionHelper.getLocal();
		if (composition == null)
		{
			return;
		}
		playerColors.clear();
		playerColors.putAll(layers.getVirtualModels().getColors().getAllColorable());
		gender = composition.getGender();
		for (KitType slot : KitType.values())
		{
			SlotInfo slotInfo = layers.getVirtualModels().getItems().get(slot);
			if (slotInfo != null)
			{
				kitColors.put(slot, colorsFor(slotInfo.getItemId()));
			}
		}
		JawIcon icon = layers.getVirtualModels().getIcon();
		if (icon != null)
		{
			Integer iconItemId = JawKit.NO_JAW.getIconItemId(icon);
			if (iconItemId != null)
			{
				kitColors.put(KitType.JAW, colorsFor(iconItemId));
			}
		}
	}

	public void setPlayerInfo(Map<KitType, Integer> itemIds, Map<ColorType, Colorable> colors)
	{
		playerRgbCache.clear();
		kitColors.clear();
		playerColors.clear();
		playerColors.putAll(colors);
		for (Map.Entry<KitType, Integer> entry : itemIds.entrySet())
		{
			kitColors.put(entry.getKey(), colorsFor(entry.getValue()));
		}
		PlayerComposition composition = compositionHelper.getLocal();
		if (composition == null)
		{
			return;
		}
		gender = composition.getGender();
	}

	public void addPlayerInfo(KitType slot, Integer itemId)
	{
		if (itemId != null)
		{
			playerRgbCache.clear();
			kitColors.put(slot, colorsFor(itemId));
		}
	}

	public void addPlayerColor(ColorType type, Colorable colorable)
	{
		if (colorable != null)
		{
			playerRgbCache.clear();
			playerColors.put(type, colorable);
		}
	}

	/**
	 * scores color similarity between an item and the current player's outfit:
	 * 1 is a perfect match, 0 is a complete mismatch
	 */
	public double score(int itemId, KitType exclude)
	{
		List<ItemColorInfo> colors = colorsFor(itemId);
		return score(colors, exclude, null);
	}

	/**
	 * whether this item id is present color data. newly-released items may not be.
	 */
	public boolean hasColors(int itemId)
	{
		return !colorsFor(itemId).isEmpty();
	}

	/**
	 * whether the outfit has colors outside the excluded slot. items in that slot always score 0 otherwise.
	 */
	public boolean hasColorsExcept(KitType exclude)
	{
		return !getPlayerRgbInfo(exclude, null).isEmpty();
	}

	/**
	 * scores color similarity between a Colorable and the current player's outfit:
	 * 1 is a perfect match, 0 is a complete mismatch
	 */
	public double score(Colorable colorable, ColorType exclude)
	{
		int rgb = colorable.getColor().getRGB();
		List<ItemColorInfo> colors = Collections.singletonList(new ItemColorInfo(rgb, 1.0));
		return score(colors, null, exclude);
	}

	private double score(List<ItemColorInfo> colors, KitType excludeKit, ColorType excludeColor)
	{
		if (colors.isEmpty())
		{
			return 0;
		}
		Map<Integer, Double> playerInfo = getPlayerRgbInfo(excludeKit, excludeColor);
		if (playerInfo.isEmpty())
		{
			return 0;
		}
		// compute an aggregate score relative to the item/color target
		List<Score> scoresTarget = new ArrayList<>();
		for (ItemColorInfo c : colors)
		{
			playerInfo.entrySet().stream()
				.min(Comparator.comparingDouble(e -> colorDistance(c.rgb, e.getKey())))
				.map(e -> new Score(1.0 - colorDistance(c.rgb, e.getKey()), c.pct))
				.ifPresent(scoresTarget::add);
		}
		double targetScore = scoresTarget.stream()
			.mapToDouble(s -> s.match * s.match * s.percentage)
			.sum();
		// compute an aggregate score relative to the player
		List<Score> scoresPlayer = new ArrayList<>();
		for (Map.Entry<Integer, Double> e : playerInfo.entrySet())
		{
			colors.stream()
				.min(Comparator.comparingDouble(c -> colorDistance(c.rgb, e.getKey())))
				.map(c -> new Score(1.0 - colorDistance(c.rgb, e.getKey()), e.getValue()))
				.ifPresent(scoresPlayer::add);
		}
		double playerScore = scoresPlayer.stream()
			.mapToDouble(s -> s.match * s.match * s.percentage)
			.sum();
		// more weighting in relation to the target itself seems to yield better results
		return (3.0 * targetScore + playerScore) / 4.0;
	}

	// Standard Euclidean color distance scaled from 0 (best) to 1 (worst)
	private double colorDistance(int c1, int c2)
	{
		double deltaR = (((c1 >> 16) & 0xFF) - ((c2 >> 16) & 0xFF)) / 255.0;
		double deltaG = (((c1 >> 8) & 0xFF) - ((c2 >> 8) & 0xFF)) / 255.0;
		double deltaB = ((c1 & 0xFF) - (c2 & 0xFF)) / 255.0;
		return Math.sqrt((deltaR * deltaR + deltaG * deltaG + deltaB * deltaB) / 3.0);
	}

	private List<ItemColorInfo> colorsFor(int itemId)
	{
		GenderItemColors genderColors = RemoteData.ITEM_ID_TO_COLORS.get(itemId);
		if (genderColors != null)
		{
			if (genderColors.any != null)
			{
				return genderColors.any.itemColorInfo;
			}
			else if (gender != null)
			{
				switch (gender)
				{
					case 0:
						return genderColors.masc.itemColorInfo;
					case 1:
						return genderColors.fem.itemColorInfo;
				}
			}
		}
		return new ArrayList<>();
	}

	// Maps rgb -> summed percentage in player, excluding the given slot or color type
	private Map<Integer, Double> getPlayerRgbInfo(KitType excludeKit, ColorType excludeColor)
	{
		return playerRgbCache.computeIfAbsent(new Exclusion(excludeKit, excludeColor),
			e -> computePlayerRgbInfo(excludeKit, excludeColor));
	}

	private Map<Integer, Double> computePlayerRgbInfo(KitType excludeKit, ColorType excludeColor)
	{
		Map<Integer, Double> unscaled = kitColors.entrySet().stream()
			.filter(e -> e.getKey() != excludeKit)
			.map(Map.Entry::getValue)
			.flatMap(List::stream)
			.collect(Collectors.toMap(ItemColorInfo::getRgb, ItemColorInfo::getPct, Double::sum));
		Map<Integer, Double> unscaledColors = playerColors.entrySet().stream()
			.filter(e -> e.getKey() != excludeColor)
			.map(Map.Entry::getValue)
			.collect(Collectors.toMap(c -> c.getColor().getRGB(), c -> 1.0, Double::sum));
		unscaledColors.forEach((rgb, score) -> unscaled.merge(rgb, score, Double::sum));
		final Double scale = unscaled.values().stream().mapToDouble(d -> d).sum();
		return unscaled.entrySet().stream()
			.collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue() / scale));
	}
}
