package eq.uirs.fashionscape.panel.randomizer;

import eq.uirs.fashionscape.panel.PanelUtil;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.annotation.Nullable;
import javax.swing.ImageIcon;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import net.runelite.client.util.ImageUtil;

/**
 * Icon toggle for a randomizer lock
 */
class LockToggle extends JToggleButton
{
	private static final int LOCK_SIZE = 11;
	private static final BufferedImage LOCK = ImageUtil.resizeImage(PanelUtil.image("lock-badge"),
		LOCK_SIZE, LOCK_SIZE, true);
	private static final Color LOCK_BACKING = new Color(20, 20, 20, 230);
	private static final int LOCK_PADDING = 2;
	// item icons get hard to make out below this
	private static final float LOCKED_ICON_ALPHA = 0.7f;

	private final String name;
	private BufferedImage image;
	// what the toggle currently shows (e.g. an item name), added to the tooltip
	@Nullable
	private String detail;

	// the click toggles the selection before onToggle runs; setLocked then shows the real lock state
	LockToggle(BufferedImage image, String name, Runnable onToggle, Runnable onReroll)
	{
		this.image = image;
		this.name = name;
		setFocusPainted(false);
		setMargin(new Insets(1, 1, 1, 1));
		addMouseListener(PanelUtil.hoverCursor(this));
		addActionListener(e -> onToggle.run());
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (SwingUtilities.isRightMouseButton(e))
				{
					onReroll.run();
				}
			}
		});
	}

	void setLocked(boolean locked)
	{
		setSelected(locked);
		setIcon(new ImageIcon(locked ? dimmed(image) : image));
		String suffix = detail != null ? " (" + detail + ")" : "";
		setToolTipText((locked ? "Unlock " : "Lock ") + name + suffix);
	}

	void setImage(BufferedImage image, @Nullable String detail)
	{
		this.image = image;
		this.detail = detail;
		setLocked(isSelected());
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		super.paintComponent(g);
		if (!isSelected())
		{
			return;
		}
		int backingWidth = LOCK.getWidth() + 2 * LOCK_PADDING;
		int backingHeight = LOCK.getHeight() + 2 * LOCK_PADDING;
		int x = getWidth() - backingWidth - LOCK_PADDING;
		int y = getHeight() - backingHeight - LOCK_PADDING;
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(LOCK_BACKING);
		g2.fillRoundRect(x, y, backingWidth, backingHeight, 4, 4);
		g2.drawImage(LOCK, x + LOCK_PADDING, y + LOCK_PADDING, null);
		g2.dispose();
	}

	private static BufferedImage dimmed(BufferedImage image)
	{
		BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = result.createGraphics();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, LOCKED_ICON_ALPHA));
		g.drawImage(image, 0, 0, null);
		g.dispose();
		return result;
	}
}
