package com.graphsyndicate.domain;

import com.graphsyndicate.domain.games.poker.PokerAction;
import com.graphsyndicate.domain.games.poker.PokerTable;
import com.graphsyndicate.domain.table.*;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class PokerTableTest {
    @Test void foldPaysTenAndKeepsHouseCardsCovered() {
        var table = new PokerTable();
        assertThrows(IllegalArgumentException.class, () -> table.start(15, 42));
        table.start(25, 42);
        assertEquals(RoundOutcome.PENDING, table.view().outcome());
        assertTrue(table.act(PokerAction.FOLD).accepted());
        var view = table.view();
        assertEquals(RoundOutcome.FOLD, view.outcome());
        assertEquals(10, table.payout());
        for (int i = 0; i < 2; i++) {
            assertEquals("HIDDEN", value(view, "house.card." + i));
            assertNotEquals("HIDDEN", value(view, "community.card." + i));
        }
        assertTrue(view.items().stream().noneMatch(item -> item.id().contains(".best.")));
        assertClosed(table, view);
    }

    @Test void showdownPublishesNineCardsAndBothBestCombinations() {
        var table = new PokerTable();
        table.start(25, 42);
        assertTrue(table.act(PokerAction.CONTINUE).accepted());
        var view = table.view();
        assertTrue(Set.of(RoundOutcome.WON, RoundOutcome.DRAW, RoundOutcome.LOST).contains(view.outcome()));
        var cards = view.items().stream().filter(item -> item.kind() == ViewKind.CARD)
                .collect(Collectors.toMap(ViewItem::id, ViewItem::value));
        assertEquals(9, cards.size());
        assertEquals(9, new HashSet<>(cards.values()).size());
        for (String zone : Set.of("house", "player", "community")) {
            for (int i = 0; i < 3; i++) assertTrue(value(view, zone + ".card." + i).matches("(10|[2-9JQKA])[SHDC]"));
        }
        for (String owner : Set.of("player", "house")) {
            assertTrue(Set.of("TRIPS", "PAIR", "HIGH_CARD").contains(value(view, owner + ".best.category")));
            Set<String> selected = new HashSet<>();
            for (int i = 0; i < 3; i++) {
                String id = value(view, owner + ".best." + i);
                assertTrue(cards.containsKey(id));
                assertTrue(id.startsWith(owner + ".card.") || id.startsWith("community.card."));
                assertTrue(selected.add(id));
            }
        }
        assertClosed(table, view);
    }

    private static String value(RoundView view, String id) {
        return view.items().stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow().value();
    }

    private static void assertClosed(PokerTable table, RoundView finalView) {
        assertTrue(finalView.finished());
        assertTrue(finalView.actions().isEmpty());
        int payout = table.payout();
        for (PokerAction action : PokerAction.values()) {
            assertFalse(table.act(action).accepted());
            assertEquals(finalView, table.view());
            assertEquals(payout, table.payout());
        }
    }
}
