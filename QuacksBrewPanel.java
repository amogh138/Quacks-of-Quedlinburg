import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;


public class QuacksBrewPanel extends JPanel implements MouseListener {
    private Game game;
    private BufferedImage background, board, rPot, bPot, gPot, yPot;
    private BufferedImage blueFlask, blueRattail, bDrop, greenFlask, greenRattail, gDrop, redFlask, redRattail, rDrop, yellowFlask, yellowRattail, yDrop;
    private int numPlayers = 4;
    private int[] xSpots;
    private int[] ySpots;
    private int lastFortunePopupRound = -1;
    private int lastFortunePopupCard = -1;

    // Visible (non-transparent) part of each pot picture, so chips line up with the artwork
    private final Map<BufferedImage, Rectangle> contentBounds = new IdentityHashMap<>();

    // Chip pictures, looked up once per colour+value (null = no picture found, a plain disc is drawn instead)
    private final Map<String, BufferedImage> chipImageCache = new HashMap<>();

    // Spot centres fitted to each particular pot picture, in that picture's own pixels (fitted once per run)
    private static final Map<String, double[][]> FITTED_SPOTS = new HashMap<>();

    // The resolution the layout was designed on. Only used to turn design numbers into fractions.
    private static final double DESIGN_W = 3024.0;
    private static final double DESIGN_H = 1964.0;

    private static Rectangle2D.Double rel(double x, double y, double w, double h) {
        return new Rectangle2D.Double(x / DESIGN_W, y / DESIGN_H, w / DESIGN_W, h / DESIGN_H);
    }

    // Bars
    private static final Rectangle2D.Double HEADER_BAR  = rel(0, 0, 3024, 70);
    private static final Rectangle2D.Double MESSAGE_BAR = rel(0, 1904, 3024, 60);

    // One cell per player for the pot grid: player 1 top-left, 2 top-right, 3 bottom-left, 4 bottom-right
    private static final Rectangle2D.Double[] POT_CELLS = {
        rel(30, 90, 1120, 890),
        rel(1170, 90, 1120, 890),
        rel(30, 1000, 1120, 890),
        rel(1170, 1000, 1120, 890)
    };

    // Right margin
    private static final Rectangle2D.Double CARD_BOX       = rel(2330, 100, 664, 700);
    private static final Rectangle2D.Double SCOREBOARD     = rel(2330, 830, 664, 300);
    private static final Rectangle2D.Double DRAW_BTN         = rel(2330, 1150, 664, 130);
    private static final Rectangle2D.Double STOP_BTN         = rel(2330, 1290, 664, 130);
    private static final Rectangle2D.Double DRAW_ALL_BTN     = rel(2330, 1430, 664, 130);
    private static final Rectangle2D.Double FLASK_BTN        = rel(2330, 1570, 664, 130);
    private static final Rectangle2D.Double WELL_STIRRED_BTN = rel(2330, 1710, 664, 130);

    // "Pot exploded" dialog, centred over the pot grid
    private static final Rectangle2D.Double CHOICE_BOX     = rel(710, 830, 900, 330);
    private static final Rectangle2D.Double COINS_BTN      = rel(760, 970, 380, 150);
    private static final Rectangle2D.Double POINTS_BTN     = rel(1180, 970, 380, 150);

    // Game over box, centred on the screen
    private static final Rectangle2D.Double GAME_OVER_BOX  = rel(492, 622, 2040, 720);
        // Fortune card explanation box, centered over the game
    private static final Rectangle2D.Double FORTUNE_BOX =
            rel(600, 500, 1824, 900);

    private static final Rectangle2D.Double FORTUNE_CONTINUE_BTN =
            rel(1260, 1170, 504, 140);

    private boolean fortuneNoticeVisible = false;
    private boolean diceResultVisible = false;
    private final java.util.Map<String, BufferedImage> dieImages = new java.util.HashMap<>();

    // Font heights, as a fraction of the drawing-area height
    private static final double FONT_SMALL  = 0.016;
    private static final double FONT_MEDIUM = 0.022;
    private static final double FONT_LARGE  = 0.030;
    private static final double FONT_TITLE  = 0.042;
    private static final double TEXT_PAD    = 0.007;   // fraction of drawing-area width

    private static final Color ORANGE = new Color(255, 140, 0);

    // The fortune card drawn on the previous screen, shown in the card box
    private BufferedImage fortuneCardImage;

    // Called once when brewing is over and the game has moved on to the buying phase
    private Runnable onBrewingFinished;
    private boolean brewingFinishedSent = false;


    // Centre of each of the 54 green spots (space 0 in the middle, spiralling out to space 53).
    // Measured on the pot artwork by aligning all the blobs to one shared template, so each chip sits exactly on its
    // blob. x is a fraction of the artwork's visible WIDTH and y a fraction of its visible HEIGHT, so the spots stay
    // right even if the picture is stretched. (The very last space has no blob: it sits between its "35" and its tile.)
    private static final double[][] POT_SPOTS = {
        {0.4600, 0.3794}, {0.5351, 0.4096}, {0.5865, 0.3521},
        {0.5424, 0.2835}, {0.4636, 0.2723}, {0.3886, 0.2999},
        {0.3475, 0.3655}, {0.3722, 0.4464}, {0.4391, 0.4982},
        {0.5209, 0.5076}, {0.5979, 0.4832}, {0.6621, 0.4325},
        {0.6854, 0.3524}, {0.6622, 0.2717}, {0.6040, 0.2104},
        {0.5266, 0.1834}, {0.4472, 0.1854}, {0.3719, 0.2059},
        {0.3074, 0.2485}, {0.2671, 0.3159}, {0.2569, 0.3981},
        {0.2823, 0.4811}, {0.3385, 0.5444}, {0.4113, 0.5883},
        {0.4956, 0.6006}, {0.5845, 0.5943}, {0.6615, 0.5600},
        {0.7235, 0.5048}, {0.7614, 0.4264}, {0.7754, 0.3396},
        {0.7547, 0.2566}, {0.7151, 0.1869}, {0.6482, 0.1339},
        {0.5713, 0.1030}, {0.4906, 0.0949}, {0.4095, 0.1046},
        {0.3348, 0.1275}, {0.2693, 0.1698}, {0.2120, 0.2227},
        {0.1782, 0.2934}, {0.1632, 0.3721}, {0.1729, 0.4600},
        {0.2040, 0.5403}, {0.2607, 0.6077}, {0.3299, 0.6574},
        {0.4106, 0.6890}, {0.4982, 0.7024}, {0.5856, 0.6958},
        {0.6716, 0.6686}, {0.7451, 0.6154}, {0.7995, 0.5509},
        {0.8350, 0.4705}, {0.8472, 0.3818}, {0.8306, 0.2424},
    };
        private static final double[][] BLUE_POT_SPOTS = {
        {0.5204, 0.3737}, {0.5920, 0.4067}, {0.6493, 0.3498},
        {0.6126, 0.2787}, {0.5353, 0.2649}, {0.4577, 0.2907},
        {0.4098, 0.3562}, {0.4259, 0.4392}, {0.4870, 0.4939},
        {0.5675, 0.5059}, {0.6468, 0.4834}, {0.7161, 0.4338},
        {0.7477, 0.3531}, {0.7332, 0.2703}, {0.6817, 0.2062},
        {0.6075, 0.1765}, {0.5282, 0.1761}, {0.4510, 0.1947},
        {0.3823, 0.2360}, {0.3350, 0.3033}, {0.3162, 0.3866},
        {0.3327, 0.4717}, {0.3819, 0.5378}, {0.4498, 0.5846},
        {0.5325, 0.5997}, {0.6217, 0.5959}, {0.7020, 0.5634},
        {0.7696, 0.5091}, {0.8156, 0.4306}, {0.8387, 0.3428},
        {0.8269, 0.2578}, {0.7948, 0.1857}, {0.7338, 0.1298},
        {0.6605, 0.0961}, {0.5810, 0.0854}, {0.4992, 0.0928},
        {0.4224, 0.1138}, {0.3527, 0.1549}, {0.2900, 0.2069},
        {0.2489, 0.2778}, {0.2256, 0.3573}, {0.2260, 0.4470},
        {0.2484, 0.5296}, {0.2978, 0.5998}, {0.3614, 0.6524},
        {0.4384, 0.6870}, {0.5243, 0.7032}, {0.6120, 0.6992},
        {0.7005, 0.6741}, {0.7794, 0.6222}, {0.8404, 0.5583},
        {0.8842, 0.4776}, {0.9058, 0.3878}, {0.9040, 0.2456},
    };

    private static final double[][] RED_POT_SPOTS = {
        {0.4560, 0.3788}, {0.5307, 0.4096}, {0.5812, 0.3521},
        {0.5369, 0.2829}, {0.4586, 0.2711}, {0.3845, 0.2984},
        {0.3443, 0.3641}, {0.3695, 0.4456}, {0.4362, 0.4980},
        {0.5174, 0.5080}, {0.5935, 0.4839}, {0.6568, 0.4334},
        {0.6792, 0.3530}, {0.6555, 0.2717}, {0.5973, 0.2098},
        {0.5204, 0.1822}, {0.4417, 0.1837}, {0.3672, 0.2038},
        {0.3036, 0.2463}, {0.2642, 0.3138}, {0.2548, 0.3963},
        {0.2806, 0.4799}, {0.3369, 0.5438}, {0.4094, 0.5884},
        {0.4931, 0.6013}, {0.5812, 0.5955}, {0.6572, 0.5615},
        {0.7182, 0.5064}, {0.7552, 0.4278}, {0.7683, 0.3407},
        {0.7471, 0.2571}, {0.7073, 0.1868}, {0.6405, 0.1332},
        {0.5640, 0.1016}, {0.4840, 0.0930}, {0.4036, 0.1023},
        {0.3298, 0.1248}, {0.2652, 0.1669}, {0.2088, 0.2197},
        {0.1759, 0.2906}, {0.1616, 0.3696}, {0.1720, 0.4580},
        {0.2035, 0.5389}, {0.2602, 0.6070}, {0.3293, 0.6574},
        {0.4095, 0.6896}, {0.4965, 0.7036}, {0.5831, 0.6975},
        {0.6681, 0.6707}, {0.7406, 0.6177}, {0.7940, 0.5532},
        {0.8285, 0.4726}, {0.8399, 0.3835}, {0.8223, 0.2433},
    };

    private static final double[][] YELLOW_POT_SPOTS = {
        {0.5261, 0.3720}, {0.5965, 0.4054}, {0.6536, 0.3488},
        {0.6180, 0.2775}, {0.5418, 0.2633}, {0.4649, 0.2887},
        {0.4170, 0.3539}, {0.4321, 0.4371}, {0.4919, 0.4921},
        {0.5713, 0.5045}, {0.6498, 0.4824}, {0.7187, 0.4332},
        {0.7508, 0.3526}, {0.7372, 0.2697}, {0.6870, 0.2053},
        {0.6139, 0.1751}, {0.5356, 0.1744}, {0.4593, 0.1926},
        {0.3910, 0.2336}, {0.3437, 0.3007}, {0.3242, 0.3839},
        {0.3397, 0.4692}, {0.3878, 0.5355}, {0.4543, 0.5827},
        {0.5358, 0.5982}, {0.6239, 0.5949}, {0.7036, 0.5628},
        {0.7708, 0.5088}, {0.8171, 0.4305}, {0.8407, 0.3427},
        {0.8299, 0.2576}, {0.7989, 0.1854}, {0.7392, 0.1291},
        {0.6671, 0.0950}, {0.5887, 0.0839}, {0.5078, 0.0909},
        {0.4317, 0.1116}, {0.3625, 0.1522}, {0.3001, 0.2040},
        {0.2588, 0.2747}, {0.2351, 0.3542}, {0.2346, 0.4439},
        {0.2560, 0.5266}, {0.3040, 0.5971}, {0.3664, 0.6501},
        {0.4421, 0.6850}, {0.5267, 0.7018}, {0.6134, 0.6981},
        {0.7011, 0.6735}, {0.7794, 0.6220}, {0.8403, 0.5584},
        {0.8844, 0.4779}, {0.9065, 0.3882}, {0.9061, 0.2459},
    };

    // Seat 0 (green) keeps the original map; seats 1-3 use their own measured tables.
    private static final double[][][] SEAT_SPOTS = {
        null, BLUE_POT_SPOTS, RED_POT_SPOTS, YELLOW_POT_SPOTS
    };
    private static final double DEFAULT_POT_ASPECT = 868.0 / 693.0;   // width / height, used only if a pot image is missing
    private static final double CHIP_DIAMETER = 0.066;                 // fraction of the pot's visible width
    private static final double DROP_WIDTH = 0.080;                    // the drop marker, fraction of the pot's visible width

    private Rectangle getArea() {
        double scale = Math.min(getWidth() / DESIGN_W, getHeight() / DESIGN_H);
        int w = (int) Math.round(DESIGN_W * scale);
        int h = (int) Math.round(DESIGN_H * scale);
        return new Rectangle((getWidth() - w) / 2, (getHeight() - h) / 2, w, h);
    }

    private Rectangle toPixels(Rectangle2D.Double f, Rectangle area) {
        int x = area.x + (int) Math.round(f.x * area.width);
        int y = area.y + (int) Math.round(f.y * area.height);
        int w = (int) Math.round(f.width * area.width);
        int h = (int) Math.round(f.height * area.height);
        return new Rectangle(x, y, w, h);
    }

    private Font font(Rectangle area, double heightFraction, int style) {
        return new Font("Arial", style, Math.max(8, (int) Math.round(heightFraction * area.height)));
    }

    // Like font(), but shrinks the size until every text fits within maxWidth pixels.
    private Font fitFont(Graphics2D g, Rectangle area, double heightFraction, int style, int maxWidth, String... texts) {
        Font f = font(area, heightFraction, style);
        while (f.getSize() > 8) {
            FontMetrics fm = g.getFontMetrics(f);
            int widest = 0;
            for (String t : texts) widest = Math.max(widest, fm.stringWidth(t));
            if (widest <= maxWidth) break;
            f = f.deriveFont((float) (f.getSize() - 1));
        }
        return f;
    }

    private void drawCentered(Graphics2D g, String text, Rectangle r) {
        FontMetrics fm = g.getFontMetrics();
        int x = r.x + (r.width - fm.stringWidth(text)) / 2;
        int y = r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, x, y);
    }


    private void drawLeftMiddle(Graphics2D g, String text, Rectangle r, int pad) {
        FontMetrics fm = g.getFontMetrics();
        int y = r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, r.x + pad, y);
    }

    private int stroke(Rectangle area, double designUnits) {
        return Math.max(1, (int) Math.round(designUnits / DESIGN_W * area.width));
    }

    public QuacksBrewPanel(Game game) {
        this.game = game;
        try {
            background = ImageIO.read(QuacksBrewPanel.class.getResource("Image/Background.png"));
            board = ImageIO.read(QuacksBrewPanel.class.getResource("Image/VictoryBoard.png"));
            rPot = ImageIO.read(QuacksBrewPanel.class.getResource("Image/RedPot.png"));
            bPot = ImageIO.read(QuacksBrewPanel.class.getResource("Image/BluePot.png"));
            gPot = ImageIO.read(QuacksBrewPanel.class.getResource("Image/GreenPot.png"));
            yPot = ImageIO.read(QuacksBrewPanel.class.getResource("Image/YellowPot.png"));

            // The drop marker for each board (same files the victory board screen uses)
            gDrop = safeRead("Image/gDrop.png");
            bDrop = safeRead("Image/bDrop.png");
            rDrop = safeRead("Image/rDrop.png");
            yDrop = safeRead("Image/yDrop.png");

            // Note: Ensure these files exist or handle gracefully if optional
            blueFlask = safeRead("Image/BlueFlask");
            greenFlask = safeRead("Image/GreenFlask");
            redFlask = safeRead("Image/RedFlask");
            yellowFlask = safeRead("Image/YellowFlask");
            blueRattail = safeRead("Image/BlueRattail.png");
            greenRattail = safeRead("Image/GreenRattail.png");
            redRattail = safeRead("Image/RedRattail.png");
            yellowRattail = safeRead("Image/YellowRattail.png");

        } catch (Exception e) {
            System.out.println("Error loading QuacksBrewPanel images: " + e.getMessage());
        }
        setFocusable(true);
        addMouseListener(this);
        addComponentListener(new ComponentAdapter() {
    @Override
    public void componentShown(ComponentEvent e) {
        brewingFinishedSent = false;
        checkBrewingFinished();
    }
});
    }

    /** The picture of the fortune card that was drawn for this round. */
    public void setFortuneCard(BufferedImage image) {
        this.fortuneCardImage = image;
        repaint();
    }

    /** What to do when everybody is done brewing and it is time to buy (the frame switches back to the market). */
    public void setOnBrewingFinished(Runnable action) {
        this.onBrewingFinished = action;
    }

    /** If the game has reached the buying phase, tell the frame once. */
        private void checkBrewingFinished() {
        if (game != null && game.isBuying() && !diceResultVisible
                && !brewingFinishedSent && onBrewingFinished != null) {
            brewingFinishedSent = true;
            SwingUtilities.invokeLater(onBrewingFinished);
        }
    }

    private BufferedImage safeRead(String path) {
        try {
            return ImageIO.read(QuacksBrewPanel.class.getResource(path));
        } catch (Exception e) {
            return null;
        }
    }

    // The pot picture for a player: green, blue, red, yellow in seat order
    private BufferedImage potImage(int playerIndex) {
        switch (playerIndex) {
            case 0: return gPot;
            case 1: return bPot;
            case 2: return rPot;
            default: return yPot;
        }
    }

    private static final Color[] SEAT_COLORS = {
        new Color(70, 160, 80), new Color(60, 110, 220), new Color(205, 55, 55), new Color(235, 200, 40)
    };

    // The non-transparent part of an image (so chips line up even if the picture has empty margins)
    private Rectangle visibleBounds(BufferedImage img) {
        Rectangle cached = contentBounds.get(img);
        if (cached != null) return cached;
        int w = img.getWidth(), h = img.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        if (img.getColorModel().hasAlpha()) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if ((img.getRGB(x, y) >>> 24) > 40) {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }
        }
        Rectangle r = (maxX < 0) ? new Rectangle(0, 0, w, h)
                                 : new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
        contentBounds.put(img, r);
        return r;
    }

    // The player whose turn it is: the one choosing a reward, otherwise the current player
    private Player activePlayer() {
        if (game.isChoosing()) {
            int c = game.getCurrent();
            List<Player> ps = game.getPlayers();
            if (c >= 0 && c < ps.size()) return ps.get(c);
        }
        return game.getCurrentPlayer();
    }

    private static boolean isDrawing(Player p) {
        return p != null && !p.isStopped() && !p.isExploded() && !p.getBag().isEmpty();
    }

    private boolean canDrawCurrent() {
        return game.isBrewing() && isDrawing(game.getCurrentPlayer());
    }

    private boolean canDrawAny() {
        if (!game.isBrewing()) return false;
        for (Player p : game.getPlayers()) if (isDrawing(p)) return true;
        return false;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            Rectangle area = getArea();

            // Wooden background across the entire panel
            if (background != null) {
                g.drawImage(background, 0, 0, getWidth(), getHeight(), null);
            } else {
                g.setColor(new Color(110, 60, 30));
                g.fillRect(0, 0, getWidth(), getHeight());
            }

            if (game == null) {
                g.setColor(Color.WHITE);
                g.setFont(font(area, FONT_LARGE, Font.BOLD));
                drawCentered(g, "no gaem", area);
                return;
            }

            drawHeader(g, area);
            drawPots(g, area);
            drawCard(g, area);
            drawScoreboard(g, area);
            drawActionButtons(g, area);
            drawMessage(g, area);

            if (game.isChoosing()) {
                drawChoiceButtons(g, area);
            }
                        if (game.isGameOver()) {
                drawGameOver(g, area);
            } else {
                updateFortuneNotice();

                                if (game.isAwaitingSchadenfreude()) {
                    drawSchadenfreudeNotice(g, area);
                } else if (game.isAwaitingDiceRoll() || diceResultVisible) {
                    drawDiceNotice(g, area);
                } else if (fortuneNoticeVisible) {
                    drawFortuneNotice(g, area);
                }
            }
        } finally {
            g.dispose();
        }
    }

    private void drawHeader(Graphics2D g, Rectangle area) {
        String phase;
        if (game.isGameOver()) {
            phase = "Game Over";
        } else if (game.isChoosing()) {
            phase = "Pot Exploded!";
        } else if (game.isBuying()) {
            phase = "Buying";
        } else {
            phase = "Brewing";
        }
        Rectangle bar = toPixels(HEADER_BAR, area);
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(bar.x, bar.y, bar.width, bar.height);
        g.setColor(Color.WHITE);
        g.setFont(font(area, FONT_MEDIUM, Font.BOLD));
        drawLeftMiddle(g, "Round: " + game.getCurrentRound() + " | Phase: " + phase, bar,
                (int) Math.round(TEXT_PAD * area.width));
    }

    // ---- pots --------------------------------------------------------

    //
    private Rectangle potContentRect(int playerIndex, Rectangle area) {
        Rectangle cell = toPixels(POT_CELLS[playerIndex], area);
        BufferedImage img = potImage(playerIndex);
        double aspect = DEFAULT_POT_ASPECT;
        if (img != null) {
            Rectangle vb = visibleBounds(img);
            aspect = (double) vb.width / vb.height;
        }
        int w = cell.width, h = (int) Math.round(w / aspect);
        if (h > cell.height) { h = cell.height; w = (int) Math.round(h * aspect); }
        return new Rectangle(cell.x + (cell.width - w) / 2, cell.y + (cell.height - h) / 2, w, h);
    }

    private void drawPots(Graphics2D g, Rectangle area) {
        List<Player> players = game.getPlayers();
        Player active = activePlayer();

        // Every seat's board is always drawn, so all the pots can be seen at once.
        for (int i = 0; i < POT_CELLS.length; i++) {
            Player p = i < players.size() ? players.get(i) : null;
            Rectangle pot = potContentRect(i, area);
            BufferedImage img = potImage(i);

            Composite original = g.getComposite();
            if (p == null) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));   // empty seat: dimmed
            }
            if (img != null) {
                Rectangle vb = visibleBounds(img);
                double s = (double) pot.width / vb.width;
                g.drawImage(img, pot.x - (int) Math.round(vb.x * s), pot.y - (int) Math.round(vb.y * s),
                        (int) Math.round(img.getWidth() * s), (int) Math.round(img.getHeight() * s), null);
            } else {
                // placeholder so the screen is still usable if the picture is missing
                g.setColor(SEAT_COLORS[i].darker());
                g.fillRoundRect(pot.x, pot.y, pot.width, pot.height, pot.width / 10, pot.width / 10);
            }
            g.setComposite(original);

            if (p == null) {
                drawEmptySeatLabel(g, area, pot, i);
                continue;
            }

            drawDrop(g, p, pot, i);      // the board's drop sits on the first spot
            drawRatStone(g, p, pot, i);
            drawChips(g, area, p, pot, i);
            drawPotLabel(g, area, p, pot, i);

            if (p == active) {
                int pad = (int) Math.round(0.012 * pot.width);
                g.setColor(ORANGE);
                g.setStroke(new BasicStroke(stroke(area, 9)));
                g.draw(new RoundRectangle2D.Double(pot.x - pad, pot.y - pad, pot.width + 2 * pad, pot.height + 2 * pad,
                        pot.width * 0.04, pot.width * 0.04));
                g.setStroke(new BasicStroke(1));
            }
        }
    }

    // ---- fitting the spot map to a pot picture ----------------------------------------------------
    //
    // The four pot pictures are not all cropped the same way, so a single fixed map would sit a little off on some
    // of them. Each picture is therefore checked once: the map is shifted/stretched (4 numbers) until the 54 spots
    // land on the 54 blobs, found as the places where the picture is more colourful than the pale ground. If no
    // clear fit is found the plain map is used.

    /** The 54 spot centres for this picture, in the picture's own pixels. */
    private double[][] spotsFor(BufferedImage img, String key) {
        double[][] cached = FITTED_SPOTS.get(key);     // kept for the whole run: the panel is rebuilt every round
        if (cached != null) return cached;

        Rectangle vb = visibleBounds(img);
        double[] fit = fitSpotMap(img, vb);          // {scaleX, scaleY, shiftX, shiftY} as fractions of the visible box
        double[][] out = new double[POT_SPOTS.length][2];
        for (int i = 0; i < POT_SPOTS.length; i++) {
            out[i][0] = vb.x + (fit[2] + fit[0] * POT_SPOTS[i][0]) * vb.width;
            out[i][1] = vb.y + (fit[3] + fit[1] * POT_SPOTS[i][1]) * vb.height;
        }
        FITTED_SPOTS.put(key, out);
        return out;
    }

    static String lastFitInfo = "";

    // What the fit returns on the reference pot picture, where the plain map is exactly right: {scaleX, scaleY, shiftX, shiftY}
    private static final double[] REF_FIT = {1.008, 1.004, 0.0028, 0.0056};

    private double[] fitSpotMap(BufferedImage img, Rectangle vb) {
        final double[] plain = {1, 1, 0, 0};
        final int TW = 360;
        double k = (double) TW / vb.width;
        int TH = Math.max(8, (int) Math.round(vb.height * k));

        // how colourful each (reduced) pixel is: blobs are saturated, the ground between them is pale
        float[][] sum = new float[TH][TW];
        int[][] count = new int[TH][TW];
        for (int y = vb.y; y < vb.y + vb.height; y++) {
            int i = Math.min(TH - 1, (int) ((y - vb.y) * k));
            for (int x = vb.x; x < vb.x + vb.width; x++) {
                int argb = img.getRGB(x, y);
                int j = Math.min(TW - 1, (int) ((x - vb.x) * k));
                count[i][j]++;
                if ((argb >>> 24) < 128) continue;
                int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
                sum[i][j] += (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b))) / 255f;
            }
        }
        float[][] chroma = new float[TH][TW];
        for (int i = 0; i < TH; i++) for (int j = 0; j < TW; j++) chroma[i][j] = count[i][j] == 0 ? 0 : sum[i][j] / count[i][j];

        // difference of two blurs = "blob detector" tuned to the size of a spot
        float[][] fine = blur(chroma, 6.0), coarse = blur(chroma, 12.0);
        float[][] dog = new float[TH][TW];
        for (int i = 0; i < TH; i++) for (int j = 0; j < TW; j++) dog[i][j] = fine[i][j] - coarse[i][j];

        double base = fitScore(dog, TW, TH, 1, 1, 0, 0);
        double best = base, bsx = 1, bsy = 1, btx = 0, bty = 0;
        double sum1 = 0, sum2 = 0; long n = 0;

        // coarse search
        for (double sx = 0.88; sx <= 1.12001; sx += 0.02)
            for (double sy = 0.88; sy <= 1.12001; sy += 0.02)
                for (double tx = -0.07; tx <= 0.07001; tx += 0.007)
                    for (double ty = -0.07; ty <= 0.07001; ty += 0.007) {
                        double sc = fitScore(dog, TW, TH, sx, sy, tx, ty);
                        sum1 += sc; sum2 += sc * sc; n++;
                        if (sc > best) { best = sc; bsx = sx; bsy = sy; btx = tx; bty = ty; }
                    }
        // fine search around the best
        double fsx = bsx, fsy = bsy, ftx = btx, fty = bty;
        for (double sx = fsx - 0.02; sx <= fsx + 0.02001; sx += 0.004)
            for (double sy = fsy - 0.02; sy <= fsy + 0.02001; sy += 0.004)
                for (double tx = ftx - 0.007; tx <= ftx + 0.00701; tx += 0.0014)
                    for (double ty = fty - 0.007; ty <= fty + 0.00701; ty += 0.0014) {
                        double sc = fitScore(dog, TW, TH, sx, sy, tx, ty);
                        if (sc > best) { best = sc; bsx = sx; bsy = sy; btx = tx; bty = ty; }
                    }

        double mean = sum1 / n, sd = Math.sqrt(Math.max(1e-12, sum2 / n - mean * mean));
        double z = (best - mean) / sd;                      // how clearly the 54 spots lock onto the 54 blobs
        double zBase = (base - mean) / sd;                  // the same for the plain, un-fitted map
        lastFitInfo = String.format("z(best)=%.2f z(plain)=%.2f best=(sx %.3f sy %.3f tx %.4f ty %.4f)", z, zBase, bsx, bsy, btx, bty);
        // Only move away from the plain map when the fit is clearly better; when the plain map already lands on the
        // blobs (as it does for the pot picture the map was measured on) it is left alone.
        if (z < 3.5 || z - zBase < 1.1) {
            return plain;
        }
        // The blob detector peaks a few pixels from the true centre of a spot. That offset is the same for every
        // picture, so it is measured once on the reference picture (REF_FIT) and taken out here.
        double sxu = bsx / REF_FIT[0], syu = bsy / REF_FIT[1];
        return new double[]{sxu, syu, btx - sxu * REF_FIT[2], bty - syu * REF_FIT[3]};
    }

    /** Sum of the blob-detector response at the 54 spots for one candidate shift/stretch. */
    private double fitScore(float[][] dog, int tw, int th, double sx, double sy, double tx, double ty) {
        double total = 0;
        for (double[] spot : POT_SPOTS) {
            double x = (tx + sx * spot[0]) * tw, y = (ty + sy * spot[1]) * th;
            total += sample(dog, x, y);
        }
        return total;
    }

    private static double sample(float[][] a, double x, double y) {
        int h = a.length, w = a[0].length;
        if (x < 0 || y < 0 || x > w - 1 || y > h - 1) return 0;
        int x0 = (int) x, y0 = (int) y, x1 = Math.min(w - 1, x0 + 1), y1 = Math.min(h - 1, y0 + 1);
        double fx = x - x0, fy = y - y0;
        return (a[y0][x0] * (1 - fx) + a[y0][x1] * fx) * (1 - fy) + (a[y1][x0] * (1 - fx) + a[y1][x1] * fx) * fy;
    }

    private static float[][] blur(float[][] src, double sigma) {
        int h = src.length, w = src[0].length, r = (int) Math.ceil(sigma * 3);
        float[] kernel = new float[2 * r + 1];
        float total = 0;
        for (int i = -r; i <= r; i++) { kernel[i + r] = (float) Math.exp(-(i * i) / (2 * sigma * sigma)); total += kernel[i + r]; }
        for (int i = 0; i < kernel.length; i++) kernel[i] /= total;
        float[][] tmp = new float[h][w], out = new float[h][w];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                float acc = 0;
                for (int i = -r; i <= r; i++) acc += kernel[i + r] * src[y][Math.max(0, Math.min(w - 1, x + i))];
                tmp[y][x] = acc;
            }
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                float acc = 0;
                for (int i = -r; i <= r; i++) acc += kernel[i + r] * tmp[Math.max(0, Math.min(h - 1, y + i))][x];
                out[y][x] = acc;
            }
        return out;
    }

    /** Centre of a pot space, in pixels, for the pot of the given seat drawn at the given rectangle. */
    private Point spotCenter(int space, Rectangle pot, int seat) {
        int s = Math.max(0, Math.min(space, POT_SPOTS.length - 1));
        // Blue, red and yellow use their own measured tables (green keeps the original map).
        if (seat >= 1 && seat <= 3) {
            double[][] own = SEAT_SPOTS[seat];
            return new Point(pot.x + (int) Math.round(own[s][0] * pot.width),
                             pot.y + (int) Math.round(own[s][1] * pot.height));
        }
        BufferedImage img = potImage(seat);
        if (img == null) {
            return new Point(pot.x + (int) Math.round(POT_SPOTS[s][0] * pot.width),
                             pot.y + (int) Math.round(POT_SPOTS[s][1] * pot.height));
        }
        Rectangle vb = visibleBounds(img);
        double[] spot = spotsFor(img, "seat" + seat + ":" + img.getWidth() + "x" + img.getHeight())[s];
        return new Point(pot.x + (int) Math.round((spot[0] - vb.x) * pot.width / vb.width),
                         pot.y + (int) Math.round((spot[1] - vb.y) * pot.height / vb.height));
    }

    // ---- the drop marker -------------------------------------------

    private BufferedImage dropImage(int seat) {
        switch (seat) {
            case 0: return gDrop;
            case 1: return bDrop;
            case 2: return rDrop;
            default: return yDrop;
        }
    }

    public void drawRubies(Graphics g) {}
    public void drawFlask(Graphics g) {}
    public void drawRattail(Graphics g) {}
    
    /** The board's own drop (green board = green drop, ...) on its first spot. Chips are counted from here. */
    private void drawDrop(Graphics2D g, Player p, Rectangle pot, int seat) {
        Point c = spotCenter(p.getStartPosition(), pot, seat);
        int w = (int) Math.round(DROP_WIDTH * pot.width);
        BufferedImage img = dropImage(seat);
        if (img != null) {
            int h = (int) Math.round(w * (double) img.getHeight() / img.getWidth());
            g.drawImage(img, c.x - w / 2, c.y - h / 2, w, h, null);
        } else {
            // simple teardrop in the seat colour if the picture is missing
            double h = w * 1.2;
            Path2D.Double drop = new Path2D.Double();
            drop.moveTo(c.x, c.y - h / 2);
            drop.curveTo(c.x + w * 0.60, c.y + h * 0.05, c.x + w * 0.45, c.y + h / 2, c.x, c.y + h / 2);
            drop.curveTo(c.x - w * 0.45, c.y + h / 2, c.x - w * 0.60, c.y + h * 0.05, c.x, c.y - h / 2);
            g.setColor(SEAT_COLORS[seat]);
            g.fill(drop);
            g.setColor(new Color(30, 25, 20));
            g.setStroke(new BasicStroke(Math.max(1f, w / 14f)));
            g.draw(drop);
            g.setStroke(new BasicStroke(1));
        }
    }

        private BufferedImage ratImage(int seat) {
        switch (seat) {
            case 0: return greenRattail;
            case 1: return blueRattail;
            case 2: return redRattail;
            default: return yellowRattail;
        }
    }

    /** The rat stone sits on the first space chips are counted from, when the player has rat tails. */
    private void drawRatStone(Graphics2D g, Player p, Rectangle pot, int seat) {
        if (p.getRatTails() <= 0) return;

        Point c = spotCenter(game.getRoundStartPosition(p), pot, seat);
        int w = (int) Math.round(DROP_WIDTH * pot.width);
        BufferedImage img = ratImage(seat);

        if (img != null) {
            int h = (int) Math.round(w * (double) img.getHeight() / img.getWidth());
            g.drawImage(img, c.x - w / 2, c.y - h / 2, w, h, null);
        } else {
            g.setColor(new Color(120, 120, 120));
            g.fillOval(c.x - w / 2, c.y - w / 2, w, w);
            g.setColor(new Color(30, 25, 20));
            g.setStroke(new BasicStroke(Math.max(1f, w / 14f)));
            g.drawOval(c.x - w / 2, c.y - w / 2, w, w);
            g.setStroke(new BasicStroke(1));
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, Math.max(8, w / 2)));
            drawCentered(g, "R", new Rectangle(c.x - w / 2, c.y - w / 2, w, w));
        }
    }

    // ---- chips ------
    private BufferedImage chipImage(Ingredient chip) {
        if (chip.getImage() != null) return chip.getImage();

        String color = chip.getColor() == null ? "" : chip.getColor();
        String key = color + "|" + chip.getValue();
        if (chipImageCache.containsKey(key)) return chipImageCache.get(key);

        List<String> tried = new ArrayList<>();
        BufferedImage found = null;
        for (String path : chipImagePaths(chip)) {
            tried.add(path);
            found = safeRead(path);
            if (found != null) break;
        }
        if (found == null) {
            System.out.println("QuacksBrewPanel: no picture found for \"" + chip.getName()
                    + "\" (drawing a plain disc). Looked for: " + tried);
        }
        chipImageCache.put(key, found);
        return found;
    }

    /** The file names tried for a chip, e.g. Image/BlueChip2.png. Change or add names here to match your files. */
    private List<String> chipImagePaths(Ingredient chip) {
        String color = chip.getColor() == null ? "" : chip.getColor();
        String cap = color.isEmpty() ? "" : Character.toUpperCase(color.charAt(0)) + color.substring(1);
        int v = chip.getValue();
        String name = chip.getName() == null ? "" : chip.getName();

        List<String> bases = new ArrayList<>();
        bases.add(cap + "Chip" + v);              // BlueChip2
        bases.add(cap + v);                       // Blue2
        bases.add(cap);                           // Blue
        bases.add(cap + "_" + v);                 // Blue_2
        bases.add(cap + v + "Chip");              // Blue2Chip
        bases.add("Chip" + cap + v);              // ChipBlue2
        bases.add(color + "Chip" + v);            // blueChip2
        bases.add(color + v);                     // blue2
        bases.add(name.replace(" ", ""));         // Blue2-chip
        bases.add(name.replace(" ", "_"));        // Blue_2-chip
        bases.add(name);                          // Blue 2-chip

        List<String> paths = new ArrayList<>();
        for (String folder : new String[]{"Image/", "Image/Chips/"}) {
            for (String b : bases) {
                if (!b.isEmpty()) paths.add(folder + b + ".png");
            }
        }
        return paths;
    }

    private void drawChips(Graphics2D g, Rectangle area, Player p, Rectangle pot, int seat) {
        List<Ingredient> chips = p.getPot();
        List<Integer> spaces = p.getPotSpaces();
        int d = (int) Math.round(CHIP_DIAMETER * pot.width);
        g.setFont(font(area, FONT_SMALL, Font.BOLD).deriveFont((float) Math.max(8, d * 0.55)));

        int running = p.getStartPosition();   // fallback if the game did not record a chip's space
        for (int i = 0; i < chips.size(); i++) {
            Ingredient chip = chips.get(i);
            running += chip.getValue();
            int space = (i < spaces.size()) ? spaces.get(i) : running;
            Point c = spotCenter(space, pot, seat);

            BufferedImage img = chipImage(chip);
            if (img != null) {
                double aspect = (double) img.getWidth() / img.getHeight();
                int w = d, h = d;
                if (aspect > 1) h = (int) Math.round(d / aspect); else w = (int) Math.round(d * aspect);
                g.drawImage(img, c.x - w / 2, c.y - h / 2, w, h, null);
            } else {
                Color fill = chipColor(chip);
                g.setColor(fill);
                g.fillOval(c.x - d / 2, c.y - d / 2, d, d);
                g.setColor(new Color(40, 30, 20));
                g.setStroke(new BasicStroke(Math.max(1f, d / 14f)));
                g.drawOval(c.x - d / 2, c.y - d / 2, d, d);
                g.setStroke(new BasicStroke(1));

                g.setColor(isLight(fill) ? Color.BLACK : Color.WHITE);
                drawCentered(g, String.valueOf(chip.getValue()), new Rectangle(c.x - d / 2, c.y - d / 2, d, d));
            }
        }
    }

    private static Color chipColor(Ingredient chip) {
        String c = chip.getColor() == null ? "" : chip.getColor().toLowerCase();
        switch (c) {
            case "white":  return new Color(247, 247, 240);
            case "orange": return new Color(240, 140, 30);
            case "green":  return new Color(60, 165, 75);
            case "blue":   return new Color(60, 115, 225);
            case "red":    return new Color(210, 50, 50);
            case "yellow": return new Color(240, 210, 45);
            case "purple": return new Color(140, 75, 175);
            case "black":  return new Color(45, 45, 45);
            default:       return new Color(180, 180, 180);
        }
    }

    private static boolean isLight(Color c) {
        return (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) > 150;
    }

    private void drawEmptySeatLabel(Graphics2D g, Rectangle area, Rectangle pot, int seat) {
        String text = "Seat " + (seat + 1) + " - no player";
        g.setFont(fitFont(g, area, FONT_SMALL, Font.BOLD, (int) Math.round(0.60 * pot.width), text));
        FontMetrics fm = g.getFontMetrics();
        int padX = (int) Math.round(0.012 * pot.width), padY = Math.max(2, fm.getHeight() / 5);
        int w = fm.stringWidth(text) + 2 * padX, h = fm.getHeight() + 2 * padY;
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRoundRect(pot.x, pot.y, w, h, h / 2, h / 2);
        g.setColor(new Color(210, 210, 210));
        g.drawString(text, pot.x + padX, pot.y + padY + fm.getAscent());
    }

    private void drawPotLabel(Graphics2D g, Rectangle area, Player p, Rectangle pot, int seat) {
        String status = p.isExploded() ? "EXPLODED" : (p.isStopped() ? "STOPPED" : "brewing");
        String text = p.getName() + "  |  bombs " + p.getCherryBombTotal() + "/" + p.LIMIT
                + "  |  bag " + p.getBag().size() + "  |  flask " + (p.isFlaskFilled() ? "filled" : "empty") + "  |  " + status;
        Font f = fitFont(g, area, FONT_SMALL, Font.BOLD, (int) Math.round(0.60 * pot.width), text);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        int padX = (int) Math.round(0.012 * pot.width), padY = Math.max(2, fm.getHeight() / 5);
        int w = fm.stringWidth(text) + 2 * padX, h = fm.getHeight() + 2 * padY;
        int x = pot.x, y = pot.y;
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRoundRect(x, y, w, h, h / 2, h / 2);
        g.setColor(SEAT_COLORS[seat]);
        g.fillRoundRect(x, y, Math.max(4, h / 3), h, h / 2, h / 2);
        g.setColor(p.isExploded() ? new Color(255, 120, 120) : Color.WHITE);
        g.drawString(text, x + padX + h / 3, y + padY + fm.getAscent());
    }

    // ---- right margin ------------------------------------------------

    private void drawCard(Graphics2D g, Rectangle area) {
        Rectangle box = toPixels(CARD_BOX, area);
        Card current = game.getCurrentCard();
        BufferedImage img = fortuneCardImage != null ? fortuneCardImage : (current == null ? null : current.getImage());

        // title
        g.setColor(Color.WHITE);
        g.setFont(font(area, FONT_SMALL, Font.BOLD));
        Rectangle titleRect = new Rectangle(box.x, box.y - (int) (0.032 * area.height), box.width, (int) (0.03 * area.height));
        drawCentered(g, "Fortune card", titleRect);

        Rectangle card;
        if (img != null) {
           double aspect = (double) img.getWidth() / img.getHeight();
            int h = box.height, w = (int) Math.round(h * aspect);
            if (w > box.width) { w = box.width; h = (int) Math.round(w / aspect); }
            card = new Rectangle(box.x + (box.width - w) / 2, box.y + (box.height - h) / 2, w, h);
            g.drawImage(img, card.x, card.y, card.width, card.height, null);
        } else {
            // placeholder card when no picture is available
            int h = box.height, w = (int) Math.round(h * 0.62);
            if (w > box.width) { w = box.width; h = (int) Math.round(w / 0.62); }
            card = new Rectangle(box.x + (box.width - w) / 2, box.y + (box.height - h) / 2, w, h);
            g.setColor(new Color(40, 55, 100, 230));
            g.fillRoundRect(card.x, card.y, card.width, card.height, card.width / 10, card.width / 10);
            g.setColor(new Color(220, 190, 90));
            g.setStroke(new BasicStroke(stroke(area, 5)));
            g.drawRoundRect(card.x, card.y, card.width, card.height, card.width / 10, card.width / 10);
            g.setStroke(new BasicStroke(1));
            g.setFont(font(area, FONT_LARGE, Font.BOLD));
            drawCentered(g, current == null ? "No card" : "Card " + current.getCardNum(), card);
        }
    }

    private void drawScoreboard(Graphics2D g, Rectangle area) {
        Rectangle box = toPixels(SCOREBOARD, area);
        List<Player> players = game.getPlayers();
        Player active = activePlayer();

        g.setColor(new Color(0, 0, 0, 150));
        g.fillRoundRect(box.x, box.y, box.width, box.height, box.height / 12, box.height / 12);

        int rows = Math.max(1, Math.min(players.size(), 4));
        int titleH = (int) Math.round(box.height * 0.20);
        int rowH = (box.height - titleH) / rows;

        g.setColor(Color.WHITE);
        g.setFont(font(area, FONT_SMALL, Font.BOLD));
        drawCentered(g, "Scoreboard", new Rectangle(box.x, box.y, box.width, titleH));

        String[] lines = new String[rows];
        for (int i = 0; i < rows; i++) {
            Player p = players.get(i);
            lines[i] = p.getName() + "   VP " + p.getPoints() + "   Coins " + p.getCoins() + "   Rubies " + p.getRubies();
        }
        int pad = (int) Math.round(0.012 * area.width);
        Font f = fitFont(g, area, FONT_SMALL, Font.PLAIN, box.width - 3 * pad - rowH / 2, lines);
        g.setFont(f);
        for (int i = 0; i < rows; i++) {
            Player p = players.get(i);
            Rectangle row = new Rectangle(box.x, box.y + titleH + i * rowH, box.width, rowH);
            int dot = Math.max(6, rowH / 3);
            g.setColor(SEAT_COLORS[i]);
            g.fillOval(row.x + pad, row.y + (rowH - dot) / 2, dot, dot);
            g.setColor(p == active ? ORANGE : Color.WHITE);
            drawLeftMiddle(g, lines[i], row, pad + dot + pad / 2);
        }
    }

    private void drawButton(Graphics2D g, Rectangle r, Color fill, String label, boolean enabled, Font font) {
        g.setColor(enabled ? fill : new Color(105, 105, 105));
        g.fillRoundRect(r.x, r.y, r.width, r.height, r.height / 5, r.height / 5);
        g.setColor(enabled ? Color.WHITE : new Color(170, 170, 170));
        g.drawRoundRect(r.x, r.y, r.width, r.height, r.height / 5, r.height / 5);
        g.setFont(font);
        g.setColor(enabled ? Color.WHITE : new Color(185, 185, 185));
        drawCentered(g, label, r);
    }

    private void drawActionButtons(Graphics2D g, Rectangle area) {
    Rectangle draw = toPixels(DRAW_BTN, area);
    Rectangle stop = toPixels(STOP_BTN, area);
    Rectangle all = toPixels(DRAW_ALL_BTN, area);
    Rectangle flask = toPixels(FLASK_BTN, area);

    String[] labels = {
        "Draw Chip",
        "Stop",
        "Draw From All Bags",
        "Use Flask"
    };

    Font f = fitFont(g, area, FONT_LARGE, Font.BOLD,
            (int) (all.width * 0.88), labels);

    drawButton(g, draw, new Color(40, 140, 60),
            labels[0], canDrawCurrent(), f);

    drawButton(g, stop, new Color(180, 50, 50),
            labels[1], canDrawCurrent(), f);

    drawButton(g, all, new Color(50, 100, 180),
            labels[2], canDrawAny(), f);

    Player current = game.getCurrentPlayer();

    boolean canUseFlask = current != null
        && game.isBrewing()
        && !current.isExploded()
        && current.isFlaskFilled();

    drawButton(g, flask, new Color(100, 65, 160),
            labels[3], canUseFlask, f);
     Card fc = game.getCurrentCard();
    if (fc != null && fc.getCardNum() == 2) {
        Rectangle ws = toPixels(WELL_STIRRED_BTN, area);
        Font wsFont = fitFont(g, area, FONT_LARGE, Font.BOLD,
                (int) (ws.width * 0.88), "Put White Chip Back");
        drawButton(g, ws, new Color(90, 130, 170), "Put White Chip Back",
                game.canUseWellStirred(current), wsFont);
    }
}

    // ---- bars and dialogs -------------------------------------------

    private void drawMessage(Graphics2D g, Rectangle area) {
        List<String> msgs = game.getMessages();
        if (msgs != null && !msgs.isEmpty()) {
            Rectangle bar = toPixels(MESSAGE_BAR, area);
            g.setColor(new Color(0, 0, 0, 180));
            g.fillRect(bar.x, bar.y, bar.width, bar.height);
            g.setColor(Color.WHITE);
            g.setFont(font(area, FONT_MEDIUM, Font.PLAIN));
            drawLeftMiddle(g, msgs.get(msgs.size() - 1), bar, (int) Math.round(TEXT_PAD * area.width));
        }
    }


    private void drawChoiceButtons(Graphics2D g, Rectangle area) {
        Player p = activePlayer();
        Rectangle box = toPixels(CHOICE_BOX, area);
        g.setColor(new Color(30, 20, 15, 235));
        g.fillRoundRect(box.x, box.y, box.width, box.height, box.height / 10, box.height / 10);
        g.setColor(ORANGE);
        g.setStroke(new BasicStroke(stroke(area, 5)));
        g.drawRoundRect(box.x, box.y, box.width, box.height, box.height / 10, box.height / 10);
        g.setStroke(new BasicStroke(1));

        String title = (p == null ? "Pot" : p.getName() + "'s pot") + " exploded! Choose a reward:";
        Rectangle titleArea = new Rectangle(box.x, box.y, box.width, (int) (box.height * 0.40));
        g.setColor(Color.WHITE);
        g.setFont(fitFont(g, area, FONT_MEDIUM, Font.BOLD, (int) (box.width * 0.92), title));
        drawCentered(g, title, titleArea);

        Rectangle coins = toPixels(COINS_BTN, area);
        Rectangle points = toPixels(POINTS_BTN, area);
        Font f = fitFont(g, area, FONT_MEDIUM, Font.BOLD, (int) (coins.width * 0.85), "Keep Coins", "Keep Points");
        drawButton(g, coins, new Color(180, 130, 20), "Keep Coins", true, f);
        drawButton(g, points, new Color(50, 100, 180), "Keep Points", true, f);
    }


private void updateFortuneNotice() {
    if (game == null || game.isGameOver()) {
        fortuneNoticeVisible = false;
        return;
    }

    Card card = game.getCurrentCard();

    if (card == null || !card.isFortuneCard()) {
        return;
    }

    int round = game.getCurrentRound();
    int cardNum = card.getCardNum();

    // Only show the notice when the round or card changes.
    if (round != lastFortunePopupRound ||
        cardNum != lastFortunePopupCard) {

        lastFortunePopupRound = round;
        lastFortunePopupCard = cardNum;
        fortuneNoticeVisible = true;
    }
}

private String getFortuneDescription(int cardNum) {
    return game == null ? "" : game.getFortuneCardDescription(cardNum);
}

private void drawFortuneNotice(Graphics2D g, Rectangle area) {
    Card card = game.getCurrentCard();
    if (card == null) return;

    Rectangle box = toPixels(FORTUNE_BOX, area);
    Rectangle button = toPixels(FORTUNE_CONTINUE_BTN, area);

    // Darken the entire game screen.
    g.setColor(new Color(0, 0, 0, 175));
    g.fillRect(area.x, area.y, area.width, area.height);

    // Main box.
    g.setColor(new Color(35, 25, 20, 245));
    g.fillRoundRect(box.x, box.y, box.width, box.height,
            box.height / 12, box.height / 12);

    // Gold border.
    g.setColor(new Color(225, 180, 65));
    g.setStroke(new BasicStroke(stroke(area, 9)));
    g.drawRoundRect(box.x, box.y, box.width, box.height,
            box.height / 12, box.height / 12);
    g.setStroke(new BasicStroke(1));

    // Title.
    String title = "FORTUNE CARD #" + card.getCardNum();

    Rectangle titleArea = new Rectangle(
            box.x, box.y + (int)(box.height * 0.12),
            box.width, (int)(box.height * 0.20)
    );

    g.setColor(new Color(255, 215, 100));
    g.setFont(fitFont(g, area, FONT_TITLE, Font.BOLD,
            (int)(box.width * 0.90), title));
    drawCentered(g, title, titleArea);

    // Effect description.
    String description = getFortuneDescription(card.getCardNum());

    Rectangle descriptionArea = new Rectangle(
            box.x + (int)(box.width * 0.08),
            box.y + (int)(box.height * 0.38),
            (int)(box.width * 0.84),
            (int)(box.height * 0.25)
    );

    g.setColor(Color.WHITE);
    g.setFont(fitFont(g, area, FONT_LARGE, Font.BOLD,
            descriptionArea.width, description));

    FontMetrics fm = g.getFontMetrics();
    int textY = descriptionArea.y
            + (descriptionArea.height - fm.getHeight()) / 2
            + fm.getAscent();

    drawCentered(g, description, new Rectangle(
            descriptionArea.x, textY - fm.getAscent(),
            descriptionArea.width, fm.getHeight()
    ));

    // Continue button.
    Font buttonFont = fitFont(g, area, FONT_LARGE, Font.BOLD,
            (int)(button.width * 0.85), "Continue");

    drawButton(g, button, new Color(40, 130, 65),
            "Continue", true, buttonFont);
}

private BufferedImage dieImage(String face) {
    if (!dieImages.containsKey(face)) {
        dieImages.put(face, safeRead("Image/" + face + ".png"));
    }
    return dieImages.get(face);
}

private void drawDiceNotice(Graphics2D g, Rectangle area) {
    Rectangle box = toPixels(FORTUNE_BOX, area);
    Rectangle button = toPixels(FORTUNE_CONTINUE_BTN, area);

    boolean rolled = !game.isAwaitingDiceRoll();
    List<Player> rollers = game.getDiceRollers();
    List<List<String>> rolls = game.getDiceRolls();
    Card card = game.getCurrentCard();
    boolean rollsTwice = card != null && card.getCardNum() == 1;

    g.setColor(new Color(0, 0, 0, 175));
    g.fillRect(area.x, area.y, area.width, area.height);

    g.setColor(new Color(35, 25, 20, 245));
    g.fillRoundRect(box.x, box.y, box.width, box.height, box.height / 12, box.height / 12);

    g.setColor(new Color(225, 180, 65));
    g.setStroke(new BasicStroke(stroke(area, 9)));
    g.drawRoundRect(box.x, box.y, box.width, box.height, box.height / 12, box.height / 12);
    g.setStroke(new BasicStroke(1));

    String title = rolled ? "THE DICE ROLLED" : "ROLL THE DICE";
    Rectangle titleArea = new Rectangle(box.x, box.y + (int)(box.height * 0.08),
            box.width, (int)(box.height * 0.18));
    g.setColor(new Color(255, 215, 100));
    g.setFont(fitFont(g, area, FONT_TITLE, Font.BOLD, (int)(box.width * 0.90), title));
    drawCentered(g, title, titleArea);

    Rectangle mid = new Rectangle(box.x + (int)(box.width * 0.08), box.y + (int)(box.height * 0.28),
            (int)(box.width * 0.84), (int)(box.height * 0.46));

    if (rollers.isEmpty()) {
        g.setColor(Color.WHITE);
        g.setFont(fitFont(g, area, FONT_LARGE, Font.BOLD, mid.width,
                "Every pot exploded, so nobody rolls the die."));
        drawCentered(g, "Every pot exploded, so nobody rolls the die.", mid);
    } else if (!rolled) {
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < rollers.size(); i++) {
            if (i > 0) names.append(i == rollers.size() - 1 ? " and " : ", ");
            names.append(rollers.get(i).getName());
        }
        String line1 = names + (rollers.size() == 1 ? " rolls the bonus die!" : " roll the bonus die!");
        String line2 = rollsTwice ? "The Pot is Full: each roller rolls twice!" : "Click Roll Dice.";

        g.setColor(Color.WHITE);
        g.setFont(fitFont(g, area, FONT_LARGE, Font.BOLD, mid.width, line1, line2));
        drawCentered(g, line1, new Rectangle(mid.x, mid.y, mid.width, mid.height / 2));
        drawCentered(g, line2, new Rectangle(mid.x, mid.y + mid.height / 2, mid.width, mid.height / 2));
    } else {
        int rows = Math.max(1, rollers.size());
        int rowH = mid.height / rows;
        int dieSize = Math.min((int)(rowH * 0.9), (int)(mid.width * 0.18));

        for (int i = 0; i < rollers.size() && i < rolls.size(); i++) {
            int y = mid.y + i * rowH;
            Rectangle nameRect = new Rectangle(mid.x, y, (int)(mid.width * 0.40), rowH);
            String name = rollers.get(i).getName();

            g.setColor(Color.WHITE);
            g.setFont(fitFont(g, area, FONT_MEDIUM, Font.BOLD, nameRect.width, name));
            drawCentered(g, name, nameRect);

            int x = mid.x + (int)(mid.width * 0.45);
            for (String face : rolls.get(i)) {
                drawDieFace(g, new Rectangle(x, y + (rowH - dieSize) / 2, dieSize, dieSize), face);
                x += dieSize + dieSize / 3;
            }
        }
    }

    String label = (rolled || rollers.isEmpty()) ? "Continue" : "Roll Dice";
    Font buttonFont = fitFont(g, area, FONT_LARGE, Font.BOLD, (int)(button.width * 0.85), label);
    drawButton(g, button, new Color(40, 130, 65), label, true, buttonFont);
}

private void drawDieFace(Graphics2D g, Rectangle r, String face) {
    g.setColor(Color.WHITE);
    g.fillRoundRect(r.x, r.y, r.width, r.height, r.width / 6, r.width / 6);
    g.setColor(new Color(60, 40, 20));
    g.setStroke(new BasicStroke(Math.max(2f, r.width / 25f)));
    g.drawRoundRect(r.x, r.y, r.width, r.height, r.width / 6, r.width / 6);
    g.setStroke(new BasicStroke(1));

    BufferedImage img = dieImage(face);
    if (img != null) {
        int pad = r.width / 10;
        g.drawImage(img, r.x + pad, r.y + pad, r.width - 2 * pad, r.height - 2 * pad, null);
    } else {
        // Text fallback until the face pictures are added.
        String label;
        switch (face) {
            case "vp1":      label = "+1 VP"; break;
            case "vp2":      label = "+2 VP"; break;
            case "dFor":     label = "Drop +1"; break;
            case "plusRuby": label = "+1 Ruby"; break;
            case "plusO":    label = "+1 Orange"; break;
            default:         label = "?"; break;
        }
        g.setColor(new Color(60, 40, 20));
        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(10, r.width / 6)));
        drawCentered(g, label, r);
    }
}
private List<Rectangle> schadenfreudeButtons(Rectangle area, int n) {
    List<Rectangle> list = new ArrayList<>();
    if (n <= 0) return list;

    Rectangle box = toPixels(FORTUNE_BOX, area);
    int margin = (int) (box.width * 0.05);
    int gap = (int) (box.width * 0.015);
    int bw = (box.width - 2 * margin - (n - 1) * gap) / n;
    int bh = (int) (box.height * 0.22);
    int y = box.y + (int) (box.height * 0.62);

    for (int i = 0; i < n; i++) {
        list.add(new Rectangle(box.x + margin + i * (bw + gap), y, bw, bh));
    }
    return list;
}

private Color schadenfreudeColor(String color) {
    switch (color) {
        case "orange": return new Color(230, 130, 30);
        case "green":  return new Color(60, 150, 70);
        case "purple": return new Color(120, 70, 160);
        case "red":    return new Color(190, 50, 50);
        case "yellow": return new Color(190, 160, 30);
        case "blue":   return new Color(50, 100, 180);
        case "black":  return new Color(45, 45, 45);
        default:       return new Color(110, 110, 110);
    }
}

private void drawSchadenfreudeNotice(Graphics2D g, Rectangle area) {
    Player giver = game.getSchadenfreudeGiver();
    Player receiver = game.getSchadenfreudeReceiver();
    if (giver == null || receiver == null) return;

    Rectangle box = toPixels(FORTUNE_BOX, area);
    List<String> colors = game.getSchadenfreudeColors();

    g.setColor(new Color(0, 0, 0, 175));
    g.fillRect(area.x, area.y, area.width, area.height);

    g.setColor(new Color(35, 25, 20, 245));
    g.fillRoundRect(box.x, box.y, box.width, box.height, box.height / 12, box.height / 12);

    g.setColor(new Color(225, 180, 65));
    g.setStroke(new BasicStroke(stroke(area, 9)));
    g.drawRoundRect(box.x, box.y, box.width, box.height, box.height / 12, box.height / 12);
    g.setStroke(new BasicStroke(1));

    String title = "SCHADENFREUDE";
    Rectangle titleArea = new Rectangle(box.x, box.y + (int) (box.height * 0.08),
            box.width, (int) (box.height * 0.18));
    g.setColor(new Color(255, 215, 100));
    g.setFont(fitFont(g, area, FONT_TITLE, Font.BOLD, (int) (box.width * 0.90), title));
    drawCentered(g, title, titleArea);

    String line1 = giver.getName() + " exploded!";
    String line2 = receiver.getName() + ", choose a 2-chip for your bag:";
    Rectangle textArea = new Rectangle(box.x + (int) (box.width * 0.08), box.y + (int) (box.height * 0.28),
            (int) (box.width * 0.84), (int) (box.height * 0.28));
    g.setColor(Color.WHITE);
    g.setFont(fitFont(g, area, FONT_LARGE, Font.BOLD, textArea.width, line1, line2));
    drawCentered(g, line1, new Rectangle(textArea.x, textArea.y, textArea.width, textArea.height / 2));
    drawCentered(g, line2, new Rectangle(textArea.x, textArea.y + textArea.height / 2,
            textArea.width, textArea.height / 2));

    List<Rectangle> btns = schadenfreudeButtons(area, colors.size());
    for (int i = 0; i < btns.size(); i++) {
        String c = colors.get(i);
        String label = c.substring(0, 1).toUpperCase() + c.substring(1);
        Font bf = fitFont(g, area, FONT_MEDIUM, Font.BOLD, (int) (btns.get(i).width * 0.85), label);
        drawButton(g, btns.get(i), schadenfreudeColor(c), label, true, bf);
    }
}

    private void drawGameOver(Graphics2D g, Rectangle area) {
        Rectangle box = toPixels(GAME_OVER_BOX, area);
        g.setColor(new Color(0, 0, 0, 220));
        g.fillRect(box.x, box.y, box.width, box.height);
        g.setColor(Color.YELLOW);
        g.drawRect(box.x, box.y, box.width, box.height);

        g.setFont(fitFont(g, area, FONT_TITLE, Font.BOLD, (int) (box.width * 0.80), "GAME OVER!"));
        drawCentered(g, "GAME OVER!", new Rectangle(box.x, box.y, box.width, box.height / 5));

        int left = box.x + (int) Math.round(0.19 * box.width);
        int lineStep = (int) Math.round(0.083 * box.height);
        int y = box.y + (int) Math.round(0.26 * box.height);
        int maxTextWidth = (int) Math.round(0.78 * box.width);

        List<Player> winners = game.determineWinners();
        g.setColor(Color.WHITE);
        if (winners != null) {
            String[] winnerLines = new String[winners.size()];
            for (int i = 0; i < winnerLines.length; i++) {
                winnerLines[i] = "Winner: " + winners.get(i).getName() + " (" + winners.get(i).getPoints() + " VP)";
            }
            g.setFont(fitFont(g, area, FONT_LARGE, Font.BOLD, maxTextWidth, winnerLines));
            for (String line : winnerLines) {
                g.drawString(line, left, y);
                y += lineStep;
            }
        }


        
        List<Player> players = game.getPlayers();
        if (players != null) {
            String[] playerLines = new String[players.size()];
            for (int i = 0; i < playerLines.length; i++) {
                playerLines[i] = players.get(i).getName() + ": " + players.get(i).getPoints() + " Victory Points";
            }
            g.setFont(fitFont(g, area, FONT_MEDIUM, Font.PLAIN, maxTextWidth, playerLines));
            for (int i = 0; i < playerLines.length; i++) {
                g.drawString(playerLines[i], left, y + (i * lineStep));
            }
        }
    }

    
    public void mousePressed(MouseEvent e) 
    {
        if (game == null || game.isGameOver()) return;

        Rectangle area = getArea();
        Point p = e.getPoint();

                // Schadenfreude popup: pick the 2-chip color.
        if (game.isAwaitingSchadenfreude()) {
            List<String> colors = game.getSchadenfreudeColors();
            List<Rectangle> btns = schadenfreudeButtons(area, colors.size());
            for (int i = 0; i < btns.size(); i++) {
                if (btns.get(i).contains(p)) {
                    game.chooseSchadenfreudeChip(colors.get(i));
                    break;
                }
            }
            repaint();
            return;
        }

                // Dice popup: Roll first, then Continue.
        if (game.isAwaitingDiceRoll() || diceResultVisible) {
            if (toPixels(FORTUNE_CONTINUE_BTN, area).contains(p)) {
                if (game.isAwaitingDiceRoll()) {
                    game.rollDiceAndContinue();
                    diceResultVisible = true;
                } else {
                    diceResultVisible = false;
                    repaint();
                    checkBrewingFinished();
                    return;
                }
            }
            repaint();
            return;
        }
        // Handle the Fortune card notice before any other game controls.
if (fortuneNoticeVisible) {
    if (toPixels(FORTUNE_CONTINUE_BTN, area).contains(p)) {
        fortuneNoticeVisible = false;
    }

    repaint();
    return;
}

        if (game.isChoosing()) {
            if (toPixels(COINS_BTN, area).contains(p)) {
                game.choose(true);
            } else if (toPixels(POINTS_BTN, area).contains(p)) {
                game.choose(false);
            }
        } else if (game.isBrewing()) {

            if (toPixels(WELL_STIRRED_BTN, area).contains(p)) {
                Player cur = game.getCurrentPlayer();
                if (cur != null) {
                    game.useWellStirred(cur);
                }
            }

 
            List<Player> players = game.getPlayers();

            for (int i = 0; i < Math.min(players.size(), POT_CELLS.length); i++) {
                if (potContentRect(i, area).contains(p)) {
                    game.selectPlayer(players.get(i));
                }
            }

            if (toPixels(DRAW_BTN, area).contains(p)) {
                if (canDrawCurrent()) game.drawForCurrentPlayer();

            } else if (toPixels(STOP_BTN, area).contains(p)) {
                if (canDrawCurrent()) game.stopCurrentPlayer();

            } else if (toPixels(DRAW_ALL_BTN, area).contains(p)) {
                if (canDrawAny()) game.drawOneForAll();

            } else if (toPixels(FLASK_BTN, area).contains(p)) {
                Player current = game.getCurrentPlayer();

                if (current != null) {
                    int index = game.getPlayers().indexOf(current);
                    if (index >= 0) {
                        game.useFlask(index);
                    }
                }
            }
        }

        repaint();
        checkBrewingFinished();
    }


    public void mouseClicked(MouseEvent e) {}
    public void mouseExited(MouseEvent e) {}
    public void mouseEntered(MouseEvent e) {}
    public void mouseReleased(MouseEvent e) {}
    //newest commit is Quacks finished
}