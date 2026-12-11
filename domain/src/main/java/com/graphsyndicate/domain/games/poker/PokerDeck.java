package com.graphsyndicate.domain.games.poker;
import java.util.Random;
import java.util.ArrayList;

public class PokerDeck {
    //final for not modifying it ( it doesnt mean we cant quit elements from the list, just we cant reasign the reference\
    private final ArrayList<PokerCard> deckCards ;
    private static final int DECK_SIZE = 52;
    private final Random random;

    public PokerDeck(long seed) {
        this.deckCards = new ArrayList<>(DECK_SIZE);
        this.random = new Random(seed);
        //Fill the arrangement with the enums values
        for(Suit suit: Suit.values()){
            for(Rank rank: Rank.values()){
                deckCards.add(new PokerCard(rank, suit));
            }
        }
    }

    public int remaining() {
        return deckCards.size();
    }
    public PokerCard draw(){
        if(deckCards.isEmpty()){
            throw new IllegalStateException("The deck is Empty");
            //We cant work with an empty deck
        }
        int index = random.nextInt(deckCards.size());
        return deckCards.remove(index); //we return the card we just have deleted
    }

}
