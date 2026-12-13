package com.handegg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;

public class EggTrackerTest
{
	private static final int EGG = ItemID.EASTER18_HANDEGG_LIGHT;
	private static final int WHIP = 4151;

	@Test
	public void catchWithinTheWindowCounts()
	{
		EggTracker t = new EggTracker();
		t.throwAt("Zezima", -1, 100);
		assertEquals(0, t.seen("Zezima", -1, 101));          // still walking over
		assertEquals(1, t.seen("zezima", EGG, 105));         // names match case-insensitively
		assertFalse(t.isPending("Zezima"));
		assertEquals(1, t.playersEgged());
		assertEquals(1, t.eggsLanded());
	}

	@Test
	public void repeatVictimsCountPerPlayer()
	{
		EggTracker t = new EggTracker();
		t.throwAt("Zezima", -1, 0);
		t.seen("Zezima", EGG, 1);
		t.throwAt("Zezima", -1, 50);
		assertEquals(2, t.seen("Zezima", EGG, 52));
		t.throwAt("Lynx Titan", -1, 60);
		t.seen("Lynx Titan", EGG, 61);
		assertEquals(2, t.playersEgged());
		assertEquals(3, t.eggsLanded());
		assertEquals(2, t.timesEggedBy("ZEZIMA"));
	}

	@Test
	public void missesAndLateCatchesDontCount()
	{
		EggTracker t = new EggTracker();
		t.throwAt("Zezima", -1, 0);
		assertEquals(0, t.seen("Zezima", WHIP, 3));          // hand full
		assertEquals(0, t.seen("Zezima", EGG, EggTracker.WINDOW_TICKS + 1));   // too late: not ours
		t.throwAt("Bob", -1, 0);
		t.expire(EggTracker.WINDOW_TICKS + 1);
		assertFalse(t.isPending("Bob"));
		assertEquals(0, t.eggsLanded());
		assertEquals(0, t.seen("Nobody", EGG, 1));           // never thrown at
	}

	@Test
	public void beingEggedIsAnEggFromNowhere()
	{
		EggTracker t = new EggTracker();
		assertFalse(t.selfTick(-1, 0));                      // first tick only sets the baseline
		assertTrue(t.selfTick(EGG, 0));                      // an egg arrived, none left the inventory
		assertFalse(t.selfTick(EGG, 0));                     // still holding it: not a second catch
		assertFalse(t.selfTick(-1, 1));                      // put it away
		assertFalse(t.selfTick(EGG, 0));                     // wielded our own: inventory lost one
		assertEquals(1, t.getTimesEgged());
	}

	@Test
	public void loginDoesNotCountAnEggAlreadyHeld()
	{
		EggTracker t = new EggTracker();
		t.selfTick(-1, 0);
		t.resetSelf();
		assertFalse(t.selfTick(EGG, 0));
		assertEquals(0, t.getTimesEgged());
	}

	@Test
	public void scoreSurvivesSaveAndLoad()
	{
		EggTracker t = new EggTracker();
		t.throwAt("Zezima", -1, 0);
		t.seen("Zezima", EGG, 1);
		t.throwAt("Zezima", -1, 10);
		t.seen("Zezima", EGG, 11);
		t.throwAt("Lynx Titan", -1, 20);
		t.seen("Lynx Titan", EGG, 21);
		t.selfTick(-1, 0);
		t.selfTick(EGG, 0);

		EggTracker back = new EggTracker();
		back.load(t.saveEgged(), t.getTimesEgged());
		assertEquals(2, back.playersEgged());
		assertEquals(3, back.eggsLanded());
		assertEquals(2, back.timesEggedBy("zezima"));
		assertEquals(1, back.getTimesEgged());

		back.load("ok:2|broken|bad:x|:3", -5);               // damaged entries are skipped
		assertEquals(1, back.playersEgged());
		assertEquals(0, back.getTimesEgged());
	}

	@Test
	public void someoneAlreadyHoldingAnEggIsNotEggedAgain()
	{
		EggTracker t = new EggTracker();
		t.throwAt("Zezima", EGG, 0);                          // their hand is already full of egg
		assertEquals(0, t.seen("Zezima", EGG, 1));
		assertEquals(0, t.seen("Zezima", EGG, 5));
		assertEquals(0, t.eggsLanded());
	}

	@Test
	public void freeingTheHandThenCatchingStillCounts()
	{
		EggTracker t = new EggTracker();
		t.throwAt("Zezima", WHIP, 0);                         // holding a whip when you threw
		assertEquals(0, t.seen("Zezima", WHIP, 1));
		assertEquals(0, t.seen("Zezima", -1, 2));             // unequipped it
		assertEquals(1, t.seen("Zezima", EGG, 3));            // then caught yours
	}
}
