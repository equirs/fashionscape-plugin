package eq.uirs.fashionscape.panel;

import eq.uirs.fashionscape.core.FashionManager;
import eq.uirs.fashionscape.core.event.ActiveLoadoutsChanged;
import eq.uirs.fashionscape.core.event.ColorChanged;
import eq.uirs.fashionscape.core.event.ColorLockChanged;
import eq.uirs.fashionscape.core.event.FiltersChanged;
import eq.uirs.fashionscape.core.event.HistoryChanged;
import eq.uirs.fashionscape.core.event.IconChanged;
import eq.uirs.fashionscape.core.event.IconLockChanged;
import eq.uirs.fashionscape.core.event.ItemChanged;
import eq.uirs.fashionscape.core.event.KitChanged;
import eq.uirs.fashionscape.core.event.KnownKitChanged;
import eq.uirs.fashionscape.core.event.LoadoutsChanged;
import eq.uirs.fashionscape.core.event.LockChanged;
import eq.uirs.fashionscape.core.event.RandomizerTimerChanged;
import eq.uirs.fashionscape.core.filter.FilterStore;
import eq.uirs.fashionscape.core.randomizer.RandomizerSettings;
import eq.uirs.fashionscape.core.randomizer.RandomizerTimer;
import eq.uirs.fashionscape.panel.loadout.LoadoutsPanel;
import eq.uirs.fashionscape.panel.randomizer.RandomizerPanel;
import eq.uirs.fashionscape.panel.search.SearchPanel;
import eq.uirs.fashionscape.remote.RemoteCategory;
import eq.uirs.fashionscape.remote.RemoteDataHandler;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.inject.Inject;
import javax.inject.Named;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Player;
import net.runelite.api.kit.KitType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.materialtabs.MaterialTab;
import net.runelite.client.ui.components.materialtabs.MaterialTabGroup;

@Slf4j
public class FashionscapePanel extends PluginPanel
{
	private final ClientThread clientThread;
	private final FashionManager fashionManager;
	private final RemoteDataHandler remote;
	private final RandomizerTimer randomizerTimer;

	private JButton undo;
	private JButton redo;
	private JButton clear;

	private final SearchClearingPanel tabDisplayPanel;
	private final MaterialTabGroup tabGroup;
	private final MaterialTab itemsTab;
	private final MaterialTab searchTab;
	private final MaterialTab devTab;

	private final SearchPanel searchPanel;
	private final KitsPanel kitsPanel;
	private final ItemsPanel itemsPanel;
	private final LoadoutsPanel loadoutsPanel;
	private final RandomizerPanel randomizerPanel;
	private final NetworkErrorPanel networkErrorPanel;

	private static final String TABS_CARD = "tabs";
	private static final String LOADOUTS_CARD = "loadouts";
	private final JPanel cards = new JPanel(new CardLayout());
	// selected while the loadouts view is open
	private JToggleButton loadoutsButton;
	// selected while the randomizer panel is open
	private JToggleButton randomizerButton;

	@RequiredArgsConstructor
	static class SearchClearingPanel extends JPanel
	{
		boolean shouldClearSearch = true;
		private final SearchPanel searchPanel;

		@Override
		public void removeAll()
		{
			if (shouldClearSearch)
			{
				searchPanel.clearResults();
			}
			super.removeAll();
		}
	}

	@Inject
	public FashionscapePanel(SearchPanel searchPanel, KitsPanel kitsPanel, DebugAnimationsPanel animsPanel,
							 LoadoutsPanel loadoutsPanel, FashionManager fashionManager, FilterStore filterStore,
							 ExpandedSections expandedSections, RandomizerSettings randomizerSettings,
							 RandomizerTimer randomizerTimer, ItemManager itemManager, ClientThread clientThread,
							 RemoteDataHandler remote, @Named("developerMode") boolean developerMode)
	{
		super(false);
		this.clientThread = clientThread;
		this.fashionManager = fashionManager;
		this.remote = remote;
		this.randomizerTimer = randomizerTimer;
		tabDisplayPanel = new SearchClearingPanel(searchPanel);
		tabGroup = new MaterialTabGroup(tabDisplayPanel);
		networkErrorPanel = new NetworkErrorPanel();

		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel tabPanel = new JPanel();
		tabPanel.setLayout(new BorderLayout());
		tabPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

		SearchOpener searchOpener = new SearchOpener()
		{
			@Override
			public void openSearchFor(KitType slot)
			{
				tabGroup.select(searchTab);
				searchPanel.chooseSlot(slot);
				searchPanel.clearSearch();
			}
		};
		ItemsPanel itemsPanel = new ItemsPanel(fashionManager, itemManager, searchOpener, clientThread, developerMode);
		this.itemsPanel = itemsPanel;
		this.searchPanel = searchPanel;
		this.kitsPanel = kitsPanel;
		this.loadoutsPanel = loadoutsPanel;
		loadoutsPanel.setOnClose(this::closeLoadouts);
		loadoutsPanel.setCanSave(hasVirtuals());
		randomizerPanel = new RandomizerPanel(fashionManager, itemManager, clientThread, expandedSections,
			randomizerSettings, randomizerTimer, new RandomizerPanel.Actions()
		{
			@Override
			public void changeLook(Runnable change)
			{
				FashionscapePanel.this.changeLook(change);
			}

			@Override
			public void showSearchFilters()
			{
				FashionscapePanel.this.showSearchFilters();
			}
		});
		randomizerPanel.setFilterCount(filterStore.get().activeCount());
		randomizerPanel.setVisible(false);

		itemsTab = new MaterialTab("Items", tabGroup, itemsPanel);
		MaterialTab kitsTab = new MaterialTab("Base", tabGroup, kitsPanel);
		searchTab = new MaterialTab("Search", tabGroup, searchPanel);

		// need some hacky listeners set up to clear search results when changing tabs
		searchTab.setOnSelectEvent(() -> {
			tabDisplayPanel.shouldClearSearch = false;
			searchPanel.reloadResults();
			kitsPanel.collapseOptions();
			return true;
		});
		kitsTab.setOnSelectEvent(() -> {
			tabDisplayPanel.shouldClearSearch = true;
			return true;
		});
		itemsTab.setOnSelectEvent(() -> {
			tabDisplayPanel.shouldClearSearch = true;
			kitsPanel.collapseOptions();
			return true;
		});

		tabGroup.setBorder(new EmptyBorder(5, 0, 0, 0));
		tabGroup.addTab(itemsTab);
		tabGroup.addTab(kitsTab);
		tabGroup.addTab(searchTab);
		// there's barely room for this tab; if the label is longer, the tab won't add
		devTab = new MaterialTab("Dev", tabGroup, animsPanel);
		devTab.setOnSelectEvent(() -> {
			tabDisplayPanel.shouldClearSearch = true;
			return true;
		});
		devTab.setVisible(false);
		tabGroup.addTab(devTab);
		tabGroup.select(itemsTab);

		JPanel topPanel = new JPanel(new BorderLayout());
		topPanel.add(setUpButtonPanel(), BorderLayout.NORTH);
		topPanel.add(randomizerPanel, BorderLayout.CENTER);
		add(topPanel, BorderLayout.NORTH);

		tabPanel.add(tabGroup, BorderLayout.NORTH);
		tabPanel.add(tabDisplayPanel, BorderLayout.CENTER);
		cards.add(tabPanel, TABS_CARD);
		cards.add(loadoutsPanel, LOADOUTS_CARD);
		add(cards, BorderLayout.CENTER);

		if (remote.hasFailed())
		{
			add(networkErrorPanel, BorderLayout.SOUTH);
		}

		remote.addOnReceiveDataListener(this::onExternalFetchFinished);
	}

	@Subscribe
	public void onLockChanged(LockChanged e)
	{
		randomizerPanel.onLockChanged(e);
	}

	@Subscribe
	public void onIconLockChanged(IconLockChanged e)
	{
		randomizerPanel.onIconLockChanged(e);
	}

	@Subscribe
	public void onColorLockChanged(ColorLockChanged e)
	{
		randomizerPanel.onColorLockChanged(e);
	}

	@Subscribe
	public void onRandomizerTimerChanged(RandomizerTimerChanged e)
	{
		boolean running = e.isRunning();
		SwingUtilities.invokeLater(() -> {
			randomizerPanel.setTimerRunning(running);
			// tints the button so a running timer shows while the panel is closed
			ImageIcon icon = running ? new ImageIcon(PanelUtil.tint(PanelUtil.image("shuffle"),
				ColorScheme.BRAND_ORANGE)) : PanelUtil.icon("shuffle");
			randomizerButton.setIcon(icon);
			randomizerButton.setToolTipText(running ? "Randomizer (timer on)" : "Randomizer");
		});
	}

	@Subscribe
	public void onFiltersChanged(FiltersChanged e)
	{
		int count = e.getFilters().activeCount();
		SwingUtilities.invokeLater(() -> randomizerPanel.setFilterCount(count));
	}

	@Subscribe
	public void onItemChanged(ItemChanged e)
	{
		log.debug("item changed {}", e);
		refreshButtonsEnabled();
		itemsPanel.onItemChanged(e);
		kitsPanel.onItemChanged(e);
		randomizerPanel.onItemChanged(e);
	}

	@Subscribe
	public void onKitChanged(KitChanged e)
	{
		refreshButtonsEnabled();
		kitsPanel.onKitChanged(e);
	}

	@Subscribe
	public void onColorChanged(ColorChanged e)
	{
		refreshButtonsEnabled();
		randomizerPanel.onColorChanged(e);
		kitsPanel.onColorChanged(e);
	}

	@Subscribe
	public void onIconChanged(IconChanged e)
	{
		refreshButtonsEnabled();
		kitsPanel.onIconChanged(e);
		randomizerPanel.onIconChanged(e);
	}

	@Subscribe
	public void onHistoryChanged(HistoryChanged e)
	{
		checkButtonEnabled(e.isUndo() ? undo : redo);
	}

	@Subscribe
	public void onKnownKitChanged(KnownKitChanged e)
	{
		itemsPanel.onKnownKitChanged(e);
	}

	@Subscribe
	public void onLoadoutsChanged(LoadoutsChanged e)
	{
		SwingUtilities.invokeLater(loadoutsPanel::rebuild);
	}

	@Subscribe
	public void onActiveLoadoutsChanged(ActiveLoadoutsChanged e)
	{
		SwingUtilities.invokeLater(() -> loadoutsPanel.setActive(e.getIds()));
	}

	private void refreshButtonsEnabled()
	{
		checkButtonEnabled(clear);
		loadoutsPanel.setCanSave(hasVirtuals());
	}

	public void onPlayerChanged(Player player)
	{
		if (kitsPanel != null)
		{
			kitsPanel.onPlayerChanged(player);
		}
		if (itemsPanel != null)
		{
			itemsPanel.refreshWeaponWarnings();
		}
	}

	public void onLookChanged()
	{
		if (searchPanel != null)
		{
			searchPanel.onLookChanged();
		}
	}

	public void setDevTabVisible(boolean visible)
	{
		if (!visible && devTab.isSelected())
		{
			tabGroup.select(itemsTab);
		}
		devTab.setVisible(visible);
	}

	private JPanel setUpButtonPanel()
	{
		JPanel buttonContainer = new JPanel();
		buttonContainer.setBorder(new EmptyBorder(5, 10, 0, 10));
		buttonContainer.setLayout(new GridBagLayout());
		buttonContainer.setBackground(ColorScheme.DARK_GRAY_COLOR);

		GridBagConstraints c = new GridBagConstraints();
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(0, 1, 0, 1);
		c.weightx = 1;
		c.weighty = 1;
		c.gridx = 0;
		c.gridy = 0;

		undo = new JButton(PanelUtil.icon("undo"));
		undo.setToolTipText("Undo");
		undo.addActionListener(e -> clientThread.invokeLater(() -> {
			fashionManager.undo();
			onLookChanged();
		}));
		checkButtonEnabled(undo);
		undo.addMouseListener(PanelUtil.hoverCursor(this));
		undo.setFocusPainted(false);
		buttonContainer.add(undo, c);
		c.gridx++;

		redo = new JButton(PanelUtil.icon("redo"));
		redo.setToolTipText("Redo");
		redo.addActionListener(e -> clientThread.invokeLater(() -> {
			fashionManager.redo();
			onLookChanged();
		}));
		checkButtonEnabled(redo);
		redo.addMouseListener(PanelUtil.hoverCursor(this));
		redo.setFocusPainted(false);
		buttonContainer.add(redo, c);
		c.gridx++;

		randomizerButton = new JToggleButton(PanelUtil.icon("shuffle"));
		randomizerButton.setToolTipText("Randomizer");
		randomizerButton.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (SwingUtilities.isRightMouseButton(e) && randomizerPanel.canRandomize())
				{
					randomizerPanel.randomize();
				}
			}
		});
		// the click has already toggled the selection
		randomizerButton.addActionListener(e -> {
			if (randomizerButton.isSelected())
			{
				openRandomizer();
			}
			else
			{
				closeRandomizer();
			}
		});
		randomizerButton.setFocusPainted(false);
		randomizerButton.addMouseListener(PanelUtil.hoverCursor(this));
		buttonContainer.add(randomizerButton, c);
		c.gridx++;

		loadoutsButton = new JToggleButton(PanelUtil.icon("load"));
		loadoutsButton.setToolTipText("Loadouts");
		// the click has already toggled the selection
		loadoutsButton.addActionListener(e -> {
			if (loadoutsButton.isSelected())
			{
				openLoadouts();
			}
			else
			{
				closeLoadouts();
			}
		});
		loadoutsButton.setFocusPainted(false);
		loadoutsButton.addMouseListener(PanelUtil.hoverCursor(this));
		buttonContainer.add(loadoutsButton, c);
		c.gridx++;

		clear = new JButton(PanelUtil.icon("clear"));
		clear.setToolTipText("Clear all");
		clear.addActionListener(e -> {
			randomizerTimer.stop();
			changeLook(fashionManager::clear);
		});
		clear.setFocusPainted(false);
		clear.addMouseListener(PanelUtil.hoverCursor(this));
		checkButtonEnabled(clear);
		buttonContainer.add(clear, c);

		return buttonContainer;
	}

	private void showSearchFilters()
	{
		tabGroup.select(searchTab);
		searchPanel.showFilters();
	}

	private void changeLook(Runnable change)
	{
		clientThread.invokeLater(() -> {
			change.run();
			onLookChanged();
		});
	}

	private void openRandomizer()
	{
		if (loadoutsButton.isSelected())
		{
			closeLoadouts();
		}
		randomizerButton.setSelected(true);
		randomizerPanel.setVisible(true);
		revalidate();
	}

	private void closeRandomizer()
	{
		randomizerButton.setSelected(false);
		randomizerPanel.setVisible(false);
		revalidate();
	}

	private void openLoadouts()
	{
		closeRandomizer();
		loadoutsButton.setSelected(true);
		loadoutsPanel.rebuild();
		((CardLayout) cards.getLayout()).show(cards, LOADOUTS_CARD);
	}

	private void closeLoadouts()
	{
		loadoutsButton.setSelected(false);
		loadoutsPanel.endPreview();
		((CardLayout) cards.getLayout()).show(cards, TABS_CARD);
		// results may be stale after applying a loadout
		clientThread.invokeLater(this::onLookChanged);
	}

	private boolean hasVirtuals()
	{
		return !fashionManager.getLayers().getVirtualModels().isEmpty();
	}

	private void checkButtonEnabled(JButton button)
	{
		if (button == null)
		{
			return;
		}
		boolean enabled = true;
		if (button == undo)
		{
			enabled = fashionManager.canUndo();
		}
		else if (button == redo)
		{
			enabled = fashionManager.canRedo();
		}
		// other buttons are always enabled
		button.setEnabled(enabled);
	}

	private void onExternalFetchFinished(RemoteCategory category, boolean hasFailed)
	{
		remove(networkErrorPanel);
		if (remote.hasFailed())
		{
			add(networkErrorPanel, BorderLayout.SOUTH);
		}
	}
}

