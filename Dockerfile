FROM node:20-bookworm-slim AS frontend-build

WORKDIR /frontend

COPY frontend/package*.json ./
RUN npm ci

COPY frontend ./
RUN npm run build

FROM maven:3.9.9-eclipse-temurin-17

WORKDIR /app

# Устанавливаем Tesseract и языковые пакеты для OCR внутри контейнера.
RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        tesseract-ocr \
        tesseract-ocr-eng \
        tesseract-ocr-rus \
    && rm -rf /var/lib/apt/lists/*

ENV TESSDATA_PREFIX=/usr/share/tesseract-ocr/5/tessdata

COPY pom.xml .
RUN mvn -B -Dskip.frontend=true dependency:go-offline

COPY src ./src
COPY --from=frontend-build /frontend/dist ./frontend/dist
RUN mvn -B package -DskipTests -Dskip.frontend=true

EXPOSE 8080

CMD ["java", "-jar", "target/docflow-0.0.1-SNAPSHOT.jar"]
