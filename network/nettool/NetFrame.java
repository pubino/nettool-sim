package network.nettool;

import java.awt.*;
import java.awt.event.*;
import java.applet.*;
import java.awt.image.*;
import java.util.*;

import myutil.*;
import network.common.*;

public class NetFrame extends Frame implements ActionListener, ItemListener
{
	NetCanvas nc;

	Label COUNTER = new Label("Score: 0");
	Label MU  = new Label("-Infinity <= mu <= Infinity");
	Label B   = new Label("Supply at node a: ");
	Label C   = new Label("Cost on arc (a,b): ");
	Label SPACE = new Label(" ");
	TextField SEED = new TextField("",3);
	TextField M    = new TextField("7",3);
	DataField b = new DataField("0",3);
	DataField c = new DataField("0",3);
	Button bOk = new Button("Set Supply");
	Button cOk = new Button("Set Cost");
	Choice effect;
	CheckboxMenuItem cmiFV   = new CheckboxMenuItem("Flow Vars");
	CheckboxMenuItem cmiSV   = new CheckboxMenuItem("Slack Vars");
	CheckboxMenuItem cmiDV   = new CheckboxMenuItem("Dual Vars");
	CheckboxMenuItem cmiC    = new CheckboxMenuItem("Costs");
	CheckboxMenuItem cmiS    = new CheckboxMenuItem("Supplies");
	CheckboxMenuItem cmiARTFV= new CheckboxMenuItem("Artificial Flows");
	CheckboxMenuItem cmiARTSV= new CheckboxMenuItem("Artificial Slacks");
	CheckboxMenuItem cmiARTC = new CheckboxMenuItem("Artificial Costs");
	CheckboxMenuItem cmiARTS = new CheckboxMenuItem("Artificial Supplies");

	Button opt_button;
	Button d_infeas_button;
	Button p_infeas_button;

	Button b1;
	Button b2;
	Button b4;

	Node node;
	Arc arc;

	int seed=0, oseed=1;


	public NetFrame()
	{
		Menu showMenu = makeMenu("Show",
			        new Object[]
			        { cmiC, cmiS, cmiFV, cmiSV, cmiDV, null,
				  cmiARTC, cmiARTS, cmiARTFV, cmiARTSV },
			        this);
		showMenu.setFont(new Font("Helvetica", Font.BOLD, 12));
		MenuBar mb = new MenuBar();
		mb.add(showMenu);
		setMenuBar(mb);

		setLayout(new FlowLayout(FlowLayout.LEFT));
		// setBackground(Color.white);
	        Color white  = new Color(192,192,192);
		setBackground(white);

		nc = new NetCanvas(this);
		// nc.resize(500,300);
		// validate();
		// show();
		nc.addnode(250,150);

		b1 = new Button("Generate Random Problem");
		b2 = new Button("Undo");
		b4 = new Button("Reset");
		effect = new Choice();
		effect.setFont(new Font("Helvetica", Font.BOLD, 12));
		effect.addItem("Build Network");
		effect.addItem("Edit Supplies/Costs");
		effect.addItem("Pivot");

		opt_button = new Button("Optimal");
		d_infeas_button = new Button(" Dual Infeas ");
		p_infeas_button = new Button("Primal Infeas");

		b1.addActionListener(this);
		b2.addActionListener(this);
		b4.addActionListener(this);
		opt_button.addActionListener(this);
		d_infeas_button.addActionListener(this);
		p_infeas_button.addActionListener(this);
		bOk.addActionListener(this);
		cOk.addActionListener(this);
		effect.addItemListener(this);

		cmiFV.addItemListener(this);
		cmiSV.addItemListener(this);
		cmiDV.addItemListener(this);
		cmiC.addItemListener(this);
		cmiS.addItemListener(this);
		cmiARTFV.addItemListener(this);
		cmiARTSV.addItemListener(this);
		cmiARTC.addItemListener(this);
		cmiARTS.addItemListener(this);

		Label pu = new Label("Copyright 1997 Princeton University");

		Color gray  = new Color(153,153,153);
		b1.setBackground(gray);
		b2.setBackground(gray);
		b4.setBackground(gray);
		effect.setBackground(gray);
		M.setBackground(gray);
		SEED.setBackground(gray);

		opt_button.setBackground(gray);
		d_infeas_button.setBackground(gray);
		p_infeas_button.setBackground(gray);
		b.setBackground(gray);
		c.setBackground(gray);
		bOk.setBackground(gray);
		cOk.setBackground(gray);

		Panel p1 = new Panel();
		p1.setLayout(new FlowLayout(FlowLayout.LEFT));
		p1.setFont(new Font("Helvetica", Font.BOLD, 12));
		p1.add(b1);
		p1.add(b2);
		p1.add(b4);
		p1.add(new Label("Nodes:"));
		p1.add(M);
		p1.add(new Label("Seed:"));
		p1.add(SEED);

		Panel p6 = new Panel();
		p6.setLayout(new FlowLayout(FlowLayout.LEFT));
		p6.setFont(new Font("Helvetica", Font.BOLD, 12));
		p6.add(new Label("Mode: "));
		p6.add(effect);

		Panel p5 = new Panel();
		p5.setLayout(new FlowLayout(FlowLayout.LEFT));
		p5.setFont(new Font("Helvetica", Font.BOLD, 12));
		p5.add(B);
		p5.add(b);
		p5.add(bOk);
		p5.add(SPACE);
		p5.add(C);
		p5.add(c);
		p5.add(cOk);

		Panel p4 = new Panel();
		p4.setLayout(new FlowLayout(FlowLayout.LEFT));
		p4.setFont(new Font("Helvetica", Font.BOLD, 12));
		p4.add(MU);

		Panel p2 = new Panel();
		p2.setLayout(new FlowLayout(FlowLayout.LEFT));
		p2.setFont(new Font("Helvetica", Font.BOLD, 12));
		p2.add(opt_button);
		p2.add(p_infeas_button);
		p2.add(d_infeas_button);
		p2.add(COUNTER);

		Panel p3 = new Panel();
		p3.setLayout(new FlowLayout(FlowLayout.LEFT));
		p3.setFont(new Font("Helvetica", Font.BOLD, 12));
		p3.add(pu);

		Panel p23 = new Panel();
		p23.setLayout(new BorderLayout(0,0));
		p23.add("North",p4);
		p23.add("Center",p2);
		p23.add("South",p3);

		Panel p15 = new Panel();
		p15.setLayout(new BorderLayout(0,0));
		p15.add("North",p1);
		p15.add("Center",p6);
		p15.add("South",p5);

                Panel q = new Panel();
                q.setLayout(new BorderLayout(0,0));

                q.add("North", p15);
                q.add("Center", nc);
                q.add("South", p23);

		setTitle("Network Simplex Pivoting Tool");
                setLayout(new BorderLayout(10,10));
                add("West", q);

		// b.disable(); c.disable();
		// bOk.disable(); cOk.disable();

		setSize(550,570);
	}

	private static Menu makeMenu(Object parent, Object[] items,
					Object target)
	{
	    Menu m = null;
	    if (parent instanceof Menu) {
		m = (Menu) parent;
	    } else
	    if (parent instanceof String) {
		m = new Menu((String)parent);
	    } else {
		return null;
	    }

	    for (int i=0; i<items.length; i++) {
		if (items[i] instanceof String) {
		    MenuItem mi = new MenuItem((String)items[i]);
		    m.add(mi);
		} else
		if (items[i] instanceof CheckboxMenuItem) {
		    CheckboxMenuItem cmi = (CheckboxMenuItem) items[i];
		    m.add(cmi);
		} else
		if (items[i] instanceof MenuItem) {
		    MenuItem mi = (MenuItem)items[i];
		    m.add(mi);
		} else
		if (items[i] == null) {
		    m.addSeparator();
		}
	    }
	    return m;
	}

        public void actionPerformed(ActionEvent e)
        {
		if (e.getSource() == b2) {
                        nc.Undo();
                } else
		if (e.getSource() == b4) {
                        nc.reset();
                } else
		if (e.getSource() == b1) {
			if (!SEED.getText().equals("")) {
			  seed = Integer.valueOf(SEED.getText()).intValue();
			  if (seed != oseed) {nc.setSeed(seed); oseed=seed;}
			}
			int m = Integer.valueOf(M.getText()).intValue();
                        nc.genrand(m);
                } else
		if (e.getSource() == opt_button) {
                        nc.ck_opt();
                } else
		if (e.getSource() == d_infeas_button) {
                        nc.ck_d_infeas();
                } else
		if (e.getSource() == p_infeas_button) {
                        nc.ck_p_infeas();
                } else
		if (e.getSource() == bOk) {
			int newsupply = b.fromDataField();
			b.setEnabled(false);
			b.setVisible(false);
			B.setVisible(false);
			bOk.setVisible(false);
			nc.newSupply(node, newsupply);
		} else
		if (e.getSource() == cOk) {
			int newcost = c.fromDataField();
			c.setEnabled(false);
			c.setVisible(false);
			C.setVisible(false);
			cOk.setVisible(false);
			nc.newCost(arc, newcost);
		}
	}
	public void itemStateChanged(ItemEvent evt) {
		if (evt.getSource() instanceof Choice) {
		    Choice source = (Choice) evt.getSource();
		    if (source == effect) {
		      String eff = effect.getSelectedItem();
		      if (!eff.equals("Edit Supplies/Costs")) {
				b.setEnabled(false); c.setEnabled(false);
				b.setVisible(false); c.setVisible(false);
				B.setVisible(false); C.setVisible(false);
				bOk.setVisible(false); cOk.setVisible(false);
		      }

		      if (eff.equals("Build Network")) {
				nc.setEffect(nc.BUILD);
				cmiFV.   setState(false);
				cmiSV.   setState(false);
				cmiDV.   setState(false);
				cmiC.    setState(false);
				cmiS.    setState(false);
				cmiARTFV.setState(false);
				cmiARTSV.setState(false);
				cmiARTC. setState(false);
				cmiARTS. setState(false);
				nc.setShowFlows       (false);
				nc.setShowSlacks      (false);
				nc.setShowDuals       (false);
				nc.setShowCosts       (false);
				nc.setShowSupplies    (false);
				nc.setShowArtFlows    (false);
				nc.setShowArtSlacks   (false);
				nc.setShowArtCosts    (false);
				nc.setShowArtSupplies (false);
		      } else if (eff.equals("Edit Supplies/Costs")) {
				nc.setEffect(nc.EDIT);
				cmiFV.   setState(false);
				cmiSV.   setState(false);
				cmiDV.   setState(false);
				cmiC.    setState(true);
				cmiS.    setState(true);
				cmiARTFV.setState(false);
				cmiARTSV.setState(false);
				cmiARTC. setState(false);
				cmiARTS. setState(false);
				nc.setShowFlows       (false);
				nc.setShowSlacks      (false);
				nc.setShowDuals       (false);
				nc.setShowCosts       (true);
				nc.setShowSupplies    (true);
				nc.setShowArtFlows    (false);
				nc.setShowArtSlacks   (false);
				nc.setShowArtCosts    (false);
				nc.setShowArtSupplies (false);
		      } else if (eff.equals("Pivot")) {
				nc.setEffect(nc.PIVOT);
				cmiFV.   setState(true);
				cmiSV.   setState(true);
				cmiDV.   setState(false);
				cmiC.    setState(false);
				cmiS.    setState(false);
				cmiARTFV.setState(false);
				cmiARTSV.setState(false);
				cmiARTC. setState(false);
				cmiARTS. setState(false);
				nc.setShowFlows       (true);
				nc.setShowSlacks      (true);
				nc.setShowDuals       (false);
				nc.setShowCosts       (false);
				nc.setShowSupplies    (false);
				nc.setShowArtFlows    (false);
				nc.setShowArtSlacks   (false);
				nc.setShowArtCosts    (false);
				nc.setShowArtSupplies (false);
		      }
			nc.repaint();
		    }
                } else
		if (evt.getSource() instanceof CheckboxMenuItem) {
		    CheckboxMenuItem c = (CheckboxMenuItem) evt.getSource();
System.out.println("c = "+c.getLabel());
/*
				cmiFV.   setState(false);
				cmiSV.   setState(false);
				cmiDV.   setState(false);
				cmiC.    setState(false);
				cmiS.    setState(false);
				cmiARTFV.setState(false);
				cmiARTSV.setState(false);
				cmiARTC. setState(false);
				cmiARTS. setState(false);
				nc.setShowFlows       (false);
				nc.setShowSlacks      (false);
				nc.setShowDuals       (false);
				nc.setShowCosts       (false);
				nc.setShowSupplies    (false);
				nc.setShowArtFlows    (false);
				nc.setShowArtSlacks   (false);
				nc.setShowArtCosts    (false);
				nc.setShowArtSupplies (false);
				*/
		    if (c.getLabel().equals("Flow Vars")) {
			nc.setShowFlows(c.getState());
		    } else
		    if (c.getLabel().equals("Slack Vars")) {
			nc.setShowSlacks(c.getState());
		    } else
		    if (c.getLabel().equals("Dual Vars")) {
			nc.setShowDuals(c.getState());
		    } else
		    if (c.getLabel().equals("Costs")) {
			nc.setShowCosts(c.getState());
		    } else
		    if (c.getLabel().equals("Supplies")) {
			nc.setShowSupplies(c.getState());
		    } else
		    if (c.getLabel().equals("Artificial Flows")) {
			nc.setShowArtFlows(c.getState());
		    } else
		    if (c.getLabel().equals("Artificial Slacks")) {
			nc.setShowArtSlacks(c.getState());
		    } else
		    if (c.getLabel().equals("Artificial Costs")) {
			nc.setShowArtCosts(c.getState());
		    } else
		    if (c.getLabel().equals("Artificial Supplies")) {
			nc.setShowArtSupplies(c.getState());
		    }
		    nc.repaint();
		}
        }

	public void editArc(Arc a)
	{
		c.setEnabled(true);
		c.setVisible(true);
		C.setVisible(true);
		cOk.setVisible(true);

		arc = a;
		C.setText(
			"Cost on arc ("+ arc.tail.name +","+ arc.head.name+"): "
			);
	}

	public void editNode(Node n)
	{
		b.setEnabled(true);
		b.setVisible(true);
		B.setVisible(true);
		bOk.setVisible(true);

		node = n;
		B.setText(
			"Supply at node "+ node.name +": "
			);
	}

        public void setCounter(int counter)
        {
                COUNTER.setText( "Score: "+counter );
        }

        public void setMu(double mulo, double muhi)
        {
                Color gray = new Color(153,153,153);
                Color yellow = new Color(255,255,0);
                if (mulo > muhi) {
                        MU.setBackground(yellow);
                } else {
                        MU.setBackground(gray);
                }
                String mulostr = new Format(9,4).form(mulo);
                String muhistr = new Format(9,4).form(muhi);
                MU.setText( mulostr+" <= mu <= "+muhistr );
        }
}
