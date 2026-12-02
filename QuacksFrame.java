import java.awt.*;
import java.util.ArrayList;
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
    private QuacksBrewPanel bPanel;

    public QuacksFrame(String framename) {
        super(framename);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(WIDTH, HEIGHT);
        game = new Game(4, 1, startSet);

        final QuacksExtraPanel ePanel = new QuacksExtraPanel(this);
        bPanel = new QuacksBrewPanel(game);

        mainContainer.add(ePanel, "EXTRA");
        mainContainer.add(bPanel, "BREW");

        add(mainContainer);
        cardLayout.show(mainContainer, "EXTRA");
        setVisible(true);
    }

    public void setGame(Game game) {
        this.game = game;
        mainContainer.remove(bPanel);
        bPanel = new QuacksBrewPanel(game);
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
}