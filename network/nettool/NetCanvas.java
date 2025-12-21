package network.nettool;

import java.awt.*;
import java.awt.event.*;
import java.applet.*;
import java.awt.image.*;
import java.util.*;
import java.lang.String;

import myutil.*;
import network.common.*;

public class NetCanvas
	extends Canvas
	implements MouseListener, MouseMotionListener
{
	boolean fraction = false;
	NetFrame nf;
	int counter;
	int effect = BUILD;
	boolean showFlows = false;
	boolean showSlacks = false;
	boolean showDuals = false;
	boolean showCosts = false;
	boolean showSupplies = false;
	boolean showArtFlows = false;
	boolean showArtSlacks = false;
	boolean showArtCosts = false;
	boolean showArtSupplies = false;
	Arc entering, leaving;
	Node editnode;
	Arc editarc;
	Random r = new Random();
	int curtag = 0;

	public NetCanvas(NetFrame nnff)
	{
		nf = nnff;

		counter = 0;
		nf.setCounter(counter);

		setFont(new Font("Helvetica",Font.BOLD,12));

		setSize(530,300);
		//validate();
		//show();

		addMouseListener(this);
		addMouseMotionListener(this);
	}

	public void ck_opt()
	{
		boolean optflag = true;

		for (int j=0; j<n; j++) {
			if (arcs[j].x < 0) {
				optflag = false;
				break;
			}
		}

		if (optflag == true) {
			if (meg != null) meg.play();
		} else {
			counter++;
			nf.setCounter(counter);
			if (bark != null) bark.play();
			try {
				nf.opt_button.setBackground(pink);
				Thread.sleep(1000);
				nf.opt_button.setBackground(gray);
			} catch(InterruptedException ie){}
		}
	}

	public void ck_d_infeas()
	{
	    boolean d_infeas = false;

	    for (int j=0; j<n; j++) {
		if (!arcs[j].treeflag && arcs[j].x < 0) {
		    d_infeas = true;

		    findCycle(arcs[j].head, arcs[j].tail);
		    curtag++;
		    arcs[j].head.tag = curtag;
		    for (int k=0; cycle[k]!=null; k++) {
			if (cycle[k].head.tag == curtag) {
			    d_infeas = false;
			    break;
			}
			cycle[k].head.tag = curtag;
		    }

		    if (d_infeas == true) break;
		}
	    }

	    if (d_infeas == true) {
		if (meg != null) meg.play();
	    } else {
		counter++;
		nf.setCounter(counter);
		if (bark != null) bark.play();
		try {
		    nf.d_infeas_button.setBackground(pink);
		    Thread.sleep(1000);
		    nf.d_infeas_button.setBackground(gray);
		} catch(InterruptedException ie){};
	    }
	}

	void findCycle(Node headnode, Node tailnode)
	{
	    int j, k, cnt, smallcnt, headcnt, tailcnt;
	    Node node;
	    Arc arck;
	    Arc[] headlist = cycle;
	    Arc[] taillist = new Arc[m];

	    node = headnode;
	    k = 0;
	    while (node.parent != null) {
		arck = node.parent;
		headlist[k] = arck;
		node = otherNode(arck, node);
		k++;
	    }
	    headcnt = k;

	    node = tailnode;
	    k = 0;
	    while (node.parent != null) {
		arck = node.parent;
		taillist[k] = arck;
		node = otherNode(arck, node);
		k++;
	    }
	    tailcnt = k;

	    smallcnt = headcnt < tailcnt ? headcnt : tailcnt;
	    for (k=1; k<=smallcnt; k++) {
		if (headlist[headcnt-k] != taillist[tailcnt-k]) break;
	    }
	    headcnt = headcnt-k+1;
	    tailcnt = tailcnt-k+1;

	    for (j=0; j<tailcnt; j++) {
		headlist[headcnt+j] = taillist[tailcnt-1-j];
	    }
	    cnt = headcnt + tailcnt;
	    headlist[cnt] = null;
	}

	Node otherNode(Arc arc, Node node)
	{
	    return arc.head == node ? arc.tail : arc.head;
	}

	public void ck_p_infeas()
	{
	    boolean p_infeas = false;

	    for (int j=0; j<n; j++) {
		if (arcs[j].treeflag && arcs[j].x < 0) {
		    p_infeas = true;

		    curtag++;
		    arcs[j].treeflag = false;
		    bumpRootTags(nodes[0]);
		    arcs[j].treeflag = true;

		    if (arcs[j].head.tag == curtag) {
		        for (int jj=0; jj<n; jj++) {
			    if (arcs[jj].head.tag != curtag &&
			        arcs[jj].tail.tag == curtag ) {
				p_infeas = false;
				break;
			    }
		        }
		    } else {
		        for (int jj=0; jj<n; jj++) {
			    if (arcs[jj].head.tag == curtag &&
			        arcs[jj].tail.tag != curtag ) {
				p_infeas = false;
				break;
			    }
		        }
		    }
		    if (p_infeas == true) break;
		}
	    }

	    if (p_infeas == true) {
		if (meg != null) meg.play();
	    } else {
		counter++;
		nf.setCounter(counter);
		if (bark != null) bark.play();
		try {
		    nf.p_infeas_button.setBackground(pink);
		    Thread.sleep(1000);
		    nf.p_infeas_button.setBackground(gray);
		} catch(InterruptedException ie){};
	    }
	}

	void bumpRootTags(Node node)
	{
		Arc arc;
		Node childnode;
		node.tag = curtag;
		for (int k=0; k<node.nchild; k++) {
			arc = node.child[k];
			if (arc.treeflag == true) {
				childnode = otherNode(arc, node);
				bumpRootTags(childnode);
			}
		}
	}

	public void genrand(int M)
	{
		if (effect == BUILD) {
			genRandTopology(M);
		} else
		if (effect == EDIT) {
			genRandData();
		} else
		if (effect == PIVOT) {
			genRandTopology(M);
			genRandData();
		}
	}

	public void genRandTopology(int M)
	{
		int i, i0;
		int x,y,x0,y0;
		double rad, theta;

		int w = this.getSize().width;
		int h = this.getSize().height;

		reset();

		rad = (w+h)/8.0;

		for (i=1; i<M; i++) {
			i0 = (int) (i*r.nextDouble());

			x0 = nodes[i0].xcoord;
			y0 = nodes[i0].ycoord;
			theta = 2*Math.PI*r.nextDouble();
			x = (int) (x0 + rad*Math.cos(theta));
			y = (int) (y0 + rad*Math.sin(theta));

			if (x<0.1*w || x>=0.9*w || y<0.1*h || y >= 0.9*h) {
				i--;
				continue;
			}
			boolean addit=true;
			for (int ii=0; ii<m; ii++) {
			    double x1, y1, dist;
			    x1 = nodes[ii].xcoord;
			    y1 = nodes[ii].ycoord;
			    dist = Math.sqrt((x1-x)*(x1-x)+(y1-y)*(y1-y));
			    if (dist < rad/2) {addit=false; break;}
			}
			addit = addit && planar(x0,y0,x,y)
				      && !grazing(x0,y0,x,y);
			if (!addit) {i--; continue;}

			addnode(x,y);
			if (r.nextDouble() < 0.5) {
				addarc(nodes[i0],nodes[i ]);
			} else {
				addarc(nodes[i ],nodes[i0]);
			}
			arcs[n-1].treeflag = true;
			nodes[i0].child[nodes[i0].nchild] = arcs[n-1];
			nodes[i0].nchild++;
			nodes[i ].parent = arcs[n-1];
		}

		for (i0=0; i0<m; i0++) {
		    for (i=i0+1; i<m; i++) {
			x0 = nodes[i0].xcoord;
			y0 = nodes[i0].ycoord;
			x  = nodes[i ].xcoord;
			y  = nodes[i ].ycoord;
			double dist = Math.sqrt((x0-x)*(x0-x)+(y0-y)*(y0-y));
			boolean addit = planar(x0,y0,x,y)
				     && !grazing(x0,y0,x,y)
				     // && r.nextDouble() < 0.6
				     ;
			if (addit) {
			    if (r.nextDouble() < 0.5) {
				addarc(nodes[i0],nodes[i ]);
			    } else {
				addarc(nodes[i ],nodes[i0]);
			    }
			    arcs[n-1].treeflag = false;
			}
		    }
		}

		listlen = 0;
		for (i=0; i<100; i++) doList[i] = null;

		firstclick = true;
		arrowCursor();
	}

	public void genRandData()
	{
		int i, ii, j;
		int k, kk, kkk, kmax=(int)(10*r.nextDouble())+3;
		Node nodei=null, nodeii=null;
		Arc arc=null;

		resetData();

		if (r.nextDouble() < 0.7) {
		    for (k=0; k<kmax; k++) {
		      i = (int) (m*r.nextDouble());
		      nodei = nodes[i];
		      nodeii = nodei;

		      for (kk=0; kk<5; kk++) {
			for (kkk=0; kkk<5; kkk++) {
			    j = (int) (nodei.deg*r.nextDouble());
			    arc = nodei.arcs[j];
			    if (arc.head == nodei) break;
			}
			if (kkk == 5) break; // didn't find an outflowing arc
		        nodei = arc.tail;
		      }

		      for (kk=0; kk<5; kk++) {
			for (kkk=0; kkk<5; kkk++) {
			    j = (int) (nodeii.deg*r.nextDouble());
			    arc = nodeii.arcs[j];
			    if (arc.tail == nodeii) break;
			}
			if (kkk == 5) break; // didn't find an outflowing arc
		        nodeii = arc.head;
		      }
		      if (nodei != nodeii) {
			int supply = (int) (9*r.nextDouble())+1;
			nodei.supply  += supply;
			nodeii.supply -= supply;
		      }
		    }

		    for (i=0; i<m; i++) {
			// use dual vars to store some ``node potentials''
			nodes[i].y = (int) (10*r.nextDouble());
		    }
		    for (j=0; j<n; j++) {
			    arcs[j].cost = (int) (11*r.nextDouble());
			    arcs[j].cost += arcs[j].head.y - arcs[j].tail.y;
		    }
		} else {
		    nodes[0].supply = 0;
		    for (i=1; i<m-1; i++) {
		        if (r.nextDouble() < 0.2) {
			    nodes[i].supply = (int) (9*r.nextDouble())-4;
			    nodes[0].supply -= nodes[i].supply;
		        }
		    }
		    nodes[i].supply = 2*((int) (6*r.nextDouble()))-5;
		    nodes[0].supply -= nodes[i].supply;

		    for (j=0; j<n; j++) {
			    arcs[j].cost = (int) (11*r.nextDouble())-3;
		    }
		}

		init_tree_vars( nodes[0] );
		init_nontree_vars();
		init_tree_vars( nodes[0] );

		listlen = 0;
		for (i=0; i<100; i++) doList[i] = null;

		firstclick = true;
		arrowCursor();
	}

	void arrowCursor()
	{
		// setCursor(Cursor.predefined[Cursor.DEFAULT_CURSOR]);
		nf.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
	}

	void crosshairCursor()
	{
		// setCursor(Cursor.predefined[Cursor.CROSSHAIR_CURSOR]);
		nf.setCursor(new Cursor(Cursor.CROSSHAIR_CURSOR));
	}

	boolean planar(int x0, int y0, int x1, int y1)
	{
		boolean planar = true;

		for (int j=0; j<n; j++) {
		    double a11, a12, a21, a22, b1, b2, s, t, det;
		    a11 = arcs[j].tail.ycoord - arcs[j].head.ycoord;
		    a12 = arcs[j].head.xcoord - arcs[j].tail.xcoord;
		    a21 = y0 - y1;
		    a22 = x1 - x0;
		    b1  = x1 - arcs[j].head.xcoord;
		    b2  = y1 - arcs[j].head.ycoord;
		    det = a11*a22 - a21*a12;
		    if (Math.abs(det) < 1.0e-6) { planar=false; break; }
		    s   = (a11*b1 + a12*b2)/det;
		    t   = (a21*b1 + a22*b2)/det;
		    if (EPS<s && s<1-EPS && EPS<t && t<1-EPS) {
			planar = false;
			break;
		    }
		}

		return planar;
	}

	boolean grazing(int x0, int y0, int x1, int y1)
	{
		boolean grazing = false;

		for (int i=0; i<m; i++) {
		    double ax, ay, bx, by, lena, lenb;
		    ax = x0 - nodes[i].xcoord;
		    ay = y0 - nodes[i].ycoord;
		    bx = x1 - nodes[i].xcoord;
		    by = y1 - nodes[i].ycoord;
		    lena = Math.sqrt(ax*ax+ay*ay);
		    lenb = Math.sqrt(bx*bx+by*by);
		    if (lena < EPS || lenb < EPS) { continue; }

		    double angle = (ax*bx + ay*by)/(lena*lenb);
		    if (angle < -0.8) { grazing = true; break; }
		}

		return grazing;
	}

	public void reset()
	{
		int i,j;

		resetData();

		if (effect == BUILD || effect == PIVOT) {
		    for (i=0; i<m; i++) {
			nodes[i].deg = 0;
			nodes[i].parent = null;
			nodes[i].nchild = 0;
		    }
		    for (j=0; j<n; j++) {
			arcs[j].treeflag = false;
		    }
		    m = 1;
		    n = 0;
		}
		firstclick = true;
		arrowCursor();
		repaint();
	}

	public void resetData()
	{
		int i,j;

		counter = 0;
		nf.setCounter(counter);

		for (i=0; i<m; i++) {
			nodes[i].supply = 0;
			nodes[i].supplybar = 0;
			nodes[i].y = 0;
			nodes[i].ybar = 0;
			nodes[i].tag = 0;
		}
		for (j=0; j<n; j++) {
			arcs[j].cost = 0;
			arcs[j].costbar = 0;
			arcs[j].x = 0;
			arcs[j].xbar = 1;
		}
		repaint();

		listlen = 0;
		for (i=0; i<100; i++) doList[i] = null;
	}

	AudioClip bark, meg;
	public void putsound(AudioClip ac1, AudioClip ac2)
	{
		bark = ac1;
		meg  = ac2;
	}

	public void Undo()
	{
		if (listlen == 0) {showlist(); return;}
		if (listlen > 0) { listlen--; }

		int     x          = doList[listlen].x;
		int     y          = doList[listlen].y;
		int     modifiers  = doList[listlen].modifiers;
		int     clickcount = doList[listlen].clickcount;
		int     current    = doList[listlen].current;
		int     effect     = doList[listlen].effect;
		int     oldval     = doList[listlen].oldval;
		boolean firstclick = doList[listlen].firstclick;

		if (!firstclick) {showlist(); return;}

		if (effect == BUILD) {
		    if (current < 0) {
			crosshairCursor();
			curhead = m-1;
			deletenode = true;
		    } else
		    if (current >= 0 && current < m) {
			crosshairCursor();
			curhead = current;
			deletenode = false;
		    }

		    if (listlen == 0) {showlist(); return;}
		    if (listlen > 0) { listlen--; }

		    x          = doList[listlen].x;
		    y          = doList[listlen].y;
		    modifiers  = doList[listlen].modifiers;
		    clickcount = doList[listlen].clickcount;
		    current    = doList[listlen].current;
		    effect     = doList[listlen].effect;
		    oldval     = doList[listlen].oldval;
		    firstclick = doList[listlen].firstclick;

		    if (current >= 0 && current < m && !firstclick) {
			if (deletenode) {
			    nodes[curhead].parent = null;
			    nodes[current].nchild--;
			    nodes[current].child[nodes[current].nchild] = null;
			}
			arcs[n-1].treeflag = false;
			delarc();
			if (deletenode) delnode();
			arrowCursor();
		    } else {
			if (listlen < 499) { listlen++; } else { listlen = 0; }
		    }
		} else
		if (effect == EDIT) {
		    if (current >= 0 && current < m) {
			newSupply(nodes[current], oldval);
		    } else
		    if (current >= m) {
			newCost(arcs[current-m], oldval);
		    }
		} else
		if (effect == PIVOT) {
		    int j = current-m;
		    if (j >= 0) {
			crosshairCursor();
			if (arcs[j].treeflag == true) {
				leaving = arcs[j];
			} else {
				entering = arcs[j];
			}
			repaint();
		    }

		    if (listlen == 0) {showlist(); return;}
		    if (listlen > 0) { listlen--; }

		    x          = doList[listlen].x;
		    y          = doList[listlen].y;
		    modifiers  = doList[listlen].modifiers;
		    clickcount = doList[listlen].clickcount;
		    current    = doList[listlen].current;
		    effect     = doList[listlen].effect;
		    oldval     = doList[listlen].oldval;
		    firstclick = doList[listlen].firstclick;

		    j = current-m;
		    if (j >= 0 && !firstclick) {
			arrowCursor();
			counter++;
			nf.setCounter(counter);
			if (arcs[j].treeflag == true) {
				leaving = arcs[j];
			} else {
				entering = arcs[j];
			}
			leaving.treeflag  = false;
			entering.treeflag = true;
			adjust_tree();
			calc_tree_vars( nodes[0] );
			calc_nontree_vars();
			calc_tree_vars( nodes[0] );
			leaving  = null;
			entering = null;
			repaint();
		    } else {
			if (listlen < 499) { listlen++; } else { listlen = 0; }
		    }
		}
		showlist();
	}

        public void showlist()
        {
	    /*
            for (int i=0; i<listlen; i++) {
                int j = doList[i].current - m;
                System.out.print(i+": "+j);
                if (j >= 0) {
                    boolean fc = doList[i].firstclick;
                    System.out.print("  "+arcs[j].tail.name);
                    System.out.print(", "+arcs[j].head.name);
                    System.out.print(", fc = "+fc);
                }
                System.out.println();
            }
            System.out.println();
	    */
        }

	void newCost(Arc arc, int newcost)
	{
		int delta = newcost - arc.cost;
		arc.cost = newcost;
		init_tree_vars( nodes[0] );
		init_nontree_vars();
		init_tree_vars( nodes[0] );
		editarc = null;
		repaint();
	}

	void newSupply(Node node, int newsupply)
	{
		int delta = newsupply - node.supply;
		node.supply = newsupply;
		nodes[0].supply -= delta;
		init_tree_vars( nodes[0] );
		init_nontree_vars();
		init_tree_vars( nodes[0] );
		editnode = null;
		repaint();
	}

	void init_tree_vars(Node node)
	{
		int k, totsupply, netflowbar;
		Node childnode;
		Arc childarc;

		totsupply = node.supply;
		netflowbar = 0;

		for (k=0; k<node.nchild; k++) {
			childarc = node.child[k];
			if (childarc.tail != node) {
				childnode = childarc.tail;
				childnode.y = node.y - childarc.cost;
				init_tree_vars( childnode );
				totsupply += childarc.x;
				netflowbar += childarc.xbar;
			} else {
				childnode = childarc.head;
				childnode.y = node.y + childarc.cost;
				init_tree_vars( childnode );
				totsupply -= childarc.x;
				netflowbar -= childarc.xbar;
			}
		}

		if (node.parent != null) {
			if (node.parent.head != node) {
			    node.parent.x =  totsupply;
			    node.supplybar = -netflowbar + node.parent.xbar;
			} else {
			    node.parent.x = -totsupply;
			    node.supplybar = -netflowbar - node.parent.xbar;
			}
		} else {
			node.supplybar = -netflowbar;
			if (totsupply != 0) {
			    // System.err.println("net supply = "+totsupply);
			}
		}
	}

	void calc_tree_vars(Node node)
	{
		int k, totsupply, totsupplybar;
		Node childnode;
		Arc childarc;

		totsupply = node.supply;
		totsupplybar = node.supplybar;

		for (k=0; k<node.nchild; k++) {
			childarc = node.child[k];
			if (childarc.tail != node) {
				childnode = childarc.tail;
				childnode.y = node.y - childarc.cost;
				childnode.ybar = node.ybar - childarc.costbar;
				calc_tree_vars( childnode );
				totsupply += childarc.x;
				totsupplybar += childarc.xbar;
			} else {
				childnode = childarc.head;
				childnode.y = node.y + childarc.cost;
				childnode.ybar = node.ybar + childarc.costbar;
				calc_tree_vars( childnode );
				totsupply -= childarc.x;
				totsupplybar -= childarc.xbar;
			}
		}

		if (node.parent != null) {
			if (node.parent.head != node) {
			    node.parent.x =  totsupply;
			    node.parent.xbar = totsupplybar;
			} else {
			    node.parent.x = -totsupply;
			    node.parent.xbar = -totsupplybar;
			}
		} else {
			if (totsupply != 0) {
			 // System.err.println("net supply = "+totsupply);
			}
			if (totsupplybar != 0) {
			 // System.err.println("net supplybar = "+totsupplybar);
			}
		}
	}

	void init_nontree_vars()
	{
		int k;
		Arc arck;

		for (k=0; k<n; k++) {
		    arck = arcs[k];
		    if (arck.treeflag == false) {
			arck.x = arck.tail.y + arck.cost - arck.head.y;
			arck.costbar = arck.xbar - arck.tail.ybar
						 + arck.head.ybar;
		    }
		}
	}

	void calc_nontree_vars()
	{
		int k;
		Arc arck;

		for (k=0; k<n; k++) {
		    arck = arcs[k];
		    if (arck.treeflag == false) {
			arck.x = arck.tail.y + arck.cost - arck.head.y;
			arck.xbar = arck.tail.ybar + arck.costbar
						   - arck.head.ybar;
		    }
		}
	}

	void setSeed(int seed)
	{
		r.setSeed(seed);
	}

	void setEffect(int e)
	{
		effect = e;
		firstclick = true;
		arrowCursor();
		leaving = null;
		entering = null;
		editnode = null;
		editarc  = null;
	}

	void setShowFlows(boolean f)
	{
		showFlows = f;
		firstclick = true;
		arrowCursor();
	}

	void setShowSlacks(boolean f)
	{
		showSlacks = f;
		firstclick = true;
		arrowCursor();
	}

	void setShowDuals(boolean f)
	{
		showDuals = f;
		firstclick = true;
		arrowCursor();
	}

	void setShowCosts(boolean f)
	{
		showCosts = f;
		firstclick = true;
		arrowCursor();
	}

	void setShowSupplies(boolean f)
	{
		showSupplies = f;
		firstclick = true;
		arrowCursor();
	}

	void setShowArtFlows(boolean f)
	{
		showArtFlows = f;
		firstclick = true;
		arrowCursor();
	}

	void setShowArtSlacks(boolean f)
	{
		showArtSlacks = f;
		firstclick = true;
		arrowCursor();
	}

	void setShowArtCosts(boolean f)
	{
		showArtCosts = f;
		firstclick = true;
		arrowCursor();
	}

	void setShowArtSupplies(boolean f)
	{
		showArtSupplies = f;
		firstclick = true;
		arrowCursor();
	}

	public void update(Graphics g)
	{
		paint(g);
	}

	public void paint (Graphics g)
	{
		int i, j;
		int tx, ty, hx, hy;
		int ax, ay, dx, dy;
		double len;
		String str;

                int width = this.getSize().width;
                int height = this.getSize().height;

		if (width > bufferwidth || height > bufferheight) {
			bufferwidth  = width;
			bufferheight = height;

			bufferedImage = createImage(width, height);
			bg = bufferedImage.getGraphics();
			bg.setFont(new Font("Helvetica",Font.BOLD,12));
		}

		bg.setColor(ltgray);
                bg.fillRect(0,0,width,height);

		double mulo=-10000, muhi=10000;
		for (j=0; j<n; j++) {
			if (arcs[j].xbar < 0) {
				if (muhi*arcs[j].xbar < -arcs[j].x) {
					muhi = -arcs[j].x/(double)arcs[j].xbar;
				}
			} else
			if (arcs[j].xbar > 0) {
				if (mulo*arcs[j].xbar < -arcs[j].x) {
					mulo = -arcs[j].x/(double)arcs[j].xbar;
				}
			} else {
				if (0 < -arcs[j].x) {
					muhi = 10000;
					mulo = 10000;
				}
			}
		}
		nf.setMu(mulo,muhi);

		for (j=0; j<n; j++) {
			tx = arcs[j].tail.xcoord;
			ty = arcs[j].tail.ycoord;
			hx = arcs[j].head.xcoord;
			hy = arcs[j].head.ycoord;
			dx = hx-tx;
			dy = hy-ty;
			len = Math.sqrt(dx*dx + dy*dy);
			dx = (int)(RADIUS*dx/len);
			dy = (int)(RADIUS*dy/len);
			tx += dx;
			ty += dy;
			hx -= dx;
			hy -= dy;

			ax = (int)(0.7*hx + 0.3*tx);
			ay = (int)(0.7*hy + 0.3*ty);

			if (arcs[j].treeflag == true) {
				bg.setColor(red);
			} else {
				bg.setColor(gray);
			}
			if (arcs[j] == entering || arcs[j] == leaving) {
				bg.setColor(pink);
			}
			if (arcs[j] == editarc) {
				bg.setColor(pink);
			}
			Polygon fp = new Polygon();
			fp.addPoint(ax+dx,ay+dy);
			dx /= 2;
			dy /= 2;
			fp.addPoint(ax-dy,ay+dx);
			fp.addPoint(ax+dy,ay-dx);
			bg.fillPolygon(fp);

			bg.drawLine(tx, ty, hx, hy);
		}

		for (j=0; j<n; j++) {
			tx = arcs[j].tail.xcoord;
			ty = arcs[j].tail.ycoord;
			hx = arcs[j].head.xcoord;
			hy = arcs[j].head.ycoord;
			dx = hx-tx;
			dy = hy-ty;
			len = Math.sqrt(dx*dx + dy*dy);
			dx = (int)(RADIUS*dx/len);
			dy = (int)(RADIUS*dy/len);
			tx += dx;
			ty += dy;
			hx -= dx;
			hy -= dy;

			ax = (hx + tx)/2;
			ay = (hy + ty)/2;

			str = "";
			if (arcs[j].treeflag && showFlows ||
			   !arcs[j].treeflag && showSlacks ) {
			    str += arcs[j].x;
			}
			if (arcs[j].treeflag && showFlows && showArtFlows ||
			   !arcs[j].treeflag && showSlacks && showArtSlacks) {
			    str += ", ";
			}
			if (arcs[j].treeflag && showArtFlows ||
			   !arcs[j].treeflag && showArtSlacks ) {
			    str += arcs[j].xbar;
			}
			int w = bg.getFontMetrics().stringWidth(str);
			int h = bg.getFontMetrics().getHeight();
			int w1 = 0;

			if (arcs[j].treeflag && showFlows ||
			   !arcs[j].treeflag && showSlacks ) {
			    bg.setColor(black);

			    str = ""+arcs[j].x;
			    w1 += bg.getFontMetrics().stringWidth(str);
			    if (arcs[j].x >= 0) {
				    bg.setColor(ltgray);
			    } else {
				    bg.setColor(pink);
			    }
			    bg.fillRect(ax - w/2 - (int)(0.1*w1), ay - h/2,
				       (int)(1.2*w1), (int)(1.2*h));
			    bg.setColor(black);
			    bg.drawString(str, ax - w/2, ay + h/2);
			}
			if (arcs[j].treeflag && showFlows && showArtFlows ||
			   !arcs[j].treeflag && showSlacks && showArtSlacks) {
			    str = ", ";
			    bg.setColor(ltgray);
			    bg.fillRect(ax - w/2 + w1, ay - h/2, w-w1, h);
			    bg.setColor(black);
			    bg.drawString(str, ax - w/2 + w1, ay + h/2);
			    w1 += bg.getFontMetrics().stringWidth(str);
			}
			if (arcs[j].treeflag && showArtFlows ||
			   !arcs[j].treeflag && showArtSlacks ) {
			    str = ""+arcs[j].xbar;
			    if (arcs[j].xbar >= 0) {
				    bg.setColor(white);
			    } else {
				    bg.setColor(yellow);
			    }
			    bg.fillRect(ax - w/2 + (int)(0.9*w1), ay - h/2,
				       w-(int)(0.8*w1), (int)(1.2*h));
			    bg.setColor(black);
			    bg.drawString(str, ax - w/2 + w1, ay + h/2);
			}

			str = "";
			if (showCosts) { str += arcs[j].cost; }
			if (showCosts && showArtCosts) { str += ", "; }
			if (showArtCosts) { str += arcs[j].costbar; }
			bg.setColor(black);
			w = bg.getFontMetrics().stringWidth(str);
			h = bg.getFontMetrics().getHeight();
			bg.drawString(str, ax - w/2, ay - h/2);
		}

		for (i=0; i<m; i++) {
			if (nodes[i] == editnode) {
				bg.setColor(pink);
			} else {
				bg.setColor(gray);
			}
			bg.fillArc(nodes[i].xcoord - RADIUS,
				  nodes[i].ycoord - RADIUS,
				  2*RADIUS, 2*RADIUS, 0, 360);
		}
		bg.setColor(black);
		for (i=0; i<m; i++) {
			ax = nodes[i].xcoord;
			ay = nodes[i].ycoord;

			int w = bg.getFontMetrics().stringWidth(nodes[i].name);
			int h = bg.getFontMetrics().getHeight();
			bg.drawString(nodes[i].name, ax - w/2, ay + h/3);

			if (showDuals) {
			    str = ""+nodes[i].y;
			    // if (showArtVars) str += ", "+nodes[i].ybar;
			    w = bg.getFontMetrics().stringWidth(str);
			    h = bg.getFontMetrics().getHeight();
			    bg.drawString(str, ax - w/2, ay + 5*h/3);
			}

			str = "";
			if (showSupplies) { str += nodes[i].supply; }
			if (showSupplies && showArtSupplies) { str += ", "; }
			if (showArtSupplies) { str += nodes[i].supplybar; }
			bg.setColor(black);
			w = bg.getFontMetrics().stringWidth(str);
			h = bg.getFontMetrics().getHeight();
			bg.drawString(str, ax - w/2, ay - h);
		}

		if (effect != BUILD) {
			bg.drawString("Obj value = "+objValue(nodes[0]),10,20);
		}

		g.drawImage(bufferedImage, 0, 0, null);
	}

	int objValue(Node node)
	{
		int obj = 0;
		for (int k=0; k<node.nchild; k++) {
			Arc arc = node.child[k];
			obj += arc.cost * arc.x;
			obj += objValue(otherNode(arc, node));
		}
		return obj;
	}

	public int find( int x, int y )
	{
		int i, j;

		for (i=0; i<m; i++) {
			if (
			    nodes[i].xcoord - RADIUS <= x &&
			    nodes[i].ycoord - RADIUS <= y &&
			    x <= nodes[i].xcoord + RADIUS &&
			    y <= nodes[i].ycoord + RADIUS
			    ) { return i; }
		}

		for (j=0; j<n; j++) {
			int tx = arcs[j].tail.xcoord;
			int ty = arcs[j].tail.ycoord;
			int hx = arcs[j].head.xcoord;
			int hy = arcs[j].head.ycoord;
			double dx = tx-x;
			double dy = ty-y;
			double len = Math.sqrt(dx*dx + dy*dy);
			dx /= len;
			dy /= len;
			double ex = hx-x;
			double ey = hy-y;
			len = Math.sqrt(ex*ex + ey*ey);
			ex /= len;
			ey /= len;

			if (
			    dx*ex + dy*ey < -0.98
			    ) { return m+j; }
		}

		return -1;
	}

	public void addnode(int x, int y)
	{
		if (m < MAXNNODES) {
			nodes[m] = new Node(""+(char)('a'+m), x, y);
			m++;
			repaint();
		}
	}

        public void delnode()
        {
                if (m > 0) {
                        m--;
                        repaint();
                }
        }

	public void addarc(Node tail, Node head)
	{
		if (n < MAXNARCS) {
			arcs[n] = new Arc(tail, head);
			n++;
			repaint();
		}
	}

        public void delarc()
        {
		Node tail, head;
                if (n > 0) {
                        n--;
			tail = arcs[n].tail;
			head = arcs[n].head;

                        tail.deg--;
                        tail.arcs[tail.deg] = null;
                        head.deg--;
                        head.arcs[head.deg] = null;
                        repaint();
                }
        }

	// mouseListener stuff
	public void mouseClicked(MouseEvent evt)
	{
	    boolean badChoice=false;
	    int oldval = 0;

	    int x = evt.getX();
	    int y = evt.getY();

	    int modifiers = evt.getModifiers();
	    int clickCount = evt.getClickCount();

	    /*
	    if ( (modifiers & evt.CTRL_MASK) != 0 ||
		     clickCount >= 2 ) {
			Graphics g = getGraphics();
			bg.drawString("Yikes", x, y);
			firstclick = true;
			arrowCursor();
			return;
	    }
	    */

	    current = find(x,y);
	    if (effect == BUILD) {
		if (current < 0 && !firstclick) {
			int curhead = m;
			firstclick = true;
			arrowCursor();
			/* add a node, and a tree arc */
			addnode(x,y);
		        if ((modifiers & evt.SHIFT_MASK) == 0 ) {
				addarc(nodes[curtail],nodes[curhead]);
			} else {  // tail is head here
				addarc(nodes[curhead],nodes[curtail]);
			}
			arcs[n-1].treeflag = true;
			nodes[curtail].child[nodes[curtail].nchild] = arcs[n-1];
			nodes[curtail].nchild++;
			nodes[curhead].parent = arcs[n-1];
		} else
		if (current >= 0 && current < m && firstclick) {
			firstclick = false;
			crosshairCursor();
			/* save as tail node */
			curtail = current;
		} else
		if (current >= 0 && current < m &&
				current != curtail && !firstclick) {
		    int j;
		    Node tail, head;
		    tail = nodes[curtail];
		    head = nodes[current];
		    for (j=0; j<n; j++) {
			if (arcs[j].tail==tail && arcs[j].head==head) break;
			if (arcs[j].tail==head && arcs[j].head==tail) break;
		    }
		    if (j == n) {
			firstclick = true;
			arrowCursor();
			/* add an arc from tail node to this node */
		        if ((modifiers & evt.SHIFT_MASK) == 0 ) {
				addarc(nodes[curtail],nodes[current]);
			} else {
				addarc(nodes[current],nodes[curtail]);
			}
			arcs[n-1].treeflag = false;
		    }
		}
	    } else
	    if (effect == EDIT) {
		if (current >= 0 && current < m) {
			editnode = nodes[ current ];
			oldval = editnode.supply;
			nf.editNode(editnode);
			repaint();
		} else
		if (current >= m) {
			editarc = arcs[ current-m ];
			oldval = editarc.cost;
			nf.editArc(editarc);
			repaint();
		}
	    } else
	    if (effect == PIVOT) {
		int j = current-m;
		if (j >= 0 &&  firstclick) {
			firstclick = false;
			crosshairCursor();
			if (arcs[j].treeflag == true) {
				leaving  = arcs[j];
			} else {
				entering = arcs[j];
			}
			repaint();
		} else
		if (j >= 0 && !firstclick) {
			firstclick = true;
			arrowCursor();
			counter++;
			nf.setCounter(counter);
			if ( (arcs[j].treeflag ==  true && leaving  != null) ||
			     (arcs[j].treeflag == false && entering != null)
			   ) {
			    // BAD CHOICE
			    badChoice = true;
			    if (bark != null) bark.play();
			    try {
			        getGraphics().drawString("Yikes", x, y);
			        Thread.sleep(1000);
			        repaint();
			    } catch(InterruptedException ie){};
			} else {
			    if (arcs[j].treeflag == true) {
				leaving  = arcs[j];
			    } else {
				entering = arcs[j];
			    }
			    leaving.treeflag  = false;
			    entering.treeflag = true;
			    if (adjust_tree() == BADTREE) {
				// BAD CHOICE
				leaving.treeflag  = true;
				entering.treeflag = false;
				adjust_tree();
				badChoice = true;
				if (bark != null) bark.play();
			        try {
			            getGraphics().drawString("Yikes", x, y);
			            Thread.sleep(1000);
			            repaint();
			        } catch(InterruptedException ie){};
			    }
			    calc_tree_vars( nodes[0] );
			    calc_nontree_vars();
			    calc_tree_vars( nodes[0] );
			}
			leaving  = null;
			entering = null;
			repaint();
		} else {
		    badChoice = true;
		}
	    }

	    if (!badChoice) {
		doList[listlen] = new Undo(x, y, modifiers, clickCount, current,
					   effect, oldval, firstclick);
	        if (listlen < 499) { listlen++; } else { listlen = 0; }
	    }
	    showlist();
	}

	boolean adjust_tree()
	{
		/* true means trouble, false is good */

		curtag++;
		if (update_tree(nodes[0])) { return true; }
		for (int i=0; i<m; i++) {
			if (nodes[i].tag != curtag) { return true; }
		}
		return false;
	}

	boolean update_tree(Node node)
	{
		int k;
		Arc arc;
		Node childnode;

		/* true means trouble, false is good */

		node.nchild = 0;
		node.tag = curtag;
		for (k=0; k<node.deg; k++) {
			arc = node.arcs[k];
			if (arc.treeflag == true) {
				childnode = otherNode(arc, node);
				if (node.parent != arc) {
				        node.child[node.nchild] = arc;
				        node.nchild++;

					/* swapped the if() w/ the assign.
					   on 04/03/98
					   */
					if (childnode.tag == curtag) {
						return true;
					}
				        childnode.parent = arc;

				        if (update_tree(childnode)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	public void mousePressed(MouseEvent evt) {}
	public void mouseReleased(MouseEvent evt) {}
	public void mouseEntered(MouseEvent evt) {}
	public void mouseExited(MouseEvent evt) {}

	// mouseMotionListener stuff
	public void mouseDragged(MouseEvent evt)
	{
		int x = evt.getX();
		int y = evt.getY();

		if (current >= 0 && current < m) {
			nodes[current].xcoord = x;
			nodes[current].ycoord = y;
			/* change 04/05/95
			firstclick = true;
			arrowCursor();
			*/
			repaint();
		}
	}

	public void mouseMoved(MouseEvent evt) {}

	private static final int RADIUS = 10;
	private static final int MAXNNODES = 20;
	private static final int MAXNARCS = 100;
	private static final boolean BADTREE = true;
	private static final double EPS = 1.0e-4;
	private Node[] nodes = new Node [MAXNNODES];
	private Arc[]  arcs  = new Arc  [MAXNARCS];
	private Arc[]  cycle = new Arc  [MAXNARCS+1];
	private Undo[] doList = new Undo[500];
	private int listlen = 0;
	private int m = 0;	// number of nodes
	private int n = 0;	// number of arcs
	private int current = -1;
	private int curtail = -1;
	private int curhead=-1;
	private boolean deletenode=false;

	private boolean firstclick = true;
	private Color gray   = new Color(153,153,153);
	private Color red    = new Color(255,0,0);
	private Color pink   = new Color(255,0,255);
	private Color black  = new Color(0,0,0);
	private Color yellow = new Color(255,255,0);
	private Color ltgray = new Color(192,192,192);
	private Color white  = new Color(255,255,255);

	public static final int BUILD = 0;
	public static final int EDIT  = 1;
	public static final int PIVOT = 2;

	private int bufferwidth  = 0;
	private int bufferheight = 0;
	private Graphics bg;
	private Image bufferedImage;
}
