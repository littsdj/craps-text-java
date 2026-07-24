package org.example;

public class DontPassOdds extends Bet {
    private static final String DONT_PASS_ODDS_NAME = "Don't Pass Odds";

    public DontPassOdds(int point, int betAmount) {
        super(point, betAmount, DONT_PASS_ODDS_NAME);
    }

    @Override
    public BetResolution resolve(int diceRoll, int point) {
        if (diceRoll == 7) {
            return BetResolution.won(oddsPayout());
        }
        if (diceRoll == decisionValue) {
            isDead = true;
            return BetResolution.lost();
        }
        return BetResolution.noAction();
    }

    //lay odds: 1:2 on 4/10, 2:3 on 5/9, 5:6 on 6/8
    private int oddsPayout() {
        switch (decisionValue) {
            case 4:
            case 10:
                return betAmount / 2;
            case 5:
            case 9:
                return (betAmount * 2) / 3;
            case 6:
            case 8:
                return (betAmount * 5) / 6;
            default:
                throw new IllegalStateException("Invalid odds point: " + decisionValue);
        }
    }
}
