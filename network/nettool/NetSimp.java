package network.nettool;

import java.awt.*;
import java.awt.event.*;
import java.applet.*;
import java.awt.image.*;
import java.util.*;
import java.net.*;

import myutil.*;
import network.common.*;

public class NetSimp extends Applet implements ActionListener
{
        Button goButton;
	AudioClip bark;
	AudioClip meg;
	NetFrame nf;

	public static void main(String[] args) {
		new AppletFrame(new NetSimp(), 120, 100);
	}

	public void init()
	{
		setLayout(new FlowLayout(FlowLayout.LEFT));
		setFont(new Font("Courier",Font.BOLD,12));
		Color gray = new Color(153,153,153);
		setBackground(Color.gray);
		add(goButton = new Button("Go Networking"));

		goButton.addActionListener(this);

		// Audio clips are not available in standalone mode
		bark = null;
		meg  = null;
	}

	public void actionPerformed(ActionEvent e)
	{
		if (e.getSource() == goButton) {
			nf = new NetFrame();
			nf.nc.putsound(bark,meg);
			nf.show();
			nf.C.setVisible(false); nf.B.setVisible(false);
			nf.c.setVisible(false); nf.b.setVisible(false);
			nf.cOk.setVisible(false); nf.bOk.setVisible(false);
		}
	}
}
