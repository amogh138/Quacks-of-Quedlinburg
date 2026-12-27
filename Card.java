
import java.awt.image.BufferedImage;

public class Card {
    public int cardNum;
    public BufferedImage cardImage;
    public boolean isPink;
    public boolean isFortuneCard;

    public Card(int num, BufferedImage image, boolean isPink) {
        this.cardNum = num;
        this.cardImage = image;
        this.isPink = isPink;
        this.isFortuneCard = isPink;
    }

    public void getEffect(Game game) {
        if (game == null || !isFortuneCard) {
            return;
        }

        game.applyFortuneCardEffect(cardNum);
    }

    public int getCardNum() {
        return cardNum;
    }

    public BufferedImage getImage() {
        return cardImage;
    }

    public boolean isPink() {
        return isPink;
    }

    public boolean isFortuneCard() {
        return isFortuneCard;
    }
    //newest commit is Quacks finished
}
