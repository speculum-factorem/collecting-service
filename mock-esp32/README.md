# Mock ESP32 — Симулятор датчиков теплицы

Эмулирует HTTP-интерфейс ESP32-устройства в теплице. Отдаёт реалистичные показания датчиков с небольшими случайными колебаниями. Используется для разработки и тестирования основного сервера без физического железа.

## Быстрый старт

```bash
JAVA_HOME=/Users/maxim/Library/Java/JavaVirtualMachines/graalvm-ce-21.0.2/Contents/Home mvn spring-boot:run
```

Сервис стартует на `http://localhost:8081`.

---

## Endpoints

### `GET /sensor-data`

Возвращает текущие показания датчиков. Каждый запрос генерирует значения, слегка отличающиеся от предыдущего — имитация реального физического процесса.

**Датчик освещённости намеренно отсутствует** (`lightIntensity`, `parRadiation` не возвращаются).

```bash
curl http://localhost:8081/sensor-data
```

```json
{
  "macAddress": "AA:BB:CC:DD:EE:FF",
  "firmwareVersion": "2.1.0",
  "airTemperature": 24.26,
  "soilTemperature": 19.59,
  "leafTemperature": 21.92,
  "airHumidity": 67.79,
  "soilMoisture": 55.04,
  "co2Concentration": 896.98,
  "ph": 6.38,
  "ec": 2.17,
  "waterFlowRate": 1.98,
  "waterPressure": 2.12,
  "waterLevel": 74.90,
  "outsideTemperature": 11.14,
  "outsideHumidity": 62.91,
  "windSpeed": 2.42
}
```

### `GET /status`

Статус устройства.

```bash
curl http://localhost:8081/status
```

```json
{
  "mac": "AA:BB:CC:DD:EE:FF",
  "firmware": "2.1.0",
  "status": "ONLINE",
  "uptimeSeconds": 1774436732
}
```

---

## Настройка

Базовые значения датчиков задаются в `application.yml`. Каждый вызов `/sensor-data` возвращает значение в диапазоне `база ± отклонение`:

| Датчик | База | Отклонение |
|--------|------|------------|
| `airTemperature` | 24.0 °C | ±0.5 °C |
| `soilTemperature` | 19.5 °C | ±0.3 °C |
| `leafTemperature` | 22.0 °C | ±0.4 °C |
| `airHumidity` | 68.0 % | ±3.0 % |
| `soilMoisture` | 55.0 % | ±2.0 % |
| `co2Concentration` | 900.0 ppm | ±50.0 ppm |
| `ph` | 6.3 | ±0.1 |
| `ec` | 2.2 mS/cm | ±0.1 |
| `waterFlowRate` | 1.8 л/мин | ±0.2 |
| `waterPressure` | 2.1 бар | ±0.1 |
| `waterLevel` | 75.0 % | ±1.0 % |
| `outsideTemperature` | 12.0 °C | ±1.0 °C |
| `outsideHumidity` | 65.0 % | ±3.0 % |
| `windSpeed` | 2.5 м/с | ±0.5 м/с |

Чтобы изменить базовые значения, отредактируй `application.yml`:

```yaml
mock:
  device:
    mac-address: "AA:BB:CC:DD:EE:FF"
    firmware-version: "2.1.0"
    base:
      air-temperature: 28.0   # жаркая теплица
      co2-concentration: 1200.0
```
