import java.util.*;

public class Game {
    private final int MAX_ROUNDS = 9;
    private int playerCount;
    private int humanCount;
    private IngredientSet set;
    public List<Player> players;
    public Board board;
    public List<Card> cards;
    private Card currentCard;
    public Random rng;
    public int currentRound;
    public IngredientSet ingredientSet;
    public int turn;
    public int currentPlayerIndex;
    public Player currentPlayer;
    public List<Ingredient> boughtThisTurn;
    public List<Ingredient> bonusChips;
    public int bonusCount;
    public ArrayList<Ingredient> shop;
    public boolean isActive;
    public List<IngredientSet> ingredientBooks;
    public int totalRubyCollected;
    public int totalVPCollected;
    public int totalChipsBought;
    public int turnTracker;
    public ArrayList<String> messages;
    public boolean[] decided;
    public List<String> fortuneCardEffects;
    private int currentFortuneCardNumber = 0;
    private boolean choosing;
    private boolean buying;
    private boolean gameOver;
    private int current;
    private int diceResult;
    private int round;
    public static final String[] DIE_FACES = {"vp1", "vp1", "vp2", "dFor", "plusRuby", "plusO"};
    private List<Player> diceRollers = new ArrayList<>();
    private List<List<String>> diceRolls = new ArrayList<>();   // faces rolled, one list per roller
    private boolean awaitingDiceRoll;        // true while the dice popup is waiting
    private Set<Player> wellStirredUsed = new HashSet<>();
    private List<Player[]> schadenQueue = new ArrayList<>();   // {exploded player, player to their left}
    private boolean awaitingSchadenfreude;

    // Constructor with player count, human count, and ingredient set
    public Game(int playerCount, int humanCount, IngredientSet set) {
        this.playerCount = playerCount;
        this.humanCount = humanCount;
        this.set = set;
        this.ingredientSet = set;
        this.rng = new Random();
        this.players = new ArrayList<>();
        this.shop = new ArrayList<>();
        this.cards = new ArrayList<>();
        this.messages = new ArrayList<>();
        this.fortuneCardEffects = new ArrayList<>();
        this.decided = new boolean[playerCount];
        
        // --- ADD THIS CODE HERE SO PLAYERS EXIST IMMEDIATELY ---
        this.players = new ArrayList<>();
        if (set != null) {
            ArrayList<Ingredient> startingBag = new ArrayList<>(set.getStartBag());
            for (int i = 0; i < playerCount; i++) {
                AI ai = i < humanCount ? null : new AI(0.5);
                Player p = new Player(
                    i < humanCount ? "Player " + (i + 1) : "Computer " + (i - humanCount + 1),
                    ai,
                    new ArrayList<>(startingBag)
                );
                p.fillFlask();
                players.add(p);
            }
        }
        // --------------------------------------------------------

        int length = 54;
        // What each pot space is worth, read from the pot picture: the big printed number is the coins,
        // the small number on the brown tile is the victory points, and the red gems are the ruby spaces.
        int[] coinTrack = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 15, 16, 16, 17, 17, 18, 18, 19, 19, 20, 20, 21, 21, 22, 22, 23, 23, 24, 24, 25, 25, 26, 26, 27, 27, 28, 28, 29, 29, 30, 30, 31, 31, 32, 32, 33, 33, 35};
        int[] pointTrack = {0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 6, 6, 6, 7, 7, 7, 8, 8, 8, 9, 9, 9, 10, 10, 10, 11, 11, 11, 12, 12, 12, 13, 13, 13, 14, 14, 14, 15};
        boolean[] rubySpaces = new boolean[length];
        for (int rubySpace : new int[]{5, 9, 13, 16, 20, 24, 28, 30, 34, 36, 40, 42, 46, 50, 52}) {
            rubySpaces[rubySpace] = true;
        }
        this.board = new Board(length, 300, coinTrack, pointTrack, rubySpaces);
        
        this.round = 1;
        this.currentRound = 1;
        this.turn = 1;
        this.current = 0;
        this.currentPlayerIndex = 0;
        this.boughtThisTurn = new ArrayList<>();
        this.bonusChips = new ArrayList<>();
        this.bonusCount = 0;
        this.isActive = false;
        this.ingredientBooks = new ArrayList<>();
        this.totalRubyCollected = 0;
        this.totalVPCollected = 0;
        this.totalChipsBought = 0;
        this.turnTracker = 1;
        this.gameOver = false;
        this.choosing = false;
        this.buying = false;

        makeCards();
        setupIngredientBooks();
    }
    
    // Constructor with pre-existing players list and board
    public Game(List<Player> players, Board board) {
        this.players = players;
        this.board = board;
        this.cards = new ArrayList<>();
        this.rng = new Random();
        this.round = 1;
        this.currentRound = 1;
        this.ingredientSet = IngredientSet.getDefaultSet();
        this.set = ingredientSet;
        this.turn = 1;
        this.currentPlayerIndex = 0;
        this.current = 0;
        this.currentPlayer = players.isEmpty() ? null : players.get(0);
        this.boughtThisTurn = new ArrayList<>();
        this.bonusChips = new ArrayList<>();
        this.bonusCount = 0;
        this.isActive = false;
        this.ingredientBooks = new ArrayList<>();
        this.shop = new ArrayList<>();
        this.messages = new ArrayList<>();
        this.fortuneCardEffects = new ArrayList<>();
        this.totalRubyCollected = 0;
        this.totalVPCollected = 0;
        this.totalChipsBought = 0;
        this.turnTracker = 1;
        this.gameOver = false;
        this.choosing = false;
        this.buying = false;
        this.decided = new boolean[players.size()];
        
        makeCards();
        setupIngredientBooks();
    }
    
    public void makeCards() {
    cards.clear();
    fortuneCardEffects.clear();

    // Create exactly 9 cards.
    // Change the numbers or colors here to choose which cards appear.
    int[] selectedCards = {1, 2, 3, 6, 7, 8, 9, 10, 11};

    for (int num : selectedCards) {
        boolean isPink = num <= 12;

        cards.add(new Card(num, null, isPink));
    }

    Collections.shuffle(cards, rng);
}
    
    public void setupIngredientBooks() {
        for (int i = 1; i <= 5; i++) {
            IngredientSet book = new IngredientSet("Book " + i, "Book " + i);
            book.setNumber(i);
            book.setRound(i);
            book.setActive(false);
            book.bonusChips = new ArrayList<>();
            book.bonusCount = 0;
            this.ingredientBooks.add(book);
        }
    }
    
    public void startGame() {
        players.clear();
        messages.clear();
        if (set != null) {
            ArrayList<Ingredient> startingBag = new ArrayList<>(set.getStartBag());
            for (int i = 0; i < playerCount; i++) {
                AI ai = i < humanCount ? null : new AI(0.5);
                Player p = new Player(
                    i < humanCount ? "Player " + (i + 1) : "Computer " + (i - humanCount + 1),
                    ai,
                    new ArrayList<>(startingBag)
                );
                p.fillFlask();
                players.add(p);
            }
        }
        
        for (Player p : players) {
            p.setCoins(0);
            p.setPoints(0);
        }
        
        round = 1;
        currentRound = 1;
        gameOver = false;
        choosing = false;
        buying = false;
        decided = new boolean[players.size()];
        if (!players.isEmpty()) {
            currentPlayer = players.get(0);
        }
        makeCards();
        addMessage("The game has started.");
        startRound();
    }

    private void startRound() {
    if (round < 1 || round > MAX_ROUNDS) {
        gameOver = true;
        return;
    }

    choosing = false;
    awaitingDiceRoll = false;
    wellStirredUsed.clear();
    schadenQueue.clear();
    awaitingSchadenfreude = false;
    buying = false;
    Arrays.fill(decided, false);

    currentCard = cards.isEmpty() ? null : cards.remove(0);

    shop.clear();
    updateShop();

    for (Player p : players) {
        p.getBag().addAll(p.getPot());
        p.getPot().clear();
        p.getPotSpaces().clear();

        p.setPosition(0);
        p.addCherryBombs(-p.getCherryBombTotal());

        p.setPosition(p.getRatTails());

        p.setTakeCoins(false);
        p.resume();
        p.resetChipAbilityRound();
    }

    giveRatTails();

    if (!players.isEmpty()) {
        currentPlayer = players.get(0);
    }

    // Activate this round's Fortune Card AFTER clearing the previous round.
    currentFortuneCardNumber = 0;

    if (currentCard != null && currentCard.isFortuneCard()) {
        applyFortuneCardEffect(currentCard.getCardNum());
    }

    addMessage("Round " + round + " has started.");
}

        // Scoring-track spaces (in victory points) that have a rat tail printed on them.
    // PLACEHOLDER VALUES: replace with the real positions from your VictoryBoard picture.
    private static final int[] RAT_TAIL_SPACES = {
        5, 10, 15, 20, 25, 30, 35, 40, 45, 50,
        55, 60, 65, 70, 75, 80, 85, 90, 95, 100
    };

    // A rat tail on space N counts when you are behind N and the leader is on or past N.
    private int countRatTails(int behindPoints, int leaderPoints) {
        int count = 0;
        for (int space : RAT_TAIL_SPACES) {
            if (space > behindPoints && space <= leaderPoints) {
                count++;
            }
        }
        return count;
    }

    /** The space this player's chips are counted from this round: the drop plus the rat tails. */
    public int getRoundStartPosition(Player p) {
        return Math.min(Player.LAST_POT_SPACE, p.getStartPosition() + p.getRatTails());
    }

    private void giveRatTails() {
        int highest = 0;
        for (Player p : players) {
            highest = Math.max(highest, p.getPoints());
        }

        for (Player p : players) {
            int tails = (round <= 1) ? 0 : countRatTails(p.getPoints(), highest);
            p.setRatTails(tails);                      // recalculated every round, not added up
            p.setPosition(getRoundStartPosition(p));   // the rat stone: chips are counted from here

            if (tails > 0) {
                addMessage(p.getName() + " has " + tails + " rat tail" + (tails == 1 ? "" : "s")
                        + " and starts " + tails + " space" + (tails == 1 ? "" : "s") + " ahead.");
            }
        }
    }

    public void drawAll() {
        if (gameOver || choosing || buying) {
            return;
        }
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            while (!p.isStopped() && !p.isExploded() && !p.getBag().isEmpty()) {
                drawChip(p);
            }
        }
        afterBrewingAction();
    }

    /** Draws one chip from the current player's bag. */
    public void drawForCurrentPlayer() {
        if (gameOver || choosing || buying) {
            return;
        }
        Player p = getCurrentPlayer();
        if (p == null) {
            return;
        }
        drawChip(p);
        afterBrewingAction();
    }

    /** Draws one chip from every player's bag at the same time (players who stopped or exploded are skipped). */
    public void drawOneForAll() {
        if (gameOver || choosing || buying) {
            return;
        }
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (isDrawing(p)) {
                drawChip(p);
            }
        }
        afterBrewingAction();
    }

    /** The current player stops drawing. */
    public void stopCurrentPlayer() {
        int index = players.indexOf(getCurrentPlayer());
        if (index >= 0) {
            stopPlayer(index);
        }
    }

    /** Makes a human player who is still drawing the current player. */
    public void selectPlayer(Player p) {
        if (p != null && players.contains(p) && !p.isAI() && isDrawing(p) && isBrewing()) {
            currentPlayer = p;
        }
    }

    private static boolean isDrawing(Player p) {
        return p != null && !p.isStopped() && !p.isExploded() && !p.getBag().isEmpty();
    }

    private boolean allHumansFinished() {
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (!p.isAI() && isDrawing(p)) {
                return false;
            }
        }
        return true;
    }

    /** Once every human is done (stopped or exploded), the computer players finish their pots by themselves. */
    private void finishAiBrewing() {
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (p.isAI()) {
                while (isDrawing(p)) {
                    drawChip(p);
                }
            }
        }
    }

    /** If the current player can no longer draw, hand the turn to the next human who still can. */
    private void advanceCurrentHuman() {
        if (isDrawing(getCurrentPlayer()) || players.isEmpty()) {
            return;
        }
        int start = Math.max(0, players.indexOf(getCurrentPlayer()));
        for (int step = 1; step <= players.size(); step++) {
            Player p = players.get((start + step) % players.size());
            if (!p.isAI() && isDrawing(p)) {
                currentPlayer = p;
                return;
            }
        }
    }

    /**
     * Runs after every drawing action. When all the humans are finished the computers finish their pots,
     * and when nobody can draw any more the round moves on (reward choices, then buying).
     */
    private void afterBrewingAction() {
        if (gameOver || choosing || buying) {
            return;
        }
        if (allHumansFinished()) {
            finishAiBrewing();
        }
        advanceCurrentHuman();
        if (everyoneStopped()) {
            endBrewing();
        }
    }

    private void placeChip(Player p, Ingredient i) {
        int setNumber = ingredientSet.getSetNumber();
        int movement = i.getValue();

        boolean previousWasWhite = false;

        if (!p.getPot().isEmpty()) {
            Ingredient previous = p.getPot().get(p.getPot().size() - 1);
            previousWasWhite = previous.isWhite();
        }

        // Set 2 yellow: double the movement of the next chip.
        if (setNumber == 2 && p.doubleNextChip) {
            movement *= 2;
            p.doubleNextChip = false;
        }

        // Set 3 red: add the previous white chip's value.
        if (setNumber == 3 && i.isRed() && previousWasWhite) {
            movement += p.getPot().get(p.getPot().size() - 1).getValue();
        }

        // Set 4 red: white 1-chips move two spaces after a red chip.
        if (setNumber == 4 && i.isWhite() && i.getValue() == 1) {
            for (Ingredient chip : p.getPot()) {
                if (chip.isRed()) {
                    movement++;
                    break;
                }
            }
        }

        // Set 4 yellow: bonus depends on how many yellow chips are already placed.
        if (setNumber == 4 && i.isYellow()) {
            int previousYellows = 0;

            for (Ingredient chip : p.getPot()) {
                if (chip.isYellow()) {
                    previousYellows++;
                }
            }

            if (previousYellows < 3) {
                movement += previousYellows + 1;
            }
        }

        // Fortune Card 10: every orange chip moves 1 extra space.
        if (currentFortuneCardNumber == 10 && i.isOrange()) {
            movement++;
        }

        p.getPot().add(i);
        p.move(movement);
        p.getPotSpaces().add(p.getPosition());

        if (i.isWhite()) {
            p.addCherryBombs(i.getValue());
        }

        doEffect(p, i);

        if (p.isExploded()) {
            p.stop();
        }
    }

    private void drawExtraChip(Player p, int amount) {
    if (p.getBag().isEmpty() || p.isExploded()) {
        return;
    }

    ArrayList<Ingredient> drawn = new ArrayList<>();

    for (int i = 0; i < amount && !p.getBag().isEmpty(); i++) {
        int randomIndex = rng.nextInt(p.getBag().size());
        drawn.add(p.getBag().remove(randomIndex));
    }

    if (drawn.isEmpty()) {
        return;
    }

    // Randomly choose one of the extra chips to place.
    Ingredient chosen = drawn.remove(rng.nextInt(drawn.size()));

    // Return all unchosen chips to the bag.
    p.getBag().addAll(drawn);

    addMessage(p.getName() + " drew extra chips and placed "
        + chosen.getName() + ".");

    placeChip(p, chosen);

    if (p.isExploded()) {
        p.stop();
    }
}

private int countColor(Player p, String color) {
    int count = 0;

    for (Ingredient i : p.getPot()) {
        if (color.equalsIgnoreCase(i.getColor())) {
            count++;
        }
    }

    return count;
}

private Ingredient findChip(String color, int value) {
    if (ingredientSet != null) {
        for (Ingredient i : ingredientSet.getIngredients()) {
            if (color.equalsIgnoreCase(i.getColor())
                    && i.getValue() == value) {
                return i;
            }
        }
    }

    String name = color.substring(0, 1).toUpperCase()
        + color.substring(1) + " " + value + "-chip";

    return new Ingredient(name, color, value, 0, 1, "", null);
}

private void removeRandomColorChips(Player p, String color, int amount) {
    ArrayList<Integer> indexes = new ArrayList<>();

    for (int i = 0; i < p.getPot().size(); i++) {
        if (color.equalsIgnoreCase(p.getPot().get(i).getColor())) {
            indexes.add(i);
        }
    }

    Collections.shuffle(indexes, rng);

    int removeCount = Math.min(amount, indexes.size());

    indexes = new ArrayList<>(indexes.subList(0, removeCount));
    Collections.sort(indexes, Collections.reverseOrder());

    for (int index : indexes) {
        p.getPot().remove(index);
        p.getPotSpaces().remove(index);
    }
}

private void resolveSetScoringEffects() {
    for (Player p : players) {

        int setNumber = ingredientSet.getSetNumber();

        // Place Set 2 banked red chips after the last chip.
        if (setNumber == 2 && !p.bankedRedChips.isEmpty()) {
            for (Ingredient red : p.bankedRedChips) {
                p.getPot().add(red);
                p.move(red.getValue());
                p.getPotSpaces().add(p.getPosition());
            }

            addMessage(p.getName() + " placed their banked red chips.");
            p.bankedRedChips.clear();
        }

        // SET 1
        if (setNumber == 1) {

            // Green: ruby for each green chip in the last two positions.
            for (int i = Math.max(0, p.getPot().size() - 2);
                    i < p.getPot().size(); i++) {
                if (p.getPot().get(i).isGreen()) {
                    p.addRubies(1);
                }
            }

            // Purple: choose the highest available reward automatically.
            int purple = countColor(p, "purple");

            if (purple >= 3) {
                p.addPoints(2);
                p.moveDrop(1);
            } else if (purple == 2) {
                p.addPoints(1);
                p.addRubies(1);
            } else if (purple == 1) {
                p.addPoints(1);
            }
        }

        // SET 2
        else if (setNumber == 2) {

            // Green: gain a bonus chip for each green chip in the last two positions.
            for (int i = Math.max(0, p.getPot().size() - 2);
                    i < p.getPot().size(); i++) {

                Ingredient green = p.getPot().get(i);
                if (!green.isGreen()) continue;

                if (green.getValue() == 1) {
                    p.addToBag(findChip("orange", 1));
                } else if (green.getValue() == 2) {
                    p.addToBag(findChip(rng.nextBoolean() ? "blue" : "red", 1));
                } else if (green.getValue() == 4) {
                    p.addToBag(findChip(rng.nextBoolean() ? "yellow" : "purple", 1));
                }
            }

            // Purple: trade in up to 3 purple chips for the highest reward.
            int purple = countColor(p, "purple");
            int trade = Math.min(3, purple);

            if (trade > 0) {
                removeRandomColorChips(p, "purple", trade);

                if (trade == 1) {
                    p.addToBag(findChip("black", 1));
                    p.addPoints(1);
                    p.addRubies(1);
                } else if (trade == 2) {
                    p.addToBag(findChip("green", 1));
                    p.addToBag(findChip("blue", 2));
                    p.addPoints(3);
                    p.moveDrop(1);
                } else {
                    p.addToBag(findChip("yellow", 4));
                    p.addPoints(6);
                    p.addRubies(1);
                    p.moveDrop(2);
                }
            }
        }

        // SET 3
        else if (setNumber == 3) {

            // Green: if white total is exactly 7, move the last chip by
            // the total value of all green chips.
            if (p.getWhiteChipSum() == 7 && !p.getPot().isEmpty()) {
                int greenValue = 0;

                for (Ingredient chip : p.getPot()) {
                    if (chip.isGreen()) {
                        greenValue += chip.getValue();
                    }
                }

                if (greenValue > 0) {
                    p.move(greenValue);
                    p.getPotSpaces().set(
                        p.getPotSpaces().size() - 1,
                        p.getPosition()
                    );
                }
            }

            // Purple: VP based on the actual space where each purple landed.
            for (int i = 0; i < p.getPot().size(); i++) {
                Ingredient chip = p.getPot().get(i);

                if (chip.isPurple()) {
                    int position = p.getPotSpaces().get(i);

                    if (position >= 30) {
                        p.addPoints(3);
                    } else if (position >= 20) {
                        p.addPoints(2);
                    } else if (position >= 10) {
                        p.addPoints(1);
                    }
                }
            }
        }

        // SET 4
        else if (setNumber == 4) {

            // Green: spend one ruby for each green chip in the last two positions.
            int greenCount = 0;

            for (int i = Math.max(0, p.getPot().size() - 2);
                    i < p.getPot().size(); i++) {
                if (p.getPot().get(i).isGreen()) {
                    greenCount++;
                }
            }

            int paid = Math.min(greenCount, p.getRubies());

            if (paid > 0) {
                p.spendRubies(paid);
                p.moveDrop(paid);
            }

            // Purple: upgrade one randomly selected eligible chip.
            int purple = countColor(p, "purple");
            int fromValue = 0;
            int toValue = 0;

            if (purple >= 3) {
                fromValue = 1;
                toValue = 4;
            } else if (purple == 2) {
                fromValue = 2;
                toValue = 4;
            } else if (purple == 1) {
                fromValue = 1;
                toValue = 2;
            }

            if (fromValue > 0) {
                ArrayList<Integer> eligible = new ArrayList<>();

                for (int i = 0; i < p.getPot().size(); i++) {
                    if (p.getPot().get(i).getValue() == fromValue) {
                        eligible.add(i);
                    }
                }

                if (!eligible.isEmpty()) {
                    int chosenIndex = eligible.get(
                        rng.nextInt(eligible.size())
                    );

                    Ingredient oldChip = p.getPot().remove(chosenIndex);
                    p.getPotSpaces().remove(chosenIndex);

                    Ingredient upgraded = findChip(
                        oldChip.getColor(), toValue
                    );

                    p.addToBag(upgraded);

                    addMessage(p.getName() + " upgraded "
                        + oldChip.getName() + " to "
                        + upgraded.getName() + ".");
                }
            }
        }

        // BLACK BOOK: compare black chips with neighboring players.
        resolveBlackChips(p);
    }
}

private void resolveBlackChips(Player p) {
    int blackCount = countColor(p, "black");

    if (blackCount == 0 || players.size() < 2) {
        return;
    }

    int index = players.indexOf(p);
    Player left = players.get((index - 1 + players.size()) % players.size());
    Player right = players.get((index + 1) % players.size());

    if (players.size() == 2) {
        int opponentCount = countColor(left, "black");

        if (blackCount == opponentCount) {
            p.moveDrop(1);
        } else if (blackCount > opponentCount) {
            p.moveDrop(1);
            p.addRubies(1);
        }
    } else {
        int leftCount = countColor(left, "black");
        int rightCount = countColor(right, "black");

        if (blackCount > leftCount || blackCount > rightCount) {
            p.moveDrop(1);
        }

        if (blackCount > leftCount && blackCount > rightCount) {
            p.addRubies(1);
        }
    }
}
    // Humans whose pot just exploded while their flask is filled: each one decides whether to use it

    private void drawChip(Player p) {
        if (p == null || p.isStopped()) return;

        if (p.getBag().isEmpty()) {
            p.stop();
            addMessage(p.getName() + " has no ingredients left.");
            return;
        }

        boolean protectedDraw = p.blueProtectionDraws > 0;
        if (protectedDraw) {
            p.blueProtectionDraws--;
        }

        Ingredient i = p.getBag().remove(rng.nextInt(p.getBag().size()));

        // Set 2 red chips are stored for the end of brewing.
        if (ingredientSet.getSetNumber() == 2 && i.isRed()) {
            p.bankedRedChips.add(i);
            addMessage(p.getName() + " banked " + i.getName() + ".");
        } else {
            placeChip(p, i);
        }

        if (p.isExploded()) {
            if (protectedDraw) {
                p.explosionProtected = true;
                addMessage(p.getName() + " is protected by a blue chip!");
            } else {
                p.stop();
                addMessage(p.getName() + "'s pot exploded.");
            }
        } else if (p.isAI() && p.getAI().shouldStop(p)) {
            p.stop();
        } else if (p.getBag().isEmpty()) {
            p.stop();
        }
    }

    private void doEffect(Player p, Ingredient i) {
    int setNumber = ingredientSet.getSetNumber();
    String color = i.getColor() == null ? "" : i.getColor().toLowerCase();

    // DEFAULT SET
    if (setNumber == 0) {
        String effect = i.getEffect() == null ? "" : i.getEffect().toLowerCase();

        if (color.equals("blue") && effect.contains("bomb")) {
            p.lowerBombs(1);
        } else if (color.equals("red") && effect.contains("move")) {
            p.move(1);
        } else if (color.equals("yellow") && effect.contains("threshold")) {
            p.LIMIT = 9;
        } else if (color.equals("green") && effect.contains("ruby")) {
            p.addRubies(1);
        } else if (color.equals("purple")) {
            p.addPoints(1);
        } else if (color.equals("orange") && effect.contains("coin")) {
            p.addCoins(1);
        }

        return;
    }

    // SET 1
    if (setNumber == 1) {

            // BLUE: draw extra chips and randomly place one.
            if (color.equals("blue")) {
                drawExtraChip(p, i.getValue());
            }

            // RED: bonus movement based on orange chips in the pot.
            else if (color.equals("red")) {
                int orangeCount = 0;

                for (Ingredient chip : p.getPot()) {
                    if (chip.isOrange()) {
                        orangeCount++;
                    }
                }

                if (orangeCount >= 3) {
                    p.move(2);
                } else if (orangeCount >= 1) {
                    p.move(1);
                }
            }

            // YELLOW: return the immediately preceding white chip to the bag.
            else if (color.equals("yellow") && p.getPot().size() >= 2) {
                int lastIndex = p.getPot().size() - 2;
                Ingredient previous = p.getPot().get(lastIndex);

                if (previous.isWhite()) {
                    p.getPot().remove(lastIndex);
                    p.getPotSpaces().remove(lastIndex);
                    p.getBag().add(previous);
                    p.lowerBombs(previous.getValue());

                    addMessage(p.getName() + " returned a white chip to the bag.");
                }
            }
        }

        // SET 2
        else if (setNumber == 2) {

            // BLUE: protection for the next 1, 2, or 4 draws.
            if (color.equals("blue")) {
                p.blueProtectionDraws =
                    Math.max(p.blueProtectionDraws, i.getValue());
            }

            // YELLOW: double the next chip's movement.
            else if (color.equals("yellow")) {
                p.doubleNextChip = true;
            }
        }

        // SET 3
        else if (setNumber == 3) {

            // BLUE: ruby immediately if placed on a ruby space.
            if (color.equals("blue")) {
                if (board.hasRuby(p.getPosition())) {
                    p.addRubies(1);
                    addMessage(p.getName() + " gained a ruby from a blue chip.");
                }
            }

            // YELLOW: raise the explosion threshold.
            else if (color.equals("yellow")) {
                p.yellowChipsDrawn++;

                if (p.yellowChipsDrawn >= 3) {
                    p.LIMIT = 9;
                } else {
                    p.LIMIT = 8;
                }
            }
        }

        // SET 4
        else if (setNumber == 4) {

            // BLUE: victory points if placed on a ruby space.
            if (color.equals("blue")) {
                if (board.hasRuby(p.getPosition())) {
                    p.addPoints(i.getValue());
                    addMessage(p.getName() + " gained " + i.getValue()
                        + " VP from a blue chip.");
                }
            }
        }
    }

    public void stopPlayer(int index) {
        if (index < 0 || index >= players.size() || choosing || buying || gameOver) {
            return;
        }
        players.get(index).stop();
        addMessage(players.get(index).getName() + " stopped.");
        afterBrewingAction();
    }

    public void useFlask(int index) {
    if (index < 0 || index >= players.size() || choosing || buying || gameOver) {
        return;
    }

    Player player = players.get(index);

    // Player must still be brewing and must not have busted.
    if (!isBrewing() || player.isExploded()) {
        return;
    }

    // Flask must still be available.
    if (!player.flaskFilled) {
        messages.add("Your flask has already been used.");
        return;
    }

    if (player.pot.isEmpty()) {
        messages.add("No ingredient to return. Flask was unused.");
        return;
    }

    Ingredient lastIngredient = player.pot.get(player.pot.size() - 1);

    // The most recently drawn ingredient must be a cherry bomb.
    if (!lastIngredient.isCherryBomb()) {
        messages.add("Last ingredient draw was not a cherry bomb. Flask was unused");
        return;
    }

    // Return the last cherry bomb to the bag and undo everything it did.
    player.getPot().remove(player.getPot().size() - 1);
    if (!player.getPotSpaces().isEmpty()) {
        player.getPotSpaces().remove(player.getPotSpaces().size() - 1);
    }
    player.getBag().add(lastIngredient);
    player.lowerBombs(lastIngredient.getValue());

    int before = player.getPotSpaces().isEmpty()
            ? getRoundStartPosition(player)
            : player.getPotSpaces().get(player.getPotSpaces().size() - 1);
    player.move(before - player.getPosition());

    // Mark the flask as used.
    player.useFlask();

    messages.add(player.getName() + " used their flask!");

    if (everyoneStopped()) {
        endBrewing();
    }
}

    private void flask(Player p) {
        if (p == null || !p.isFlaskFilled() || p.isStopped() || p.getPot().isEmpty()) {
            return;
        }
        if (p.getRubies() < 2) {
            return;
        }
        Ingredient last = p.getPot().get(p.getPot().size() - 1);
        if (!last.isCherryBomb()) {
            return;
        }
        p.getPot().remove(last);
        if (!p.getPotSpaces().isEmpty()) p.getPotSpaces().remove(p.getPotSpaces().size() - 1);
        p.getBag().add(last);
        p.move(-last.getValue());
        p.lowerBombs(last.getValue());
        p.useFlask();
        p.spendRubies(2);
        p.resume();
        addMessage(p.getName() + " used a flask.");
    }

    private boolean everyoneStopped() {
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (!p.isStopped() && !p.isExploded() && !p.getBag().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void endBrewing() {
        if (choosing || buying || gameOver || awaitingDiceRoll || awaitingSchadenfreude) {
            return;
        }
        choosing = true;
        Arrays.fill(decided, false);
        nextChoice();
    }

    private void nextChoice() {
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (p.isExploded() && !p.explosionProtected && !decided[i]) {
                if (p.isAI()) {
                    boolean coins = p.getAI().takeCoins(p, board, round);
                    p.setTakeCoins(coins);
                    decided[i] = true;
                    addMessage(p.getName() + (coins ? " chose coins." : " chose points."));
                    continue;
                }
                current = i;
                return;
            }
        }
        choosing = false;
        startSchadenfreude();   // card 7 first, then the dice popup
    }

    public void choose(boolean takeCoins) {
        if (!choosing || current < 0 || current >= players.size()) {
            return;
        }
        Player p = players.get(current);
        p.setTakeCoins(takeCoins);
        decided[current] = true;
        addMessage(p.getName() + (takeCoins ? " chose coins." : " chose points."));
        nextChoice();
    }

    private void rollDice() {
        diceResult = rng.nextInt(6) + 1;
    }

            /** Official rule: the non-exploded player(s) who got furthest in their pot roll the bonus die. */
    private List<Player> findDiceRollers() {
        List<Player> result = new ArrayList<>();
        int best = -1;

        for (Player p : players) {
            if (p.isExploded() && !p.explosionProtected) {
                continue;
            }
            int pos = p.getPosition();
            if (pos > best) {
                best = pos;
                result.clear();
                result.add(p);
            } else if (pos == best) {
                result.add(p);
            }
        }
        return result;
    }

    private void applyDieFace(Player p, String face) {
        switch (face) {
            case "vp1":
                p.addPoints(1);
                addMessage(p.getName() + " rolled +1 victory point.");
                break;
            case "vp2":
                p.addPoints(2);
                addMessage(p.getName() + " rolled +2 victory points.");
                break;
            case "dFor":
                p.moveDrop(1);
                addMessage(p.getName() + " rolled: droplet moves 1 space.");
                break;
            case "plusRuby":
                p.addRubies(1);
                addMessage(p.getName() + " rolled +1 ruby.");
                break;
            case "plusO":
                p.addToBag(findChip("orange", 1));
                addMessage(p.getName() + " rolled an orange 1-chip for the bag.");
                break;
            default:
                break;
        }
    }

    /** Called by the dice popup: the roller(s) roll, the round is scored, and buying starts. */
    public void rollDiceAndContinue() {
        if (!awaitingDiceRoll) {
            return;
        }
        awaitingDiceRoll = false;

        int rollsEach = (currentFortuneCardNumber == 1) ? 2 : 1;   // The Pot is Full

        diceRolls = new ArrayList<>();
        for (Player p : diceRollers) {
            List<String> faces = new ArrayList<>();
            for (int r = 0; r < rollsEach; r++) {
                String face = DIE_FACES[rng.nextInt(DIE_FACES.length)];
                faces.add(face);
                applyDieFace(p, face);
            }
            diceRolls.add(faces);
        }

        buying = true;
        scoreAll();
        Arrays.fill(decided, false);
        current = 0;
        currentPlayer = players.get(0);
        nextBuyer();
    }

    public boolean isAwaitingDiceRoll() {
        return awaitingDiceRoll;
    }

    public List<Player> getDiceRollers() {
        return diceRollers;
    }

    public List<List<String>> getDiceRolls() {
        return diceRolls;
    }
        private void scoreAll() {
        resolveSetScoringEffects();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            int position = Math.min(p.getPosition(), board.getLength() - 1);

            if (p.isExploded() && !p.explosionProtected) {
                if (p.isTakeCoins()) {
                    p.addCoins(board.getCoins(position));
                } else {
                    p.addPoints(board.getPoints(position));
                }
            } else {
                p.addCoins(board.getCoins(position));
                p.addPoints(board.getPoints(position));
            }

            if (board.hasRuby(position)) {
                p.addRubies(1);
                if (currentFortuneCardNumber == 8) {   // It's Shining Extra Bright
                    p.addRubies(1);
                }
                if (currentFortuneCardNumber == 9) {   // Lucky Devil
                    p.addPoints(2);
                }
            }

            if (currentFortuneCardNumber == 6 && p.getWhiteChipSum() == 7) {   // Seasoned Perfectly
                p.moveDrop(1);
            }
        }
    }

        // ---------- Fortune Card 2: Well Stirred ----------

    public boolean canUseWellStirred(Player p) {
        if (currentFortuneCardNumber != 2 || p == null || !isBrewing()) {
            return false;
        }
        if (wellStirredUsed.contains(p) || p.isStopped() || p.isExploded()) {
            return false;
        }
        List<Ingredient> pot = p.getPot();
        if (pot.isEmpty() || !pot.get(pot.size() - 1).isWhite()) {
            return false;
        }
        int whites = 0;
        for (Ingredient i : pot) {
            if (i.isWhite()) {
                whites++;
            }
        }
        return whites == 1;   // the last chip must be the FIRST white chip drawn
    }

    public void useWellStirred(Player p) {
        if (!canUseWellStirred(p)) {
            return;
        }
        List<Ingredient> pot = p.getPot();
        List<Integer> spaces = p.getPotSpaces();

        Ingredient chip = pot.remove(pot.size() - 1);
        if (!spaces.isEmpty()) {
            spaces.remove(spaces.size() - 1);
        }
        p.getBag().add(chip);

        int before = spaces.isEmpty() ? getRoundStartPosition(p) : spaces.get(spaces.size() - 1);
        p.move(before - p.getPosition());
        p.lowerBombs(chip.getValue());

        wellStirredUsed.add(p);
        addMessage(p.getName() + " put a white chip back into the bag (Well Stirred).");
    }

    // ---------- Fortune Card 7: Schadenfreude ----------

    private void startSchadenfreude() {
        schadenQueue.clear();
        if (currentFortuneCardNumber == 7) {
            for (int i = 0; i < players.size(); i++) {
                Player p = players.get(i);
                if (p.isExploded() && !p.explosionProtected) {
                    Player left = players.get((i + 1) % players.size());
                    if (left != p) {
                        schadenQueue.add(new Player[]{p, left});
                    }
                }
            }
        }
        advanceSchadenfreude();
    }

    private void advanceSchadenfreude() {
        // Computer players pick a random color on their own.
        while (!schadenQueue.isEmpty() && schadenQueue.get(0)[1].isAI()) {
            Player[] pair = schadenQueue.remove(0);
            List<String> colors = getSchadenfreudeColors();
            if (!colors.isEmpty()) {
                giveSchadenfreudeChip(pair[1], colors.get(rng.nextInt(colors.size())));
            }
        }

        if (schadenQueue.isEmpty()) {
            awaitingSchadenfreude = false;
            awaitingDiceRoll = true;   // on to the dice popup
            diceRollers = findDiceRollers();
            diceRolls = new ArrayList<>();
        } else {
            awaitingSchadenfreude = true;
        }
    }

    private void giveSchadenfreudeChip(Player receiver, String color) {
        receiver.addToBag(findChip(color, 2));
        addMessage(receiver.getName() + " received a " + color + " 2-chip (Schadenfreude).");
    }

    public void chooseSchadenfreudeChip(String color) {
        if (!awaitingSchadenfreude || schadenQueue.isEmpty()) {
            return;
        }
        Player[] pair = schadenQueue.remove(0);
        giveSchadenfreudeChip(pair[1], color);
        advanceSchadenfreude();
    }

    public List<String> getSchadenfreudeColors() {
        List<String> colors = new ArrayList<>();
        if (ingredientSet != null) {
            for (Ingredient i : ingredientSet.getIngredients()) {
                String c = i.getColor();
                if (c != null && !i.isCherryBomb() && !c.equalsIgnoreCase("purple")
                        && !colors.contains(c.toLowerCase())) {
                    colors.add(c.toLowerCase());
                }
            }
        }
        return colors;
    }

    public boolean isAwaitingSchadenfreude() {
        return awaitingSchadenfreude;
    }

    public Player getSchadenfreudeGiver() {
        return schadenQueue.isEmpty() ? null : schadenQueue.get(0)[0];
    }

    public Player getSchadenfreudeReceiver() {
        return schadenQueue.isEmpty() ? null : schadenQueue.get(0)[1];
    }

    private void updateShop() {
        shop.clear();
        if (set != null && set.getIngredients() != null) {
            for (int i = 0; i < set.getIngredients().size(); i++) {
                Ingredient ing = set.getIngredients().get(i);
                if (!shop.contains(ing)) {
                    shop.add(ing);
                }
            }
        }
    }

    public boolean canBuy(Ingredient i) {
        if (current < 0 || current >= players.size()) {
            return false;
        }
        return canBuy(players.get(current), i);
    }

    private boolean canBuy(Player p, Ingredient i) {
    return buying
            && p != null
            && i != null
            && shop.contains(i)
            && isIngredientUnlocked(i)
            && p.getCoins() >= i.getCost();
    }

    public boolean isIngredientUnlocked(Ingredient i) {
    return i != null && round >= i.unlockRound;
    }

    public void buy(Ingredient i) {
        if (current >= 0 && current < players.size()) {
            buy(players.get(current), i);
        }
    }

    private void buy(Player p, Ingredient i) {
        if (!shop.contains(i)) {
            return;
        }
        if (canBuy(p, i)) {
            p.getBag().add(i);
            p.setCoins(p.getCoins() - i.getCost());
            totalChipsBought++;
            addMessage(p.getName() + " bought " + i.getName() + ".");
        }
    }

    public Ingredient buyChip(Player p) {
        if (ingredientSet == null) return null;
        int coins = p.getCoins();
        if (coins == 0) return null;
        
        int bestChipValue = 0;
        for (int value = 4; value >= 1; value--) {
            int cost = ingredientSet.getCost(value);
            if (coins >= cost) {
                bestChipValue = value;
                break;
            }
        }
        
        if (bestChipValue == 0) return null;
        
        for (Ingredient i : ingredientSet.getIngredients()) {
            if (i.getValue() == bestChipValue
                    && round >= i.unlockRound
                    && p.getCoins() >= i.getCost()) {

                p.spendCoins(i.getCost());
                p.addToBag(i);
                return i;
            }
        }
        
        return null;
    }

    public void buyDrop() {
        if (!buying || current < 0 || current >= players.size()) {
            return;
        }
        Player p = players.get(current);
        if (p.getRubies() < 2) {
            return;
        }
        p.spendRubies(2);
        p.moveDrop(1);
        addMessage(p.getName() + " bought a drop.");
    }

    public void buyFlask() {
        if (!buying || current < 0 || current >= players.size()) {
            return;
        }
        Player p = players.get(current);
        if (p.getRubies() < 2 || p.isFlaskFilled()) {
            return;
        }
        p.spendRubies(2);
        p.fillFlask();
        addMessage(p.getName() + " bought a flask.");
    }

        public static final int COINS_PER_VP = 5;
    public static final int RUBIES_PER_VP = 2;

    /** Round 9: no ingredients, coins and rubies are turned into victory points instead. */
    public boolean isFinalRound() {
        return round == MAX_ROUNDS;
    }

    public int getAffordableCoinVP(Player p) {
        return p == null ? 0 : p.getCoins() / COINS_PER_VP;
    }

    public int getAffordableRubyVP(Player p) {
        return p == null ? 0 : p.getRubies() / RUBIES_PER_VP;
    }

    public void buyVictoryPoint(Player p) {
        if (!isFinalRound() || !buying || p == null || p.getCoins() < COINS_PER_VP) {
            return;
        }
        p.spendCoins(COINS_PER_VP);
        p.addPoints(1);
        addMessage(p.getName() + " bought 1 victory point for " + COINS_PER_VP + " coins.");
    }

    public void buyAllVictoryPoints(Player p) {
        int n = getAffordableCoinVP(p);
        if (!isFinalRound() || !buying || n <= 0) {
            return;
        }
        p.spendCoins(n * COINS_PER_VP);
        p.addPoints(n);
        addMessage(p.getName() + " bought " + n + " victory point" + (n == 1 ? "" : "s") + " with coins.");
    }

    public void tradeRubiesForVP(Player p) {
        if (!isFinalRound() || !buying || p == null || p.getRubies() < RUBIES_PER_VP) {
            return;
        }
        p.spendRubies(RUBIES_PER_VP);
        p.addPoints(1);
        addMessage(p.getName() + " traded " + RUBIES_PER_VP + " rubies for 1 victory point.");
    }

    public void tradeAllRubiesForVP(Player p) {
        int n = getAffordableRubyVP(p);
        if (!isFinalRound() || !buying || n <= 0) {
            return;
        }
        p.spendRubies(n * RUBIES_PER_VP);
        p.addPoints(n);
        addMessage(p.getName() + " traded rubies for " + n + " victory point" + (n == 1 ? "" : "s") + ".");
    }

    public void doneBuying() {
    if (!buying || current < 0 || current >= players.size() || gameOver) {
        return;
    }

    decided[current] = true;

    addMessage(players.get(current).getName() + " is done buying.");

    nextBuyer();
    }

    
    private void nextBuyer() {
        if (!buying || players.isEmpty()) {
            return;
        }

        // Find the next player who has not finished buying.
        // Start with the current player instead of skipping them.
        for (int i = 0; i < players.size(); i++) {
            if (decided[current]) {
                current = (current + 1) % players.size();
                continue;
            }

            Player p = players.get(current);
            currentPlayer = p;

            if (p.isAI()) {
                aiBuy(p);
                decided[current] = true;
                current = (current + 1) % players.size();
                continue;
            }

            // This human player gets to buy.
            return;
        }

        // Everyone has finished buying.
        endRound();
    }


    private void aiBuy(Player p) {
                if (isFinalRound()) {
            buyAllVictoryPoints(p);
            tradeAllRubiesForVP(p);
        }
        if (p.getAI() != null && p.getAI().takeCoins(p, board, round)) {
            p.setTakeCoins(true);
        }
        addMessage(p.getName() + " is done buying.");
    }

    private void endRound() {
        round++;
        currentRound = round;
        if (round > MAX_ROUNDS) {
            gameOver = true;
            buying = false;
            addMessage("Game Over! Final winner determined.");
            return;
        }
        startRound();
    }

    public void playTurn() {
        turn++;
        if (turn > MAX_ROUNDS) {
            determineWinners();
            gameOver = true;
            return;
        }
        
        if (!players.isEmpty()) {
            currentPlayer = players.get(currentPlayerIndex);
            currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
            current = currentPlayerIndex;
        }
        
        activateIngredientBooks();
        playRound();
        evaluateRound();
    }

    public void playRound() {

        
        if (currentRound > 1) {
            int ratDistance = calculateRatDistance();
            for (int i = 1; i < players.size(); i++) {
                players.get(i).addRatTails(ratDistance);
            }
        }
        
        for (Player p : players) {
            p.startRound(p.getBag());
            while (!p.isStopped() && !p.isExploded()) {
                Ingredient ing = p.draw();
                if (ing == null) break;
                
                if (ing.isCherryBomb()) {
                    p.addCherryBombs(ing.getValue());
                } else {
                    p.move(ing.getValue());
                }
                
                if (p.getAI() != null && p.getAI().shouldStop(p)) {
                    p.stop();
                }
            }
        }
    }

    public void activateIngredientBooks() {
        for (IngredientSet book : ingredientBooks) {
            if (book.getRound() == turn) {
                book.setActive(true);
            }
        }
        isActive = true;
    }

    public void evaluateRound() {
        for (Player p : players) {
            p.checkLastSpaceBonus(board);
        }
        
        for (Player p : players) {
            int position = p.getPosition();
            if (board.hasRuby(position)) {
                p.recordRubySpace();
            }
        }
        
        for (Player p : players) {
            int roll = (int)(Math.random() * 6) + 1;
            p.addPoints(roll);
        }
        
        for (Player p : players) {
            if (!p.isExploded()) {
                p.collectRuby();
            }
        }
        
        for (Player p : players) {
            Ingredient chip = buyChip(p);
            if (chip != null) {
                totalChipsBought++;
            }
        }
    }

    public int calculateRatDistance() {
        return 1;
    }

    public Player winner() {
        if (players.isEmpty()) {
            return null;
        }
        Player winner = players.get(0);
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (p.getPoints() > winner.getPoints()
                    || (p.getPoints() == winner.getPoints() && p.getRubies() > winner.getRubies())
                    || (p.getPoints() == winner.getPoints() && p.getRubies() == winner.getRubies()
                        && p.getPot().size() > winner.getPot().size())) {
                winner = p;
            }
        }
        return winner;
    }

    public List<Player> determineWinners() {
        int maxPoints = -1;
        List<Player> winners = new ArrayList<>();
        for (Player p : players) {
            if (p.getPoints() > maxPoints) {
                maxPoints = p.getPoints();
                winners.clear();
                winners.add(p);
            } else if (p.getPoints() == maxPoints) {
                winners.add(p);
            }
        }
        return winners;
    }

    public void addMessage(String text) {
        messages.add(text);
    }

    public Player getCurrentPlayer() {
        return currentPlayer != null ? currentPlayer : (players.isEmpty() ? null : players.get(current));
    }

    public List<Player> getPlayers() {
        return players;
    }

    public IngredientSet getSet() {
        return set;
    }

    public List<Ingredient> getShop() {
        return shop;
    }

    public Board getBoard() {
        return board;
    }

    public Card getCurrentCard() {
        return currentCard;
    }

    public int getRound() {
        return round;
    }

    public int getCurrent() {
        return current;
    }

    public int getDiceResult() {
        return diceResult;
    }

    public List<String> getMessages() {
        return messages;
    }

    public List<String> getFortuneCardEffects() {
        return fortuneCardEffects;
    }

    public boolean isBrewing() {
        return !choosing && !buying && !awaitingDiceRoll && !awaitingSchadenfreude && !gameOver;
    }

    public boolean isChoosing() {
        return choosing;
    }

    public boolean isBuying() {
        return buying;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public IngredientSet getIngredientSet() {
        return ingredientSet;
    }

    public int getTurn() {
        return turn;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public int getCurrentRound() {
        return currentRound;
    }

    public int getMaxRounds() {
        return MAX_ROUNDS;
    }

    public List<IngredientSet> getIngredientBooks() {
        return ingredientBooks;
    }

    public List<Ingredient> getBoughtThisTurn() {
        return boughtThisTurn;
    }

    public List<Ingredient> getBonusChips() {
        return bonusChips;
    }

    public int getBonusCount() {
        return bonusCount;
    }

    public void incrementBonusCount() {
        bonusCount++;
    }

    public void addBonusChip(Ingredient chip) {
        bonusChips.add(chip);
        bonusCount++;
    }

    public int getTotalRubyCollected() {
        return totalRubyCollected;
    }

    public int getTotalVPCollected() {
        return totalVPCollected;
    }

    public int getTotalChipsBought() {
        return totalChipsBought;
    }

    public int getTurnTracker() {
        return turnTracker;
    }

    public void applyFortuneCardEffect(int cardNum) {
    if (cardNum < 1 || cardNum > 11) {
        currentFortuneCardNumber = 0;
        return;
    }

    currentFortuneCardNumber = cardNum;
        if (cardNum == 3) {   // Living in Luxury: white threshold goes from 7 to 9
        for (Player p : players) {
            p.LIMIT = 9;
        }
    }

    addMessage("Fortune Card #" + cardNum + " is active: "
            + getFortuneCardDescription(cardNum));
}

public String getFortuneCardDescription(int cardNum) {
    switch (cardNum) {
        case 1:  return "Any player who rolls the die this round rolls twice.";
        case 2:  return "This round, you may put the first white chip you draw back into the bag.";
        case 3:  return "The threshold for white chips is raised from 7 to 9 this round.";
        case 6:  return "If your white chips total exactly 7 at the end of the round, move your droplet 1 space forward.";
        case 7:  return "If your pot explodes this round, the player to your left gets any one 2-chip.";
        case 8:  return "If you reach a scoring space with a ruby this round, you get an extra ruby.";
        case 9:  return "If you reach a scoring space with a ruby this round, you get an extra 2 victory points, even if your pot exploded.";
        case 10: return "In this round, every orange chip is moved 1 extra space forward.";
        case 11: return "At the end of the round, all flasks get a free refill.";
        default: return "No Fortune Card effect.";
    }
}
    //newest commit is Quacks finished
}