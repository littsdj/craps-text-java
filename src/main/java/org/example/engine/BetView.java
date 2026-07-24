package org.example.engine;

public record BetView(String id, BetType type, int number, int amount, String displayName) {
    static BetView of(EngineBet bet) {
        return new BetView(bet.getId(), bet.getType(), bet.getNumber(), bet.getAmount(), bet.displayName());
    }
}
