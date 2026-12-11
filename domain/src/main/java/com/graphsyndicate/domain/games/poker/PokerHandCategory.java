
package com.graphsyndicate.domain.games.poker;

public enum PokerHandCategory {
    HIGH_CARD(0),
    PAIR(1),
    TRIPS(2);

    private final int strength;

    PokerHandCategory(int strength) {
        this.strength = strength;
    }

    public int getStrength() {
        return strength;
    }
}
