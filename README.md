<p align="left">
  <img src="docs/assets/habitus-logo.svg" width="84" alt="Habitus logo" />
</p>

# Habitus

Rastreador pessoal de hábitos, metas e rotina para **Android**, construído do zero com foco em simplicidade, privacidade (*offline-first*), zero paywall e sincronização multi-dispositivo via **Google Drive**.

Inspirado na experiência do **[Hello Habit](https://hellohabit.com/)**, o Habitus evolui a proposta com identidade visual própria (**Neutral Graphite**), widgets nativos interativos em **Jetpack Glance** e arquitetura limpa em **Kotlin + Jetpack Compose**.

<p align="left">
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Jetpack%20Glance-Widgets-0F9D58?style=for-the-badge&logo=android&logoColor=white" alt="Jetpack Glance" />
  <img src="https://img.shields.io/badge/Room-SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white" alt="Room" />
  <img src="https://img.shields.io/badge/Health%20Connect-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Health Connect" />
  <img src="https://img.shields.io/badge/Google%20Drive-appDataFolder-4285F4?style=for-the-badge&logo=googledrive&logoColor=white" alt="Google Drive" />
  <img src="https://img.shields.io/badge/GitHub%20Actions-Release%20CI-2088FF?style=for-the-badge&logo=githubactions&logoColor=white" alt="GitHub Actions" />
</p>

---

## Funcionalidades

- **Hábitos & Metas Flexíveis:** suporte a hábitos de **contagem** (com passo customizável e unidades como `ml`, `min`, `páginas`, etc.) e hábitos de **abstinência (`Quit / Since`)** com contador ao vivo, marcos e histórico de resets. Metas por hora, dia, semana, mês ou ano, além de *Custom Views* por tags.
- **Widgets na Tela Inicial (Jetpack Glance):** 6 modelos configuráveis (`Compacto 2x1`, `Barra Heatmap 4x1`, `Card Heatmap 2x2+`, `Lista de Hábitos`, `Lista de Tarefas` e `Focus / Próximo Hábito`), com registro direto em segundo plano, *heatmaps* nítidos em `Bitmap`, temas (`Automático`, `Escuro`, `Claro`, `Translúcido`) e atualização automática à meia-noite.
- **Detalhes, Gráficos & Relatórios:** calendário mensal para lançamentos retroativos, gráfico de linhas com médias dinâmicas, histórico editável e *heatmaps* semanais, mensais e anuais com cálculo de sequências (*streaks*).
- **Tarefas, Diário & Agenda:** tarefas avulsas ou recorrentes (diárias/semanais/mensais), diário com notas vinculadas a hábitos, lembretes locais com soneca e grade de agenda.
- **Temporizador Integrado:** modos *Countdown* e *Stopwatch* com voltas (*laps*), notificação de conclusão e registro automático na unidade correta do hábito em foco.
- **Privacidade & Sync:** 100% *offline-first* com banco local Room, bloqueio biométrico opcional, backup/restore em JSON e sincronização incremental via Google Drive (`appDataFolder`).
- **Idiomas:** Português (BR) e Inglês.

---

## Build & Instalação

```powershell
# Rodar testes unitários e gerar APK debug
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon

# Instalar no aparelho conectado via ADB
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Os APKs assinados de release são gerados automaticamente pelo workflow [release.yml](.github/workflows/release.yml) a cada tag `v*` (`habitus-release-<tag>.apk` ou `habitus-prerelease-<tag>.apk`).
