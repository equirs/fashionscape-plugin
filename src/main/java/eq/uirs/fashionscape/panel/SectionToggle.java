package eq.uirs.fashionscape.panel;

import java.util.function.Consumer;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;

/**
 * Toggle that shows or hides a panel section, with an arrow after its text
 */
public class SectionToggle extends JToggleButton
{
	private final String sectionName;

	// onToggle receives whether the section is now expanded
	public SectionToggle(String sectionName, boolean expanded, Consumer<Boolean> onToggle)
	{
		this.sectionName = sectionName;
		setSelected(expanded);
		setFocusPainted(false);
		setHorizontalTextPosition(SwingConstants.LEADING);
		addMouseListener(PanelUtil.hoverCursor(this));
		addActionListener(e -> {
			refreshIcon();
			onToggle.accept(isSelected());
		});
		refreshIcon();
	}

	private void refreshIcon()
	{
		boolean expanded = isSelected();
		setIcon(PanelUtil.icon(expanded ? "up" : "down"));
		setToolTipText((expanded ? "Hide " : "Show ") + sectionName);
	}
}
