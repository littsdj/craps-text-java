package org.example.engine;

public class PassLineEngineBet extends EngineBet {

    public PassLineEngineBet(int amount) {
        super(BetType.PASS_LINE, 0, amount);
    }

    @Override
    public BetResolution resolve(int diceRoll, int pointBeforeRoll) {
        if (pointBeforeRoll == 0) {
            switch (diceRoll) {
                case 2, 3, 12 -> {
                    dead = true;
                    return new BetResolution(0, true, "Pass Line lost on the come-out (" + diceRoll + ")");
                }
                case 7, 11 -> {
                    dead = true;
                    return new BetResolution(amount * 2, true, "Pass Line won " + amount + " on the come-out (" + diceRoll + ")");
                }
                default -> {
                    return new BetResolution(0, false, "Point established at " + diceRoll);
                }
            }
        }
        if (diceRoll == 7) {
            dead = true;
            return new BetResolution(0, true, "Seven-out. Pass Line lost");
        }
        if (diceRoll == pointBeforeRoll) {
            dead = true;
            return new BetResolution(amount * 2, true, "Pass Line won " + amount + " - point made (" + diceRoll + ")");
        }
        return new BetResolution(0, false, null);
    }

    @Override
    public boolean isPullable(int currentPoint) {
        // Once the point is established the line bet is working and can't be taken down.
        return currentPoint == 0;
    }
}
