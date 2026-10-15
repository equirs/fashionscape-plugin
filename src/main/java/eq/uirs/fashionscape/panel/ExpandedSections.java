package eq.uirs.fashionscape.panel;

import eq.uirs.fashionscape.core.utils.ConfigValues;
import javax.inject.Inject;
import lombok.RequiredArgsConstructor;

/**
 * Persists which collapsible panel sections are open, one config key per section
 */
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class ExpandedSections
{
	private final ConfigValues config;

	public boolean isExpanded(String key, boolean fallback)
	{
		return config.get(key, Boolean.class, fallback);
	}

	public void setExpanded(String key, boolean expanded)
	{
		config.set(key, expanded);
	}
}
