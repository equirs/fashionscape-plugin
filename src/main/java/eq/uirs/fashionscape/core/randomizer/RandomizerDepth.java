package eq.uirs.fashionscape.core.randomizer;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Determines how many random candidates per slot are compared on color to pick the best match
 */
@Getter
@RequiredArgsConstructor
public enum RandomizerDepth
{
	NONE(1),
	LOW(10),
	MODERATE(50),
	HIGH(100),
	CURSED(50); // prefers mismatched colors

	private final int candidates;

	// shown in the depth dropdown. Text.titleCase can't be used here because it calls toString
	@Override
	public String toString()
	{
		return name().charAt(0) + name().substring(1).toLowerCase();
	}
}
