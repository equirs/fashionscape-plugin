package eq.uirs.fashionscape.core.utils;

import eq.uirs.fashionscape.FashionscapeConfig;
import javax.annotation.Nullable;
import javax.inject.Inject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;

/**
 * Reads and writes plugin config keys that the panels own instead of the plugin's settings
 */
@Slf4j
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class ConfigValues
{
	private final ConfigManager configManager;

	public <T> T get(String key, Class<T> type, T fallback)
	{
		T value = get(key, type);
		return value != null ? value : fallback;
	}

	// returns null for unset keys and values that don't parse
	@Nullable
	public <T> T get(String key, Class<T> type)
	{
		try
		{
			return configManager.getConfiguration(FashionscapeConfig.GROUP, key, type);
		}
		catch (IllegalArgumentException e)
		{
			log.debug("ignoring invalid config {}", key, e);
			return null;
		}
	}

	// a null value unsets the key
	public void set(String key, @Nullable Object value)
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
