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

/**
 * Brewing screen.
 *
 * Layout: the four pots sit in a 2x2 grid on the left (player 1 top-left, 2 top-right,
 * 3 bottom-left, 4 bottom-right). The right margin holds the fortune card, a scoreboard
 * and the three action buttons. An orange box marks the current player's pot.
 *
 * Scaling: every position, size and font size is a FRACTION of the drawing area (the largest
 * centred rectangle with the original 3024x1964 proportions that fits in the panel), never a
 * pixel value. Painting and mouse hit-testing use the same rectangles.
 */
public class QuacksBrewPanel extends JPanel implements MouseListener {
    private Game game;
    private BufferedImage background, board, rPot, bPot, gPot, yPot;
    private BufferedImage blueFlask, blueRattail, bDrop, greenFlask, greenRattail, gDrop, redFlask, redRattail, rDrop, yellowFlask, yellowRattail, yDrop;
    private int numPlayers = 4;
    private int[] xSpots;
    private int[] ySpots;

    // Visible (non-transparent) part of each pot picture, so chips line up with the artwork
    private final Map<BufferedImage, Rectangle> contentBounds = new IdentityHashMap<>();

    // Chip pictures, looked up once per colour+value (null = no picture found, a plain disc is drawn instead)
    private final Map<String, BufferedImage> chipImageCache = new HashMap<>();

    // ------------------------------------------------------------------
    // LAYOUT (fractions of the drawing area)
    // ------------------------------------------------------------------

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
    private static final Rectangle2D.Double DRAW_BTN       = rel(2330, 1160, 664, 170);
    private static final Rectangle2D.Double STOP_BTN       = rel(2330, 1350, 664, 170);
    private static final Rectangle2D.Double DRAW_ALL_BTN   = rel(2330, 1540, 664, 170);

    // "Pot exploded" dialog, centred over the pot grid
    private static final Rectangle2D.Double CHOICE_BOX     = rel(710, 830, 900, 330);
    private static final Rectangle2D.Double COINS_BTN      = rel(760, 970, 380, 150);
    private static final Rectangle2D.Double POINTS_BTN     = rel(1180, 970, 380, 150);

    // Game over box, centred on the screen
    private static final Rectangle2D.Double GAME_OVER_BOX  = rel(492, 622, 2040, 720);

    // Font heights, as a fraction of the drawing-area height
    private static final double FONT_SMALL  = 0.016;
    private static final double FONT_MEDIUM = 0.022;
    private static final double FONT_LARGE  = 0.030;
    private static final double FONT_TITLE  = 0.042;
    private static final double TEXT_PAD    = 0.007;   // fraction of drawing-area width

    private static final Color ORANGE = new Color(255, 140, 0);

    // ------------------------------------------------------------------
    // THE POT SPOTS
    // Centre of each of the 54 green spots (space 0 in the middle, spiralling out to space 53),
    // measured on the pot artwork. x is a fraction of the artwork's visible width, and y is
    // ALSO a fraction of the visible width (so it stays correct whatever the pot's height is).
    // ------------------------------------------------------------------
    private static final double[][] POT_SPOTS = {
        {0.4597, 0.3007}, {0.5346, 0.3237}, {0.5864, 0.2776},
        {0.5426, 0.2189}, {0.4643, 0.2166}, {0.3848, 0.2362},
        {0.3439, 0.2884}, {0.3697, 0.3522}, {0.4368, 0.3936},
        {0.5176, 0.4024}, {0.5958, 0.3817}, {0.6590, 0.3425},
        {0.6826, 0.2777}, {0.6592, 0.2135}, {0.6021, 0.1648},
        {0.5241, 0.1423}, {0.4466, 0.1446}, {0.3694, 0.1609},
        {0.3057, 0.1942}, {0.2644, 0.2488}, {0.2546, 0.3136},
        {0.2803, 0.3797}, {0.3363, 0.4308}, {0.4107, 0.4658},
        {0.4921, 0.4757}, {0.5822, 0.4710}, {0.6589, 0.4438},
        {0.7212, 0.3991}, {0.7592, 0.3370}, {0.7731, 0.2666},
        {0.7519, 0.2011}, {0.7114, 0.1449}, {0.6453, 0.1023},
        {0.5689, 0.0787}, {0.4892, 0.0730}, {0.4074, 0.0803},
        {0.3326, 0.0987}, {0.2680, 0.1313}, {0.2108, 0.1736},
        {0.1768, 0.2289}, {0.1611, 0.2927}, {0.1708, 0.3630},
        {0.2017, 0.4270}, {0.2586, 0.4810}, {0.3281, 0.5204},
        {0.4085, 0.5461}, {0.4967, 0.5563}, {0.5827, 0.5519},
        {0.6702, 0.5293}, {0.7435, 0.4871}, {0.7968, 0.4354},
        {0.8327, 0.3712}, {0.8447, 0.3005}, {0.8424, 0.2002},
    };
    private static final double DEFAULT_POT_ASPECT = 868.0 / 691.0;   // width / height, used only if a pot image is missing
    private static final double CHIP_DIAMETER = 0.066;                 // fraction of the pot's visible width
    private static final double DROP_WIDTH = 0.080;                    // the drop marker, fraction of the pot's visible width

    // ------------------------------------------------------------------
    // SCALING HELPERS
    // ------------------------------------------------------------------

    /** Largest centred rectangle with the design aspect ratio that fits in this panel. */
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

    /** Like font(), but shrinks the size until every text fits within maxWidth pixels. */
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

    // ------------------------------------------------------------------
    // SETUP
    // ------------------------------------------------------------------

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
            blueRattail = safeRead("Image/BlueRattail");
            greenFlask = safeRead("Image/GreenFlask");
            greenRattail = safeRead("Image/GreenRattail");
            redFlask = safeRead("Image/RedFlask");
            yellowFlask = safeRead("Image/YellowFlask");
            yellowRattail = safeRead("Image/YellowRattail");

        } catch (Exception e) {
            System.out.println("Error loading QuacksBrewPanel images: " + e.getMessage());
        }
        setFocusable(true);
        addMouseListener(this);
    }

    private BufferedImage safeRead(String path) {
        try {
            return ImageIO.read(QuacksBrewPanel.class.getResource(path));
        } catch (Exception e) {
            return null;
        }
    }

    /** The pot picture for a player: green, blue, red, yellow in seat order. */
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

    /** The non-transparent part of an image (so chips line up even if the picture has empty margins). */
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

    // ------------------------------------------------------------------
    // GAME STATE HELPERS
    // ------------------------------------------------------------------

    /** The player whose turn it is: the one choosing a reward, otherwise the current player. */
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

    // ------------------------------------------------------------------
    // PAINTING
    // ------------------------------------------------------------------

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

    /** Where a player's pot is drawn: the visible part of the artwork, fitted and centred in its grid cell. */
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
            drawChips(g, area, p, pot);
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

    /** Centre of a pot space, in pixels, for a pot drawn at the given rectangle. */
    private Point spotCenter(int space, Rectangle pot) {
        int s = Math.max(0, Math.min(space, POT_SPOTS.length - 1));
        return new Point(pot.x + (int) Math.round(POT_SPOTS[s][0] * pot.width),
                         pot.y + (int) Math.round(POT_SPOTS[s][1] * pot.width));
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

    /** The board's own drop (green board = green drop, ...) on its first spot. Chips are counted from here. */
    private void drawDrop(Graphics2D g, Player p, Rectangle pot, int seat) {
        Point c = spotCenter(p.getStartPosition(), pot);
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

    // ---- chips -------------------------------------------------------

    /**
     * Picture for an ingredient chip. Uses the Ingredient's own image if it has one; otherwise looks in the
     * Image folder under the names listed below (first match wins) and remembers the result. If nothing is
     * found, null is returned and a plain coloured disc is drawn, and the names that were tried are printed once.
     */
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

    /**
     * Draws the chips in a player's pot. Each chip sits on the space the game recorded for it: the chip's
     * value in spaces after the previous chip (the first chip counts from the drop).
     */
    private void drawChips(Graphics2D g, Rectangle area, Player p, Rectangle pot) {
        List<Ingredient> chips = p.getPot();
        List<Integer> spaces = p.getPotSpaces();
        int d = (int) Math.round(CHIP_DIAMETER * pot.width);
        g.setFont(font(area, FONT_SMALL, Font.BOLD).deriveFont((float) Math.max(8, d * 0.55)));

        int running = p.getStartPosition();   // fallback if the game did not record a chip's space
        for (int i = 0; i < chips.size(); i++) {
            Ingredient chip = chips.get(i);
            running += chip.getValue();
            int space = (i < spaces.size()) ? spaces.get(i) : running;
            Point c = spotCenter(space, pot);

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
                + "  |  bag " + p.getBag().size() + "  |  " + status;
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
        BufferedImage img = current == null ? null : current.getImage();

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
        String[] labels = {"Draw Chip", "Stop", "Draw From All Bags"};
        Font f = fitFont(g, area, FONT_LARGE, Font.BOLD, (int) (all.width * 0.88), labels);

        drawButton(g, draw, new Color(40, 140, 60), labels[0], canDrawCurrent(), f);
        drawButton(g, stop, new Color(180, 50, 50), labels[1], canDrawCurrent(), f);
        drawButton(g, all, new Color(50, 100, 180), labels[2], canDrawAny(), f);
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

    // ------------------------------------------------------------------
    // INPUT
    // ------------------------------------------------------------------

    public void mousePressed(MouseEvent e) {
        if (game == null || game.isGameOver()) return;

        Rectangle area = getArea();
        Point p = e.getPoint();

        if (game.isChoosing()) {
            if (toPixels(COINS_BTN, area).contains(p)) {
                game.choose(true);
            } else if (toPixels(POINTS_BTN, area).contains(p)) {
                game.choose(false);
            }
        } else if (game.isBrewing()) {
            if (toPixels(DRAW_BTN, area).contains(p)) {
                if (canDrawCurrent()) game.drawForCurrentPlayer();
            } else if (toPixels(STOP_BTN, area).contains(p)) {
                if (canDrawCurrent()) game.stopCurrentPlayer();
            } else if (toPixels(DRAW_ALL_BTN, area).contains(p)) {
                if (canDrawAny()) game.drawOneForAll();
            }
        }
        repaint();
    }

    public void mouseClicked(MouseEvent e) {}
    public void mouseExited(MouseEvent e) {}
    public void mouseEntered(MouseEvent e) {}
    public void mouseReleased(MouseEvent e) {}
}