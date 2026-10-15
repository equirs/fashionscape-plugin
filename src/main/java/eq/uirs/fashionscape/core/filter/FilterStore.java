package eq.uirs.fashionscape.core.filter;

import eq.uirs.fashionscape.core.event.FiltersChanged;
import eq.uirs.fashionscape.core.utils.ConfigValues;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;
import net.runelite.client.eventbus.EventBus;

/**
 * Holds the item filters that search and the randomizer share,
 * persisted in config with one key per filter
 */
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

	private final ConfigValues config;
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
		Membership membership = config.get(KEY_MEMBERSHIP, Membership.class);
		boolean firstLoad = membership == null;
		if (firstLoad)
		{
			boolean excludeMembers = config.get(KEY_LEGACY_EXCLUDE_MEMBERS, Boolean.class, false);
			membership = excludeMembers ? Membership.F2P : defaults.getMembership();
		}
		ItemFilters loaded = defaults
			.withMembership(membership)
			.withTradeable(config.get(KEY_TRADEABLE, TriState.class, defaults.getTradeable()))
			.withCombatStats(config.get(KEY_COMBAT_STATS, TriState.class, defaults.getCombatStats()))
			.withValueSource(config.get(KEY_VALUE_SOURCE, ValueSource.class, defaults.getValueSource()))
			.withMinValue(config.get(KEY_MIN_VALUE, Integer.class))
			.withMaxValue(config.get(KEY_MAX_VALUE, Integer.class));
		if (firstLoad)
		{
			// saves the seeded membership so it isn't read from the old toggle again
			save(loaded);
		}
		return loaded;
	}

	private void save(ItemFilters filters)
	{
		config.set(KEY_MEMBERSHIP, filters.getMembership());
		config.set(KEY_TRADEABLE, filters.getTradeable());
		config.set(KEY_COMBAT_STATS, filters.getCombatStats());
		config.set(KEY_VALUE_SOURCE, filters.getValueSource());
		config.set(KEY_MIN_VALUE, filters.getMinValue());
		config.set(KEY_MAX_VALUE, filters.getMaxValue());
	}
}
