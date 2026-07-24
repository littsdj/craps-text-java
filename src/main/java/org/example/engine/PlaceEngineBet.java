package org.example.engine;

public class PlaceEngineBet extends EngineBet {

    public PlaceEngineBet(int number, int amount) {
        super(BetType.PLACE, number, amount);
    }

    @Override
    public BetResolution resolve(int diceRoll, int pointBeforeRoll) {
        // Place bets are off (don't resolve) during the come-out.
        if (pointBeforeRoll == 0) {
            return new BetResolution(0, false, null);
        }
        if (diceRoll == 7) {
            dead = true;
            return new BetResolution(0, true, "Seven-out. Place bet on " + number + " lost");
        }
        if (diceRoll == number) {
            // True place odds are 9:5 (4/10), 7:5 (5/9) and 7:6 (6/8). Integer division truncates
            // for amounts that aren't clean multiples (e.g. a $10 place-6 pays 11, not 11.67),
            // which slightly shifts the house edge. Acceptable for this demo; model money in cents
            // or BigDecimal if exact odds ever matter.
            int payout = switch (number) {
                case 4, 10 -> (amount * 9) / 5;
                case 5, 9 -> (amount * 7) / 5;
                case 6, 8 -> (amount * 7) / 6;
                default -> 0;
            };
            return new BetResolution(payout, false, "Place bet on " + number + " won " + payout);
        }
        return new BetResolution(0, false, null);
    }

    @Override
    public boolean isPullable(int currentPoint) {
        return true;
    }
}
