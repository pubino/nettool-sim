package network.common;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.lang.reflect.*;

import myutil.*;

public class Node
{
	public int xcoord,ycoord;
	public int supply;
	public int supplybar;
	public int deg;
	public Arc arcs[];
	public Arc parent;
	public int nchild;
	public Arc child[];
	public int y;
	public int ybar;
	public String name;
	public int tag;

	public Node(String label, int x, int y)
	{
		name = new String(label);
		xcoord = x;
		ycoord = y;

		arcs  = new Arc[10];
		child = new Arc[10];
	}

	public String toString()
	{
		Class cl = getClass();
		String r = cl.getName() + "[";
		Class sc = cl.getSuperclass();

		if (!sc.equals(Object.class)) r += sc + ",";
		Field[] fields = cl.getDeclaredFields();
		for (int i=0; i<fields.length; i++) {
			Field f = fields[i];
			r += f.getName() + "=";
			try {
				r += f.get(this);
			} catch (IllegalAccessException e)
			{
				r += "???";
			}
			if (i < fields.length - 1) {
				r += ",";
			} else {
				r += "]";
			}
		}
		return r;
	}
}
