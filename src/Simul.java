import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

public class Simul extends JPanel {
    Thing obj;
    Timer timer;
    double dt = 1.0 / 60, scalar = 6, vmax, amax, fmax, therm = 0, simtime = 0, passedPix, cursortime;
    final double pixPerSec = 240;
    ArrayList<double[]> hist; //vx,vy,v,ax,ay,a,ug,ke,therm,x,y,simtime
    String graph = "";
    JButton energy, kine, force, pause, start;
    JTextField xIn, yIn, vIn, angleIn, massIn, dragIn;
    JScrollBar scroller;
    JCheckBox vArrow, aArrow, fArrow;

    public Simul() {
        hist = new ArrayList<>();
        vmax = 0.001;
        amax = 0.001;
        setLayout(null);

        scroller = new JScrollBar(JScrollBar.HORIZONTAL, 0, 800, 0, 800);
        scroller.setBounds(950, 940, 800, 20);
        scroller.setEnabled(false);
        scroller.addAdjustmentListener(e -> {
            if (!timer.isRunning()) {
                passedPix = scroller.getValue();
                cursortime = Math.max(passedPix / pixPerSec, Math.min(Math.min(simtime, (passedPix + 800) / pixPerSec), cursortime));
                repaint();
            }
        });
        add(scroller);

        xIn = new JTextField("50");
        xIn.setBounds(10, 920, 50, 30);
        add(xIn);

        yIn = new JTextField("50");
        yIn.setBounds(60, 920, 50, 30);
        add(yIn);

        vIn = new JTextField("50");
        vIn.setBounds(110, 920, 50, 30);
        add(vIn);

        angleIn = new JTextField("45");
        angleIn.setBounds(160, 920, 50, 30);
        add(angleIn);

        massIn = new JTextField("2");
        massIn.setBounds(210, 920, 50, 30);
        add(massIn);

        dragIn = new JTextField("0.01");
        dragIn.setBounds(260, 920, 50, 30);
        add(dragIn);

        reset();

        DocumentListener update = new DocumentListener() {
            public void live() {
                if (start.getText().equals("Start")) {
                    reset();
                    repaint();
                }
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                live();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                live();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                live();
            }
        };

        xIn.getDocument().addDocumentListener(update);
        yIn.getDocument().addDocumentListener(update);
        vIn.getDocument().addDocumentListener(update);
        angleIn.getDocument().addDocumentListener(update);
        massIn.getDocument().addDocumentListener(update);
        dragIn.getDocument().addDocumentListener(update);

        JSlider simspeed = new JSlider(25, 100, 100);
        simspeed.setBounds(680, 920, 200, 30);
        simspeed.setMajorTickSpacing(25);
        simspeed.setSnapToTicks(true);
        simspeed.setPaintTicks(true);
        add(simspeed);

        vArrow = new JCheckBox("vx,vy,v", false);
        vArrow.setBounds(800, 50, 90, 30);
        vArrow.setBackground(Color.WHITE);
        vArrow.setForeground(new Color(0, 50, 255));
        vArrow.setFocusPainted(false);
        vArrow.addActionListener(e -> repaint());
        add(vArrow);

        aArrow = new JCheckBox("ax,ay,a", false);
        aArrow.setBounds(800, 80, 90, 30);
        aArrow.setBackground(Color.WHITE);
        aArrow.setForeground(new Color(255, 0, 0));
        aArrow.setFocusPainted(false);
        aArrow.addActionListener(e -> repaint());
        add(aArrow);

        fArrow = new JCheckBox("Fg,Fd,Fnet", false);
        fArrow.setBounds(800, 110, 90, 30);
        fArrow.setBackground(Color.WHITE);
        fArrow.setForeground(new Color(0, 200, 100));
        fArrow.setFocusPainted(false);
        fArrow.addActionListener(e -> repaint());
        add(fArrow);

        timer = new Timer(16, e -> {
            double simdt = dt * simspeed.getValue() / 100.0;
            obj.changeForce(0, -obj.m * 9.81);
            if (obj.getSpeed() > 0)
                obj.changeForce(-obj.drag * obj.getSpeed() * obj.vx, -obj.drag * obj.getSpeed() * obj.vy);
            hist.add(new double[]{obj.vx, obj.vy, obj.getSpeed(), obj.fnetx / obj.m, obj.fnety / obj.m, obj.getAccel(), obj.getUG(), obj.getKE(), therm, obj.x, obj.y, simtime += simdt});
            therm += obj.drag * Math.pow(obj.getSpeed(), 3) * simdt;

            int width = (int) Math.max(800, simtime * pixPerSec);
            passedPix = Math.max(0, width - 800);
            scroller.setValues((int) passedPix, 800, 0, width);
            cursortime = simtime;

            if (Math.abs(hist.getLast()[2]) > vmax) vmax = Math.abs(hist.getLast()[2]);
            if (Math.abs(hist.getLast()[5]) > amax) amax = Math.abs(hist.getLast()[5]);
            fmax = obj.m * amax;

            obj.move(simdt);
            double vxold = obj.vx, vyold = obj.vy;
            if (obj.y < 0) {
                obj.vy = Math.sqrt(Math.max(0, Math.pow(obj.vy, 2) + 2 * 9.81 * obj.y));
                obj.y = 0;
            }
            if (obj.x < 0) {
                obj.x = 0;
                obj.vx = -obj.vx;
            } else if (obj.x + 4 > 900 / scalar) {
                obj.x = 900 / scalar - 4;
                obj.vx = -obj.vx;
            }
            hist.getLast()[3] += (obj.vx - vxold) / simdt;
            hist.getLast()[4] += (obj.vy - vyold) / simdt;
            hist.getLast()[5] = Math.hypot(hist.getLast()[3], hist.getLast()[4]);

            repaint();
        });

        MouseAdapter scrub = new MouseAdapter() {
            void moveCursor(MouseEvent e) {
                if (!timer.isRunning() && e.getX() / uiScale() >= 950 && e.getX() / uiScale() < 1750) {
                    cursortime = Math.min(simtime, (e.getX() / uiScale() - 950 + passedPix) / pixPerSec);
                    repaint();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                moveCursor(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                moveCursor(e);
            }
        };
        addMouseListener(scrub);
        addMouseMotionListener(scrub);

        pause = new JButton("Pause");
        pause.setFocusPainted(false);
        pause.setBounds(800, 10, 90, 30);
        pause.addActionListener(e -> {
            if (pause.getText().equals("Pause")) {
                timer.stop();
                pause.setText("Resume");
                scroller.setValues((int) passedPix, 800, 0, (int) (simtime * pixPerSec));
                scroller.setEnabled(true);
            } else {
                timer.start();
                pause.setText("Pause");
                scroller.setEnabled(false);
            }
        });
        add(pause);

        start = new JButton("Start");
        start.setFocusPainted(false);
        start.setBounds(700, 10, 90, 30);
        start.addActionListener(e -> {
            if (start.getText().equals("Stop")) {
                timer.stop();
                start.setText("Start");
                pause.setText("Pause");
                xIn.setEditable(true);
                yIn.setEditable(true);
                vIn.setEditable(true);
                angleIn.setEditable(true);
                massIn.setEditable(true);
                dragIn.setEditable(true);
                hist.clear();

                reset();
                repaint();
            } else {
                start.setText("Stop");
                timer.start();
                xIn.setEditable(false);
                yIn.setEditable(false);
                vIn.setEditable(false);
                angleIn.setEditable(false);
                massIn.setEditable(false);
                dragIn.setEditable(false);
                hist.clear();

                reset();
                vmax = 0.001;
                amax = 0.001;
            }
        });
        add(start);

        energy = new JButton("Energy");
        energy.setFocusPainted(false);
        energy.setBounds(950, 10, 100, 30);
        energy.addActionListener(e -> {
            graph = (graph.equals("energy")) ? "" : "energy";
            setBut();
            repaint();
        });
        add(energy);

        kine = new JButton("Kinematics");
        kine.setFocusPainted(false);
        kine.setBounds(1050, 10, 100, 30);
        kine.addActionListener(e -> {
            graph = (graph.equals("kine")) ? "" : "kine";
            setBut();
            repaint();
        });
        add(kine);

        force = new JButton("Forces");
        force.setFocusPainted(false);
        force.setBounds(1150, 10, 100, 30);
        force.addActionListener(e -> {
            graph = (graph.equals("force")) ? "" : "force";
            setBut();
            repaint();
        });
        add(force);

        setBut();
    }

    public void reset() {
        therm = 0;
        simtime = 0;
        cursortime = 0;
        passedPix = 0;
        scroller.setValues(0, 800, 0, 800);
        scroller.setEnabled(false);
        try {
            double x = Double.parseDouble(xIn.getText().trim());
            double y = Double.parseDouble(yIn.getText().trim());
            double v = Double.parseDouble(vIn.getText().trim());
            double ang = Double.parseDouble(angleIn.getText().trim());
            double m = Double.parseDouble(massIn.getText().trim());
            double k = Double.parseDouble(dragIn.getText().trim());
            if (m <= 0) m = 1;
            obj = new Thing(x, y, Math.cos(Math.toRadians(ang)) * v, Math.sin(Math.toRadians(ang)) * v, m, k);
        } catch (NumberFormatException ex) {
        }
    }

    public void setBut() {
        JButton[] buts = {energy, kine, force};
        String[] names = {"energy", "kine", "force"};

        for (int i = 0; i < buts.length; i++) {
            if (graph.equals(names[i])) {
                buts[i].setForeground(new Color(37, 99, 235));
                buts[i].setFont(new Font("Dialog", Font.BOLD, 12));
            } else {
                buts[i].setForeground(Color.GRAY);
                buts[i].setFont(new Font("Dialog", Font.PLAIN, 12));
            }
        }
    }

    public double uiScale() {
        return Math.min(getWidth() / 1800.0, getHeight() / 1000.0);
    }

    @Override
    public void doLayout() {
        double s = uiScale();
        if (s <= 0) return;
        for (Component c : getComponents()) {
            JComponent jc = (JComponent) c;
            if (jc.getClientProperty("baseBounds") == null) jc.putClientProperty("baseBounds", jc.getBounds());
            Rectangle b = (Rectangle) jc.getClientProperty("baseBounds");
            jc.setBounds((int) Math.round(b.x * s), (int) Math.round(b.y * s), (int) Math.round(b.width * s), (int) Math.round(b.height * s));
            if (jc instanceof AbstractButton ab) {
                if (ab.getClientProperty("baseMargin") == null) ab.putClientProperty("baseMargin", ab.getMargin());
                Insets bm = (Insets) ab.getClientProperty("baseMargin");
                Insets m = new Insets((int) Math.round(bm.top * s), (int) Math.round(bm.left * s), (int) Math.round(bm.bottom * s), (int) Math.round(bm.right * s));
                if (!m.equals(ab.getMargin())) ab.setMargin(m);
                int gap = (int) Math.round(4 * s);
                if (ab.getIconTextGap() != gap) ab.setIconTextGap(gap);
            }
            if (jc instanceof JCheckBox cb && cb.getClientProperty("scaledIcon") == null && UIManager.getIcon("CheckBox.icon") != null) {
                Icon base = UIManager.getIcon("CheckBox.icon");
                cb.putClientProperty("scaledIcon", true);
                cb.setIcon(new Icon() {
                    public void paintIcon(Component c, Graphics g, int x, int y) {
                        Graphics2D gi = (Graphics2D) g.create();
                        gi.translate(x, y);
                        gi.scale(uiScale(), uiScale());
                        base.paintIcon(c, gi, 0, 0);
                        gi.dispose();
                    }

                    public int getIconWidth() {
                        return (int) Math.round(base.getIconWidth() * uiScale());
                    }

                    public int getIconHeight() {
                        return (int) Math.round(base.getIconHeight() * uiScale());
                    }
                });
            }
            float size = (float) (12 * s);
            String text = (jc instanceof AbstractButton ab) ? ab.getText() : (jc instanceof JTextField tf) ? tf.getText() : null;
            if (text != null && jc.getFont() != null) {
                int other = (jc instanceof AbstractButton) ? jc.getPreferredSize().width - jc.getFontMetrics(jc.getFont()).stringWidth(text) : jc.getInsets().left + jc.getInsets().right + 2;
                while (size > 2 && other + jc.getFontMetrics(jc.getFont().deriveFont(size)).stringWidth(text) + 1 > jc.getWidth()) size -= 0.5f;
            }
            if (jc.getFont() != null && jc.getFont().getSize2D() != size) jc.setFont(jc.getFont().deriveFont(size));
        }
    }

    public void arrow(Graphics2D g2, double xa, double ya, double xb, double yb, Color c) {
        int x1 = (int) (xa * scalar + 12), y1 = (int) (900 - ya * scalar - 12), x2 = (int) (xb * scalar + 12), y2 = (int) (900 - yb * scalar - 12);
        if (Math.hypot(x2 - x1, y2 - y1) < 3 || Math.hypot(x2 - x1, y2 - y1) > 800) return;
        g2.setColor(c);
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawLine(x1, y1, x2, y2);

        double ang = Math.atan2(y2 - y1, x2 - x1);
        int alen = 5;
        g2.drawLine(x2, y2, (int) (x2 - alen * Math.cos(ang - Math.PI / 6)), (int) (y2 - alen * Math.sin(ang - Math.PI / 6)));
        g2.drawLine(x2, y2, (int) (x2 - alen * Math.cos(ang + Math.PI / 6)), (int) (y2 - alen * Math.sin(ang + Math.PI / 6)));
        g2.setStroke(new BasicStroke(2));
        g2.setColor(Color.BLACK);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.scale(uiScale(), uiScale());

        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, 1800, 1000);
        g2.setClip(0, 0, 902, 1000);

        g2.setColor(new Color(0, 200, 100));
        g2.setFont(new Font("Dialog", Font.BOLD, 12));
        g2.drawString("(scaled 0.4x)", 820, 150);

        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(2));
        g2.drawLine(0, 900, 900, 900);
        g2.drawLine(900, 0, 900, 1000);

        g2.drawString("x (m)", 22, 915);
        g2.drawString("y (m)", 70, 915);
        g2.drawString("v (m/s)", 115, 915);
        g2.drawString("ang (deg)", 160, 915);
        g2.drawString("m (kg)", 217, 915);
        g2.drawString("k (drag)", 264, 915);

        g2.drawString("Simulation Speed: ", 575, 940);
        g2.drawString("0.25x", 680, 915);
        g2.drawString("0.5x", 740, 915);
        g2.drawString("0.75x", 800, 915);
        g2.drawString("1x", 865, 915);

        double showx = obj.x, showy = obj.y,
                showv = obj.getSpeed(), showvx = obj.vx, showvy = obj.vy,
                showa = (hist.isEmpty()) ? 0 : hist.getLast()[5], showax = (hist.isEmpty()) ? 0 : hist.getLast()[3], showay = (hist.isEmpty()) ? 0 : hist.getLast()[4],
                showke = obj.getKE(), showug = obj.getUG(), showthm = therm;
        int cursorx = (int) (950 + cursortime * pixPerSec - passedPix);
        if (!timer.isRunning() && !hist.isEmpty()) {
            double[] frame = hist.getLast();
            for (double[] h : hist) {
                if (h[11] >= cursortime) {
                    frame = h;
                    break;
                }
            }
            showvx = frame[0];
            showvy = frame[1];
            showv = frame[2];
            showax = frame[3];
            showay = frame[4];
            showa = frame[5];
            showug = frame[6];
            showke = frame[7];
            showthm = frame[8];
            showx = frame[9];
            showy = frame[10];
        }

        g2.setColor(Color.BLUE);
        g2.fillOval((int) (showx * scalar), (int) (900 - showy * scalar - 24), 24, 24);

        g2.setColor(Color.BLACK);
        g2.setFont(new Font("Monospaced", Font.BOLD, 18));
        double te = showke + showug + showthm;
        g2.drawString(String.format("Speed:   %.1f m/s", showv), 20, 30);
        g2.drawString(String.format("Accel:   %.1f m/s^2", showa), 20, 50);
        g2.drawString(String.format("KE:      %.1f J", showke), 20, 70);
        g2.drawString(String.format("UG:      %.1f J", showug), 20, 90);
        g2.drawString(String.format("Therm E: %.1f J", showthm), 20, 110);
        g2.drawString(String.format("Total E: %.1f J", te), 20, 130);

        Color UG = new Color(0, 200, 100);
        Color KE = new Color(180, 50, 255);
        Color THERM = new Color(255, 100, 0);
        Color X = new Color(255, 0, 0);
        Color Y = new Color(170, 170, 170);
        Color TOT = new Color(255, 130, 0);

        if (vArrow.isSelected()) {
            Color v = new Color(0, 50, 255);
            arrow(g2, showx, showy, showx + showvx, showy, v);
            arrow(g2, showx, showy, showx, showy + showvy, v);
            arrow(g2, showx, showy, showx + showvx, showy + showvy, v);
        }

        if (aArrow.isSelected()) {
            Color a = new Color(255, 0, 0);
            arrow(g2, showx, showy, showx + showax, showy, a);
            arrow(g2, showx, showy, showx, showy + showay, a);
            arrow(g2, showx, showy, showx + showax, showy + showay, a);
        }

        if (fArrow.isSelected()) {
            Color f = new Color(0, 200, 100);
            arrow(g2, showx, showy, showx, showy - obj.m * 9.81 * 0.4, f);
            arrow(g2, showx, showy, showx - obj.drag * showv * showvx * 0.4, showy - obj.drag * showv * showvy * 0.4, f);
            arrow(g2, showx, showy, showx + showax * obj.m * 0.4, showy + showay * obj.m * 0.4, f);
        }

        g2.setClip(0, 0, 1800, 1800);

        if (graph.equals("")) {
            g2.setFont(new Font("Monospaced", Font.BOLD, 40));
            g2.drawString("Select a graph", 970, 500);
        }

        if (graph.equals("energy")) {
            g2.setFont(new Font("Monospaced", Font.BOLD, 18));
            g2.drawLine(950, 80, 950, 930);
            g2.drawLine(950, 930, 1750, 930);

            g2.setColor(UG);
            g2.drawString("UG", 950, 60);

            g2.setColor(KE);
            g2.drawString("KE", 990, 60);

            g2.setColor(THERM);
            g2.drawString("THERM", 1030, 60);

            for (int i = 0; i < hist.size() - 1; i++) {
                double[] a = hist.get(i), b = hist.get(i + 1);
                int x1 = (int) (950 + a[11] * pixPerSec - passedPix), x2 = (int) (950 + b[11] * pixPerSec - passedPix);
                if (x2 <= 950 || x1 >= 1750) continue;

                g2.setColor(UG);
                g2.drawLine(x1, (int) (930 - a[6] / te * 850), x2, (int) (930 - b[6] / te * 850));

                g2.setColor(KE);
                g2.drawLine(x1, (int) (930 - a[7] / te * 850), x2, (int) (930 - b[7] / te * 850));

                g2.setColor(THERM);
                g2.drawLine(x1, (int) (930 - a[8] / te * 850), x2, (int) (930 - b[8] / te * 850));
            }
        }

        if (graph.equals("kine")) {
            g2.drawLine(950, 50, 950, 450);
            g2.drawLine(950, 250, 1750, 250);
            g2.drawLine(950, 530, 950, 930);
            g2.drawLine(950, 730, 1750, 730);

            g2.setColor(X);
            g2.drawString("VX", 950, 470);
            g2.drawString("AX", 950, 520);

            g2.setColor(Y);
            g2.drawString("VY", 990, 470);
            g2.drawString("AY", 990, 520);

            g2.setColor(TOT);
            g2.drawString("V", 1030, 470);
            g2.drawString("A", 1030, 520);

            for (int i = 0; i < hist.size() - 1; i++) {
                double[] a = hist.get(i), b = hist.get(i + 1);
                int x1 = (int) (950 + a[11] * pixPerSec - passedPix), x2 = (int) (950 + b[11] * pixPerSec - passedPix);
                if (x2 < 950 || x1 > 1750) continue;

                g2.setColor(X);
                g2.drawLine(x1, (int) (250 - a[0] / vmax * 200), x2, (int) (250 - b[0] / vmax * 200));
                g2.drawLine(x1, Math.max(530, Math.min((int) (730 - a[3] / amax * 200), 930)), x2, Math.max(530, Math.min((int) (730 - b[3] / amax * 200), 930)));

                g2.setColor(Y);
                g2.drawLine(x1, (int) (250 - a[1] / vmax * 200), x2, (int) (250 - b[1] / vmax * 200));
                g2.drawLine(x1, Math.max(530, Math.min((int) (730 - a[4] / amax * 200), 930)), x2, Math.max(530, Math.min((int) (730 - b[4] / amax * 200), 930)));

                g2.setColor(TOT);
                g2.drawLine(x1, (int) (250 - a[2] / vmax * 200), x2, (int) (250 - b[2] / vmax * 200));
                g2.drawLine(x1, Math.max(530, Math.min((int) (730 - a[5] / amax * 200), 930)), x2, Math.max(530, Math.min((int) (730 - b[5] / amax * 200), 930)));
            }
        }

        if (graph.equals("force")) {
            g2.drawLine(950, 80, 950, 930);
            g2.drawLine(950, 505, 1750, 505);

            g2.setColor(X);
            g2.drawString("FX", 950, 60);

            g2.setColor(Y);
            g2.drawString("FY", 990, 60);

            g2.setColor(TOT);
            g2.drawString("F", 1030, 60);

            for (int i = 0; i < hist.size() - 1; i++) {
                double[] a = hist.get(i), b = hist.get(i + 1);
                int x1 = (int) (950 + a[11] * pixPerSec - passedPix), x2 = (int) (950 + b[11] * pixPerSec - passedPix);
                if (x2 < 950 || x1 > 1750) continue;

                g2.setColor(X);
                g2.drawLine(x1, Math.max(80, Math.min((int) (505 - a[3] * obj.m / fmax * 425), 930)), x2, Math.max(80, Math.min((int) (505 - b[3] * obj.m / fmax * 425), 930)));

                g2.setColor(Y);
                g2.drawLine(x1, Math.max(80, Math.min((int) (505 - a[4] * obj.m / fmax * 425), 930)), x2, Math.max(80, Math.min((int) (505 - b[4] * obj.m / fmax * 425), 930)));

                g2.setColor(TOT);
                g2.drawLine(x1, Math.max(80, Math.min((int) (505 - a[5] * obj.m / fmax * 425), 930)), x2, Math.max(80, Math.min((int) (505 - b[5] * obj.m / fmax * 425), 930)));
            }
        }

        if (!graph.equals("") && !hist.isEmpty()) {
            cursorx = Math.max(950, Math.min(cursorx, 1750));
            g2.setColor(new Color(37, 99, 235));
            g2.drawLine(cursorx, 50, cursorx, 930);
            g2.fillOval(cursorx - 6, 44, 12, 12);
        }
        g2.scale(1 / uiScale(), 1 / uiScale());
    }

    public static void main(String[] args) {
        JFrame f = new JFrame("Physics Sim");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        f.setSize(Math.min(1800, screen.width), Math.min(1000, screen.height));
        f.add(new Simul());
        f.setLocationRelativeTo(null);
        f.setVisible(true);
    }
}