
package com.graphsyndicate.domain.games.poker;

import com.graphsyndicate.domain.table.*;

import java.util.ArrayList;
import java.util.List;

public final class PokerTable implements InspectableTable {

    private static final int STAKE = 25;
    private static final int WIN_PAYOUT = 50;
    private static final int TIE_PAYOUT = 25;
    private static final int LOSS_PAYOUT = 0;
    private static final int FOLD_PAYOUT = 10;

    private PokerDeck deck;

    private final List<PokerCard> playerCards = new ArrayList<>();
    private final List<PokerCard> houseCards = new ArrayList<>();
    private final List<PokerCard> communityCards = new ArrayList<>();

    private boolean started;
    private boolean finished;
    private int finalPayout;

    private RoundOutcome outcome = RoundOutcome.PENDING;
    private PokerBestHand playerBest;
    private PokerBestHand houseBest;

    @Override
    public TableType type() {
        return TableType.POKER;
    }

    @Override
    public void start(int stake, long seed) {

        if (started) {
            throw new IllegalStateException(
                    "The round has already started"
            );
        }

        if (stake != STAKE) {
            throw new IllegalArgumentException(
                    "Invalid poker stake"
            );
        }

        //GameSession provides the seed
        deck = new PokerDeck(seed);

        playerCards.clear();
        houseCards.clear();
        communityCards.clear();

        //Initial deal: two private cards for each side
        //and two shared community cards
        for (int i = 0; i < 2; i++) {
            playerCards.add(deck.draw());
            houseCards.add(deck.draw());
            communityCards.add(deck.draw());
        }

        outcome = RoundOutcome.PENDING;
        finalPayout = 0;
        playerBest = null;
        houseBest = null;
        finished = false;
        started = true;
    }

    @Override
    public boolean isFinished() {
        return finished;
    }

    @Override
    public int payout() {
        if (!finished) {
            throw new IllegalStateException(
                    "The round has not finished"
            );
        }

        //This is a gross payout, not a balance change
        return finalPayout;
    }

    @Override
    public TurnResult act(PlayerAction action) {

        if (!started) {
            return new TurnResult(
                    false, false, "The round has not started"
            );
        }

        if (finished) {
            return new TurnResult(
                    false, true, "The round has already finished"
            );
        }

        if (!(action instanceof PokerAction pokerAction)) {
            return new TurnResult(
                    false, false, "Invalid poker action"
            );
        }

        if (pokerAction == PokerAction.FOLD) {
            //Folding ends the round without revealing house cards
            outcome = RoundOutcome.FOLD;
            finalPayout = FOLD_PAYOUT;
            finished = true;

            return new TurnResult(
                    true, true, "You folded"
            );
        }

        //CONTINUE: complete the three groups
        playerCards.add(deck.draw());
        houseCards.add(deck.draw());
        communityCards.add(deck.draw());

        //Each participant has three private cards
        //plus the same three community cards
        playerBest = PokerHandEvaluator.bestOfSix(
                availableCards(playerCards)
        );

        houseBest = PokerHandEvaluator.bestOfSix(
                availableCards(houseCards)
        );

        int comparison = playerBest.value().compareTo(
                houseBest.value()
        );

        if (comparison > 0) {
            outcome = RoundOutcome.WON;
            finalPayout = WIN_PAYOUT;
        } else if (comparison < 0) {
            outcome = RoundOutcome.LOST;
            finalPayout = LOSS_PAYOUT;
        } else {
            outcome = RoundOutcome.DRAW;
            finalPayout = TIE_PAYOUT;
        }

        finished = true;

        String message = switch (outcome) {
            case WON -> "You won!";
            case LOST -> "You lost!";
            case DRAW -> "It's a tie!";
            default -> throw new IllegalStateException(
                    "Unexpected poker outcome"
            );
        };

        return new TurnResult(true, true, message);
    }

    //Combine private and community cards without changing either list
    private List<PokerCard> availableCards(
            List<PokerCard> privateCards
    ) {
        List<PokerCard> available = new ArrayList<>(6);
        available.addAll(privateCards);
        available.addAll(communityCards);
        return available;
    }

    @Override
    public RoundView view() {

        if (!started) {
            throw new IllegalStateException(
                    "The round has not started"
            );
        }

        List<ViewItem> items = new ArrayList<>();

        //Player cards are always visible
        addCards(items, "player", playerCards, true);

        //House cards are revealed only after CONTINUE
        boolean revealHouse = finished
                && outcome != RoundOutcome.FOLD;

        addCards(items, "house", houseCards, revealHouse);

        //Community cards are shared and visible
        addCards(items, "community", communityCards, true);

        if (finished) {
            items.add(new ViewItem(
                    "payout",
                    "Gross reward",
                    Integer.toString(finalPayout),
                    ViewKind.NUMBER
            ));
        }

        //Publish the winning card positions only after a showdown
        if (playerBest != null && houseBest != null) {
            addBestHand(items, "player", playerBest);
            addBestHand(items, "house", houseBest);
        }

        List<ActionOption> actions = finished
                ? List.of()
                : List.of(
                new ActionOption(
                        PokerAction.CONTINUE, "Continue"
                ),
                new ActionOption(
                        PokerAction.FOLD, "Fold"
                )
        );

        String message = switch (outcome) {
            case PENDING -> "Continue or fold";
            case WON -> "You won!";
            case LOST -> "You lost!";
            case DRAW -> "It's a tie!";
            case FOLD -> "You folded";
            default -> throw new IllegalStateException(
                    "Unexpected poker outcome"
            );
        };

        return new RoundView(
                type(),
                "Poker",
                message,
                finished,
                outcome,
                items,
                actions
        );
    }

    //Publish the cards using stable IDs for the frontend
    private static void addCards(
            List<ViewItem> items,
            String owner,
            List<PokerCard> cards,
            boolean visible
    ) {
        for (int i = 0; i < cards.size(); i++) {
            items.add(new ViewItem(
                    owner + ".card." + i,
                    owner + " card " + (i + 1),
                    visible ? cardCode(cards.get(i)) : "HIDDEN",
                    ViewKind.CARD
            ));
        }
    }

    //Publish exactly which positions form the best hand
    private void addBestHand(
            List<ViewItem> items,
            String owner,
            PokerBestHand best
    ) {
        items.add(new ViewItem(
                owner + ".best.category",
                "Best hand",
                best.value().category().name(),
                ViewKind.TEXT
        ));

        //Position IDs identify the exact cards to highlight
        for (int i = 0; i < best.cards().size(); i++) {
            PokerCard card = best.cards().get(i);

            String cardId = findCardId(
                    owner, card
            );

            items.add(new ViewItem(
                    owner + ".best." + i,
                    "Best card " + (i + 1),
                    cardId,
                    ViewKind.TEXT
            ));
        }
    }

    //Find whether a selected card is private or community
    private String findCardId(String owner, PokerCard card) {
        List<PokerCard> privateCards = owner.equals("player")
                ? playerCards : houseCards;

        int privateIndex = privateCards.indexOf(card);

        if (privateIndex >= 0) {
            return owner + ".card." + privateIndex;
        }

        int communityIndex = communityCards.indexOf(card);

        if (communityIndex >= 0) {
            return "community.card." + communityIndex;
        }

        throw new IllegalStateException(
                "Best hand contains an unknown card"
        );
    }

    //Convert a card to the code used by the poker frontend
    //Examples: AS, KH, 10D, 7C
    private static String cardCode(PokerCard card) {
        int value = card.rank().getValue();

        String rank = switch (value) {
            case 11 -> "J";
            case 12 -> "Q";
            case 13 -> "K";
            case 14 -> "A";
            default -> Integer.toString(value);
        };

        String suit = switch (card.suit()) {
            case SPADES -> "S";
            case HEARTS -> "H";
            case DIAMONDS -> "D";
            case CLUBS -> "C";
        };

        return rank + suit;
    }
}
