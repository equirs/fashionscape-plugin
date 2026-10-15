package eq.uirs.fashionscape.core.filter;

import eq.uirs.fashionscape.FashionscapeConfig;
import eq.uirs.fashionscape.core.event.FiltersChanged;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;

/**
 * Holds the item filters that search and the randomizer share,
 * persisted in config with one key per filter
 */
@Slf4j
@Singleton
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class FilterStore
{
	private static final String KEY_MEMBERSHIP = "searchMembership";
	private static final String KEY_TRADEABLE = "searchTradeable";
	private static final String KEY_COMBAT_STATS = "searchCombatStats";
	private static final String KEY_VALUE_SOURCE = "searchValueSource";
	private static final String KEY_MIN_VALUE = "searchMinValue";
	private static final String KEY_MAX_VALUE = "searchMaxValue";
	// the old "exclude members items" toggle
	private static final String KEY_LEGACY_EXCLUDE_MEMBERS = "excludeMembersItems";

	private final ConfigManager configManager;
	private final EventBus eventBus;

	// loaded on first use
	@Nullable
	private ItemFilters filters;

	public synchronized ItemFilters get()
	{
		if (filters == null)
		{
			filters = load();
		}
		return filters;
	}

	public synchronized void set(ItemFilters newFilters)
	{
		filters = newFilters;
		save(newFilters);
		eventBus.post(new FiltersChanged(newFilters));
	}

	private ItemFilters load()
	{
		ItemFilters defaults = ItemFilters.DEFAULT;
		Membership membership = get(KEY_MEMBERSHIP, Membership.class);
		boolean firstLoad = membership == null;
		if (firstLoad)
		{
			boolean excludeMembers = Boolean.TRUE.equals(get(KEY_LEGACY_EXCLUDE_MEMBERS, Boolean.class));
			membership = excludeMembers ? Membership.F2P : defaults.getMembership();
		}
		ItemFilters loaded = defaults
			.withMembership(membership)
			.withTradeable(getOrDefault(KEY_TRADEABLE, TriState.class, defaults.getTradeable()))
			.withCombatStats(getOrDefault(KEY_COMBAT_STATS, TriState.class, defaults.getCombatStats()))
			.withValueSource(getOrDefault(KEY_VALUE_SOURCE, ValueSource.class, defaults.getValueSource()))
			.withMinValue(get(KEY_MIN_VALUE, Integer.class))
			.withMaxValue(get(KEY_MAX_VALUE, Integer.class));
		if (firstLoad)
		{
			// saves the seeded membership so it isn't read from the old toggle again
			save(loaded);
		}
		return loaded;
	}

	private void save(ItemFilters filters)
	{
		set(KEY_MEMBERSHIP, filters.getMembership());
		set(KEY_TRADEABLE, filters.getTradeable());
		set(KEY_COMBAT_STATS, filters.getCombatStats());
		set(KEY_VALUE_SOURCE, filters.getValueSource());
		set(KEY_MIN_VALUE, filters.getMinValue());
		set(KEY_MAX_VALUE, filters.getMaxValue());
	}

	private <T> T getOrDefault(String key, Class<T> type, T fallback)
	{
		T value = get(key, type);
		return value != null ? value : fallback;
	}

	@Nullable
	private <T> T get(String key, Class<T> type)
	{
		try
		{
			return configManager.getConfiguration(FashionscapeConfig.GROUP, key, type);
		}
		catch (IllegalArgumentException e)
		{
			log.debug("ignoring invalid filter config {}", key, e);
			return null;
		}
	}

	private void set(String key, @Nullable Object value)
	{
		if (value == null)
		{
			configManager.unsetConfiguration(FashionscapeConfig.GROUP, key);
		}
		else
		{
			configManager.setConfiguration(FashionscapeConfig.GROUP, key, value);
		}
	}
}
