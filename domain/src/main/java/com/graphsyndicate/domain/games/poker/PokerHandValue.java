
package com.graphsyndicate.domain.games.poker;

import java.util.List;
import java.util.Objects;

//Stores the category and the values needed to compare poker hands
public record PokerHandValue(
        PokerHandCategory category,
        List<Integer> tieBreakers
) implements Comparable<PokerHandValue> {

    public PokerHandValue {
        //We cant create a hand without a category or tie breakers
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(tieBreakers, "tieBreakers");

        //Make a copy so the values cant be modified after creating the hand
        tieBreakers = List.copyOf(tieBreakers);

        //Each category needs a different amount of values to compare
        int expectedSize = switch (category) {
            case TRIPS -> 1;       //Only the rank of the three equal cards
            case PAIR -> 2;        //Rank of the pair and the remaining card
            case HIGH_CARD -> 3;   //All three ranks, from highest to lowest
        };

        //Check that the amount of values matches the category
        if (tieBreakers.size() != expectedSize) {
            throw new IllegalArgumentException(
                    "Invalid number of tie breakers for " + category
            );
        }

        //Card ranks go from 2 to 14 (Ace = 14)
        for (Integer value : tieBreakers) {
            if (value < 2 || value > 14) {
                throw new IllegalArgumentException(
                        "Rank must be between 2 and 14"
                );
            }
        }

        //The remaining card cant have the same rank as the pair
        if (category == PokerHandCategory.PAIR
                && tieBreakers.get(0).equals(tieBreakers.get(1))) {
            throw new IllegalArgumentException(
                    "Pair and kicker cannot have the same rank"
            );
        }

        //High card values must be different and ordered from highest to lowest
        if (category == PokerHandCategory.HIGH_CARD
                && !(tieBreakers.get(0) > tieBreakers.get(1)
                && tieBreakers.get(1) > tieBreakers.get(2))) {
            throw new IllegalArgumentException(
                    "High-card ranks must be distinct and descending"
            );
        }
    }

    @Override
    public int compareTo(PokerHandValue other) {
        Objects.requireNonNull(other, "other");

        //First compare the category (TRIPS > PAIR > HIGH_CARD)
        int categoryComparison = Integer.compare(
                category.getStrength(),
                other.category.getStrength()
        );

        //If the categories are different, we already know which hand wins
        if (categoryComparison != 0) {
            return categoryComparison;
        }

        //If both hands have the same category, compare their values in order
        for (int i = 0; i < tieBreakers.size(); i++) {
            int comparison = Integer.compare(
                    tieBreakers.get(i),
                    other.tieBreakers.get(i)
            );

            //The first different value determines which hand wins
            if (comparison != 0) {
                return comparison;
            }
        }

        //All values are equal, so both hands have the same strength
        return 0;
    }
}
