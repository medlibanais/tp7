import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.*;

/**
 * TunisiaMapApp — thème sable/terracotta
 * Algorithmes : A* (défaut), Best-First, UCS, BFS, DFS
 * Chemin A* affiché en bleu cyan, autres en orange.
 */
public class TunisiaMapApp extends JFrame {

    private static final double LAT_MIN=29.8, LAT_MAX=37.7;
    private static final double LON_MIN=7.4,  LON_MAX=12.0;

    private static final double[][] BORDER = {
        {30.307556,9.48214},{32.102692,9.055603},{32.506285,8.439103},
        {32.748337,8.430473},{33.344115,7.612642},{34.097376,7.524482},
        {34.655146,8.140981},{35.479876,8.376368},{36.433177,8.217824},
        {36.946427,8.420964},{37.349994,9.509994},{37.230002,10.210002},
        {36.724038,10.18065},{37.092103,11.028867},{36.899996,11.100026},
        {36.41,10.600005},{35.947444,10.593287},{35.698984,10.939519},
        {34.833507,10.807847},{34.330773,10.149593},{33.785742,10.339659},
        {33.76874,10.856836},{33.293343,11.108501},{33.136996,11.488787},
        {32.368903,11.432253},{32.081815,10.94479},{31.761421,10.636901},
        {31.37607,9.950225},{30.961831,10.056575},{30.539325,9.970017},
        {30.307556,9.48214}
    };

    private static final Color C_BG         = new Color(10, 8, 20);      // Deep space
    private static final Color C_PANEL      = new Color(18, 14, 30);     // Dark violet-black
    private static final Color C_PANEL_DARK = new Color(12, 10, 22);     // Deeper panel
    private static final Color C_ACCENT     = new Color(0, 255, 200);    // Neon cyan-teal
    private static final Color C_OCEAN      = new Color(25, 20, 45);     // Deep indigo water
    private static final Color C_OCEAN2     = new Color(15, 12, 35);     // Darker water
    private static final Color C_LAND       = new Color(45, 55, 80);     // Steel blue land
    private static final Color C_LAND_DARK  = new Color(35, 42, 65);     // Darker land
    private static final Color C_BORDER_LINE= new Color(100, 150, 200);  // Electric blue border
    private static final Color C_EDGE       = new Color(80, 70, 130, 90); // Purple roads
    private static final Color C_PATH       = new Color(255, 100, 150);   // Hot pink path
    private static final Color C_PATH_GLOW  = new Color(255, 80, 140, 70); // Pink glow
    private static final Color C_ASTAR      = new Color(80, 255, 180);    // Mint cyan
    private static final Color C_ASTAR_GLOW = new Color(80, 255, 200, 70); // Mint glow
    private static final Color C_ALT_PATH   = new Color(255, 200, 80, 180); // Amber yellow
    private static final Color C_CITY_DOT   = new Color(200, 150, 255);    // Lavender purple
    private static final Color C_START      = new Color(80, 255, 100);     // Vibrant green
    private static final Color C_GOAL       = new Color(255, 70, 70);      // Pure red
    private static final Color C_PATH_CITY  = new Color(255, 220, 100);    // Golden
    private static final Color C_LABEL      = new Color(220, 200, 255);    // Soft lavender text
    private static final Color C_TEXT_DIM   = new Color(140, 120, 180);    // Muted purple
    private static final Color C_SEPARATOR  = new Color(60, 50, 90);       // Purple-gray

    private final Map<String,CityData> cityMap = new LinkedHashMap<>();
    private final Graph graph = new Graph();

    private String       startCity=null, goalCity=null, hoveredCity=null;
    private SearchResult lastResult=null, altResult=null;
    private boolean      lastIsAStar=false;

    private MapPanel          mapPanel;
    private JComboBox<String> algorithmCombo, startCombo, goalCombo;
    private JTextArea         resultArea;
    private JLabel            statusLabel, costBadge, nodesBadge, timeBadge;
    private double zoom=1.0, panX=0, panY=0;

    public TunisiaMapApp() {
        super("TunisiaMapApp — Carte Routière de Tunisie");
        loadData(); buildUI();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1340,900);
        setMinimumSize(new Dimension(1100,720));
        setLocationRelativeTo(null);
    }

    private void loadData() {
        try { DataLoader.loadAll(cityMap, graph); }
        catch (Exception ex) {
            JOptionPane.showMessageDialog(null,
                "<html><b>Erreur chargement CSV.</b><br>"+ex.getMessage()+
                "<br>Vérifiez le dossier <tt>data/</tt>.</html>",
                "Erreur", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private void buildUI() {
        getContentPane().setBackground(C_BG);
        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.NORTH);
        add(mapPanel=new MapPanel(), BorderLayout.CENTER);
        add(buildSidebar(), BorderLayout.EAST);
    }

    private JPanel buildHeader() {
        JPanel p=new JPanel(new BorderLayout());
        p.setBackground(C_PANEL_DARK);
        p.setBorder(new CompoundBorder(
            BorderFactory.createMatteBorder(0,0,2,0,C_ACCENT),
            BorderFactory.createEmptyBorder(0,18,0,18)));
        p.setPreferredSize(new Dimension(0,50));
        JPanel left=new JPanel(new FlowLayout(FlowLayout.LEFT,0,0));
        left.setOpaque(false);
        JLabel icon=new JLabel("◈"); icon.setFont(new Font("Serif",Font.PLAIN,22)); icon.setForeground(C_ACCENT);
        icon.setBorder(BorderFactory.createEmptyBorder(0,0,0,10));
        JLabel title=new JLabel("TUNISIA"); title.setFont(new Font("Serif",Font.BOLD,22)); title.setForeground(C_LABEL);
        JLabel sub=new JLabel("  ·  ROUTE FINDER  ·  A*"); sub.setFont(new Font("SansSerif",Font.PLAIN,13)); sub.setForeground(C_TEXT_DIM);
        left.add(icon); left.add(title); left.add(sub);
        statusLabel=new JLabel("Chargement…");
        statusLabel.setFont(new Font("Monospaced",Font.PLAIN,11));
        statusLabel.setForeground(new Color(120,180,100));
        p.add(left,BorderLayout.WEST); p.add(statusLabel,BorderLayout.EAST);
        SwingUtilities.invokeLater(()->statusLabel.setText(cityMap.size()+" villes  ·  "+countEdges()+" routes  ✓"));
        return p;
    }

    private int countEdges() { int t=0; for(List<Edge> l:graph.adj.values()) t+=l.size(); return t/2; }

    private JPanel buildSidebar() {
        JPanel p=new JPanel(); p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
        p.setBackground(C_PANEL);
        p.setBorder(BorderFactory.createMatteBorder(0,2,0,0,C_SEPARATOR));
        p.setPreferredSize(new Dimension(300,0));

        p.add(sp(20)); p.add(sh("ALGORITHME")); p.add(sp(8));
        algorithmCombo=sc(new String[]{"A*","Best-First","UCS","BFS","DFS"});
        p.add(padded(algorithmCombo,12,4)); p.add(sp(18));

        p.add(sep()); p.add(sp(16)); p.add(sh("ITINÉRAIRE")); p.add(sp(10));
        p.add(fr("DÉPART",C_START));
        startCombo=sc(new String[0]); populateCombo(startCombo); p.add(padded(startCombo,12,4));
        p.add(sp(10)); p.add(fr("ARRIVÉE",C_GOAL));
        goalCombo=sc(new String[0]); populateCombo(goalCombo); p.add(padded(goalCombo,12,4));
        p.add(sp(14));

        JButton btnRun=ab("▶  LANCER LA RECHERCHE",C_ACCENT,C_ACCENT.brighter());
        btnRun.addActionListener(e->runSearch()); p.add(padded(btnRun,12,0)); p.add(sp(6));
        JButton btnAlt=fb("↔  CHEMIN ALTERNATIF");
        btnAlt.addActionListener(e->runAlternative()); p.add(padded(btnAlt,12,0)); p.add(sp(6));
        JButton btnSwap=fb("⇄  INVERSER");
        btnSwap.addActionListener(e->swapCities()); p.add(padded(btnSwap,12,0)); p.add(sp(6));
        JButton btnReset=fb("✕  RÉINITIALISER");
        btnReset.addActionListener(e->reset()); p.add(padded(btnReset,12,0));

        p.add(sp(18)); p.add(sep()); p.add(sp(14)); p.add(sh("RÉSULTATS")); p.add(sp(10));
        JPanel metrics=new JPanel(new GridLayout(1,3,6,0));
        metrics.setOpaque(false); metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE,54));
        costBadge=mb("—"); nodesBadge=mb("—"); timeBadge=mb("—");
        metrics.add(wm(costBadge,"km")); metrics.add(wm(nodesBadge,"nœuds")); metrics.add(wm(timeBadge,"ms"));
        p.add(padded(metrics,12,0)); p.add(sp(12));

        resultArea=new JTextArea(6,1); resultArea.setEditable(false);
        resultArea.setBackground(C_PANEL_DARK); resultArea.setForeground(new Color(200,185,150));
        resultArea.setFont(new Font("Monospaced",Font.PLAIN,11));
        resultArea.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        resultArea.setLineWrap(true); resultArea.setWrapStyleWord(true);
        JScrollPane scroll=new JScrollPane(resultArea,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createLineBorder(C_SEPARATOR,1));
        scroll.getViewport().setBackground(C_PANEL_DARK);
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE,130));
        p.add(padded(scroll,12,0));

        p.add(sp(16)); p.add(sep()); p.add(sp(12)); p.add(sh("LÉGENDE")); p.add(sp(8));
        p.add(lr(C_START,    "Ville de départ"));
        p.add(lr(C_GOAL,     "Ville d'arrivée"));
        p.add(lr(C_ASTAR,    "Chemin A* (optimal)"));
        p.add(lr(C_PATH,     "Chemin autre algo"));
        p.add(lr(C_ALT_PATH, "Chemin alternatif"));
        p.add(lr(C_CITY_DOT, "Ville"));

        p.add(sp(14)); p.add(sep()); p.add(sp(10)); p.add(sh("CARTE")); p.add(sp(8));
        JPanel zr=new JPanel(new GridLayout(1,3,6,0));
        zr.setOpaque(false); zr.setMaximumSize(new Dimension(Integer.MAX_VALUE,30));
        JButton zIn=fb("+"),zOut=fb("−"),zRst=fb("⊙");
        zIn .addActionListener(e->{zoom=Math.min(zoom*1.3,6); mapPanel.revalidateProjection(); mapPanel.repaint();});
        zOut.addActionListener(e->{zoom=Math.max(zoom/1.3,0.6); mapPanel.revalidateProjection(); mapPanel.repaint();});
        zRst.addActionListener(e->{zoom=1;panX=0;panY=0; mapPanel.revalidateProjection(); mapPanel.repaint();});
        zr.add(zIn); zr.add(zOut); zr.add(zRst);
        p.add(padded(zr,12,0)); p.add(Box.createGlue());

        startCombo.addActionListener(e->onComboChange());
        goalCombo .addActionListener(e->onComboChange());
        return p;
    }

    // ── Map Panel ────────────────────────────────────────────────────────────
    private class MapPanel extends JPanel {
        private Point dragStart;
        MapPanel() {
            setBackground(C_OCEAN);
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            addMouseListener(new MouseAdapter(){
                @Override public void mousePressed(MouseEvent e){dragStart=e.getPoint();}
                @Override public void mouseReleased(MouseEvent e){dragStart=null;}
                @Override public void mouseClicked(MouseEvent e){handleClick(e.getX(),e.getY(),e.getButton());}
            });
            addMouseMotionListener(new MouseMotionAdapter(){
                @Override public void mouseMoved(MouseEvent e){handleHover(e.getX(),e.getY());}
                @Override public void mouseDragged(MouseEvent e){
                    if(dragStart!=null){
                        panX+=(e.getX()-dragStart.x)/zoom; panY+=(e.getY()-dragStart.y)/zoom;
                        dragStart=e.getPoint(); revalidateProjection(); repaint();
                    }
                }
            });
            addMouseWheelListener(e->{
                zoom=Math.max(0.6,Math.min(6.0,zoom*(e.getWheelRotation()<0?1.15:1.0/1.15)));
                revalidateProjection(); repaint();
            });
        }

        void revalidateProjection(){
            for(CityData c:cityMap.values()){int[]p=project(c.lat,c.lon);c.px=p[0];c.py=p[1];}
        }

        @Override protected void paintComponent(Graphics g0){
            super.paintComponent(g0);
            revalidateProjection();
            Graphics2D g=(Graphics2D)g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
            // ocean
            g.setPaint(new java.awt.GradientPaint(0,0,C_OCEAN,getWidth(),getHeight(),C_OCEAN2));
            g.fillRect(0,0,getWidth(),getHeight());
            // land
            Polygon poly=new Polygon();
            for(double[]pt:BORDER){int[]p=project(pt[0],pt[1]);poly.addPoint(p[0],p[1]);}
            g.setPaint(new java.awt.GradientPaint(0,0,C_LAND,getWidth(),getHeight(),C_LAND_DARK));
            g.fillPolygon(poly);
            g.setColor(new Color(150,130,90,18));
            Random rnd=new Random(42); Rectangle bbox=poly.getBounds();
            for(int i=0;i<2000;i++){int tx=bbox.x+rnd.nextInt(Math.max(1,bbox.width)),ty=bbox.y+rnd.nextInt(Math.max(1,bbox.height));if(poly.contains(tx,ty))g.fillRect(tx,ty,2,2);}
            g.setColor(C_BORDER_LINE); g.setStroke(new BasicStroke(1.6f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND)); g.drawPolygon(poly);
            // edges
            g.setColor(C_EDGE); g.setStroke(new BasicStroke(1f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            for(Map.Entry<String,List<Edge>> e:graph.adj.entrySet()){
                CityData from=cityMap.get(e.getKey()); if(from==null)continue;
                for(Edge ed:e.getValue()){CityData to=cityMap.get(ed.dest);if(to!=null&&from.id.compareTo(to.id)<0)g.drawLine(from.px,from.py,to.px,to.py);}
            }
            // paths
            if(altResult!=null) drawPath(g,altResult.path,C_ALT_PATH,3.5f,false);
            if(lastResult!=null){
                Color glow=lastIsAStar?C_ASTAR_GLOW:C_PATH_GLOW;
                Color col =lastIsAStar?C_ASTAR:C_PATH;
                drawPath(g,lastResult.path,glow,10f,false);
                drawPath(g,lastResult.path,col,3.5f,true);
            }
            // cities
            Set<String> onPath=new HashSet<>(); if(lastResult!=null)onPath.addAll(lastResult.path);
            for(CityData c:cityMap.values()){
                boolean op=onPath.contains(c.id),is=c.id.equals(startCity),ig=c.id.equals(goalCity),ih=c.id.equals(hoveredCity);
                Color fill=is?C_START:ig?C_GOAL:op?C_PATH_CITY:ih?C_ACCENT.brighter():C_CITY_DOT;
                int r=is||ig?7:op||ih?6:4;
                if(is||ig||ih){g.setColor(new Color(fill.getRed(),fill.getGreen(),fill.getBlue(),55));g.fillOval(c.px-r*2,c.py-r*2,r*4,r*4);}
                g.setColor(fill); g.fillOval(c.px-r,c.py-r,r*2,r*2);
                g.setColor(new Color(255,255,255,80)); g.setStroke(new BasicStroke(1f)); g.drawOval(c.px-r,c.py-r,r*2,r*2);
                if(op||is||ig||ih||zoom>=1.8){g.setFont(new Font("SansSerif",op?Font.BOLD:Font.PLAIN,op?10:9));g.setColor(C_LABEL);g.drawString(c.display,c.px+r+2,c.py+4);}
                if(is){g.setColor(C_START);g.setStroke(new BasicStroke(2f));g.drawOval(c.px-9,c.py-18,10,10);g.drawLine(c.px-4,c.py-8,c.px-4,c.py-2);}
                if(ig){g.setColor(C_GOAL); g.setStroke(new BasicStroke(2f));g.drawOval(c.px-9,c.py-18,10,10);g.drawLine(c.px-4,c.py-8,c.px-4,c.py-2);}
            }
            // tooltip
            if(hoveredCity!=null){
                CityData c=cityMap.get(hoveredCity); if(c!=null){
                    String[]lines={c.display,String.format("%.4f°N %.4f°E",c.lat,c.lon),graph.neighbors(hoveredCity).size()+" connexions"};
                    g.setFont(new Font("SansSerif",Font.PLAIN,11)); FontMetrics fm=g.getFontMetrics();
                    int maxW=0; for(String l:lines)maxW=Math.max(maxW,fm.stringWidth(l));
                    int pad=9,lh=16,bw=maxW+pad*2,bh=lines.length*lh+pad*2,tx=c.px+14,ty=c.py-bh-6;
                    if(tx+bw>getWidth()-10)tx=c.px-bw-14; if(ty<10)ty=c.py+14;
                    g.setColor(new Color(0,0,0,100));g.fillRoundRect(tx+2,ty+2,bw,bh,8,8);
                    g.setColor(new Color(30,25,18,220));g.fillRoundRect(tx,ty,bw,bh,8,8);
                    g.setColor(C_ACCENT);g.setStroke(new BasicStroke(1f));g.drawRoundRect(tx,ty,bw,bh,8,8);
                    for(int i=0;i<lines.length;i++){g.setFont(new Font("SansSerif",i==0?Font.BOLD:Font.PLAIN,11));g.setColor(i==0?C_ACCENT:new Color(200,185,150));g.drawString(lines[i],tx+pad,ty+pad+(i+1)*lh-3);}
                }
            }
            // compass
            int cx=getWidth()-38,cy=getHeight()-38;
            g.setColor(new Color(0,0,0,80));g.fillOval(cx-18,cy-18,36,36);
            g.setFont(new Font("SansSerif",Font.BOLD,10));g.setColor(new Color(220,180,100,200));
            g.drawString("N",cx-4,cy-6);g.setColor(new Color(180,160,120,160));
            g.drawString("S",cx-3,cy+16);g.drawString("O",cx-16,cy+4);g.drawString("E",cx+8,cy+4);
        }

        private void drawPath(Graphics2D g,List<String>path,Color color,float width,boolean dashed){
            g.setColor(color);
            g.setStroke(dashed?new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,10f,new float[]{8f,5f},0f):new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            for(int i=0;i<path.size()-1;i++){CityData a=cityMap.get(path.get(i)),b=cityMap.get(path.get(i+1));if(a!=null&&b!=null)g.drawLine(a.px,a.py,b.px,b.py);}
        }

        private void handleClick(int mx,int my,int btn){
            String c=closest(mx,my,18); if(c==null)return;
            String d=cityMap.get(c).display;
            if(btn==MouseEvent.BUTTON1){startCity=c;sel(startCombo,d);}else{goalCity=c;sel(goalCombo,d);}
            repaint();
        }
        private void handleHover(int mx,int my){String p=hoveredCity;hoveredCity=closest(mx,my,14);if(!Objects.equals(p,hoveredCity))repaint();}
        private String closest(int mx,int my,int t){String b=null;double bd=t*(double)t;for(CityData c:cityMap.values()){double d=(c.px-mx)*(double)(c.px-mx)+(c.py-my)*(double)(c.py-my);if(d<bd){bd=d;b=c.id;}}return b;}
    }

    private int[] project(double lat,double lon){
        int w=mapPanel!=null?mapPanel.getWidth():900,h=mapPanel!=null?mapPanel.getHeight():700;
        double mx=w*0.06,my=h*0.06,uw=w-2*mx,uh=h-2*my;
        double bx=mx+(lon-LON_MIN)/(LON_MAX-LON_MIN)*uw,by=my+(1-(lat-LAT_MIN)/(LAT_MAX-LAT_MIN))*uh;
        double cx=w/2.0,cy=h/2.0;
        return new int[]{(int)Math.round(cx+(bx-cx+panX)*zoom),(int)Math.round(cy+(by-cy+panY)*zoom)};
    }

    // ── Search ───────────────────────────────────────────────────────────────
    private void runSearch(){
        String alg=(String)algorithmCombo.getSelectedItem();
        String s=fid(startCombo),g=fid(goalCombo);
        if(s==null||g==null){resultArea.setText("⚠  Choisir départ et arrivée.");return;}
        startCity=s;goalCity=g;altResult=null;
        SearchResult res=switch(alg){
            case "BFS"        -> BFS.run(graph,s,g);
            case "DFS"        -> DFS.run(graph,s,g);
            case "UCS"        -> UCS.run(graph,s,g);
            case "Best-First" -> BestFirst.run(graph,cityMap,s,g);
            default           -> AStar.run(graph,cityMap,s,g);
        };
        lastIsAStar="A*".equals(alg);
        lastResult=res; updateMetrics(res,alg); mapPanel.repaint();
    }

    private void runAlternative(){
        if(startCity==null||goalCity==null)return;
        if(lastResult==null)runSearch(); if(lastResult==null)return;
        altResult=UCS.findSecondBest(graph,startCity,goalCity,lastResult.path);
        resultArea.append(altResult==null?"\nAucun alternatif.":"\n─ Alternatif : "+altResult.totalCost+" km ("+altResult.nodesExplored+" nœuds)");
        mapPanel.repaint();
    }

    private void updateMetrics(SearchResult res,String alg){
        if(res==null){resultArea.setText("✕  Aucun chemin.");costBadge.setText("—");nodesBadge.setText("—");timeBadge.setText("—");return;}
        costBadge.setText(String.valueOf(res.totalCost));nodesBadge.setText(String.valueOf(res.nodesExplored));timeBadge.setText(res.timeMs+" ms");
        StringBuilder sb=new StringBuilder();
        sb.append("Algorithme : ").append(alg).append("\n");
        sb.append("Coût       : ").append(res.totalCost).append(" km\n");
        sb.append("Nœuds      : ").append(res.nodesExplored).append("\n");
        sb.append("Temps      : ").append(res.timeMs).append(" ms\n");
        sb.append("Étapes     : ").append(res.path.size()).append("\n");
        sb.append("Chemin :\n"); for(String c:res.path)sb.append("  › ").append(c.replace('_',' ')).append("\n");
        resultArea.setText(sb.toString()); resultArea.setCaretPosition(0);
    }

    private void swapCities(){String t=startCity;startCity=goalCity;goalCity=t;if(startCity!=null)sel(startCombo,cityMap.get(startCity).display);if(goalCity!=null)sel(goalCombo,cityMap.get(goalCity).display);lastResult=null;altResult=null;mapPanel.repaint();}
    private void reset(){startCity=null;goalCity=null;lastResult=null;altResult=null;startCombo.setSelectedIndex(0);goalCombo.setSelectedIndex(0);costBadge.setText("—");nodesBadge.setText("—");timeBadge.setText("—");resultArea.setText("");mapPanel.repaint();}
    private void onComboChange(){startCity=fid(startCombo);goalCity=fid(goalCombo);mapPanel.repaint();}
    private String fid(JComboBox<String>cb){String s=(String)cb.getSelectedItem();if(s==null||s.startsWith("--"))return null;for(CityData c:cityMap.values())if(c.display.equals(s))return c.id;return null;}
    private void sel(JComboBox<String>cb,String d){DefaultComboBoxModel<String>m=(DefaultComboBoxModel<String>)cb.getModel();for(int i=0;i<m.getSize();i++)if(d.equals(m.getElementAt(i))){cb.setSelectedItem(d);return;}m.addElement(d);cb.setSelectedItem(d);}
    private void populateCombo(JComboBox<String>cb){DefaultComboBoxModel<String>m=new DefaultComboBoxModel<>();m.addElement("-- Choisir une ville --");cityMap.values().stream().map(c->c.display).sorted().forEach(m::addElement);cb.setModel(m);}

    // ── UI helpers ────────────────────────────────────────────────────────────
    private Dimension MAX=new Dimension(Integer.MAX_VALUE,Integer.MAX_VALUE);
    private Component sp(int n){return Box.createRigidArea(new Dimension(0,n));}
    private JLabel sh(String t){JLabel l=new JLabel(t);l.setFont(new Font("Monospaced",Font.BOLD,10));l.setForeground(C_ACCENT);l.setAlignmentX(Component.LEFT_ALIGNMENT);l.setBorder(BorderFactory.createEmptyBorder(0,14,0,0));l.setMaximumSize(new Dimension(Integer.MAX_VALUE,16));return l;}
    private JPanel fr(String label,Color dot){JPanel r=new JPanel(new FlowLayout(FlowLayout.LEFT,10,2));r.setOpaque(false);r.setMaximumSize(new Dimension(Integer.MAX_VALUE,20));JPanel d=new JPanel(){@Override protected void paintComponent(Graphics g){((Graphics2D)g).setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(dot);g.fillOval(0,0,8,8);}};d.setOpaque(false);d.setPreferredSize(new Dimension(8,8));JLabel l=new JLabel(label);l.setFont(new Font("Monospaced",Font.PLAIN,10));l.setForeground(C_TEXT_DIM);r.add(Box.createHorizontalStrut(6));r.add(d);r.add(l);return r;}
    private JComboBox<String> sc(String[]items){JComboBox<String>cb=new JComboBox<>(items);cb.setBackground(C_PANEL_DARK);cb.setForeground(new Color(220,205,170));cb.setFont(new Font("SansSerif",Font.PLAIN,12));cb.setMaximumSize(new Dimension(Integer.MAX_VALUE,30));cb.setBorder(BorderFactory.createLineBorder(C_SEPARATOR,1));return cb;}
    private JButton ab(String t,Color base,Color hover){JButton b=new JButton(t);b.setFont(new Font("SansSerif",Font.BOLD,12));b.setBackground(base);b.setForeground(Color.WHITE);b.setFocusPainted(false);b.setBorderPainted(false);b.setBorder(BorderFactory.createEmptyBorder(9,12,9,12));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.setMaximumSize(new Dimension(Integer.MAX_VALUE,36));b.addMouseListener(new MouseAdapter(){@Override public void mouseEntered(MouseEvent e){b.setBackground(hover);}@Override public void mouseExited(MouseEvent e){b.setBackground(base);}});return b;}
    private JButton fb(String t){JButton b=new JButton(t);b.setFont(new Font("SansSerif",Font.PLAIN,11));b.setBackground(new Color(42,40,32));b.setForeground(new Color(190,175,140));b.setFocusPainted(false);b.setBorderPainted(false);b.setBorder(new CompoundBorder(BorderFactory.createLineBorder(C_SEPARATOR,1),BorderFactory.createEmptyBorder(6,10,6,10)));b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));b.setMaximumSize(new Dimension(Integer.MAX_VALUE,30));b.addMouseListener(new MouseAdapter(){Color base=b.getBackground();@Override public void mouseEntered(MouseEvent e){b.setBackground(new Color(60,55,42));}@Override public void mouseExited(MouseEvent e){b.setBackground(base);}});return b;}
    private JLabel mb(String v){JLabel l=new JLabel(v,SwingConstants.CENTER);l.setFont(new Font("Monospaced",Font.BOLD,16));l.setForeground(C_ACCENT);return l;}
    private JPanel wm(JLabel badge,String unit){JPanel p=new JPanel(new BorderLayout(0,2));p.setBackground(C_PANEL_DARK);p.setBorder(new CompoundBorder(BorderFactory.createLineBorder(C_SEPARATOR,1),BorderFactory.createEmptyBorder(6,4,6,4)));JLabel u=new JLabel(unit,SwingConstants.CENTER);u.setFont(new Font("SansSerif",Font.PLAIN,9));u.setForeground(C_TEXT_DIM);p.add(badge,BorderLayout.CENTER);p.add(u,BorderLayout.SOUTH);return p;}
    private Component padded(Component c,int hp,int vp){JPanel p=new JPanel(new BorderLayout());p.setOpaque(false);p.setBorder(BorderFactory.createEmptyBorder(vp,hp,vp,hp));p.add(c,BorderLayout.CENTER);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,c.getPreferredSize().height+vp*2+2));return p;}
    private Component sep(){JSeparator s=new JSeparator();s.setForeground(C_SEPARATOR);s.setMaximumSize(new Dimension(Integer.MAX_VALUE,1));return s;}
    private Component lr(Color color,String text){JPanel r=new JPanel(new FlowLayout(FlowLayout.LEFT,10,2));r.setOpaque(false);r.setMaximumSize(new Dimension(Integer.MAX_VALUE,20));JPanel d=new JPanel(){@Override protected void paintComponent(Graphics g){((Graphics2D)g).setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(color);g.fillOval(0,0,getWidth(),getHeight());}};d.setOpaque(false);d.setPreferredSize(new Dimension(10,10));JLabel l=new JLabel(text);l.setFont(new Font("SansSerif",Font.PLAIN,11));l.setForeground(new Color(185,170,135));r.add(Box.createHorizontalStrut(4));r.add(d);r.add(l);return r;}

    public BufferedImage renderReportSnapshot(String startId,String goalId,double zv,double pxv,double pyv,boolean run){
        zoom=zv;panX=pxv;panY=pyv;
        if(startId!=null){startCity=startId;sel(startCombo,cityMap.get(startId).display);}
        if(goalId!=null){goalCity=goalId;sel(goalCombo,cityMap.get(goalId).display);}
        if(run&&startCity!=null&&goalCity!=null){lastResult=AStar.run(graph,cityMap,startCity,goalCity);lastIsAStar=true;altResult=null;}
        mapPanel.revalidateProjection();
        BufferedImage img=new BufferedImage(mapPanel.getWidth(),mapPanel.getHeight(),BufferedImage.TYPE_INT_RGB);
        mapPanel.paint(img.getGraphics());
        return img;
    }

    public static void main(String[]args){
        try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}catch(Exception ignored){}
        System.setProperty("awt.useSystemAAFontSettings","on");
        System.setProperty("swing.aatext","true");
        SwingUtilities.invokeLater(()->new TunisiaMapApp().setVisible(true));
    }
}