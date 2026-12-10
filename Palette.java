package ru.schoolwidget;

import android.graphics.Color;

/** Цвета выбранной темы. */
final class Palette {
    int bg1, bg2;        // градиент фона (с альфой)
    int panel;           // правая панель «Дальше»
    int border;
    int text, text2;     // основной и второстепенный текст
    int label;           // цвет мелких подписей, чипа и значка
    int accent;
    boolean glow;        // неоновое свечение
    boolean shine;       // стеклянный блик

    static Palette of(Store.Settings s) {
        Palette p = new Palette();
        int a = s.accent;
        p.accent = a;
        switch (s.theme) {
            case 1: // Тёмная
                p.bg1 = 0xF0191C24; p.bg2 = 0xF00F1116;
                p.panel = 0x16FFFFFF; p.border = 0x22FFFFFF;
                p.text = 0xFFFFFFFF; p.text2 = 0xB3FFFFFF; p.label = brighten(a);
                break;
            case 2: // Неон
                p.bg1 = 0xF2090D14; p.bg2 = 0xF2060810;
                p.panel = withAlpha(a, 0x1C); p.border = a;
                p.text = 0xFFFFFFFF; p.text2 = 0xB3FFFFFF; p.label = brighten(a);
                p.glow = true;
                break;
            case 3: // Пастель
                p.bg1 = withAlpha(mix(a, 0xFFFFFFFF, 0.80f), 0xF2); p.bg2 = withAlpha(mix(a, 0xFFFFFFFF, 0.62f), 0xF2);
                p.panel = 0x99FFFFFF; p.border = 0xCCFFFFFF;
                p.text = 0xFF263238; p.text2 = 0xFF546E7A; p.label = mix(a, 0xFF000000, 0.30f);
                break;
            case 4: // Светлая
                p.bg1 = 0xF5FBFBFD; p.bg2 = 0xF5EEF0F4;
                p.panel = 0x0D000000; p.border = 0x18000000;
                p.text = 0xFF14161A; p.text2 = 0xFF5F6672; p.label = mix(a, 0xFF000000, 0.25f);
                break;
            case 5: // Закат
                p.bg1 = withAlpha(a, 0xEE); p.bg2 = withAlpha(shiftHue(a, 55f), 0xEE);
                p.panel = 0x26000000; p.border = 0x44FFFFFF;
                p.text = 0xFFFFFFFF; p.text2 = 0xCCFFFFFF; p.label = 0xE6FFFFFF;
                p.shine = true;
                break;
            default: // Стекло
                p.bg1 = withAlpha(mix(a, 0xFF1A0B24, 0.35f), 0xD2); p.bg2 = withAlpha(mix(a, 0xFF000000, 0.68f), 0xBC);
                p.panel = 0x26FFFFFF; p.border = 0x59FFFFFF;
                p.text = 0xFFFFFFFF; p.text2 = 0xB8FFFFFF; p.label = mix(a, 0xFFFFFFFF, 0.62f);
                p.shine = true;
        }
        if (s.textColor != 0) {
            p.text = s.textColor | 0xFF000000;
            p.text2 = withAlpha(p.text, 0xB8);
        }
        return p;
    }

    static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    static int scaleAlpha(int color, float k) {
        return withAlpha(color, Math.round(Color.alpha(color) * k));
    }

    static int mix(int c1, int c2, float t) {
        int r = Math.round(Color.red(c1) * (1 - t) + Color.red(c2) * t);
        int g = Math.round(Color.green(c1) * (1 - t) + Color.green(c2) * t);
        int b = Math.round(Color.blue(c1) * (1 - t) + Color.blue(c2) * t);
        return Color.rgb(r, g, b);
    }

    static int brighten(int c) {
        return mix(c, 0xFFFFFFFF, 0.35f);
    }

    static int shiftHue(int c, float deg) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        hsv[0] = (hsv[0] + deg) % 360f;
        return Color.HSVToColor(hsv);
    }
}
