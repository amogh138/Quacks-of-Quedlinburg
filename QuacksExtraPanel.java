import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.geom.Rectangle2D;
import java.awt.image.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.swing.*;

public class QuacksExtraPanel extends JPanel implements MouseListener
{
    private BufferedImage selectSet, menu, rPg1, rPg2, rPg3, rPg4, rPg5, rPg6, rPg7, rPg8, pNum, busted, fCard, vBoard, yDrop, gDrop, rDrop, bDrop;
    private BufferedImage q1, q2, q3, q4, board, fMarker, winner;
    private BufferedImage bPhase21, bPhase22, bPhase23, bPhase24, bPhase31, bPhase32, bPhase33, bPhase34;
    private BufferedImage bFCard1, bFCard2, bFCard3, bFCard4, bFCard5, bFCard6, bFCard7, bFCard8, bFCard9;
    private BufferedImage pFCard1, pFCard2, pFCard3, pFCard4, pFCard5, pFCard6, pFCard7, pFCard8, pFCard9;

    private Game game;
    Player p1, p2, p3, p4;
    IngredientSet startSet;

    private final QuacksFrame temp;

    public static boolean doneDrawing;
    public boolean startBrewing;

    private int selectedSet;
    private String selectedMarket;
    public static int numPlayers;
    private int rNum;
    private int cPlay;
    private int gDSpot = 0; 
    private int rDSpot = 0; 
    private int bDSpot = 0; 
    private int yDSpot = 0; 
    
    private String choice = "menu";
    private BufferedImage activeDrawnCard = null; 
    
    private ArrayList<BufferedImage> fortuneDeck = new ArrayList<>();

    private static final double BASE_W = 3024.0;
    private static final double BASE_H = 1964.0;

    // Uniform scaling & centering helpers
    private double getScale() {
        return Math.min((double) getWidth() / BASE_W, (double) getHeight() / BASE_H);
    }

    private int getOffsetX() {
        return (int) Math.round((getWidth() - (BASE_W * getScale())) / 2.0);
    }

    private int getOffsetY() {
        return (int) Math.round((getHeight() - (BASE_H * getScale())) / 2.0);
    }

    private int scaleX(double origX) {
        return getOffsetX() + (int) Math.round(origX * getScale());
    }

    private int scaleY(double origY) {
        return getOffsetY() + (int) Math.round(origY * getScale());
    }

    private int toBaseX(int mouseX) {
        return (int) Math.round((mouseX - getOffsetX()) / getScale());
    }

    private int toBaseY(int mouseY) {
        return (int) Math.round((mouseY - getOffsetY()) / getScale());
    }

    // ------------------------------------------------------------------
    // BUTTONS DRAWN ON TOP OF THE ARTWORK
    // Each one is defined ONCE, as a fraction of the drawing area, and used by BOTH
    // paint() and mousePressed(). That is what keeps a button's hitbox exactly where
    // the button is drawn, at any window size.
    // (Clickable areas that are part of the background artwork itself stay in
    // mousePressed in artwork coordinates, since they must line up with the picture.)
    // ------------------------------------------------------------------
    private static Rectangle2D.Double rel(double x, double y, double w, double h) {
        return new Rectangle2D.Double(x / BASE_W, y / BASE_H, w / BASE_W, h / BASE_H);
    }

    private static final Rectangle2D.Double BACK_BTN        = rel(30, 30, 200, 100);
    private static final Rectangle2D.Double PHASE_BTN       = rel(332, 838, 100, 50);
    private static final Rectangle2D.Double MOVE_DROP_BTN   = rel(BASE_W / 2.0 - 75, 1750, 150, 50);
    // Fortune-card screen. The card picture baked into FortuneCard.png (left side) is
    // CARD_W x CARD_H at (CARD_MARGIN, CARD_Y) in artwork coordinates. The card you draw is
    // shown on the opposite side at exactly the same size, mirrored around the screen centre.
    // If you ever change FortuneCard.png, these four numbers are the only ones to update.
    private static final double CARD_MARGIN = 173;
    private static final double CARD_Y      = 248;
    private static final double CARD_W      = 864;
    private static final double CARD_H      = 1519;
    private static final Rectangle2D.Double DRAWN_CARD = rel(BASE_W - CARD_MARGIN - CARD_W, CARD_Y, CARD_W, CARD_H);

    // "Start brewing" sits centred under the Draw Card button (which is centred on the screen).
    private static final double START_BREW_W = 488;
    private static final double START_BREW_H = 156;
    private static final Rectangle2D.Double START_BREW_BTN =
            rel(BASE_W / 2.0 - START_BREW_W / 2.0, 1295, START_BREW_W, START_BREW_H);

    /** The centred, aspect-correct rectangle the artwork is drawn into. */
    private Rectangle area() {
        double scale = getScale();
        return new Rectangle(getOffsetX(), getOffsetY(),
                (int) Math.round(BASE_W * scale), (int) Math.round(BASE_H * scale));
    }

    private Rectangle toPixels(Rectangle2D.Double f) {
        Rectangle a = area();
        return new Rectangle(
                a.x + (int) Math.round(f.x * a.width),
                a.y + (int) Math.round(f.y * a.height),
                (int) Math.round(f.width * a.width),
                (int) Math.round(f.height * a.height));
    }

    private boolean hit(Rectangle2D.Double btn, MouseEvent e) {
        return toPixels(btn).contains(e.getPoint());
    }

    /** Draws a filled button with its label centred and sized to fit. */
    private void drawButton(Graphics g, Rectangle2D.Double btn, Color fill, String label) {
        drawButton(g, btn, fill, label, 0.9);
    }

    private void drawButton(Graphics g, Rectangle2D.Double btn, Color fill, String label, double maxTextWidthFraction) {
        Rectangle r = toPixels(btn);
        g.setColor(fill);
        g.fillRect(r.x, r.y, r.width, r.height);

        int size = Math.max(8, (int) Math.round(r.height * 0.45));
        Font f = new Font("Arial", Font.BOLD, size);
        FontMetrics fm = g.getFontMetrics(f);
        while (size > 8 && fm.stringWidth(label) > r.width * maxTextWidthFraction) {
            size--;
            f = f.deriveFont((float) size);
            fm = g.getFontMetrics(f);
        }
        g.setFont(f);
        g.setColor(Color.WHITE);
        g.drawString(label,
                r.x + (r.width - fm.stringWidth(label)) / 2,
                r.y + (r.height - fm.getHeight()) / 2 + fm.getAscent());
    }

    // ------------------------------------------------------------------
    // START SCREEN (title artwork with its two wooden buttons)
    // The artwork keeps its own proportions, is centred in the window, and is sized as a
    // fraction of the drawing area, so it looks the same at every window size. The two
    // buttons are baked into the picture, so their click areas are stored as fractions of
    // the PICTURE (x, y, width, height). If the picture is resized they move with it.
    // ------------------------------------------------------------------
    private static final double MENU_ART_HEIGHT = 0.864;            // fraction of the drawing-area height
    private static final double MENU_ART_ASPECT_FALLBACK = 1616.0 / 1640.0; // only used if the image failed to load
    private static final double[] START_GAME_PLAQUE  = {0.2970, 0.3494, 0.3546, 0.0835};
    private static final double[] HOW_TO_PLAY_PLAQUE = {0.2939, 0.4530, 0.3577, 0.0829};

    /** Where the title artwork is drawn, in pixels: centred, undistorted, scaled with the window. */
    private Rectangle menuArtRect() {
        Rectangle a = area();
        double aspect = (menu != null && menu.getHeight() > 0)
                ? (double) menu.getWidth() / menu.getHeight()
                : MENU_ART_ASPECT_FALLBACK;
        int h = (int) Math.round(MENU_ART_HEIGHT * a.height);
        int w = (int) Math.round(h * aspect);
        return new Rectangle(a.x + (a.width - w) / 2, a.y + (a.height - h) / 2, w, h);
    }

    /** Converts a plaque's picture-relative fractions into a pixel rectangle. */
    private Rectangle menuPlaque(double[] f) {
        Rectangle art = menuArtRect();
        return new Rectangle(
                art.x + (int) Math.round(f[0] * art.width),
                art.y + (int) Math.round(f[1] * art.height),
                (int) Math.round(f[2] * art.width),
                (int) Math.round(f[3] * art.height));
    }

    // ------------------------------------------------------------------
    // RULES PAGES
    // Each page keeps its own proportions, is centred, and is sized as a fraction of the
    // drawing area, so it looks the same at every window size (wood visible on both sides).
    // The BACK / NEXT arrows are part of each page's artwork and sit in a slightly different
    // place on every page, so each page has its own click rectangles, stored as fractions of
    // the PAGE: {nextX, nextY, nextW, nextH,  backX, backY, backW, backH}. Zeros = no arrow.
    // ------------------------------------------------------------------
    private static final double RULES_ART_HEIGHT = 0.894;                 // fraction of the drawing-area height
    private static final double RULES_ART_ASPECT_FALLBACK = 1262.0 / 1697.0; // only used if the image failed to load
    private static final double[][] RULES_ARROWS = {
        /* page 1 */ {0.4905, 0.9493, 0.1173, 0.0442,   0, 0, 0, 0},
        /* page 2 */ {0.5254, 0.9481, 0.1149, 0.0436,   0.3986, 0.9481, 0.1173, 0.0436},
        /* page 3 */ {0.4802, 0.9511, 0.1173, 0.0436,   0.3534, 0.9511, 0.1173, 0.0436},
        /* page 4 */ {0.4865, 0.9493, 0.1157, 0.0454,   0.3597, 0.9493, 0.1173, 0.0454},
        /* page 5 */ {0.5016, 0.9629, 0.0927, 0.0348,   0.4089, 0.9629, 0.0935, 0.0348},
        /* page 6 */ {0.5103, 0.9629, 0.0919, 0.0348,   0.4168, 0.9629, 0.0927, 0.0348},
        /* page 7 */ {0.5016, 0.9641, 0.0927, 0.0354,   0.4081, 0.9641, 0.0927, 0.0354},
        /* page 8 */ {0, 0, 0, 0,   0.4184, 0.9611, 0.0927, 0.0354},
    };

    /** Where a rules page is drawn, in pixels: centred, undistorted, scaled with the window. */
    private Rectangle rulesArtRect(BufferedImage img) {
        Rectangle a = area();
        double aspect = (img != null && img.getHeight() > 0)
                ? (double) img.getWidth() / img.getHeight()
                : RULES_ART_ASPECT_FALLBACK;
        int h = (int) Math.round(RULES_ART_HEIGHT * a.height);
        int w = (int) Math.round(h * aspect);
        return new Rectangle(a.x + (a.width - w) / 2, a.y + (a.height - h) / 2, w, h);
    }

    /** Click rectangle (pixels) of a page's NEXT or BACK arrow; empty if that page has none. */
    private Rectangle rulesArrow(int pageNum, boolean next, Rectangle page) {
        if (pageNum < 1 || pageNum > RULES_ARROWS.length) return new Rectangle();
        double[] r = RULES_ARROWS[pageNum - 1];
        int o = next ? 0 : 4;
        if (r[o + 2] == 0) return new Rectangle();
        return new Rectangle(
                page.x + (int) Math.round(r[o] * page.width),
                page.y + (int) Math.round(r[o + 1] * page.height),
                (int) Math.round(r[o + 2] * page.width),
                (int) Math.round(r[o + 3] * page.height));
    }

    private void startBrewingPhase() {
        if (temp != null) {
            temp.setGame(game);
            temp.setStartBrewing(true);
        }
    }

    public QuacksExtraPanel() {
        this(null);
    }

    public QuacksExtraPanel(QuacksFrame frame) {
        this.temp = frame;
        try {
            board = ImageIO.read(QuacksExtraPanel.class.getResource("Image/Background.png"));
            winner = ImageIO.read(QuacksExtraPanel.class.getResource("Image/Winner.png"));
            fMarker = ImageIO.read(QuacksExtraPanel.class.getResource("Image/FlameMarker.png"));
            selectSet = ImageIO.read(QuacksExtraPanel.class.getResource("Image/SetSelect.png"));
            menu = ImageIO.read(QuacksExtraPanel.class.getResource("Image/MainMenu.png"));
            pNum = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PlayerNum.png"));
            busted = ImageIO.read(QuacksExtraPanel.class.getResource("Image/busted.png"));
            fCard = ImageIO.read(QuacksExtraPanel.class.getResource("Image/FortuneCard.png"));
            vBoard = ImageIO.read(QuacksExtraPanel.class.getResource("Image/VictoryBoard.png"));
            yDrop = ImageIO.read(QuacksExtraPanel.class.getResource("Image/yDrop.png"));
            rDrop = ImageIO.read(QuacksExtraPanel.class.getResource("Image/rDrop.png"));
            bDrop = ImageIO.read(QuacksExtraPanel.class.getResource("Image/bDrop.png"));
            gDrop = ImageIO.read(QuacksExtraPanel.class.getResource("Image/gDrop.png"));

            bPhase24 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/buyPhase.png"));
            bPhase23 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/buyPhase23.png"));
            bPhase22 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/buyPhase22.png"));
            bPhase21 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/buyPhase21.png"));
            bPhase34 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/buyPhase34.png"));
            bPhase33 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/buyPhase33.png"));
            bPhase32 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/buyPhase32.png"));
            bPhase31 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/buyPhase31.png"));

            q1 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/quack1.png"));
            q2 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/quack2.png"));
            q3 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/quack3.png"));
            q4 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/quack4.png"));

            rPg1 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/RulesPg1.png"));
            rPg2 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/RulesPg2.png"));
            rPg3 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/RulesPg3.png"));
            rPg4 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/RulesPg4.png"));
            rPg5 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/RulesPg5.png"));
            rPg6 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/RulesPg6.png"));
            rPg7 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/RulesPg7.png"));
            rPg8 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/RulesPg8.png"));
            
            bFCard1 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/BlueCard1.png"));
            bFCard2 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/BlueCard2.png"));
            bFCard3 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/BlueCard3.png"));
            bFCard4 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/BlueCard4.png"));
            bFCard5 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/BlueCard5.png"));
            bFCard6 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/BlueCard6.png"));
            bFCard7 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/BlueCard7.png"));
            bFCard8 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/BlueCard8.png"));
            bFCard9 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/BlueCard9.png"));
            
            pFCard1 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PinkCard1.png"));
            pFCard2 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PinkCard2.png"));
            pFCard3 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PinkCard3.png"));
            pFCard4 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PinkCard4.png"));
            pFCard5 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PinkCard5.png"));
            pFCard6 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PinkCard6.png"));
            pFCard7 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PinkCard7.png"));
            pFCard8 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PinkCard8.png"));
            pFCard9 = ImageIO.read(QuacksExtraPanel.class.getResource("Image/PinkCard9.png"));

        } catch(Exception E) {
            System.out.println("Exception Error loading images: " + E.getMessage());
            return;
        }
        
        setFocusable(true);
        addMouseListener(this);
    }
    
    private void resetFortuneDeck() {
        fortuneDeck.clear();
        if (bFCard1 != null) fortuneDeck.add(bFCard1);
        if (bFCard2 != null) fortuneDeck.add(bFCard2);
        if (bFCard3 != null) fortuneDeck.add(bFCard3);
        if (bFCard4 != null) fortuneDeck.add(bFCard4);
        if (bFCard5 != null) fortuneDeck.add(bFCard5);
        if (bFCard6 != null) fortuneDeck.add(bFCard6);
        if (bFCard7 != null) fortuneDeck.add(bFCard7);
        if (bFCard8 != null) fortuneDeck.add(bFCard8);
        if (bFCard9 != null) fortuneDeck.add(bFCard9);
        
        if (pFCard1 != null) fortuneDeck.add(pFCard1);
        if (pFCard2 != null) fortuneDeck.add(pFCard2);
        if (pFCard3 != null) fortuneDeck.add(pFCard3);
        if (pFCard4 != null) fortuneDeck.add(pFCard4);
        if (pFCard5 != null) fortuneDeck.add(pFCard5);
        if (pFCard6 != null) fortuneDeck.add(pFCard6);
        if (pFCard7 != null) fortuneDeck.add(pFCard7);
        if (pFCard8 != null) fortuneDeck.add(pFCard8);
        if (pFCard9 != null) fortuneDeck.add(pFCard9);
        
        Collections.shuffle(fortuneDeck);
        activeDrawnCard = null;
    }
    
    public void paint(Graphics g) {
        super.paint(g);
        
        int panelWidth = getWidth();
        int panelHeight = getHeight();
        
        int drawX = getOffsetX();
        int drawY = getOffsetY();
        int drawW = (int) Math.round(BASE_W * getScale());
        int drawH = (int) Math.round(BASE_H * getScale());

        // 1. Draw the background (board/wooden background) across the entire window first
        if (board != null) {
            g.drawImage(board, 0, 0, panelWidth, panelHeight, null);
        }
        
        // 2. Draw ALL screens centered using drawX, drawY, drawW, drawH so visuals match hitboxes
        if (choice.equals("menu")) {
            if (menu != null) {
                Rectangle art = menuArtRect();
                g.drawImage(menu, art.x, art.y, art.width, art.height, null);
            }
        } 
        else if (choice.equals("setSelect")) {
            if (selectSet != null) g.drawImage(selectSet, drawX, drawY, drawW, drawH, null);
        } 
        else if (choice.equals("pNum")) {
            if (pNum != null) g.drawImage(pNum, drawX, drawY, drawW, drawH, null);
        } 
        else if (choice.equals("fCard")) {
        if (fCard != null) g.drawImage(fCard, drawX, drawY, drawW, drawH, null);
        
        if (activeDrawnCard != null) {
            // The drawn card: same size as the card picture on the left, mirrored to the right side
            Rectangle cardRect = toPixels(DRAWN_CARD);
            g.drawImage(activeDrawnCard, cardRect.x, cardRect.y, cardRect.width, cardRect.height, null);
            
            // Start brewing button (position/size come from START_BREW_BTN, shared with the click handler)
            drawButton(g, START_BREW_BTN, new Color(51, 99, 193), "START BREWING", 0.78);
        }
    } 
        else if (choice.equals("busted")) {
            if (busted != null) g.drawImage(busted, drawX, drawY, drawW, drawH, null);
        } 
        else if (choice.startsWith("rPg")) {
            BufferedImage ruleImg = getRuleImage(choice);
            if (ruleImg != null) {
                Rectangle page = rulesArtRect(ruleImg);
                g.drawImage(ruleImg, page.x, page.y, page.width, page.height, null);
            }
        }
        else if (choice.equals("bPhase24")) { if (bPhase24 != null) g.drawImage(bPhase24, drawX, drawY, drawW, drawH, null); }
        else if (choice.equals("bPhase23")) { if (bPhase23 != null) g.drawImage(bPhase23, drawX, drawY, drawW, drawH, null); }
        else if (choice.equals("bPhase22")) { if (bPhase22 != null) g.drawImage(bPhase22, drawX, drawY, drawW, drawH, null); }
        else if (choice.equals("bPhase21")) { if (bPhase21 != null) g.drawImage(bPhase21, drawX, drawY, drawW, drawH, null); }
        else if (choice.equals("bPhase34")) { if (bPhase34 != null) g.drawImage(bPhase34, drawX, drawY, drawW, drawH, null); }
        else if (choice.equals("bPhase33")) { if (bPhase33 != null) g.drawImage(bPhase33, drawX, drawY, drawW, drawH, null); }
        else if (choice.equals("bPhase32")) { if (bPhase32 != null) g.drawImage(bPhase32, drawX, drawY, drawW, drawH, null); }
        else if (choice.equals("bPhase31")) { if (bPhase31 != null) g.drawImage(bPhase31, drawX, drawY, drawW, drawH, null); }
        else if (choice.equals("vBoard")) {
            if (vBoard != null) {
                g.drawImage(vBoard, drawX, drawY, drawW, drawH, null);
                if (game != null) {
                    switch (rNum) {
                        case 1 -> g.drawImage(fMarker, scaleX(841), scaleY(428), (int)(94 * getScale()), (int)(135 * getScale()), null);
                        case 2 -> g.drawImage(fMarker, scaleX(1013), scaleY(683), (int)(90 * getScale()), (int)(158 * getScale()), null);
                        case 3 -> g.drawImage(fMarker, scaleX(1208), scaleY(441), (int)(90 * getScale()), (int)(158 * getScale()), null);
                        case 4 -> g.drawImage(fMarker, scaleX(1377), scaleY(678), (int)(90 * getScale()), (int)(158 * getScale()), null);
                        case 5 -> g.drawImage(fMarker, scaleX(1553), scaleY(448), (int)(90 * getScale()), (int)(158 * getScale()), null);
                        case 6 -> g.drawImage(fMarker, scaleX(1731), scaleY(677), (int)(90 * getScale()), (int)(158 * getScale()), null);
                        case 7 -> g.drawImage(fMarker, scaleX(1906), scaleY(439), (int)(90 * getScale()), (int)(158 * getScale()), null);
                        case 8 -> g.drawImage(fMarker, scaleX(2084), scaleY(682), (int)(90 * getScale()), (int)(158 * getScale()), null);
                        case 9 -> g.drawImage(fMarker, scaleX(2260), scaleY(440), (int)(90 * getScale()), (int)(158 * getScale()), null);
                        default -> {}
                    }
                }
            }
            
            // Render Green Drop
            if (gDrop != null) {
                switch (gDSpot) {
                    case 0 -> g.drawImage(gDrop, scaleX(544), scaleY(1154), (int)(126 * getScale()), (int)(106 * getScale()), null);
                    case 1 -> g.drawImage(gDrop, scaleX(174), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 2 -> g.drawImage(gDrop, scaleX(208), scaleY(1368), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 3 -> g.drawImage(gDrop, scaleX(320), scaleY(1242), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 4 -> g.drawImage(gDrop, scaleX(241), scaleY(1113), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 5 -> g.drawImage(gDrop, scaleX(333), scaleY(985), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 6 -> g.drawImage(gDrop, scaleX(264), scaleY(877), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 7 -> g.drawImage(gDrop, scaleX(388), scaleY(764), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 8 -> g.drawImage(gDrop, scaleX(293), scaleY(648), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 9 -> g.drawImage(gDrop, scaleX(421), scaleY(540), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 10 -> g.drawImage(gDrop, scaleX(306), scaleY(425), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 11 -> g.drawImage(gDrop, scaleX(410), scaleY(313), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 12 -> g.drawImage(gDrop, scaleX(347), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 13 -> g.drawImage(gDrop, scaleX(513), scaleY(194), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 14 -> g.drawImage(gDrop, scaleX(663), scaleY(196), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 15 -> g.drawImage(gDrop, scaleX(828), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 16 -> g.drawImage(gDrop, scaleX(984), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 17 -> g.drawImage(gDrop, scaleX(1137), scaleY(204), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 18 -> g.drawImage(gDrop, scaleX(1287), scaleY(197), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 19 -> g.drawImage(gDrop, scaleX(1460), scaleY(202), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 20 -> g.drawImage(gDrop, scaleX(1602), scaleY(197), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 21 -> g.drawImage(gDrop, scaleX(1783), scaleY(195), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 22 -> g.drawImage(gDrop, scaleX(1926), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 23 -> g.drawImage(gDrop, scaleX(2087), scaleY(205), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 24 -> g.drawImage(gDrop, scaleX(2245), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 25 -> g.drawImage(gDrop, scaleX(2416), scaleY(208), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 26 -> g.drawImage(gDrop, scaleX(2565), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 27 -> g.drawImage(gDrop, scaleX(2517), scaleY(326), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 28 -> g.drawImage(gDrop, scaleX(2610), scaleY(437), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 29 -> g.drawImage(gDrop, scaleX(2513), scaleY(542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 30 -> g.drawImage(gDrop, scaleX(2636), scaleY(649), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 31 -> g.drawImage(gDrop, scaleX(2550), scaleY(773), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 32 -> g.drawImage(gDrop, scaleX(2669), scaleY(892), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 33 -> g.drawImage(gDrop, scaleX(2593), scaleY(1005), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 34 -> g.drawImage(gDrop, scaleX(2683), scaleY(1120), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 35 -> g.drawImage(gDrop, scaleX(2592), scaleY(1242), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 36 -> g.drawImage(gDrop, scaleX(2729), scaleY(1380), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 37 -> g.drawImage(gDrop, scaleX(2736), scaleY(1549), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 38 -> g.drawImage(gDrop, scaleX(2555), scaleY(1542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 39 -> g.drawImage(gDrop, scaleX(2364), scaleY(1546), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 40 -> g.drawImage(gDrop, scaleX(2170), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 41 -> g.drawImage(gDrop, scaleX(2000), scaleY(1541), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 42 -> g.drawImage(gDrop, scaleX(1816), scaleY(1541), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 43 -> g.drawImage(gDrop, scaleX(1630), scaleY(1542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 44 -> g.drawImage(gDrop, scaleX(1445), scaleY(1548), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 45 -> g.drawImage(gDrop, scaleX(1247), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 46 -> g.drawImage(gDrop, scaleX(1079), scaleY(1543), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 47 -> g.drawImage(gDrop, scaleX(906), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 48 -> g.drawImage(gDrop, scaleX(727), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 49 -> g.drawImage(gDrop, scaleX(538), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 50 -> g.drawImage(gDrop, scaleX(345), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    default -> {}
                }
            }

            // Render Yellow Drop
            if (yDrop != null) {
                switch (yDSpot) {
                    case 0 -> g.drawImage(yDrop, scaleX(764), scaleY(1326), (int)(128 * getScale()), (int)(106 * getScale()), null);
                    case 1 -> g.drawImage(yDrop, scaleX(174), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 2 -> g.drawImage(yDrop, scaleX(208), scaleY(1368), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 3 -> g.drawImage(yDrop, scaleX(320), scaleY(1242), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 4 -> g.drawImage(yDrop, scaleX(241), scaleY(1113), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 5 -> g.drawImage(yDrop, scaleX(333), scaleY(985), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 6 -> g.drawImage(yDrop, scaleX(264), scaleY(877), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 7 -> g.drawImage(yDrop, scaleX(388), scaleY(764), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 8 -> g.drawImage(yDrop, scaleX(293), scaleY(648), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 9 -> g.drawImage(yDrop, scaleX(421), scaleY(540), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 10 -> g.drawImage(yDrop, scaleX(306), scaleY(425), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 11 -> g.drawImage(yDrop, scaleX(410), scaleY(313), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 12 -> g.drawImage(yDrop, scaleX(347), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 13 -> g.drawImage(yDrop, scaleX(513), scaleY(194), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 14 -> g.drawImage(yDrop, scaleX(663), scaleY(196), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 15 -> g.drawImage(yDrop, scaleX(828), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 16 -> g.drawImage(yDrop, scaleX(984), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 17 -> g.drawImage(yDrop, scaleX(1137), scaleY(204), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 18 -> g.drawImage(yDrop, scaleX(1287), scaleY(197), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 19 -> g.drawImage(yDrop, scaleX(1460), scaleY(202), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 20 -> g.drawImage(yDrop, scaleX(1602), scaleY(197), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 21 -> g.drawImage(yDrop, scaleX(1783), scaleY(195), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 22 -> g.drawImage(yDrop, scaleX(1926), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 23 -> g.drawImage(yDrop, scaleX(2087), scaleY(205), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 24 -> g.drawImage(yDrop, scaleX(2245), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 25 -> g.drawImage(yDrop, scaleX(2416), scaleY(208), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 26 -> g.drawImage(yDrop, scaleX(2565), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 27 -> g.drawImage(yDrop, scaleX(2517), scaleY(326), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 28 -> g.drawImage(yDrop, scaleX(2610), scaleY(437), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 29 -> g.drawImage(yDrop, scaleX(2513), scaleY(542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 30 -> g.drawImage(yDrop, scaleX(2636), scaleY(649), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 31 -> g.drawImage(yDrop, scaleX(2550), scaleY(773), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 32 -> g.drawImage(yDrop, scaleX(2669), scaleY(892), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 33 -> g.drawImage(yDrop, scaleX(2593), scaleY(1005), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 34 -> g.drawImage(yDrop, scaleX(2683), scaleY(1120), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 35 -> g.drawImage(yDrop, scaleX(2592), scaleY(1242), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 36 -> g.drawImage(yDrop, scaleX(2729), scaleY(1380), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 37 -> g.drawImage(yDrop, scaleX(2736), scaleY(1549), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 38 -> g.drawImage(yDrop, scaleX(2555), scaleY(1542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 39 -> g.drawImage(yDrop, scaleX(2364), scaleY(1546), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 40 -> g.drawImage(yDrop, scaleX(2170), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 41 -> g.drawImage(yDrop, scaleX(2000), scaleY(1541), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 42 -> g.drawImage(yDrop, scaleX(1816), scaleY(1541), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 43 -> g.drawImage(yDrop, scaleX(1630), scaleY(1542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 44 -> g.drawImage(yDrop, scaleX(1445), scaleY(1548), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 45 -> g.drawImage(yDrop, scaleX(1247), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 46 -> g.drawImage(yDrop, scaleX(1079), scaleY(1543), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 47 -> g.drawImage(yDrop, scaleX(906), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 48 -> g.drawImage(yDrop, scaleX(727), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 49 -> g.drawImage(yDrop, scaleX(538), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 50 -> g.drawImage(yDrop, scaleX(345), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    default -> {}
                }
            }

            // Render Blue Drop
            if (bDrop != null) {
                switch (bDSpot) {
                    case 0 -> g.drawImage(bDrop, scaleX(532), scaleY(1326), (int)(124 * getScale()), (int)(100 * getScale()), null);
                    case 1 -> g.drawImage(bDrop, scaleX(174), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 2 -> g.drawImage(bDrop, scaleX(208), scaleY(1368), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 3 -> g.drawImage(bDrop, scaleX(320), scaleY(1242), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 4 -> g.drawImage(bDrop, scaleX(241), scaleY(1113), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 5 -> g.drawImage(bDrop, scaleX(333), scaleY(985), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 6 -> g.drawImage(bDrop, scaleX(264), scaleY(877), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 7 -> g.drawImage(bDrop, scaleX(388), scaleY(764), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 8 -> g.drawImage(bDrop, scaleX(293), scaleY(648), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 9 -> g.drawImage(bDrop, scaleX(421), scaleY(540), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 10 -> g.drawImage(bDrop, scaleX(306), scaleY(425), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 11 -> g.drawImage(bDrop, scaleX(410), scaleY(313), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 12 -> g.drawImage(bDrop, scaleX(347), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 13 -> g.drawImage(bDrop, scaleX(513), scaleY(194), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 14 -> g.drawImage(bDrop, scaleX(663), scaleY(196), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 15 -> g.drawImage(bDrop, scaleX(828), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 16 -> g.drawImage(bDrop, scaleX(984), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 17 -> g.drawImage(bDrop, scaleX(1137), scaleY(204), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 18 -> g.drawImage(bDrop, scaleX(1287), scaleY(197), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 19 -> g.drawImage(bDrop, scaleX(1460), scaleY(202), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 20 -> g.drawImage(bDrop, scaleX(1602), scaleY(197), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 21 -> g.drawImage(bDrop, scaleX(1783), scaleY(195), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 22 -> g.drawImage(bDrop, scaleX(1926), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 23 -> g.drawImage(bDrop, scaleX(2087), scaleY(205), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 24 -> g.drawImage(bDrop, scaleX(2245), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 25 -> g.drawImage(bDrop, scaleX(2416), scaleY(208), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 26 -> g.drawImage(bDrop, scaleX(2565), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 27 -> g.drawImage(bDrop, scaleX(2517), scaleY(326), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 28 -> g.drawImage(bDrop, scaleX(2610), scaleY(437), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 29 -> g.drawImage(bDrop, scaleX(2513), scaleY(542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 30 -> g.drawImage(bDrop, scaleX(2636), scaleY(649), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 31 -> g.drawImage(bDrop, scaleX(2550), scaleY(773), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 32 -> g.drawImage(bDrop, scaleX(2669), scaleY(892), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 33 -> g.drawImage(bDrop, scaleX(2593), scaleY(1005), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 34 -> g.drawImage(bDrop, scaleX(2683), scaleY(1120), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 35 -> g.drawImage(bDrop, scaleX(2592), scaleY(1242), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 36 -> g.drawImage(bDrop, scaleX(2729), scaleY(1380), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 37 -> g.drawImage(bDrop, scaleX(2736), scaleY(1549), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 38 -> g.drawImage(bDrop, scaleX(2555), scaleY(1542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 39 -> g.drawImage(bDrop, scaleX(2364), scaleY(1546), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 40 -> g.drawImage(bDrop, scaleX(2170), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 41 -> g.drawImage(bDrop, scaleX(2000), scaleY(1541), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 42 -> g.drawImage(bDrop, scaleX(1816), scaleY(1541), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 43 -> g.drawImage(bDrop, scaleX(1630), scaleY(1542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 44 -> g.drawImage(bDrop, scaleX(1445), scaleY(1548), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 45 -> g.drawImage(bDrop, scaleX(1247), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 46 -> g.drawImage(bDrop, scaleX(1079), scaleY(1543), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 47 -> g.drawImage(bDrop, scaleX(906), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 48 -> g.drawImage(bDrop, scaleX(727), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 49 -> g.drawImage(bDrop, scaleX(538), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 50 -> g.drawImage(bDrop, scaleX(345), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    default -> {}
                }
            }

            // Render Red Drop
            if (rDrop != null) {
                switch (rDSpot) {
                    case 0 -> g.drawImage(rDrop, scaleX(768), scaleY(1134), (int)(126 * getScale()), (int)(110 * getScale()), null);
                    case 1 -> g.drawImage(rDrop, scaleX(174), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 2 -> g.drawImage(rDrop, scaleX(208), scaleY(1368), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 3 -> g.drawImage(rDrop, scaleX(320), scaleY(1242), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 4 -> g.drawImage(rDrop, scaleX(241), scaleY(1113), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 5 -> g.drawImage(rDrop, scaleX(333), scaleY(985), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 6 -> g.drawImage(rDrop, scaleX(264), scaleY(877), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 7 -> g.drawImage(rDrop, scaleX(388), scaleY(764), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 8 -> g.drawImage(rDrop, scaleX(293), scaleY(648), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 9 -> g.drawImage(rDrop, scaleX(421), scaleY(540), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 10 -> g.drawImage(rDrop, scaleX(306), scaleY(425), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 11 -> g.drawImage(rDrop, scaleX(410), scaleY(313), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 12 -> g.drawImage(rDrop, scaleX(347), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 13 -> g.drawImage(rDrop, scaleX(513), scaleY(194), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 14 -> g.drawImage(rDrop, scaleX(663), scaleY(196), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 15 -> g.drawImage(rDrop, scaleX(828), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 16 -> g.drawImage(rDrop, scaleX(984), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 17 -> g.drawImage(rDrop, scaleX(1137), scaleY(204), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 18 -> g.drawImage(rDrop, scaleX(1287), scaleY(197), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 19 -> g.drawImage(rDrop, scaleX(1460), scaleY(202), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 20 -> g.drawImage(rDrop, scaleX(1602), scaleY(197), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 21 -> g.drawImage(rDrop, scaleX(1783), scaleY(195), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 22 -> g.drawImage(rDrop, scaleX(1926), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 23 -> g.drawImage(rDrop, scaleX(2087), scaleY(205), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 24 -> g.drawImage(rDrop, scaleX(2245), scaleY(206), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 25 -> g.drawImage(rDrop, scaleX(2416), scaleY(208), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 26 -> g.drawImage(rDrop, scaleX(2565), scaleY(200), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 27 -> g.drawImage(rDrop, scaleX(2517), scaleY(326), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 28 -> g.drawImage(rDrop, scaleX(2610), scaleY(437), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 29 -> g.drawImage(rDrop, scaleX(2513), scaleY(542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 30 -> g.drawImage(rDrop, scaleX(2636), scaleY(649), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 31 -> g.drawImage(rDrop, scaleX(2550), scaleY(773), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 32 -> g.drawImage(rDrop, scaleX(2669), scaleY(892), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 33 -> g.drawImage(rDrop, scaleX(2593), scaleY(1005), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 34 -> g.drawImage(rDrop, scaleX(2683), scaleY(1120), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 35 -> g.drawImage(rDrop, scaleX(2592), scaleY(1242), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 36 -> g.drawImage(rDrop, scaleX(2729), scaleY(1380), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 37 -> g.drawImage(rDrop, scaleX(2736), scaleY(1549), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 38 -> g.drawImage(rDrop, scaleX(2555), scaleY(1542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 39 -> g.drawImage(rDrop, scaleX(2364), scaleY(1546), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 40 -> g.drawImage(rDrop, scaleX(2170), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 41 -> g.drawImage(rDrop, scaleX(2000), scaleY(1541), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 42 -> g.drawImage(rDrop, scaleX(1816), scaleY(1541), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 43 -> g.drawImage(rDrop, scaleX(1630), scaleY(1542), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 44 -> g.drawImage(rDrop, scaleX(1445), scaleY(1548), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 45 -> g.drawImage(rDrop, scaleX(1247), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 46 -> g.drawImage(rDrop, scaleX(1079), scaleY(1543), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 47 -> g.drawImage(rDrop, scaleX(906), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 48 -> g.drawImage(rDrop, scaleX(727), scaleY(1544), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 49 -> g.drawImage(rDrop, scaleX(538), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    case 50 -> g.drawImage(rDrop, scaleX(345), scaleY(1535), (int)(96 * getScale()), (int)(80 * getScale()), null);
                    default -> {}
                }
            }
        }

        if (!choice.equals("menu")) {
            drawButton(g, BACK_BTN, new Color(120, 66, 18), "\u2190 Back");
        }
        
        if (choice.contains("bPhase")) {
            if (p1 != null && p2 != null && p3 != null && p4 != null) {
                String[] coins = {p1.getCoins()+" Coins", p2.getCoins()+" Coins", p3.getCoins()+" Coins", p4.getCoins()+" Coins"};
                String[] rubies = {p1.getRubies()+" Rubies", p2.getRubies()+" Rubies", p3.getRubies()+" Rubies", p4.getRubies()+" Rubies"};

                g.setColor(Color.WHITE);
                g.setFont(new Font("Arial", Font.BOLD, (int)(36 * getScale())));
                g.drawString(coins[0], scaleX(240), scaleY(187));
                g.drawString(coins[1], scaleX(240), scaleY(357));
                g.drawString(coins[2], scaleX(240), scaleY(559));
                g.drawString(coins[3], scaleX(240), scaleY(765));

                g.setColor(Color.RED);
                g.drawString(rubies[0], scaleX(453), scaleY(187));
                g.drawString(rubies[1], scaleX(453), scaleY(357));
                g.drawString(rubies[2], scaleX(453), scaleY(559));
                g.drawString(rubies[3], scaleX(453), scaleY(765));
            }

            String phaseLabel;
            if (cPlay == 0) phaseLabel = "Start";
            else if (cPlay < 4) phaseLabel = "Next";
            else if (cPlay == 4) phaseLabel = "Finish";
            else phaseLabel = "Continue";
            drawButton(g, PHASE_BTN, Color.GREEN, phaseLabel);
        }

        if (choice.equals("vBoard")) {
            drawButton(g, MOVE_DROP_BTN, Color.GREEN, "Move Drop");
        }

        if (choice.equals("winner")) {
            g.drawImage(winner, drawX, drawY, drawW, drawH, null);
            if (game != null && !game.determineWinners().isEmpty()) {
                String winnerName = game.determineWinners().get(0).getName();
                if (winnerName.equals("Player 1")) {
                    g.drawImage(q1, scaleX(252), scaleY(340), (int)(401 * getScale()), (int)(498 * getScale()), null);
                    g.drawImage(gDrop, scaleX(1086), scaleY(403), (int)(135 * getScale()), (int)(126 * getScale()), null);
                } else if (winnerName.equals("Player 2")) {
                    g.drawImage(q2, scaleX(252), scaleY(340), (int)(401 * getScale()), (int)(498 * getScale()), null);
                    g.drawImage(bDrop, scaleX(1086), scaleY(403), (int)(135 * getScale()), (int)(126 * getScale()), null);
                } else if (winnerName.equals("Player 3")) {
                    g.drawImage(q3, scaleX(252), scaleY(340), (int)(401 * getScale()), (int)(498 * getScale()), null);
                    g.drawImage(rDrop, scaleX(1086), scaleY(403), (int)(135 * getScale()), (int)(126 * getScale()), null);
                } else if (winnerName.equals("Player 4")) {
                    g.drawImage(q4, scaleX(252), scaleY(340), (int)(401 * getScale()), (int)(498 * getScale()), null);
                    g.drawImage(yDrop, scaleX(1086), scaleY(403), (int)(135 * getScale()), (int)(126 * getScale()), null);
                }
            }
        }
    }

    private BufferedImage getRuleImage(String page) {
        switch(page) {
            case "rPg1": return rPg1;
            case "rPg2": return rPg2;
            case "rPg3": return rPg3;
            case "rPg4": return rPg4;
            case "rPg5": return rPg5;
            case "rPg6": return rPg6;
            case "rPg7": return rPg7;
            case "rPg8": return rPg8;
            default: return rPg1;
        }
    }

    public void mousePressed(MouseEvent e) { 
        int x = toBaseX(e.getX());
        int y = toBaseY(e.getY());
        
        // Universal Back button check
        if (!choice.equals("menu") && hit(BACK_BTN, e)) {
            if (choice.equals("setSelect")) {
                choice = "menu";
            } else if (choice.equals("pNum")) {
                choice = "setSelect";
            } else if (choice.startsWith("bPhase")) {
                choice = "fCard";
            } else if (choice.startsWith("rPg")) {
                if (choice.equals("rPg1")) {
                    choice = "menu";
                } else {
                    int pageNum = Integer.parseInt(choice.substring(3)) - 1;
                    choice = "rPg" + pageNum;
                }
            } else if (choice.equals("busted")) {
                choice = "fCard";
            } else if (choice.equals("vBoard")) {
                choice = selectedMarket;
            }
            repaint();
            return;
        }

        // Main Menu screen
        if (choice.equals("menu")) {
            if (menuPlaque(START_GAME_PLAQUE).contains(e.getPoint())) {
                choice = "setSelect";
            } else if (menuPlaque(HOW_TO_PLAY_PLAQUE).contains(e.getPoint())) {
                choice = "rPg1";
            }
        } 
        // Ingredient Set Selection screen
        else if (choice.equals("setSelect")) {
            if (x >= 318 && x <= 1266 && y >= 312 && y <= 874) {
                selectedSet = 1;
                choice = "pNum";
                startSet = IngredientSet.getSet1();
            } else if (x >= 1652 && x <= 2592 && y >= 620 && y <= 1166) {
                selectedSet = 2;
                choice = "pNum";
                startSet = IngredientSet.getSet2();
            } else if (x >= 350 && x <= 1222 && y >= 1010 && y <= 1582) {
                selectedSet = 3;
                choice = "pNum";
                startSet = IngredientSet.getSet3();
            } else if (x >= 1590 && x <= 2516 && y >= 1254 && y <= 1806) {
                selectedSet = 4;
                startSet = IngredientSet.getSet4();
                choice = "pNum";
            }
        }
        // Player Number Selection screen
        else if (choice.equals("pNum")) {
            if (x >= 342 && x <= 1066 && y >= 310 && y <= 1022) {
                numPlayers = 1;
                p1 = new Player("Player 1", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p2 = new Player("Player 2", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p3 = new Player("Player 3", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p4 = new Player("Player 4", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());

                game = new Game(numPlayers, 1, startSet);
                game.startGame();
                rNum = 0;
                choice = "fCard";
                resetFortuneDeck();
            } else if (x >= 232 && x <= 1194 && y >= 1066 && y <= 1818) {
                numPlayers = 2;
                p1 = new Player("Player 1", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p2 = new Player("Player 2", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p3 = new Player("Player 3", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p4 = new Player("Player 4", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                
                game = new Game(numPlayers, 1, startSet);
                game.startGame();
                choice = "fCard";
                resetFortuneDeck();
            } else if (x >= 1672 && x <= 2750 && y >= 284 && y <= 1060) {
                numPlayers = 3;
                p1 = new Player("Player 1", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p2 = new Player("Player 2", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p3 = new Player("Player 3", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p4 = new Player("Player 4", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                
                game = new Game(numPlayers, 1, startSet);
                game.startGame();
                choice = "fCard";
                resetFortuneDeck();
            } else if (x >= 1678 && x <= 2662 && y >= 1094 && y <= 1824) {
                numPlayers = 4;
                p1 = new Player("Player 1", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p2 = new Player("Player 2", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p3 = new Player("Player 3", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                p4 = new Player("Player 4", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
                
                game = new Game(numPlayers, 1, startSet);
                game.startGame();
                choice = "fCard";
                resetFortuneDeck();
            }
        }
        // Fortune Card screen
        else if (choice.equals("fCard")) {
            if (activeDrawnCard == null && x >= 1162 && x <= 1858 && y >= 820 && y <= 1150) {
                if (!fortuneDeck.isEmpty()) {
                    activeDrawnCard = fortuneDeck.remove(0);
                    cPlay = 0;
                }
            } else if (activeDrawnCard != null && hit(START_BREW_BTN, e)) {
                startBrewingPhase();
            }
        }
        // Start Brewing Button -> CURRENTLY LEADS TO BREW PANEL
        else if (activeDrawnCard != null && x >= 632 && x <= 879 && y >= 613 && y <= 688) 
        {
            System.out.println("Start brewing clicked! Moving to brewing phase.");
            //add(new QuacksBrewPanel(game));
            if(numPlayers <= 2)
            {
            	if(selectedSet == 4)
            	{
            		//choice = selectedMarket = "bPhase24";
                    startBrewingPhase();
            		System.out.println("1-2 Players, Set4");
            	}
            	if(selectedSet == 3)
            	{
                    startBrewingPhase();
            		//choice = selectedMarket = "bPhase23";
            		System.out.println("1-2 Players, Set3");
            	}
            	if(selectedSet == 2)
            	{
                    startBrewingPhase();
            		//choice = selectedMarket = "bPhase22";
            		System.out.println("1-2 Players, Set2");
            	}
            	if(selectedSet == 1)
            	{
                    startBrewingPhase();
            		//choice = selectedMarket = "bPhase21";
            		System.out.println("1-2 Players, Set1");
            	}
            }
            else if(numPlayers > 2)
            {
            	if(selectedSet == 4)
            	{
                    startBrewingPhase();
                	//choice = selectedMarket = "bPhase34";
            		System.out.println("3-4 Players, Set4");
            	}
                if(selectedSet == 3)
            	{
                    startBrewingPhase();
            		//choice = selectedMarket = "bPhase33";
            		System.out.println("3-4 Players, Set3");
                }
            	if(selectedSet == 2)
            	{
                    startBrewingPhase();
            		//choice = selectedMarket = "bPhase32";
                	System.out.println("3-4 Players, Set2");
                }
            	if(selectedSet == 1)
            	{
                    temp.setStartBrewing(true);
            		//choice = selectedMarket = "bPhase31";
                	System.out.println("3-4 Players, Set1");
                }
            }
        }
        
            //Somehow make this trigger after 
            // else if(doneDrawing)
            // {
            //     if(numPlayers <= 2)
            //     {
            //     	if(selectedSet == 4)
            //     	{
            //     		choice = selectedMarket = "bPhase24";
            //     		System.out.println("1-2 Players, Set4");
            //     	}
            //     	if(selectedSet == 3)
            //     	{
            //     		choice = selectedMarket = "bPhase23";
            //     		System.out.println("1-2 Players, Set3");
            //     	}
            //     	if(selectedSet == 2)
            //     	{
            //     		choice = selectedMarket = "bPhase22";
            //     		System.out.println("1-2 Players, Set2");
            //     	}
            //     	if(selectedSet == 1)
            //     	{
            //     		choice = selectedMarket = "bPhase21";
            //     		System.out.println("1-2 Players, Set1");
            //     	}
            //     }
            //     else if(numPlayers > 2)
            //     {
            //     	if(selectedSet == 4)
            //     	{
            //     		choice = selectedMarket = "bPhase34";
            //     		System.out.println("3-4 Players, Set4");
            //     	}
            //     	if(selectedSet == 3)
            //     	{
            //     		choice = selectedMarket = "bPhase33";
            //     		System.out.println("3-4 Players, Set3");
            //     	}
            //     	if(selectedSet == 2)
            //     	{
            //     		choice = selectedMarket = "bPhase32";
            //     		System.out.println("3-4 Players, Set2");
            //     	}
            //     	if(selectedSet == 1)
            //     	{
            //     		choice = selectedMarket = "bPhase31";
            //     		System.out.println("3-4 Players, Set1");
            //     	}
            //     }
            // }   
        //BUYING PHASE SCREEN -> Buy Ingredients
        else if (choice.equals("bPhase21"))
        {
            game.getCurrentPlayer().setBuying(true);
            
            // Green
            //#1
            if (x >= 874 && x <= 903 && y >= 187 && y <= 234)
            {
                if (game.getCurrentPlayer().getCoins() >= 4)
                {
                    game.getCurrentPlayer().spendCoins(4);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 1-chip", "green", 1, 4, 1, "Ruby bonus", null));    
                }
                else
                    System.out.println("Not enough coins to buy Green 1-chip.");
            }
            //#2
            else if (x >= 910 && x <= 943 && y >= 181 && y <= 229)
            {
                if (game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 2-chip", "green", 2, 8, 1, "Ruby bonus", null));    
                }
                else
                    System.out.println("Not enough coins to buy Green 2-chip.");
            }
            //#3
            else if (x >= 953 && x <= 984 && y >= 181 && y <= 233)
            {
                if (game.getCurrentPlayer().getCoins() >= 14)
                {
                    game.getCurrentPlayer().spendCoins(14);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 4-chip", "green", 4, 14, 1, "Ruby bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 4-chip.");
            }
            
            // Black
            if (x >= 1227 && x <= 1268 && y >= 175 && y <= 223)
            {
                if (game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Black 1-chip", "black", 1, 10, 1, "Ruby bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Black 1-chip.");
            }
            
            // Red
            //#1
            if (x >= 852 && x <= 887 && y >= 424 && y <= 477)
            {
                if (game.getCurrentPlayer().getCoins() >= 6)
                {
                    game.getCurrentPlayer().spendCoins(6);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 1-chip", "red", 1, 6, 1, "Move based on value", null));
                } 
                else
                    System.out.println("Not enough coins to buy Red 1-chip.");
            }  
            //#2
            else if (x >= 892 && x <= 930 && y >= 421 && y <= 475)
            {
                if (game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 2-chip", "red", 2, 10, 1, "Move based on value", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 2-chip.");
            }
            //#3
            else if (x >= 938 && x <= 973 && y >= 422 && y <= 478)
            {
                if (game.getCurrentPlayer().getCoins() >= 16)
                {
                    game.getCurrentPlayer().spendCoins(16);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 4-chip", "red", 4, 16, 1, "Move based on value", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 4-chip.");
            }
            
            // Yellow
            //#1
            if (rNum >= 2 && x >= 1180 && x <= 1217 && y >= 422 && y <= 478)
            {
                if (game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 1-chip", "yellow", 1, 8, 1, "White chip removal", null));
                } 
                else
                    System.out.println("Not enough coins to buy Yellow 1-chip.");
            }  
            //#2
            else if (rNum >= 2 && x >= 1223 && x <= 1263 && y >= 417 && y <= 476)
            {
                if (game.getCurrentPlayer().getCoins() >= 12)
                {
                    game.getCurrentPlayer().spendCoins(12);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 2-chip", "yellow", 2, 12, 1, "White chip removal", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 2-chip.");
            }
            //#3
            else if (rNum >= 2 && x >= 1265 && x <= 1311 && y >= 418 && y <= 475)
            {
                if (game.getCurrentPlayer().getCoins() >= 18)
                {
                    game.getCurrentPlayer().spendCoins(18);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 4-chip", "yellow", 4, 18, 1, "White chip removal", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 4-chip.");
            }
            
            // Blue
            //#1
            if (x >= 814 && x <= 884 && y >= 646 && y <= 702)
            {
                if (game.getCurrentPlayer().getCoins() >= 5)
                {
                    game.getCurrentPlayer().spendCoins(5);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 1-chip", "blue", 1, 5, 1, "Draw from bag", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 1-chip.");
            }  
            //#2
            else if (x >= 890 && x <= 930 && y >= 645 && y <= 700)
            {
                if (game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 2-chip", "blue", 2, 10, 1, "Draw 2 chips", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 2-chip.");
            }
            //#3
            else if (x >= 937 && x <= 975 && y >= 643 && y <= 701)
            {
                if (game.getCurrentPlayer().getCoins() >= 19)
                {
                    game.getCurrentPlayer().spendCoins(19);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 4-chip", "blue", 4, 19, 1, "Draw 4 chips", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 4-chip.");
            }
            
            // Pink
            if (rNum == 3 && x >= 1237 && x <= 1280 && y >= 646 && y <= 702)
            {
                if (game.getCurrentPlayer().getCoins() >= 9)
                {
                    game.getCurrentPlayer().spendCoins(9);
                    game.getCurrentPlayer().addToBag(new Ingredient("Purple 1-chip", "purple", 1, 9, 1, "1 VP if 1 chip", null));
                }
                else
                    System.out.println("Not enough coins to buy Purple 1-chip.");
            }
            
            // Flask / Ruby actions (normalized to base coordinates around X: 1225-1608, Y: 1152-1324)
            if (game.getCurrentPlayer().isFlaskFilled() == false && x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if (game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().fillFlask();
                }
                else
                {
                    System.out.println("Not enough rubies to refill flask.");
                }
            }
            
            if (x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if (game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().moveDrop(1);
                }
                else
                {
                    System.out.println("Not enough rubies to move drop forward.");
                }
            }
            
            if (cPlay <= 4)
            {
                game.playTurn();
            }
            else if (cPlay >= 5)
            {
                game.playTurn();
                choice = "vBoard";
            }
            
            // Next / Continue button
            if (hit(PHASE_BTN, e))
            {
                if (cPlay <= 4)
                {
                    cPlay++;
                }
                else if (cPlay >= 5)
                {
                    choice = "vBoard";
                    System.out.println("Round number: "+ rNum);
                    game.evaluateRound();
                    rNum++;
                }
            }
        }

        else if(choice.equals("bPhase31"))
        {
            game.getCurrentPlayer().setBuying(true);
            
            // Green
            //#1
            if(x >= 874 && x <= 901 && y >= 183 && y <= 231)
            {
                if(game.getCurrentPlayer().getCoins() >= 4)
                {
                    game.getCurrentPlayer().spendCoins(4);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 1-chip", "green", 1, 4, 1, "Ruby bonus", null));    
                }
                else
                    System.out.println("Not enough coins to buy Green 1-chip.");
            }
            //#2
            else if(x >= 910 && x <= 943 && y >= 180 && y <= 230)
            {
                if(game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 2-chip", "green", 2, 8, 1, "Ruby bonus", null));    
                }
                else
                    System.out.println("Not enough coins to buy Green 2-chip.");
            }
            //#3
            else if(x >= 953 && x <= 986 && y >= 179 && y <= 237)
            {
                if(game.getCurrentPlayer().getCoins() >= 14)
                {
                    game.getCurrentPlayer().spendCoins(14);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 4-chip", "green", 4, 14, 1, "Ruby bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 4-chip.");
            }
            
            // Black
            if(x >= 1227 && x <= 1268 && y >= 180 && y <= 236)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Black 1-chip", "black", 1, 10, 1, "Ruby bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Black 1-chip.");
            }
            
            // Red
            //#1
            if(x >= 852 && x <= 886 && y >= 423 && y <= 478)
            {
                if(game.getCurrentPlayer().getCoins() >= 6)
                {
                    game.getCurrentPlayer().spendCoins(6);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 1-chip", "red", 1, 6, 1, "Move based on value", null));
                } 
                else
                    System.out.println("Not enough coins to buy Red 1-chip.");
            }  
            //#2
            else if(x >= 895 && x <= 931 && y >= 420 && y <= 472)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 2-chip", "red", 2, 10, 1, "Move based on value", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 2-chip.");
            }
            //#3
            else if(x >= 939 && x <= 973 && y >= 422 && y <= 479)
            {
                if(game.getCurrentPlayer().getCoins() >= 16)
                {
                    game.getCurrentPlayer().spendCoins(16);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 4-chip", "red", 4, 16, 1, "Move based on value", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 4-chip.");
            }
            
            // Yellow
            //#1
            if(rNum >= 2 && x >= 1180 && x <= 1218 && y >= 420 && y <= 478)
            {
                if(game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 1-chip", "yellow", 1, 8, 1, "White chip removal", null));
                } 
                else
                    System.out.println("Not enough coins to buy Yellow 1-chip.");
            }  
            //#2
            else if(rNum >= 2 && x >= 1223 && x <= 1264 && y >= 418 && y <= 476)
            {
                if(game.getCurrentPlayer().getCoins() >= 12)
                {
                    game.getCurrentPlayer().spendCoins(12);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 2-chip", "yellow", 2, 12, 1, "White chip removal", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 2-chip.");
            }
            //#3
            else if(rNum >= 2 && x >= 1272 && x <= 1312 && y >= 419 && y <= 478)
            {
                if(game.getCurrentPlayer().getCoins() >= 18)
                {
                    game.getCurrentPlayer().spendCoins(18);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 4-chip", "yellow", 4, 18, 1, "White chip removal", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 4-chip.");
            }
            
            // Blue
            //#1
            if(x >= 814 && x <= 885 && y >= 645 && y <= 703)
            {
                if(game.getCurrentPlayer().getCoins() >= 5)
                {
                    game.getCurrentPlayer().spendCoins(5);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 1-chip", "blue", 1, 5, 1, "Draw from bag", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 1-chip.");
            }  
            //#2
            else if(x >= 890 && x <= 931 && y >= 643 && y <= 700)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 2-chip", "blue", 2, 10, 1, "Draw 2 chips", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 2-chip.");
            }
            //#3
            else if(x >= 937 && x <= 975 && y >= 643 && y <= 702)
            {
                if(game.getCurrentPlayer().getCoins() >= 19)
                {
                    game.getCurrentPlayer().spendCoins(19);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 4-chip", "blue", 4, 19, 1, "Draw 4 chips", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 4-chip.");
            }
            
            // Pink
            if(rNum == 3 && x >= 1238 && x <= 1281 && y >= 645 && y <= 703)
            {
                if(game.getCurrentPlayer().getCoins() >= 9)
                {
                    game.getCurrentPlayer().spendCoins(9);
                    game.getCurrentPlayer().addToBag(new Ingredient("Purple 1-chip", "purple", 1, 9, 1, "1 VP if 1 chip", null));
                }
                else
                    System.out.println("Not enough coins to buy Purple 1-chip.");
            }
            
            // Flask / Ruby actions
            if(game.getCurrentPlayer().isFlaskFilled() == false && x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().fillFlask();
                }
                else
                {
                    System.out.println("Not enough rubies to refill flask.");
                }
            }
            if(x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().moveDrop(1);
                }
                else
                {
                    System.out.println("Not enough rubies to move drop forward.");
                }
            }
            
            if(cPlay <= 4)
        	{
        		game.playTurn();
        	}
        	else if(cPlay >= 5)
        	{
                game.playTurn();
        		choice = "vBoard";
        	}
            
            // Next / Continue button
            if(hit(PHASE_BTN, e))
        	{
                if(cPlay <= 4)
                {
                    cPlay++;
                }
                else if(cPlay >= 5)
                {
                    choice = "vBoard";
                    System.out.println("Round number: "+ rNum);
                    game.evaluateRound();
                    rNum++;
                }
        	}
        }
        
        else if(choice.equals("bPhase22"))
        {
            game.getCurrentPlayer().setBuying(true);
            
            // Green
            //#1
            if(x >= 868 && x <= 896 && y >= 177 && y <= 228)
            {
                if(game.getCurrentPlayer().getCoins() >= 6)
                {
                    game.getCurrentPlayer().spendCoins(6);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 1-chip", "green", 1, 6, 1, "Get chip bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 1-chip.");
            }
            //#2
            else if(x >= 906 && x <= 939 && y >= 173 && y <= 226)
            {
                if(game.getCurrentPlayer().getCoins() >= 11)
                {
                    game.getCurrentPlayer().spendCoins(11);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 2-chip", "green", 2, 11, 1, "Get chip bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 2-chip.");
            }
            //#3
            else if(x >= 948 && x <= 982 && y >= 175 && y <= 228)
            {
                if(game.getCurrentPlayer().getCoins() >= 18)
                {
                    game.getCurrentPlayer().spendCoins(18);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 4-chip", "green", 4, 18, 1, "Get chip bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 4-chip.");
            }
            
            // Black
            if(x >= 1232 && x <= 1269 && y >= 170 && y <= 220)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Black 1-chip", "black", 1, 10, 1, "Ruby bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Black 1-chip.");
            }
            
            // Red
            //#1
            if(x >= 850 && x <= 885 && y >= 422 && y <= 475)
            {
                if(game.getCurrentPlayer().getCoins() >= 4)
                {
                    game.getCurrentPlayer().spendCoins(4);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 1-chip", "red", 1, 4, 1, "Special placement", null));
                } 
                else
                    System.out.println("Not enough coins to buy Red 1-chip.");
            }  
            //#2
            else if(x >= 892 && x <= 929 && y >= 417 && y <= 472)
            {
                if(game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 2-chip", "red", 2, 8, 1, "Special placement", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 2-chip.");
            }
            //#3
            else if(x >= 936 && x <= 970 && y >= 423 && y <= 474)
            {
                if(game.getCurrentPlayer().getCoins() >= 14)
                {
                    game.getCurrentPlayer().spendCoins(14);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 4-chip", "red", 4, 14, 1, "Special placement", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 4-chip.");
            }
            
            // Yellow
            //#1
            if(rNum >= 2 && x >= 1179 && x <= 1217 && y >= 415 && y <= 478)
            {
                if(game.getCurrentPlayer().getCoins() >= 9)
                {
                    game.getCurrentPlayer().spendCoins(9);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 1-chip", "yellow", 1, 9, 1, "Double movement", null));
                } 
                else
                    System.out.println("Not enough coins to buy Yellow 1-chip.");
            }  
            //#2
            else if(rNum >= 2 && x >= 1223 && x <= 1264 && y >= 409 && y <= 466)
            {
                if(game.getCurrentPlayer().getCoins() >= 13)
                {
                    game.getCurrentPlayer().spendCoins(13);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 2-chip", "yellow", 2, 13, 1, "Double movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 2-chip.");
            }
            //#3
            else if(rNum >= 2 && x >= 1272 && x <= 1313 && y >= 410 && y <= 468)
            {
                if(game.getCurrentPlayer().getCoins() >= 19)
                {
                    game.getCurrentPlayer().spendCoins(19);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 4-chip", "yellow", 4, 19, 1, "Double movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 4-chip.");
            }
            
            // Blue
            //#1
            if(x >= 844 && x <= 880 && y >= 640 && y <= 697)
            {
                if(game.getCurrentPlayer().getCoins() >= 5)
                {
                    game.getCurrentPlayer().spendCoins(5);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 1-chip", "blue", 1, 5, 1, "Extended bomb protection", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 1-chip.");
            }  
            //#2
            else if(x >= 887 && x <= 926 && y >= 637 && y <= 693)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 2-chip", "blue", 2, 10, 1, "Extended bomb protection", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 2-chip.");
            }
            //#3
            else if(x >= 934 && x <= 971 && y >= 637 && y <= 696)
            {
                if(game.getCurrentPlayer().getCoins() >= 14)
                {
                    game.getCurrentPlayer().spendCoins(14);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 4-chip", "blue", 4, 14, 1, "Extended bomb protection", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 4-chip.");
            }
            
            // Pink
            if(rNum == 3 && x >= 1235 && x <= 1275 && y >= 644 && y <= 700)
            {
                if(game.getCurrentPlayer().getCoins() >= 12)
                {
                    game.getCurrentPlayer().spendCoins(12);
                    game.getCurrentPlayer().addToBag(new Ingredient("Purple 1-chip", "purple", 1, 12, 1, "Chip exchange", null));
                }
                else
                    System.out.println("Not enough coins to buy Purple 1-chip.");
            }
            
            // Flask / Ruby actions (normalized to base coordinates around X: 1225-1608, Y: 1152-1324)
            if(game.getCurrentPlayer().isFlaskFilled() == false && x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().fillFlask();
                }
                else
                {
                    System.out.println("Not enough rubies to refill flask.");
                }
            }
            if(x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().moveDrop(1);
                }
                else
                {
                    System.out.println("Not enough rubies to move drop forward.");
                }
            }
            
            if(cPlay <= 4)
        	{
        		game.playTurn();
        	}
        	else if(cPlay >= 5)
        	{
                game.playTurn();
        		choice = "vBoard";
        	}
            
            // Next / Continue button
            if(hit(PHASE_BTN, e))
        	{
                if(cPlay < 4)
                {
                    cPlay++;
                }
                else if(cPlay >= 5)
                {
                    choice = "vBoard";
                    System.out.println("Round number: "+ rNum);
                    game.evaluateRound();
                    rNum++;
                }
        	}
        }

        else if(choice.equals("bPhase32"))
        {
            game.getCurrentPlayer().setBuying(true);
            
            // Green
            //#1
            if(x >= 866 && x <= 896 && y >= 177 && y <= 231)
            {
                if(game.getCurrentPlayer().getCoins() >= 6)
                {
                    game.getCurrentPlayer().spendCoins(6);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 1-chip", "green", 1, 6, 1, "Get chip bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 1-chip.");
            }
            //#2
            else if(x >= 906 && x <= 940 && y >= 174 && y <= 226)
            {
                if(game.getCurrentPlayer().getCoins() >= 11)
                {
                    game.getCurrentPlayer().spendCoins(11);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 2-chip", "green", 2, 11, 1, "Get chip bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 2-chip.");
            }
            //#3
            else if(x >= 948 && x <= 982 && y >= 175 && y <= 230)
            {
                if(game.getCurrentPlayer().getCoins() >= 18)
                {
                    game.getCurrentPlayer().spendCoins(18);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 4-chip", "green", 4, 18, 1, "Get chip bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 4-chip.");
            }
            
            // Black
            if(x >= 1227 && x <= 1268 && y >= 168 && y <= 225)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Black 1-chip", "black", 1, 10, 1, "Ruby bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Black 1-chip.");
            }
            
            // Red
            //#1
            if(x >= 850 && x <= 885 && y >= 422 && y <= 475)
            {
                if(game.getCurrentPlayer().getCoins() >= 4)
                {
                    game.getCurrentPlayer().spendCoins(4);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 1-chip", "red", 1, 4, 1, "Special placement", null));
                } 
                else
                    System.out.println("Not enough coins to buy Red 1-chip.");
            }  
            //#2
            else if(x >= 892 && x <= 929 && y >= 417 && y <= 472)
            {
                if(game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 2-chip", "red", 2, 8, 1, "Special placement", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 2-chip.");
            }
            //#3
            else if(x >= 936 && x <= 974 && y >= 418 && y <= 474)
            {
                if(game.getCurrentPlayer().getCoins() >= 14)
                {
                    game.getCurrentPlayer().spendCoins(14);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 4-chip", "red", 4, 14, 1, "Special placement", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 4-chip.");
            }
            
            // Yellow
            //#1
            if(rNum >= 2 && x >= 1178 && x <= 1217 && y >= 415 && y <= 471)
            {
                if(game.getCurrentPlayer().getCoins() >= 9)
                {
                    game.getCurrentPlayer().spendCoins(9);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 1-chip", "yellow", 1, 9, 1, "Double movement", null));
                } 
                else
                    System.out.println("Not enough coins to buy Yellow 1-chip.");
            }  
            //#2
            else if(rNum >= 2 && x >= 1223 && x <= 1264 && y >= 412 && y <= 466)
            {
                if(game.getCurrentPlayer().getCoins() >= 13)
                {
                    game.getCurrentPlayer().spendCoins(13);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 2-chip", "yellow", 2, 13, 1, "Double movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 2-chip.");
            }
            //#3
            else if(rNum >= 2 && x >= 1272 && x <= 1319 && y >= 410 && y <= 468)
            {
                if(game.getCurrentPlayer().getCoins() >= 19)
                {
                    game.getCurrentPlayer().spendCoins(19);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 4-chip", "yellow", 4, 19, 1, "Double movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 4-chip.");
            }
            
            // Blue
            //#1
            if(x >= 844 && x <= 882 && y >= 640 && y <= 700)
            {
                if(game.getCurrentPlayer().getCoins() >= 5)
                {
                    game.getCurrentPlayer().spendCoins(5);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 1-chip", "blue", 1, 5, 1, "Extended bomb protection", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 1-chip.");
            }  
            //#2
            else if(x >= 887 && x <= 926 && y >= 637 && y <= 695)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 2-chip", "blue", 2, 10, 1, "Extended bomb protection", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 2-chip.");
            }
            //#3
            else if(x >= 934 && x <= 971 && y >= 637 && y <= 698)
            {
                if(game.getCurrentPlayer().getCoins() >= 14)
                {
                    game.getCurrentPlayer().spendCoins(14);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 4-chip", "blue", 4, 14, 1, "Extended bomb protection", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 4-chip.");
            }
            
            // Pink
            if(rNum == 3 && x >= 1235 && x <= 1277 && y >= 644 && y <= 703)
            {
                if(game.getCurrentPlayer().getCoins() >= 12)
                {
                    game.getCurrentPlayer().spendCoins(12);
                    game.getCurrentPlayer().addToBag(new Ingredient("Purple 1-chip", "purple", 1, 12, 1, "Chip exchange", null));
                }
                else
                    System.out.println("Not enough coins to buy Purple 1-chip.");
            }
            
            // Flask / Ruby actions (normalized to base coordinates around X: 1225-1608, Y: 1152-1324)
            if(game.getCurrentPlayer().isFlaskFilled() == false && x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().fillFlask();
                }
                else
                {
                    System.out.println("Not enough rubies to refill flask.");
                }
            }
            if(x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().moveDrop(1);
                }
                else
                {
                    System.out.println("Not enough rubies to move drop forward.");
                }
            }
            
            if(cPlay <= 4)
        	{
        		game.playTurn();
        	}
        	else if(cPlay >= 5)
        	{
                game.playTurn();
        		choice = "vBoard";
        	}
            
            // Next / Continue button
            if(hit(PHASE_BTN, e))
        	{
                if(cPlay <= 4)
                {
                    cPlay++;
                }
                else if(cPlay >= 5)
                {
                    choice = "vBoard";
                    System.out.println("Round number: "+ rNum);
                    game.evaluateRound();
                    rNum++;
                }
        	}
        }

        else if(choice.equals("bPhase23"))
        {
            game.getCurrentPlayer().setBuying(true);
            //Green
                //#1
                if(x >= 1752/2 && x <= 1810/2 && y >= 348/2 && y <= 454/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 6)
                    {
                        game.getCurrentPlayer().spendCoins(6);
                        game.getCurrentPlayer().addToBag(new Ingredient("Green 1-chip", "green", 1, 6, 1, "White chip check", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Green 1-chip.");
                }
                //#2
                else if(x >= 1835/2 && x <= 1896/2 && y >= 341/2 && y <= 445/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 11)
                    {
                        game.getCurrentPlayer().spendCoins(11);
                        game.getCurrentPlayer().addToBag(new Ingredient("Green 2-chip", "green", 2, 11, 1, "White chip check", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Green 2-chip.");
                }
                //#3
                else if(x >= 1919/2 && x <= 1987/2 && y >= 346/2 && y <= 457/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 18)
                    {
                        game.getCurrentPlayer().spendCoins(18);
                        game.getCurrentPlayer().addToBag(new Ingredient("Green 4-chip", "green", 4, 18, 1, "White chip check", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Green 4-chip.");
                }
                //Black
                if(x >= 2459/2 && x <= 2535/2 && y >= 336/2 && y <= 440/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 10)
                    {
                        game.getCurrentPlayer().spendCoins(10);
                        game.getCurrentPlayer().addToBag(new Ingredient("Black 1-chip", "black", 1, 10, 1, "Ruby bonus", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Black 1-chip.");
                }
                //Red
                //#1
                if(x >= 1705/2 && x <= 1770/2 && y >= 839/2 && y <= 931/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 5)
                    {
                        game.getCurrentPlayer().spendCoins(5);
                        game.getCurrentPlayer().addToBag(new Ingredient("Red 1-chip", "red", 1, 5, 1, "White chip value addition", null));
                    } 
                    else
                        System.out.println("Not enough coins to buy Red 1-chip.");
                }  
                //#2
                else if(x >= 1784/2 && x <= 1858/2 && y >= 821/2 && y <= 930/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 9)
                    {
                        game.getCurrentPlayer().spendCoins(9);
                        game.getCurrentPlayer().addToBag(new Ingredient("Red 2-chip", "red", 2, 9, 1, "White chip value addition", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Red 2-chip.");
                }
                //#3
                else if(x >= 1873/2 && x <= 1941/2 && y >= 826/2 && y <= 926/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 15)
                    {
                        game.getCurrentPlayer().spendCoins(15);
                        game.getCurrentPlayer().addToBag(new Ingredient("Red 4-chip", "red", 4, 15, 1, "White chip value addition", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Red 4-chip.");
                }
                //Yellow
                //#1
                if(rNum >=2 && x >= 2373/2 && x <= 2451/2 && y >= 830/2 && y <= 942/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 8)
                    {
                        game.getCurrentPlayer().spendCoins(8);
                        game.getCurrentPlayer().addToBag(new Ingredient("Yellow 1-chip", "yellow", 1, 8, 1, "Progressive movement", null));
                    } 
                    else
                        System.out.println("Not enough coins to buy Yellow 1-chip.");
                }  
                //#2
                else if(rNum >=2 && x >= 2462/2 && x <= 2543/2 && y >= 821/2 && y <= 933/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 12)
                    {
                        game.getCurrentPlayer().spendCoins(12);
                        game.getCurrentPlayer().addToBag(new Ingredient("Yellow 2-chip", "yellow", 2, 12, 1, "Progressive movement", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Yellow 2-chip.");
                }
                //#3
                else if(rNum >=2 && x >= 2557/2 && x <= 2637/2 && y >= 816/2 && y <= 932/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 18)
                    {
                        game.getCurrentPlayer().spendCoins(18);
                        game.getCurrentPlayer().addToBag(new Ingredient("Yellow 4-chip", "yellow", 4, 18, 1, "Progressive movement", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Yellow 4-chip.");
                }
                //Blue
                //#1
                if(x >= 1685/2 && x <= 1761/2 && y >= 1294/2 && y <= 1414/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 4)
                    {
                        game.getCurrentPlayer().spendCoins(4);
                        game.getCurrentPlayer().addToBag(new Ingredient("Blue 1-chip", "blue", 1, 4, 1, "Ruby on ruby space", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Blue 1-chip.");
                }  
                //#2
                else if(x >= 1775/2 && x <= 1853/2 && y >= 1285/2 && y <= 1404/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 8)
                    {
                        game.getCurrentPlayer().spendCoins(8);
                        game.getCurrentPlayer().addToBag(new Ingredient("Blue 2-chip", "blue", 2, 8, 1, "Ruby on ruby space", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Blue 2-chip.");
                }
                //#3
                else if(x >= 1868/2 && x <= 1949/2 && y >= 1286/2 && y <= 1410/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 14)
                    {
                        game.getCurrentPlayer().spendCoins(14);
                        game.getCurrentPlayer().addToBag(new Ingredient("Blue 4-chip", "blue", 4, 14, 1, "Ruby on ruby space", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Blue 4-chip.");
                }
                //Pink
                //#1
                if(rNum == 3 && x >= 2471/2 && x <= 2550/2 && y >= 1278/2 && y <= 1394/2)
                {
                    if(game.getCurrentPlayer().getCoins() >= 10)
                    {
                        game.getCurrentPlayer().spendCoins(10);
                        game.getCurrentPlayer().addToBag(new Ingredient("Purple 1-chip", "purple", 1, 10, 1, "Position-based VP", null));
                    }
                    else
                        System.out.println("Not enough coins to buy Purple 1-chip.");
                }
            if(game.getCurrentPlayer().isFlaskFilled() == false && x >=(1048*47)/40 && y >= (960*49)/40 && x<= (1378*47)/40 && y <= (1104*49)/40)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().fillFlask();
                }
                else
                {
                    System.out.println("Not enough rubies to refill flask.");
                }
            }
            if(x >=(1048*47)/40 && y >= (960*49)/40 && x<= (1378*47)/40 && y <= (1104*49)/40)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().moveDrop(1);
                }
                else
                {
                    System.out.println("Not enough rubies to move drop forward.");
                }
            }
            if(cPlay <= 4)
        	{
        		game.playTurn();
        	}
        	else if(cPlay >= 5)
        	{
                game.playTurn();
        		choice = "vBoard";
        	}
            if(hit(PHASE_BTN, e))
        	{
                if(cPlay <= 4)
                {
                    cPlay++;
                }
                else if(cPlay >= 5)
                {
                    choice = "vBoard";
                    System.out.println("Round number: "+ rNum);
                    game.evaluateRound();
                    rNum++;
                }
        	}
        }










        else if(choice.equals("bPhase33"))
        {
            game.getCurrentPlayer().setBuying(true);
            
            // Green
            //#1
            if(x >= 876 && x <= 908 && y >= 176 && y <= 227)
            {
                if(game.getCurrentPlayer().getCoins() >= 6)
                {
                    game.getCurrentPlayer().spendCoins(6);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 1-chip", "green", 1, 6, 1, "White chip check", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 1-chip.");
            }
            //#2
            else if(x >= 916 && x <= 951 && y >= 175 && y <= 229)
            {
                if(game.getCurrentPlayer().getCoins() >= 11)
                {
                    game.getCurrentPlayer().spendCoins(11);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 2-chip", "green", 2, 11, 1, "White chip check", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 2-chip.");
            }
            //#3
            else if(x >= 959 && x <= 993 && y >= 175 && y <= 228)
            {
                if(game.getCurrentPlayer().getCoins() >= 18)
                {
                    game.getCurrentPlayer().spendCoins(18);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 4-chip", "green", 4, 18, 1, "White chip check", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 4-chip.");
            }
            
            // Black
            if(x >= 1225 && x <= 1267 && y >= 168 && y <= 228)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Black 1-chip", "black", 1, 10, 1, "Ruby bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Black 1-chip.");
            }
            
            // Red
            //#1
            if(x >= 852 && x <= 886 && y >= 418 && y <= 468)
            {
                if(game.getCurrentPlayer().getCoins() >= 5)
                {
                    game.getCurrentPlayer().spendCoins(5);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 1-chip", "red", 1, 5, 1, "White chip value addition", null));
                } 
                else
                    System.out.println("Not enough coins to buy Red 1-chip.");
            }  
            //#2
            else if(x >= 892 && x <= 929 && y >= 415 && y <= 466)
            {
                if(game.getCurrentPlayer().getCoins() >= 9)
                {
                    game.getCurrentPlayer().spendCoins(9);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 2-chip", "red", 2, 9, 1, "White chip value addition", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 2-chip.");
            }
            //#3
            else if(x >= 936 && x <= 973 && y >= 415 && y <= 468)
            {
                if(game.getCurrentPlayer().getCoins() >= 15)
                {
                    game.getCurrentPlayer().spendCoins(15);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 4-chip", "red", 4, 15, 1, "White chip value addition", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 4-chip.");
            }
            
            // Yellow
            //#1
            if(x >= 1186 && x <= 1225 && y >= 417 && y <= 473)
            {
                if(rNum >= 2 && game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 1-chip", "yellow", 1, 8, 1, "Progressive movement", null));
                } 
                else
                    System.out.println("Not enough coins to buy Yellow 1-chip.");
            }  
            //#2
            else if(rNum >= 2 && x >= 1228 && x <= 1271 && y >= 412 && y <= 469)
            {
                if(game.getCurrentPlayer().getCoins() >= 12)
                {
                    game.getCurrentPlayer().spendCoins(12);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 2-chip", "yellow", 2, 12, 1, "Progressive movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 2-chip.");
            }
            //#3
            else if(rNum >= 2 && x >= 1278 && x <= 1318 && y >= 413 && y <= 471)
            {
                if(game.getCurrentPlayer().getCoins() >= 18)
                {
                    game.getCurrentPlayer().spendCoins(18);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 4-chip", "yellow", 4, 18, 1, "Progressive movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 4-chip.");
            }
            
            // Blue
            //#1
            if(x >= 841 && x <= 880 && y >= 650 && y <= 707)
            {
                if(game.getCurrentPlayer().getCoins() >= 4)
                {
                    game.getCurrentPlayer().spendCoins(4);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 1-chip", "blue", 1, 4, 1, "Ruby on ruby space", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 1-chip.");
            }  
            //#2
            else if(x >= 887 && x <= 926 && y >= 644 && y <= 705)
            {
                if(game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 2-chip", "blue", 2, 8, 1, "Ruby on ruby space", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 2-chip.");
            }
            //#3
            else if(x >= 934 && x <= 974 && y >= 646 && y <= 709)
            {
                if(game.getCurrentPlayer().getCoins() >= 14)
                {
                    game.getCurrentPlayer().spendCoins(14);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 4-chip", "blue", 4, 14, 1, "Ruby on ruby space", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 4-chip.");
            }
            
            // Pink
            if(rNum == 3 && x >= 1235 && x <= 1275 && y >= 642 && y <= 699)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Purple 1-chip", "purple", 1, 10, 1, "Position-based VP", null));
                }
                else
                    System.out.println("Not enough coins to buy Purple 1-chip.");
            }
            
            // Flask / Ruby actions (normalized to base coordinates around X: 1225-1608, Y: 1152-1324)
            if(game.getCurrentPlayer().isFlaskFilled() == false && x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().fillFlask();
                }
                else
                {
                    System.out.println("Not enough rubies to refill flask.");
                }
            }
            if(x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().moveDrop(1);
                }
                else
                {
                    System.out.println("Not enough rubies to move drop forward.");
                }
            }
            
            if(cPlay <= 4)
        	{
        		game.playTurn();
        	}
        	else if(cPlay >= 5)
        	{
                game.playTurn();
        		choice = "vBoard";
        	}
            
            // Next / Continue button
            if(hit(PHASE_BTN, e))
        	{
                if(cPlay <= 4)
                {
                    cPlay++;
                }
                else if(cPlay >= 5)
                {
                    choice = "vBoard";
                    System.out.println("Round number: "+ rNum);
                    game.evaluateRound();
                    rNum++;
                }
        	}
        }

        else if(choice.equals("bPhase24"))
        {
            game.getCurrentPlayer().setBuying(true);
            
            // Green
            //#1
            if(x >= 868 && x <= 900 && y >= 187 && y <= 236)
            {
                if(game.getCurrentPlayer().getCoins() >= 4)
                {
                    game.getCurrentPlayer().spendCoins(4);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 1-chip", "green", 1, 4, 1, "Ruby for movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 1-chip.");
            }
            //#2
            else if(x >= 907 && x <= 943 && y >= 181 && y <= 232)
            {
                if(game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 2-chip", "green", 2, 8, 1, "Ruby for movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 2-chip.");
            }
            //#3
            else if(x >= 950 && x <= 985 && y >= 184 && y <= 236)
            {
                if(game.getCurrentPlayer().getCoins() >= 14)
                {
                    game.getCurrentPlayer().spendCoins(14);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 4-chip", "green", 4, 14, 1, "Ruby for movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 4-chip.");
            }
            
            // Black
            if(x >= 1223 && x <= 1265 && y >= 170 && y <= 225)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Black 1-chip", "black", 1, 10, 1, "Ruby bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Black 1-chip.");
            }
            
            // Red
            //#1
            if(x >= 850 && x <= 885 && y >= 417 && y <= 468)
            {
                if(game.getCurrentPlayer().getCoins() >= 7)
                {
                    game.getCurrentPlayer().spendCoins(7);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 1-chip", "red", 1, 7, 1, "White chip movement", null));
                } 
                else
                    System.out.println("Not enough coins to buy Red 1-chip.");
            }  
            //#2
            else if(x >= 892 && x <= 926 && y >= 413 && y <= 465)
            {
                if(game.getCurrentPlayer().getCoins() >= 11)
                {
                    game.getCurrentPlayer().spendCoins(11);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 2-chip", "red", 2, 11, 1, "White chip movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 2-chip.");
            }
            //#3
            else if(x >= 936 && x <= 973 && y >= 413 && y <= 468)
            {
                if(game.getCurrentPlayer().getCoins() >= 17)
                {
                    game.getCurrentPlayer().spendCoins(17);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 4-chip", "red", 4, 17, 1, "White chip movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 4-chip.");
            }
            
            // Yellow (Note: fixed swapped x values from your original source code)
            //#1
            if(rNum >= 2 && x >= 1223 && x <= 1237 && y >= 420 && y <= 474)
            {
                if(game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 1-chip", "yellow", 1, 8, 1, "1 extra space", null));
                } 
                else
                    System.out.println("Not enough coins to buy Yellow 1-chip.");
            }  
            //#2
            else if(rNum >= 2 && x >= 1230 && x <= 1267 && y >= 416 && y <= 470)
            {
                if(game.getCurrentPlayer().getCoins() >= 12)
                {
                    game.getCurrentPlayer().spendCoins(12);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 2-chip", "yellow", 2, 12, 1, "2 extra spaces", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 2-chip.");
            }
            //#3
            else if(rNum >= 2 && x >= 1275 && x <= 1315 && y >= 415 && y <= 472)
            {
                if(game.getCurrentPlayer().getCoins() >= 18)
                {
                    game.getCurrentPlayer().spendCoins(18);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 4-chip", "yellow", 4, 18, 1, "3 extra spaces", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 4-chip.");
            }
            
            // Blue
            //#1
            if(x >= 842 && x <= 878 && y >= 647 && y <= 700)
            {
                if(game.getCurrentPlayer().getCoins() >= 5)
                {
                    game.getCurrentPlayer().spendCoins(5);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 1-chip", "blue", 1, 5, 1, "VP on ruby space", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 1-chip.");
            }  
            //#2
            else if(x >= 886 && x <= 923 && y >= 642 && y <= 697)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 2-chip", "blue", 2, 10, 1, "2 VP on ruby space", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 2-chip.");
            }
            //#3
            else if(x >= 931 && x <= 970 && y >= 641 && y <= 697)
            {
                if(game.getCurrentPlayer().getCoins() >= 20)
                {
                    game.getCurrentPlayer().spendCoins(20);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 4-chip", "blue", 4, 20, 1, "4 VP on ruby space", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 4-chip.");
            }
            
            // Pink
            if(rNum == 3 && x >= 1231 && x <= 1275 && y >= 645 && y <= 700)
            {
                if(game.getCurrentPlayer().getCoins() >= 11)
                {
                    game.getCurrentPlayer().spendCoins(11);
                    game.getCurrentPlayer().addToBag(new Ingredient("Purple 1-chip", "purple", 1, 11, 1, "Chip exchange", null));
                }
                else
                    System.out.println("Not enough coins to buy Purple 1-chip.");
            }
            
            // Flask / Ruby actions (normalized to base coordinates around X: 1225-1608, Y: 1152-1324)
            if(game.getCurrentPlayer().isFlaskFilled() == false && x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().fillFlask();
                }
                else
                {
                    System.out.println("Not enough rubies to refill flask.");
                }
            }
            if(x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().moveDrop(1);
                }
                else
                {
                    System.out.println("Not enough rubies to move drop forward.");
                }
            }
            
            if(cPlay <= 4)
        	{
        		game.playTurn();
        	}
        	else if(cPlay >= 5)
        	{
                game.playTurn();
        		choice = "vBoard";
        	}
            
            // Next / Continue button
            if(hit(PHASE_BTN, e))
        	{
                if(cPlay <= 4)
                {
                    cPlay++;
                }
                else if(cPlay >= 5)
                {
                    choice = "vBoard";
                    System.out.println("Round number: "+ rNum);
                    game.evaluateRound();
                    rNum++;
                }
        	}
        }

        else if(choice.equals("bPhase34"))
        {
            game.getCurrentPlayer().setBuying(true);
            
            // Green
            //#1
            if(x >= 868 && x <= 900 && y >= 183 && y <= 233)
            {
                if(game.getCurrentPlayer().getCoins() >= 4)
                {
                    game.getCurrentPlayer().spendCoins(4);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 1-chip", "green", 1, 4, 1, "Ruby for movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 1-chip.");
            }
            //#2
            else if(x >= 907 && x <= 943 && y >= 178 && y <= 229)
            {
                if(game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 2-chip", "green", 2, 8, 1, "Ruby for movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 2-chip.");
            }
            //#3
            else if(x >= 950 && x <= 985 && y >= 179 && y <= 228)
            {
                if(game.getCurrentPlayer().getCoins() >= 14)
                {
                    game.getCurrentPlayer().spendCoins(14);
                    game.getCurrentPlayer().addToBag(new Ingredient("Green 4-chip", "green", 4, 14, 1, "Ruby for movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Green 4-chip.");
            }
            
            // Black
            if(x >= 1226 && x <= 1265 && y >= 168 && y <= 227)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Black 1-chip", "black", 1, 10, 1, "Ruby bonus", null));
                }
                else
                    System.out.println("Not enough coins to buy Black 1-chip.");
            }
            
            // Red
            //#1
            if(x >= 850 && x <= 885 && y >= 417 && y <= 468)
            {
                if(game.getCurrentPlayer().getCoins() >= 7)
                {
                    game.getCurrentPlayer().spendCoins(7);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 1-chip", "red", 1, 7, 1, "White chip movement", null));
                } 
                else
                    System.out.println("Not enough coins to buy Red 1-chip.");
            }  
            //#2
            else if(x >= 890 && x <= 928 && y >= 413 && y <= 465)
            {
                if(game.getCurrentPlayer().getCoins() >= 11)
                {
                    game.getCurrentPlayer().spendCoins(11);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 2-chip", "red", 2, 11, 1, "White chip movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 2-chip.");
            }
            //#3
            else if(x >= 936 && x <= 973 && y >= 411 && y <= 467)
            {
                if(game.getCurrentPlayer().getCoins() >= 17)
                {
                    game.getCurrentPlayer().spendCoins(17);
                    game.getCurrentPlayer().addToBag(new Ingredient("Red 4-chip", "red", 4, 17, 1, "White chip movement", null));
                }
                else
                    System.out.println("Not enough coins to buy Red 4-chip.");
            }
            
            // Yellow
            //#1
            if(rNum >= 2 && x >= 1187 && x <= 1226 && y >= 420 && y <= 471)
            {
                if(game.getCurrentPlayer().getCoins() >= 8)
                {
                    game.getCurrentPlayer().spendCoins(8);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 1-chip", "yellow", 1, 8, 1, "1 extra space", null));
                } 
                else
                    System.out.println("Not enough coins to buy Yellow 1-chip.");
            }  
            //#2
            else if(rNum >= 2 && x >= 1230 && x <= 1271 && y >= 413 && y <= 470)
            {
                if(game.getCurrentPlayer().getCoins() >= 12)
                {
                    game.getCurrentPlayer().spendCoins(12);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 2-chip", "yellow", 2, 12, 1, "2 extra spaces", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 2-chip.");
            }
            //#3
            else if(rNum >= 2 && x >= 1278 && x <= 1318 && y >= 415 && y <= 470)
            {
                if(game.getCurrentPlayer().getCoins() >= 18)
                {
                    game.getCurrentPlayer().spendCoins(18);
                    game.getCurrentPlayer().addToBag(new Ingredient("Yellow 4-chip", "yellow", 4, 18, 1, "3 extra spaces", null));
                }
                else
                    System.out.println("Not enough coins to buy Yellow 4-chip.");
            }
            
            // Blue
            //#1
            if(x >= 842 && x <= 878 && y >= 644 && y <= 700)
            {
                if(game.getCurrentPlayer().getCoins() >= 5)
                {
                    game.getCurrentPlayer().spendCoins(5);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 1-chip", "blue", 1, 5, 1, "VP on ruby space", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 1-chip.");
            }  
            //#2
            else if(x >= 886 && x <= 923 && y >= 640 && y <= 700)
            {
                if(game.getCurrentPlayer().getCoins() >= 10)
                {
                    game.getCurrentPlayer().spendCoins(10);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 2-chip", "blue", 2, 10, 1, "2 VP on ruby space", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 2-chip.");
            }
            //#3
            else if(x >= 931 && x <= 970 && y >= 641 && y <= 700)
            {
                if(game.getCurrentPlayer().getCoins() >= 20)
                {
                    game.getCurrentPlayer().spendCoins(20);
                    game.getCurrentPlayer().addToBag(new Ingredient("Blue 4-chip", "blue", 4, 20, 1, "4 VP on ruby space", null));
                }
                else
                    System.out.println("Not enough coins to buy Blue 4-chip.");
            }
            
            // Pink
            if(rNum == 3 && x >= 1231 && x <= 1275 && y >= 645 && y <= 702)
            {
                if(game.getCurrentPlayer().getCoins() >= 11)
                {
                    game.getCurrentPlayer().spendCoins(11);
                    game.getCurrentPlayer().addToBag(new Ingredient("Purple 1-chip", "purple", 1, 11, 1, "Chip exchange", null));
                }
                else
                    System.out.println("Not enough coins to buy Purple 1-chip.");
            }
            
            // Flask / Ruby actions (normalized to base coordinates around X: 1225-1608, Y: 1152-1324)
            if(game.getCurrentPlayer().isFlaskFilled() == false && x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().fillFlask();
                }
                else
                {
                    System.out.println("Not enough rubies to refill flask.");
                }
            }
            if(x >= 1225 && y >= 1152 && x <= 1608 && y <= 1324)
            {
                if(game.getCurrentPlayer().getRubies() >= 2)
                {
                    game.getCurrentPlayer().spendRubies(2);
                    game.getCurrentPlayer().moveDrop(1);
                }
                else
                {
                    System.out.println("Not enough rubies to move drop forward.");
                }
            }
            
            if(cPlay <= 4)
        	{
        		game.playTurn();
        	}
        	else if(cPlay >= 5)
        	{
                game.playTurn();
        		choice = "vBoard";
        	}
            
            // Next / Continue button
            if(hit(PHASE_BTN, e))
        	{
                if(cPlay <= 4)
                {
                    cPlay++;
                }
                else if(cPlay >= 5)
                {
                    choice = "vBoard";
                    System.out.println("Round number: "+ rNum);
                    game.evaluateRound();
                    rNum++;
                }
        	}
        }
        // VICTORY BOARD SCREEN -> Move Drop
        else if(choice.equals("vBoard") && hit(MOVE_DROP_BTN, e))
        {
            int numPMoved = 0;
            if (numPMoved == 0 && numPlayers <= 4 && game != null)
            {
                gDSpot += p1.getPoints();
                p1.moveDrop(p1.getPoints());
                numPMoved++;

                yDSpot += p4.getPoints();
                p4.moveDrop(yDSpot);
                numPMoved++;

                rDSpot += p3.getPoints();
                p3.moveDrop(rDSpot);
                numPMoved++;

                bDSpot += p2.getPoints();
                p2.moveDrop(bDSpot);
                numPMoved++;
            }
            
            if (rNum < 9 && numPMoved == 4)
            {
                game.playRound();
                resetFortuneDeck(); // Clears out the old card and shuffles a new hand
                choice = "fCard";
            }
            else if (rNum >= 9 && numPMoved == 4)
            {
                System.out.println("Game Over! All rounds completed.");
                choice = "winner";
                if (game != null) game.determineWinners();
            }
        }
        
        // RULES PAGES NAVIGATION (the arrows are part of each page's artwork)
        else if (choice.startsWith("rPg")) 
        {
            int pageNum = Integer.parseInt(choice.substring(3));
            Rectangle page = rulesArtRect(getRuleImage(choice));
            if (pageNum < 8 && rulesArrow(pageNum, true, page).contains(e.getPoint()))
            {
                choice = "rPg" + (pageNum + 1);
            }
            else if (pageNum > 1 && rulesArrow(pageNum, false, page).contains(e.getPoint()))
            {
                choice = "rPg" + (pageNum - 1);
            }
        }

        repaint();
    }

    public void mouseClicked(MouseEvent e) {}
    public void mouseEntered(MouseEvent e) {}
    public void mouseExited(MouseEvent e) {}
    public void mouseReleased(MouseEvent e) {}
}