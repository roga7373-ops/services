# person-web

Простая одностраничная веб-панель для `person-service`: регистрация, поиск по email, получение/обновление/удаление записи по UUID и автоматическая работа с техническим токеном.

Стек: React 19, TypeScript (`strict: true`), Vite, Ant Design 5.

## Требования

- Node.js 24+ и npm
- Docker и Docker Compose (для запуска в контейнере)
- Запущенные `person-service` (по умолчанию `http://localhost:8092`) и token-сервис (`http://localhost:8093`)

## Локальный запуск

```bash
cd person-web
npm install
cp .env.example .env   # опционально: свои VITE_TOKEN_CLIENT_ID / VITE_TOKEN_SECRET
npm run dev
```

Приложение откроется на `http://localhost:5173`.

Vite проксирует запросы без CORS:

- `/api/...` → `http://localhost:8092/...` (`person-service`)
- `/auth/...` → `http://localhost:8093/...` (token-сервис)

## Переменные окружения

| Переменная | Назначение | Значение по умолчанию |
| --- | --- | --- |
| `VITE_TOKEN_CLIENT_ID` | `clientId` для `POST /v1/keycloak/tech/token` | `service-a` |
| `VITE_TOKEN_SECRET` | `secret` для `POST /v1/keycloak/tech/token` | `service-a-secret` |
| `PERSON_API_UPSTREAM` | upstream `person-service` для nginx в Docker | `http://host.docker.internal:8092` |
| `AUTH_API_UPSTREAM` | upstream token-сервиса для nginx в Docker | `http://host.docker.internal:8093` |

`VITE_*` подставляются на этапе сборки Vite (`.env` или build args в Docker). `PERSON_API_UPSTREAM` и `AUTH_API_UPSTREAM` подставляются в nginx-конфиг при старте контейнера.

## Работа с токеном

- Перед каждым защищённым запросом токен проверяется и при необходимости запрашивается заново.
- Токен и срок его действия хранятся в `sessionStorage`.
- Токен обновляется заранее: если до истечения осталось меньше `min(60 c, expires_in / 2)`.
- Параллельные запросы используют один общий запрос токена.
- При ответе `401` токен сбрасывается и запрос повторяется один раз с новым токеном.
- Блок «Технический токен» показывает статус, маскированное значение и время до истечения, позволяет получить токен вручную или сбросить его.

## Проверки

```bash
npm run lint
npm run build
```

Автоматизированные тесты в проекте не предусмотрены.

## Запуск через Docker

```bash
docker compose up --build
```

Приложение будет доступно на `http://localhost:8080`. Если порт занят, его можно переопределить переменной `PERSON_WEB_PORT`, например `PERSON_WEB_PORT=18080 docker compose up --build`.

Контейнер раздаёт статику через nginx и проксирует `/api/` и `/auth/` на `PERSON_API_UPSTREAM` и `AUTH_API_UPSTREAM`. Для Docker Desktop на Windows/macOS адреса по умолчанию (`host.docker.internal`) указывают на хост-машину.

Пример переопределения upstream-адресов:

```bash
PERSON_API_UPSTREAM=http://192.168.1.10:8092 AUTH_API_UPSTREAM=http://192.168.1.10:8093 docker compose up --build
```

В PowerShell:

```powershell
$env:PERSON_API_UPSTREAM = "http://192.168.1.10:8092"
$env:AUTH_API_UPSTREAM = "http://192.168.1.10:8093"
docker compose up --build
```

Проверка здоровья контейнера: `GET http://localhost:8080/healthz`.

## Особенности API

- Порт `person-service` в рантайме — `8092` (в OpenAPI указан устаревший `8082`).
- `IndividualDto` не содержит `id`, поэтому результаты поиска доступны только для просмотра; действия по UUID выполняются во вкладке «По ID».
- Поиск требует хотя бы один email: бэкенд фильтрует по `email in :emails` и не поддерживает запрос без email.
- При обновлении пустые четыре поля адреса означают, что `address` не отправляется; частичное заполнение адреса запрещено.
