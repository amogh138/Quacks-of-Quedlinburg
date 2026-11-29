import java.awt.*;
import java.awt.image.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.io.*;
import java.awt.event.MouseListener;
import java.awt.event.MouseEvent;

public class QuacksBrewPanel extends JPanel implements MouseListener {
    private Game game;
    private int selected;
    private boolean showMenu;
    private BufferedImage menu, board, redPot, bluePot, greenPot, yellowPot, shop, selectSet, numPlayers;
    private Color[] colors;

    public QuacksBrewPanel() {
        try {
            selectSet = ImageIO.read(QuacksBrewPanel.class.getResource("/Image/Sets.png"));
            numPlayers = ImageIO.read(QuacksBrewPanel.class.getResource("/Image/PlayerNum.png"));
            redPot = ImageIO.read(QuacksBrewPanel.class.getResource("/Image/RedPot.png"));
            bluePot = ImageIO.read(QuacksBrewPanel.class.getResource("/Image/BluePot.png"));
            greenPot = ImageIO.read(QuacksBrewPanel.class.getResource("/Image/GreenPot.png"));
            yellowPot = ImageIO.read(QuacksBrewPanel.class.getResource("/Image/YellowPot.png"));
        } catch(Exception E) {
            System.out.println("error");
        }
    }

    
    public void paint(Graphics g) {
        super.paint(g);
        drawMenu(g);
    }
    private void drawMenu(Graphics g) {}
    private void drawSelectSet(Graphics g) {
        g.drawImage(selectSet, 0, getHeight(), 0, getWidth(), null);
    }
    private void drawSelectNumPlayers(Graphics g) {}
    private void drawHeader(Graphics g) {
        String phase;
        if(game.isBrewing())
            phase = "Brewing";
        if(game.isBuying())
            phase = "Buying";
        else
            phase = "Game Over";
        g.setColor(Color.GRAY);
        g.fillRect(0, 0, getWidth(), 40);
        g.setColor(Color.BLACK);
        g.drawString("Round :" + game.getRound() + "\tPhase: " + phase + "\tDice Result: " + game.getDiceResult(), 20, 20);
    }
    private void drawBoard(Graphics g) {
        g.drawImage();
    }
    private void drawCard(Graphics g) {
        g.drawImage(game.getCurrentCard().getImage(), 0, 0, 50, 50, null);
    }
    private void drawPot(Graphics g, String color) {
        if(color.equals("red")) 
            g.drawImage(redPot, 40, 40, null);
        else if(color.equals("blue"))
            g.drawImage(bluePot, 140, 40, null);
        else if(color.equals("green"))
            g.drawImage(greenPot, 40, 140, null);
        else if(color.equals("yellow"))
            g.drawImage(yellowPot, 140, 140, null);
    }
    private void drawShop(Graphics g) {}
    private void drawMessage(Graphics g) {}
    private void drawGameOver(Graphics g) {}
    //private Color getColor(String name) {}
    private void handleKey(int keyCode) {}
    private void moveSelection(int amount) {}

    public void mouseClicked(MouseEvent e) {}
    public void mouseExited(MouseEvent e) {}
    public void mousePressed(MouseEvent e) {}
    public void mouseEntered(MouseEvent e) {}
    public void mouseReleased(MouseEvent e) {}
}