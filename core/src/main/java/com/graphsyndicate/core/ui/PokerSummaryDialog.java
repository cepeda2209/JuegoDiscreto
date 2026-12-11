package com.graphsyndicate.core.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.core.session.UiStep;

/** A read-only receipt. Closing it returns to the same showdown. */
public final class PokerSummaryDialog extends ViewportDialog {
    public PokerSummaryDialog(RoundView view, int payout, int balance, Skin skin) {
        super("Resumen de la mano", skin);
        pad(48, 24, 16, 24);
        getContentTable().add(new ResultBanner(view.outcome(), skin)).growX().row();
        if (payout != UiStep.UNKNOWN_PAYOUT) {
            getContentTable().add(UiText.accent("Premio bruto: " + payout + " fichas", skin)).pad(8).row();
        }
        getContentTable().add(UiText.body("Saldo: " + balance + " fichas", skin)).pad(8).row();
        var close = new CasinoButton("Volver a las cartas", CasinoButton.Variant.SECONDARY, skin, null);
        button(close, true);
        key(Input.Keys.ESCAPE, true);
        key(Input.Keys.ENTER, true);
    }
}
