package network.common;

import java.awt.*;
import java.awt.event.*;

public class DataField extends TextField implements FocusListener
{
        public int x;

        public DataField(String label, int width)
        {
                super(label, width);
                x = Integer.valueOf(label).intValue();
		this.addFocusListener(this);
        }

        public int toDataField(int t)
        {
                x = t;

                setText( ""+t );

                return t;
        }

        public int fromDataField()
        {
                return x;
        }

        public void focusLost(FocusEvent e)
        {
		int i, n;
		double num, den;
		String s = new String(getText());

		x = Integer.valueOf(s).intValue();

		/*
		String text = "Rehighlight";
		Event evt = new Event(this, Event.ACTION_EVENT, (Object)text);
		deliverEvent(evt);
		*/
        }

        public void focusGained(FocusEvent e)
        {
		selectAll();
        }
}
