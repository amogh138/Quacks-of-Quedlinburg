import java.util.*;

public class Game {
    private final int MAX_ROUNDS = 9;
    private int playerCount;
    private int humanCount;
    private IngredientSet set;
    public List<Player> players;
    public Board board;
    public List<Card> cards;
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
    private Card currentCard;
    private boolean choosing;
    private boolean buying;
    private boolean gameOver;
    private int current;
    private int diceResult;
    private int round;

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
        for (int i = 1; i <= 24; i++) {
            boolean isPink = i <= 12;
            cards.add(new Card(i, null, isPink));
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
        buying = false;
        Arrays.fill(decided, false);
        currentCard = cards.isEmpty() ? null : cards.remove(0);
        shop.clear();
        updateShop();

        if (currentCard != null && currentCard.isFortuneCard()) {
            applyFortuneCardEffect(currentCard.getCardNum());
        }

        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            p.getBag().addAll(p.getPot());
            p.getPot().clear();
            p.getPotSpaces().clear();
            p.setPosition(0);
            p.addCherryBombs(-p.getCherryBombTotal());
            p.setPosition(p.getRatTails());
            p.setTakeCoins(false);
            p.resume();
        }
        giveRatTails();
        if (!players.isEmpty()) {
            currentPlayer = players.get(0);
        }
        addMessage("Round " + round + " has started.");
    }

    private void giveRatTails() {
        int highest = 0;
        for (int i = 0; i < players.size(); i++) {
            if (players.get(i).getPoints() > highest) {
                highest = players.get(i).getPoints();
            }
        }
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            int tails = highest - p.getPoints();
            p.addRatTails(tails);
            p.setPosition(Math.min(Player.LAST_POT_SPACE, p.getStartPosition() + tails));   // counting starts at the drop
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

    private void drawChip(Player p) {
        if (p == null || p.isStopped()) {
            return;
        }
        if (p.getBag().isEmpty()) {
            p.stop();
            addMessage(p.getName() + " has no ingredients left.");
            return;
        }
        Ingredient i = p.getBag().remove(rng.nextInt(p.getBag().size()));
        p.getPot().add(i);
        p.move(i.getValue());
        p.getPotSpaces().add(p.getPosition());   // remember which pot space this chip landed on
        if (i.isCherryBomb()) {
            p.addCherryBombs(i.getValue());
        }
        doEffect(p, i);
        addMessage(p.getName() + " drew " + i.getName() + ".");
        if (p.isExploded()) {
            p.stop();
            addMessage(p.getName() + "'s pot exploded.");
        } else if (p.isAI() && p.getAI().shouldStop(p)) {
            p.stop();
        } else if (p.getBag().isEmpty()) {
            p.stop();
        }
    }

    private void doEffect(Player p, Ingredient i) {
        String color = i.getColor() == null ? "" : i.getColor().toLowerCase();
        String effect = i.getEffect() == null ? "" : i.getEffect().toLowerCase();
        if (color.equals("orange") || color.equals("pumpkin")) {
            if (effect.contains("coin")) {
                p.addCoins(1);
            }
        } else if (color.equals("green") || color.equals("spider")) {
            if (effect.contains("ruby")) {
                p.addRubies(1);
            }
        } else if (color.equals("blue") || color.equals("crow")) {
            if (effect.contains("bomb")) {
                p.lowerBombs(1);
            }
        } else if (color.equals("red") || color.equals("toadstool")) {
            if (effect.contains("move") || effect.contains("space")) {
                p.move(1);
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
        flask(players.get(index));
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
        if (choosing || buying || gameOver) {
            return;
        }
        choosing = true;
        Arrays.fill(decided, false);
        nextChoice();
    }

    private void nextChoice() {
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (p.isExploded() && !decided[i]) {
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
        buying = true;
        rollDice();
        scoreAll();
        Arrays.fill(decided, false);
        current = 0;
        nextBuyer();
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

    private void scoreAll() {
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            int position = Math.min(p.getPosition(), board.getLength() - 1);

            if (p.isExploded()) {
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
            }
        }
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
        return buying && p != null && i != null && shop.contains(i) && p.getCoins() >= i.getCost();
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
            if (i.getValue() == bestChipValue && p.getCoins() >= i.getCost()) {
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

    public void doneBuying() {
        if (!buying || current < 0 || current >= players.size() || gameOver) {
            return;
        }
        decided[current] = true;
        addMessage(players.get(current).getName() + " is done buying.");
        nextBuyer();
    }

    private void nextBuyer() {
        if (!buying) {
            return;
        }
        int checked = 0;
        while (checked < players.size() && decided[current]) {
            current = (current + 1) % players.size();
            checked++;
        }
        if (checked == players.size()) {
            endRound();
            return;
        }
        Player p = players.get(current);
        currentPlayer = p;
        if (p.isAI()) {
            aiBuy(p);
            decided[current] = true;
            current = (current + 1) % players.size();
            nextBuyer();
        }
    }

    private void aiBuy(Player p) {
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
        if (!cards.isEmpty()) {
            currentCard = cards.get(0);
            if (currentCard.isFortuneCard()) {
                applyFortuneCardEffect(currentCard.getCardNum());
            }
            cards.remove(0);
        }
        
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
        return !choosing && !buying && !gameOver;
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

    private void applyFortuneCardEffect(int cardNum) {
        if (set == null) return;
        switch (cardNum) {
            case 1:
                for (Player p : players) {
                    for (Ingredient i : p.getPot()) {
                        if (i.getColor() != null && (i.getColor().equals("blue") || i.getColor().equals("crow"))) {
                            i.setValue(i.getValue() + 2);
                        }
                    }
                }
                break;
            case 2:
                for (Ingredient i : set.getIngredients()) {
                    if (i.getColor() != null && (i.getColor().equals("orange") || i.getColor().equals("pumpkin"))) {
                        i.setCost(Math.max(0, i.getCost() - 1));
                    }
                }
                break;
            case 3:
                for (Player p : players) {
                    for (Ingredient i : p.getPot()) {
                        if (i.getColor() != null && (i.getColor().equals("green") || i.getColor().equals("spider"))) {
                            for (Ingredient j : p.getPot()) {
                                if (j.getColor() != null && j.getColor().equals("white")) {
                                    j.setValue(j.getValue() + 1);
                                }
                            }
                        }
                    }
                }
                break;
            case 4:
                for (Player p : players) {
                    for (Ingredient i : p.getPot()) {
                        if (i.getColor() != null && (i.getColor().equals("purple") || i.getColor().equals("ghost"))) {
                            for (Ingredient j : p.getPot()) {
                                if (j.getColor() != null && (j.getColor().equals("yellow") || j.getColor().equals("mandrake"))) {
                                    j.setValue(j.getValue() + 1);
                                }
                            }
                        }
                    }
                }
                break;
            case 5:
                for (Ingredient i : set.getIngredients()) {
                    if (i.getColor() != null && (i.getColor().equals("blue") || i.getColor().equals("crow"))) {
                        i.setCost(Math.max(0, i.getCost() - 1));
                    }
                }
                break;
            case 6:
                for (Player p : players) {
                    for (Ingredient i : p.getPot()) {
                        if (i.getColor() != null && (i.getColor().equals("orange") || i.getColor().equals("pumpkin"))) {
                            for (Ingredient j : p.getPot()) {
                                if (j.getColor() != null && (j.getColor().equals("red") || j.getColor().equals("toadstool"))) {
                                    j.setValue(j.getValue() + 1);
                                }
                            }
                        }
                    }
                }
                break;
            case 7:
                for (Player p : players) {
                    for (Ingredient i : p.getPot()) {
                        if (i.getColor() != null && i.getColor().equals("white")) {
                            for (Ingredient j : p.getPot()) {
                                if (j.getColor() != null && (j.getColor().equals("purple") || j.getColor().equals("ghost"))) {
                                    j.setValue(j.getValue() + 1);
                                }
                            }
                        }
                    }
                }
                break;
            case 8:
                for (Player p : players) {
                    for (Ingredient i : p.getPot()) {
                        if (i.getColor() != null && (i.getColor().equals("purple") || i.getColor().equals("ghost"))) {
                            for (Ingredient j : p.getPot()) {
                                if (j.getColor() != null && (j.getColor().equals("blue") || j.getColor().equals("crow"))) {
                                    j.setValue(j.getValue() + 1);
                                }
                            }
                        }
                    }
                }
                break;
            case 9:
                for (Ingredient i : set.getIngredients()) {
                    if (i.getColor() != null && (i.getColor().equals("yellow") || i.getColor().equals("mandrake"))) {
                        i.setCost(Math.max(0, i.getCost() - 1));
                    }
                }
                break;
            case 10:
                for (Player p : players) {
                    for (Ingredient i : p.getPot()) {
                        if (i.getColor() != null && (i.getColor().equals("red") || i.getColor().equals("toadstool"))) {
                            for (Ingredient j : p.getPot()) {
                                if (j.getColor() != null && (j.getColor().equals("green") || j.getColor().equals("spider"))) {
                                    j.setValue(j.getValue() + 1);
                                }
                            }
                        }
                    }
                }
                break;
            case 11:
                for (Ingredient i : set.getIngredients()) {
                    if (i.getColor() != null && (i.getColor().equals("red") || i.getColor().equals("toadstool"))) {
                        i.setCost(Math.max(0, i.getCost() - 1));
                    }
                }
                break;
            case 12:
                for (Player p : players) {
                    for (Ingredient i : p.getPot()) {
                        if (i.getColor() != null && i.getColor().equals("white")) {
                            for (Ingredient j : p.getPot()) {
                                if (j.getColor() != null && (j.getColor().equals("orange") || j.getColor().equals("pumpkin"))) {
                                    j.setValue(j.getValue() + 1);
                                }
                            }
                        }
                    }
                }
                break;
            default:
                break;
        }
    }
}