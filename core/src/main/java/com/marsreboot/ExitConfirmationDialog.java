package com.marsreboot;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle;
import com.badlogic.gdx.utils.Align;

/**
 * Modal confirmation before leaving: either closing the game window (window X, Alt+F4) or going back
 * to the title screen (the in-game Keluar buttons). Esc and the first button cancel.
 */
public final class ExitConfirmationDialog extends Dialog {
    private final Runnable onConfirm;

    /** Confirmation that closes the game. */
    public ExitConfirmationDialog(
            WindowStyle windowStyle,
            LabelStyle messageStyle,
            TextButtonStyle continueStyle,
            TextButtonStyle exitStyle) {
        this("KELUAR DARI GAME?", "Skor yang sudah tersimpan tetap aman.\nYakin mau keluar?", "Keluar",
                () -> Gdx.app.exit(), windowStyle, messageStyle, continueStyle, exitStyle);
    }

    /** Confirmation that returns to the title screen; the login and saved progress stay. */
    public static ExitConfirmationDialog returnToTitle(
            Runnable onConfirm,
            WindowStyle windowStyle,
            LabelStyle messageStyle,
            TextButtonStyle continueStyle,
            TextButtonStyle exitStyle) {
        return new ExitConfirmationDialog("KEMBALI KE LAYAR JUDUL?",
                "Kode dan progres tersimpan, akunmu tetap masuk.\nGame ditutup dari layar judul.", "Ke layar judul",
                onConfirm, windowStyle, messageStyle, continueStyle, exitStyle);
    }

    private ExitConfirmationDialog(
            String title,
            String text,
            String confirmLabel,
            Runnable onConfirm,
            WindowStyle windowStyle,
            LabelStyle messageStyle,
            TextButtonStyle continueStyle,
            TextButtonStyle exitStyle) {
        super(title, windowStyle);
        this.onConfirm = onConfirm;

        // Window draws the title inside the top padding. The frame drawable's own padding is only a
        // few pixels, so the title used to sit on the border line. Reserve a full title band.
        float titleHeight = windowStyle.titleFont.getLineHeight();
        pad(titleHeight + 26f, 22f, 16f, 22f);
        getTitleLabel().setColor(Color.valueOf("38BDF8"));
        getTitleLabel().setAlignment(Align.center);

        Label message = new Label(text, messageStyle);
        message.setAlignment(Align.center);
        message.setWrap(true);
        getContentTable().add(message).width(440f).pad(4f, 8f, 16f, 8f);

        getButtonTable().defaults().minWidth(196f).height(42f).uniformX().pad(4f, 8f, 4f, 8f);
        button("Lanjut bermain", Boolean.FALSE, continueStyle);
        button(confirmLabel, Boolean.TRUE, exitStyle);
        key(Keys.ESCAPE, Boolean.FALSE);

        setModal(true);
        setMovable(false);
        setResizable(false);
        setKeepWithinStage(true);
        pack();
    }

    public void open(Stage stage) {
        if (hasParent()) {
            toFront();
            return;
        }

        show(stage);
        if (getButtonTable().getChildren().size > 0) {
            stage.setKeyboardFocus(getButtonTable().getChildren().first());
        }
    }

    @Override
    protected void result(Object result) {
        com.marsreboot.habitat.SoundBank.play(com.marsreboot.habitat.SoundBank.Sfx.CLICK);
        if (Boolean.TRUE.equals(result)) {
            // Screen changes dispose the stage this dialog lives in, so run after the click finishes.
            Gdx.app.postRunnable(onConfirm);
        }
    }
}
