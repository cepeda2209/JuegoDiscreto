package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.session.UiStep;
import com.graphsyndicate.domain.RoundPhase;
import com.graphsyndicate.domain.games.poker.PokerTable;
import com.graphsyndicate.domain.games.roulette.RouletteAction;
import com.graphsyndicate.domain.games.roulette.RouletteBet;
import com.graphsyndicate.domain.games.roulette.RouletteBetType;
import com.graphsyndicate.domain.games.roulette.RouletteRules;
import com.graphsyndicate.domain.games.roulette.RouletteTable;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import com.graphsyndicate.domain.table.ActionOption;
import com.graphsyndicate.domain.table.PlayerAction;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TurnResult;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RouletteIntegrationTest {
    private static final long SEED = 42;

    @Test
    void casinoFactoryCreatesRealIndependentRouletteAndMaintainsOtherTables() {
        var tables = GameApiFactories.casinoTables();
        assertInstanceOf(RouletteTable.class, tables.create(TableType.ROULETTE));
        assertNotSame(tables.create(TableType.ROULETTE), tables.create(TableType.ROULETTE));
        var poker = assertInstanceOf(PokerTable.class, tables.create(TableType.POKER));
        var anotherPoker = tables.create(TableType.POKER);
        assertNotSame(poker, anotherPoker);
        poker.start(25, SEED);
        assertThrows(IllegalStateException.class, anotherPoker::view);
        for (TableType type : Set.of(TableType.BLACKJACK, TableType.ORACLE, TableType.SLOT)) {
            var table = tables.create(type);
            table.start(15, SEED);
            var action = table.view().actions().get(0);
            assertTrue(table.act(action.action()).accepted());
            assertEquals(RoundOutcome.DEMO, table.view().outcome());
        }
        var factory = GameApiFactories.withTables(new Graph(), tables);
        var first = new SessionController(factory.get());
        var second = new SessionController(factory.get());
        enterRoulette(first);
        assertEquals(Vertex.START, second.state().currentVertex());
        assertEquals(50, second.state().tokens());
        assertEquals(49, first.roundView().actions().size());
    }

    @Test
    void everyPublishedBetHasItsOwnUnobstructedControl() {
        var session = session(new RecordingRoulette());
        enterRoulette(session);
        Set<Integer> covered = new HashSet<>();
        var actions = session.roundView().actions();
        assertEquals(49, actions.size());
        for (var option : actions) {
            var place = RouletteBets.place(RouletteBets.bet(option));
            assertTrue(place.column() >= 0 && place.column() + place.columns() <= 14);
            assertTrue(place.row() >= 0 && place.row() + place.rows() <= 5);
            for (int row = place.row(); row < place.row() + place.rows(); row++) {
                for (int col = place.column(); col < place.column() + place.columns(); col++) {
                    assertTrue(covered.add(row * 14 + col), option.label());
                }
            }
        }
        assertEquals(66, covered.size());
    }

    @Test
    void selectingAndConfirmingWinningAndLosingBetsUsesExactlyOneDomainAction() {
        checkOutcome(true);
        checkOutcome(false);
    }

    private static void checkOutcome(boolean win) {
        var table = new RecordingRoulette();
        var session = session(table);
        enterRoulette(session);
        var before = session.state();
        assertEquals(35, before.tokens());
        int number = new RouletteRules(SEED).spin();
        var options = session.roundView().actions();
        var selected = options.stream().filter(o -> o.label().equals("Number " + (win ? number : (number + 1) % 37)))
                .findFirst().orElseThrow();
        var bets = new RouletteBets(options);
        assertNull(bets.confirm());
        assertFalse(bets.select(new ActionOption(selected.action(), selected.label())));
        assertTrue(bets.select(options.getLast()));
        assertTrue(bets.select(selected));
        assertEquals(before, session.state());
        assertEquals(0, table.actions);

        var receipt = session.act(bets.confirm());
        assertEquals(UiStep.Kind.ROUND_FINISHED, receipt.kind());
        assertSame(selected.action(), table.lastAction);
        assertEquals(win ? RoundOutcome.WON : RoundOutcome.LOST, receipt.round().outcome());
        assertEquals(number, RouletteRoundRenderer.winningNumber(receipt.round()).orElseThrow());
        assertEquals(table.payout(), receipt.paidOut());
        assertEquals(35 + receipt.paidOut(), session.state().tokens());
        assertEquals(Vertex.ROULETTE, session.state().currentVertex());
        assertTrue(session.state().playedTables().contains(Vertex.ROULETTE));
        assertNull(bets.confirm());
        assertFalse(bets.select(options.getFirst()));
        var after = session.state();
        assertEquals(receipt.round(), session.enterRound().round());
        assertEquals(receipt.paidOut(), session.enterRound().paidOut());
        assertEquals(RoundPhase.FINISHED, session.roundPhase());
        assertEquals(after, session.state());
        assertEquals(1, table.actions);
    }

    @Test
    void rejectionPreservesThePaidRoundAndUnlocksTheSelection() {
        var table = new RecordingRoulette();
        var session = session(table);
        enterRoulette(session);
        var before = session.state();
        var options = session.roundView().actions();
        var bets = new RouletteBets(options);
        var invalid = new ActionOption(new RouletteAction(new RouletteBet(RouletteBetType.NUMBER, "Invalid", Set.of(37))),
                "Invalid");
        assertTrue(bets.select(options.getFirst()));
        assertNotNull(bets.confirm());
        var rejected = session.act(invalid);
        assertEquals(UiStep.Kind.STAY, rejected.kind());
        assertEquals("La ruleta rechazó esta acción.", rejected.message());
        assertEquals(before, session.state());
        assertEquals(RoundPhase.ACTIVE, session.roundPhase());
        assertTrue(RouletteRoundRenderer.winningNumber(rejected.round()).isEmpty());
        bets.rejected();
        assertSame(options.getFirst(), bets.confirm());
    }

    private static SessionController session(RecordingRoulette table) {
        return new SessionController(GameApiFactories.withTables(new Graph(), type -> table).get());
    }

    private static void enterRoulette(SessionController session) {
        assertEquals(UiStep.Kind.OPEN_TABLE, session.move(session.availableMoves().getFirst()).kind());
        assertEquals(UiStep.Kind.SHOW_ROUND, session.enterRound().kind());
        assertEquals(35, session.state().tokens());
        assertEquals(UiStep.Kind.SHOW_ROUND, session.enterRound().kind());
    }

    private static final class RecordingRoulette extends RouletteTable {
        private int actions;
        private PlayerAction lastAction;

        @Override public void start(int stake, long seed) {
            super.start(stake, SEED);
        }

        @Override public TurnResult act(PlayerAction action) {
            actions++;
            lastAction = action;
            return super.act(action);
        }
    }
}
