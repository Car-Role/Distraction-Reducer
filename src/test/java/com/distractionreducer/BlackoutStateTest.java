package com.distractionreducer;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BlackoutStateTest
{
	private final BlackoutState state = new BlackoutState();
	private final BlackoutState.Sample sample = new BlackoutState.Sample();

	public BlackoutStateTest()
	{
		sample.restoreDelay = 3;
		sample.combatRestoreDelay = 8;
	}

	private void expect(String darkPerTick)
	{
		StringBuilder actual = new StringBuilder();
		for (int i = 0; i < darkPerTick.length(); i++)
		{
			actual.append(state.tick(sample) ? 'D' : '.');
		}
		assertEquals(darkPerTick, actual.toString());
	}

	@Test
	public void skillingDarkensAtOnceAndClearsAfterRestoreDelay()
	{
		sample.skilling = true;
		expect("DDD");
		sample.skilling = false;
		expect("DD...");
	}

	@Test
	public void activationDelayHoldsTheScreenClear()
	{
		sample.activationDelay = 5;
		sample.skilling = true;
		expect("....DD");
	}

	@Test
	public void activationDelaySurvivesShortGapsButNotLongOnes()
	{
		sample.activationDelay = 4;
		sample.skilling = true;
		expect("..");
		sample.skilling = false;
		expect("..");
		sample.skilling = true;
		expect(".D");

		state.stopActivity();
		expect("..");
		sample.skilling = false;
		expect("...");
		sample.skilling = true;
		expect("...D");
	}

	@Test
	public void activationDelayWaitsOutSlowActivitiesWithALongRestoreDelay()
	{
		sample.activationDelay = 5;
		sample.restoreDelay = 6;
		for (int i = 0; i < 2; i++)
		{
			sample.skilling = true;
			expect("..");
			sample.skilling = false;
			expect("...");
		}
		sample.skilling = true;
		expect("DD");
	}

	@Test
	public void shortActionsNeverDarkenWithActivationDelay()
	{
		sample.activationDelay = 5;
		sample.skilling = true;
		expect("...");
		sample.skilling = false;
		expect("......");
	}

	@Test
	public void movingClearsAtOnceAndForgetsTheActivity()
	{
		sample.skilling = true;
		expect("D");
		sample.moving = true;
		expect(".");
		sample.moving = false;
		sample.skilling = false;
		expect("..");
	}

	@Test
	public void interfaceKeepsTheScreenClearBrieflyAfterClosing()
	{
		sample.skilling = true;
		sample.interfaceOpen = true;
		expect("..");
		sample.interfaceOpen = false;
		expect("..D");
	}

	@Test
	public void screenshotClearsForTwoTicks()
	{
		sample.skilling = true;
		expect("D");
		state.clearForScreenshot();
		expect("..D");
	}

	@Test
	public void damageClearsSkillingButNotCombat()
	{
		sample.skilling = true;
		expect("D");
		state.clearForDamage();
		expect("....D");

		state.clearForDamage();
		sample.fighting = true;
		expect("DD");
	}

	@Test
	public void unsafePlacesClearAtOnceWithoutARestoreDelay()
	{
		sample.skilling = true;
		expect("D");
		sample.skillingAllowed = false;
		expect(".");
	}

	@Test
	public void manualBlackoutRightAfterBankingDoesNotFlicker()
	{
		sample.interfaceOpen = true;
		expect(".");
		sample.interfaceOpen = false;
		state.setManual(true);
		expect("DDDD");
	}

	@Test
	public void damageForgetsSkillingThatHasStopped()
	{
		sample.restoreDelay = 50;
		sample.skilling = true;
		expect("DD");
		sample.skilling = false;
		state.clearForDamage();
		expect("........");
	}

	@Test
	public void manualBlackoutIsClearInUnsafePlaces()
	{
		state.setManual(true);
		expect("D");
		sample.skillingAllowed = false;
		expect(".");
	}

	@Test
	public void combatOverrideClearsAtOnceAndReturnsWhenItEnds()
	{
		sample.fighting = true;
		expect("D");
		sample.combatAllowed = false;
		expect("..");
		sample.combatAllowed = true;
		expect("D");
	}

	@Test
	public void combatClearsAfterItsOwnDelay()
	{
		sample.fighting = true;
		expect("D");
		sample.fighting = false;
		expect("DDDDDDD..");
	}

	@Test
	public void fightingSomethingElseEndsTheCombatBlackout()
	{
		sample.fighting = true;
		expect("D");
		sample.fighting = false;
		sample.fightingOther = true;
		expect(".");
	}

	@Test
	public void manualBlackoutIgnoresEarlierDamageAndKeepsThePause()
	{
		state.clearForDamage();
		state.setPaused(true);
		state.setManual(true);
		expect("DDD");
		sample.moving = true;
		expect(".");
		sample.moving = false;
		sample.skilling = true;
		expect("...");
	}

	@Test
	public void resetForgetsEverythingButThePause()
	{
		sample.skilling = true;
		expect("D");
		state.setPaused(true);
		expect(".");
		state.reset();
		expect(".");
		assertTrue(state.isPaused());
		state.setPaused(false);
		expect("D");
		sample.skilling = false;
		state.reset();
		expect(".");
	}

	@Test
	public void manualBlackoutLastsUntilSomethingNeedsThePlayer()
	{
		state.setManual(true);
		expect("DDDDDDDDDDDDDDD");
		state.clearForDamage();
		expect("............");
		assertFalse(state.isManual());

		state.setManual(true);
		sample.moving = true;
		expect(".");
		sample.moving = false;
		expect(".");
	}

	@Test
	public void hugeAndNegativeDelaysAreSafe()
	{
		sample.restoreDelay = Integer.MAX_VALUE;
		sample.skilling = true;
		expect("D");
		sample.skilling = false;
		for (int i = 0; i < BlackoutState.MAX_DELAY_TICKS; i++)
		{
			state.tick(sample);
		}
		expect(".");

		sample.restoreDelay = -5;
		sample.activationDelay = -5;
		sample.skilling = true;
		expect("D");
		sample.skilling = false;
		expect(".");
	}
}
