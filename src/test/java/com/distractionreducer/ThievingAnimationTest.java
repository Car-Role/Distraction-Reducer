package com.distractionreducer;

import java.lang.reflect.Field;
import java.util.Set;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ThievingAnimationTest
{
    @Test
    public void genericPickupAnimationIsNotAlwaysThieving() throws Exception
    {
        Field field = DistractionReducerPlugin.class.getDeclaredField("THIEVING_ANIMATION_IDS");
        field.setAccessible(true);

        @SuppressWarnings("unchecked")
        Set<Integer> thievingAnimations = (Set<Integer>) field.get(null);

        assertFalse(
                "HUMAN_PICKUPTABLE (832) is shared with STASH units and must be gated on a steal click",
                thievingAnimations.contains(net.runelite.api.gameval.AnimationID.HUMAN_PICKUPTABLE)
        );
    }

    @Test
    public void onlyStealOptionsCountAsStallThieving()
    {
        assertTrue(DistractionReducerPlugin.isStealOption("Steal-from"));
        assertTrue(DistractionReducerPlugin.isStealOption("Steal from"));
        assertFalse(DistractionReducerPlugin.isStealOption("Search"));
        assertFalse(DistractionReducerPlugin.isStealOption("Build"));
        assertFalse(DistractionReducerPlugin.isStealOption("Take"));
        assertFalse(DistractionReducerPlugin.isStealOption(null));
    }
}
