package com.graphsyndicate.core.screens.table;

import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.ViewItem;
import com.graphsyndicate.domain.table.ViewKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Formats only the three positions selected by the table. Never selects a hand or a winner. */
final class PokerHandCaption {
    private static final String RANKS = "23456789TJQKA";
    private static final List<String> NAMES = List.of("doses", "treses", "cuatros", "cincos",
            "seises", "sietes", "ochos", "nueves", "dieces", "jotas", "damas", "reyes", "ases");

    static List<String> faces(RoundView view, boolean player) {
        String owner = player ? "player" : "house";
        var faces = new ArrayList<String>();
        for (int index = 0; index < 3; index++) {
            String marker = owner + ".best." + index;
            String id = view.items().stream().filter(item -> marker.equals(item.id()))
                    .map(ViewItem::value).findFirst().orElse("");
            view.items().stream().filter(item -> item.kind() == ViewKind.CARD && id.equals(item.id()))
                    .map(ViewItem::value).filter(PokerCardActor::hasFace).findFirst()
                    .ifPresent(faces::add);
        }
        return List.copyOf(faces);
    }

    static String category(RoundView view, boolean player) {
        String key = (player ? "player" : "house") + ".best.category";
        return view.items().stream().filter(item -> key.equals(item.id()))
                .map(ViewItem::value).findFirst().orElse("");
    }

    private static List<String> ranks(RoundView view, boolean player) {
        var ranks = new ArrayList<String>();
        for (String face : faces(view, player)) ranks.add(face.substring(0, face.length() - 1).replace("10", "T"));
        ranks.sort(Comparator.comparingInt((String rank) -> RANKS.indexOf(rank)).reversed());
        return ranks;
    }

    static String describe(RoundView view, boolean player, String category) {
        var ranks = ranks(view, player);
        if (ranks.size() != 3) return category;
        String middle = ranks.get(1);
        String name = NAMES.get(RANKS.indexOf(middle));
        return switch (category) {
            case "TRIPS" -> "Trío de " + name;
            case "PAIR" -> "Pareja de " + name + " · desempate: "
                    + display(ranks.get(0).equals(middle) ? ranks.get(2) : ranks.get(0));
            case "HIGH_CARD" -> "Carta alta · " + display(String.join(" · ", ranks));
            default -> category;
        };
    }

    // Explain the declared outcome using only the selected triplets, never the rest of the deal.
    static String reason(RoundView view) {
        if (view.outcome() == com.graphsyndicate.domain.table.RoundOutcome.DRAW)
            return "Misma categoría y mismos rangos.";
        boolean winner = view.outcome() == com.graphsyndicate.domain.table.RoundOutcome.WON;
        String category = category(view, winner);
        String other = category(view, !winner);
        if (category.isEmpty() || other.isEmpty()) return view.message();
        if (!category.equals(other)) return shortName(category) + " supera a " + shortName(other).toLowerCase(java.util.Locale.ROOT) + ".";
        var win = ranks(view, winner);
        var lose = ranks(view, !winner);
        if (win.size() != 3 || lose.size() != 3) return view.message();
        if ("PAIR".equals(category) || "TRIPS".equals(category)) {
            if (!win.get(1).equals(lose.get(1))) return shortName(category) + " de "
                    + NAMES.get(RANKS.indexOf(win.get(1))) + " sobre " + NAMES.get(RANKS.indexOf(lose.get(1))) + ".";
        }
        for (int i = 0; i < 3; i++) {
            if (!win.get(i).equals(lose.get(i))) return "Desempate: " + display(win.get(i)) + " supera a " + display(lose.get(i)) + ".";
        }
        return view.message();
    }

    private static String shortName(String category) {
        return switch (category) {
            case "PAIR" -> "Pareja";
            case "TRIPS" -> "Trío";
            case "HIGH_CARD" -> "Carta alta";
            default -> category;
        };
    }

    private static String display(String ranks) {
        return ranks.replace("T", "10");
    }
}
