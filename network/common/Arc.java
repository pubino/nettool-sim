package network.common;

import java.awt.*;
import java.util.*;

import myutil.*;

public class Arc
{
	public int cost;
	public int costbar;
	public Node tail;
	public Node head;
	public boolean treeflag;
	public int x;
	public int xbar;

	public Arc(Node tailnode, Node headnode)
	{
		tail = tailnode;
		head = headnode;
		head.arcs[head.deg] = this;
		head.deg++;
		tail.arcs[tail.deg] = this;
		tail.deg++;
		xbar = 1;
	}
}
