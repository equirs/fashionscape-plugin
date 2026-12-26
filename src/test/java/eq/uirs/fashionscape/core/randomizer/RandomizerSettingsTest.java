package eq.uirs.fashionscape.core.randomizer;

import eq.uirs.fashionscape.FashionscapeConfig;
import eq.uirs.fashionscape.core.utils.ConfigValues;
import net.runelite.client.config.ConfigManager;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class RandomizerSettingsTest
{
	private static final String GROUP = FashionscapeConfig.GROUP;

	private ConfigManager configManager;
	private RandomizerSettings settings;

	@BeforeEach
	void setUp()
	{
		configManager = mock(ConfigManager.class);
		settings = new RandomizerSettings(new ConfigValues(configManager));
	}

	@Test
	void excludedBaseModelsTurnOffBaseModelsAndColors()
	{
		when(configManager.getConfiguration(GROUP, "excludeBaseModels", Boolean.class)).thenReturn(true);
		settings.isBaseModels();
		verify(configManager).setConfiguration(GROUP, "randomizeBaseModels", false);
		verify(configManager).setConfiguration(GROUP, "randomizeColors", false);
		verify(configManager).unsetConfiguration(GROUP, "excludeBaseModels");
	}

	@Test
	void includedBaseModelsOnlyUnsetTheOldKey()
	{
		when(configManager.getConfiguration(GROUP, "excludeBaseModels", Boolean.class)).thenReturn(false);
		settings.isColors();
		verify(configManager, never()).setConfiguration(anyString(), anyString(), any(Object.class));
		verify(configManager).unsetConfiguration(GROUP, "excludeBaseModels");
	}

	@Test
	void everythingIsRandomizedByDefault()
	{
		assertTrue(settings.isItems());
		assertTrue(settings.isBaseModels());
		assertTrue(settings.isColors());
		assertTrue(settings.isUseFilters());
		verify(configManager, never()).unsetConfiguration(eq(GROUP), anyString());
	}

	@Test
	void timerSecondsStayInRange()
	{
		when(configManager.getConfiguration(GROUP, "randomizerTimerSeconds", Integer.class)).thenReturn(1);
		assertEquals(RandomizerSettings.MIN_TIMER_SECONDS, settings.getTimerSeconds());
		when(configManager.getConfiguration(GROUP, "randomizerTimerSeconds", Integer.class)).thenReturn(100_000);
		assertEquals(RandomizerSettings.MAX_TIMER_SECONDS, settings.getTimerSeconds());
	}

	@Test
	void depthKeepsTheIntelligenceKey()
	{
		when(configManager.getConfiguration(GROUP, "randomizerIntelligence", RandomizerDepth.class))
			.thenReturn(RandomizerDepth.HIGH);
		assertEquals(RandomizerDepth.HIGH, settings.getDepth());
		assertEquals("High", RandomizerDepth.HIGH.toString());
	}
}
