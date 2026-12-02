import java.awt.*;
import java.util.ArrayList;

import javax.swing.*;
public class QuacksFrame extends JFrame{
    //CHANGE TO 1920x1080

    //private final int WIDTH = 1920;
    //private final int HEIGHT = 1080;
    private final int WIDTH = 1600;
    private final int HEIGHT = 960;

    private Player p1, p2, p3, p4;
    private IngredientSet startSet = IngredientSet.getSet1();
    private Game game;
    private boolean startBrewing = false;
    private CardLayout cardLayout = new CardLayout();
    private JPanel mainContainer = new JPanel(cardLayout);

    public QuacksFrame(String framename) {
        super(framename);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(WIDTH, HEIGHT);
        final QuacksExtraPanel ePanel = new QuacksExtraPanel();
        final QuacksBrewPanel bPanel = new QuacksBrewPanel(game);

        // p1 = new Player("Player 1", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
        // p2 = new Player("Player 2", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
        // p3 = new Player("Player 3", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());
        // p4 = new Player("Player 4", new AI(Math.random()), (ArrayList<Ingredient>) startSet.getStartBag());

        // game = new Game(4, 1, startSet);
        // final QuacksBrewPanel bPanel = new QuacksBrewPanel(game);

        add(ePanel);
        add(bPanel);
        game = new Game(4, 1, startSet);

        mainContainer.add(ePanel, "EXTRA");
        mainContainer.add(bPanel, "BREW");

        add(mainContainer);
        setVisible(true);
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