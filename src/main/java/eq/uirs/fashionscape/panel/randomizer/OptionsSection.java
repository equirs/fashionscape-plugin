package eq.uirs.fashionscape.panel.randomizer;

import eq.uirs.fashionscape.core.randomizer.RandomizerDepth;
import eq.uirs.fashionscape.core.randomizer.RandomizerSettings;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Randomizer options: color matching depth, which parts to randomize, and whether to use the search filters
 */
class OptionsSection extends JPanel
{
	private final Runnable onOptionsChanged;

	OptionsSection(RandomizerSettings settings, Runnable onOptionsChanged)
	{
		this.onOptionsChanged = onOptionsChanged;
		JPanel section = SectionLayout.createSection();
		setLayout(new GridLayout(1, 1));
		add(section);

		JComboBox<RandomizerDepth> depthBox = new JComboBox<>(RandomizerDepth.values());
		depthBox.setFocusable(false);
		depthBox.setForeground(Color.WHITE);
		depthBox.setSelectedItem(settings.getDepth());
		depthBox.addActionListener(e -> {
			settings.setDepth(depthBox.getItemAt(depthBox.getSelectedIndex()));
			onOptionsChanged.run();
		});
		JPanel depthRow = new JPanel(new BorderLayout(5, 0));
		depthRow.setOpaque(false);
		JLabel depthLabel = new JLabel("Depth");
		depthLabel.setForeground(Color.WHITE);
		String depthTip = "Higher depths compare more items on colour.";
		depthLabel.setToolTipText(depthTip);
		depthBox.setToolTipText(depthTip);
		depthRow.add(depthLabel, BorderLayout.WEST);
		depthRow.add(depthBox, BorderLayout.CENTER);

		SectionLayout.addRow(section, depthRow, 0);
		SectionLayout.addRow(section, createCheckBox("Randomize items", settings.isItems(), settings::setItems), 5);
		SectionLayout.addRow(section, createCheckBox("Randomize base models", settings.isBaseModels(),
			settings::setBaseModels), 0);
		SectionLayout.addRow(section, createCheckBox("Randomize colours", settings.isColors(), settings::setColors),
			0);
		SectionLayout.addRow(section, createCheckBox("Use search filters", settings.isUseFilters(),
			settings::setUseFilters), 5);
	}

	private JCheckBox createCheckBox(String text, boolean selected, Consumer<Boolean> save)
	{
		JCheckBox checkBox = new JCheckBox(text, selected);
		checkBox.setOpaque(false);
		checkBox.setFocusable(false);
		checkBox.setForeground(Color.WHITE);
		checkBox.addActionListener(e -> {
			save.accept(checkBox.isSelected());
			onOptionsChanged.run();
		});
		return checkBox;
	}
}
