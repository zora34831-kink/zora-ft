package com.zoraft.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import java.net.*;
import java.io.*;

public class MainActivity extends AppCompatActivity {
    private LinearLayout root, nav;
    private FrameLayout content;
    private boolean light = false;
    private String page = "Beranda";
    private final String[] pages = {"Beranda", "Jadwal", "Klasemen", "Chat", "Profil"};
    private int bg, panel, fg, muted, line;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        root = findViewById(R.id.rootLayout);
        nav = findViewById(R.id.navigationBar);
        content = findViewById(R.id.contentFrame);
        light = getPreferences(0).getBoolean("light_theme", false);
        findViewById(R.id.themeButton).setOnClickListener(v -> {
            light = !light;
            getPreferences(0).edit().putBoolean("light_theme", light).apply();
            render();
        });
        render();
    }

    private void colors() {
        bg = light ? Color.rgb(246,246,246) : Color.rgb(8,8,8);
        panel = light ? Color.WHITE : Color.rgb(24,24,24);
        fg = light ? Color.rgb(15,15,15) : Color.WHITE;
        muted = light ? Color.rgb(105,105,105) : Color.rgb(165,165,165);
        line = light ? Color.rgb(225,225,225) : Color.rgb(55,55,55);
    }

    private void render() {
        colors();
        root.setBackgroundColor(bg);
        TextView title = findViewById(R.id.appTitle);
        title.setTextColor(fg);
        TextView theme = findViewById(R.id.themeButton);
        theme.setTextColor(fg);
        theme.setBackground(round(panel, 22, line));
        nav.removeAllViews();
        for (String p : pages) {
            TextView b = new TextView(this);
            b.setText(p);
            b.setTextSize(13);
            b.setTypeface(null, Typeface.BOLD);
            b.setTextColor(page.equals(p) ? (light ? Color.WHITE : Color.BLACK) : muted);
            b.setGravity(Gravity.CENTER);
            b.setPadding(17, 14, 17, 14);
            b.setBackground(round(page.equals(p) ? fg : panel, 22, line));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(0, 12, 8, 0);
            nav.addView(b, lp);
            b.setOnClickListener(v -> { page = p; render(); });
        }
        content.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);
        content.addView(scroll);
        if (page.equals("Beranda")) home(body);
        else if (page.equals("Jadwal")) schedule(body);
        else if (page.equals("Klasemen")) leaderboard(body);
        else if (page.equals("Chat")) chat(body);
        else profile(body);
    }

    private void home(LinearLayout body) {
        addText(body, "TURNAMEN FREE FIRE", 12, muted, true);
        addText(body, "Selamat datang di ZORA FT", 27, fg, true);
        addText(body, "Pusat turnamen Clash Squad dalam satu aplikasi.", 14, muted, false);
        card(body, "JADWAL BERIKUTNYA", "Belum ada pertandingan. Jadwal akan ditampilkan setelah admin menerbitkannya.");
        card(body, "JUARA TERBARU", "Belum ada pemenang yang diumumkan.");
        card(body, "KOMUNITAS", "Gabung percakapan melalui Chat Global.");
        card(body, "TENTANG APLIKASI", "ZORA FT  •  Versi 1.0.0  •  Pengembang Zora Dev");
        Button info = new Button(this); info.setText("INFO APK (i)"); body.addView(info);
        info.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Tentang ZORA FT").setMessage("ZORA FT\nAplikasi turnamen Free Fire Clash Squad.\nPengembang: Zora Dev\nVersi: 1.0.0").setPositiveButton("Tutup", null).show());
        Button update = new Button(this); update.setText("CEK PEMBARUAN"); body.addView(update);
        update.setOnClickListener(v -> checkUpdate());
    }

    private void schedule(LinearLayout body) {
        addText(body, "JADWAL FT", 25, fg, true);
        addText(body, "Pertandingan Clash Squad • BO1 • 4 tim", 14, muted, false);
        card(body, "BELUM ADA JADWAL", "Jadwal pertandingan akan muncul di sini setelah dibuat oleh admin.");
    }

    private void leaderboard(LinearLayout body) {
        addText(body, "KLASEMEN", 25, fg, true);
        addText(body, "Urutan berdasarkan jumlah kemenangan terbanyak.", 14, muted, false);
        card(body, "BELUM ADA DATA", "Klasemen akan terisi setelah hasil pertandingan diumumkan.");
    }

    private void chat(LinearLayout body) {
        addText(body, "CHAT GLOBAL", 25, fg, true);
        addText(body, "Ruang percakapan seluruh peserta ZORA FT.", 14, muted, false);
        card(body, "CHAT BELUM TERHUBUNG", "Pesan langsung memerlukan konfigurasi Firebase dan aturan akses sebelum dapat digunakan.");
    }

    private void profile(LinearLayout body) {
        addText(body, "PROFIL", 25, fg, true);
        card(body, "AKUN PENGGUNA", "Masuk dengan akun Google akan diaktifkan setelah konfigurasi Firebase Authentication ditambahkan.");
        card(body, "PENGATURAN TAMPILAN", "Gunakan tombol GANTI TEMA untuk beralih antara mode hitam dan putih. Pilihan tersimpan otomatis.");
        card(body, "INFO APK", "ZORA FT\nPengembang: Zora Dev\nVersi: 1.0.0");
        Button update = new Button(this); update.setText("CEK PEMBARUAN"); body.addView(update);
        update.setOnClickListener(v -> checkUpdate());
    }

    private void card(LinearLayout body, String heading, String detail) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(18,18,18,18);
        box.setBackground(round(panel, 22, line));
        TextView h = new TextView(this); h.setText(heading); h.setTextColor(fg); h.setTextSize(12); h.setTypeface(null, Typeface.BOLD);
        TextView d = new TextView(this); d.setText(detail); d.setTextColor(muted); d.setTextSize(14); d.setPadding(0,9,0,0);
        box.addView(h); box.addView(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,14,0,0);
        body.addView(box, lp);
    }

    private void addText(LinearLayout body, String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        t.setPadding(0,8,0,5); body.addView(t);
    }

    private GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius);
        d.setStroke(1, stroke); return d;
    }

    private void checkUpdate() {
        Toast.makeText(this, "Memeriksa pembaruan...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                URL url = new URL("https://raw.githubusercontent.com/zora34831-kink/zora-ft/main/update.json");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(8000); c.setReadTimeout(8000);
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                StringBuilder s = new StringBuilder(); String x;
                while ((x = r.readLine()) != null) s.append(x);
                r.close(); c.disconnect();
                JSONObject data = new JSONObject(s.toString());
                String latest = data.optString("version", "1.0.0");
                String notes = data.optString("notes", "Tidak ada catatan.");
                runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Pembaruan ZORA FT")
                    .setMessage("Versi terbaru: " + latest + "\n\n" + notes + "\n\nTautan: " + data.optString("download_url", "Belum tersedia"))
                    .setPositiveButton("Tutup", null).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Pemeriksaan gagal. Periksa koneksi internet atau manifest.", Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}
