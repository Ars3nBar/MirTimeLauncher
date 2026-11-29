package ru.mirtime.launcher;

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
    private static final String VK_URL = "https://vk.ru/club241998844";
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
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("mirtime_prefs", MODE_PRIVATE);
        initViews();
        loadSettings();
        setupListeners();
        startPingLoop();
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

        etUsername.setText(savedNick);
        cbAutoConnect.setChecked(autoConnect);
        seekRam.setProgress(Math.max(0, selectedRamMb - 1024));
        tvRamLabel.setText("Выделено ОЗУ: " + selectedRamMb + " МБ");
    }

    private void saveSettings() {
        String nick = etUsername.getText().toString().trim();
        if (nick.isEmpty()) nick = "Player";
        prefs.edit()
                .putString("username", nick)
                .putInt("ram_mb", selectedRamMb)
                .putBoolean("auto_connect", cbAutoConnect.isChecked())
                .apply();
    }

    private void setupListeners() {
        btnTabPlay.setOnClickListener(v -> selectTab(0));
        btnTabAi.setOnClickListener(v -> selectTab(1));
        btnTabLinks.setOnClickListener(v -> selectTab(2));

        seekRam.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                selectedRamMb = 1024 + (progress / 256) * 256;
                tvRamLabel.setText("Выделено ОЗУ: " + selectedRamMb + " МБ");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                saveSettings();
            }
        });

        cbAutoConnect.setOnCheckedChangeListener((buttonView, isChecked) -> saveSettings());

        btnPlay.setOnClickListener(v -> startLaunchProcess());

        findViewById(R.id.btnQuickFps).setOnClickListener(v -> askAi("Как поднять FPS?"));
        findViewById(R.id.btnQuickCmd).setOnClickListener(v -> askAi("Команды сервера"));
        findViewById(R.id.btnSendAi).setOnClickListener(v -> {
            String q = etAiQuestion.getText().toString();
            etAiQuestion.setText("");
            askAi(q);
        });

        findViewById(R.id.btnLinkSite).setOnClickListener(v -> openUrl(SITE_URL));
        findViewById(R.id.btnLinkVk).setOnClickListener(v -> openUrl(VK_URL));
        findViewById(R.id.btnLinkDs).setOnClickListener(v -> openUrl(DS_URL));
        findViewById(R.id.btnLinkTg).setOnClickListener(v -> openUrl(TG_URL));
    }

    private void selectTab(int index) {
        pagePlay.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        pageAi.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        pageLinks.setVisibility(index == 2 ? View.VISIBLE : View.GONE);

        btnTabPlay.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor(index == 0 ? "#0055FF" : "#152038")));
        btnTabAi.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor(index == 1 ? "#0055FF" : "#152038")));
        btnTabLinks.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor(index == 2 ? "#0055FF" : "#152038")));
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
        String nick = etUsername.getText().toString().trim();
        if (nick.isEmpty()) nick = "Player";

        btnPlay.setEnabled(false);
        btnPlay.setText("ПОДГОТОВКА...");
        progressLaunch.setProgress(25);
        tvProgressStatus.setText("Проверка профиля " + nick + " и ресурсов Mir-Time...");

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("MirTime IP", SERVER_IP));
        }

        executor.execute(() -> {
            try {
                String packUrl = decodeBase64Url(ENCODED_PACK_URL);
                if (!packUrl.isEmpty()) {
                    mainHandler.post(() -> {
                        progressLaunch.setProgress(60);
                        tvProgressStatus.setText("Синхронизация пакетов ресурсов...");
                    });
                }
                Thread.sleep(600);

                mainHandler.post(() -> {
                    progressLaunch.setProgress(100);
                    tvProgressStatus.setText("IP " + SERVER_IP + " скопирован! Запуск клиента...");
                    launchJavaEngine();
                    btnPlay.setEnabled(true);
                    btnPlay.setText("▶  ИГРАТЬ");
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    tvProgressStatus.setText("Ошибка: " + e.getMessage());
                    btnPlay.setEnabled(true);
                    btnPlay.setText("▶  ИГРАТЬ");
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
                .setPositiveButton("Скачать ядро (GitHub)", (d, w) -> openUrl("https://github.com/PojavLauncherTeam/PojavLauncher/releases"))
                .setNegativeButton("Закрыть", null)
                .show();
    }

    private void askAi(String question) {
        String q = question.trim();
        if (q.isEmpty()) return;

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
        scrollAiChat.post(() -> scrollAiChat.fullScroll(View.FOCUS_DOWN));
    }

    private void startPingLoop() {
        executor.execute(() -> {
            while (!isFinishing()) {
                try (Socket socket = new Socket()) {
                    long start = System.currentTimeMillis();
                    socket.connect(new InetSocketAddress(SERVER_IP, SERVER_PORT), 3000);
                    long ping = System.currentTimeMillis() - start;
                    mainHandler.post(() -> {
                        tvServerStatus.setText("● ОНЛАЙН (" + ping + " мс)");
                        tvServerStatus.setTextColor(Color.parseColor("#00FF66"));
                    });
                } catch (Exception e) {
                    mainHandler.post(() -> {
                        tvServerStatus.setText("● Оффлайн");
                        tvServerStatus.setTextColor(Color.parseColor("#FF5555"));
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

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show();
        }
    }
}
