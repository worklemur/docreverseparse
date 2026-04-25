# DocFlow

Небольшой проект электронного документооборота на Spring Boot 3. Можно загрузить документ, посмотреть HTML-представление, получить OCR-текст для PDF, сконвертировать HTML обратно в файл и подписать PDF видимым штампом.

В проекте есть backend на Java 17 и frontend на React/Vite. В production-сборке интерфейс отдается самим Spring Boot приложением.

## Что умеет

- Загружает `docx`, `pdf`, `xlsx`, `html`.
- Хранит документы в H2 in-memory базе.
- Строит HTML preview для загруженного файла.
- Для PDF сначала пробует прочитать текстовый слой, а если его нет, запускает OCR через Tesseract.
- Конвертирует HTML в `pdf`, `docx`, `xlsx`.
- Для PDF делает отдельный round-trip режим: `PDF -> hybrid HTML -> PDF`.
- Подписывает PDF PNG-изображением подписи и самоподписанным сертификатом, который создается при старте приложения.

## Стек

Backend:

- Java 17
- Spring Boot 3
- Spring Web, Data JPA, Validation
- H2
- PDFBox
- Tess4J
- Apache POI
- Jsoup
- Flying Saucer / OpenPDF
- Bouncy Castle

Frontend:

- React
- TypeScript
- Vite
- Tailwind CSS
- TanStack Query

## Запуск локально

Проще всего запускать через Maven Wrapper, он уже лежит в проекте.

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
./mvnw spring-boot:run
```

Если Maven установлен глобально, можно так:

```bash
mvn spring-boot:run
```

При Maven-сборке frontend собирается вместе с backend. Плагин скачивает Node.js в `frontend/node`, выполняет установку зависимостей и кладет собранный React в static resources Spring Boot.

## Tesseract

OCR нужен только для PDF без текстового слоя. Если планируется проверять такие файлы локально, должен быть установлен Tesseract и языковые данные `rus`/`eng`.

Для Windows пример переменной:

```powershell
$env:TESSDATA_PREFIX="C:\Program Files\Tesseract-OCR\tessdata"
```

В Docker это уже настроено.

## Docker

Сборка образа:

```bash
docker build -t docflow:local .
```

Запуск:

```bash
docker run --rm -p 8080:8080 docflow:local
```

Или через compose:

```bash
docker compose up --build
```

После запуска:

- интерфейс: `http://localhost:8080/`
- Swagger: `http://localhost:8080/swagger-ui.html`
- H2 console: `http://localhost:8080/h2-console`
- API документов: `http://localhost:8080/api/documents`

Для H2 используется JDBC URL:

```text
jdbc:h2:mem:docflow
```

## Frontend отдельно

Если нужно поработать только с интерфейсом:

```powershell
cd frontend
npm install
npm run dev
```

Vite откроется на `http://localhost:5173/`. Запросы `/api/**` проксируются на backend `http://localhost:8080`.

## Проверка

Backend-тесты:

```powershell
.\mvnw.cmd test "-Dskip.frontend=true"
```

Frontend-сборка:

```powershell
cd frontend
npm run build
```

Полная Maven-сборка:

```powershell
.\mvnw.cmd package
```

## API примеры

Загрузить документ:

```bash
curl -F "file=@sample.pdf" http://localhost:8080/api/documents/upload
```

Получить список:

```bash
curl http://localhost:8080/api/documents
```

Получить карточку документа:

```bash
curl http://localhost:8080/api/documents/{id}
```

Скачать оригинальный файл:

```bash
curl -L -o original.bin http://localhost:8080/api/documents/{id}/download
```

Получить HTML preview:

```bash
curl http://localhost:8080/api/documents/{id}/html
```

Получить OCR-текст:

```bash
curl http://localhost:8080/api/documents/{id}/ocr-text
```

Сконвертировать HTML в PDF:

```bash
curl -X POST http://localhost:8080/api/documents/convert \
  -H "Content-Type: application/json" \
  -d "{\"htmlContent\":\"<html><body><h1>DocFlow</h1><p>Test</p></body></html>\",\"targetFormat\":\"PDF\"}" \
  -o converted.pdf
```

Сконвертировать HTML в DOCX:

```bash
curl -X POST http://localhost:8080/api/documents/convert \
  -H "Content-Type: application/json" \
  -d "{\"htmlContent\":\"<html><body><h1>DocFlow</h1><p>Тестовый документ</p></body></html>\",\"targetFormat\":\"DOCX\"}" \
  -o converted.docx
```

Сконвертировать HTML-таблицу в XLSX:

```bash
curl -X POST http://localhost:8080/api/documents/convert \
  -H "Content-Type: application/json" \
  -d "{\"htmlContent\":\"<table><tr><th>Номер</th><th>Сумма</th></tr><tr><td>1</td><td>1000</td></tr></table>\",\"targetFormat\":\"XLSX\"}" \
  -o converted.xlsx
```

Подписать PDF:

```bash
curl -X POST http://localhost:8080/api/documents/{id}/sign \
  -F "signatureImage=@signature.png" \
  -F "password=changeit" \
  -o signed.pdf
```

Пароль сейчас не открывает внешний keystore. Он оставлен в API, потому что по заданию endpoint должен принимать пароль. Сертификат создается в памяти при старте приложения.

