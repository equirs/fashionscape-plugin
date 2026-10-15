package eq.uirs.fashionscape.panel.randomizer;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import eq.uirs.fashionscape.core.FashionManager;
import eq.uirs.fashionscape.core.SlotInfo;
import eq.uirs.fashionscape.core.event.ColorChanged;
import eq.uirs.fashionscape.core.event.ColorLockChanged;
import eq.uirs.fashionscape.core.event.IconChanged;
import eq.uirs.fashionscape.core.event.IconLockChanged;
import eq.uirs.fashionscape.core.event.ItemChanged;
import eq.uirs.fashionscape.core.event.LockChanged;
import eq.uirs.fashionscape.core.layer.Layers;
import eq.uirs.fashionscape.core.layer.ModelType;
import eq.uirs.fashionscape.core.model.ModelInfo;
import eq.uirs.fashionscape.data.color.ColorType;
import eq.uirs.fashionscape.data.color.Colorable;
import eq.uirs.fashionscape.data.kit.JawIcon;
import eq.uirs.fashionscape.data.kit.JawKit;
import eq.uirs.fashionscape.panel.PanelUtil;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.api.kit.KitType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.ImageUtil;

/**
 * Grids of slot and color lock toggles.
 */
class LocksSection extends JPanel
{
	private static final int COLUMNS = 7;
	private static final int ICON_SIZE = 20;
	private static final int GAP = 2;
	// equipment slots first, then base models
	private static final List<KitType> SLOTS = ImmutableList.of(KitType.HEAD, KitType.CAPE, KitType.AMULET,
		KitType.WEAPON, KitType.TORSO, KitType.SHIELD, KitType.LEGS, KitType.HANDS, KitType.BOOTS, KitType.HAIR,
		KitType.JAW, KitType.ARMS);
	private static final BufferedImage COLOR_IMAGE = PanelUtil.image("color");
	// color types in display order, with the glyph for each swatch
	private static final Map<ColorType, String> COLOR_GLYPHS = ImmutableMap.of(ColorType.SKIN, "color",
		ColorType.HAIR, "hair", ColorType.TORSO, "torso", ColorType.LEGS, "legs", ColorType.BOOTS, "boots");

	private final FashionManager fashionManager;
	private final ClientThread clientThread;
	private final SlotIconLoader iconLoader;
	private final Runnable onLocksChanged;
	private final Map<KitType, BufferedImage> slotGlyphs = new EnumMap<>(KitType.class);
	private final BufferedImage iconGlyph = slotImage("icon");
	private final Map<KitType, LockToggle> slotToggles = new EnumMap<>(KitType.class);
	private final Map<ColorType, LockToggle> colorToggles = new EnumMap<>(ColorType.class);
	private final LockToggle iconToggle;
	private final JButton unlockSlotsButton = createUnlockButton("Unlock all slots");
	private final JButton unlockColorsButton = createUnlockButton("Unlock all colours");

	// changeLook runs a change to the outfit on the client thread
	LocksSection(FashionManager fashionManager, ItemManager itemManager, ClientThread clientThread,
				 Consumer<Runnable> changeLook, Runnable onLocksChanged)
	{
		this.fashionManager = fashionManager;
		this.clientThread = clientThread;
		this.iconLoader = new SlotIconLoader(itemManager);
		this.onLocksChanged = onLocksChanged;
		JPanel section = SectionLayout.createSection();
		setLayout(new GridLayout(1, 1));
		add(section);

		JPanel slotGrid = createGrid();
		for (KitType slot : SLOTS)
		{
			String imageName = slot.name().toLowerCase();
			BufferedImage glyph = slotImage(imageName);
			slotGlyphs.put(slot, glyph);
			LockToggle toggle = new LockToggle(glyph, imageName + " slot", () -> fashionManager.toggleSlotLocked(slot),
				() -> changeLook.accept(() -> fashionManager.rerollSlot(slot)));
			toggle.setLocked(fashionManager.isSlotLocked(slot));
			slotToggles.put(slot, toggle);
			slotGrid.add(toggle);
		}
		iconToggle = new LockToggle(iconGlyph, "jaw icon", fashionManager::toggleIconLocked,
			() -> changeLook.accept(fashionManager::rerollIcon));
		iconToggle.setLocked(fashionManager.isIconLocked());
		slotGrid.add(iconToggle);
		unlockSlotsButton.addActionListener(e -> fashionManager.unlockAllSlots());
		addToLastColumn(slotGrid, unlockSlotsButton);

		JPanel colorGrid = createGrid();
		for (ColorType type : COLOR_GLYPHS.keySet())
		{
			LockToggle toggle = new LockToggle(COLOR_IMAGE, type.name().toLowerCase() + " colour",
				() -> fashionManager.toggleColorLocked(type),
				() -> changeLook.accept(() -> fashionManager.rerollColor(type)));
			toggle.setLocked(fashionManager.isColorLocked(type));
			colorToggles.put(type, toggle);
			colorGrid.add(toggle);
			refreshColor(type);
		}
		unlockColorsButton.addActionListener(e -> fashionManager.unlockAllColors());
		addToLastColumn(colorGrid, unlockColorsButton);

		SectionLayout.addRow(section, SectionLayout.createLabel("Slot locks"), 0);
		SectionLayout.addRow(section, slotGrid, 5);
		SectionLayout.addRow(section, SectionLayout.createLabel("Colour locks"), 10);
		SectionLayout.addRow(section, colorGrid, 5);
		refreshUnlockButtons();
		clientThread.invokeLater(this::refreshItemIcons);
	}

	// counts the jaw icon as a slot
	int lockCount()
	{
		return (int) (SLOTS.stream().filter(fashionManager::isSlotLocked).count() +
			COLOR_GLYPHS.keySet().stream().filter(fashionManager::isColorLocked).count() +
			(fashionManager.isIconLocked() ? 1 : 0));
	}

	// excludes the jaw icon
	boolean anySlotUnlocked()
	{
		return SLOTS.stream().anyMatch(s -> !fashionManager.isSlotLocked(s));
	}

	boolean anyColorUnlocked()
	{
		return COLOR_GLYPHS.keySet().stream().anyMatch(c -> !fashionManager.isColorLocked(c));
	}

	void onLockChanged(LockChanged e)
	{
		slotToggles.get(e.getSlot()).setLocked(e.isLocked());
		onAnyLockChanged();
	}

	void onIconLockChanged(IconLockChanged e)
	{
		iconToggle.setLocked(e.isLocked());
		onAnyLockChanged();
	}

	void onColorLockChanged(ColorLockChanged e)
	{
		colorToggles.get(e.getType()).setLocked(e.isLocked());
		onAnyLockChanged();
	}

	void onColorChanged(ColorChanged e)
	{
		if (e.getModelType() != ModelType.PREVIEW)
		{
			SwingUtilities.invokeLater(() -> refreshColor(e.getType()));
		}
	}

	void onItemChanged(ItemChanged e)
	{
		KitType slot = e.getSlot();
		if (e.getModelType() != ModelType.REAL && slotToggles.containsKey(slot))
		{
			clientThread.invokeLater(() -> iconLoader.show(slotToggles.get(slot), slotGlyphs.get(slot),
				shownItemId(slot)));
		}
	}

	void onIconChanged(IconChanged e)
	{
		if (e.getModelType() != ModelType.REAL)
		{
			clientThread.invokeLater(() -> iconLoader.show(iconToggle, iconGlyph, shownIconItemId()));
		}
	}

	private void onAnyLockChanged()
	{
		refreshUnlockButtons();
		onLocksChanged.run();
	}

	private void refreshUnlockButtons()
	{
		boolean anySlotLocked = fashionManager.isIconLocked() || SLOTS.stream().anyMatch(fashionManager::isSlotLocked);
		unlockSlotsButton.setEnabled(anySlotLocked);
		unlockColorsButton.setEnabled(COLOR_GLYPHS.keySet().stream().anyMatch(fashionManager::isColorLocked));
	}

	// call on the client thread
	private void refreshItemIcons()
	{
		SLOTS.forEach(slot -> iconLoader.show(slotToggles.get(slot), slotGlyphs.get(slot), shownItemId(slot)));
		iconLoader.show(iconToggle, iconGlyph, shownIconItemId());
	}

	// the previewed item if there is one (e.g. while hovering a search result), otherwise the plugin's item
	@Nullable
	private Integer shownItemId(KitType slot)
	{
		Layers layers = fashionManager.getLayers();
		SlotInfo info = layers.getPreviewModels().getItems().get(slot);
		if (info == null && !layers.isPreviewReplacesVirtual())
		{
			info = layers.getVirtualModels().getItems().get(slot);
		}
		return info != null && info.isItem() ? info.getItemId() : null;
	}

	@Nullable
	private Integer shownIconItemId()
	{
		Layers layers = fashionManager.getLayers();
		JawIcon icon = layers.getPreviewModels().getIcon();
		if (icon == null && !layers.isPreviewReplacesVirtual())
		{
			icon = layers.getVirtualModels().getIcon();
		}
		return icon != null ? JawKit.NO_JAW.getIconItemId(icon) : null;
	}

	private void refreshColor(ColorType type)
	{
		Colorable colorable = currentColorable(type);
		Color color = colorable != null ? colorable.getColor() : null;
		BufferedImage swatch = ColorSwatch.create(PanelUtil.image(COLOR_GLYPHS.get(type)), ICON_SIZE, color);
		colorToggles.get(type).setImage(swatch, colorable != null ? colorable.getDisplayName() : null);
	}

	// the plugin's color if set, otherwise the player's real color
	@Nullable
	private Colorable currentColorable(ColorType type)
	{
		ModelInfo virtualModels = fashionManager.getLayers().getVirtualModels();
		ModelInfo realModels = fashionManager.getLayers().getRealModels();
		Integer colorId = virtualModels.getColors().get(type);
		colorId = colorId != null ? colorId : realModels.getColors().get(type);
		if (colorId == null)
		{
			return null;
		}
		int id = colorId;
		return Arrays.stream(type.getColorables())
			.filter(c -> c.getColorId(type) == id)
			.findFirst()
			.orElse(null);
	}

	private static BufferedImage slotImage(String name)
	{
		return ImageUtil.resizeImage(PanelUtil.image(name), ICON_SIZE, ICON_SIZE);
	}

	// fills any empty cells in the grid's last row so the component lines up on the right
	private static void addToLastColumn(JPanel grid, JComponent component)
	{
		while (grid.getComponentCount() % COLUMNS != COLUMNS - 1)
		{
			grid.add(Box.createGlue());
		}
		grid.add(component);
	}

	private static JButton createUnlockButton(String tooltip)
	{
		JButton button = new JButton(PanelUtil.icon("x"));
		button.setToolTipText(tooltip);
		button.setFocusPainted(false);
		button.setMargin(new Insets(2, 2, 2, 2));
		button.addMouseListener(PanelUtil.hoverCursor(button));
		return button;
	}

	private static JPanel createGrid()
	{
		JPanel grid = new JPanel(new GridLayout(0, COLUMNS, GAP, GAP));
		grid.setOpaque(false);
		return grid;
	}
}
