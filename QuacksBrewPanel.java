import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;

public class QuacksBrewPanel extends JPanel implements MouseListener {
    private Game game;
    private BufferedImage background, board, rPot, bPot, gPot, yPot;
    private BufferedImage rDrop, bDrop, gDrop, yDrop, busted;
    private int numPlayers = 4;
    private int[] xSpots;
    private int[] ySpots;

    public QuacksBrewPanel(Game game) {
        this.game = game;
        try {
            background = ImageIO.read(QuacksBrewPanel.class.getResource("Image/Background.png"));
            board = ImageIO.read(QuacksBrewPanel.class.getResource("Image/VictoryBoard.png"));
            rPot = ImageIO.read(QuacksBrewPanel.class.getResource("Image/RedPot.png"));
            bPot = ImageIO.read(QuacksBrewPanel.class.getResource("Image/BluePot.png"));
            gPot = ImageIO.read(QuacksBrewPanel.class.getResource("Image/GreenPot.png"));
            yPot = ImageIO.read(QuacksBrewPanel.class.getResource("Image/YellowPot.png"));
            rDrop = ImageIO.read(QuacksBrewPanel.class.getResource("Image/rDrop.png"));
            bDrop = ImageIO.read(QuacksBrewPanel.class.getResource("Image/bDrop.png"));
            gDrop = ImageIO.read(QuacksBrewPanel.class.getResource("Image/gDrop.png"));
            yDrop = ImageIO.read(QuacksBrewPanel.class.getResource("Image/yDrop.png"));
            busted = ImageIO.read(QuacksBrewPanel.class.getResource("Image/busted.png"));
        } catch (Exception e) {
            System.out.println("Error loading QuacksBrewPanel images: " + e.getMessage());
        }
        setFocusable(true);
        addMouseListener(this);
    }

    public void paint(Graphics g) {
        super.paint(g);
        
        int panelWidth = getWidth();
        int panelHeight = getHeight();

        // Draw Wooden Background
        if (background != null) {
            g.drawImage(background, 0, 0, panelWidth, panelHeight, null);
        } else {
            g.setColor(new Color(110, 60, 30));
            g.fillRect(0, 0, panelWidth, panelHeight);
        }

        if (game == null) {
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 20));
            g.drawString("Game instance is null!", 50, 50);
            return;
        }

        drawHeader(g);
        drawCard(g);
        drawPots(g);
        drawMessage(g);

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

    public void drawCard(Graphics g) {
        Card current = game.getCurrentCard();
        if (current != null && current.getImage() != null) {
            g.drawImage(current.getImage(), 20, 50, 80, 120, null);
        }
    }

    public void drawPots(Graphics g) {
        if (numPlayers == 4) {
            xSpots = new int[]{93/2, 1219/2, 93/2, 1219/2};
            ySpots = new int[]{106/2, 106/2, 905/2, 905/2};
            if(gPot != null)
            {
                g.drawImage(gPot, 93/2, 106/2, 1120/2, 861/2, null);
            }
            if(bPot != null)
            {
                g.drawImage(bPot, 1219/2, 106/2, 1027/2, 861/2, null);
            }
            if(rPot!= null)
            {
                g.drawImage(rPot, 93/2, 905/2, 1120/2, 755/2, null);
            }
            if(yPot != null)
            {
                g.drawImage(yPot, 1219/2, 905/2, 1027/2, 755/2, null);
            }
        }
        if (numPlayers == 3) {
            xSpots = new int[]{99/2, 1195/2, 594/2};
            ySpots = new int[]{106/2, 106/2, 1008/2};
            if(gPot != null)
            {
                g.drawImage(gPot, 93/2, 106/2, 1120/2, 861/2, null);
            }
            if(bPot != null)
            {
                g.drawImage(bPot, 1195/2, 106/2, 990/2, 850/2, null);
            }
            if(rPot!= null)
            {             
                g.drawImage(rPot, 594/2, 1008/2, 990/2, 850/2, null);
            }
        }
        if (numPlayers == 2) {
            xSpots = new int[]{47/2, 1185/2};
            ySpots = new int[]{84/2, 903/2};
            if(gPot != null)
            {
                g.drawImage(gPot, 47/2, 84/2, 1103/2, 755/2, null);
            }
            if(yPot != null)
            {
                g.drawImage(yPot, 1185/2, 903/2, 1027/2, 755/2, null);
            }
        }
        if (numPlayers == 1) {
            xSpots = new int[]{47/2, 1185/2};
            ySpots = new int[]{84/2, 903/2};
            if(gPot != null)
            {
                g.drawImage(gPot, 47/2, 84/2, 1103/2, 755/2, null);
            }
            if(yPot != null)
            {
                g.drawImage(yPot, 1185/2, 903/2, 1027/2, 755/2, null);
            }
        }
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
        repaint();
    }

    public void mouseClicked(MouseEvent e) {}
    public void mouseExited(MouseEvent e) {}
    public void mouseEntered(MouseEvent e) {}
    public void mouseReleased(MouseEvent e) {}
}