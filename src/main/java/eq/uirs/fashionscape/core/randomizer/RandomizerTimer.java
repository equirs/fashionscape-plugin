package eq.uirs.fashionscape.core.randomizer;

import eq.uirs.fashionscape.core.event.RandomizerTimerChanged;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;
import net.runelite.client.eventbus.EventBus;

/**
 * Runs shuffle on an interval until stopped.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class RandomizerTimer
{
	private final ScheduledExecutorService executor;
	private final EventBus eventBus;

	@Nullable
	private ScheduledFuture<?> future;

	// replaces any running task. The first run happens after one interval
	public synchronized void start(int seconds, Runnable task)
	{
		cancel();
		future = executor.scheduleAtFixedRate(task, seconds, seconds, TimeUnit.SECONDS);
		eventBus.post(new RandomizerTimerChanged(true));
	}

	public synchronized void stop()
	{
		if (cancel())
		{
			eventBus.post(new RandomizerTimerChanged(false));
		}
	}

	public synchronized boolean isRunning()
	{
		return future != null;
	}

	// returns whether a task was running
	private boolean cancel()
	{
		if (future == null)
		{
			return false;
		}
		future.cancel(false);
		future = null;
		return true;
	}
}
