package eq.uirs.fashionscape.core.randomizer;

import eq.uirs.fashionscape.core.utils.ConfigValues;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;

/**
 * Randomizer options set in the panel, persisted in config with one key per option
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class RandomizerSettings
{
	public static final int MIN_TIMER_SECONDS = 3;
	public static final int MAX_TIMER_SECONDS = 600;

	// kept from when depth was the "intelligence" plugin setting
	private static final String KEY_DEPTH = "randomizerIntelligence";
	private static final String KEY_ITEMS = "randomizeItems";
	private static final String KEY_BASE_MODELS = "randomizeBaseModels";
	private static final String KEY_COLORS = "randomizeColors";
	private static final String KEY_USE_FILTERS = "randomizerUseFilters";
	private static final String KEY_TIMER_SECONDS = "randomizerTimerSeconds";
	// the old "exclude base models" plugin setting, which also excluded colors
	private static final String KEY_LEGACY_EXCLUDE_BASE = "excludeBaseModels";

	private final ConfigValues config;

	private boolean migrated;

	public RandomizerDepth getDepth()
	{
		return config.get(KEY_DEPTH, RandomizerDepth.class, RandomizerDepth.LOW);
	}

	public void setDepth(RandomizerDepth depth)
	{
		config.set(KEY_DEPTH, depth);
	}

	public boolean isItems()
	{
		return config.get(KEY_ITEMS, Boolean.class, true);
	}

	public void setItems(boolean items)
	{
		config.set(KEY_ITEMS, items);
	}

	// includes the jaw icon
	public synchronized boolean isBaseModels()
	{
		migrateExcludeBase();
		return config.get(KEY_BASE_MODELS, Boolean.class, true);
	}

	public void setBaseModels(boolean baseModels)
	{
		config.set(KEY_BASE_MODELS, baseModels);
	}

	public synchronized boolean isColors()
	{
		migrateExcludeBase();
		return config.get(KEY_COLORS, Boolean.class, true);
	}

	public void setColors(boolean colors)
	{
		config.set(KEY_COLORS, colors);
	}

	public boolean isUseFilters()
	{
		return config.get(KEY_USE_FILTERS, Boolean.class, true);
	}

	public void setUseFilters(boolean useFilters)
	{
		config.set(KEY_USE_FILTERS, useFilters);
	}

	public int getTimerSeconds()
	{
		int seconds = config.get(KEY_TIMER_SECONDS, Integer.class, 5);
		return Math.max(MIN_TIMER_SECONDS, Math.min(MAX_TIMER_SECONDS, seconds));
	}

	public void setTimerSeconds(int seconds)
	{
		config.set(KEY_TIMER_SECONDS, seconds);
	}

	private void migrateExcludeBase()
	{
		if (migrated)
		{
			return;
		}
		migrated = true;
		Boolean excludeBase = config.get(KEY_LEGACY_EXCLUDE_BASE, Boolean.class);
		if (excludeBase == null)
		{
			return;
		}
		if (excludeBase)
		{
			setBaseModels(false);
			setColors(false);
		}
		config.set(KEY_LEGACY_EXCLUDE_BASE, null);
	}
}
