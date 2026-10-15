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
import eq.uirs.fashionscape.panel.ExpandedSections;
import eq.uirs.fashionscape.panel.PanelUtil;
import eq.uirs.fashionscape.panel.SectionToggle;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.api.kit.KitType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.ImageUtil;

/**
 * Expandable panel with the randomize action, plus a collapsible section for the locks it respects
 */
public class RandomizerPanel extends JPanel
{
	private static final Color BACKGROUND = ColorScheme.DARKER_GRAY_HOVER_COLOR;
	private static final int COLUMNS = 7;
	private static final int ICON_SIZE = 20;
	private static final int GAP = 2;
	private static final String KEY_LOCKS_EXPANDED = "randomizerLocksExpanded";
	// equipment slots first, then base models
	private static final List<KitType> SLOTS = ImmutableList.of(KitType.HEAD, KitType.CAPE, KitType.AMULET,
		KitType.WEAPON, KitType.TORSO, KitType.SHIELD, KitType.LEGS, KitType.HANDS, KitType.BOOTS, KitType.HAIR,
		KitType.JAW, KitType.ARMS);
	// color types in display order, with the glyph for each swatch
	private static final BufferedImage COLOR_IMAGE = PanelUtil.image("color");
	private static final Map<ColorType, String> COLOR_GLYPHS = ImmutableMap.of(ColorType.SKIN, "color",
		ColorType.HAIR, "hair", ColorType.TORSO, "torso", ColorType.LEGS, "legs", ColorType.BOOTS, "boots");

	private final FashionManager fashionManager;
	private final ClientThread clientThread;
	private final SlotIconLoader iconLoader;
	private final Map<KitType, BufferedImage> slotGlyphs = new EnumMap<>(KitType.class);
	private final BufferedImage iconGlyph = slotImage("icon");
	private final JButton randomizeButton = new JButton("Randomize", PanelUtil.icon("shuffle"));
	private final JLabel filtersLabel = createLabel("");
	private final Map<KitType, LockToggle> slotToggles = new EnumMap<>(KitType.class);
	private final Map<ColorType, LockToggle> colorToggles = new EnumMap<>(ColorType.class);
	private final LockToggle iconToggle;
	private final JButton unlockSlotsButton = createUnlockButton("Unlock all slots");
	private final JButton unlockColorsButton = createUnlockButton("Unlock all colours");
	private final SectionToggle locksToggle;

	public RandomizerPanel(FashionManager fashionManager, ItemManager itemManager, ClientThread clientThread,
						   ExpandedSections sections, Runnable onRandomize, Runnable onShowFilters)
	{
		this.fashionManager = fashionManager;
		this.clientThread = clientThread;
		this.iconLoader = new SlotIconLoader(itemManager);
		setLayout(new GridBagLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setBorder(new EmptyBorder(5, 10, 0, 10));

		randomizeButton.setFocusPainted(false);
		randomizeButton.addMouseListener(PanelUtil.hoverCursor(randomizeButton));
		randomizeButton.addActionListener(e -> onRandomize.run());
		setUpFiltersLabel(onShowFilters);

		JPanel slotGrid = createGrid();
		for (KitType slot : SLOTS)
		{
			String imageName = slot.name().toLowerCase();
			BufferedImage glyph = slotImage(imageName);
			slotGlyphs.put(slot, glyph);
			LockToggle toggle = new LockToggle(glyph, imageName + " slot", () -> fashionManager.toggleSlotLocked(slot));
			toggle.setLocked(fashionManager.isSlotLocked(slot));
			slotToggles.put(slot, toggle);
			slotGrid.add(toggle);
		}
		iconToggle = new LockToggle(iconGlyph, "jaw icon", fashionManager::toggleIconLocked);
		iconToggle.setLocked(fashionManager.isIconLocked());
		slotGrid.add(iconToggle);
		unlockSlotsButton.addActionListener(e -> fashionManager.unlockAllSlots());
		addToLastColumn(slotGrid, unlockSlotsButton);

		JPanel colorGrid = createGrid();
		for (ColorType type : COLOR_GLYPHS.keySet())
		{
			LockToggle toggle = new LockToggle(COLOR_IMAGE, type.name().toLowerCase() + " colour",
				() -> fashionManager.toggleColorLocked(type));
			toggle.setLocked(fashionManager.isColorLocked(type));
			colorToggles.put(type, toggle);
			colorGrid.add(toggle);
			refreshColor(type);
		}
		unlockColorsButton.addActionListener(e -> fashionManager.unlockAllColors());
		addToLastColumn(colorGrid, unlockColorsButton);

		JPanel locksSection = new JPanel(new GridBagLayout());
		locksSection.setBackground(BACKGROUND);
		locksSection.setBorder(new EmptyBorder(5, 5, 5, 5));
		addRow(locksSection, createLabel("Slot locks"), 0);
		addRow(locksSection, slotGrid, 5);
		addRow(locksSection, createLabel("Colour locks"), 10);
		addRow(locksSection, colorGrid, 5);

		boolean locksExpanded = sections.isExpanded(KEY_LOCKS_EXPANDED, false);
		locksSection.setVisible(locksExpanded);
		locksToggle = new SectionToggle("locks", locksExpanded, expanded -> {
			sections.setExpanded(KEY_LOCKS_EXPANDED, expanded);
			locksSection.setVisible(expanded);
			revalidate();
		});
		JPanel toggleBar = new JPanel(new GridLayout(1, 0, 5, 0));
		toggleBar.setOpaque(false);
		toggleBar.add(locksToggle);

		addRow(this, randomizeButton, 0);
		addRow(this, filtersLabel, 5);
		addRow(this, toggleBar, 5);
		addRow(this, locksSection, 5);
		refreshLockControls();
		clientThread.invokeLater(this::refreshItemIcons);
	}

	// false while everything is locked
	public boolean canRandomize()
	{
		return randomizeButton.isEnabled();
	}

	// hidden while no filters are active
	public void setFilterCount(int count)
	{
		filtersLabel.setText(count + (count == 1 ? " search filter" : " search filters") + " active");
		filtersLabel.setVisible(count > 0);
	}

	public void onLockChanged(LockChanged e)
	{
		slotToggles.get(e.getSlot()).setLocked(e.isLocked());
		refreshLockControls();
	}

	public void onIconLockChanged(IconLockChanged e)
	{
		iconToggle.setLocked(e.isLocked());
		refreshLockControls();
	}

	public void onColorLockChanged(ColorLockChanged e)
	{
		colorToggles.get(e.getType()).setLocked(e.isLocked());
		refreshLockControls();
	}

	public void onColorChanged(ColorChanged e)
	{
		if (e.getModelType() != ModelType.PREVIEW)
		{
			SwingUtilities.invokeLater(() -> refreshColor(e.getType()));
		}
	}

	public void onItemChanged(ItemChanged e)
	{
		KitType slot = e.getSlot();
		if (e.getModelType() != ModelType.REAL && slotToggles.containsKey(slot))
		{
			clientThread.invokeLater(() -> iconLoader.show(slotToggles.get(slot), slotGlyphs.get(slot),
				shownItemId(slot)));
		}
	}

	public void onIconChanged(IconChanged e)
	{
		if (e.getModelType() != ModelType.REAL)
		{
			clientThread.invokeLater(() -> iconLoader.show(iconToggle, iconGlyph, shownIconItemId()));
		}
	}

	private void setUpFiltersLabel(Runnable onShowFilters)
	{
		filtersLabel.setToolTipText("Open filters");
		filtersLabel.addMouseListener(PanelUtil.hoverCursor(filtersLabel));
		filtersLabel.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				onShowFilters.run();
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				filtersLabel.setForeground(Color.WHITE);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				filtersLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			}
		});
	}

	private void refreshLockControls()
	{
		long slotLocks = SLOTS.stream().filter(fashionManager::isSlotLocked).count() +
			(fashionManager.isIconLocked() ? 1 : 0);
		long colorLocks = COLOR_GLYPHS.keySet().stream().filter(fashionManager::isColorLocked).count();
		long lockCount = slotLocks + colorLocks;
		// the jaw icon counts as a slot
		boolean allLocked = slotLocks == SLOTS.size() + 1 && colorLocks == COLOR_GLYPHS.size();
		randomizeButton.setEnabled(!allLocked);
		unlockSlotsButton.setEnabled(slotLocks > 0);
		unlockColorsButton.setEnabled(colorLocks > 0);
		locksToggle.setText(lockCount == 0 ? "Locks" : lockCount + (lockCount == 1 ? " lock" : " locks"));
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

	// stacks rows in a GridBagLayout panel, each filling the width
	private static void addRow(JPanel panel, JComponent component, int top)
	{
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.fill = GridBagConstraints.HORIZONTAL;
		constraints.weightx = 1;
		constraints.gridx = 0;
		constraints.gridy = panel.getComponentCount();
		constraints.insets = new Insets(top, 0, 0, 0);
		panel.add(component, constraints);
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

	private static JLabel createLabel(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		return label;
	}
}
