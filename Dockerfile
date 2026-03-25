# ─── Stage 1: сборка ─────────────────────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-21-alpine AS builder

WORKDIR /app

# Копируем pom.xml отдельно — чтобы зависимости кешировались отдельным слоем
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Копируем исходники и собираем JAR (без тестов)
COPY src ./src
RUN mvn package -DskipTests -B

# ─── Stage 2: runtime ────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=builder /app/target/monitoring-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
