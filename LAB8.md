# Лабораторная №8 — Docker и Jenkins

В этой лабораторной запускаем Task Manager в Docker и настраиваем Jenkins. После нового коммита Jenkins сам запускает тесты, собирает образ и обновляет приложение.

## Что понадобится

- Docker Desktop в режиме Linux-контейнеров с Docker Compose v2.
- Git.
- Интернет при первом запуске, чтобы скачать образы, зависимости Maven и плагины Jenkins.

Java, Maven и PostgreSQL отдельно устанавливать не нужно. Они запускаются в контейнерах. У приложения в Docker своя база данных. Если Task Manager уже запущен через Maven, остановите его через Ctrl+C, чтобы освободить порт 8081. Jenkins будет работать на порту 8090.

Все команды выполняем в PowerShell из папки `task-manager`, где лежит `pom.xml`.

## 1. Проверяем Docker и Git

Запускаем Docker Desktop, ждём, пока он загрузится, и выполняем:

```powershell
docker version
docker compose version
git --version
```

Если Docker Desktop ещё не установлен, см. [инструкцию для Windows](https://docs.docker.com/desktop/setup/install/windows-install/).

## 2. Готовим Git-репозиторий

Jenkins будет брать код из локального репозитория. GitHub для этого не нужен. Если в папке проекта ещё нет репозитория, создаём его и делаем первый коммит:

```powershell
git init -b main
git add .
git commit -m "Initial Task Manager with CI/CD"
```

Если Git попросит имя и почту, указываем их для этого репозитория и повторяем команду:

```powershell
git config user.name "Student"
git config user.email "student@example.com"
git commit -m "Initial Task Manager with CI/CD"
```

Если репозиторий уже есть, для шагов ниже нужна локальная ветка `main` с коммитом, в котором есть `Jenkinsfile`.

## 3. Запускаем Jenkins

```powershell
docker compose -f compose.jenkins.yaml up -d --build
```

Открываем [Jenkins](http://localhost:8090). При первом запуске он попросит пароль. Получаем его такой командой:

```powershell
docker compose -f compose.jenkins.yaml exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

В мастере настройки выбираем рекомендованные плагины, создаём пользователя с правами администратора и подтверждаем адрес `http://localhost:8090/`. Pipeline, Git и Stage View уже есть в образе.

Проверяем, что Jenkins видит Docker и последний коммит:

```powershell
docker compose -f compose.jenkins.yaml exec jenkins docker version
docker compose -f compose.jenkins.yaml exec jenkins docker compose version
docker compose -f compose.jenkins.yaml exec jenkins git -C /project log -1 --oneline
```

## 4. Настраиваем Pipeline

1. В Jenkins нажимаем **New Item**, вводим имя `Task Manager`, выбираем **Pipeline** и нажимаем **OK**.
2. В разделе **Pipeline** выбираем **Pipeline script from SCM** в поле **Definition**.
3. В поле **SCM** выбираем **Git**, в **Repository URL** вводим `file:///project`, в **Credentials** оставляем **None**.
4. В **Branch Specifier** указываем `*/main`, а в **Script Path** — `Jenkinsfile`.
5. Снимаем галочку **Lightweight checkout**, чтобы Jenkins использовал обычный Git checkout.
6. Нажимаем **Save**, затем **Build Now**.

Первый запуск делаем вручную, чтобы включилась проверка коммитов (`pollSCM`). После этого Jenkins раз в минуту проверяет ветку `main`. Чтобы запустилась новая сборка, изменения надо закоммитить.

У сборки пять этапов:

1. **Checkout** — Jenkins забирает код из Git.
2. **Test** — запускает тесты JUnit через Maven.
3. **Build** — собирает Docker-образ приложения.
4. **Deploy** — запускает или обновляет контейнеры через Docker Compose.
5. **Smoke test** — проверяет, что открывается главная страница и API может получить список задач из базы.

После успешной сборки открываем [Task Manager](http://localhost:8081). Проверяем, что контейнеры приложения и базы запущены:

```powershell
docker compose ps
```

## 5. Проверяем автоматическое обновление

Сначала создаём в приложении задачу «Проверить CI/CD» со сроком `02/12/2026`. Потом меняем заголовок на главной странице и делаем коммит в `main`:

```powershell
$p = 'resources/static/index.html'
(Get-Content $p -Raw -Encoding utf8).Replace('Мои задачи</h1>', 'Мои задачи — CI/CD</h1>') | Set-Content $p -Encoding utf8
git add resources/static/index.html
git commit -m "Update page title"
```

Ждём, пока Jenkins сам запустит сборку. Открываем **Stage View** и **Console Output**, чтобы посмотреть, как она прошла. После успешной сборки обновляем страницу приложения. Если нужно, нажимаем Ctrl+F5. Должен появиться новый заголовок, а созданная задача должна остаться в списке.

## 6. Что показать на видео

- Файлы `Dockerfile`, `compose.yaml` и `Jenkinsfile`.
- Задание в Jenkins, пять этапов первой сборки, результаты тестов Maven и итог `SUCCESS` в **Console Output**.
- Запущенные контейнеры (`docker compose ps`) и приложение в браузере.
- Создание задачи, изменение заголовка и коммит.
- Автоматический запуск второй сборки, новый заголовок и задачу, которая осталась после обновления.

Дополнительно можно временно сделать один тест падающим и закоммитить это изменение. Тогда в Jenkins будет видно, что этап **Deploy** пропущен. После проверки возвращаем тест отдельным коммитом.

## Как запустить приложение без Jenkins

```powershell
docker compose up -d --build --wait
```

Открываем [Task Manager](http://localhost:8081). PostgreSQL тоже запустится в Docker. Ручной запуск и обновление через Jenkins делаем по очереди.

## Как остановить контейнеры

```powershell
docker compose down
docker compose -f compose.jenkins.yaml down
```

Задачи и настройки Jenkins остаются в томах Docker. Флаг `-v` при остановке удаляет эти тома.

## Ограничения

Это учебная настройка для своего компьютера. Jenkins работает от `root`, читает локальный репозиторий и может управлять Docker. Поэтому не открываем доступ к Jenkins из интернета и не запускаем чужие Pipeline без проверки. Тестовый пароль базы — `postgres`. Подключиться к базе по её порту можно внутри сети Docker Compose.

Если проверка после **Deploy** упадёт, Jenkins сам предыдущую версию не вернёт. Для рабочего сервера понадобятся отдельный агент Jenkins, хранение паролей в секрете, реестр Docker-образов и ограничение доступа.

Файлы конфигурации проверили. Полный запуск Docker и Jenkins ещё нужно пройти на компьютере с Docker Desktop.
