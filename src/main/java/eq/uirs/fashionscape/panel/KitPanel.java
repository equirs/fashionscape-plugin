package eq.uirs.fashionscape.panel;

import eq.uirs.fashionscape.core.FashionManager;
import eq.uirs.fashionscape.core.SlotInfo;
import eq.uirs.fashionscape.core.event.ColorChanged;
import eq.uirs.fashionscape.core.event.ItemChanged;
import eq.uirs.fashionscape.core.event.KitChanged;
import eq.uirs.fashionscape.core.layer.ModelType;
import eq.uirs.fashionscape.core.utils.KitUtil;
import eq.uirs.fashionscape.data.color.ColorType;
import eq.uirs.fashionscape.data.color.Colorable;
import eq.uirs.fashionscape.data.kit.Kit;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.annotation.Nullable;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.kit.KitType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

/**
 * Could represent either a player's kit, a color, or both for a given slot.
 */
@Slf4j
public class KitPanel extends DropdownIconPanel
{
	private static final Dimension COLOR_CHOOSER_SIZE = new Dimension(15, 15);

	@Getter
	@Nullable
	private final ColorType type;

	@Getter
	@Nullable
	private final KitType slot;

	private final FashionManager fashionManager;
	private final KitColorOpener kitColorOpener;

	private final Map<Integer, Colorable> colorMap = new HashMap<>();

	private final List<Kit> allKits = new ArrayList<>();

	public KitPanel(FashionManager fashionManager, @Nullable ColorType type, @Nullable KitType slot,
					KitColorOpener kitColorOpener, BufferedImage image, ClientThread clientThread)
	{
		super(image, clientThread);
		this.fashionManager = fashionManager;
		this.kitColorOpener = kitColorOpener;
		this.slot = slot;
		this.type = type;

		if (type != null)
		{
			for (Colorable colorable : type.getColorables())
			{
				colorMap.put(colorable.getColorId(type), colorable);
			}
		}

		JPanel rightPanel = new JPanel(new BorderLayout());
		rightPanel.setBackground(nonHighlightColor);
		rightPanel.setBorder(new EmptyBorder(0, 5, 0, 0));
		highlightPanels.add(rightPanel);
		rightPanel.add(label, BorderLayout.CENTER);

		JPanel buttons = new JPanel(new GridLayout(1, 1));
		buttons.setBackground(ColorScheme.DARKER_GRAY_COLOR);

		if (slot != null)
		{
			allKits.clear();
			allKits.addAll(Arrays.asList(Kit.allInSlot(slot, false)));
			setIcon(icon, image);
		}
		else if (type != null)
		{
			BufferedImage colorImage = ImageUtil.loadImageResource(this.getClass(), "color.png");
			setIcon(icon, colorImage);
		}

		if (type == null)
		{
			icon.setBorder(new RoundedBorder(ColorScheme.LIGHT_GRAY_COLOR, ICON_CORNER_RADIUS));
		}

		configureButton(xButton);
		xButton.setIcon(PanelUtil.icon("x"));
		xButton.addActionListener(e -> clientThread.invokeLater(() -> fashionManager.revert(slot, type)));
		buttons.add(xButton);

		optionsContainer.setLayout(new BorderLayout());
		optionsContainer.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		optionsContainer.setVisible(false);
		add(optionsContainer, BorderLayout.SOUTH);
		rightPanel.add(buttons, BorderLayout.EAST);
		add(rightPanel, BorderLayout.CENTER);

		refreshData();
	}

	void onKitChanged(KitChanged e)
	{
		if (e.getModelType() == ModelType.VIRTUAL && Objects.equals(slot, e.getSlot()))
		{
			setKitName();
			updateXButton();
		}
	}

	void onItemChanged(ItemChanged e)
	{
		if (e.getModelType() == ModelType.VIRTUAL && Objects.equals(slot, e.getSlot()))
		{
			SlotInfo newInfo = e.getNewInfo();
			if (newInfo == null || newInfo.isNothing())
			{
				setKitName();
				updateXButton();
			}
		}
	}

	void onColorChanged(ColorChanged e)
	{
		if (e.getModelType() == ModelType.VIRTUAL && Objects.equals(type, e.getType()))
		{
			setIconColor();
			if (slot == null)
			{
				setColorName();
			}
			setIconTooltip();
			updateXButton();
		}
	}

	private void refreshData()
	{
		if (slot != null)
		{
			setKitName();
		}
		else if (type != null)
		{
			setColorName();
		}
		setIconColor();
		setIconTooltip();
		updateXButton();
		// icon image for kits is never updated
	}

	@Override
	void openDropdown(MouseEvent e)
	{
		kitColorOpener.openOptions(slot, type);
	}

	@Override
	void tryClear()
	{
		fashionManager.overrideKitWithNothing(slot);
	}

	public void openOptions(Integer gender)
	{
		optionsContainer.removeAll();
		if (optionsContainer.isVisible())
		{
			optionsContainer.setVisible(false);
			return;
		}
		else
		{
			optionsContainer.setVisible(true);
		}

		JPanel colorsBox = new JPanel();
		colorsBox.setLayout(new GridBagLayout());
		colorsBox.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		if (type != null)
		{
			colorsBox.setBorder(new EmptyBorder(10, 0, 0, 0));
			GridBagConstraints c = new GridBagConstraints();
			c.fill = GridBagConstraints.NONE;
			c.anchor = GridBagConstraints.LINE_START;
			c.weightx = 0;
			c.weighty = 0;
			c.gridx = 0;
			c.gridy = 0;

			for (Colorable colorable : type.getColorables())
			{
				JLabel colorLabel = createColorLabel(colorable);

				JPanel colorWrapper = new JPanel(new BorderLayout());
				colorWrapper.setBorder(new EmptyBorder(1, 1, 1, 1));
				colorWrapper.add(colorLabel, BorderLayout.CENTER);

				colorsBox.add(colorWrapper, c);
				if (c.gridx == 9)
				{
					c.gridx = 0;
					c.gridy++;
				}
				else
				{
					c.gridx++;
				}
			}
		}
		optionsContainer.add(colorsBox, BorderLayout.NORTH);

		JPanel kitsList = new JPanel();
		kitsList.setLayout(new GridBagLayout());
		kitsList.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		if (slot != null)
		{
			kitsList.setBorder(new EmptyBorder(10, 0, 0, 0));
			GridBagConstraints c = new GridBagConstraints();
			c.fill = GridBagConstraints.HORIZONTAL;
			c.anchor = GridBagConstraints.LINE_START;
			c.weightx = 1;
			c.weighty = 1;
			c.gridx = 0;
			c.gridy = 0;

			for (Kit kit : allKits)
			{
				final Integer kitId = kit.getKitId(gender);
				if (kitId == null)
				{
					continue;
				}
				JLabel kitLabel = createKitLabel(kit, kitId);
				kitsList.add(kitLabel, c);
				c.gridy++;
			}
		}
		optionsContainer.add(kitsList, BorderLayout.CENTER);

		optionsContainer.updateUI();
	}

	private JLabel createColorLabel(Colorable colorable)
	{
		JLabel colorLabel = new JLabel();
		colorLabel.setOpaque(true);
		colorLabel.setBackground(colorable.getColor());
		colorLabel.setPreferredSize(COLOR_CHOOSER_SIZE);
		colorLabel.setToolTipText(colorable.getDisplayName());
		colorLabel.setBorder(BorderFactory.createLineBorder(ColorScheme.LIGHT_GRAY_COLOR));
		colorLabel.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				setCursor(new Cursor(Cursor.HAND_CURSOR));
				fashionManager.hoverOverColor(type, colorable.getColorId(type));
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
				fashionManager.hoverAway();
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				fashionManager.hoverSelectColor(type, colorable.getColorId(type));
			}
		});
		return colorLabel;
	}

	private JLabel createKitLabel(Kit kit, Integer kitId)
	{
		JLabel kitLabel = new JLabel();
		kitLabel.setBorder(new EmptyBorder(5, 5, 0, 5));
		kitLabel.setText(kit.getDisplayName());
		kitLabel.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				setCursor(new Cursor(Cursor.HAND_CURSOR));
				fashionManager.hoverOverKit(slot, kitId);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
				fashionManager.hoverAway();
			}

			@Override
			public void mouseReleased(MouseEvent e)
			{
				fashionManager.hoverSelectKit(slot, kitId);
			}
		});
		return kitLabel;
	}

	public void closeOptions()
	{
		optionsContainer.removeAll();
		optionsContainer.setVisible(false);
	}

	private void setKitName()
	{
		if (slot == null)
		{
			return;
		}
		String kitName = fashionManager.isNothing(slot) ? "Nothing" : "Not set";
		Integer kitId = fashionManager.virtualKitIdFor(slot);
		if (kitId != null)
		{
			Kit kit = KitUtil.KIT_ID_TO_KIT.get(kitId);
			if (kit != null)
			{
				kitName = kit.getDisplayName();
			}
		}
		label.setText(kitName);
	}

	private void setColorName()
	{
		if (type == null)
		{
			return;
		}
		String colorName = "Not set";
		Integer colorId = fashionManager.virtualColorIdFor(type);
		if (colorId != null && colorMap.containsKey(colorId))
		{
			colorName = colorMap.get(colorId).getDisplayName();
		}
		label.setText(colorName);
	}

	private void setIconColor()
	{
		Color color = ColorScheme.LIGHT_GRAY_COLOR;
		Integer colorId = fashionManager.virtualColorIdFor(type);
		if (colorId != null)
		{
			Colorable colorable = colorMap.get(colorId);
			if (colorable != null)
			{
				color = colorable.getColor();
			}
		}
		Border border = new RoundedBorder(color, ICON_CORNER_RADIUS);
		icon.setBorder(border);
	}

	private void setIconTooltip()
	{
		StringBuilder sb = new StringBuilder();
		if (slot != null)
		{
			sb.append(Text.titleCase(slot));
		}
		else if (type != null)
		{
			sb.append(Text.titleCase(type));
		}

		if (type != null)
		{
			Integer colorId = fashionManager.virtualColorIdFor(type);
			Colorable colorable = colorMap.get(colorId);
			if (colorable != null)
			{
				if (sb.length() > 0)
				{
					sb.append(": ");
				}
				sb.append(colorable.getDisplayName().toLowerCase());
			}
		}
		icon.setToolTipText(sb.toString());
	}

	private void updateXButton()
	{
		Integer colorId = fashionManager.virtualColorIdFor(type);
		Integer kitId = fashionManager.virtualKitIdFor(slot);
		xButton.setEnabled(colorId != null || kitId != null);
		String text = slot != null ?
			slot.name().toLowerCase() + " slot" :
			type != null ? type.name().toLowerCase() + " colour" : "";
		xButton.setToolTipText("Clear " + text);
	}
}
