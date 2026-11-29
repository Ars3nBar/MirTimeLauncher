import os
import sys
import json
import time
import uuid
import base64
import socket
import threading
import subprocess
import webbrowser
import psutil
import customtkinter as ctk
import minecraft_launcher_lib as mclib

ctk.set_appearance_mode("dark")
ctk.set_default_color_theme("blue")

APP_TITLE = "MIR-TIME LAUNCHER • OFFICIAL CLIENT"
MC_VERSION = "1.21.4"
SERVER_IP = "mc.mir-time.ru"
SERVER_PORT = 25565
SITE_URL = "https://mir-time.ru"
VK_URL = "https://vk.ru"
DS_URL = "https://discord.gg"
TG_URL = "https://t.me"

# Сюда можно вставить прямую ссылку на архив сборки/ресурспака в формате Base64
ENCODED_PACK_URL = ""

GAME_DIR = os.path.join(os.getenv("APPDATA", os.path.expanduser("~")), ".mirtime")
CONFIG_PATH = os.path.join(GAME_DIR, "launcher_config.json")


class MirTimeLauncher(ctk.CTk):
    def __init__(self):
        super().__init__()

        self.title(APP_TITLE)
        self.geometry("1180x720")
        self.minsize(980, 620)
        self.configure(fg_color="#090D16")

        os.makedirs(GAME_DIR, exist_ok=True)
        self.cfg = self.load_config()
        self.is_launching = False

        self.grid_columnconfigure(0, weight=0)
        self.grid_columnconfigure(1, weight=1)
        self.grid_rowconfigure(0, weight=1)

        self.build_sidebar()
        self.build_pages()
        self.select_tab("play")

        threading.Thread(target=self.ping_server_loop, daemon=True).start()

    def load_config(self):
        default = {
            "username": "Player",
            "ram_mb": 4096,
            "fullscreen_game": False,
            "auto_connect": True,
            "use_fabric": True
        }
        if os.path.exists(CONFIG_PATH):
            try:
                with open(CONFIG_PATH, "r", encoding="utf-8") as f:
                    data = json.load(f)
                    default.update(data)
            except Exception:
                pass
        return default

    def save_config(self):
        try:
            with open(CONFIG_PATH, "w", encoding="utf-8") as f:
                json.dump(self.cfg, f, ensure_ascii=False, indent=2)
        except Exception:
            pass

    def build_sidebar(self):
        self.sidebar = ctk.CTkFrame(self, width=250, corner_radius=0, fg_color="#0D1322")
        self.sidebar.grid(row=0, column=0, sticky="nsew")
        self.sidebar.grid_rowconfigure(6, weight=1)

        logo = ctk.CTkLabel(
            self.sidebar,
            text="⚡ MIR-TIME",
            font=ctk.CTkFont(family="Segoe UI", size=26, weight="bold"),
            text_color="#00E5FF"
        )
        logo.grid(row=0, column=0, padx=24, pady=(28, 4), sticky="w")

        sub = ctk.CTkLabel(
            self.sidebar,
            text="ANARCHY • JAVA 1.21.4+",
            font=ctk.CTkFont(family="Segoe UI", size=11, weight="bold"),
            text_color="#4E658A"
        )
        sub.grid(row=1, column=0, padx=24, pady=(0, 24), sticky="w")

        self.nav_buttons = {}
        tabs = [
            ("play", "🎮   Играть"),
            ("ai", "🤖   ИИ-Ассистент"),
            ("settings", "⚙   Настройки ОЗУ"),
            ("rules", "📜   Правила и Ссылки")
        ]
        for idx, (key, label) in enumerate(tabs, start=2):
            btn = ctk.CTkButton(
                self.sidebar,
                text=label,
                height=44,
                corner_radius=10,
                anchor="w",
                font=ctk.CTkFont(family="Segoe UI", size=14, weight="bold"),
                fg_color="transparent",
                text_color="#B0C4DE",
                hover_color="#16213A",
                command=lambda k=key: self.select_tab(k)
            )
            btn.grid(row=idx, column=0, padx=16, pady=6, sticky="ew")
            self.nav_buttons[key] = btn

        status_card = ctk.CTkFrame(self.sidebar, corner_radius=12, fg_color="#11192C")
        status_card.grid(row=7, column=0, padx=16, pady=16, sticky="ew")

        self.lbl_server_status = ctk.CTkLabel(
            status_card,
            text="● Проверка сервера...",
            font=ctk.CTkFont(size=12, weight="bold"),
            text_color="#FFD700"
        )
        self.lbl_server_status.pack(anchor="w", padx=14, pady=(10, 2))

        self.lbl_server_ip = ctk.CTkLabel(
            status_card,
            text=f"IP: {SERVER_IP}",
            font=ctk.CTkFont(size=11),
            text_color="#8FA8C8"
        )
        self.lbl_server_ip.pack(anchor="w", padx=14, pady=(0, 10))

        btn_fs = ctk.CTkButton(
            self.sidebar,
            text="⛶  На весь экран",
            height=34,
            corner_radius=8,
            fg_color="#152038",
            hover_color="#1E2E50",
            text_color="#00E5FF",
            font=ctk.CTkFont(size=12, weight="bold"),
            command=self.toggle_window_fullscreen
        )
        btn_fs.grid(row=8, column=0, padx=16, pady=(0, 20), sticky="ew")

    def toggle_window_fullscreen(self):
        is_fs = self.attributes("-fullscreen")
        self.attributes("-fullscreen", not is_fs)

    def build_pages(self):
        self.pages = {}

        # === СТРАНИЦА 1: ИГРАТЬ ===
        p_play = ctk.CTkFrame(self, corner_radius=0, fg_color="#090D16")
        p_play.grid_columnconfigure(0, weight=1)
        p_play.grid_rowconfigure(1, weight=1)
        self.pages["play"] = p_play

        hero = ctk.CTkFrame(p_play, corner_radius=16, fg_color="#0F172A", border_width=1, border_color="#1E2D4A")
        hero.grid(row=0, column=0, padx=30, pady=(28, 18), sticky="ew")

        ctk.CTkLabel(
            hero,
            text="ДОБРО ПОЖАЛОВАТЬ НА MIR-TIME ANARCHY",
            font=ctk.CTkFont(size=22, weight="bold"),
            text_color="#FFFFFF"
        ).pack(anchor="w", padx=24, pady=(20, 6))

        ctk.CTkLabel(
            hero,
            text="• Кастомные предметы, талисманы и скупщик 24/7  • Умная защита MT-AI v4.0  • Честная анархия без лагов",
            font=ctk.CTkFont(size=13),
            text_color="#94A3B8"
        ).pack(anchor="w", padx=24, pady=(0, 18))

        news = ctk.CTkFrame(p_play, corner_radius=16, fg_color="#0D1322", border_width=1, border_color="#18243C")
        news.grid(row=1, column=0, padx=30, pady=8, sticky="nsew")

        ctk.CTkLabel(
            news,
            text="🔥 АКТУАЛЬНОЕ ОБНОВЛЕНИЕ СЕЗОНА:",
            font=ctk.CTkFont(size=15, weight="bold"),
            text_color="#00E5FF"
        ).pack(anchor="w", padx=22, pady=(18, 8))

        news_text = (
            "1. Скупщик (/buyer) обновлён: добавлены 48 статичных ресурсов шахты и точечная авто-скупка.\n"
            "2. На сайте don.mir-time.ru снижены цены в 3–4 раза — привилегии от 9 ₽ навсегда!\n"
            "3. Запущена новая система статистики (/stats) и Топ-10 лучших PvP-игроков сервера.\n"
            "4. Встроенный ИИ-ассистент в лаунчере поможет настроить FPS и ответит на любой вопрос."
        )
        ctk.CTkLabel(
            news,
            text=news_text,
            justify="left",
            font=ctk.CTkFont(size=13),
            text_color="#CBD5E1"
        ).pack(anchor="w", padx=22, pady=6)

        bottom = ctk.CTkFrame(p_play, corner_radius=16, fg_color="#0F172A", border_width=1, border_color="#1E2D4A")
        bottom.grid(row=2, column=0, padx=30, pady=(18, 28), sticky="ew")
        bottom.grid_columnconfigure(1, weight=1)

        self.entry_nick = ctk.CTkEntry(
            bottom,
            width=230,
            height=48,
            corner_radius=10,
            placeholder_text="Ваш игровой ник",
            font=ctk.CTkFont(size=15, weight="bold"),
            fg_color="#090D16",
            border_color="#0055FF"
        )
        self.entry_nick.insert(0, self.cfg.get("username", "Player"))
        self.entry_nick.grid(row=0, column=0, padx=(20, 16), pady=20)

        prog_box = ctk.CTkFrame(bottom, fg_color="transparent")
        prog_box.grid(row=0, column=1, padx=8, pady=16, sticky="ew")
        prog_box.grid_columnconfigure(0, weight=1)

        self.lbl_progress = ctk.CTkLabel(
            prog_box,
            text="Готов к быстрому запуску Minecraft 1.21.4",
            font=ctk.CTkFont(size=12, weight="bold"),
            text_color="#00E5FF"
        )
        self.lbl_progress.grid(row=0, column=0, sticky="w", pady=(0, 6))

        self.progress_bar = ctk.CTkProgressBar(prog_box, height=12, corner_radius=6, progress_color="#00FF66")
        self.progress_bar.set(0)
        self.progress_bar.grid(row=1, column=0, sticky="ew")

        self.btn_play = ctk.CTkButton(
            bottom,
            text="▶  ИГРАТЬ",
            width=210,
            height=52,
            corner_radius=12,
            font=ctk.CTkFont(size=17, weight="bold"),
            fg_color="#0055FF",
            hover_color="#0044CC",
            text_color="#FFFFFF",
            command=self.start_launch_thread
        )
        self.btn_play.grid(row=0, column=2, padx=(16, 20), pady=20)

        # === СТРАНИЦА 2: ИИ-АССИСТЕНТ ===
        p_ai = ctk.CTkFrame(self, corner_radius=0, fg_color="#090D16")
        p_ai.grid_columnconfigure(0, weight=1)
        p_ai.grid_rowconfigure(1, weight=1)
        self.pages["ai"] = p_ai

        ctk.CTkLabel(
            p_ai,
            text="🤖 MIR-TIME AI ASSISTANT — Умный помощник игрока",
            font=ctk.CTkFont(size=20, weight="bold"),
            text_color="#00E5FF"
        ).grid(row=0, column=0, padx=30, pady=(26, 12), sticky="w")

        self.ai_chat_box = ctk.CTkTextbox(
            p_ai,
            corner_radius=14,
            fg_color="#0D1322",
            text_color="#E2E8F0",
            font=ctk.CTkFont(size=13),
            wrap="word"
        )
        self.ai_chat_box.grid(row=1, column=0, padx=30, pady=8, sticky="nsew")
        self.ai_chat_box.insert("end", "🤖 MirTime AI: Привет! Я встроенный ассистент сервера Mir-Time.\nСпроси меня о чём угодно: про команды (/buyer, /stats, /bp), повышение FPS, вылеты или донат!\n\n")
        self.ai_chat_box.configure(state="disabled")

        quick_ai = ctk.CTkFrame(p_ai, fg_color="transparent")
        quick_ai.grid(row=2, column=0, padx=30, pady=(6, 4), sticky="ew")
        for q in ["Как поднять FPS?", "Команды сервера", "Как работает скупщик?", "Где купить донат?"]:
            ctk.CTkButton(
                quick_ai,
                text=q,
                height=30,
                corner_radius=8,
                fg_color="#152038",
                hover_color="#1F3054",
                font=ctk.CTkFont(size=12),
                command=lambda text=q: self.ask_ai(text)
            ).pack(side="left", padx=(0, 8))

        ai_input_row = ctk.CTkFrame(p_ai, fg_color="transparent")
        ai_input_row.grid(row=3, column=0, padx=30, pady=(8, 26), sticky="ew")
        ai_input_row.grid_columnconfigure(0, weight=1)

        self.entry_ai = ctk.CTkEntry(
            ai_input_row,
            height=44,
            corner_radius=10,
            placeholder_text="Напишите вопрос ИИ-ассистенту..."
        )
        self.entry_ai.grid(row=0, column=0, padx=(0, 12), sticky="ew")
        self.entry_ai.bind("<Return>", lambda e: self.ask_ai(self.entry_ai.get()))

        ctk.CTkButton(
            ai_input_row,
            text="Спросить",
            width=130,
            height=44,
            corner_radius=10,
            fg_color="#0055FF",
            font=ctk.CTkFont(size=14, weight="bold"),
            command=lambda: self.ask_ai(self.entry_ai.get())
        ).grid(row=0, column=1)

        # === СТРАНИЦА 3: НАСТРОЙКИ ===
        p_set = ctk.CTkFrame(self, corner_radius=0, fg_color="#090D16")
        p_set.grid_columnconfigure(0, weight=1)
        self.pages["settings"] = p_set

        ctk.CTkLabel(
            p_set,
            text="⚙ НАСТРОЙКИ КЛИЕНТА И ОПТИМИЗАЦИЯ",
            font=ctk.CTkFont(size=20, weight="bold"),
            text_color="#00E5FF"
        ).grid(row=0, column=0, padx=30, pady=(26, 18), sticky="w")

        card_ram = ctk.CTkFrame(p_set, corner_radius=14, fg_color="#0D1322")
        card_ram.grid(row=1, column=0, padx=30, pady=8, sticky="ew")

        total_ram = max(4096, int(psutil.virtual_memory().total / (1024 * 1024)))
        max_slider = min(16384, total_ram)

        self.lbl_ram = ctk.CTkLabel(
            card_ram,
            text=f"Выделено оперативной памяти (RAM): {self.cfg['ram_mb']} МБ",
            font=ctk.CTkFont(size=14, weight="bold")
        )
        self.lbl_ram.pack(anchor="w", padx=20, pady=(16, 8))

        self.slider_ram = ctk.CTkSlider(
            card_ram,
            from_=2048,
            to=max_slider,
            number_of_steps=(max_slider - 2048) // 512,
            command=self.on_ram_change
        )
        self.slider_ram.set(min(max_slider, self.cfg["ram_mb"]))
        self.slider_ram.pack(fill="x", padx=20, pady=(0, 18))

        self.sw_fabric = ctk.CTkSwitch(
            p_set,
            text="Запускать оптимизированный профиль Fabric 1.21.4 (если установлен)",
            font=ctk.CTkFont(size=13),
            command=self.save_switches
        )
        if self.cfg.get("use_fabric", True): self.sw_fabric.select()
        self.sw_fabric.grid(row=2, column=0, padx=30, pady=10, sticky="w")

        self.sw_autoconnect = ctk.CTkSwitch(
            p_set,
            text=f"Автоматически подключаться к серверу {SERVER_IP} при запуске",
            font=ctk.CTkFont(size=13),
            command=self.save_switches
        )
        if self.cfg.get("auto_connect", True): self.sw_autoconnect.select()
        self.sw_autoconnect.grid(row=3, column=0, padx=30, pady=10, sticky="w")

        self.sw_fs = ctk.CTkSwitch(
            p_set,
            text="Запускать Minecraft в полноэкранном режиме",
            font=ctk.CTkFont(size=13),
            command=self.save_switches
        )
        if self.cfg.get("fullscreen_game", False): self.sw_fs.select()
        self.sw_fs.grid(row=4, column=0, padx=30, pady=10, sticky="w")

        ctk.CTkButton(
            p_set,
            text="📂  Открыть папку клиента (.mirtime)",
            width=260,
            height=42,
            corner_radius=10,
            fg_color="#152038",
            hover_color="#1E2E50",
            command=lambda: subprocess.Popen(f'explorer "{GAME_DIR}"')
        ).grid(row=5, column=0, padx=30, pady=24, sticky="w")

        # === СТРАНИЦА 4: ПРАВИЛА И ССЫЛКИ ===
        p_rules = ctk.CTkFrame(self, corner_radius=0, fg_color="#090D16")
        p_rules.grid_columnconfigure(0, weight=1)
        self.pages["rules"] = p_rules

        ctk.CTkLabel(
            p_rules,
            text="📜 ОФИЦИАЛЬНЫЕ РЕСУРСЫ ПРОЕКТА MIR-TIME",
            font=ctk.CTkFont(size=20, weight="bold"),
            text_color="#00E5FF"
        ).grid(row=0, column=0, padx=30, pady=(26, 18), sticky="w")

        links = [
            ("🛒  Сайт автодоната (don.mir-time.ru)", SITE_URL, "#00C853"),
            ("💬  Группа ВКонтакте (vk.ru/club241998844)", VK_URL, "#0055FF"),
            ("🎧  Официальный Discord-сервер", DS_URL, "#5865F2"),
            ("✈  Telegram-канал новостей", TG_URL, "#0088CC")
        ]
        for idx, (text, url, col) in enumerate(links, start=1):
            ctk.CTkButton(
                p_rules,
                text=text,
                height=48,
                corner_radius=12,
                fg_color=col,
                font=ctk.CTkFont(size=14, weight="bold"),
                command=lambda u=url: webbrowser.open(u)
            ).grid(row=idx, column=0, padx=30, pady=8, sticky="ew")

    def select_tab(self, key):
        for k, frame in self.pages.items():
            if k == key:
                frame.grid(row=0, column=1, sticky="nsew")
                self.nav_buttons[k].configure(fg_color="#0055FF", text_color="#FFFFFF")
            else:
                frame.grid_forget()
                self.nav_buttons[k].configure(fg_color="transparent", text_color="#B0C4DE")

    def on_ram_change(self, val):
        mb = int(val)
        self.cfg["ram_mb"] = mb
        self.lbl_ram.configure(text=f"Выделено оперативной памяти (RAM): {mb} МБ")
        self.save_config()

    def save_switches(self):
        self.cfg["use_fabric"] = bool(self.sw_fabric.get())
        self.cfg["auto_connect"] = bool(self.sw_autoconnect.get())
        self.cfg["fullscreen_game"] = bool(self.sw_fs.get())
        self.save_config()

    def ask_ai(self, question):
        q = question.strip()
        if not q:
            return
        self.entry_ai.delete(0, "end")
        self.ai_chat_box.configure(state="normal")
        self.ai_chat_box.insert("end", f"Вы: {q}\n")

        low = q.lower()
        if "fps" in low or "фпс" in low or "лаг" in low:
            ans = (
                "Для максимального FPS на Mir-Time:\n"
                "1) Выдели 4096–6144 МБ ОЗУ во вкладке «Настройки ОЗУ».\n"
                "2) В настройках графики поставь прорисовку 8–10 чанков и отключи мягкое освещение.\n"
                "3) Используй профиль Fabric с Sodium."
            )
        elif "команд" in low or "скуп" in low or "стат" in low:
            ans = (
                "Основные команды сервера Mir-Time:\n"
                "• /buyer — скупщик ресурсов (48 статичных товаров шахты + динамическая биржа + автоскупка на Shift+ЛКМ)\n"
                "• /stats — твоя статистика (киллы, смерти, K/D, блоки, время) и Топ-10\n"
                "• /ah — аукцион игроков  |  /bp — Боевой Пропуск  |  /donate — привилегии"
            )
        elif "донат" in low or "купить" in low or "сайт" in low:
            ans = (
                "Официальный магазин автодоната: https://mir-time.ru\n"
                "Привилегии начинаются от 9 ₽ (выдаются автоматически за 1 минуту после оплаты)."
            )
        elif "краш" in low or "вылет" in low or "ошиб" in low:
            ans = (
                "Если игра вылетает при запуске:\n"
                "1) Проверь, что выделено не больше ОЗУ, чем свободно на ПК (оптимально 4096 МБ).\n"
                "2) Открой папку клиента во вкладке «Настройки» и удали конфликтующие сторонние моды."
            )
        else:
            ans = (
                "Я готов помочь по серверу Mir-Time! Напиши подробнее, что тебя интересует: "
                "настройка FPS, команды (/buyer, /stats, /ah), правила проверок или покупка привилегий на don.mir-time.ru."
            )

        self.ai_chat_box.insert("end", f"🤖 MirTime AI: {ans}\n\n")
        self.ai_chat_box.see("end")
        self.ai_chat_box.configure(state="disabled")

    def ping_server_loop(self):
        while True:
            try:
                start = time.time()
                with socket.create_connection((SERVER_IP, SERVER_PORT), timeout=3) as s:
                    ping_ms = int((time.time() - start) * 1000)
                self.after(0, lambda ms=ping_ms: self.lbl_server_status.configure(
                    text=f"● Сервер ОНЛАЙН ({ms} мс)", text_color="#00FF66"
                ))
            except Exception:
                self.after(0, lambda: self.lbl_server_status.configure(
                    text="● Сервер запускается / оффлайн", text_color="#FF5555"
                ))
            time.sleep(10)

    def start_launch_thread(self):
        if self.is_launching:
            return
        nick = self.entry_nick.get().strip() or "Player"
        self.cfg["username"] = nick
        self.save_config()

        self.is_launching = True
        self.btn_play.configure(state="disabled", text="ЗАГРУЗКА...")
        threading.Thread(target=self.install_and_run, args=(nick,), daemon=True).start()

    def install_and_run(self, username):
        try:
            state = {"max": 1}

            def set_status(text):
                self.after(0, lambda t=text: self.lbl_progress.configure(text=t, text_color="#00E5FF"))

            def set_max(m):
                state["max"] = max(1, m)

            def set_progress(p):
                val = min(1.0, p / state["max"])
                self.after(0, lambda v=val: self.progress_bar.set(v))

            callback = {
                "setStatus": set_status,
                "setProgress": set_progress,
                "setMax": set_max
            }

            target_version = MC_VERSION
            if self.cfg.get("use_fabric", True):
                set_status("Проверка Fabric Loader 1.21.4...")
                try:
                    mclib.fabric.install_fabric(MC_VERSION, GAME_DIR, callback=callback)
                    for v in mclib.utils.get_installed_versions(GAME_DIR):
                        if "fabric-loader" in v.get("id", "") and MC_VERSION in v.get("id", ""):
                            target_version = v.get("id")
                            break
                except Exception:
                    set_status("Установка ванильной версии 1.21.4...")
                    mclib.install.install_minecraft_version(MC_VERSION, GAME_DIR, callback=callback)
            else:
                set_status("Проверка файлов Minecraft 1.21.4...")
                mclib.install.install_minecraft_version(MC_VERSION, GAME_DIR, callback=callback)

            set_status("Запуск клиента Mir-Time...")
            self.after(0, lambda: self.progress_bar.set(1.0))

            ram = self.cfg.get("ram_mb", 4096)
            offline_uuid = str(uuid.uuid3(uuid.NAMESPACE_DNS, f"OfflinePlayer:{username}"))

            java_exe = mclib.runtime.get_executable_path("java-runtime-delta", GAME_DIR)
            if not java_exe or not os.path.exists(java_exe):
                java_exe = "java"

            options = {
                "username": username,
                "uuid": offline_uuid,
                "token": offline_uuid.replace("-", ""),
                "executablePath": java_exe,
                "jvmArguments": [
                    f"-Xmx{ram}M",
                    f"-Xms{min(2048, ram)}M",
                    "-XX:+UseG1GC",
                    "-XX:+UnlockExperimentalVMOptions"
                ]
            }

            cmd = mclib.command.get_minecraft_command(target_version, GAME_DIR, options)

            if self.cfg.get("auto_connect", True):
                cmd.extend(["--quickPlayMultiplayer", f"{SERVER_IP}:{SERVER_PORT}"])

            if self.cfg.get("fullscreen_game", False):
                cmd.append("--fullscreen")

            log_path = os.path.join(GAME_DIR, "last_launch.log")
            log_file = open(log_path, "w", encoding="utf-8")
            creation_flags = subprocess.CREATE_NO_WINDOW if os.name == "nt" else 0
            subprocess.Popen(cmd, cwd=GAME_DIR, stdout=log_file, stderr=subprocess.STDOUT, creationflags=creation_flags)

            set_status("Игра запущена! Приятной игры на Mir-Time!")
        except Exception as ex:
            self.after(0, lambda err=str(ex): self.lbl_progress.configure(text=f"Ошибка: {err[:60]}", text_color="#FF5555"))
        finally:
            self.is_launching = False
            self.after(0, lambda: self.btn_play.configure(state="normal", text="▶  ИГРАТЬ"))


if __name__ == "__main__":
    app = MirTimeLauncher()
    app.mainloop()
