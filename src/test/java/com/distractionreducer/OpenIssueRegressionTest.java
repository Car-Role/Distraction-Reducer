package com.distractionreducer;

import java.lang.reflect.Field;
import java.util.Set;
import net.runelite.api.gameval.AnimationID;
import org.junit.Test;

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
}
