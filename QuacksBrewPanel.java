import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;

public class QuacksBrewPanel extends JPanel implements MouseListener {
    private Game game;
    private BufferedImage background, board, rPot, bPot, gPot, yPot;
    private BufferedImage blueFlask, blueRattail, bDrop, greenFlask, greenRattail, gDrop, redFlask, redRattail, rDrop, yellowFlask, yellowRattail, yDrop, usedFlask;
    private BufferedImage black, blue1, blue2, blue4, green1, green2, green4, orange, purple, red1, red2, red4, white1, white2, white3, yellow1, yellow2, yellow4;
    private int numPlayers = 4;
    private boolean flaskUsed = false;
    private Player bluePlayer, greenPlayer, redPlayer, yellowPlayer;
    private final double[][] POT_SPOTS = {
    {0.532, 0.395},
    {0.600, 0.418},
    {0.652, 0.361},
    {0.620, 0.297},
    {0.545, 0.277},
    {0.472, 0.303},
    {0.427, 0.369},
    {0.457, 0.446},
    {0.505, 0.498},
    {0.578, 0.499},
    {0.651, 0.474},
    {0.722, 0.439},
    {0.742, 0.365},
    {0.728, 0.295},
    {0.686, 0.221},
    {0.611, 0.185},
    {0.540, 0.180},
    {0.469, 0.210},
    {0.400, 0.244},
    {0.348, 0.312},
    {0.347, 0.405}, 
    {0.369, 0.482},
    {0.404, 0.552},
    {0.473, 0.592},
    {0.552, 0.596},
    {0.627, 0.585},
    {0.705, 0.547},
    {0.758, 0.481},
    {0.818, 0.422},
    {0.819, 0.341},
    {0.814, 0.263},
    {0.745, 0.165},
    {0.672, 0.117},
    {0.596, 0.087},
    {0.519, 0.089},
    {0.439, 0.117},
    {0.358, 0.151},
    {0.284, 0.236},
    {0.262, 0.361},
    {0.266, 0.485},
    {0.291, 0.597},
    {0.358, 0.669},
    {0.445, 0.707},
    {0.537, 0.711},
    {0.622, 0.699},
    {0.702, 0.656},
    {0.769, 0.582},
    {0.813, 0.486},
    {0.856, 0.382},
    {0.880, 0.285},
    {0.870, 0.466},
    {0.898, 0.317},
    {0.883, 0.240}
};
    private static final double BASE_W = 3024.0;
    private static final double BASE_H = 1964.0;

    private int scaleX(double origX) {
        return (int) Math.round(origX * (getWidth() / BASE_W));
    }

    private int scaleY(double origY) {
        return (int) Math.round(origY * (getHeight() / BASE_H));
    }

    private int toBaseX(int mouseX) {
        return (int) Math.round(mouseX * (BASE_W / getWidth()));
    }

    private int toBaseY(int mouseY) {
        return (int) Math.round(mouseY * (BASE_H / getHeight()));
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
            blueFlask = ImageIO.read(QuacksBrewPanel.class.getResource("Image/BlueFlask"));
            blueRattail = ImageIO.read(QuacksBrewPanel.class.getResource("Image/BlueRattail"));
            greenFlask = ImageIO.read(QuacksBrewPanel.class.getResource("Image/GreenFlask"));
            greenRattail = ImageIO.read(QuacksBrewPanel.class.getResource("Image/GreenRattail"));
            redFlask = ImageIO.read(QuacksBrewPanel.class.getResource("Image/RedFlask"));
            yellowFlask = ImageIO.read(QuacksBrewPanel.class.getResource("Image/YellowFlask"));
            yellowRattail = ImageIO.read(QuacksBrewPanel.class.getResource("Image/YellowRattail"));
            usedFlask = ImageIO.read(QuacksBrewPanel.class.getResource("Image/UsedFlask"));

        } catch (Exception e) {
            System.out.println("Error loading QuacksBrewPanel images: " + e.getMessage());
        }

        greenPlayer = game.getPlayers().get(0);
        bluePlayer = game.getPlayers().get(1);
        redPlayer = game.getPlayers().get(2);
        yellowPlayer = game.getPlayers().get(3);

        setFocusable(true);
        addMouseListener(this);
    }

    public void setIngredientImages(IngredientSet set) {
        for (Ingredient ingredient : set.getIngredients()) {
            String path = "Image/" + ingredient.color.toLowerCase()
                        + ingredient.value + ".png";
            try {
                ingredient.image = ImageIO.read(QuacksBrewPanel.class.getResource(path));
            } catch (Exception e) {
                System.out.println("Error loading QuacksBrewPanel images: " + e.getMessage());
            }
        }
        for (Ingredient ingredient : set.getStartBag()) {
            String path = "Image/" + ingredient.color.toLowerCase()
                        + ingredient.value + ".png";
            try {
                ingredient.image = ImageIO.read(QuacksBrewPanel.class.getResource(path));

            } catch (Exception e) {
                System.out.println("Error loading QuacksBrewPanel images: " + e.getMessage());
            }
        }
    }

    public void paint(Graphics g) {
        super.paint(g);
        
        int panelWidth = getWidth();
        int panelHeight = getHeight();

        if (background != null) {
            g.drawImage(background, 0, 0, panelWidth, panelHeight, null);
        } else {
            g.setColor(new Color(110, 60, 30));
            g.fillRect(0, 0, panelWidth, panelHeight);
        }

        if (game == null) {
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 20));
            g.drawString("no gaem", 50, 50);
            return;
        }

        drawHeader(g);
        drawCard(g);
        drawPots(g);
        drawChoiceButtons(g);
        if(greenPlayer.isExploded())
            drawMessage(g);

        List<Player> players = game.getPlayers();

        drawMarkers(g, players.get(0), 93/2, 106/2, 1120/2, 861/2, greenRattail, gDrop);
        drawMarkers(g, players.get(1),1219/2, 106/2, 1027/2, 861/2,blueRattail, bDrop);
        drawMarkers(g, players.get(2), 93/2, 905/2, 1120/2, 755/2, redRattail, rDrop);
        drawMarkers(g, players.get(3), 1219/2, 905/2, 1027/2, 755/2, yellowRattail, yDrop);

        Player currentP = game.getCurrentPlayer();
        if (currentP != null) {
            if (currentP.isBrewing()) {
                drawBrewButtons(g);
            }
            if (currentP.isChoosing()) {
                drawChoiceButtons(g);
            }
        }


        if (game.isGameOver()) {
            drawGameOver(g);
        }
    }
    public void drawHeader(Graphics g) {
        String phase = "Waiting";
        Player cPlay = game.getCurrentPlayer();
        if (game.isGameOver()) {
            phase = "Game Over";
        } else if (cPlay != null) {
            if (cPlay.isBrewing()) {
                phase = "Brewing";
            } else if (cPlay.isChoosing()) {
                phase = "Pot Exploded!";
            } else {
                phase = "Scoring";
            }
        }
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, getWidth(), 35);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.drawString("Round: " + game.getCurrentRound() + " | Phase: " + phase, 20, 22);
    }

    public void drawMarkers(Graphics g, Player player, int potX, int potY, int potW, int potH, BufferedImage rattail, BufferedImage drop) {

        if (player == null)
            return;

        int position = player.getStartPosition();

        if (position < 0 || position >= POT_SPOTS.length)
            return;

        int x = potX + (int)(POT_SPOTS[position][0] * potW);
        int y = potY + (int)(POT_SPOTS[position][1] * potH);

        if (rattail != null) {
            g.drawImage(rattail, x - 18, y - 18, 36, 36, null);
        }
        if (drop != null) {
            g.drawImage(drop, x - 12, y - 12, 24, 24, null);
        }
    }


    public void drawCard(Graphics g) {
        Card current = game.getCurrentCard();
        if (current != null && current.getImage() != null) {
            g.drawImage(current.getImage(), 20, 50, 80, 120, null);
        }
    }

    public void drawPots(Graphics g) {

        List<Player> players = game.getPlayers();

        int[] xSpots = {93 / 2, 1219 / 2, 93 / 2, 1219 / 2};
        int[] ySpots = {106 / 2, 106 / 2, 905 / 2, 905 / 2};

        int[] potWidths = {1120 / 2, 1027 / 2, 1120 / 2, 1027 / 2};
        int[] potHeights = {861 / 2, 861 / 2, 755 / 2, 755 / 2};

            if(gPot != null)
                g.drawImage(gPot, 93/2, 106/2, 1120/2, 861/2, null);
            if(bPot != null)
                g.drawImage(bPot, 1219/2, 106/2, 1027/2, 861/2, null);
            if(rPot!= null)
                g.drawImage(rPot, 93/2, 905/2, 1120/2, 755/2, null);
            if(yPot != null)
                g.drawImage(yPot, 1219/2, 905/2, 1027/2, 755/2, null);

        drawPotChip(g, players.get(0), xSpots[0], ySpots[0], potWidths[0], potHeights[0]);
        drawPotChip(g, players.get(1), xSpots[1], ySpots[1], potWidths[1], potHeights[1]);
        drawPotChip(g, players.get(2), xSpots[2], ySpots[2], potWidths[2], potHeights[2]);
        drawPotChip(g, players.get(3), xSpots[3], ySpots[3], potWidths[3], potHeights[3]);

        drawFlask(g, players.get(0), xSpots[0], ySpots[0], potWidths[0], potHeights[0]);
        drawFlask(g, players.get(1), xSpots[1], ySpots[1], potWidths[1], potHeights[1]);
        drawFlask(g, players.get(2), xSpots[2], ySpots[2], potWidths[2], potHeights[2]);
        drawFlask(g, players.get(3), xSpots[3], ySpots[3], potWidths[3], potHeights[3]);
    }

    public void drawPotChip(Graphics g, Player player, int potX, int potY, int potW, int potH) {

        if (player == null) return;

        int position = player.getStartPosition();

        for (Ingredient ingredient : player.getPot()) {
            position += ingredient.getValue();
            if (position >= POT_SPOTS.length) {
                position = POT_SPOTS.length - 1;
            }
            BufferedImage chip = ingredient.getImage();

            if (chip != null) {

                int x = (int)(POT_SPOTS[position][0] * potW);
                int y = (int)(POT_SPOTS[position][1] * potH);

                int chipSize = 32;

                g.drawImage(chip, potX + x - chipSize / 2, potY + y - chipSize / 2, chipSize, chipSize, null);
            }
        }
    }


    public void drawFlask(Graphics g, Player player, int potX, int potY, int potW, int potH) {
        if (player == null) return;

        BufferedImage flaskImage;

        if (!player.isFlaskFilled()) {
            flaskImage = usedFlask;
        } else if (player == greenPlayer) {
            flaskImage = greenFlask;
        } else if (player == bluePlayer) {
            flaskImage = blueFlask;
        } else if (player == redPlayer) {
            flaskImage = redFlask;
        } else if (player == yellowPlayer) {
            flaskImage = yellowFlask;
        } else {
            return;
        }

        if (flaskImage == null) return;

        int x = (int)(POT_SPOTS[0][0] * potW);
        int y = (int)(POT_SPOTS[0][1] * potH);

        int flaskSize = 50;

        g.drawImage(flaskImage, potX + x - flaskSize / 2, potY + y - flaskSize / 2, flaskSize, flaskSize, null);
    }

    public void drawBrewButtons(Graphics g) {
        g.setColor(new Color(40, 140, 60));
        g.fillRect(440, 735, 110, 40);
        g.setColor(Color.WHITE);
        g.drawRect(440, 735, 110, 40);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.drawString("Draw Chip", 460, 760);
        
        g.setColor(new Color(180, 50, 50));
        g.fillRect(560, 735, 110, 40);
        g.setColor(Color.WHITE);
        g.drawRect(560, 735, 110, 40);
        g.drawString("Stop", 598, 760);
    }

    public void drawChoiceButtons(Graphics g) {
        g.setColor(new Color(30, 20, 15, 235));
        g.fillRect(360, 280, 340, 130);
        g.setColor(Color.ORANGE);
        g.drawRect(360, 280, 340, 130);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.drawString("Pot Exploded! Choose Reward:", 430, 310);
        
        g.setColor(new Color(180, 130, 20));
        g.fillRect(385, 340, 130, 40);
        g.setColor(Color.WHITE);
        g.drawString("Keep Coins", 415, 365);
        
        g.setColor(new Color(50, 100, 180));
        g.fillRect(545, 340, 130, 40);
        g.setColor(Color.WHITE);
        g.drawString("Keep Points", 572, 365);
    }

    public void drawMessage(Graphics g) {
        List<String> msgs = game.getMessages();
        if (msgs != null && !msgs.isEmpty()) {
            g.setColor(new Color(0, 0, 0, 180));
            g.fillRect(0, getHeight() - 30, getWidth(), 30);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.PLAIN, 12));
            g.drawString(msgs.get(msgs.size() - 1), 20, getHeight() - 10);
        }
    }

    public void drawGameOver(Graphics g) {
        g.setColor(new Color(0, 0, 0, 220));
        g.fillRect(250, 200, 520, 360);
        g.setColor(Color.YELLOW);
        g.drawRect(250, 200, 520, 360);
        g.setFont(new Font("Arial", Font.BOLD, 28));
        g.drawString("GAME OVER!", 430, 250);
        
        List<Player> winners = game.determineWinners();
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 20));
        int y = 295;
        if (winners != null) {
            for (int i = 0; i < winners.size(); i++) {
                g.drawString("Winner: " + winners.get(i).getName() + " (" + winners.get(i).getPoints() + " VP)", 350, y);
                y += 30;
            }
        }
        
        g.setFont(new Font("Arial", Font.PLAIN, 16));
        List<Player> players = game.getPlayers();
        if (players != null) {
            for (int i = 0; i < players.size(); i++) {
                g.drawString(players.get(i).getName() + ": " + players.get(i).getPoints() + " Victory Points", 350, y + i * 30);
            }
        }
    }

    public void mousePressed(MouseEvent e) {
        Player cPlay = game.getCurrentPlayer();
        if (cPlay == null) return;

        if (cPlay.isBrewing()) {
            if (e.getX() >= 440 && e.getX() <= 550 && e.getY() >= 735 && e.getY() <= 775) {
                game.drawAll();
            } else if (e.getX() >= 560 && e.getX() <= 670 && e.getY() >= 735 && e.getY() <= 775) {
                game.stopPlayer(0);
            }
        } else if (cPlay.isChoosing()) {
            if (e.getX() >= 385 && e.getX() <= 515 && e.getY() >= 340 && e.getY() <= 380) {
                game.choose(true);
            } else if (e.getX() >= 545 && e.getX() <= 675 && e.getY() >= 340 && e.getY() <= 380) {
                game.choose(false);
            }
        }

        int mouseX = e.getX();
        int mouseY = e.getY();

        List<Player> players = game.getPlayers();

        int[] flaskX = {120, 1245, 120, 1245};
        int[] flaskY = {130, 130, 930, 930};

        for (int i = 0; i < players.size() && i < 4; i++) {
            if (mouseX >= flaskX[i] && mouseX <= flaskX[i] + 60
                    && mouseY >= flaskY[i] && mouseY <= flaskY[i] + 60) {
                Player player = players.get(i);
                if (player.isFlaskFilled()) {
                    player.useFlask();
                    repaint();
                }
                return;
            }
        }
        repaint();
    }

    public void mouseClicked(MouseEvent e) {}
    public void mouseExited(MouseEvent e) {}
    public void mouseEntered(MouseEvent e) {}
    public void mouseReleased(MouseEvent e) {}
}