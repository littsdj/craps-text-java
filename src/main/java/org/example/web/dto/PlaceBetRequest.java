package org.example.web.dto;

import org.example.engine.BetType;

public record PlaceBetRequest(BetType type, Integer number, int amount) {
}
