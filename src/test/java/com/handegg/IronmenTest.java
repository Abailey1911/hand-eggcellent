package com.handegg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class IronmenTest
{
	private final Ironmen irons = new Ironmen();

	@Test
	public void refusalsNameThePlayer()
	{
		// The first three are how the game words it.
		assertEquals("Zezima", Ironmen.refusedBy("Zezima is an Ironman. He stands alone."));
		assertEquals("Big\u00A0Bob", Ironmen.refusedBy("Big\u00A0Bob is an Ironman. She stands alone."));
		assertEquals("Bob", Ironmen.refusedBy("Bob is an Ironman. He stands with his group."));
		assertEquals("Bob", Ironmen.refusedBy("Bob is a Hardcore Ironman. They stand alone."));
		assertNull(Ironmen.refusedBy("You are an Iron Man. You stand alone."));
		assertNull(Ironmen.refusedBy("Nothing interesting happens."));
	}

	@Test
	public void helmetsInChat()
	{
		assertTrue(Ironmen.hasHelmet("<img=2>Bob"));
		assertTrue("moderator and ironman", Ironmen.hasHelmet("<img=0><img=10>Bob"));
		assertTrue(Ironmen.hasHelmet("<img=41>Bob"));
		assertFalse(Ironmen.hasHelmet("<img=0>Bob"));
		assertFalse("not icon 2", Ironmen.hasHelmet("<img=22>Bob"));
		assertFalse(Ironmen.hasHelmet("Bob"));
	}

	@Test
	public void learnsForgetsAndSaves()
	{
		assertTrue(irons.learn("Big\u00A0Bob", true));
		assertFalse("already known", irons.learn("big bob", true));
		irons.learn("Bob", true);
		assertTrue("no longer an ironman", irons.learn("bob", false));
		assertFalse(irons.contains("Bob"));
		assertFalse(irons.contains(null));

		Ironmen back = new Ironmen();
		back.load(irons.save());
		assertTrue(back.contains("big Bob"));
		back.load("");
		assertEquals("", back.save());
	}

	@Test
	public void theOldestMakeRoom()
	{
		for (int i = 0; i <= Ironmen.MAX; i++)
		{
			irons.learn("p" + i, true);
		}
		assertFalse(irons.contains("p0"));
		assertTrue(irons.contains("p1"));
		assertTrue(irons.contains("p" + Ironmen.MAX));
	}
}
