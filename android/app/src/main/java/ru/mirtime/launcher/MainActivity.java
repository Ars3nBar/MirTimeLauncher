package ru.mirtime.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String SERVER_IP = "mc.mir-time.ru";
    private static final int SERVER_PORT = 25565;
    private static final String ENCODED_PACK_URL = "";

    private static final String SITE_URL = "https://mir-time.ru";
    private static final String VK_URL = "https://vk.ru";
    private static final String DS_URL = "https://discord.gg";
    private static final String TG_URL = "https://t.me";

    private TextView tvServerStatus, tvRamLabel, tvProgressStatus, tvAiChat;
    private EditText etUsername, etAiQuestion;
    private SeekBar seekRam;
    private CheckBox cbAutoConnect;
    private ProgressBar progressLaunch;
    private Button btnPlay, btnTabPlay, btnTabAi, btnTabLinks;
    private ScrollView pagePlay, scrollAiChat;
    private LinearLayout pageAi, pageLinks;

    private SharedPreferences prefs;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private int selectedRamMb = 3072;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            String err = Log.getStackTraceString(throwable);
            mainHandler.post(() -> {
                try {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Ошибка Mir-Time")
                            .setMessage(err)
                            .setPositiveButton("Копировать", (d, w) -> copyText("Crash", err))
                            .show();
                } catch (Exception ignored) {}
            });
        });

        try {
            setContentView(R.layout.activity_main);
            prefs = getSharedPreferences("mirtime_prefs", MODE_PRIVATE);
            initViews();
            loadSettings();
            setupListeners();
            startPingLoop();
        } catch (Throwable e) {
            Toast.makeText(this, "Ошибка запуска: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void initViews() {
        tvServerStatus = findViewById(R.id.tvServerStatus);
        tvRamLabel = findViewById(R.id.tvRamLabel);
        tvProgressStatus = findViewById(R.id.tvProgressStatus);
        tvAiChat = findViewById(R.id.tvAiChat);

        etUsername = findViewById(R.id.etUsername);
        etAiQuestion = findViewById(R.id.etAiQuestion);
        seekRam = findViewById(R.id.seekRam);
        cbAutoConnect = findViewById(R.id.cbAutoConnect);
        progressLaunch = findViewById(R.id.progressLaunch);

        btnPlay = findViewById(R.id.btnPlay);
        btnTabPlay = findViewById(R.id.btnTabPlay);
        btnTabAi = findViewById(R.id.btnTabAi);
        btnTabLinks = findViewById(R.id.btnTabLinks);

        pagePlay = findViewById(R.id.pagePlay);
        pageAi = findViewById(R.id.pageAi);
        pageLinks = findViewById(R.id.pageLinks);
        scrollAiChat = findViewById(R.id.scrollAiChat);
    }

    private void loadSettings() {
        String savedNick = prefs.getString("username", "Player");
        selectedRamMb = prefs.getInt("ram_mb", 3072);
        boolean autoConnect = prefs.getBoolean("auto_connect", true);

        if (etUsername != null) etUsername.setText(savedNick);
        if (cbAutoConnect != null) cbAutoConnect.setChecked(autoConnect);
        if (seekRam != null) seekRam.setProgress(Math.max(0, selectedRamMb - 1024));
        if (tvRamLabel != null) tvRamLabel.setText("Выделено ОЗУ: " + selectedRamMb + " МБ");
    }

    private void saveSettings() {
        String nick = (etUsername != null) ? etUsername.getText().toString().trim() : "Player";
        if (nick.isEmpty()) nick = "Player";
        prefs.edit()
                .putString("username", nick)
                .putInt("ram_mb", selectedRamMb)
                .putBoolean("auto_connect", cbAutoConnect != null && cbAutoConnect.isChecked())
                .apply();
    }
    private void setupListeners() {
        if (btnTabPlay != null) btnTabPlay.setOnClickListener(v -> selectTab(0));
        if (btnTabAi != null) btnTabAi.setOnClickListener(v -> selectTab(1));
        if (btnTabLinks != null) btnTabLinks.setOnClickListener(v -> selectTab(2));

        if (seekRam != null) {
            seekRam.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    selectedRamMb = 1024 + (progress / 256) * 256;
                    if (tvRamLabel != null) tvRamLabel.setText("Выделено ОЗУ: " + selectedRamMb + " МБ");
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    saveSettings();
                }
            });
        }

        if (cbAutoConnect != null) {
            cbAutoConnect.setOnCheckedChangeListener((buttonView, isChecked) -> saveSettings());
        }

        if (btnPlay != null) btnPlay.setOnClickListener(v -> startLaunchProcess());

        View btnQuickFps = findViewById(R.id.btnQuickFps);
        if (btnQuickFps != null) btnQuickFps.setOnClickListener(v -> askAi("Как поднять FPS?"));

        View btnQuickCmd = findViewById(R.id.btnQuickCmd);
        if (btnQuickCmd != null) btnQuickCmd.setOnClickListener(v -> askAi("Команды сервера"));

        View btnSendAi = findViewById(R.id.btnSendAi);
        if (btnSendAi != null) {
            btnSendAi.setOnClickListener(v -> {
                if (etAiQuestion != null) {
                    String q = etAiQuestion.getText().toString();
                    etAiQuestion.setText("");
                    askAi(q);
                }
            });
        }

        View btnLinkSite = findViewById(R.id.btnLinkSite);
        if (btnLinkSite != null) btnLinkSite.setOnClickListener(v -> openUrl(SITE_URL));

        View btnLinkVk = findViewById(R.id.btnLinkVk);
        if (btnLinkVk != null) btnLinkVk.setOnClickListener(v -> openUrl(VK_URL));

        View btnLinkDs = findViewById(R.id.btnLinkDs);
        if (btnLinkDs != null) btnLinkDs.setOnClickListener(v -> openUrl(DS_URL));

        View btnLinkTg = findViewById(R.id.btnLinkTg);
        if (btnLinkTg != null) btnLinkTg.setOnClickListener(v -> openUrl(TG_URL));
    }

    private void selectTab(int index) {
        if (pagePlay != null) pagePlay.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        if (pageAi != null) pageAi.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        if (pageLinks != null) pageLinks.setVisibility(index == 2 ? View.VISIBLE : View.GONE);

        if (btnTabPlay != null) btnTabPlay.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(index == 0 ? "#0055FF" : "#152038")));
        if (btnTabAi != null) btnTabAi.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(index == 1 ? "#0055FF" : "#152038")));
        if (btnTabLinks != null) btnTabLinks.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(index == 2 ? "#0055FF" : "#152038")));
    }

    public static String decodeBase64Url(String encoded) {
        if (encoded == null || encoded.trim().isEmpty()) return "";
        try {
            byte[] data = Base64.decode(encoded.trim(), Base64.DEFAULT);
            return new String(data, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    private void startLaunchProcess() {
        saveSettings();
        String nick = (etUsername != null) ? etUsername.getText().toString().trim() : "Player";
        if (nick.isEmpty()) nick = "Player";

        if (btnPlay != null) {
            btnPlay.setEnabled(false);
            btnPlay.setText("ПОДГОТОВКА...");
        }
        if (progressLaunch != null) progressLaunch.setProgress(25);
        if (tvProgressStatus != null) tvProgressStatus.setText("Проверка профиля " + nick + " и ресурсов Mir-Time...");

        copyText("MirTime IP", SERVER_IP);

        executor.execute(() -> {
            try {
                String packUrl = decodeBase64Url(ENCODED_PACK_URL);
                if (!packUrl.isEmpty()) {
                    mainHandler.post(() -> {
                        if (progressLaunch != null) progressLaunch.setProgress(60);
                        if (tvProgressStatus != null) tvProgressStatus.setText("Синхронизация пакетов ресурсов...");
                    });
                }
                Thread.sleep(500);

                mainHandler.post(() -> {
                    if (progressLaunch != null) progressLaunch.setProgress(100);
                    if (tvProgressStatus != null) tvProgressStatus.setText("IP " + SERVER_IP + " скопирован! Запуск клиента...");
                    launchJavaEngine();
                    if (btnPlay != null) {
                        btnPlay.setEnabled(true);
                        btnPlay.setText("▶  ИГРАТЬ");
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (tvProgressStatus != null) tvProgressStatus.setText("Ошибка: " + e.getMessage());
                    if (btnPlay != null) {
                        btnPlay.setEnabled(true);
                        btnPlay.setText("▶  ИГРАТЬ");
                    }
                });
            }
        });
    }

    private void launchJavaEngine() {
        String[] packages = {
                "net.kdt.pojavlaunch",
                "net.kdt.pojavlaunch.debug",
                "com.movtery.zalithlauncher"
        };

        PackageManager pm = getPackageManager();
        for (String pkg : packages) {
            Intent launchIntent = pm.getLaunchIntentForPackage(pkg);
            if (launchIntent != null) {
                Toast.makeText(this, "Запуск Mir-Time! IP сервера скопирован в буфер обмена.", Toast.LENGTH_LONG).show();
                startActivity(launchIntent);
                return;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Требуется Java-ядро для Android")
                .setMessage("Чтобы запускать Minecraft Java Edition 1.21.4 на телефоне, установите PojavLauncher или Zalith Launcher. IP сервера (" + SERVER_IP + ") уже скопирован!")
                .setPositiveButton("Скачать ядро (GitHub)", (d, w) -> openUrl("https://github.com"))
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private void askAi(String question) {
        String q = question.trim();
        if (q.isEmpty() || tvAiChat == null) return;

        tvAiChat.append("Вы: " + q + "\n");
        String low = q.toLowerCase();
        String ans;

        if (low.contains("fps") || low.contains("фпс") || low.contains("лаг")) {
            ans = "Для максимального FPS на телефоне:\n1) Выдели 2048–3072 МБ ОЗУ ползунком во вкладке «Играть».\n2) Поставь прорисовку 6–8 чанков и используй Sodium.";
        } else if (low.contains("команд") || low.contains("скуп") || low.contains("стат")) {
            ans = "Основные команды Mir-Time:\n• /buyer — скупщик ресурсов (48 товаров + авто-скупка)\n• /stats — статистика и Топ-10 PvP\n• /ah — аукцион | /bp — Боевой Пропуск | /donate — привилегии";
        } else if (low.contains("донат") || low.contains("сайт")) {
            ans = "Магазин автодоната: https://mir-time.ru — привилегии от 9 ₽ навсегда.";
        } else {
            ans = "Готов помочь по серверу Mir-Time! Спроси про команды (/buyer, /stats, /ah), FPS или донат.";
        }

        tvAiChat.append("🤖 MirTime AI: " + ans + "\n\n");
        if (scrollAiChat != null) scrollAiChat.post(() -> scrollAiChat.fullScroll(View.FOCUS_DOWN));
    }

    private void startPingLoop() {
        executor.execute(() -> {
            while (!isFinishing()) {
                try (Socket socket = new Socket()) {
                    long start = System.currentTimeMillis();
                    socket.connect(new InetSocketAddress(SERVER_IP, SERVER_PORT), 3000);
                    long ping = System.currentTimeMillis() - start;
                    mainHandler.post(() -> {
                        if (tvServerStatus != null) {
                            tvServerStatus.setText("● ОНЛАЙН (" + ping + " мс)");
                            tvServerStatus.setTextColor(Color.parseColor("#00FF66"));
                        }
                    });
                } catch (Exception e) {
                    mainHandler.post(() -> {
                        if (tvServerStatus != null) {
                            tvServerStatus.setText("● Оффлайн");
                            tvServerStatus.setTextColor(Color.parseColor("#FF5555"));
                        }
                    });
                }
                try {
                    Thread.sleep(10000);
                } catch (InterruptedException ignored) {
                    break;
                }
            }
        });
    }

    private void copyText(String label, String text) {
        try {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText(label, text));
            }
        } catch (Exception ignored) {}
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show();
        }
    }
}
