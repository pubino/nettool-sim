package network.common;

import java.awt.*;
import java.util.*;

import myutil.*;

public class Undo
{
	public int x, y, modifiers, clickcount, current, effect, oldval;
	public boolean firstclick;

	public Undo(int xx, int yy, int mm, int ccl, int ccu, int ee,
			int oo, boolean ff)
	{
		x = xx; y = yy; modifiers = mm; clickcount = ccl;
		current = ccu; effect = ee; oldval = oo; firstclick = ff;
	}
}
