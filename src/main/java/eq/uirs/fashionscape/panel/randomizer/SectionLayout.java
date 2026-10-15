package eq.uirs.fashionscape.panel.randomizer;

import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * Shared layout for the randomizer panel and its collapsible sections
 */
final class SectionLayout
{
	private static final Color SECTION_BACKGROUND = ColorScheme.DARKER_GRAY_HOVER_COLOR;

	private SectionLayout()
	{
	}

	// a padded panel in the section background, with rows added by addRow
	static JPanel createSection()
	{
		JPanel section = new JPanel(new GridBagLayout());
		section.setBackground(SECTION_BACKGROUND);
		section.setBorder(new EmptyBorder(5, 5, 5, 5));
		return section;
	}

	// stacks rows in a GridBagLayout panel. each row fills width
	static void addRow(JPanel panel, JComponent component, int top)
	{
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.fill = GridBagConstraints.HORIZONTAL;
		constraints.weightx = 1;
		constraints.gridx = 0;
		constraints.gridy = panel.getComponentCount();
		constraints.insets = new Insets(top, 0, 0, 0);
		panel.add(component, constraints);
	}

	static JLabel createLabel(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		return label;
	}
}
