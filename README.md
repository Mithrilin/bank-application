# Bank Application

Микросервисное банковское приложение на Java 21 / Spring Boot 4. Демонстрирует типовую архитектуру: 
front-end (Thymeleaf) → API-gateway → бизнес-сервисы (account, cash, transfer, notification), с аутентификацией через Keycloak, 
service discovery через Consul, отдельной PostgreSQL на каждый сервис и контрактным тестированием через Spring Cloud Contract.

---

## Архитектура

Схема компонентов:

front-app (Thymeleaf, :8086)
    обращается к gateway-service (TokenRelay, :8080)

gateway-service маршрутизирует запросы:
/accounts/**  в account-service (PostgreSQL, :8082)
/cash/**      в cash-service (PostgreSQL, :8083)
/transfer/**  в transfer-service (PostgreSQL, :8084)

cash-service и transfer-service вызывают account-service
для debit/credit операций

account-service, cash-service и transfer-service вызывают
notification-service (PostgreSQL, :8085) для отправки уведомлений

Инфраструктура:
Keycloak 26.1 (realm bank-realm, :8090) — аутентификация
Consul (:8500) — service discovery и config
PostgreSQL 16 — отдельная БД на каждый сервис

**Поток аутентификации:** пользователь логинится в `front-app` через Keycloak (authorization_code + PKCE). `front-app` 
пробрасывает токен в `gateway-service`, gateway через `TokenRelay` передаёт его downstream-сервисам. 
Сервисы (`account`, `cash`, `transfer`, `notification`) валидируют JWT как resource server. 
Для межсервисных вызовов (`cash`/`transfer` → `account`, `account`/`cash`/`transfer` → `notification`) используется `client_credentials` grant.

---

## Технологический стек

| Компонент | Версия |
|---|---|
| Java | 21 |
| Spring Boot | 4.0.6 |
| Spring Cloud | 2025.1.4 |
| Spring Cloud Contract | 5.0.3 |
| Keycloak | 26.1 |
| Consul | latest |
| PostgreSQL | 16 |
| Maven | 3.9+ |
| Lombok / MapStruct | 1.18.x / 1.6.3 |
| Testcontainers | 2.x |
| WireMock | 3.x (через Spring Cloud Contract) |

---

## Модули

| Модуль | Порт | Назначение | БД |
|---|---|---|---|
| `front-app` | 8086 | Thymeleaf UI, oauth2Login, вызовы gateway | — |
| `gateway-service` | 8080 | Spring Cloud Gateway (WebFlux), TokenRelay, resource server | — |
| `account-service` | 8082 | Счета, баланс, debit/credit, профиль пользователя | `account-db` |
| `cash-service` | 8083 | Операции с наличными (PUT/GET) | `cash-db` |
| `transfer-service` | 8084 | Переводы между счетами с компенсацией | `transfer-db` |
| `notification-service` | 8085 | Журнал уведомлений | `notification-db` |

---

## Требования

- **Docker** и **Docker Compose** (для инфраструктуры и Testcontainers).
- **JDK 21**.
- **Maven 3.9+**.

---

## Запуск

```bash
# Собрать все модули
mvn clean install

# Поднять инфраструктуру и сервисы
docker-compose up --build
```

Порядок старта (задан в `docker-compose.yml` через `depends_on` и healthcheck'и):
1. `keycloak` (импортирует `realm-export.json`).
2. `consul`.
3. `notification-db`, `account-db`, `cash-db`, `transfer-db`.
4. `notification-service`, `account-service`, `cash-service`, `transfer-service`.
5. `gateway-service`.
6. `front-app`.

После старта:
- UI: http://localhost:8086
- Keycloak Admin: http://localhost:8090 (admin / admin)
- Consul UI: http://localhost:8500

## Аутентификация

Realm: **`bank-realm`** (импортируется из `keycloak/realm-export.json`).

### Пользователи

| Логин | Пароль | Роли |
|---|---|---|
| `ivanov` | `password` | — |
| `petrov` | `password` | — |
| `sidorov` | `password` | — |

### Realm-роли

- `access-account-service`
- `access-cash-service`
- `access-transfer-service`
- `access-notification-service`

### Клиенты

| Client ID | Тип | Назначение |
|---|---|---|
| `front-client` | public + PKCE | Логин пользователя в `front-app` |
| `account-service` | service account | `client_credentials` для вызова `notification-service` |
| `cash-service` | service account | `client_credentials` для `account-service`, `notification-service` |
| `transfer-service` | service account | `client_credentials` для `account-service`, `notification-service` |
| `notification-service` | service account | — |

## API

Все эндпоинты (кроме `/actuator/**`) требуют JWT. Логин пользователя берётся из claim `preferred_username`.

### account-service (`/accounts`)

| Метод | Путь | Описание | Роль |
|---|---|---|---|
| `GET` | `/accounts/me` | Текущий счёт | authenticated |
| `POST` | `/accounts/me` | Обновить профиль (name, birthdate) | authenticated |
| `GET` | `/accounts` | Список других счетов | authenticated |
| `POST` | `/accounts/{login}/debit` | Списать сумму | `access-account-service` |
| `POST` | `/accounts/{login}/credit` | Зачислить сумму | `access-account-service` |

### cash-service (`/cash`)

| Метод | Путь | Описание |
|---|---|---|
| `POST` | `/cash` | `{action: PUT\|GET, amount}` — положить/снять наличные |

### transfer-service (`/transfer`)

| Метод | Путь | Описание |
|---|---|---|
| `POST` | `/transfer` | `{recipientLogin, amount}` — перевод другому клиенту |

### notification-service (`/notifications`)

| Метод | Путь | Описание | Роль |
|---|---|---|---|
| `POST` | `/notifications` | Создать уведомление | `access-notification-service` |

## Тестирование

### Запуск всех тестов

```bash
mvn test
```

Для интеграционных тестов требуется запущенный Docker (Testcontainers поднимает PostgreSQL).

### Типы тестов по модулям

| Модуль | Юнит | Срез контроллера | Интеграционный | Consumer-контракт | Provider-контракт |
|---|---|---|---|---|---|
| `notification-service` | ✅ | ✅ | ✅ | — | ✅ |
| `account-service` | ✅ | ✅ | ✅ | ✅ (`NotificationClient`) | ✅ |
| `cash-service` | ✅ | ✅ | ✅ | ✅ (`AccountClient`, `NotificationClient`) | ✅ |
| `transfer-service` | ✅ | ✅ | ✅ | ✅ (`AccountClient`, `NotificationClient`) | ✅ |
| `front-app` | ✅ | ✅ | — | ✅ (`GatewayClient` против стабов трёх сервисов) | — |
| `gateway-service` | — | — | — | — | — |

### Контрактные тесты

- **Provider-контракты** описаны в `src/test/resources/contracts/<service>/` в формате Groovy DSL. При сборке (`mvn install`) плагин `spring-cloud-contract-maven-plugin` генерирует тесты и собирает `*-stubs.jar`.
- **Consumer-тесты** используют `@AutoConfigureStubRunner(ids = "com.example:<service>:+:stubs:<port>", stubsMode = LOCAL)` — стабы берутся из локального `~/.m2`. Перед запуском consumer-тестов убедитесь, что соответствующий сервис собран: `mvn -pl <service> install`.

### Кеширование контекстов

Тесты используют стандартный `TestContext` cache Spring:
- Юнит-тесты (`@ExtendWith(MockitoExtension.class)`) — без контекста.
- `@WebMvcTest` — лёгкий срез, кешируется отдельно.
- `@SpringBootTest` + Testcontainers — отдельный контекст из-за `@ServiceConnection`.
- Consumer-тесты с фиксированным портом WireMock помечают контекст как dirty (предупреждение в логе) — это ожидаемо и не влияет на корректность.

## Структура репозитория
```
bank-application/
├── pom.xml                  # родительский агрегатор
├── docker-compose.yml
├── keycloak/
│      └── realm-export.json
├── account-service/
├── cash-service/
├── transfer-service/
├── notification-service/
├── front-app/
└── gateway-service/
```