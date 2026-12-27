import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

public class QuacksFrame extends JFrame {
    private final int WIDTH = 1600;
    private final int HEIGHT = 960;

    private Player p1, p2, p3, p4;
    private IngredientSet startSet = IngredientSet.getSet1();
    private Game game;
    private boolean startBrewing = false;
    private CardLayout cardLayout = new CardLayout();
    private JPanel mainContainer = new JPanel(cardLayout);
    private QuacksExtraPanel ePanel;
    private QuacksBrewPanel bPanel;

    public QuacksFrame(String framename) {
        super(framename);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(WIDTH, HEIGHT);
        game = new Game(4, 1, startSet);

        ePanel = new QuacksExtraPanel(this);
        bPanel = new QuacksBrewPanel(game);
        bPanel.setOnBrewingFinished(() -> showBuyingPhase());

        mainContainer.add(ePanel, "EXTRA");
        mainContainer.add(bPanel, "BREW");

        add(mainContainer);
        cardLayout.show(mainContainer, "EXTRA");
        setVisible(true);
    }

    public void setGame(Game game) {
        setGame(game, null);
    }

    /** Sets up the brew screen for this game, showing the fortune card that was just drawn. */
    public void setGame(Game game, BufferedImage fortuneCard) {
        this.game = game;
        mainContainer.remove(bPanel);
        bPanel = new QuacksBrewPanel(game);
        bPanel.setFortuneCard(fortuneCard);
        bPanel.setOnBrewingFinished(() -> showBuyingPhase());
        mainContainer.add(bPanel, "BREW");
    }

    public void setStartBrewing(boolean startBrewing) {
        this.startBrewing = startBrewing;
        if (this.startBrewing) {
            cardLayout.show(mainContainer, "BREW");
        } else {
            cardLayout.show(mainContainer, "EXTRA");
        }
    }

    /** Brewing is over: go back to the extra panel and start the buying phase. */
    public void showBuyingPhase() {
        startBrewing = false;
        ePanel.startBuyingPhase();
        cardLayout.show(mainContainer, "EXTRA");
        ePanel.repaint();
    }
    //newest commit is Quacks finished
}
