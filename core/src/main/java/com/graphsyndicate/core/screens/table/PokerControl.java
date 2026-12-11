package com.graphsyndicate.core.screens.table;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.FocusListener;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.theme.Theme;

/** Keep the casino skin's pressed and disabled styles; identify the focused choice on the felt. */
final class PokerControl extends CasinoButton {
    PokerControl(String label, Variant variant, Skin skin, Runnable action) {
        super(label, variant, skin, action);
        addListener(new FocusListener() {
            @Override public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focused) {
                getLabel().setColor(focused ? Theme.GOLD : com.badlogic.gdx.graphics.Color.WHITE);
            }
        });
        addListener(new InputListener() {
            @Override public void enter(InputEvent event, float x, float y, int pointer, Actor from) {
                if (pointer == -1 && !isDisabled() && getStage() != null) getStage().setKeyboardFocus(PokerControl.this);
            }

            @Override public boolean keyDown(InputEvent event, int key) {
                if (isDisabled()) return false;
                if (key == Input.Keys.TAB || key == Input.Keys.RIGHT || key == Input.Keys.LEFT) {
                    var siblings = getParent().getChildren();
                    int index = siblings.indexOf(PokerControl.this, true);
                    int direction = key == Input.Keys.LEFT ? -1 : 1;
                    for (int i = 1; i <= siblings.size; i++) {
                        Actor candidate = siblings.get(Math.floorMod(index + i * direction, siblings.size));
                        if (candidate instanceof PokerControl choice && !choice.isDisabled()) {
                            getStage().setKeyboardFocus(choice);
                            return true;
                        }
                    }
                }
                if (key != Input.Keys.ENTER) return false;
                action.run();
                return true;
            }
        });
    }
}
