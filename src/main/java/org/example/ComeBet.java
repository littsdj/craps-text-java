package org.example;

public class ComeBet extends Bet {
    private static final String COME_BET_NAME = "Come Bet";

    public ComeBet(int betAmount) {
        super(0, betAmount, COME_BET_NAME);
    }

    @Override
    public BetResolution resolve(int diceRoll, int point) {
        //decisionValue == 0 means this bet hasn't traveled to a number yet;
        //it uses its own comeout-style rules regardless of the table's point.
        if (decisionValue == 0) {
            switch (diceRoll) {
                case 7:
                case 11:
                    return BetResolution.won(betAmount);
                case 2:
                case 3:
                case 12:
                    isDead = true;
                    return BetResolution.lost();
                case 4:
                case 5:
                case 6:
                case 8:
                case 9:
                case 10:
                    decisionValue = diceRoll;
                    setBetName("Come Bet on " + diceRoll);
                    return BetResolution.noAction();
            }
        } else {
            if (diceRoll == 7) {
                isDead = true;
                return BetResolution.lost();
            }
            if (diceRoll == decisionValue) {
                return BetResolution.won(betAmount);
            }
        }
        return BetResolution.noAction();
    }

    @Override
    public boolean isPullable() {
        return decisionValue == 0;
    }
}
