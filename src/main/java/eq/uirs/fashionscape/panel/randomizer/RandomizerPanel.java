package eq.uirs.fashionscape.panel.randomizer;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import eq.uirs.fashionscape.core.FashionManager;
import eq.uirs.fashionscape.core.event.ColorChanged;
import eq.uirs.fashionscape.core.event.ColorLockChanged;
import eq.uirs.fashionscape.core.event.IconLockChanged;
import eq.uirs.fashionscape.core.event.LockChanged;
import eq.uirs.fashionscape.core.layer.ModelType;
import eq.uirs.fashionscape.core.model.ModelInfo;
import eq.uirs.fashionscape.data.color.ColorType;
import eq.uirs.fashionscape.data.color.Colorable;
import eq.uirs.fashionscape.panel.PanelUtil;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.api.kit.KitType;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.ImageUtil;

/**
 * Expandable panel with the randomize action and the locks it respects
 */
public class RandomizerPanel extends JPanel
{
	private static final Color BACKGROUND = ColorScheme.DARKER_GRAY_HOVER_COLOR;
	private static final int COLUMNS = 7;
	private static final int ICON_SIZE = 20;
	private static final int GAP = 2;
	// equipment slots first, then base models
	private static final List<KitType> SLOTS = ImmutableList.of(KitType.HEAD, KitType.CAPE, KitType.AMULET,
		KitType.WEAPON, KitType.TORSO, KitType.SHIELD, KitType.LEGS, KitType.HANDS, KitType.BOOTS, KitType.HAIR,
		KitType.JAW, KitType.ARMS);
	// color types in display order, with the glyph for each swatch
	private static final Map<ColorType, String> COLOR_GLYPHS = ImmutableMap.of(ColorType.SKIN, "color",
		ColorType.HAIR, "hair", ColorType.TORSO, "torso", ColorType.LEGS, "legs", ColorType.BOOTS, "boots");

	private final FashionManager fashionManager;
	private final JButton randomizeButton = new JButton("Randomize", PanelUtil.icon("shuffle"));
	private final Map<KitType, LockToggle> slotToggles = new EnumMap<>(KitType.class);
	private final Map<ColorType, LockToggle> colorToggles = new EnumMap<>(ColorType.class);
	private final LockToggle iconToggle;
	private final JPanel content = new JPanel(new GridBagLayout());
	private final GridBagConstraints constraints = new GridBagConstraints();

	public RandomizerPanel(FashionManager fashionManager, Runnable onRandomize)
	{
		this.fashionManager = fashionManager;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setBorder(new EmptyBorder(5, 10, 0, 10));
		content.setBackground(BACKGROUND);
		content.setBorder(new EmptyBorder(5, 5, 5, 5));
		add(content, BorderLayout.CENTER);

		randomizeButton.setFocusPainted(false);
		randomizeButton.addMouseListener(PanelUtil.hoverCursor(randomizeButton));
		randomizeButton.addActionListener(e -> onRandomize.run());

		JPanel slotGrid = createGrid();
		for (KitType slot : SLOTS)
		{
			String imageName = slot.name().toLowerCase();
			LockToggle toggle = new LockToggle(slotImage(imageName), imageName + " slot",
				() -> fashionManager.toggleSlotLocked(slot));
			toggle.setLocked(fashionManager.isSlotLocked(slot));
			slotToggles.put(slot, toggle);
			slotGrid.add(toggle);
		}
		iconToggle = new LockToggle(slotImage("icon"), "jaw icon", fashionManager::toggleIconLocked);
		iconToggle.setLocked(fashionManager.isIconLocked());
		slotGrid.add(iconToggle);

		JPanel colorGrid = createGrid();
		for (ColorType type : COLOR_GLYPHS.keySet())
		{
			LockToggle toggle = new LockToggle(colorImage(type), type.name().toLowerCase() + " colour",
				() -> fashionManager.toggleColorLocked(type));
			toggle.setLocked(fashionManager.isColorLocked(type));
			colorToggles.put(type, toggle);
			colorGrid.add(toggle);
		}

		constraints.fill = GridBagConstraints.HORIZONTAL;
		constraints.weightx = 1;
		constraints.gridx = 0;
		constraints.gridy = 0;
		addRow(randomizeButton, 0);
		addRow(createLabel("Slot locks"), 10);
		addRow(slotGrid, 5);
		addRow(createLabel("Colour locks"), 10);
		addRow(colorGrid, 5);
		refreshRandomizeEnabled();
	}

	public void onLockChanged(LockChanged e)
	{
		slotToggles.get(e.getSlot()).setLocked(e.isLocked());
		refreshRandomizeEnabled();
	}

	public void onIconLockChanged(IconLockChanged e)
	{
		iconToggle.setLocked(e.isLocked());
		refreshRandomizeEnabled();
	}

	public void onColorLockChanged(ColorLockChanged e)
	{
		colorToggles.get(e.getType()).setLocked(e.isLocked());
		refreshRandomizeEnabled();
	}

	public void onColorChanged(ColorChanged e)
	{
		if (e.getModelType() != ModelType.PREVIEW)
		{
			ColorType type = e.getType();
			SwingUtilities.invokeLater(() -> colorToggles.get(type).setImage(colorImage(type)));
		}
	}

	private void refreshRandomizeEnabled()
	{
		boolean anySlotUnlocked = SLOTS.stream().anyMatch(s -> !fashionManager.isSlotLocked(s));
		boolean anyColorUnlocked = COLOR_GLYPHS.keySet().stream().anyMatch(c -> !fashionManager.isColorLocked(c));
		randomizeButton.setEnabled(anySlotUnlocked || anyColorUnlocked || !fashionManager.isIconLocked());
	}

	private BufferedImage colorImage(ColorType type)
	{
		return ColorSwatch.create(PanelUtil.image(COLOR_GLYPHS.get(type)), ICON_SIZE, currentColor(type));
	}

	// the plugin's color if set, otherwise the player's real color
	@Nullable
	private Color currentColor(ColorType type)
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
			.map(Colorable::getColor)
			.orElse(null);
	}

	private static BufferedImage slotImage(String name)
	{
		return ImageUtil.resizeImage(PanelUtil.image(name), ICON_SIZE, ICON_SIZE);
	}

	private void addRow(JComponent component, int top)
	{
		constraints.insets = new Insets(top, 0, 0, 0);
		content.add(component, constraints);
		constraints.gridy++;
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
