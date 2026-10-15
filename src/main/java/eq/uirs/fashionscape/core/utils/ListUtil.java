package eq.uirs.fashionscape.core.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

public class ListUtil
{
	/**
	 * Takes up to n random elements that pass the filter. Stops testing elements once n are found.
	 * Note that this function rearranges the list argument's contents.
	 * Implementation is based on the Fisher-Yates shuffle algorithm.
	 */
	public static <T> List<T> takeRandomMatches(List<T> list, int n, Predicate<T> filter, Random random)
	{
		List<T> result = new ArrayList<>();
		for (int i = list.size() - 1; i >= 0 && result.size() < n; i--)
		{
			Collections.swap(list, i, random.nextInt(i + 1));
			T element = list.get(i);
			if (filter.test(element))
			{
				result.add(element);
			}
		}
		return result;
	}
}
