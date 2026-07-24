package org.example;

public abstract class Bet {

    //decisionValue is the number that a bet needs to win or lose on.
    //this excludes 7, as all bets either win or lose on 7.
    //for example, a place bet on the 8 has a decisionValue of 8.
    //example, a don't pass bet with a point of 4 has a decisionValue of 4, even though it loses on 4.
    protected int decisionValue;
    protected int betAmount;
    protected boolean isDead = false;
    protected String betName;

    private String decisionString;

    public Bet(int decisionValue, int betAmount, String betName) {
        this.decisionValue = decisionValue;
        this.betAmount = betAmount;
        this.betName = betName;
        this.decisionString = "Your " + this.betName + " of " + this.betAmount + " dollars ";
    }

    public void setBetAmount(int betAmount) {
        this.betAmount = betAmount;
        this.decisionString = "Your " + this.betName + " of " + this.betAmount + " dollars ";
    }

    public abstract BetResolution resolve(int diceRoll, int point);

    public int applyPressDecision(PressChoice choice, int payout, int increaseAmount) {
        switch (choice) {
            case SAME:
                return payout;
            case PULL:
                isDead = true;
                return payout + betAmount;
            case INCREASE:
                setBetAmount(betAmount + increaseAmount);
                return payout - increaseAmount;
            case DOUBLE:
                // Doubling costs exactly one additional unit of the ORIGINAL wager;
                // capture it before setBetAmount mutates the field.
                int originalBetAmount = betAmount;
                setBetAmount(betAmount * 2);
                return payout - originalBetAmount;
        }
        throw new IllegalStateException("Unhandled press choice: " + choice);
    }

    public int getDecisionValue() {
        return decisionValue;
    }

    public int getBetAmount() {
        return betAmount;
    }

    public boolean isPullable() {
        return true;
    }

    public String getDescription() {
        return decisionString;
    }

    public boolean getIsDead() {
        return isDead;
    }

    public String getBetName() {
        return betName;
    }

    public void setBetName(String betName) {
        this.betName = betName;
    }

}
