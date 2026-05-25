#  Module 6 — Kotlin & Android

> Практические задания по курсу Kotlin. Модуль 6: сетевые запросы, авторизация, собственный сервер, Bluetooth Low Energy.

---

##  Содержание

| # | Задание | Тип | Стек |
|---|---------|-----|------|
| [1](#1-photocatalog) | PhotoCatalog | Android | Retrofit · Picsum · Coil · SAF |
| [2](#2-nobellaureates) | NobelLaureates | Android | Ktor Client · Nobel Prize API |
| [3](#3-auth) | Auth | Android | DummyJSON · DataStore · Bearer |
| [4](#4-nobelserver) | NobelServer | Ktor JVM | JWT · In-Memory |
| [5](#5-nobelserverdb) | NobelServerDB | Ktor JVM | Exposed · HikariCP · PostgreSQL |
| [6](#6-nobelclient) | NobelClient | Android | Ktor Client · DataStore · Favorites |
| [7](#7-heartratemonitor) | HeartRateMonitor | Android | BLE · GATT · Heart Rate Profile |

---

## 1. PhotoCatalog

> Каталог фотографий с загрузкой через Retrofit и сохранением на устройство.

<img src="https://img.shields.io/badge/Retrofit-2.11-blue?logo=square&logoColor=white"/>
<img src="https://img.shields.io/badge/Coil-2.7-orange"/>
<img src="https://img.shields.io/badge/Compose-BOM_2024.12-brightgreen?logo=jetpackcompose&logoColor=white"/>

### Архитектура
```
data/
  remote/  — Retrofit-интерфейс PicsumApi + DTO
  repository/ — PhotoRepositoryImpl
domain/
  model/   — Photo
  usecase/ — GetPhotosUseCase
presentation/
  list/    — PhotoListScreen (LazyVerticalGrid 2 col)
  detail/  — PhotoDetailScreen + SAF download
```

### Ключевые возможности
- Сетка фотографий 2×N через `LazyVerticalGrid`
- Асинхронная загрузка и кэширование изображений через **Coil**
- Детальный экран с полноразмерным просмотром
- Сохранение фото на устройство через **SAF** (Storage Access Framework) — пользователь сам выбирает папку

### API
```
https://picsum.photos/v2/list?page=0&limit=30
https://picsum.photos/id/{id}/info
https://picsum.photos/{width}/{height}
```

---

## 2. NobelLaureates

> Список нобелевских лауреатов с фильтрацией по году и категории.

<img src="https://img.shields.io/badge/Ktor_Client-3.0.3-purple"/>
<img src="https://img.shields.io/badge/kotlinx.serialization-1.7.3-blue"/>

### Архитектура
```
data/
  remote/  — NobelApi (Ktor Client + ContentNegotiation)
  repository/
domain/
  model/   — LaureateItem, LaureateDetail, NobelCategory
  usecase/ — GetLaureatesUseCase, GetLaureateDetailUseCase
presentation/
  list/    — LaureatesListScreen + фильтры (год, категория)
  detail/  — LaureateDetailScreen
```

### Ключевые возможности
- Фильтрация по **году** и **категории** (`ExposedDropdownMenuBox`)
- 6 категорий: физика, химия, медицина, литература, мир, экономика
- Детальный экран: мотивация, страна рождения, фото лауреата
- Состояния `Loading / Success / Error` через sealed `UiState`

### API
```
GET https://api.nobelprize.org/2.1/nobelPrizes?limit=50&offset=0
GET https://api.nobelprize.org/2.1/laureate/{id}
```

---

## 3. Auth

> Авторизация через DummyJSON с сохранением токена между сессиями.

<img src="https://img.shields.io/badge/DataStore-1.1.1-blue"/>
<img src="https://img.shields.io/badge/Retrofit-2.11-blue"/>

### Архитектура
```
data/
  local/   — TokenStore (DataStore Preferences)
  remote/  — DummyApi (Retrofit)
  interceptor/ — AuthInterceptor (Bearer token)
domain/
presentation/
  login/   — LoginScreen (предзаполнен тестовыми данными)
  users/   — UsersListScreen, UserDetailScreen
```

### Ключевые возможности
- JWT-токен сохраняется в **DataStore** и переживает перезапуск приложения
- `AuthInterceptor` автоматически добавляет `Authorization: Bearer <token>` к каждому запросу
- При старте приложения: если токен есть — сразу экран списка, иначе — логин
- Выход из аккаунта очищает токен

### Тестовые данные
```
Login:    emilys
Password: emilyspass
```

---

## 4. NobelServer

> Ktor-сервер с JWT-авторизацией и in-memory хранилищем нобелевских премий.

<img src="https://img.shields.io/badge/Ktor_Server-3.0.3-purple"/>
<img src="https://img.shields.io/badge/JWT-java--jwt_4.4-orange"/>
<img src="https://img.shields.io/badge/Netty-embedded-blue"/>

### Структура
```
plugins/   — ContentNegotiation, CORS, Auth, CallLogging, StatusPages
security/  — JwtConfig (генерация + верификация токенов)
domain/    — DTO, модели
routing/   — Routes (публичные + защищённые маршруты)
```

### Маршруты

| Метод | Путь | Доступ |
|-------|------|--------|
| `POST` | `/auth/login` | Публичный |
| `GET` | `/prizes` | Публичный |
| `GET` | `/prizes/{year}/{category}` | JWT |
| `GET` | `/prizes/{year}/{category}/laureates` | JWT |

### Запуск
```bash
cd Task4_NobelServer
./gradlew run
# Сервер стартует на http://localhost:8080
```

---

## 5. NobelServerDB

> Расширение Task 4: данные вынесены в PostgreSQL (neon.tech), добавлено избранное.

<img src="https://img.shields.io/badge/Exposed-0.56.0-blue"/>
<img src="https://img.shields.io/badge/HikariCP-6.2.1-orange"/>
<img src="https://img.shields.io/badge/PostgreSQL-neon.tech-brightgreen"/>
<img src="https://img.shields.io/badge/BCrypt-0.10.2-red"/>

### Схема БД
```
users        — id, username, passwordHash, role
prizes       — id, awardYear, category, fullName, motivation  (unique: year+category)
laureates    — id, prizeId (FK), fullName, portion, motivation, portraitUrl
user_prizes  — userId (FK) + prizeId (FK) + addedAt  [избранное]
```

### Маршруты

| Метод | Путь | Доступ |
|-------|------|--------|
| `POST` | `/login` | Публичный |
| `GET` | `/prizes` | Публичный |
| `GET` | `/users/me` | JWT |
| `GET` | `/users/me/prizes` | JWT |
| `POST` | `/users/me/prizes/{id}` | JWT |
| `DELETE` | `/users/me/prizes/{id}` | JWT |

### Документация
```
GET /openapi.yaml  — OpenAPI 3.0 спецификация
GET /docs          — Интерактивная документация (Redoc)
```

### Запуск
```bash
cd Task5_NobelServerDB
./gradlew run
```

---

## 6. NobelClient

> Android-клиент для Task 5. Авторизация, список премий, управление избранным.

<img src="https://img.shields.io/badge/Ktor_Client-3.0.3-purple"/>
<img src="https://img.shields.io/badge/DataStore-1.1.1-blue"/>
<img src="https://img.shields.io/badge/Navigation_Compose-2.8.5-brightgreen"/>

### Архитектура
```
data/
  remote/      — NobelServerApi (Ktor Client + bearerAuth)
  local/       — TokenStore (DataStore)
  repository/  — AuthRepositoryImpl, PrizeRepositoryImpl, FavoriteRepositoryImpl
domain/
  Contracts.kt — AuthRepository, PrizeRepository, FavoriteRepository
  UseCases.kt  — Login, Logout, GetPrizes, GetFavorites, ToggleFavorite
di/
  AppContainer — ручной DI
presentation/
  login/       — LoginScreen + LoginViewModel
  prizes/      — PrizesListScreen, PrizeDetailScreen, PrizesViewModel
```

### Экраны

| Экран | Описание |
|-------|----------|
| **Логин** | Форма входа, токен сохраняется в DataStore |
| **Список премий** | Карточки с ❤️-toggle для добавления в избранное |
| **Детали** | Год, категория, список лауреатов с мотивацией |

### Особенности
- **Оптимистичный UI**: сердечко переключается мгновенно, запрос идёт фоном
- При ошибке запроса состояние откатывается обратно
- Адрес сервера: `http://10.0.2.2:8080` (localhost эмулятора)

### Запуск (эмулятор + сервер)
```bash
# 1. Запустить Task5_NobelServerDB
cd Task5_NobelServerDB && ./gradlew run

# 2. Запустить Task6_NobelClient на эмуляторе Android
```

---

## 7. HeartRateMonitor

> Android-приложение для мониторинга пульса через Bluetooth Low Energy.

<img src="https://img.shields.io/badge/BLE-GATT-blue?logo=bluetooth&logoColor=white"/>
<img src="https://img.shields.io/badge/Heart_Rate_Profile-0x180D-red"/>
<img src="https://img.shields.io/badge/Accompanist_Permissions-0.36.0-orange"/>

### Bluetooth профиль

| UUID | Назначение |
|------|-----------|
| `0x180D` | Heart Rate Service |
| `0x2A37` | Heart Rate Measurement (характеристика) |
| `0x2902` | Client Characteristic Configuration (дескриптор уведомлений) |

### Последовательность подключения
```
connectGatt(TRANSPORT_LE)
    → onConnectionStateChange(CONNECTED)
        → refreshDeviceCache()  // очистка GATT-кэша
        → requestMtu(512)
            → onMtuChanged()
                → discoverServices() [+300ms]
                    → onServicesDiscovered()
                        → setCharacteristicNotification(true)
                        → writeDescriptor(CCC, ENABLE_NOTIFICATION) [+300ms]
                            → onDescriptorWrite()
                                → [Connected ✓]
                                    → onCharacteristicChanged() → BPM
```

### Формат пакета Heart Rate Measurement
```
Byte 0: Flags
  bit 0 — формат BPM (0=uint8, 1=uint16)
  bit 3 — Energy Expended присутствует
  bit 4 — RR-интервалы присутствуют

Byte 1 (или 1-2): BPM значение
Byte N..N+1: RR-интервалы (1/1024 сек → мс)
```

### Особенности реализации
- Сканирование **без фильтра по UUID** — LightBlue и другие симуляторы не включают UUID в Advertisement-пакет
- `TRANSPORT_LE` — обязателен, иначе Android пробует Classic Bluetooth
- `refreshDeviceCache()` через рефлексию — устраняет ошибку 133 (GATT_ERROR) при повторных подключениях
- Таймаут подключения 10 секунд с информативным сообщением об ошибке

### Разрешения
```
Android 12+: BLUETOOTH_SCAN + BLUETOOTH_CONNECT
Android < 12: BLUETOOTH + BLUETOOTH_ADMIN + ACCESS_FINE_LOCATION
```

---

##  Общий стек

| Категория | Технология | Версия |
|-----------|-----------|--------|
| Language | Kotlin | 2.0.21 |
| UI | Jetpack Compose BOM | 2024.12.01 |
| Build | Android Gradle Plugin | 8.5.1 |
| Build | Gradle | 8.7 |
| Network (client) | Retrofit | 2.11.0 |
| Network (client) | Ktor Client | 3.0.3 |
| Network (server) | Ktor Server | 3.0.3 |
| Serialization | kotlinx.serialization | 1.7.3 |
| Images | Coil | 2.7.0 |
| Storage | DataStore Preferences | 1.1.1 |
| Navigation | Navigation Compose | 2.8.5 |
| ORM | Exposed | 0.56.0 |
| Connection pool | HikariCP | 6.2.1 |
| Database | PostgreSQL (neon.tech) | 42.7.4 |
| Auth | java-jwt | 4.4.0 |
| Passwords | BCrypt | 0.10.2 |
| Permissions | Accompanist | 0.36.0 |
| Min SDK | Android | 26 (Oreo) |
| Compile SDK | Android | 35 |
| JVM target | Java | 17 |

---

## Структура репозитория

```
Module6/
├── Task1_PhotoCatalog/       # Android — Retrofit + Picsum
├── Task2_NobelLaureates/     # Android — Ktor Client + Nobel API
├── Task3_Auth/               # Android — DummyJSON + DataStore
├── Task4_NobelServer/        # Ktor JVM — in-memory сервер
├── Task5_NobelServerDB/      # Ktor JVM — PostgreSQL сервер
├── Task6_NobelClient/        # Android — клиент для Task5
└── Task7_HeartRate/          # Android — BLE пульсометр
```

---

<div align="center">
  <sub>МИРЭА · Модуль 6 · Kotlin · 2026</sub>
</div>
