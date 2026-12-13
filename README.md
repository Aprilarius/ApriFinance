<p align="center">
  <img src="docs/images/icon.png" alt="ApriFinance" width="96" height="96" />
</p>

<h1 align="center">ApriFinance</h1>

<p align="center">
  <strong>100% локальный личный финтех для Android: бюджет, сканер чеков, подписки, сплит и офлайн ИИ-инсайты.</strong>
</p>

<p align="center">
  <a href="https://github.com/Aprilarius/ApriFinance/releases/latest">
    <img src="https://img.shields.io/badge/Version-1.3.1-D45A1A?style=for-the-badge" alt="Version 1.3.1" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-10B981?style=for-the-badge" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Network-0%25%20Offline-12151C?style=for-the-badge" alt="100% Offline" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge" alt="Kotlin & Jetpack Compose" />
</p>

---

**ApriFinance** — современное Android-приложение для учёта личных финансов в дизайне **Obsidian & Warm Copper**, которое работает **полностью на устройстве**. У приложения **нет разрешения `INTERNET`**: ваши транзакции, чеки, подписки и выписки никогда не покидают телефон.

[Скачать APK / AAB (v1.3.1)](https://github.com/Aprilarius/ApriFinance/releases/latest) · [История изменений (CHANGELOG)](CHANGELOG.md)

---

## Скриншоты

| Главная (Светлая) | Главная (Тёмная) | Подписки и пуши |
| :---: | :---: | :---: |
| <img src="docs/images/dashboard_light.png" width="240" alt="Главная — светлая тема" /> | <img src="docs/images/dashboard_dark.png" width="240" alt="Главная — тёмная тема" /> | <img src="docs/images/subscriptions_dark.png" width="240" alt="Подписки и напоминания" /> |

| ИИ-аналитика и «Что если?» | Сплит и общий бюджет | Планирование и прогноз |
| :---: | :---: | :---: |
| <img src="docs/images/analytics_dark.png" width="240" alt="ИИ-аналитика" /> | <img src="docs/images/split_dark.png" width="240" alt="Сплит расходов" /> | <img src="docs/images/planning_light.png" width="240" alt="Планирование" /> |

---

## Ключевые возможности

- **Главная и «Можно потратить сегодня»** — автоматический расчёт безопасного дневного лимита до конца цикла с учётом остатков, целей и предстоящих списаний.
- **Быстрый ввод и редактирование** — встроенный калькулятор, шаблоны в 1 тап, а также полное редактирование любой операции с атомарным пересчётом балансов счетов.
- **Офлайн-сканер чеков и QR-кодов (ML Kit)** — распознавание через камеру или из галереи, автоматическая разбивка по позициям и категориям, правка каждой строки в 1 тап.
- **Подписки и локальные Push-уведомления** — пресеты популярных сервисов, календарь списаний, напоминания за **7 / 3 / 1 день** и **в день оплаты** (общие или индивидуально для каждой подписки) + кнопка **«Отметить оплаченной»** прямо в шторке уведомлений.
- **Планирование, прогноз и копилки** — график прогноза баланса на 30 / 60 / 90 дней с предупреждением о кассовых разрывах, цели накоплений с автоокруглением трат и отчислением % от доходов.
- **Сплит и общий бюджет** — учёт совместных расходов для семьи, друзей и поездок с разделением поровну или вручную и расчётом «кто кому должен» в 1 тап.
- **On-Device ИИ-аналитика и симулятор «Что если?»** — поиск скрытых утечек и аномалий (Gemini Nano при наличии на устройстве + локальный движок).
- **Импорт выписок и зашифрованный бэкап** — загрузка CSV / XLSX / PDF выписок и резервные копии `.aprifin` с шифрованием **AES-256-GCM** (PBKDF2-HMAC-SHA256).
- **Полная персонализация** — светлая и тёмная темы **Obsidian & Warm Copper**, **RU / EN** локализация, управление счетами, создание своих категорий, ручной редактор курсов валют, PIN-код (PBKDF2) и биометрия.

---

## Приватность и разрешения

- **`CAMERA`** — используется исключительно для сканирования бумажных чеков и QR-кодов локально на устройстве.
- **`POST_NOTIFICATIONS`** — используется для локальных напоминаний о предстоящих списаниях по подпискам через `WorkManager`.
- **Без интернета, рекламы и трекеров** — `INTERNET`, `ACCESS_NETWORK_STATE` и `FOREGROUND_SERVICE` удалены на уровне `AndroidManifest.xml`.

---

## Сборка из исходников

Требуется JDK 17 и Android SDK (compileSdk 36, minSdk 26).

```bash
# Запустить юнит-тесты и Lint
./gradlew testDebugUnitTest lintDebug --no-daemon

# Собрать APK и App Bundle
./gradlew assembleRelease bundleRelease --no-daemon
```
