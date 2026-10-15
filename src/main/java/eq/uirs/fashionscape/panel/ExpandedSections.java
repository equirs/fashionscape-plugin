package eq.uirs.fashionscape.panel;

import eq.uirs.fashionscape.FashionscapeConfig;
import javax.inject.Inject;
import lombok.RequiredArgsConstructor;
import net.runelite.client.config.ConfigManager;

/**
 * Persists which collapsible panel sections are open, one config key per section
 */
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class ExpandedSections
{
	private final ConfigManager configManager;

	public boolean isExpanded(String key, boolean fallback)
	{
		Boolean value = configManager.getConfiguration(FashionscapeConfig.GROUP, key, Boolean.class);
		return value != null ? value : fallback;
	}

	public void setExpanded(String key, boolean expanded)
	{
		configManager.setConfiguration(FashionscapeConfig.GROUP, key, expanded);
	}
}
