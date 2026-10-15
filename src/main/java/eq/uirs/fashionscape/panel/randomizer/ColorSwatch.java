package eq.uirs.fashionscape.panel.randomizer;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.annotation.Nullable;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.util.ImageUtil;

/**
 * Builds color lock icons: a rounded square filled with the color, with the slot's glyph on top
 */
class ColorSwatch
{
	private static final int GLYPH_INSET = 2;
	private static final int ARC = 6;
	private static final Color DARK_GLYPH = new Color(30, 30, 30);
	private static final Color LIGHT_GLYPH = new Color(230, 230, 230);
	// perceived brightness (0-255) above which the glyph turns dark
	private static final double LIGHT_FILL = 128;

	// a null color (e.g. while logged out) gets a neutral fill
	static BufferedImage create(BufferedImage glyph, int size, @Nullable Color color)
	{
		Color fill = color != null ? color : ColorScheme.MEDIUM_GRAY_COLOR;
		int glyphSize = size - 2 * GLYPH_INSET;
		BufferedImage scaledGlyph = ImageUtil.resizeImage(glyph, glyphSize, glyphSize);
		BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = result.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(fill);
		g.fillRoundRect(0, 0, size, size, ARC, ARC);
		g.drawImage(tint(scaledGlyph, glyphColor(fill)), GLYPH_INSET, GLYPH_INSET, null);
		g.dispose();
		return result;
	}

	// keeps the image's alpha, unlike ImageUtil.fillImage, so anti-aliased edges stay smooth
	private static BufferedImage tint(BufferedImage image, Color color)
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

	private static Color glyphColor(Color fill)
	{
		double brightness = 0.299 * fill.getRed() + 0.587 * fill.getGreen() + 0.114 * fill.getBlue();
		return brightness > LIGHT_FILL ? DARK_GLYPH : LIGHT_GLYPH;
	}
}
