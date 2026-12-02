# Рецептник

Экзаменационный проект по Kotlin и Android, вариант 25: «Каталог полезных рецептов».

Приложение ищет рецепты в [TheMealDB](https://www.themealdb.com/api.php), показывает категории, ингредиенты и пошаговые инструкции, хранит избранное и личные заметки на устройстве, скрывает блюда по пищевым предпочтениям и в фоне обновляет сохранённые рецепты.

## Возможности

- Категории блюд и поиск по названию или по ингредиенту.
- Карточка рецепта: фото, ингредиенты с мерами, инструкция по шагам, видео-рецепт и страница источника.
- Избранное с поиском по сохранённым рецептам. Сохранённые рецепты открываются без интернета, удаление можно отменить.
- Заметки к рецептам: создание, изменение, удаление. Отдельная вкладка со всеми заметками.
- Пищевые предпочтения: скрыть категории и ингредиенты. Выбранные категории исчезают с главного экрана и из поиска по названию, блюда с выбранными ингредиентами скрываются из поиска по названию, а в рецепте и в избранном появляется предупреждение.
- Светлая, тёмная и системная тема.
- Фоновое обновление сохранённых рецептов раз в 15 минут, 6 часов или сутки, по любой сети или только по Wi-Fi, и кнопка «Обновить сейчас».

## Как выполнены требования

| Требование | Реализация |
|---|---|
| Не менее 3 экранов | 7: категории и поиск, список блюд, рецепт, видео и источник (WebView), избранное, заметки, настройки |
| REST API | TheMealDB через Retrofit и kotlinx.serialization: `data/remote/RecipeApi.kt` |
| Room, полный CRUD | избранные рецепты и заметки: `data/local/Daos.kt`, `AppDatabase.kt`, `Entities.kt` |
| DataStore, не менее 2 настроек | 5 настроек и служебные данные последнего обновления: `data/settings/SettingsRepository.kt` |
| WorkManager, не менее 1 задачи | `work/RefreshWorker.kt`, `work/RefreshScheduler.kt` |
| MVVM, Repository, ViewModel | `data/RecipeRepository.kt`, `ui/*ViewModel.kt`, состояние в `StateFlow` |
| Compose и Material 3 | `ui/*Screen.kt`, `ui/theme/` |
| Android Views и Compose | `WebView` внутри `AndroidView`: `ui/WebScreen.kt` |

## Архитектура

```
Compose-экраны  ->  ViewModel (StateFlow)  ->  RecipeRepository  ->  Retrofit (TheMealDB)
                                                                  ->  Room (избранное, заметки)
                                            ->  SettingsRepository -> DataStore (настройки)
RefreshWorker (WorkManager)  ->  RecipeRepository.refreshFavorites()
```

Зависимости собирает `AppContainer` в классе `RecipeApplication`, ViewModel создаются через `viewModelFactory`. Состояние загрузки описывает `Load<T>` (`Loading`, `Failed`, `Ready`), ошибки сети, сервера и данных превращаются в понятные сообщения с кнопкой «Повторить».

## Стек

Kotlin 2.2.10, Android Gradle Plugin 9.4.0, Jetpack Compose (BOM 2026.02.01), Material 3, Navigation Compose 2.10.2, Lifecycle 2.10.0, Retrofit 3.0.0, OkHttp 5.1.0, kotlinx.serialization 1.9.0, Coil 3.3.0, Room 2.8.4 (KSP 2.3.14), DataStore 1.3.0, WorkManager 2.11.2. minSdk 24, compileSdk 37.

## Запуск

1. Открыть папку проекта в Android Studio.
2. Запустить конфигурацию `app` на эмуляторе или телефоне с Android 7.0 и новее. Нужен интернет.

Из командной строки:

```
gradlew.bat installDebug
```

## Тесты

Юнит-тесты (39): разбор ответа API, репозиторий с подменой сети и базы, DataStore, все ViewModel.

```
gradlew.bat testDebugUnitTest
```

Инструментальные тесты Room на эмуляторе (6):

```
gradlew.bat connectedDebugAndroidTest
```

## Данные

Тексты рецептов приходят на английском языке из TheMealDB, названия категорий в приложении переведены. Используется открытый тестовый ключ `1` из документации сервиса.
