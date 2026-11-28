[Setup]
AppName=MirTime Launcher
AppVersion=2.0
AppPublisher=Mir-Time Project
AppPublisherURL=https://mir-time.ru
DefaultDirName={autopf}\MirTime Launcher
DefaultGroupName=MirTime Launcher
OutputDir=dist_installer
OutputBaseFilename=MirTimeLauncher-Setup
Compression=lzma2
SolidCompression=yes
WizardStyle=modern

[Tasks]
Name: "desktopicon"; Description: "Создать ярлык на Рабочем столе"; GroupDescription: "Дополнительные значки:"

[Files]
Source: "dist\MirTimeLauncher.exe"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\MirTime Launcher"; Filename: "{app}\MirTimeLauncher.exe"
Name: "{autodesktop}\MirTime Launcher"; Filename: "{app}\MirTimeLauncher.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\MirTimeLauncher.exe"; Description: "Запустить MirTime Launcher"; Flags: nowait postinstall skipifsilent
