package eq.uirs.fashionscape.panel.randomizer;

import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import javax.swing.SwingUtilities;
import lombok.RequiredArgsConstructor;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.ImageUtil;

/**
 * Shows item icons on lock toggles. Falls back to toggle's glyph
 */
@RequiredArgsConstructor
class SlotIconLoader
{
	private static final int ITEM_ICON_SIZE = 24;
	private static final int NO_ITEM = -1;

	private final ItemManager itemManager;
	// the item each toggle should show, so icons that finish loading after the item changed are dropped
	private final Map<LockToggle, Integer> shownItems = new ConcurrentHashMap<>();

	// call on the client thread
	void show(LockToggle toggle, BufferedImage glyph, @Nullable Integer itemId)
	{
		if (itemId == null)
		{
			shownItems.put(toggle, NO_ITEM);
			SwingUtilities.invokeLater(() -> toggle.setImage(glyph, null));
			return;
		}
		shownItems.put(toggle, itemId);
		String name = itemManager.getItemComposition(itemId).getMembersName();
		AsyncBufferedImage image = itemManager.getImage(itemId);
		image.onLoaded(() -> {
			BufferedImage scaled = ImageUtil.resizeImage(image, ITEM_ICON_SIZE, ITEM_ICON_SIZE, true);
			SwingUtilities.invokeLater(() -> {
				if (itemId.equals(shownItems.get(toggle)))
				{
					toggle.setImage(scaled, name);
				}
			});
		});
	}
}
