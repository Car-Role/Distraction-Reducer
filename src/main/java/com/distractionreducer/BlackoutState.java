package com.distractionreducer;

/**
 * Decides, once per game tick, whether the screen should be dark.
 *
 * <p>This class knows nothing about the client, so every timing and safety rule can be unit tested.
 * Nothing else may decide to darken the screen.
 */
final class BlackoutState
{
	/** Delays above this are treated as this, so a typo can never leave the screen dark for good. */
	static final int MAX_DELAY_TICKS = 500;

	/** Some activities idle for a tick or two between actions. That must not restart the activation delay. */
	private static final int ACTIVATION_GAP_TICKS = 2;

	private static final int INTERFACE_CLEAR_TICKS = 3;
	private static final int SCREENSHOT_CLEAR_TICKS = 3;
	private static final int DAMAGE_CLEAR_TICKS = 5;

	/** What the plugin saw this tick. */
	static final class Sample
	{
		boolean skilling;
		boolean fighting;
		/** Fighting something that is not on the player's list, so the last fight is over */
		boolean fightingOther;
		boolean moving;
		boolean interfaceOpen;
		/** False where a skilling blackout is unsafe, for example in the Wilderness */
		boolean skillingAllowed = true;
		/** False while a combat override applies, for example at low health */
		boolean combatAllowed = true;
		int activationDelay;
		int restoreDelay;
		int combatRestoreDelay;
	}

	private int skillingTicks;
	private int skillingIdleTicks;
	private boolean skillingHeld;

	private int combatIdleTicks;
	private boolean combatHeld;

	private int interfaceClearTicks;
	private int screenshotClearTicks;
	private int damageClearTicks;

	private boolean paused;
	private boolean manual;

	/**
	 * Advances one game tick.
	 *
	 * @return true if the screen should be dark until the next tick
	 */
	boolean tick(Sample sample)
	{
		interfaceClearTicks = Math.max(0, interfaceClearTicks - 1);
		screenshotClearTicks = Math.max(0, screenshotClearTicks - 1);
		damageClearTicks = Math.max(0, damageClearTicks - 1);

		if (sample.interfaceOpen)
		{
			interfaceClearTicks = INTERFACE_CLEAR_TICKS;
		}

		if (sample.moving || sample.interfaceOpen)
		{
			stopActivity();
			manual = false;
			return false;
		}

		updateSkilling(sample);
		updateCombat(sample);

		if (interfaceClearTicks > 0 || screenshotClearTicks > 0)
		{
			return false;
		}

		if (manual)
		{
			return sample.skillingAllowed;
		}
		if (paused)
		{
			return false;
		}

		boolean showForSkilling = skillingHeld && sample.skillingAllowed && damageClearTicks == 0;
		boolean showForCombat = combatHeld && sample.combatAllowed;
		return showForSkilling || showForCombat;
	}

	private void updateSkilling(Sample sample)
	{
		if (sample.skilling)
		{
			skillingTicks++;
			skillingIdleTicks = 0;
			if (skillingTicks >= clampDelay(sample.activationDelay))
			{
				skillingHeld = true;
			}
			return;
		}

		skillingIdleTicks++;
		if (skillingIdleTicks >= clampDelay(sample.restoreDelay))
		{
			skillingHeld = false;
			if (skillingIdleTicks > ACTIVATION_GAP_TICKS)
			{
				skillingTicks = 0;
			}
		}
	}

	private void updateCombat(Sample sample)
	{
		if (sample.fighting)
		{
			combatHeld = true;
			combatIdleTicks = 0;
			return;
		}

		combatIdleTicks++;
		if (sample.fightingOther || combatIdleTicks >= clampDelay(sample.combatRestoreDelay))
		{
			combatHeld = false;
		}
	}

	private static int clampDelay(int ticks)
	{
		return Math.max(0, Math.min(MAX_DELAY_TICKS, ticks));
	}

	/** Forgets the current activity, so the screen only darkens again for something seen from now on. */
	void stopActivity()
	{
		skillingTicks = 0;
		skillingIdleTicks = 0;
		skillingHeld = false;
		combatIdleTicks = 0;
		combatHeld = false;
	}

	/** Forgets everything except the player's own pause, which should survive a world hop. */
	void reset()
	{
		stopActivity();
		interfaceClearTicks = 0;
		screenshotClearTicks = 0;
		damageClearTicks = 0;
		manual = false;
	}

	void clearForScreenshot()
	{
		screenshotClearTicks = SCREENSHOT_CLEAR_TICKS;
	}

	void clearForDamage()
	{
		damageClearTicks = DAMAGE_CLEAR_TICKS;
		// Only skilling that is still going on may darken the screen afterwards
		skillingHeld = false;
		manual = false;
	}

	boolean isCombatHeld()
	{
		return combatHeld;
	}

	boolean isPaused()
	{
		return paused;
	}

	void setPaused(boolean paused)
	{
		this.paused = paused;
		if (paused)
		{
			manual = false;
		}
	}

	boolean isManual()
	{
		return manual;
	}

	/** The player asked for this blackout, so it also shows while paused and ignores what cleared the screen earlier. */
	void setManual(boolean manual)
	{
		this.manual = manual;
		if (manual)
		{
			interfaceClearTicks = 0;
			screenshotClearTicks = 0;
			damageClearTicks = 0;
		}
	}
}
