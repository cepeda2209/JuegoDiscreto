package com.graphsyndicate.domain;

import com.graphsyndicate.domain.map.Vertex;

/** A voluntary graph route with the current cost and session validation result. */
public record MoveOption(
        Vertex destination,
        int cost,
        boolean enabled,
        MoveStatus reason
) {
}
