package com.distractionreducer;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import net.runelite.api.Client;
import net.runelite.api.Menu;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class DistractionReducerOverlayTest
{
	private static final int DARK = Color.BLACK.getRGB();
	private static final int CLEAR = 0;

	private final Client client = mock(Client.class);
	private final DistractionReducerConfig config = mock(DistractionReducerConfig.class, CALLS_REAL_METHODS);
	private final DistractionReducerOverlay overlay = new DistractionReducerOverlay(config, client);

	@Before
	public void setUp()
	{
		when(client.getCanvasWidth()).thenReturn(200);
		when(client.getCanvasHeight()).thenReturn(100);
		when(config.overlayColor()).thenReturn(Color.BLACK);
		overlay.setVisible(true);
	}

	private BufferedImage render()
	{
		BufferedImage image = new BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		assertNull(overlay.render(graphics));
		graphics.dispose();
		return image;
	}

	private void widget(int id, Rectangle bounds, boolean hidden)
	{
		Widget widget = mock(Widget.class);
		when(widget.getBounds()).thenReturn(bounds);
		when(widget.isHidden()).thenReturn(hidden);
		when(client.getWidget(id)).thenReturn(widget);
	}

	@Test
	public void coversTheWholeScreen()
	{
		BufferedImage image = render();
		assertEquals(DARK, image.getRGB(0, 0));
		assertEquals(DARK, image.getRGB(199, 99));

		overlay.setVisible(false);
		assertEquals(CLEAR, render().getRGB(0, 0));
	}

	@Test
	public void leavesChosenPartsUncovered()
	{
		widget(InterfaceID.Chatbox.UNIVERSE, new Rectangle(0, 80, 50, 40), false);
		widget(InterfaceID.Inventory.ITEMS, new Rectangle(150, 50, 40, 40), true);
		when(config.showChat()).thenReturn(true);
		when(config.showInventory()).thenReturn(true);

		BufferedImage image = render();
		assertEquals(CLEAR, image.getRGB(10, 90));
		assertEquals(DARK, image.getRGB(60, 90));
		assertEquals("A hidden tab stays covered", DARK, image.getRGB(160, 60));
	}

	@Test
	public void inventoryAndOrbsHaveTheirOwnSwitches()
	{
		widget(InterfaceID.Inventory.ITEMS, new Rectangle(150, 50, 40, 40), false);
		widget(InterfaceID.Orbs.ORB_HEALTH, new Rectangle(100, 0, 20, 20), false);
		assertEquals(DARK, render().getRGB(160, 60));
		assertEquals(DARK, render().getRGB(110, 10));
		when(config.showInventory()).thenReturn(true);
		assertEquals(CLEAR, render().getRGB(160, 60));
		assertEquals(DARK, render().getRGB(110, 10));
		when(config.showOrbs()).thenReturn(true);
		assertEquals(CLEAR, render().getRGB(110, 10));
	}

	@Test
	public void rightClickMenuStaysReadable()
	{
		Menu menu = mock(Menu.class);
		when(menu.getMenuX()).thenReturn(20);
		when(menu.getMenuY()).thenReturn(20);
		when(menu.getMenuWidth()).thenReturn(30);
		when(menu.getMenuHeight()).thenReturn(30);
		when(client.getMenu()).thenReturn(menu);
		when(client.isMenuOpen()).thenReturn(true);

		BufferedImage image = render();
		assertEquals(CLEAR, image.getRGB(30, 30));
		assertEquals(DARK, image.getRGB(60, 30));
	}
}
