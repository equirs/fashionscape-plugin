package eq.uirs.fashionscape.core.utils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

public class ListUtilTest
{
	private List<Integer> range(int n)
	{
		return IntStream.range(0, n).boxed().collect(Collectors.toCollection(ArrayList::new));
	}

	@Test
	void takesEveryMatchWhenFewerThanRequested()
	{
		List<Integer> matches = ListUtil.takeRandomMatches(range(10), 20, i -> i % 2 == 0, new Random(0));
		assertEquals(new HashSet<>(range(5).stream().map(i -> i * 2).collect(Collectors.toList())),
			new HashSet<>(matches));
	}

	@Test
	void takesNothing()
	{
		assertTrue(ListUtil.takeRandomMatches(range(5), 0, i -> true, new Random(0)).isEmpty());
	}

	@Test
	void takesDistinctMatches()
	{
		List<Integer> list = range(10);
		List<Integer> sample = ListUtil.takeRandomMatches(list, 4, i -> i > 2, new Random(0));
		assertEquals(4, sample.size());
		assertEquals(4, new HashSet<>(sample).size());
		assertTrue(sample.stream().allMatch(i -> i > 2));
	}

	@Test
	void stopsTestingOnceFound()
	{
		AtomicInteger tests = new AtomicInteger();
		ListUtil.takeRandomMatches(range(100), 3, i -> tests.incrementAndGet() > 0, new Random(0));
		assertEquals(3, tests.get());
	}

	@Test
	void deterministicSample()
	{
		List<Integer> a = ListUtil.takeRandomMatches(range(20), 6, i -> true, new Random(1));
		List<Integer> b = ListUtil.takeRandomMatches(range(20), 6, i -> true, new Random(1));
		assertEquals(a, b);
	}
}
