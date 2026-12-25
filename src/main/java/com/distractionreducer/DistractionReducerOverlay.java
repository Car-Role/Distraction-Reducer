package com.distractionreducer;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Area;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Menu;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

class DistractionReducerOverlay extends Overlay
{
	private final DistractionReducerConfig config;
	private final Client client;

	private boolean visible;

	@Inject
	DistractionReducerOverlay(DistractionReducerConfig config, Client client)
	{
		this.config = config;
		this.client = client;
		setPosition(OverlayPosition.DYNAMIC);
		setPriority(PRIORITY_HIGH);
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
	}

	void setVisible(boolean visible)
	{
		this.visible = visible;
	}

	boolean isVisible()
	{
		return visible;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!visible)
		{
			return null;
		}

		Color color = config.overlayColor();
		if (color == null || color.getAlpha() == 0)
		{
			return null;
		}

		Rectangle screen = new Rectangle(0, 0, client.getCanvasWidth(), client.getCanvasHeight());
		List<Rectangle> holes = findHoles();

		graphics.setColor(color);
		if (holes.isEmpty())
		{
			graphics.fill(screen);
		}
		else
		{
			Area area = new Area(screen);
			holes.forEach(hole -> area.subtract(new Area(hole)));
			graphics.fill(area);
		}

		// No size, so RuneLite never treats the blackout as an overlay under the mouse
		return null;
	}

	/** The parts of the screen that stay uncovered */
	private List<Rectangle> findHoles()
	{
		List<Rectangle> holes = new ArrayList<>();

		if (client.isMenuOpen())
		{
			// The blackout is drawn above the right-click menu
			Menu menu = client.getMenu();
			holes.add(new Rectangle(menu.getMenuX(), menu.getMenuY(), menu.getMenuWidth(), menu.getMenuHeight()));
		}
		if (config.showChat())
		{
			addWidget(holes, InterfaceID.Chatbox.UNIVERSE);
		}
		if (config.showInventory())
		{
			addWidget(holes, InterfaceID.Inventory.ITEMS);
			addWidget(holes, InterfaceID.Stats.UNIVERSE);
		}
		if (config.showOrbs())
		{
			addWidget(holes, InterfaceID.Orbs.ORB_HEALTH);
			addWidget(holes, InterfaceID.OrbsNomap.ORB_HEALTH);
			addWidget(holes, InterfaceID.Orbs.ORB_PRAYER);
			addWidget(holes, InterfaceID.OrbsNomap.ORB_PRAYER);
			addWidget(holes, InterfaceID.Orbs.ORB_RUNENERGY);
			addWidget(holes, InterfaceID.OrbsNomap.ORB_RUNENERGY);
			addWidget(holes, InterfaceID.Orbs.ORB_SPECENERGY);
			addWidget(holes, InterfaceID.OrbsNomap.ORB_SPECENERGY);
		}
		return holes;
	}

	private void addWidget(List<Rectangle> holes, int componentId)
	{
		Widget widget = client.getWidget(componentId);
		if (widget != null && !widget.isHidden())
		{
			holes.add(widget.getBounds());
		}
	}
}
