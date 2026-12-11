package com.graphsyndicate.domain.games.poker;

import java.util.Objects;

public record PokerCard(
        Rank rank,
        Suit suit
) {
    public PokerCard {
        Objects.requireNonNull(rank, "Rank cannot be null");
        Objects.requireNonNull(suit, "Suit cannot be null");
    }
}
