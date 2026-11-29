package com.graphsyndicate.core;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class GraphSyndicateGame extends ApplicationAdapter {

    // Virtual world size: the viewport scales it to any window size
    private static final float WORLD_WIDTH = 960f;
    private static final float WORLD_HEIGHT = 540f;

    // Casino green table background (RGBA, each channel in [0, 1])
    private static final float BACKGROUND_RED = 0.2f;
    private static final float BACKGROUND_GREEN = 0.6f;
    private static final float BACKGROUND_BLUE = 0.2f;
    private static final float BACKGROUND_ALPHA = 1f;

    private Stage stage;
    private Texture cardTexture;


    @Override
    public void create() {
        stage = new Stage(new FitViewport(WORLD_WIDTH, WORLD_HEIGHT));
        cardTexture = new Texture("characters/osoDormilon/osoDormilon.png");
        CardActor card = new CardActor(cardTexture, 852f / 4f, 1246f / 4f);
        card.setPosition((WORLD_WIDTH - card.getWidth()) / 2f,
                (WORLD_HEIGHT - card.getHeight()) / 2f);
        stage.addActor(card);
    }

    @Override
    public void resize(int width, int height) {
        // Keeps the world proportions when the window changes size
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void render() {
        ScreenUtils.clear(BACKGROUND_RED, BACKGROUND_GREEN, BACKGROUND_BLUE, BACKGROUND_ALPHA);
        stage.act(Gdx.graphics.getDeltaTime());
        stage.draw();
    }

    @Override
    public void dispose() {
        // Whoever creates a native resource must release it
        stage.dispose();
        cardTexture.dispose();
    }
}