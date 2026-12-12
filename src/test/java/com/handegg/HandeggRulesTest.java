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
}
