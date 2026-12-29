package ru.titanrussia.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    private static final int ACCENT = 0xFFFFC531;
    private static final int DARK = 0xFF171B22;
    private TextView online;
    private EditText nick;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences prefs = getSharedPreferences("launcher", MODE_PRIVATE);

        FrameLayout root = new FrameLayout(this);
        ImageView scene = new ImageView(this);
        scene.setImageResource(R.drawable.background);
        scene.setScaleType(ImageView.ScaleType.CENTER_CROP);
        FrameLayout screen = new FrameLayout(this);
        screen.addView(scene, new FrameLayout.LayoutParams(-1, -1));
        screen.addView(root, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        header.addView(logo, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView title = text("  TITAN RUSSIA", 22, DARK);
        header.addView(title);
        place(root, header, -2, -2, Gravity.TOP | Gravity.START);

        TextView welcome = text("ДОБРО\nПОЖАЛОВАТЬ!", 30, Color.WHITE);
        welcome.setShadowLayer(dp(8), 0, dp(2), 0xCC000000);
        place(root, welcome, -2, -2, Gravity.CENTER_VERTICAL | Gravity.START);

        nick = new EditText(this);
        nick.setHint("Имя_Фамилия");
        nick.setText(prefs.getString("nick", ""));
        nick.setTextColor(Color.WHITE);
        nick.setHintTextColor(0xFFAAB2BD);
        nick.setSingleLine(true);
        nick.setFilters(new InputFilter[]{new InputFilter.LengthFilter(20)});
        nick.setBackground(box(DARK));
        nick.setPadding(dp(18), 0, dp(18), 0);
        place(root, nick, dp(280), dp(60), Gravity.BOTTOM | Gravity.START);

        online = text("Проверяем сервер…", 16, Color.WHITE);
        online.setBackground(box(DARK));
        online.setPadding(dp(18), dp(18), dp(18), dp(18));
        online.setOnClickListener(v -> refresh());
        place(root, online, dp(240), -2, Gravity.CENTER_VERTICAL | Gravity.END);

        Button play = new Button(this);
        play.setText("▶  ИГРАТЬ");
        play.setTextSize(22);
        play.setTypeface(Typeface.DEFAULT_BOLD);
        play.setTextColor(DARK);
        play.setBackground(box(ACCENT));
        play.setOnClickListener(v -> {
            String name = nick.getText().toString().trim();
            if (!name.matches("[A-Za-z]+_[A-Za-z]+")) {
                nick.setError("Формат: Ivan_Petrov");
                return;
            }
            prefs.edit().putString("nick", name).apply();
            startGame(name);
        });
        place(root, play, dp(240), dp(64), Gravity.BOTTOM | Gravity.END);

        Button settings = new Button(this);
        settings.setText("НАСТРОЙКИ");
        settings.setTextColor(Color.WHITE);
        settings.setBackground(box(DARK));
        settings.setOnClickListener(v -> openSettings());
        place(root, settings, dp(160), dp(52), Gravity.TOP | Gravity.END);

        root.setPadding(dp(32), dp(24), dp(32), dp(24));
        setContentView(screen);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void startGame(String name) {
        String pkg = prefs().getString("client", "");
        Intent game = pkg.isEmpty() ? null : getPackageManager().getLaunchIntentForPackage(pkg);
        if (game == null) {
            Toast.makeText(this, "Игра не найдена. Укажите пакет клиента в настройках", Toast.LENGTH_LONG).show();
            openSettings();
            return;
        }
        // Клиент должен сам читать эти значения, иначе он их проигнорирует
        game.putExtra("nick", name);
        game.putExtra("host", host());
        game.putExtra("port", port());
        startActivity(game);
    }

    private void refresh() {
        String host = host();
        int port = port();
        online.setText("Проверяем сервер…");
        new Thread(() -> {
            String result;
            try {
                int[] p = ServerQuery.players(host, port);
                result = "СЕРВЕР Titan Russia\nИгроков: " + p[0] + " / " + p[1];
            } catch (Exception e) {
                result = "Сервер не отвечает\nНажмите, чтобы повторить";
            }
            String message = result;
            runOnUiThread(() -> online.setText(message));
        }).start();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("launcher", MODE_PRIVATE);
    }

    private String host() {
        return prefs().getString("host", Config.HOST);
    }

    private int port() {
        return prefs().getInt("port", Config.PORT);
    }

    private void openSettings() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText address = field(form, "IP:порт сервера", host() + ":" + port());
        EditText client = field(form, "Пакет игры (например com.example.game)", prefs().getString("client", ""));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        new AlertDialog.Builder(this)
                .setTitle("Настройки")
                .setView(scroll)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", (d, w) -> {
                    String[] parts = address.getText().toString().trim().split(":");
                    if (parts.length != 2 || !parts[1].matches("\\d{1,5}") || Integer.parseInt(parts[1]) > 65535) {
                        Toast.makeText(this, "Адрес не сохранён: нужен формат IP:порт", Toast.LENGTH_LONG).show();
                        return;
                    }
                    prefs().edit()
                            .putString("host", parts[0])
                            .putInt("port", Integer.parseInt(parts[1]))
                            .putString("client", client.getText().toString().trim())
                            .apply();
                    refresh();
                })
                .show();
    }

    private EditText field(LinearLayout form, String label, String value) {
        TextView caption = new TextView(this);
        caption.setText(label);
        form.addView(caption);
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(value);
        form.addView(input);
        return input;
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        return view;
    }

    private GradientDrawable box(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(14));
        return shape;
    }

    private void place(FrameLayout root, android.view.View view, int w, int h, int gravity) {
        root.addView(view, new FrameLayout.LayoutParams(w, h, gravity));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
