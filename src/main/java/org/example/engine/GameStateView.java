package org.example.engine;

import java.util.List;

public record GameStateView(String id, int bankroll, int point, List<BetView> bets, List<String> history) {
}
