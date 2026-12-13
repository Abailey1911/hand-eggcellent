package com.handegg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class HandeggRulesTest
{
	@Test
	public void emptyWeaponSlotIsAFreeHand()
	{
		assertTrue(HandeggRules.handFree(-1));
	}

	@Test
	public void anyWeaponFillsTheHand()
	{
		assertFalse(HandeggRules.handFree(4151));   // abyssal whip
		assertFalse(HandeggRules.handFree(0));
	}

	@Test
	public void allThreeHandeggsCount()
	{
		assertEquals(3, HandeggRules.HANDEGGS.size());
		assertTrue(HandeggRules.isHandegg(22355));  // holy handegg, per the wiki
		assertFalse(HandeggRules.isHandegg(1961));  // easter egg
	}

	@Test
	public void quipsStayPutThenMoveOn()
	{
		String now = HandeggRules.quipFor("Pho K", 0);
		assertEquals(now, HandeggRules.quipFor("Pho K", HandeggRules.QUIP_MS - 1));
		assertFalse(now.equals(HandeggRules.quipFor("Pho K", HandeggRules.QUIP_MS)));
		assertTrue(HandeggRules.quipFor(null, 123).length() > 0);
		for (String q : HandeggRules.QUIPS)
		{
			assertTrue(q, q.length() <= 28);   // short enough to read above a head
		}
	}

	@Test
	public void huesStayInRange()
	{
		for (long t = 0; t < 20000; t += 777)
		{
			float h = HandeggRules.hueFor("Zezima", t);
			assertTrue(h >= 0f && h < 1f);
		}
	}

	@Test
	public void ordinalsReadRight()
	{
		assertEquals("1st", HandeggRules.ordinal(1));
		assertEquals("2nd", HandeggRules.ordinal(2));
		assertEquals("3rd", HandeggRules.ordinal(3));
		assertEquals("4th", HandeggRules.ordinal(4));
		assertEquals("11th", HandeggRules.ordinal(11));
		assertEquals("12th", HandeggRules.ordinal(12));
		assertEquals("13th", HandeggRules.ordinal(13));
		assertEquals("21st", HandeggRules.ordinal(21));
		assertEquals("112th", HandeggRules.ordinal(112));
	}

	@Test
	public void chatLinesSayWhoAndTheScore()
	{
		assertEquals("Egg-cellent! You egged Zezima. Players egged: 1, eggs landed: 1",
			HandeggRules.landedMessage("Zezima", 1, 1, 1));
		assertEquals("Bullseye! You egged Lynx Titan (2nd time). Players egged: 1, eggs landed: 2",
			HandeggRules.landedMessage("Lynx\u00A0Titan", 2, 1, 2));
		assertEquals("Splat! You got egged. That's your first!", HandeggRules.caughtMessage(1));
		assertEquals("Incoming! You got egged. That's 2 times now.", HandeggRules.caughtMessage(2));
	}
}
