package org.example;

public class PassLineOdds extends Bet {
    private static final String PASS_LINE_ODDS_NAME = "Pass Line Odds";

    public PassLineOdds(int point, int betAmount) {
        super(point, betAmount, PASS_LINE_ODDS_NAME);
    }

    @Override
    public BetResolution resolve(int diceRoll, int point) {
        if (diceRoll == decisionValue) {
            return BetResolution.won(oddsPayout());
        }
        if (diceRoll == 7) {
            isDead = true;
            return BetResolution.lost();
        }
        return BetResolution.noAction();
    }

    //true odds: 2:1 on 4/10, 3:2 on 5/9, 6:5 on 6/8
    private int oddsPayout() {
        switch (decisionValue) {
            case 4:
            case 10:
                return betAmount * 2;
            case 5:
            case 9:
                return (betAmount * 3) / 2;
            case 6:
            case 8:
                return (betAmount * 6) / 5;
            default:
                throw new IllegalStateException("Invalid odds point: " + decisionValue);
        }
    }
}
