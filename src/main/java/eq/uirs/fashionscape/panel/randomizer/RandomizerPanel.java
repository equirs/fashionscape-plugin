package eq.uirs.fashionscape.panel.randomizer;

import eq.uirs.fashionscape.core.FashionManager;
import eq.uirs.fashionscape.core.event.ColorChanged;
import eq.uirs.fashionscape.core.event.ColorLockChanged;
import eq.uirs.fashionscape.core.event.IconChanged;
import eq.uirs.fashionscape.core.event.IconLockChanged;
import eq.uirs.fashionscape.core.event.ItemChanged;
import eq.uirs.fashionscape.core.event.LockChanged;
import eq.uirs.fashionscape.core.randomizer.RandomizerSettings;
import eq.uirs.fashionscape.core.randomizer.RandomizerTimer;
import eq.uirs.fashionscape.panel.ExpandedSections;
import eq.uirs.fashionscape.panel.PanelUtil;
import eq.uirs.fashionscape.panel.SectionToggle;
import java.awt.Color;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;

/**
 * Expandable panel with the randomize action, plus collapsible sections for locks and options
 */
public class RandomizerPanel extends JPanel
{
	private static final String KEY_LOCKS_EXPANDED = "randomizerLocksExpanded";
	private static final String KEY_OPTIONS_EXPANDED = "randomizerOptionsExpanded";

	/**
	 * Actions that the randomizer panel hands off to the main panel
	 */
	public interface Actions
	{
		// runs a change to the outfit on the client thread
		void changeLook(Runnable change);

		void showSearchFilters();
	}

	private final FashionManager fashionManager;
	private final RandomizerSettings settings;
	private final RandomizerTimer timer;
	private final Actions actions;
	private final JButton randomizeButton = new JButton("Randomize", PanelUtil.icon("shuffle"));
	private final JLabel filtersLabel = SectionLayout.createLabel("");
	private final LocksSection locksSection;
	private final OptionsSection optionsSection;
	private final SectionToggle locksToggle;
	private int filterCount;

	public RandomizerPanel(FashionManager fashionManager, ItemManager itemManager, ClientThread clientThread,
						   ExpandedSections sections, RandomizerSettings settings, RandomizerTimer timer,
						   Actions actions)
	{
		this.fashionManager = fashionManager;
		this.settings = settings;
		this.timer = timer;
		this.actions = actions;
		setLayout(new GridBagLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setBorder(new EmptyBorder(5, 10, 0, 10));

		randomizeButton.setFocusPainted(false);
		randomizeButton.addMouseListener(PanelUtil.hoverCursor(randomizeButton));
		randomizeButton.addActionListener(e -> randomize());
		setUpFiltersLabel(actions);

		locksSection = new LocksSection(fashionManager, itemManager, clientThread, actions::changeLook,
			this::refreshControls);
		optionsSection = new OptionsSection(settings, this::refreshControls, this::setTimerOn);
		optionsSection.setTimerRunning(timer.isRunning());
		locksToggle = createSectionToggle("locks", locksSection, sections, KEY_LOCKS_EXPANDED);
		SectionToggle optionsToggle = createSectionToggle("options", optionsSection, sections, KEY_OPTIONS_EXPANDED);
		optionsToggle.setText("Options");
		JPanel toggleBar = new JPanel(new GridLayout(1, 0, 5, 0));
		toggleBar.setOpaque(false);
		toggleBar.add(locksToggle);
		toggleBar.add(optionsToggle);

		SectionLayout.addRow(this, randomizeButton, 0);
		SectionLayout.addRow(this, filtersLabel, 5);
		SectionLayout.addRow(this, toggleBar, 5);
		SectionLayout.addRow(this, locksSection, 5);
		SectionLayout.addRow(this, optionsSection, 5);
		refreshControls();
	}

	public boolean canRandomize()
	{
		return randomizeButton.isEnabled();
	}

	// a manual randomize stops the timer
	public void randomize()
	{
		timer.stop();
		actions.changeLook(fashionManager::shuffle);
	}

	// line stays hidden while no filters are active, or if the randomizer ignores them
	public void setFilterCount(int count)
	{
		filterCount = count;
		refreshControls();
	}

	public void setTimerRunning(boolean running)
	{
		optionsSection.setTimerRunning(running);
	}

	public void onLockChanged(LockChanged e)
	{
		locksSection.onLockChanged(e);
	}

	public void onIconLockChanged(IconLockChanged e)
	{
		locksSection.onIconLockChanged(e);
	}

	public void onColorLockChanged(ColorLockChanged e)
	{
		locksSection.onColorLockChanged(e);
	}

	public void onColorChanged(ColorChanged e)
	{
		locksSection.onColorChanged(e);
	}

	public void onItemChanged(ItemChanged e)
	{
		locksSection.onItemChanged(e);
	}

	public void onIconChanged(IconChanged e)
	{
		locksSection.onIconChanged(e);
	}

	// restarts a running timer, e.g. with a new interval
	private void setTimerOn(boolean on)
	{
		if (on)
		{
			timer.start(settings.getTimerSeconds(), this::onTimerTick);
		}
		else
		{
			timer.stop();
		}
	}

	// runs on the timer's thread
	private void onTimerTick()
	{
		SwingUtilities.invokeLater(() -> {
			if (canRandomize())
			{
				actions.changeLook(fashionManager::shuffle);
			}
			else
			{
				timer.stop();
			}
		});
	}

	private void refreshControls()
	{
		int lockCount = locksSection.lockCount();
		locksToggle.setText(lockCount == 0 ? "Locks" : lockCount + (lockCount == 1 ? " lock" : " locks"));
		randomizeButton.setEnabled(hasAnythingToRandomize());
		filtersLabel.setText(filterCount + (filterCount == 1 ? " search filter" : " search filters") + " active");
		filtersLabel.setVisible(filterCount > 0 && settings.isUseFilters());
	}

	// items and base models share slots, and the jaw icon counts as a base model
	private boolean hasAnythingToRandomize()
	{
		boolean slots = (settings.isItems() || settings.isBaseModels()) && locksSection.anySlotUnlocked();
		boolean icon = settings.isBaseModels() && !fashionManager.isIconLocked();
		boolean colors = settings.isColors() && locksSection.anyColorUnlocked();
		return slots || icon || colors;
	}

	private SectionToggle createSectionToggle(String name, JComponent section, ExpandedSections sections, String key)
	{
		boolean expanded = sections.isExpanded(key, false);
		section.setVisible(expanded);
		return new SectionToggle(name, expanded, isExpanded -> {
			sections.setExpanded(key, isExpanded);
			section.setVisible(isExpanded);
			revalidate();
		});
	}

	private void setUpFiltersLabel(Actions actions)
	{
		filtersLabel.setToolTipText("Open filters");
		filtersLabel.addMouseListener(PanelUtil.hoverCursor(filtersLabel));
		filtersLabel.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				actions.showSearchFilters();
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
}
