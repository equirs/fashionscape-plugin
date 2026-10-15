package eq.uirs.fashionscape.panel.search;

import eq.uirs.fashionscape.FashionscapeConfig;
import javax.inject.Inject;
import lombok.RequiredArgsConstructor;
import net.runelite.client.config.ConfigManager;

/**
 * Persists which filter panel sections are open
 */
@RequiredArgsConstructor(onConstructor_ = {@Inject})
class FilterSections
{
	private static final String KEY_SLOTS_EXPANDED = "searchSlotsExpanded";
	private static final String KEY_FILTERS_EXPANDED = "searchFiltersExpanded";

	private final ConfigManager configManager;

	// the slots section starts open. slots used to be always visible
	boolean isSlotsExpanded()
	{
		return get(KEY_SLOTS_EXPANDED, true);
	}

	void setSlotsExpanded(boolean expanded)
	{
		configManager.setConfiguration(FashionscapeConfig.GROUP, KEY_SLOTS_EXPANDED, expanded);
	}

	boolean isFiltersExpanded()
	{
		return get(KEY_FILTERS_EXPANDED, false);
	}

	void setFiltersExpanded(boolean expanded)
	{
		configManager.setConfiguration(FashionscapeConfig.GROUP, KEY_FILTERS_EXPANDED, expanded);
	}

	private boolean get(String key, boolean fallback)
	{
		Boolean value = configManager.getConfiguration(FashionscapeConfig.GROUP, key, Boolean.class);
		return value != null ? value : fallback;
	}
}
