package org.example.engine;

import java.util.UUID;

/**
 * Non-interactive bet base class. Unlike the original CLI Bet hierarchy, resolve()
 * never blocks on input - it just returns the outcome so it can run behind a REST
 * call or inside a tight simulation loop.
 */
public abstract class EngineBet {
    protected final String id = UUID.randomUUID().toString();
    protected final BetType type;
    protected final int number;
    protected int amount;
    protected boolean dead = false;

    protected EngineBet(BetType type, int number, int amount) {
        this.type = type;
        this.number = number;
        this.amount = amount;
    }

    public abstract BetResolution resolve(int diceRoll, int pointBeforeRoll);

    /** Whether this bet can be taken down (pulled) given the table's current point. */
    public abstract boolean isPullable(int currentPoint);

    public void increaseAmount(int extra) {
        this.amount += extra;
    }

    public String getId() {
        return id;
    }

    public BetType getType() {
        return type;
    }

    public int getNumber() {
        return number;
    }

    public int getAmount() {
        return amount;
    }

    public boolean isDead() {
        return dead;
    }

    public String displayName() {
        return type == BetType.PASS_LINE ? "Pass Line Bet" : "Place Bet on " + number;
    }
}
