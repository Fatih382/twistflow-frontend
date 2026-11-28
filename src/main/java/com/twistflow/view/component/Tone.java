package com.twistflow.view.component;

import com.twistflow.model.Status;
import com.twistflow.view.Theme;
import java.awt.Color;

/** Pasangan warna teks dan latar untuk chip status. */
public enum Tone {
    OK(Theme.OK_FG, Theme.OK_BG),
    WARN(Theme.WARN_FG, Theme.WARN_BG),
    BAD(Theme.LATE_FG, Theme.LATE_BG),
    INFO(new Color(0x1F4E7A), new Color(0xE4EEF7)),
    NEUTRAL(Theme.MUTED, new Color(0xEFE7D8));

    public final Color fg;
    public final Color bg;

    Tone(Color fg, Color bg) {
        this.fg = fg;
        this.bg = bg;
    }

    public static Tone of(Status s) {
        return switch (s) {
            case AMAN -> OK;
            case WASPADA -> WARN;
            case TERLAMBAT -> BAD;
        };
    }
}
