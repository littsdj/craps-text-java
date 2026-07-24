package org.example;

public class FieldBet extends Bet {
    private static final String FIELD_BET_NAME = "Field Bet";

    public FieldBet(int betAmount) {
        super(0, betAmount, FIELD_BET_NAME);
    }

    @Override
    public BetResolution resolve(int diceRoll, int point) {
        switch (diceRoll) {
            case 2:
            case 12:
                return BetResolution.won(betAmount * 2);
            case 3:
            case 4:
            case 9:
            case 10:
            case 11:
                return BetResolution.won(betAmount);
            default:
                isDead = true;
                return BetResolution.lost();
        }
    }
}
