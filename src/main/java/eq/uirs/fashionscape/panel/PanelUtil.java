package eq.uirs.fashionscape.panel;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;
import net.runelite.client.util.ImageUtil;

// for reusing stuff in fashionscape panels
public class PanelUtil
{
	// returns image `name`.png from panel resources
	public static BufferedImage image(String name)
	{
		return ImageUtil.loadImageResource(PanelUtil.class, name + ".png");
	}

	// keeps the image's alpha, unlike ImageUtil.fillImage, so anti-aliased edges stay smooth
	public static BufferedImage tint(BufferedImage image, Color color)
	{
		BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = result.createGraphics();
		g.drawImage(image, 0, 0, null);
		g.setComposite(AlphaComposite.SrcIn);
		g.setColor(color);
		g.fillRect(0, 0, image.getWidth(), image.getHeight());
		g.dispose();
		return result;
	}

	// returns image icon `name`.png from panel resources
	public static ImageIcon icon(String name)
	{
		return new ImageIcon(image(name));
	}

	// show hand cursor while hovering, default cursor otherwise
	public static MouseAdapter hoverCursor(Component target)
	{
		return new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				if (e.getComponent().isEnabled())
				{
					target.setCursor(new Cursor(Cursor.HAND_CURSOR));
				}
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				target.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
			}
		};
	}
}
