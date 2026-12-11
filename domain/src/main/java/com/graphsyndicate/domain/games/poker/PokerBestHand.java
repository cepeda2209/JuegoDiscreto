package com.graphsyndicate.domain.games.poker;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record PokerBestHand(
        PokerHandValue value,
        List<PokerCard> cards
) {

    public PokerBestHand {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(cards, "cards");

        cards = List.copyOf(cards);

        if (cards.size() != 3) {
            throw new IllegalArgumentException(
                    "A best hand must contain exactly three cards"
            );
        }

        if (new HashSet<>(cards).size() != 3) {
            throw new IllegalArgumentException(
                    "Repeated cards are not allowed"
            );
        }

        //Make sure the cards really match the evaluated value
        if (!PokerHandEvaluator.evaluateThree(cards).equals(value)) {
            throw new IllegalArgumentException(
                    "Cards do not match the hand value"
            );
        }
    }
}