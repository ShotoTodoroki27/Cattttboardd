package com.vankedisi;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.*;

public class CatView extends View {
    static final int LINE = 0xFF2B2522, WHITE = 0xFFFFFDF8, RED = 0xFFD9824B, GOLD = 0xFFFFC24D;
    static final String[] ROWS = {
        "Esc:1:1 1:2:1 2:3:1 3:4:1 4:5:1 5:6:1 6:7:1 7:8:1 8:9:1 9:10:1 0:11:1 *:12:1 -:13:1 Sil:14:2",
        "Tab:15:1.5 Q:16:1 W:17:1 E:18:1 R:19:1 T:20:1 Y:21:1 U:22:1 I:23:1 O:24:1 P:25:1 Ğ:26:1 Ü:27:1 Ent:28:1.5",
        "Caps:58:1.8 A:30:1 S:31:1 D:32:1 F:33:1 G:34:1 H:35:1 J:36:1 K:37:1 L:38:1 Ş:39:1 İ:40:1 ,:43:1 _:28:1.2",
        "Shift:42:1.5 <:86:1 Z:44:1 X:45:1 C:46:1 V:47:1 B:48:1 N:49:1 M:50:1 Ö:51:1 Ç:52:1 .:53:1 Shift:54:2.5",
        "Ctrl:29:1.3 Win:125:1.2 Alt:56:1.2 _:57:5.3 AGr:100:1.2 C:97:0.8 ←:105:1 ↑:103:1 ↓:108:1 →:106:1"};

    static class Key { String t; int code; RectF r; }

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final List<Key> keys = new ArrayList<>();
    final Set<Integer> down = new HashSet<>();
    final boolean[] btn = new boolean[3];
    final PointF a = new PointF(207, 245), b = new PointF(263, 245);
    final ArrayDeque<Long> taps = new ArrayDeque<>(), dels = new ArrayDeque<>();
    float mx, my;
    long lastKey, lastMouse, lastAny = SystemClock.uptimeMillis();
    long happyUntil, sadUntil, wakeAt;
    Key last;

    public CatView(Context c) {
        super(c);
        // klavye kediye dönük: 180 derece çevrili
        for (int i = 0; i < ROWS.length; i++) {
            float x = 0;
            for (String s : ROWS[i].split(" ")) {
                String[] q = s.split(":");
                Key k = new Key();
                k.t = q[0].equals("_") ? "" : q[0];
                k.code = Integer.parseInt(q[1]);
                float w = Float.parseFloat(q[2]) * 20;
                k.r = new RectF(385 - x - w + 1, 333 - i * 19, 385 - x - 1, 350 - i * 19);
                x += w;
                keys.add(k);
            }
        }
    }

    long touch() {
        long now = SystemClock.uptimeMillis();
        if (now - lastAny > 30000) wakeAt = now;
        lastAny = now;
        return now;
    }

    void key(int code, boolean press, boolean repeat) {
        long now = touch();
        lastKey = now;
        if (press) {
            down.add(code);
            for (Key k : keys) if (k.code == code) { last = k; break; }
            if (!repeat) taps.add(now);
            if (!repeat && (code == 28 || code == 96)) happyUntil = now + 1200;
            if (code == 14 || code == 111) {
                dels.add(now);
                while (now - dels.peek() > 2000) dels.remove();
                if (dels.size() >= 5) sadUntil = now + 1500;
            }
        } else down.remove(code);
        invalidate();
    }

    void move(int dx, int dy) {
        lastMouse = touch();
        mx = Math.max(-14, Math.min(14, mx - dx * .15f));
        my = Math.max(-24, Math.min(24, my - dy * .15f));
    }

    void button(int i, boolean press) { btn[i] = press; move(0, 0); }

    void oval(Canvas c, float x, float y, float rx, float ry, int color) {
        p.setStyle(Paint.Style.FILL); p.setColor(color);
        c.drawOval(x - rx, y - ry, x + rx, y + ry, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(LINE);
        c.drawOval(x - rx, y - ry, x + rx, y + ry, p);
    }

    void line(float width, int color) {
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width); p.setColor(color);
    }

    void leg(Canvas c, float sx, float sy, PointF to) {
        Path q = new Path();
        q.moveTo(sx, sy);
        q.quadTo(sx, (sy + to.y) / 2, to.x, to.y);
        // çizgi omuzda saydam başlar, böylece kol gövdeyle bütünleşir
        line(29, LINE);
        p.setShader(new LinearGradient(0, sy + 5, 0, sy + 40,
            0x002B2522, LINE, Shader.TileMode.CLAMP));
        c.drawPath(q, p);
        p.setShader(null);
        line(24, WHITE);
        c.drawPath(q, p);
        oval(c, to.x, to.y, 16, 11, WHITE);
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        while (!taps.isEmpty() && now - taps.peek() > 1000) taps.remove();
        boolean sleep = now - lastAny > 30000;
        boolean fast = taps.size() >= 6;
        boolean happy = now < happyUntil, sad = now < sadUntil;
        boolean waking = !sleep && now - wakeAt < 900;
        c.scale(getWidth() / 400f, getWidth() / 400f);
        float w = (float) Math.sin(now / (sleep ? 1200.0 : fast ? 150.0 : 450.0)) * 14;

        c.save();
        c.translate(35, 0);
        if (waking) {
            float s = 1 + .12f * (float) Math.sin(Math.PI * (now - wakeAt) / 900.0);
            c.scale(1, s, 200, 250);
        }

        Path tail = new Path();
        tail.moveTo(245, 225);
        if (sleep) tail.cubicTo(310, 250, 270, 245 + w / 3, 200, 238);
        else tail.cubicTo(320, 235, 290 + w, 170, 330 + w, 145);
        line(25, LINE); c.drawPath(tail, p);
        line(20, RED); c.drawPath(tail, p);

        if (sleep) oval(c, 200, 205, 80, 50, WHITE);
        else oval(c, 200, 185, 62, 70, WHITE);

        c.save();
        if (sleep) c.translate(0, 55 + w / 10);
        for (int s = -1; s <= 1; s += 2) {
            Path e = new Path();
            e.moveTo(200 + s * 58, 85);
            if (sad) {
                e.quadTo(200 + s * 95, 55, 200 + s * 85, 50);
                e.quadTo(200 + s * 55, 45, 200 + s * 15, 55);
            } else {
                e.quadTo(200 + s * 62, 15, 200 + s * 47, 22);
                e.quadTo(200 + s * 28, 35, 200 + s * 15, 55);
            }
            p.setStyle(Paint.Style.FILL); p.setColor(RED); c.drawPath(e, p);
            line(2.5f, LINE); c.drawPath(e, p);
        }
        oval(c, 200, 95, 64, 52, WHITE);

        float lx = 0, ly = 3;
        if (now - lastMouse < 2000) { lx = mx / 4; ly = my / 7; }
        float big = fast || sad ? 1.25f : 1;
        boolean blink = sleep || waking || now % 4000 < 130;
        for (int s = -1; s <= 1; s += 2) {
            float x = 200 + s * 27;
            if (happy) {
                line(4, LINE);
                c.drawArc(x - 13, 84, x + 13, 104, 200, 140, false, p);
            } else if (blink) {
                line(3, LINE);
                c.drawArc(x - 13, 80, x + 13, 98, 20, 140, false, p);
            } else {
                oval(c, x, 90, 15 * big, 16 * big, s < 0 ? 0xFF5BB8E8 : 0xFFE9A52F);
                oval(c, x + lx, 90 + ly, sad ? 4 : 6 * big, sad ? 5 : 9 * big, LINE);
                p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);
                c.drawCircle(x + lx + 3, 86 + ly, 3, p);
            }
        }
        oval(c, 200, 112, 6, 4, 0xFFF2A0A8);
        line(2, LINE);
        if (waking) oval(c, 200, 126, 9, 11, 0xFFF2A0A8);
        else {
            c.drawArc(188, 110, 200, 124, 10, 150, false, p);
            c.drawArc(200, 110, 212, 124, 20, 150, false, p);
        }
        line(2, LINE);
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i < 3; i++)
                c.drawLine(200 + s * 35, 108 + i * 7, 200 + s * 75, 102 + i * 11, p);
        c.restore();
        c.restore();

        // klavye
        p.setStyle(Paint.Style.FILL); p.setColor(LINE);
        c.drawRoundRect(79, 251, 391, 356, 10, 10, p);
        p.setTextAlign(Paint.Align.CENTER); p.setTextSize(9);
        for (Key k : keys) {
            boolean on = down.contains(k.code);
            RectF r = new RectF(k.r);
            if (on) r.offset(0, -2);
            p.setStyle(Paint.Style.FILL); p.setColor(on ? GOLD : WHITE);
            c.drawRoundRect(r, 3, 3, p);
            p.setColor(LINE);
            c.save();
            c.rotate(180, r.centerX(), r.centerY());
            c.drawText(k.t, r.centerX(), r.centerY() + 3, p);
            c.restore();
        }

        // fare (kediye dönük)
        float fx = 40 + mx, fy = 305 + my;
        oval(c, fx, fy, 19, 27, WHITE);
        if (btn[0]) oval(c, fx + 8, fy + 13, 7, 10, GOLD);
        if (btn[1]) oval(c, fx - 8, fy + 13, 7, 10, GOLD);
        oval(c, fx, fy + 15, 3, 7, btn[2] ? GOLD : LINE);

        // patiler
        boolean click = btn[0] || btn[1] || btn[2];
        boolean typing = last != null && (!down.isEmpty() || now - lastKey < 250);
        boolean mousing = now - lastMouse < 1500 || click;
        float ax = 207, ay = 245, bx = 263, by = 245;
        if (typing) {
            float kx = last.r.centerX(), ky = last.r.centerY() - (down.isEmpty() ? 8 : 0);
            if (kx < 235 && !mousing) { ax = kx; ay = ky; }
            else { bx = kx; by = ky; }
        }
        if (mousing) { ax = fx; ay = fy - (click ? 4 : 10); }
        float speed = fast ? .85f : .5f;
        a.offset((ax - a.x) * speed, (ay - a.y) * speed);
        b.offset((bx - b.x) * speed, (by - b.y) * speed);
        float sy = sleep ? 215 : 180;
        leg(c, 210, sy, a);
        leg(c, 260, sy, b);

        // efektler
        if (fast && typing) {
            line(3, GOLD);
            float x = last.r.centerX(), y = last.r.centerY();
            for (int i = 0; i < 6; i++) {
                double g = i * Math.PI / 3 + now / 100.0;
                float cs = (float) Math.cos(g), sn = (float) Math.sin(g);
                c.drawLine(x + cs * 18, y + sn * 18, x + cs * 27, y + sn * 27, p);
            }
        }
        p.setStyle(Paint.Style.FILL); p.setTextSize(28);
        if (happy) {
            p.setColor(0xFFF06080);
            float up = (happyUntil - now) / 40f;
            c.drawText("♥", 150, 30 + up, p);
            c.drawText("♥", 325, 45 + up, p);
        }
        if (sad) { p.setColor(0xFF5BB8E8); c.drawText("?!", 325, 50, p); }
        if (sleep) { p.setColor(0xFF5BB8E8); c.drawText("z Z", 325, 100 + w / 3, p); }
        postInvalidateDelayed(sleep ? 100 : 16);
    }
}
