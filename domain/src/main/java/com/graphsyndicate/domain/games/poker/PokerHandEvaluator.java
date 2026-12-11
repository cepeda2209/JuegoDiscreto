
package com.graphsyndicate.domain.games.poker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public final class PokerHandEvaluator {

    //Utility class, we dont need to create objects
    private PokerHandEvaluator() {
    }

    //Evaluate the value of exactly three cards
    public static PokerHandValue evaluateThree(List<PokerCard> cards) {
        validateCards(cards, 3);

        Rank r1 = cards.get(0).rank();
        Rank r2 = cards.get(1).rank();
        Rank r3 = cards.get(2).rank();

        //All three cards have the same rank
        if (r1 == r2 && r2 == r3) {
            return new PokerHandValue(
                    PokerHandCategory.TRIPS,
                    List.of(r1.getValue())
            );
        }

        //Find the pair and its remaining card (kicker)
        if (r1 == r2) {
            return new PokerHandValue(
                    PokerHandCategory.PAIR,
                    List.of(r1.getValue(), r3.getValue())
            );
        }

        if (r1 == r3) {
            return new PokerHandValue(
                    PokerHandCategory.PAIR,
                    List.of(r1.getValue(), r2.getValue())
            );
        }

        if (r2 == r3) {
            return new PokerHandValue(
                    PokerHandCategory.PAIR,
                    List.of(r2.getValue(), r1.getValue())
            );
        }

        //No repeated ranks: sort them from highest to lowest
        List<Integer> values = new ArrayList<>(List.of(
                r1.getValue(),
                r2.getValue(),
                r3.getValue()
        ));

        values.sort(Comparator.reverseOrder());

        return new PokerHandValue(
                PokerHandCategory.HIGH_CARD,
                values
        );
    }

    //Find the strongest three-card hand among six cards
    public static PokerBestHand bestOfSix(List<PokerCard> cards) {
        validateCards(cards, 6);

        PokerHandValue bestValue = null;
        List<PokerCard> bestCards = null;

        //Generate combinations with i < j < k
        for (int i = 0; i < cards.size() - 2; i++) {
            for (int j = i + 1; j < cards.size() - 1; j++) {
                for (int k = j + 1; k < cards.size(); k++) {

                    List<PokerCard> combination = List.of(
                            cards.get(i),
                            cards.get(j),
                            cards.get(k)
                    );

                    PokerHandValue current = evaluateThree(combination);

                    //Keep both the value and the cards that produced it
                    if (bestValue == null
                            || current.compareTo(bestValue) > 0) {
                        bestValue = current;
                        bestCards = combination;
                    }
                }
            }
        }

        return new PokerBestHand(bestValue, bestCards);
    }

    //Check the amount of cards and prevent invalid inputs
    private static void validateCards(
            List<PokerCard> cards,
            int expectedSize
    ) {
        Objects.requireNonNull(cards, "cards");

        if (cards.size() != expectedSize) {
            throw new IllegalArgumentException(
                    "Expected " + expectedSize + " cards"
            );
        }

        for (PokerCard card : cards) {
            Objects.requireNonNull(card, "card");
        }

        if (new HashSet<>(cards).size() != cards.size()) {
            throw new IllegalArgumentException(
                    "Repeated cards are not allowed"
            );
        }
    }
}
