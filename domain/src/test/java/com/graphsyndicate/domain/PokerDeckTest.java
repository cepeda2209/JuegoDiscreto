
package com.graphsyndicate.domain.games.poker;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PokerDeckTest {

    private static final long SEED = 12345L;

    @Test
    void newDeckContains52Cards() {
        PokerDeck deck = new PokerDeck(SEED);

        assertEquals(52, deck.remaining());
    }

    @Test
    void drawingOneCardReducesDeckSize() {
        PokerDeck deck = new PokerDeck(SEED);

        PokerCard card = deck.draw();

        assertNotNull(card);
        assertEquals(51, deck.remaining());
    }

    @Test
    void drawingNineCardsLeaves43Cards() {
        PokerDeck deck = new PokerDeck(SEED);

        for (int i = 0; i < 9; i++) {
            deck.draw();
        }

        assertEquals(43, deck.remaining());
    }

    @Test
    void drawingAllCardsNeverProducesDuplicates() {
        PokerDeck deck = new PokerDeck(SEED);
        Set<PokerCard> dealtCards = new HashSet<>();

        for (int i = 0; i < 52; i++) {
            PokerCard card = deck.draw();

            assertTrue(
                    dealtCards.add(card),
                    "Duplicate card detected: " + card
            );
        }

        assertEquals(52, dealtCards.size());
        assertEquals(0, deck.remaining());
    }

    @Test
    void sameSeedProducesSameCardSequence() {
        PokerDeck firstDeck = new PokerDeck(SEED);
        PokerDeck secondDeck = new PokerDeck(SEED);

        List<PokerCard> firstSequence = new ArrayList<>();
        List<PokerCard> secondSequence = new ArrayList<>();

        for (int i = 0; i < 52; i++) {
            firstSequence.add(firstDeck.draw());
            secondSequence.add(secondDeck.draw());
        }

        assertEquals(firstSequence, secondSequence);
    }

    @Test
    void drawingFromEmptyDeckThrowsException() {
        PokerDeck deck = new PokerDeck(SEED);

        for (int i = 0; i < 52; i++) {
            deck.draw();
        }

        assertEquals(0, deck.remaining());

        assertThrows(
                IllegalStateException.class,
                deck::draw
        );

        assertEquals(0, deck.remaining());
    }
}
