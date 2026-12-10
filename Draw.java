package ru.schoolwidget;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Рисование фона, плашек и значков в Bitmap (всё в пикселях). */
final class Draw {
    private Draw() {}

    static Bitmap background(int w, int h, float radiusPx, float dp, Palette p, float opacity) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float inset = p.glow ? 5f * dp : 0.6f * dp;
        RectF r = new RectF(inset, inset, w - inset, h - inset);
        float rad = Math.min(radiusPx, Math.min(r.width(), r.height()) / 2f);

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom,
                Palette.scaleAlpha(p.bg1, opacity), Palette.scaleAlpha(p.bg2, opacity), Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, fill);

        if (p.shine) {
            Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
            shine.setShader(new LinearGradient(r.left, r.top, r.left + r.width() * 0.6f, r.top + r.height(),
                    Palette.scaleAlpha(0x2EFFFFFF, opacity), 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawRoundRect(r, rad, rad, shine);
        }

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        if (p.glow) {
            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setStyle(Paint.Style.STROKE);
            glow.setStrokeWidth(2.5f * dp);
            glow.setColor(Palette.withAlpha(p.accent, 0xB0));
            glow.setMaskFilter(new BlurMaskFilter(4f * dp, BlurMaskFilter.Blur.NORMAL));
            c.drawRoundRect(r, rad, rad, glow);
            stroke.setStrokeWidth(1.4f * dp);
            stroke.setColor(p.accent);
        } else {
            stroke.setStrokeWidth(1.1f * dp);
            stroke.setColor(Palette.scaleAlpha(p.border, Math.max(0.5f, opacity)));
        }
        RectF sr = new RectF(r);
        sr.inset(stroke.getStrokeWidth() / 2f, stroke.getStrokeWidth() / 2f);
        c.drawRoundRect(sr, Math.max(0f, rad - stroke.getStrokeWidth() / 2f), Math.max(0f, rad - stroke.getStrokeWidth() / 2f), stroke);
        return bmp;
    }

    static Bitmap panel(int w, int h, float radiusPx, float dp, Palette p, float opacity) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float inset = 0.5f * dp;
        RectF r = new RectF(inset, inset, w - inset, h - inset);
        float rad = Math.min(radiusPx, Math.min(r.width(), r.height()) / 2f);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(Palette.scaleAlpha(p.panel, Math.max(0.6f, opacity)));
        c.drawRoundRect(r, rad, rad, fill);
        if (p.glow) {
            Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
            st.setStyle(Paint.Style.STROKE);
            st.setStrokeWidth(dp);
            st.setColor(Palette.withAlpha(p.accent, 0x70));
            c.drawRoundRect(r, rad, rad, st);
        }
        return bmp;
    }

    /** Квадратный значок предмета с эмодзи. */
    static Bitmap tile(int sizePx, float radiusPx, String emoji, Palette p) {
        Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(Palette.withAlpha(p.label, 0x38));
        c.drawRoundRect(new RectF(0, 0, sizePx, sizePx), radiusPx, radiusPx, fill);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTextSize(sizePx * 0.56f);
        t.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = t.getFontMetrics();
        c.drawText(emoji, sizePx / 2f, sizePx / 2f - (fm.ascent + fm.descent) / 2f, t);
        return bmp;
    }

    /** Капсула с текстом («ещё 23 мин»). */
    static Bitmap chip(String text, float textPx, int heightPx, float dp, Palette p) {
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTextSize(textPx);
        t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        t.setColor(p.label);
        int pad = Math.round(8f * dp);
        int w = Math.round(t.measureText(text)) + pad * 2;
        Bitmap bmp = Bitmap.createBitmap(Math.max(w, heightPx), heightPx, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(Palette.withAlpha(p.label, 0x30));
        c.drawRoundRect(new RectF(0, 0, bmp.getWidth(), heightPx), heightPx / 2f, heightPx / 2f, fill);
        t.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = t.getFontMetrics();
        c.drawText(text, bmp.getWidth() / 2f, heightPx / 2f - (fm.ascent + fm.descent) / 2f, t);
        return bmp;
    }

    /** Полоска прогресса урока. */
    static Bitmap progress(int wPx, int hPx, float fraction, Palette p) {
        Bitmap bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        track.setColor(Palette.withAlpha(p.text, 0x30));
        c.drawRoundRect(new RectF(0, 0, wPx, hPx), hPx / 2f, hPx / 2f, track);
        float fw = Math.max(hPx, wPx * Math.min(1f, Math.max(0f, fraction)));
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(p.label);
        c.drawRoundRect(new RectF(0, 0, fw, hPx), hPx / 2f, hPx / 2f, fill);
        return bmp;
    }
}
