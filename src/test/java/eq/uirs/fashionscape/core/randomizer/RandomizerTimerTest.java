package eq.uirs.fashionscape.core.randomizer;

import eq.uirs.fashionscape.core.event.RandomizerTimerChanged;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import net.runelite.client.eventbus.EventBus;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

public class RandomizerTimerTest
{
	private ScheduledExecutorService executor;
	private EventBus eventBus;
	private ScheduledFuture<?> future;
	private RandomizerTimer timer;

	@BeforeEach
	void setUp()
	{
		executor = mock(ScheduledExecutorService.class);
		eventBus = mock(EventBus.class);
		future = mock(ScheduledFuture.class);
		doReturn(future).when(executor).scheduleAtFixedRate(any(), anyLong(), anyLong(), any());
		timer = new RandomizerTimer(executor, eventBus);
	}

	@Test
	void startSchedulesAfterOneInterval()
	{
		Runnable task = () -> {};
		timer.start(5, task);
		verify(executor).scheduleAtFixedRate(task, 5, 5, TimeUnit.SECONDS);
		verify(eventBus).post(new RandomizerTimerChanged(true));
		assertTrue(timer.isRunning());
	}

	@Test
	void restartCancelsThePreviousTask()
	{
		timer.start(5, () -> {});
		timer.start(10, () -> {});
		verify(future, times(1)).cancel(false);
		assertTrue(timer.isRunning());
	}

	@Test
	void stopCancelsAndReportsOnce()
	{
		timer.start(5, () -> {});
		timer.stop();
		timer.stop();
		verify(future).cancel(false);
		verify(eventBus, times(1)).post(new RandomizerTimerChanged(false));
		assertFalse(timer.isRunning());
	}

	@Test
	void stopWithoutStartingDoesNothing()
	{
		timer.stop();
		verify(eventBus, never()).post(any());
	}
}
