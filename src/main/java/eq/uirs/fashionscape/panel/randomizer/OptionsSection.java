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
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/**
 * Randomizer options: color matching depth, which parts to randomize, and whether to use the search filters
 */
class OptionsSection extends JPanel
{
	private final Runnable onOptionsChanged;
	private final JCheckBox timerBox = new JCheckBox("Randomize every");

	// onTimerChanged receives whether the timer should run. It also runs when the interval changes while on
	OptionsSection(RandomizerSettings settings, Runnable onOptionsChanged, Consumer<Boolean> onTimerChanged)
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
		SectionLayout.addRow(section, createTimerRow(settings, onTimerChanged), 5);
	}

	// shows the timer state without reporting a change
	void setTimerRunning(boolean running)
	{
		timerBox.setSelected(running);
	}

	private JPanel createTimerRow(RandomizerSettings settings, Consumer<Boolean> onTimerChanged)
	{
		timerBox.setOpaque(false);
		timerBox.setFocusable(false);
		timerBox.setForeground(Color.WHITE);
		timerBox.addActionListener(e -> onTimerChanged.accept(timerBox.isSelected()));
		JSpinner seconds = new JSpinner(new SpinnerNumberModel(settings.getTimerSeconds(),
			RandomizerSettings.MIN_TIMER_SECONDS, RandomizerSettings.MAX_TIMER_SECONDS, 1));
		// fits the largest interval without widening the panel
		((JSpinner.DefaultEditor) seconds.getEditor()).getTextField().setColumns(3);
		seconds.addChangeListener(e -> {
			settings.setTimerSeconds((Integer) seconds.getValue());
			if (timerBox.isSelected())
			{
				onTimerChanged.accept(true);
			}
		});
		JLabel unit = new JLabel("s");
		unit.setForeground(Color.WHITE);
		JPanel row = new JPanel(new BorderLayout(5, 0));
		row.setOpaque(false);
		row.add(timerBox, BorderLayout.WEST);
		row.add(seconds, BorderLayout.CENTER);
		row.add(unit, BorderLayout.EAST);
		return row;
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
