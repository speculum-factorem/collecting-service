/**
 * ESP32 Greenhouse Monitoring — пример скетча для отправки данных на сервер.
 *
 * Подключённые датчики (пример конфигурации):
 *   - DHT22      → температура/влажность воздуха  (GPIO 4)
 *   - DS18B20    → температура почвы              (GPIO 5)
 *   - MH-Z19B    → CO2                            (UART2: TX=17, RX=16)
 *   - BH1750     → освещённость                   (I2C: SDA=21, SCL=22)
 *   - Ёмкостной  → влажность почвы                (GPIO 34, аналоговый)
 *   - pH-метр    → pH                             (GPIO 35, аналоговый)
 *   - TDS-метр   → EC                             (GPIO 32, аналоговый)
 */

#include <WiFi.h>
#include <HTTPClient.h>
#include <ArduinoJson.h>
#include <DHT.h>

// ==================== НАСТРОЙКИ ====================
const char* WIFI_SSID     = "YOUR_WIFI_SSID";
const char* WIFI_PASSWORD = "YOUR_WIFI_PASSWORD";
const char* SERVER_URL    = "http://192.168.1.100:8080/api/sensors/data";

const unsigned long SEND_INTERVAL_MS = 30000; // отправка каждые 30 секунд

// ==================== ПИНЫ ====================
#define DHT_PIN        4
#define DHT_TYPE       DHT22
#define DS18B20_PIN    5
#define SOIL_MOISTURE_PIN 34
#define PH_PIN         35
#define EC_PIN         32

// ==================== ОБЪЕКТЫ ====================
DHT dht(DHT_PIN, DHT_TYPE);

unsigned long lastSendTime = 0;

// ==================== SETUP ====================
void setup() {
    Serial.begin(115200);
    delay(1000);

    Serial.println("=== Greenhouse ESP32 ===");

    // Инициализация датчиков
    dht.begin();
    pinMode(SOIL_MOISTURE_PIN, INPUT);
    pinMode(PH_PIN, INPUT);
    pinMode(EC_PIN, INPUT);

    // Подключение к WiFi
    WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
    Serial.print("Connecting to WiFi");
    while (WiFi.status() != WL_CONNECTED) {
        delay(500);
        Serial.print(".");
    }
    Serial.println();
    Serial.print("Connected! IP: ");
    Serial.println(WiFi.localIP());
    Serial.print("MAC: ");
    Serial.println(WiFi.macAddress());
}

// ==================== LOOP ====================
void loop() {
    unsigned long now = millis();

    if (now - lastSendTime >= SEND_INTERVAL_MS) {
        lastSendTime = now;
        sendSensorData();
        checkPendingCommands();
    }
}

// ==================== ЧТЕНИЕ ДАТЧИКОВ ====================
float readSoilMoisture() {
    int raw = analogRead(SOIL_MOISTURE_PIN);
    // Калибровка: 4095 = сухо (0%), 1500 = мокро (100%)
    float moisture = map(raw, 4095, 1500, 0, 100);
    return constrain(moisture, 0, 100);
}

float readPH() {
    int raw = analogRead(PH_PIN);
    // Линейная калибровка (подстроить под конкретный датчик)
    float voltage = raw * (3.3 / 4095.0);
    float ph = 7.0 + ((2.5 - voltage) / 0.18);
    return ph;
}

float readEC() {
    int raw = analogRead(EC_PIN);
    float voltage = raw * (3.3 / 4095.0);
    // Упрощённая формула (подстроить под конкретный TDS-метр)
    float ec = (133.42 * voltage * voltage * voltage
              - 255.86 * voltage * voltage
              + 857.39 * voltage) * 0.5;  // мкСм/см → мСм/см
    return ec / 1000.0;
}

// ==================== ОТПРАВКА ДАННЫХ ====================
void sendSensorData() {
    if (WiFi.status() != WL_CONNECTED) {
        Serial.println("WiFi disconnected, skipping...");
        return;
    }

    // Чтение датчиков
    float airTemp     = dht.readTemperature();
    float airHumidity = dht.readHumidity();
    float soilMoisture = readSoilMoisture();
    float ph = readPH();
    float ec = readEC();

    // Формируем JSON
    JsonDocument doc;
    doc["macAddress"]      = WiFi.macAddress();
    doc["firmwareVersion"] = "1.0.0";

    if (!isnan(airTemp))     doc["airTemperature"] = airTemp;
    if (!isnan(airHumidity)) doc["airHumidity"]    = airHumidity;

    doc["soilMoisture"]    = soilMoisture;
    doc["ph"]              = ph;
    doc["ec"]              = ec;

    // TODO: добавить чтение DS18B20 (soilTemperature), MH-Z19B (co2Concentration), BH1750 (lightIntensity)

    String jsonString;
    serializeJson(doc, jsonString);

    Serial.print("Sending: ");
    Serial.println(jsonString);

    // HTTP POST
    HTTPClient http;
    http.begin(SERVER_URL);
    http.addHeader("Content-Type", "application/json");

    int httpCode = http.POST(jsonString);

    if (httpCode > 0) {
        Serial.printf("Response code: %d\n", httpCode);
        if (httpCode == 200) {
            String response = http.getString();
            Serial.println("OK: " + response);
        }
    } else {
        Serial.printf("HTTP error: %s\n", http.errorToString(httpCode).c_str());
    }

    http.end();
}

// ==================== POLLING КОМАНД ====================
void checkPendingCommands() {
    if (WiFi.status() != WL_CONNECTED) return;

    // Для polling нужен deviceId — в реальном проекте сохранять после первой регистрации.
    // Здесь упрощённо: используем endpoint с MAC-адресом (можно расширить серверный API).

    // TODO: реализовать polling GET /api/actuators/{deviceId}/pending
    // и обработку команд для управления реле/актуаторами.
}
