package com.graphsyndicate.core.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.character.CatReaction;
import com.graphsyndicate.core.character.CompanionReaction;
import com.graphsyndicate.core.character.TatoReaction;
import com.graphsyndicate.core.character.CharacterDefinition;
import com.graphsyndicate.core.ui.theme.Styles;
import com.graphsyndicate.core.ui.theme.Theme;
import com.graphsyndicate.domain.table.RoundOutcome;
import com.graphsyndicate.domain.table.RoundView;
import com.graphsyndicate.domain.table.TableType;

/** Full-screen outcome presentation. The table remains available underneath for inspection. */
public final class ResultReactionOverlay extends Table {
    private final GraphSyndicateGame game;
    private final Color accent;
    private final Color shadow;
    private final TextureRegion pixel;
    private float time;

    public ResultReactionOverlay(GraphSyndicateGame game, RoundView round, CharacterDefinition profile,
                                 CompanionReaction companion, String payout, int balance,
                                 Runnable details, Runnable continueToMap, Actor handComparison, ReplayControl replay, Actor history) {
        super(game.skin());
        if (round.outcome() != RoundOutcome.WON && round.outcome() != RoundOutcome.LOST) {
            throw new IllegalArgumentException("A result presentation requires WON or LOST");
        }
        this.game = game;
        boolean won = round.outcome() == RoundOutcome.WON;
        accent = Color.valueOf(won ? "ffd176" : "b9bfd9");
        shadow = Color.valueOf(won ? "873632" : "38466a");
        pixel = game.skin().getRegion(Styles.WHITE);
        setName("Presentación de resultado");
        setFillParent(true);
        setTouchable(Touchable.enabled);
        pad(Theme.PAD_L);

        add(new Performance(profile, companion, round.table(), won)).size(610, 552).padRight(24);
        Table copy = new Panel(game.skin(), Panel.Look.DARK);
        copy.pad(22, 22, 22, 22).left().defaults().left();
        Label tableName = UiText.heading(round.table() == TableType.ROULETTE ? "Ruleta" : round.title(), game.skin());
        tableName.setColor(accent);
        copy.add(tableName).padBottom(12).row();
        Label title = UiText.title(won ? "¡GANASTE!" : "PERDISTE", game.skin());
        Label.LabelStyle titleStyle = new Label.LabelStyle(title.getStyle());
        titleStyle.fontColor = accent;
        title.setStyle(titleStyle);
        title.setFontScale(1.35f);
        copy.add(title).padBottom(12).row();

        if (profile != null) {
            copy.add(UiText.body(profile.name() + " y " + profile.companionName(), game.skin())).padBottom(20).row();
        }
        if (handComparison != null) copy.add(handComparison).padBottom(12).row();
        if (payout != null) {
            copy.add(UiText.heading(payout, game.skin())).padBottom(6).row();
        }
        copy.add(UiText.body("Saldo actual: " + balance + " fichas", game.skin())).padBottom(25).row();

        if (replay != null) copy.add(replay).width(366).padBottom(8).row();
        copy.add(new CasinoButton("Volver al mapa", replay == null ? CasinoButton.Variant.PRIMARY
                        : CasinoButton.Variant.SECONDARY, game.skin(), continueToMap))
                .width(366).height(ReplayControl.BUTTON_HEIGHT).padBottom(8).row();
        copy.add(new CasinoButton(handComparison == null ? "Ver mesa" : "Volver a las cartas", CasinoButton.Variant.SECONDARY, game.skin(), details))
                .width(366).height(ReplayControl.BUTTON_HEIGHT);
        add(copy).width(460);
        if (history != null) {
            row();
            add(history).width(450).height(70).colspan(2).padTop(5);
        }

        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Input.Keys.ESCAPE) {
                    details.run();
                    return true;
                }
                if (keycode == Input.Keys.ENTER) {
                    continueToMap.run();
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
    }

    @Override
    protected void drawBackground(Batch batch, float parentAlpha, float x, float y) {
        float old = batch.getPackedColor();
        game.effects().drawFront(batch, pixel, getWidth(), getHeight(), game.ambientMotion() ? time : 0,
                shadow, accent, .015f);
        batch.setColor(.038f, .035f, .067f, .32f * parentAlpha);
        batch.draw(pixel, x, y, getWidth(), getHeight());
        batch.setColor(accent.r, accent.g, accent.b, .43f * parentAlpha);
        batch.draw(pixel, x + 28, y + 26, getWidth() - 56, 2);
        batch.draw(pixel, x + 28, y + getHeight() - 28, getWidth() - 56, 2);
        batch.setPackedColor(old);
    }

    private final class Performance extends Widget {
        private final CharacterDefinition profile;
        private final CompanionReaction companion;
        private final Rectangle petBounds = new Rectangle();
        private final Rectangle bodyBounds = new Rectangle();
        private final TableType table;
        private final boolean won;

        private Performance(CharacterDefinition profile, CompanionReaction companion, TableType table, boolean won) {
            this.profile = profile;
            this.companion = companion;
            this.table = table;
            this.won = won;
            setTouchable(Touchable.disabled);
            setName("Escenario de personaje y mascota");
        }

        @Override
        public void draw(Batch batch, float alpha) {
            float old = batch.getPackedColor();
            boolean motion = game.ambientMotion();
            float reveal = motion ? Interpolation.pow3Out.apply(Math.min(1f, time / .33f)) : 1f;
            float x = getX(), y = getY(), w = getWidth(), h = getHeight();
            float centerX = x + w * .48f;
            float centerY = y + h * .49f;
            batch.setColor(shadow.r, shadow.g, shadow.b, .36f * alpha);
            game.effects().drawInCircle(batch, pixel, centerX - 207, centerY - 207, 414, centerX, centerY, 207);
            batch.setColor(accent.r, accent.g, accent.b, .44f * alpha);
            batch.draw(pixel, x + 48, y + 23, w - 74, 2);
            batch.draw(pixel, x + 166, y + 18, w - 262, 2);
            if (won && motion) {
                sparks(batch, alpha);
            }
            if (profile != null) {
                float moment = motion ? Math.min(time, 1.12f) : .43f;
                String animation = profile.id() + (won ? "/victoria" : "/derrota");
                TextureRegion pose = game.characterArt().cinematicFrame(animation, moment / 1.12f);
                if (pose != null) {
                    ArtLayout.fit(pose, x + 12, y + 12, w * .73f, h - 24, bodyBounds);
                    batch.setColor(1, 1, 1, alpha * (.35f + .65f * reveal));
                    batch.draw(pose, bodyBounds.x, bodyBounds.y, bodyBounds.width, bodyBounds.height);
                    drawPet(batch, motion, alpha);
                }
            }
            batch.setPackedColor(old);
        }

        private void drawPet(Batch batch, boolean motion, float alpha) {
            float x = getX() + getWidth() * .52f;
            float y = getY() + 22;
            batch.setColor(1, 1, 1, alpha);
            if (!profile.hasCat()) {
                TatoReaction pose = companion instanceof TatoReaction reaction ? reaction
                        : won ? TatoReaction.victory(table) : TatoReaction.WATCH;
                TatoCompanionActor.drawReaction(game, batch, pose, time, x, y, 218, 218, petBounds);
                return;
            }
            CatReaction pose = companion instanceof CatReaction reaction ? reaction
                    : won ? CatReaction.JUMP : CatReaction.COMFORT;
            // Give Luke a visible victory hop on the stage while preserving special reactions.
            if (table == TableType.POKER && won && pose == CatReaction.PET) pose = CatReaction.JUMP;
            TextureRegion sprite = game.characterArt().frame(pose.region(), motion ? time : .18f, .15f, false);
            if (!won && pose == CatReaction.WATCH) {
                sprite = game.characterArt().region("gato/consolar");
            } else if (sprite == null) {
                sprite = game.characterArt().region(pose.region());
            }
            if (sprite != null) {
                float lift = 0f;
                if (motion && (pose == CatReaction.JUMP || pose == CatReaction.CHASE)) {
                    lift = MathUtils.sin(MathUtils.PI * Math.min(1f, time / .66f)) * 63;
                } else if (motion && pose == CatReaction.LIFT && time >= .55f && time < 1.12f) {
                    lift = MathUtils.sin(MathUtils.PI * (time - .55f) / .57f) * 120;
                }
                ArtLayout.fit(sprite, x, y, 191, 191, petBounds);
                batch.draw(sprite, petBounds.x, petBounds.y + lift, petBounds.width, petBounds.height);
            }
        }

        private void sparks(Batch batch, float alpha) {
            int count = Math.round((table == TableType.SLOT ? 43 : 28) * game.settings().get(Level.PARTICLES));
            String[] keys = table == TableType.ORACLE
                    ? new String[]{"pi", "mas", "destello-amarillo"}
                    : new String[]{"destello-amarillo", "destello-blanco", "chispa-amarilla"};
            for (int i = 0; i < count; i++) {
                TextureRegion spark = game.characterArt().region("particulas/" + keys[i % keys.length]);
                if (spark != null) {
                    float phase = (i * .371f + time * .52f) % 1f;
                    float x = getX() + 40 + i * 149 % 475;
                    float y = getY() + 39 + phase * (getHeight() - 65);
                    float size = 10 + (i % 4) * 5;
                    batch.setColor(1, 1, 1, alpha * MathUtils.sin(MathUtils.PI * phase) * .84f);
                    batch.draw(spark, x, y, size, size);
                }
            }
        }
    }
}
