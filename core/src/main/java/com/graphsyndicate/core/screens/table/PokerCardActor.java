package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.graphsyndicate.core.ui.UiText;
import com.graphsyndicate.core.ui.theme.Styles;

/** All artwork uses regions owned by the shared skin, including the casino card back. */
final class PokerCardActor extends Table {
    private static final Color PAPER = Color.valueOf("F5E7C9");
    private static final Color INK = Color.valueOf("172D32");
    private static final Color RED = Color.valueOf("962B3B");

    // Seven-row pip silhouettes keep suits distinct even with the game's bitmap font.
    private static final int[][] PIPS = {
            {8, 28, 62, 127, 119, 8, 28},
            {54, 127, 127, 62, 28, 8, 0},
            {8, 28, 62, 127, 62, 28, 8},
            {28, 28, 8, 119, 119, 8, 28}
    };

    static boolean hasFace(String value) {
        return value != null && value.matches("(?:[2-9TJQKA]|10)[SHDC]");
    }

    private final TextureRegion shadowPixel;

    @Override public void draw(Batch batch, float parentAlpha) {
        float saved = batch.getPackedColor();
        batch.setColor(.03f, .05f, .05f, .42f * parentAlpha * getColor().a);
        batch.draw(shadowPixel, getX() + 2, getY() - 3, getWidth(), getHeight());
        batch.setPackedColor(saved);
        super.draw(batch, parentAlpha);
    }

    PokerCardActor(String value, Skin skin) {
        this(value, skin, false);
    }

    PokerCardActor(String value, Skin skin, boolean compact) {
        shadowPixel = skin.getRegion(Styles.WHITE);
        if (!hasFace(value)) {
            add(new Image(skin.getRegion(Styles.CARD_BACK))).grow();
            return;
        }
        int suit = "SHDC".indexOf(value.charAt(value.length() - 1));
        Color ink = suit == 1 || suit == 2 ? RED : INK;
        String rank = value.substring(0, value.length() - 1);
        setBackground(skin.newDrawable(Styles.WHITE, PAPER));
        pad(compact ? 2 : 5, compact ? 4 : 8, compact ? 2 : 5, compact ? 4 : 8);
        var corner = UiText.heading(rank.equals("T") ? "10" : rank, skin);
        corner.setColor(ink);
        corner.setFontScale(compact ? 1.5f : 2f);
        add(corner).left().expandX().row();
        TextureRegion pixel = skin.getRegion(Styles.WHITE);
        Actor pip = new Actor() {
            @Override public void draw(Batch batch, float parentAlpha) {
                float tint = batch.getPackedColor();
                batch.setColor(ink.r, ink.g, ink.b, parentAlpha);
                float unit = Math.min(getWidth(), getHeight()) / 7f;
                for (int row = 0; row < 7; row++) {
                    for (int col = 0; col < 7; col++) {
                        if ((PIPS[suit][row] & (1 << col)) != 0) {
                            batch.draw(pixel, getX() + col * unit, getY() + (6 - row) * unit, unit, unit);
                        }
                    }
                }
                batch.setPackedColor(tint);
            }
        };
        add(pip).size(compact ? 18 : 34).expand().center();
    }
}
