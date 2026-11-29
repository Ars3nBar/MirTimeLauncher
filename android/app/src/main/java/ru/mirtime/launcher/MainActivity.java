// Сохранить как: android/app/src/main/java/ru/mirtime/launcher/MainActivity.java
пакет ru.mirtime.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {

    private static final String SERVER_IP = "mc.mir-time.ru";
    private static final int SERVER_PORT = 25565;

    // Сюда можно вставить прямую ссылку на скачивание сборки/ресурсапа в Base64
    private static final String ENCODED_PACK_URL = "";

    private TextView tvServerStatus, tvRamLabel, tvProgress, tvAiChat;
    частный EditText etNickname, etAiInput;
    private View pagePlay, pageAi, pageLinks;
    private Button btnTabPlay, btnTabAi, btnTabLinks;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("MirTimePrefs", MODE_PRIVATE);

        tvServerStatus = findViewById(R.id.tvServerStatus);
        tvRamLabel = findViewById(R.id.tvRamLabel);
        tvProgress = findViewById(R.id.tvProgress);
        tvAiChat = findViewById(R.id.tvAiChat);
        etNickname = findViewById(R.id.etNickname);
        etAiInput = findViewById(R.id.etAiInput);

        pagePlay = findViewById(R.id.pagePlay);
        pageAi = findViewById(R.id.pageAi);
        pageLinks = findViewById(R.id.pageLinks);

        btnTabPlay = findViewById(R.id.btnTabPlay);
        btnTabAi = findViewById(R.id.btnTabAi);
        btnTabLinks = findViewById(R.id.btnTabLinks);

        etNickname.setText(prefs.getString("username", "Player"));

        SeekBar sbRam = findViewById(R.id.sbRam);
        int savedRam = prefs.getInt("ram_mb", 2048);
        sbRam.setProgress(savedRam);
        tvRamLabel.setText("Выделено ОЗУ: " + saveRam + " МБ");

        sbRam.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int ram = Math.max(1024, (progress / 256) * 256);
                tvRamLabel.setText("Выделено ОЗУ: " + ram + " МБ");
                prefs.edit().putInt("ram_mb", ram).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnTabPlay.setOnClickListener(v -> selectTab("play"));
        btnTabAi.setOnClickListener(v -> selectTab("ai"));
        btnTabLinks.setOnClickListener(v -> selectTab("links"));

        findViewById(R.id.btnPlay).setOnClickListener(v -> launchGame());
        findViewById(R.id.btnAiSend).setOnClickListener(v -> askAi());

        findViewById(R.id.btnSite).setOnClickListener(v -> openUrl("https://mir-time.ru"));
        findViewById(R.id.btnVk).setOnClickListener(v -> openUrl("https://vk.ru"));
        findViewById(R.id.btnTg).setOnClickListener(v -> openUrl("https://t.me"));

        startPingLoop();
    }

    private void selectTab(String tab) {
        pagePlay.setVisibility(tab.equals("play") ? View.VISIBLE : View.GONE);
        pageAi.setVisibility(tab.equals("ai") ? View.VISIBLE : View.GONE);
        pageLinks.setVisibility(tab.equals("links") ? View.VISIBLE : View.GONE);

        btnTabPlay.setBackgroundColor(Color.parseColor(tab.equals("play") ? "#0055FF" : "#152038"));
        btnTabAi.setBackgroundColor(Color.parseColor(tab.equals("ai") ? "#0055FF" : "#152038"));
        btnTabLinks.setBackgroundColor(Color.parseColor(tab.equals("links") ? "#0055FF" : "#152038"));
    }

    private void launchGame() {
        String nick = etNickname.getText().toString().trim();
        if (nick.isEmpty()) nick = "Player";
        prefs.edit().putString("username", nick).apply();

        // Копируем IP-сервер в буфер обмена для быстрого входа
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("MirTime IP", SERVER_IP);
        if (clipboard != null) clipboard.setPrimaryClip(clip);

        // Если задана Base64-ссылка на сборку/ресурспак — декодируемая ее
        если (!ENCODED_PACK_URL.isEmpty()) {
            byte[] decodedBytes = Base64.decode(ENCODED_PACK_URL, Base64.DEFAULT);
            String packUrl = new String(decodedBytes, StandardCharsets.UTF_8);
            tvProgress.setText("Ссылка на клиента расшифрована: " + packageUrl);
        }

        // Ищем установленный Java-движок на Android (PojavLauncher/Zalith/FCL)
        String[] engines = {
                "net.kdt.pojavlaunch",
                "com.movtery.zalithlauncher",
                "com.tungsten.fcl"
        };

        PackageManager pm = getPackageManager();
        for (String pkg : engines) {
            Intent launchIntent = pm.getLaunchIntentForPackage(pkg);
            if (launchIntent != null) {
                tvProgress.setText("IP скопирован! Запуск движка для " + ник + "...");
                Toast.makeText(this, "IP " + SERVER_IP + " скопирован в буфер!", Toast.LENGTH_LONG).show();
                startActivity(launchIntent);
                return;
            }
        }

        tvProgress.setText("Установите PojavLauncher или ZalithLauncher для запуска Java 1.21.4!");
        Toast.makeText(this, "Не найден PojavLauncher / ZalithLauncher на телефоне", Toast.LENGTH_LONG).show();
    }

    private void askAi() {
        String q = etAiInput.getText().toString().trim();
        Если (q.isEmpty()) вернуть;
        etAiInput.setText("");

        String low = q.toLowerCase();
        Строка ans;
        if (low.contains("fps") || low.contains("фпс") || low.contains("лаг")) {
            ans = "Для высокого FPS на телефоне:\n1) Выдели 2048–3072 МБ ОЗУ ползунком.\n2) Поставь прорисовку 6–8 чанков и рендер HolyGL4ES.";
        } else if (low.contains("команд") || low.contains("скуп") || low.contains("стат")) {
            ans = "Команды Mir-Time:\n• /buyer — скупщик ресурсов\n• /stats — статистика и Топ-10\n• /ah — аукцион | /bp — Боевой Пропуск";
        } else if (low.contains("донат") || low.contains("купить") || low.contains("сайт")) {
            ans="Сайт автодоната: https://mir-time.ru — привилегии от 9 ₽ навсегда!";
        } else {
            ans = "Спроси про FPS, команды (/buyer, /stats, /ah) или донат на mir-time.ru!";
        }

        tvAiChat.append("Вы: " + q + "\n🤖 MirTime AI: " + ans + "\n\n");
    }

    private void openUrl(String url) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
    }

    private void startPingLoop() {
        Handler handler = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            while (!isFinishing()) {
                try (Socket socket = new Socket()) {
                    long start = System.currentTimeMillis();
                    socket.connect(new InetSocketAddress(SERVER_IP, SERVER_PORT), 3000);
                    long ping = System.currentTimeMillis() - start;
                    handler.post(() -> {
                        tvServerStatus.setText("● Сервер ОНЛАЙН (" + ping + " мс)");
                        tvServerStatus.setTextColor(Color.parseColor("#00FF66"));
                    });
                } catch (Exception e) {
                    handler.post(() -> {
                        tvServerStatus.setText(" ● Сервер запускается / выключен");
                        tvServerStatus.setTextColor(Color.parseColor("#FF5555"));
                    });
                }
                try { Thread.sleep(10000); } catch (InterruptedException ignored) {}
            }
        }).start();
    }
}
