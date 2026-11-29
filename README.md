# Habitus

Rastreador de hábitos e rotina para Android, offline-first, sem paywall e com sincronização no Google Drive.

<p align="left">
  <img src="https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Room-SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white" alt="Room" />
  <img src="https://img.shields.io/badge/Health%20Connect-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Health Connect" />
  <img src="https://img.shields.io/badge/Google%20Drive-appDataFolder-4285F4?style=for-the-badge&logo=googledrive&logoColor=white" alt="Google Drive" />
  <img src="https://img.shields.io/badge/WorkManager-Background%20Sync-0F9D58?style=for-the-badge&logo=android&logoColor=white" alt="WorkManager" />
  <img src="https://img.shields.io/badge/GitHub%20Actions-Release%20CI-2088FF?style=for-the-badge&logo=githubactions&logoColor=white" alt="GitHub Actions" />
</p>

## Recursos

- **Hábitos & Metas:** contagem, tempo decorrido (*Quit/Since*), metas por hora/dia/semana/mês/ano, pular/falhar período e progresso segmentado.
- **Detalhes do Hábito:** calendário mensal para registro retroativo, gráfico de linhas com médias dinâmicas (hora/dia/semana/mês) e histórico editável.
- **Relatórios:** mapa de calor (*heatmap*) semanal, mensal e anual com sequências (*streaks*).
- **Tarefas, Diário & Agenda:** lista de tarefas recorrentes, notas ricas vinculadas a hábitos, lembretes locais e grade semanal.
- **Temporizador:** cronômetro e contagem regressiva com registro direto no hábito em foco.
- **Saúde & Privacidade:** integração com Health Connect, bloqueio biométrico, backup JSON local e sync automático no Google Drive (`appDataFolder`).
- **Idiomas:** Português (BR) e Inglês.

## Build & Instalação

```powershell
# Rodar testes unitários e gerar APK debug
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon

# Instalar no aparelho conectado via ADB
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
