package com.distractionreducer;

import java.lang.reflect.Field;
import java.util.Set;
import net.runelite.api.gameval.AnimationID;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OpenIssueRegressionTest
{
    @SuppressWarnings("unchecked")
    private static Set<Integer> set(String name) throws Exception
    {
        Field field = DistractionReducerPlugin.class.getDeclaredField(name);
        field.setAccessible(true);
        return (Set<Integer>) field.get(null);
    }

    @Test
    public void dragonHarpoonOrTriggersFishing() throws Exception
    {
        Set<Integer> fishing = set("FISHING_ANIMATION_IDS");
        assertTrue(fishing.contains(AnimationID.HUMAN_HARPOON_TRAILBLAZER_NO_INFERNAL));
        assertTrue(fishing.contains(AnimationID.HUMAN_HARPOON_TRAILBLAZER_RELOADED));
        assertTrue(fishing.contains(AnimationID.HUMAN_HARPOON_TRAILBLAZER_RELOADED_NO_INFERNAL));
    }

    @Test
    public void trailblazerReloadedPickaxeTriggersMiningIncludingStars() throws Exception
    {
        Set<Integer> mining = set("MINING_ANIMATION_IDS");
        assertTrue(mining.contains(AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE));
        assertTrue(mining.contains(AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_NOREACHFORWARD));
        assertTrue(mining.contains(AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_NO_INFERNAL_NOREACHFORWARD));
    }

    @Test
    public void toaRegionsCoverZebakAndCrondis() throws Exception
    {
        Set<Integer> toa = set("TOA_REGIONS");
        assertTrue("Zebak", toa.contains(15700));
        assertTrue("Crondis", toa.contains(15698));
        assertTrue("Akkha", toa.contains(14676));
        assertTrue("Wardens P3", toa.contains(15696));
    }

    @Test
    public void shapingGolemsTriggersCrafting() throws Exception
    {
        Set<Integer> crafting = set("CRAFTING_ANIMATION_IDS");
        assertTrue(crafting.contains(AnimationID.HUMAN_GOLEM_CHISEL));
        assertTrue(crafting.contains(AnimationID.HUMAN_GOLEM_CHISEL_END));
    }

    @Test
    public void collectingBloodwoodSapTriggersWoodcutting() throws Exception
    {
        assertTrue(set("WOODCUTTING_ANIMATION_IDS").contains(AnimationID.HUMAN_PICKUPTABLE_WALKMERGE_NOHELD));
    }

    @Test
    public void screenshotMessagesHideTheOverlay()
    {
        assertTrue(DistractionReducerPlugin.isScreenshotMessage("Congratulations, you've just advanced your Fishing level. You are now level 50."));
        assertTrue(DistractionReducerPlugin.isScreenshotMessage("Congratulations, you've reached the highest possible Fishing level of 99."));
        assertTrue(DistractionReducerPlugin.isScreenshotMessage("New item added to your collection log: <col=ef1020>Heron</col>"));
        assertTrue(DistractionReducerPlugin.isScreenshotMessage("<col=ef1020>You have a funny feeling like you're being followed.</col>"));
        assertFalse(DistractionReducerPlugin.isScreenshotMessage("You catch a shark."));
        assertFalse(DistractionReducerPlugin.isScreenshotMessage(null));
    }

    @Test
    public void onlyLevelUpBoxesCountAsLevelUps()
    {
        assertTrue(DistractionReducerPlugin.isLevelUpText("Congratulations, you just advanced a Hunter level.<br>Your Hunter level is now 50."));
        assertTrue(DistractionReducerPlugin.isLevelUpText("Your Hitpoints are now 99."));
        assertFalse(DistractionReducerPlugin.isLevelUpText("You can't carry any more logs."));
        assertFalse(DistractionReducerPlugin.isLevelUpText(null));
    }
}
