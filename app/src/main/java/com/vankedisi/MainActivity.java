package com.vankedisi;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    LinearLayout l;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(48, 48, 48, 48);
        add("1) Erişilebilirlikten kediyi aç",
            () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        add("2) Fare için Shizuku izni ver", () -> {
            if (!Shizuku.pingBinder()) toast("Önce Shizuku uygulamasını başlat");
            else if (Shizuku.checkSelfPermission() == 0) toast("İzin zaten var");
            else Shizuku.requestPermission(1);
        });
        add("Boyutu değiştir", () -> next("boyut", 1, new String[]{"Küçük", "Orta", "Büyük"}));
        add("Köşeyi değiştir", () -> next("kose", 0,
            new String[]{"Sağ alt", "Sol alt", "Sol üst", "Sağ üst"}));
        TextView t = new TextView(this);
        t.setText("Gizle / göster: Ctrl + Alt + K");
        l.addView(t);
        setContentView(l);
    }

    void add(String text, Runnable r) {
        Button x = new Button(this);
        x.setText(text);
        x.setOnClickListener(v -> r.run());
        l.addView(x);
    }

    void next(String key, int def, String[] names) {
        SharedPreferences s = getSharedPreferences("ayar", MODE_PRIVATE);
        int i = (s.getInt(key, def) + 1) % names.length;
        s.edit().putInt(key, i).apply();
        toast(names[i]);
    }

    void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }
}
