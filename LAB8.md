# Лабораторная №8 — Docker и Jenkins

Цель: развернуть Task Manager в Docker и настроить CI/CD в Jenkins.

## Что нужно

- Docker Desktop с Linux containers (запущенный Docker Engine, Docker Compose v2).
- Git.
- Интернет для загрузки образов, Maven-зависимостей и плагинов Jenkins при первом запуске.

Java, Maven и PostgreSQL на Windows для этого варианта не нужны: всё запускается в контейнерах. База в Docker отдельная от базы PostgreSQL на Windows. Остановите предыдущий запуск приложения (`Ctrl+C` в его терминале), чтобы освободить порт 8081. Jenkins использует порт 8090.

Все команды ниже выполняются в PowerShell из каталога `task-manager` (рядом с `pom.xml`).

## 1. Проверка Docker

```powershell
docker version
docker compose version
git --version
```

Если Docker не установлен: https://docs.docker.com/desktop/setup/install/windows-install/ . После установки запустить Docker Desktop и дождаться доступности Docker Engine.

## 2. Создание локального Git-репозитория

Новый архив не содержит `.git`. В нём создаём репозиторий, чтобы Jenkins мог отслеживать коммиты. GitHub не требуется.

```powershell
git init -b main
git add .
git commit -m "Initial Task Manager with CI/CD"
```

Если Git требует имя и адрес, задать их для этого репозитория и повторить commit:

```powershell
git config user.name "Student"
git config user.email "student@example.com"
git commit -m "Initial Task Manager with CI/CD"
```

## 3. Запуск Jenkins

```powershell
docker compose -f compose.jenkins.yaml up -d --build
```

Открыть http://localhost:8090. Для разблокировки Jenkins получить начальный пароль:

```powershell
docker compose -f compose.jenkins.yaml exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

Далее пройти мастер настройки: установить рекомендованные плагины (Pipeline, Git и Stage View уже включены в образ), создать локального администратора, подтвердить адрес Jenkins `http://localhost:8090/`.

Проверить, что Jenkins имеет доступ к Docker и Git:

```powershell
docker compose -f compose.jenkins.yaml exec jenkins docker version
docker compose -f compose.jenkins.yaml exec jenkins docker compose version
docker compose -f compose.jenkins.yaml exec jenkins git -C /project log -1 --oneline
```

## 4. Создание Pipeline

1. Jenkins → New Item → имя `Task Manager` → Pipeline → OK.
2. В разделе Pipeline: Definition = `Pipeline script from SCM`.
3. SCM = Git, Repository URL = `file:///project`, Credentials = None.
4. Branch Specifier = `*/main`, Script Path = `Jenkinsfile`.
5. Снять галочку Lightweight checkout (для демонстрации используется обычный Git checkout).
6. Save → Build Now.

Первый запуск выполняется вручную, чтобы зарегистрировать триггер `pollSCM`. Далее Jenkins проверяет локальную ветку main каждую минуту и запускает сборку при новом коммите. Сохранение файла без коммита не запускает сборку.

Стадии: Checkout (Git), Test (JUnit/Maven), Build (Docker-образ), Deploy (Docker Compose), Smoke test (HTTP-запросы к веб-странице и API с обращением к PostgreSQL).

После успешного pipeline открыть http://localhost:8081. Контейнеры приложения и PostgreSQL созданы самим Jenkins.

```powershell
docker compose ps
```

## 5. Демонстрация автоматического обновления

Сначала создать через интерфейс произвольную задачу, например «Проверить CI/CD», со сроком 02/12/2026.

Изменить видимый текст главной страницы:

```powershell
$p = 'resources/static/index.html'
(Get-Content $p -Raw -Encoding utf8).Replace('Мои задачи</h1>', 'Мои задачи — CI/CD</h1>') | Set-Content $p -Encoding utf8
git add resources/static/index.html
git commit -m "Update page title"
```

Не нажимать Build Now во второй раз: дождаться появления нового запуска через SCM polling. Открыть его Stage View и Console Output. После успешного деплоя обновить страницу http://localhost:8081 (при необходимости Ctrl+F5): заголовок поменялся, ранее созданная задача сохранилась. Это показывает автоматическую доставку изменений и постоянство данных.

## 6. Что записать на видео

- Показать `Dockerfile`, `compose.yaml`, `Jenkinsfile`.
- Показать job в Jenkins и первый запуск: Checkout → Test → Build → Deploy → Smoke test. В Console Output найти результаты Maven Tests и SUCCESS.
- Показать запущенные контейнеры (`docker compose ps`) и приложение в браузере.
- Создать задачу и изменить заголовок страницы, сделать Git commit.
- Показать автоматически запущенную следующую сборку, её успешный результат, новый заголовок и сохранённую задачу.

Можно отдельно запустить проверку отказа CI: временно изменить тест на падающий, закоммитить, показать, что Deploy пропущен, затем вернуть тест отдельным коммитом. Это не обязательно.

## Запуск приложения без Jenkins

```powershell
docker compose up -d --build --wait
```

Открыть http://localhost:8081. Этот режим также не требует установленного PostgreSQL на хосте. Не запускать одновременно ручное обновление и сборку Jenkins.

## Остановка

```powershell
docker compose down
docker compose -f compose.jenkins.yaml down
```

Данные PostgreSQL и настройки Jenkins остаются в именованных томах. Не добавлять `-v`, если не нужно их удалять.

## Ограничения

Стенд локальный, для учебного задания. Jenkins запускается от root с доступом к Docker socket и разрешённым checkout локального репозитория, что даёт ему широкие права на Docker Engine. Не публиковать Jenkins в интернет и не запускать непроверенные Pipeline. Пароль базы `postgres` используется только в закрытой сети локального Docker Compose, порт PostgreSQL на хосте не опубликован. Автоматического отката при ошибке после Deploy нет. Для production нужны отдельный агент, секреты, registry и безопасная схема доступа.

Конфигурация проверена статически; полноценный запуск Docker/Jenkins необходимо выполнить на компьютере с Docker Desktop.
