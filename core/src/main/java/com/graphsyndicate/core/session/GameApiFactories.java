package com.graphsyndicate.core.session;

import com.graphsyndicate.domain.GameApi;
import com.graphsyndicate.domain.GameSession;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.demo.DemoTableFactory;
import com.graphsyndicate.domain.games.roulette.RouletteTable;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.table.TableFactory;
import com.graphsyndicate.domain.games.poker.PokerTable;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * The only place in {@code core} that knows the concrete {@link GameSession}. Screens receive a
 * {@link GameApi} through {@link SessionController}.
 */
public final class GameApiFactories {

    private GameApiFactories() {
    }

    /**
     * One new session per game, using the temporary demo tables of S1-06. Replace the factory here
     * when the real tables are available.
     */
    public static Supplier<GameApi> demo() {
        return demo(new Graph());
    }

    public static Supplier<GameApi> demo(Graph graph) {
        return withTables(graph, new DemoTableFactory());
    }

    public static TableFactory casinoTables() {
        TableFactory demo = new DemoTableFactory();

        return type -> switch (type) {
            case ROULETTE -> new RouletteTable();
            case POKER -> new PokerTable();
            default -> demo.create(type);
        };
    }

    public static Supplier<GameApi> withTables(Graph graph, TableFactory tables) {
        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(tables, "tables");
        return () -> new GameSession(graph, tables);
    }
}
