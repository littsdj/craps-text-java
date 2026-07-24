package org.example;

public class DontPassLine extends Bet {
    private static final String DONT_PASS_LINE_NAME = "Don't Pass Bet";
    public DontPassLine(int betAmount) {
        super(0, betAmount, DONT_PASS_LINE_NAME);
    }

    @Override
    public BetResolution resolve(int diceRoll, int point) {
        if (point == 0) {
            switch (diceRoll) {
                case 7:
                case 11:
                    isDead = true;
                    return BetResolution.lost();
                case 2:
                case 3:
                    return BetResolution.won(betAmount);
                case 12:
                    return BetResolution.noAction(); // bar the 12: push, bet stays up
                case 4:
                case 5:
                case 6:
                case 8:
                case 9:
                case 10:
                    decisionValue = diceRoll;
                    return BetResolution.noAction();
            }
        }
        if (point != 0) {
            if (diceRoll == 7) {
                return BetResolution.won(betAmount);
            }
            if (diceRoll == point) {
                isDead = true;
                return BetResolution.lost();
            }
        }
        return BetResolution.noAction();
    }
}
