import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.*;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * A local timing relay. Logic is shared by interactive play and the deterministic replay.
 */
public class SplitSecond extends JPanel {
    static final int W = 1280, H = 720, X = 413, Y = 358, R = 214, NO_RUN = -1;
    static final double TAU = Math.PI * 2, ROUND = 20, HOLD = 1.5;
    static final Color ink = c(0x101628), white = c(0xf4f5ed), muted = c(0xa4b1c8), green = c(0xadfd70), blue = c(0x7bdcff), orange = c(0xff907c);

    static Color c(int hex) {
        return new Color(hex);
    }

    // high is the session's best final score, or NO_RUN until a round has finished.
    int score, streak, best, high = NO_RUN, hits, tries, turn;
    boolean relay = false, running = false, finished = false, wide = false;
    // hold: seconds the final score stays on screen before any key except Esc is accepted.
    double t = 0, angle = 0, goal = 2, lockout = -1, flash = -1, hold = 0;
    String message = "";
    long clock;
    final Random random = new Random();

    public SplitSecond() {
        setPreferredSize(new Dimension(W, H));
        setBackground(ink);
    }

    double speed() {
        return 2.8 + Math.min(streak, 8) * .21 + t * .032;
    }

    double widthRad() {
        return (wide ? .52 : .34) - Math.min(8, streak) * .012;
    }

    double delta() {
        return Math.atan2(Math.sin(angle - goal), Math.cos(angle - goal));
    }

    void start() {
        t = angle = hold = 0;
        goal = 2;
        score = streak = hits = best = tries = turn = 0;
        lockout = flash = -1;
        running = true;
        finished = false;
        clock = System.nanoTime();
    }

    void step(double seconds) {
        if (!running) {
            hold = Math.max(0, hold - Math.max(0, seconds));
            return;
        }
        double advance = Math.min(ROUND - t, Math.max(0, seconds));
        angle = (angle + speed() * advance) % TAU;
        t += advance;
        if (t >= ROUND) {
            running = false;
            finished = true;
            high = Math.max(high, score);
            hold = HOLD;
        }
    }

    // Hits only. Clicks, F and J never start a round, so a late press keeps the score screen.
    void press(int side) {
        if (!running || t < lockout || (relay && side != turn)) return;
        double gap = delta();
        tries++;
        flash = t;
        lockout = t + .18;
        if (Math.abs(gap) <= widthRad()) {
            streak++;
            hits++;
            best = Math.max(best, streak);
            boolean perfect = Math.abs(gap) < .09;
            int points = (perfect ? 150 : 100) + Math.min(streak - 1, 8) * 20;
            score += points;
            message = (perfect ? "CENTER  +" : "CLEAN  +") + points;
            goal = (angle + 1.68 + random.nextDouble() * 2.45) % TAU;
            if (relay) turn = 1 - turn;
        } else {
            streak = 0;
            message = gap < 0 ? "TOO SOON" : "TOO LATE";
            lockout = t + .38;
        }
    }

    void reset() {
        running = finished = false;
        angle = t = hold = 0;
        goal = 2;
        score = streak = best = hits = tries = turn = 0;
        flash = -1;
    }

    void control(int key) {
        if (key == KeyEvent.VK_ESCAPE) {
            reset();
            return;
        }
        if (!running) {
            if (hold > 0) return;
            if (key == KeyEvent.VK_M || key == KeyEvent.VK_W) {
                if (key == KeyEvent.VK_M) relay = !relay;
                else wide = !wide;
                high = NO_RUN;
                reset();
            } else if (key == KeyEvent.VK_SPACE || key == KeyEvent.VK_ENTER) start();
            return;
        }
        if (key == KeyEvent.VK_SPACE && !relay) press(0);
        if (key == KeyEvent.VK_F) press(0);
        if (key == KeyEvent.VK_J) press(1);
    }

    static String plural(int n, String noun) {
        return n + " " + noun + (n == 1 ? "" : "s");
    }

    String bestText() {
        return high == NO_RUN ? "\u2014" : String.valueOf(high);
    }

    String report() {
        return plural(hits, "hit") + " in " + plural(tries, "attempt");
    }

    static void label(Graphics2D g,String s, int x, int y, int size, Color color, boolean center) {
        g.setColor(color);
        g.setFont(new Font("SansSerif", Font.BOLD, size));
        g.drawString(s, center ? x - g.getFontMetrics().stringWidth(s) / 2 : x, y);
    }

    static void line(Graphics2D g, double theta, double a, double b, int w, Color col) {
        g.setColor(col);
        g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(X + a * Math.sin(theta), Y - a * Math.cos(theta), X + b * Math.sin(theta), Y - b * Math.cos(theta)));
    }

    void draw(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, c(0x182840), W, H, c(0x080e1b)));
        g.fillRect(0, 0, W, H);
        for (int i = 12; i < W; i += 30)
            for (int j = 12; j < H; j += 30) {
                g.setColor(c(0x2b384e));
                g.fillRect(i, j, 2, 2);
            }
        Color active = relay && turn == 1 ? blue : green;
        label(g, "//  SPLIT SECOND", 48, 53, 27, white, false);
        label(g, (relay ? "TWO PLAYER RELAY" : "SOLO RUN") + "    /    " + (wide ? "WIDE" : "STANDARD"), 810, 53, 18, active, false);
        g.setColor(c(0x0a1323));
        g.fillOval(X - R - 23, Y - R - 23, 2 * R + 46, 2 * R + 46);
        for (int i = 0; i < 120; i++)
            line(g, TAU * i / 120, R + 32, R + (i % 5 == 0 ? 49 : 38), i % 5 == 0 ? 3 : 2, c(0x52617a));
        g.setColor(c(0x263754));
        g.setStroke(new BasicStroke(34));
        g.drawOval(X - R, Y - R, R * 2, R * 2);
        g.setColor(active);
        g.setStroke(new BasicStroke(34, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(X - R, Y - R, 2 * R, 2 * R, 90 - Math.toDegrees(goal + widthRad()), Math.toDegrees(2 * widthRad()), Arc2D.OPEN));
        line(g, goal, R - 16, R + 16, 3, ink);
        for (int i = 20; i >= 0; i--)
            line(g, angle - i * .024, R - 2, R + 2, Math.max(2, 19 - i), new Color(252, 251, 242, 240 - i * 11));
        line(g, angle, R - 26, R + 26, 8, white);
        label(g, finished ? "FINAL SCORE" : running ? "TIME LEFT" : "READY", X, Y - 73, 18, muted, true);
        label(g, finished ? "" + score : running ? String.format(java.util.Locale.ROOT, "%.1f", ROUND - t) : "20s", X, Y + 15, 73, white, true);
        boolean feedback = t - flash < .43 && !finished;
        String prompt = feedback ? message : finished ? (hold > 0 ? "ROUND OVER" : "SPACE TO PLAY AGAIN") : running ? (relay ? (turn == 0 ? "F  /  LEFT" : "J  /  RIGHT") : "SPACE") : "PRESS SPACE";
        label(g, prompt, X, Y + 80, 24, feedback && streak == 0 ? orange : finished && hold > 0 ? muted : active, true);
        g.setColor(c(0x1e2d45));
        g.fillRoundRect(766, 96, 455, 500, 30, 30);
        label(g, "SCORE", 809, 151, 18, muted, false);
        label(g, String.format("%05d", score), 803, 236, 85, white, false);
        label(g, "STREAK", 810, 292, 17, muted, false);
        label(g, "BEST RUN", 1010, 292, 17, muted, false);
        label(g, "x" + streak, 810, 351, 47, active, false);
        label(g, bestText(), 1010, 351, 47, high == NO_RUN ? muted : white, false);
        g.setColor(c(0x42516c));
        g.fillRect(808, 386, 370, 2);
        label(g, finished ? "ROUND REPORT" : relay ? "PASS THE BEAT" : "CATCH THE ARC", 810, 439, 23, active, false);
        String[] tips = finished ? new String[]{report(),"Longest chain   " + best, hold > 0 ? "Hands off for a moment" : "Space or Enter to play again"} :
                new String[]{"Press as the line enters the arc.", relay ? "Alternate F and J after a hit." : "Hit the center for extra points.", "Misses break your chain."};
        for (int i = 0; i < 3; i++) label(g, tips[i], 810, 481 + 34 * i, 19, white, false);
        g.setColor(c(0x364864));
        g.fillRoundRect(48, 640, 1174, 6, 6, 6);
        g.setColor(active);
        g.fillRoundRect(48, 640, (int) (1174 * (1 - t / ROUND)), 6, 6, 6);
        label(g, running ? (relay ? "F    LEFT PLAYER             J    RIGHT PLAYER" : "SPACE   /   CLICK    HIT") : hold > 0 ? "" : "SPACE    START           M    SWITCH MODE           W    TARGET WIDTH", 48, 690, 17, muted, false);
        label(g, "ESC    RESET", 1090, 690, 17, muted, false);
    }

    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        double scale = Math.min(getWidth() / (double) W, getHeight() / (double) H);
        g.translate((getWidth() - W * scale) / 2, (getHeight() - H * scale) / 2);
        g.scale(scale, scale);
        draw(g);
        g.dispose();
    }

    void open() {
        JFrame f = new JFrame("Split Second");
        f.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        f.add(this);
        f.pack();
        f.setLocationRelativeTo(null);
        f.setVisible(true);
        f.addKeyListener(new KeyAdapter() {
            final java.util.Set<Integer> down = new java.util.HashSet<>();

            public void keyPressed(KeyEvent e) {
                if (down.add(e.getKeyCode())) control(e.getKeyCode());
            }

            public void keyReleased(KeyEvent e) {
                down.remove(e.getKeyCode());
            }
        });
        addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                press(e.getX() < getWidth() / 2 ? 0 : 1);
            }
        });
        new Timer(12, e -> {
            long now = System.nanoTime();
            step((now - clock) / 1e9);
            clock = now;
            repaint();
        }).start();
    }

    void verify() {
        control(KeyEvent.VK_M);
        assert relay;
        control(KeyEvent.VK_SPACE);
        assert running;
        angle = goal;
        press(1);
        assert tries == 0;
        press(0);
        assert score == 150 && turn == 1;
        press(1);
        assert tries == 1;
        step(.5);
        angle = goal + 1;
        press(1);
        assert streak == 0 && turn == 1;
        step(25);
        assert !running && high == 150 && finished;
        reset();
        assert high == 150 && t == 0;
        control(KeyEvent.VK_W);
        assert wide && high == NO_RUN;
        goal = .01;
        angle = TAU - .01;
        assert Math.abs(delta()) < .03;
        System.out.println("Relay, cooldown, miss, timer, best score, reset, wide mode and wrap passed");
    }

    void verifyBooth() {
        assert bestText().equals("\u2014");
        press(0);
        control(KeyEvent.VK_F);
        control(KeyEvent.VK_J);
        assert !running;
        control(KeyEvent.VK_ENTER);
        assert running && bestText().equals("\u2014");
        angle = goal;
        press(0);
        assert report().equals("1 hit in 1 attempt");
        step(ROUND);
        int last = score;
        assert finished && !running && hold > 0 && bestText().equals(String.valueOf(last));
        for (int key : new int[]{KeyEvent.VK_SPACE, KeyEvent.VK_ENTER, KeyEvent.VK_F, KeyEvent.VK_J, KeyEvent.VK_M, KeyEvent.VK_W})
            control(key);
        press(0);
        step(1);
        control(KeyEvent.VK_SPACE);
        assert finished && !running && !relay && !wide && score == last;
        step(.6);
        press(0);
        control(KeyEvent.VK_F);
        control(KeyEvent.VK_J);
        assert finished && !running;
        control(KeyEvent.VK_SPACE);
        assert running && !finished && score == 0 && high == last;
        step(ROUND);
        control(KeyEvent.VK_ESCAPE);
        assert !finished && hold == 0;
        control(KeyEvent.VK_SPACE);
        assert running && report().equals("0 hits in 0 attempts");
        hits = 2;
        tries = 3;
        assert report().equals("2 hits in 3 attempts");
        reset();
        control(KeyEvent.VK_M);
        assert relay && bestText().equals("\u2014");
        System.out.println("Score screen hold, Space or Enter start, report wording and best run dash passed");
    }

    void demo() throws IOException {
        random.setSeed(25);
        control(KeyEvent.VK_M);
        BufferedImage frame = new BufferedImage(W, H, BufferedImage.TYPE_3BYTE_BGR);
        int last = -50;
        for (int i = 0; i < 27 * 24; i++) {
            if (i == 72) control(KeyEvent.VK_SPACE);
            step(1. / 24);
            if (running) {
                double aim = hits % 4 == 1 ? -.18 : 0;
                if (i == 230 || (Math.abs(delta() - aim) < .105 && i - last > 6)) {
                    press(turn);
                    last = i;
                }
            }
            Graphics2D g = frame.createGraphics();
            draw(g);
            label(g, "SCRIPTED REPLAY", 65, 104, 14, muted, false);
            g.dispose();
            if (i == 210) ImageIO.write(frame, "png", new File("SplitSecond.png"));
            System.out.write(((DataBufferByte) frame.getRaster().getDataBuffer()).getData());
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("test")) {
            boolean checked = false;
            assert checked = true;
            if (!checked) throw new IllegalStateException("Run the checks with java -ea so the assertions run.");
            new SplitSecond().verify();
            new SplitSecond().verifyBooth();
        } else if (args.length > 0 && args[0].equals("demo")) new SplitSecond().demo();
        else SwingUtilities.invokeLater(() -> new SplitSecond().open());
    }
}
