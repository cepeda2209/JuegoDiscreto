package com.graphsyndicate.core;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.ui.Image;

/** A card that tilts towards the mouse position, Balatro style. */
public class CardActor extends Image {

    private static final float MAX_TILT_DEGREES = 10f;
    private static final float SMOOTHING = 10f;

    private float currentAngle;

    public CardActor(Texture texture, float width, float height) {
        super(texture);
        setSize(width, height);
        // Rotate around the center, not the bottom-left corner
        setOrigin(width / 2f, height / 2f);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        Vector2 mouse = getStage().screenToStageCoordinates(
                new Vector2(Gdx.input.getX(), Gdx.input.getY()));
        float centerX = getX() + getWidth() / 2f;
        float targetAngle = computeTilt(mouse.x, centerX, getWidth()/2, 3);

        // Fraction of the remaining distance covered this frame (capped at 1)
        float t = Math.min(1f, delta * SMOOTHING);
        currentAngle = MathUtils.lerp(currentAngle, targetAngle, t);

        setRotation(currentAngle);
    }

    /**
     * Computes the card tilt in degrees from the mouse position.
     * The side of the card closest to the mouse sinks, so the angle
     * is negative when the mouse is on the right.
     */
    static float computeTilt(float mouseX, float centerX, float halfWidth, float maxDegrees) {
        float offset = MathUtils.clamp((mouseX - centerX) / halfWidth, -1f, 1f);
        return -offset * maxDegrees;
    }
}