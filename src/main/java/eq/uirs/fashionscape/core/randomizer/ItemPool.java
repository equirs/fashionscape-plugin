package eq.uirs.fashionscape.core.randomizer;

import eq.uirs.fashionscape.core.Exclusions;
import eq.uirs.fashionscape.core.FashionManager;
import eq.uirs.fashionscape.core.SlotInfo;
import eq.uirs.fashionscape.core.utils.ItemSlotUtil;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.RequiredArgsConstructor;
import net.runelite.api.Client;
import net.runelite.api.kit.KitType;
import net.runelite.client.game.ItemManager;

/**
 * Equippable items that the randomizer can pick, by slot. Excluded items are left out.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class ItemPool
{
	private final Client client;
	private final ItemManager itemManager;
	private final Exclusions exclusions;

	private final Map<KitType, List<SlotInfo>> itemsBySlot = new EnumMap<>(KitType.class);

	// call on the client thread, after exclusions load
	public void rebuild()
	{
		itemsBySlot.clear();
		Set<Integer> skips = exclusions.getAll();
		for (int i = 0; i < client.getItemCount(); i++)
		{
			int canonical = itemManager.canonicalize(i);
			// can skip banknote/placeholder items since the canonical version will come up eventually
			if (i != canonical || skips.contains(canonical))
			{
				continue;
			}
			KitType slot = ItemSlotUtil.getSlot(i, itemManager);
			if (slot != null)
			{
				itemsBySlot.computeIfAbsent(slot, s -> new ArrayList<>())
					.add(SlotInfo.lookUp(i + FashionManager.ITEM_OFFSET, slot));
			}
		}
	}

	// the randomizer samples by shuffling this list in place
	List<SlotInfo> inSlot(KitType slot)
	{
		if (itemsBySlot.isEmpty())
		{
			rebuild();
		}
		return itemsBySlot.getOrDefault(slot, new ArrayList<>());
	}
}
