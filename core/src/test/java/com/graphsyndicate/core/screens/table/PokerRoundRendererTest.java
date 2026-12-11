package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.table.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PokerRoundRendererTest {
    @Test void captionUsesThePublishedPairAndKicker() {
        var view = new RoundView(TableType.POKER, "", "", true, RoundOutcome.WON, List.of(
                new ViewItem("player.best.0", "", "player.card.0", ViewKind.TEXT),
                new ViewItem("player.best.1", "", "community.card.0", ViewKind.TEXT),
                new ViewItem("player.best.2", "", "community.card.1", ViewKind.TEXT),
                new ViewItem("player.card.0", "", "AS", ViewKind.CARD),
                new ViewItem("community.card.0", "", "AH", ViewKind.CARD),
                new ViewItem("community.card.1", "", "10D", ViewKind.CARD)), List.of());
        assertEquals("Pareja de ases · desempate: 10", PokerHandCaption.describe(view, true, "PAIR"));
    }

    @Test void explanationFollowsTheOfficialWinnerOrDraw() {
        var categories = List.of(new ViewItem("player.best.category", "", "PAIR", ViewKind.TEXT),
                new ViewItem("house.best.category", "", "TRIPS", ViewKind.TEXT));
        var loss = new RoundView(TableType.POKER, "", "", true, RoundOutcome.LOST, categories, List.of());
        assertEquals("Trío supera a pareja.", PokerHandCaption.reason(loss));
        var win = new RoundView(TableType.POKER, "", "", true, RoundOutcome.WON,
                List.of(new ViewItem("player.best.category", "", "TRIPS", ViewKind.TEXT),
                        new ViewItem("house.best.category", "", "PAIR", ViewKind.TEXT)), List.of());
        assertEquals(PokerHandCaption.reason(loss), PokerHandCaption.reason(win));
        var draw = new RoundView(TableType.POKER, "", "", true, RoundOutcome.DRAW, List.of(), List.of());
        assertEquals("Misma categoría y mismos rangos.", PokerHandCaption.reason(draw));
    }

    @Test void recognizesEveryFaceAndKeepsUnknownValuesCovered() {
        for (String rank : List.of("2","3","4","5","6","7","8","9","10","J","Q","K","A")) {
            for (char suit : "SHDC".toCharArray()) assertTrue(PokerCardActor.hasFace(rank + suit));
        }
        assertFalse(PokerCardActor.hasFace("HIDDEN"));
        assertFalse(PokerCardActor.hasFace("secret"));
        assertFalse(PokerCardActor.hasFace(null));
    }

    @Test void foldOnlyPublishesTheCardsInTheFinalSnapshot() {
        RoundView fold = new RoundView(TableType.POKER, "Póker", "", true, RoundOutcome.FOLD,
                List.of(new ViewItem("player.card.0", "", "AS", ViewKind.CARD),
                        new ViewItem("house.card.0", "", "HIDDEN", ViewKind.CARD)), List.of());
        assertEquals("AS", PokerRoundRenderer.card(fold, "player", 0));
        assertFalse(PokerCardActor.hasFace(PokerRoundRenderer.card(fold, "house", 0)));
        assertNull(PokerRoundRenderer.card(fold, "community", 2));
    }

    @Test void oneDecisionPerDealOrExplicitRejection() {
        var gate = new PokerRoundRenderer.Gate();
        assertFalse(gate.claim());
        gate.open();
        assertTrue(gate.claim());
        assertFalse(gate.claim());
        gate.open();
        assertTrue(gate.claim());
        assertFalse(gate.claim());
    }
}
