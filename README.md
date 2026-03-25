# Greenhouse Monitoring Server

Сервер сбора данных с теплицы на базе ESP32. Периодически опрашивает ESP32-устройства через GET и сохраняет показания в PostgreSQL.

## Стек

- Java 21, Spring Boot 3.2.5
- PostgreSQL
- Spring WebSocket (STOMP)
- SpringDoc OpenAPI (Swagger UI)
- Maven

## Быстрый старт

### 1. Создать базу данных

```sql
CREATE USER greenhouse WITH PASSWORD 'greenhouse_password';
CREATE DATABASE greenhouse OWNER greenhouse;
```

### 2. Запустить

```bash
JAVA_HOME=/Users/maxim/Library/Java/JavaVirtualMachines/graalvm-ce-21.0.2/Contents/Home mvn spring-boot:run
```

Сервер стартует на `http://localhost:8080`.

### 3. Запустить через Docker

```bash
docker build -t greenhouse-monitoring .

docker run -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/greenhouse \
  -e SPRING_DATASOURCE_USERNAME=greenhouse \
  -e SPRING_DATASOURCE_PASSWORD=greenhouse_password \
  greenhouse-monitoring
```

---

## Swagger UI

После запуска сервера документация доступна по адресу:

```
http://localhost:8080/swagger-ui.html
```

Спецификация в формате OpenAPI JSON:

```
http://localhost:8080/v3/api-docs
```

---

## Как работает сбор данных

Сервер сам забирает данные с ESP32 — никакого push с устройства не нужно.

```
ESP32 / Mock ESP32          Основной сервер           PostgreSQL
GET /sensor-data  ◄──────  Esp32PollerService  ──►   sensor_data
  (каждые 15 сек)
```

Список устройств и интервал настраиваются в `application.yml`:

```yaml
esp32:
  poller:
    enabled: true
    interval-ms: 15000
    devices:
      - url: http://localhost:8081   # Mock ESP32
        name: MockESP32-Greenhouse1
      - url: http://192.168.1.100    # Реальная ESP32
        name: Greenhouse-Zone-A
```

---

## REST API

### Данные датчиков

| Метод | URL | Описание |
|-------|-----|----------|
| `POST` | `/api/sensors/data` | Принять показания от ESP32 |
| `GET` | `/api/sensors/{deviceId}/latest` | Последние показания устройства |
| `GET` | `/api/sensors/{deviceId}/recent?minutes=30` | Данные за последние N минут |
| `GET` | `/api/sensors/{deviceId}/history?page=0&size=50` | Постраничная история |
| `GET` | `/api/sensors/{deviceId}/range?from=...&to=...` | Данные за период |

Параметры `from` / `to` в формате ISO-8601: `2026-03-25T00:00:00`.

### Устройства

| Метод | URL | Описание |
|-------|-----|----------|
| `GET` | `/api/devices` | Список всех устройств |
| `GET` | `/api/devices/{id}` | Устройство по ID |
| `PUT` | `/api/devices/{id}` | Обновить имя / локацию |
| `DELETE` | `/api/devices/{id}` | Удалить устройство |

### Команды исполнительным механизмам

| Метод | URL | Описание |
|-------|-----|----------|
| `POST` | `/api/actuators/commands` | Создать команду |
| `GET` | `/api/actuators/{deviceId}/pending` | Ожидающие команды |
| `POST` | `/api/actuators/commands/{id}/ack?success=true` | Подтвердить выполнение |
| `GET` | `/api/actuators/{deviceId}/history` | История команд |

Типы исполнительных механизмов: `VENTILATION`, `HEATING`, `IRRIGATION`, `LIGHTING`, `CO2_SUPPLY`, `SHADING`, `FOGGING`, `FERTILIZER_PUMP`.

---

## Примеры запросов

```bash
# Последние показания
curl http://localhost:8080/api/sensors/1/latest

# Данные за последний час
curl "http://localhost:8080/api/sensors/1/recent?minutes=60"

# Включить вентиляцию на 5 минут
curl -X POST http://localhost:8080/api/actuators/commands \
  -H "Content-Type: application/json" \
  -d '{"deviceId": 1, "actuatorType": "VENTILATION", "command": "ON", "durationSeconds": 300}'
```

---

## Поля датчиков

| Поле | Единица | Описание |
|------|---------|----------|
| `airTemperature` | °C | Температура воздуха |
| `soilTemperature` | °C | Температура почвы |
| `leafTemperature` | °C | Температура листа |
| `airHumidity` | % | Влажность воздуха |
| `soilMoisture` | % | Влажность почвы |
| `co2Concentration` | ppm | Концентрация CO₂ |
| `lightIntensity` | lux | Освещённость |
| `parRadiation` | µmol/m²/s | Фотосинтетически активная радиация |
| `ph` | pH | Кислотность раствора |
| `ec` | mS/cm | Электропроводность |
| `waterFlowRate` | л/мин | Расход воды |
| `waterPressure` | бар | Давление воды |
| `waterLevel` | % | Уровень воды в резервуаре |
| `outsideTemperature` | °C | Внешняя температура |
| `outsideHumidity` | % | Внешняя влажность |
| `windSpeed` | м/с | Скорость ветра |

---

## WebSocket

Подключение: `ws://localhost:8080/ws`

| Топик | Событие |
|-------|---------|
| `/topic/sensors` | Новые показания от любого устройства |
| `/topic/sensors/{deviceId}` | Показания конкретного устройства |
| `/topic/commands/{deviceId}` | Новая команда для устройства |

---

## Тесты

```bash
JAVA_HOME=/Users/maxim/Library/Java/JavaVirtualMachines/graalvm-ce-21.0.2/Contents/Home mvn test
```

59 тестов: unit-тесты сервисов (Mockito) + интеграционные тесты контроллеров (MockMvc + H2).
