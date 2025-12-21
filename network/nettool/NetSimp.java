package network.nettool;

import java.awt.*;
import java.awt.event.*;
import network.common.*;

public class NetSimp
{
	public static void main(String[] args) {
		NetFrame nf = new NetFrame();
		nf.C.setVisible(false); nf.B.setVisible(false);
		nf.c.setVisible(false); nf.b.setVisible(false);
		nf.cOk.setVisible(false); nf.bOk.setVisible(false);
		nf.addWindowListener(new WindowAdapter() {
			public void windowClosing(WindowEvent e) {
				System.exit(0);
			}
		});
		nf.setVisible(true);
	}
}
