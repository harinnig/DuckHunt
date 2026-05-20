import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Simple Duck Hunt style game in a single Java file.
 * - Uses only standard Java (Swing + AWT)
 * - No external images or libraries
 *
 * Controls:
 *  - Move mouse to aim
 *  - Left click to shoot
 *  - R to restart
 *  - P to pause/resume
 *
 * Compile: javac DuckHunt.java
 * Run:     java DuckHunt
 *
 * Author: ChatGPT (example implementation for educational use)
 */
public class DuckHunt {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Duck Hunt - Java");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            GamePanel game = new GamePanel(900, 600);
            frame.setContentPane(game);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            game.start();
        });
    }
}

class GamePanel extends JPanel implements ActionListener, MouseListener, MouseMotionListener, KeyListener {
    private final int width;
    private final int height;
    private final Timer timer;
    private final List<Duck> ducks = new ArrayList<>();
    private final Random rand = new Random();

    // game state
    private int score = 0;
    private int lives = 3;
    private int ammo = 3; // shots before reload (press to auto-replenish on round end)
    private boolean paused = false;
    private boolean gameOver = false;

    // mouse / crosshair
    private int mouseX = -100;
    private int mouseY = -100;

    // spawn control
    private int spawnTimer = 0;
    private int spawnDelay = 90; // 90 ticks ~1.5s at 60 FPS

    // UI fonts
    private final Font uiFont = new Font("SansSerif", Font.BOLD, 16);
    private final Font bigFont = new Font("SansSerif", Font.BOLD, 36);

    public GamePanel(int w, int h) {
        this.width = w;
        this.height = h;
        setPreferredSize(new Dimension(width, height));
        setBackground(new Color(135, 206, 235)); // sky blue

        timer = new Timer(16, this); // ~60 FPS
        addMouseListener(this);
        addMouseMotionListener(this);
        setFocusable(true);
        addKeyListener(this);
    }

    public void start() {
        resetGame();
        timer.start();
    }

    private void resetGame() {
        ducks.clear();
        score = 0;
        lives = 3;
        ammo = 3;
        paused = false;
        gameOver = false;
        spawnTimer = 0;
        spawnDelay = 90;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (paused || gameOver) {
            repaint();
            return;
        }

        // update ducks
        Iterator<Duck> it = ducks.iterator();
        while (it.hasNext()) {
            Duck d = it.next();
            d.update();

            // if duck flew off screen (escaped)
            if (d.escaped(width, height)) {
                it.remove();
                if (!d.isHit()) {
                    lives--;
                    if (lives <= 0) {
                        gameOver = true;
                    }
                }
            }
        }

        // spawn control
        spawnTimer++;
        if (spawnTimer >= spawnDelay) {
            spawnTimer = 0;
            spawnDuck();

            // as score increases, reduce spawn delay to increase difficulty
            spawnDelay = Math.max(30, 90 - score / 3);
        }

        repaint();
    }

    private void spawnDuck() {
        // spawn from left or right, slightly above ground
        boolean fromLeft = rand.nextBoolean();
        int y = 80 + rand.nextInt(height - 160);
        double speedX = 2 + rand.nextDouble() * (1.0 + score / 20.0); // speed increases with score
        if (!fromLeft) speedX = -speedX;
        double wobble = (rand.nextDouble() - 0.5) * 1.4;
        Duck d = new Duck(fromLeft ? -40 : width + 40, y, speedX, wobble);
        ducks.add(d);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        // enable antialiasing
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // draw ground
        g2.setColor(new Color(34, 139, 34)); // forest green
        g2.fillRect(0, height - 80, width, 80);

        // draw some clouds
        drawCloud(g2, 120, 80);
        drawCloud(g2, 320, 50);
        drawCloud(g2, 600, 95);

        // draw ducks
        for (Duck d : ducks) {
            d.draw(g2);
        }

        // draw UI
        g2.setFont(uiFont);
        g2.setColor(Color.BLACK);
        g2.drawString("Score: " + score, 12, 22);
        g2.drawString("Lives: " + lives, 12, 44);
        g2.drawString("Ammo: " + ammo, 12, 66);
        g2.drawString("Pause (P)  Restart (R)", 12, 88);

        if (paused) {
            drawCenteredString(g2, "PAUSED", bigFont, new Rectangle(0, 0, width, height));
        }

        if (gameOver) {
            drawCenteredString(g2, "GAME OVER\nScore: " + score, bigFont, new Rectangle(0, 0, width, height));
            g2.setFont(uiFont);
            drawCenteredString(g2, "Press R to restart", uiFont, new Rectangle(0, height / 2 + 50, width, 40));
        }

        // draw crosshair
        drawCrosshair(g2, mouseX, mouseY);

        g2.dispose();
    }

    private void drawCloud(Graphics2D g2, int x, int y) {
        g2.setColor(Color.WHITE);
        g2.fillOval(x - 40, y - 10, 80, 40);
        g2.fillOval(x - 10, y - 20, 60, 50);
        g2.fillOval(x + 20, y - 10, 60, 40);
    }

    private void drawCrosshair(Graphics2D g2, int x, int y) {
        g2.setStroke(new BasicStroke(2f));
        // outer circle
        g2.setColor(new Color(0, 0, 0, 160));
        g2.drawOval(x - 18, y - 18, 36, 36);
        // inner cross
        g2.drawLine(x - 10, y, x + 10, y);
        g2.drawLine(x, y - 10, x, y + 10);
        // small center
        g2.fillOval(x - 3, y - 3, 6, 6);
    }

    private void drawCenteredString(Graphics2D g2, String text, Font font, Rectangle rect) {
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics(font);
        String[] lines = text.split("\\n");
        int totalHeight = metrics.getHeight() * lines.length;
        int startY = rect.y + (rect.height - totalHeight) / 2 + metrics.getAscent();
        g2.setColor(Color.BLACK);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int x = rect.x + (rect.width - metrics.stringWidth(line)) / 2;
            int y = startY + i * metrics.getHeight();
            g2.drawString(line, x, y);
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (gameOver) return;
        if (paused) return;

        if (e.getButton() == MouseEvent.BUTTON1) {
            if (ammo <= 0) return; // no ammo
            ammo--;
            boolean hitSomething = false;
            // check from top-most duck to bottom-most (reverse order)
            for (int i = ducks.size() - 1; i >= 0; i--) {
                Duck d = ducks.get(i);
                if (!d.isHit() && d.contains(e.getX(), e.getY())) {
                    d.hit();
                    hitSomething = true;
                    score += 10;
                    break; // one shot hits at most one duck
                }
            }

            if (!hitSomething) {
                // penalty for miss? small -2 points
                score = Math.max(0, score - 2);
            }

            // if no ducks alive and ammo finished, auto reload after a short delay
            if (ammo == 0) {
                // simple reload mechanic: give one more second by scheduling reload on Swing thread
                Timer reloadT = new Timer(700, ev -> {
                    ammo = 3;
                    ((Timer) ev.getSource()).stop();
                });
                reloadT.setRepeats(false);
                reloadT.start();
            }
        }
    }

    @Override
    public void mousePressed(MouseEvent e) {
    }

    @Override
    public void mouseReleased(MouseEvent e) {
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    @Override
    public void mouseExited(MouseEvent e) {
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        mouseMoved(e);
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
        // keep crosshair inside panel
        mouseX = Math.max(0, Math.min(width, mouseX));
        mouseY = Math.max(0, Math.min(height, mouseY));
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int kc = e.getKeyCode();
        if (kc == KeyEvent.VK_P) {
            paused = !paused;
        } else if (kc == KeyEvent.VK_R) {
            resetGame();
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
    }
}

class Duck {
    private double x, y;
    private double vx, vy;
    private double wobble; // vertical oscillation speed
    private double wobblePhase = 0;
    private int width = 48;
    private int height = 36;
    private boolean hit = false;
    private int fallTimer = 0;
    private final Random rand = new Random();

    public Duck(double x, double y, double vx, double wobble) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.wobble = wobble;
        this.vy = (rand.nextDouble() - 0.5) * 0.3; // small vertical drift
    }

    public void update() {
        if (hit) {
            // fall down when hit
            fallTimer++;
            vy += 0.25; // gravity
            y += vy;
            x += vx * 0.5; // slower horizontal when falling
            return;
        }

        // flying logic
        wobblePhase += 0.1;
        y += Math.sin(wobblePhase) * wobble;
        x += vx;

        // slight random vertical nudges
        if (rand.nextDouble() < 0.01) {
            vy = (rand.nextDouble() - 0.5) * 1.2;
        }
        y += vy;
    }

    public void draw(Graphics2D g2) {
        // draw body
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);

        // shadow
        g2.setColor(new Color(0, 0, 0, 60));
        g2.fillOval(ix - width / 2, iy + height / 2 + 4, width, 10);

        // if hit, change color and draw falling
        if (hit) {
            g2.setColor(new Color(120, 40, 40)); // dark red when hit
        } else {
            g2.setColor(new Color(255, 200, 20)); // yellowish body
        }

        // body
        g2.fillOval(ix - width / 2, iy - height / 2, width, height);
        // head
        g2.fillOval(ix + (vx > 0 ? 8 : -20), iy - 8, 22, 18);

        // beak
        g2.setColor(new Color(255, 160, 30));
        int bx = ix + (vx > 0 ? 26 : -30);
        g2.fillPolygon(new int[]{bx, bx + (vx > 0 ? 10 : -10), bx}, new int[]{iy - 2, iy - 6, iy + 6}, 3);

        // wing (simple flapping effect)
        float flap = (float) (Math.sin(wobblePhase * 2) * 6);
        int wingY = iy - 6 + (int) flap;
        g2.setColor(new Color(90, 60, 40));
        g2.fillOval(ix - 6, wingY - 10, 36, 20);

        // eye
        g2.setColor(Color.WHITE);
        int ex = ix + (vx > 0 ? 16 : -4);
        g2.fillOval(ex, iy - 8, 6, 6);
        g2.setColor(Color.BLACK);
        g2.fillOval(ex + 2, iy - 6, 2, 2);
    }

    public boolean contains(int mx, int my) {
        // simple ellipse collision
        double dx = mx - x;
        double dy = my - y;
        double rx = width / 2.0;
        double ry = height / 2.0;
        return (dx * dx) / (rx * rx) + (dy * dy) / (ry * ry) <= 1.0;
    }

    public void hit() {
        hit = true;
        // give a small initial upward knock when hit
        vy = -2 - rand.nextDouble() * 1;

    }

    public boolean isHit() {
        return hit;
    }

    public boolean escaped(int panelW, int panelH) {
        // if falling below ground or moved far off screen
        if (hit && y > panelH + 100) return true;
        return x < -120 || x > panelW + 120;
    }

    public void setFallTimer(int fallTimer) {
        this.fallTimer = fallTimer;
    }
}
