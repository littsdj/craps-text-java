package org.example;

public class DontComeBet extends Bet {
    private static final String DONT_COME_BET_NAME = "Don't Come Bet";

    public DontComeBet(int betAmount) {
        super(0, betAmount, DONT_COME_BET_NAME);
    }

    @Override
    public BetResolution resolve(int diceRoll, int point) {
        //decisionValue == 0 means this bet hasn't traveled to a number yet;
        //it uses its own comeout-style rules regardless of the table's point.
        if (decisionValue == 0) {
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
                    setBetName("Don't Come Bet on " + diceRoll);
                    return BetResolution.noAction();
            }
        } else {
            if (diceRoll == 7) {
                return BetResolution.won(betAmount);
            }
            if (diceRoll == decisionValue) {
                isDead = true;
                return BetResolution.lost();
            }
        }
        return BetResolution.noAction();
    }
}
