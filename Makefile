# Makefile для проекта JetpackDays

# Цвета и шрифт для вывода в консоль
YELLOW=\033[1;33m
GREEN=\033[1;32m
RED=\033[1;31m
BOLD=\033[1m
RESET=\033[0m

# Канал дистрибуции: rustore или github (по умолчанию)
FLAVOR ?= github
FLAVOR_TITLE := $(if $(filter rustore,$(FLAVOR)),Rustore,Github)
ifeq ($(filter rustore github,$(FLAVOR)),)
    $(error Unknown FLAVOR=$(FLAVOR). Expected: rustore, github)
endif

# Репозиторий с секретами для подписи (SSH)
SECRETS_REPO = git@github.com:easydev991/android-secrets.git
SECRETS_DIR = jetpackdays

# Глобальные настройки шелла
SHELL := /bin/bash
.ONESHELL:

# Prerequisite для gradle-целей: гарантирует .secrets/keystore и app/google-services.json
# (см. _ensure_secrets ниже). Не триггерит лишний git clone на каждой dev-итерации.

## help: Показать это справочное сообщение
help:
	@echo "Доступные команды Makefile:"
	@echo ""
	@sed -n 's/^##//p' ${MAKEFILE_LIST} | \
	awk -F ':' -v bold="$(BOLD)" -v reset="$(RESET)" '{ lines[NR] = $$0; if ($$0 ~ /^ [A-Za-z_]/ && length($$1) - 1 > w) w = length($$1) - 1 } \
	END { for (i = 1; i <= NR; i++) { line = lines[i]; \
	if (line !~ /^ [A-Za-z_]/) { printf "  %s  %s\n", sprintf("%-" w "s", ""), line; continue } \
	nf = split(line, f, ":"); name = f[1]; sub(/^ /, "", name); \
	if (nf == 1) { printf "  %s%s%s\n", bold, name, reset; continue } \
	desc = f[2]; for (j = 3; j <= nf; j++) desc = desc ":" f[j]; \
	printf "  %s%s%s  %s\n", bold, sprintf("%-" w "s", name), reset, desc } }'
	@echo ""

# Сборка проекта
## build: Собрать debug APK. Использование: make build FLAVOR=rustore (по умолчанию FLAVOR=github).
build: _ensure_secrets
	./gradlew assemble$(FLAVOR_TITLE)Debug

## clean: Очистка кеша проекта
clean:
	./gradlew clean

# Тестирование
## test: Запуск unit-тестов (JVM, без устройства). Использование: make test FLAVOR=github.
test: _ensure_secrets
	@if [ -f scripts/test_report.py ]; then chmod +x scripts/test_report.py; fi
	@$(MAKE) scripts-test
	# Отчёт запускается ВСЕГДА (даже при упавшей
	# сборке), но exit код gradle не глотается — иначе ошибка компиляции оставила
	# бы протухшие XML и make test показал бы зелёный отчёт прошлого прогона.
	./gradlew test$(FLAVOR_TITLE)DebugUnitTest --console=plain; BUILD_STATUS=$$?; \
	python3 scripts/test_report.py; REPORT_STATUS=$$?; \
	if [ $$BUILD_STATUS -ne 0 ]; then \
		printf "$(RED)[FAIL] СБОРКА ПРОВАЛИЛАСЬ (exit=$$BUILD_STATUS) — отчёт может быть от предыдущего прогона$(RESET)\n"; \
		exit $$BUILD_STATUS; \
	fi; \
	exit $$REPORT_STATUS

## scripts-test: Запуск unit-тестов Python-скриптов (каталоги — параллельно)
# Каталоги независимы (каждый тест работает в своём tmpdir), поэтому гоняются
# параллельно рекурсивным make -j; падение любого каталога валит цель. Один
# каталог — одна явная под-цель: шаблонные правила для phony-целей Make 3.81
# не строит.
UNITTEST_DIRS := scripts tools/release/scripts
define unittest_dir_target
unittest-$(subst /,_,$1):
	python3 -m unittest discover -s $1 -p "*_test.py"
endef
$(foreach d,$(UNITTEST_DIRS),$(eval $(call unittest_dir_target,$(d))))
scripts-test:
	@$(MAKE) --no-print-directory -j4 $(foreach d,$(UNITTEST_DIRS),unittest-$(subst /,_,$(d)))
.PHONY: $(foreach d,$(UNITTEST_DIRS),unittest-$(subst /,_,$(d)))

## guard_domain: Guard-тест чистоты домена (DomainPurityTest); вызывается pre-commit хуком
guard_domain: _ensure_secrets
	./gradlew test$(FLAVOR_TITLE)DebugUnitTest --tests "com.dayscounter.domain.DomainPurityTest" --quiet

## android-test: Запуск интеграционных тестов на Android устройстве. ANDROID_TEST_FILTER=ClassName#method фильтрует один тест/класс для быстрой итерации. Использование: make android-test FLAVOR=github.
android-test: _ensure_secrets _ensure_animations_off _require_device
	@if [ -f scripts/android_test_report.py ]; then chmod +x scripts/android_test_report.py; fi
	# ponytail: timeout_msec=60000 — каждый тест получает жёсткий потолок 60с: зависание
	# (например, гонка waitForIdle при rotation на эмуляторе) превращается в падение теста,
	# а не в бесконечное висение прогона.
	zsh scripts/gradle_heartbeat.sh ./gradlew connected$(FLAVOR_TITLE)DebugAndroidTest --console=plain $(ANDROID_TEST_FILTER_FLAGS) -Pandroid.testInstrumentationRunnerArguments.timeout_msec=60000
	ANDROID_TEST_GRADLE_EXIT_CODE=$$? python3 scripts/android_test_report.py $(FLAVOR)Debug \
		|| { $(call set_animation_scales,1,warn,$(RED)Отчёт не прошёл, но анимации восстановлены$(RESET)); exit 1; }; \
	$(call set_animation_scales,1,warn,$(GREEN)Анимации восстановлены (масштабы 1.0)$(RESET))

# ponytail: ANDROID_TEST_FILTER пробрасывается в gradle как -Pandroid.testInstrumentationRunnerArguments.class=...
# Пустое значение не передаётся, чтобы не ломать прогон без фильтра.
ANDROID_TEST_FILTER_FLAGS = $(if $(ANDROID_TEST_FILTER),-Pandroid.testInstrumentationRunnerArguments.class=$(ANDROID_TEST_FILTER),)

## memory-check: LeakCanary-прогон только по leak-тестам. Требует подключённого эмулятора. Использование: make memory-check FLAVOR=github.
memory-check: ANDROID_TEST_FILTER = com.dayscounter.ui.screens.root.MemoryLeakRegressionTest
memory-check: android-test

## seed-demo-db: Заполнить БД debug-приложения на устройстве/эмуляторе демо-записями (12 шт., достаточно для показа поля поиска) для ручных тестов. Использование: make seed-demo-db [FLAVOR=github]. Требует пустую БД и установленное приложение; очистка — экран «Ещё» → «Очистить данные»
seed-demo-db: _ensure_secrets _require_device
	@adb shell pm path com.dayscounter >/dev/null 2>&1 || { printf "$(RED)Приложение не установлено — сначала make install$(RESET)\n"; exit 1; }
	@./gradlew assemble$(FLAVOR_TITLE)DebugAndroidTest --console=plain
	adb install -r app/build/outputs/apk/androidTest/$(FLAVOR)/debug/app-$(FLAVOR)-debug-androidTest.apk
	# Ручной am instrument, НЕ connected-задача Gradle: она делает uninstall
	# APK после прогона и стёрла бы данные; uninstall тестового APK ниже
	# снимает только androidTest-пакет, данные приложения остаются.
	# Успех распознаём по '^OK': am instrument всегда exit 0, даже при FAILURES.
	@OUT=$$(adb shell am instrument -w -e class com.dayscounter.tools.DemoDataSeederTest \
		-e seedDemo true com.dayscounter.test/androidx.test.runner.AndroidJUnitRunner); \
	printf "%s\n" "$$OUT"; \
	echo "$$OUT" | grep -q "^OK" || { printf "$(RED)Заполнение не выполнено — см. ошибку выше (например, БД не пуста: очистите на экране «Ещё»)$(RESET)\n"; \
		adb uninstall com.dayscounter.test >/dev/null 2>&1 || true; exit 1; }
	@adb uninstall com.dayscounter.test >/dev/null 2>&1 || true
	@printf "$(GREEN)Демо-записи добавлены. Очистка — экран «Ещё» → «Очистить данные»$(RESET)\n"

## test-all: Запуск всех тестов (unit + интеграционные)
test-all: _ensure_secrets
	@echo ""
	@echo "Все тесты выполнены"
	@echo "Unit: app/build/test-results/"
	@echo "Интеграционные: app/build/reports/androidTests/connected/$(FLAVOR)Debug/index.html"

## emulator-fast: Отключить анимации эмулятора для ускорения androidTest. Вызывать после каждого старта эмулятора; откат — те же три команды со значением 1.
# Макрос set_animation_scales: $(1)=масштаб, $(2)=fail|warn (реакция на неуспех read-back),
# $(3)=метка успеха. Запись сверяется read-back: масштабы умеют сами откатываться
# в 1.0 уже после записи (дрейф на стороне системы эмулятора; наблюдалось 2026-10-08 —
# это дало ×3 к длительности прогонов) — запись не прижилась → fail exit 1 / warn.
define set_animation_scales
FAILED=0; \
for k in window_animation_scale transition_animation_scale animator_duration_scale; do \
	adb shell settings put global $$k $(1); \
	V=$$(adb shell settings get global $$k | tr -d '\r'); \
	if [ "$$V" != "$(1)" ]; then \
		printf "$(RED)[FAIL] $$k = $$V (ожидалось $(1)) — запись не прижилась$(RESET)\n"; \
		FAILED=1; \
	fi; \
done; \
if [ $$FAILED -ne 0 ]; then \
	if [ "$(2)" = "fail" ]; then exit 1; else printf "$(YELLOW)Не удалось выставить масштабы анимаций (прогон не валим)$(RESET)\n"; fi; \
else \
	printf "$(3)\n"; \
fi
endef

emulator-fast:
	@$(call set_animation_scales,0,fail,$(GREEN)Анимации выключены (read-back сверен)$(RESET))

# preflight: без живого девайса падаем сразу с внятным сообщением, а не после долгой сборки APK
_require_device:
	@if ! adb get-state >/dev/null 2>&1; then \
		printf "$(RED)[FAIL] Нет подключённого устройства/эмулятора (adb devices пуст)$(RESET)\n"; \
		exit 1; \
	fi

# preflight release-smoke: гейт адресует только эмулятор (adb -e), чтобы
# uninstall с данными приложения никогда не попадал на физический девайс
_require_emulator:
	@if ! adb -e get-state >/dev/null 2>&1; then \
		printf "$(RED)[FAIL] Нет запущенного эмулятора (или их несколько — adb -e неоднозначен)$(RESET)\n"; \
		exit 1; \
	fi

# дрейф масштабов после записи — чиним перед каждым прогоном (эмулятора нет — no-op)
_ensure_animations_off:
	@if [ "$$(adb get-serialno 2>/dev/null)" = "unknown" ]; then exit 0; fi; \
	$(MAKE) --no-print-directory emulator-fast

# Анализ кода
## lint: Запуск ktlint, detekt, markdownlint и Android Lint (проверка)
lint: lint-android
	./gradlew ktlintCheck
	./gradlew app:detekt
	@if command -v markdownlint >/dev/null 2>&1; then \
		markdownlint "**/*.md" ".agents/rules/*.md"; \
	else \
		echo "$(YELLOW)markdownlint-cli не установлен. Для установки: npm install -g markdownlint-cli$(RESET)"; \
	fi

## lint-android: Запуск Android Lint для обоих flavor (github, rustore)
lint-android:
	./gradlew lintGithubDebug lintRustoreDebug

## format: Форматирование кода (ktlint + detekt с исправлениями) и Markdown-файлов
format:
	./gradlew ktlintFormat
	./gradlew app:detekt -Pdetekt.autoCorrect=true
	@if command -v markdownlint >/dev/null 2>&1; then \
		markdownlint --fix "**/*.md" ".agents/rules/*.md"; \
	else \
		echo "$(YELLOW)markdownlint-cli не установлен. Для установки: npm install -g markdownlint-cli$(RESET)"; \
	fi

# Сборка и запуск всех проверок
## check: Полная проверка (сборка + тесты + линтер)
check: build test
	./gradlew ktlintCheck detekt

# Установка приложения
## install: Установить debug APK на подключённое устройство. Использование: make install FLAVOR=rustore (по умолчанию FLAVOR=github).
install: _ensure_secrets
	./gradlew install$(FLAVOR_TITLE)Debug

## _load_secrets: Загрузить секреты из SSH-репозитория во временную директорию
_load_secrets:
	@printf "$(YELLOW)Загрузка секретов из репозитория по SSH...$(RESET)\\n"
	@TEMP_DIR=$$(mktemp -d); \
	trap "rm -rf $$TEMP_DIR" EXIT; \
	printf "$(YELLOW)Клонирую репозиторий $(SECRETS_REPO)...$(RESET)\\n"; \
	if ! git clone --depth 1 $(SECRETS_REPO) "$$TEMP_DIR" 2>/dev/null; then \
		printf "$(RED)Ошибка: не удалось клонировать репозиторий$(RESET)\\n"; \
		printf "$(YELLOW)Проверьте SSH-доступ к GitHub: ssh -T git@github.com$(RESET)\\n"; \
		exit 1; \
	fi; \
	mkdir -p .secrets; \
	cp -r "$$TEMP_DIR/$(SECRETS_DIR)/*" .secrets/ 2>/dev/null || cp -r "$$TEMP_DIR/$(SECRETS_DIR)"/* .secrets/; \
	cp .secrets/google-services.json app/google-services.json; \
	sed -i.tmp 's|^KEYSTORE_FILE=.*|KEYSTORE_FILE=.secrets/keystore/$(APP_NAME)-release.keystore|' .secrets/secrets.properties && rm -f .secrets/secrets.properties.tmp; \
	printf "$(GREEN)Секреты загружены успешно$(RESET)\\n"

## _ensure_secrets: Обёртка над _load_secrets — триггерит SSH-клонирование только если .secrets/keystore или app/google-services.json отсутствуют
_ensure_secrets:
	@if [ ! -d .secrets ] || [ ! -f app/google-services.json ]; then $(MAKE) _load_secrets; fi

# Гейт SKIP_SMOKE — общий хвост apk/rustore/rustore-draft: смоук release
# или пропуск с предупреждением. `|| exit 1` обязателен: под .ONESHELL (GNU make
# >= 3.82) рецепт исполняется одним shell-вызовом без set -e, и провал строки
# посередине не остановил бы его до publish (Apple make 3.81 .ONESHELL игнорирует).
# $(1) — flavor смоука: вызывающая цель указывает публикуемый flavor явно
# (rustore/rustore-draft публикуют rustore-AAB независимо от FLAVOR).
define maybe_release_smoke
	@if [ -z "$(SKIP_SMOKE)" ]; then $(MAKE) release-smoke FLAVOR=$(1) || exit 1; else \
		printf "$(YELLOW)SKIP_SMOKE=1 — release-smoke пропущен$(RESET)\n"; \
	fi
endef

## apk: Создать подписанный APK для релизной конфигурации (без повышения версии, смоук release на эмуляторе). Использование: make apk FLAVOR=rustore (по умолчанию FLAVOR=github). Файл: $(APP_NAME){VERSION_CODE}.apk
apk: _ensure_secrets
	@printf "$(YELLOW)Создаю релизный APK ($(FLAVOR))...$(RESET)\n"
	@./gradlew assemble$(FLAVOR_TITLE)Release --console=plain
	@VERSION_CODE=$$(grep "^VERSION_CODE=" gradle.properties | cut -d'=' -f2); \
	VERSION_NAME=$$(grep "^VERSION_NAME=" gradle.properties | cut -d'=' -f2); \
	OUTPUT_FILE="$(APP_NAME)$$VERSION_CODE.apk"; \
	cp app/build/outputs/apk/$(FLAVOR)/release/app-$(FLAVOR)-release.apk "$$OUTPUT_FILE"; \
	printf "$(GREEN)APK создан: $$OUTPUT_FILE$(RESET)\n"; \
	printf "$(YELLOW)Версия: $$VERSION_NAME (build $$VERSION_CODE)$(RESET)\n"
	@$(call maybe_release_smoke,$(FLAVOR))

# release-smoke: смоук-гейт release-сборки на эмуляторе — ловит release-only
# регрессии (R8/proguard-правила, resource shrinking), невидимые debug-тестам.
## release-smoke: Смоук release-APK на эмуляторе: собрать, установить, запустить, убедиться в отсутствии краша при старте, снести приложение. Использование: make release-smoke FLAVOR=rustore (по умолчанию github). Требует запущенный эмулятор; СТИРАЕТ данные $(SMOKE_PACKAGE) на эмуляторе (демо-данные: make install && make seed-demo-db). Вызывается автоматически из apk/rustore/rustore-draft; SKIP_SMOKE=1 — пропустить
release-smoke: _ensure_secrets _require_emulator
	@printf "$(YELLOW)Смоук release-APK ($(FLAVOR)): сборка...$(RESET)\n"
	@./gradlew assemble$(FLAVOR_TITLE)Release --console=plain
	@OUTPUT_FILE="app/build/outputs/apk/$(FLAVOR)/release/app-$(FLAVOR)-release.apk"; \
	[ -f "$$OUTPUT_FILE" ] || { printf "$(RED)Release-APK не найден: $$OUTPUT_FILE$(RESET)\n"; exit 1; }; \
	printf "$(YELLOW)Устанавливаю $$OUTPUT_FILE на эмулятор...$(RESET)\n"; \
	adb -e uninstall $(SMOKE_PACKAGE) >/dev/null 2>&1; \
	adb -e install "$$OUTPUT_FILE" >/dev/null || { printf "$(RED)Установка $$OUTPUT_FILE не удалась$(RESET)\n"; exit 1; }; \
	adb -e logcat -c; \
	printf "$(YELLOW)Запускаю и жду $(SMOKE_WAIT) с...$(RESET)\n"; \
	adb -e shell am start -n $(SMOKE_PACKAGE)/.MainActivity; \
	sleep $(SMOKE_WAIT); \
	PID=$$(adb -e shell pidof $(SMOKE_PACKAGE) | tr -d '\r'); \
	CRASHES=$$(adb -e logcat -d -b crash 2>/dev/null | grep -c "$(SMOKE_PACKAGE)" || true); \
	if [ -z "$$PID" ] || [ "$$CRASHES" != "0" ]; then \
		printf "$(RED)СМОУК ПРОВАЛЕН ($(FLAVOR)): процесс $$(if [ -z "$$PID" ]; then echo 'не жив'; else echo жив; fi), записей краша: $$CRASHES$(RESET)\n"; \
		adb -e logcat -d -b crash 2>/dev/null | tail -40; \
	else \
		printf "$(GREEN)Смоук пройден: release ($(FLAVOR)) запустился без краша$(RESET)\n"; \
	fi; \
	adb -e shell am force-stop $(SMOKE_PACKAGE) >/dev/null 2>&1; \
	adb -e uninstall $(SMOKE_PACKAGE) >/dev/null 2>&1; \
	if [ -z "$$PID" ] || [ "$$CRASHES" != "0" ]; then exit 1; fi; \
	printf "$(YELLOW)Данные $(SMOKE_PACKAGE) на эмуляторе стёрты — при необходимости: make install && make seed-demo-db$(RESET)\n"

# Настройка окружения
## setup: Установка и настройка инструментов для локальной разработки (markdownlint-cli)
setup:
	@$(MAKE) _check_markdownlint
	@$(MAKE) setup_ssh
	@$(MAKE) setup_git_hooks

## _check_markdownlint: Проверка наличия markdownlint-cli
_check_markdownlint:
	@printf "\n"
	@printf "$(YELLOW)Проверка markdownlint-cli...$(RESET)\n"
	@if ! command -v npm >/dev/null 2>&1; then \
		printf "$(RED)Ошибка: Node.js/npm не установлен. Установите Node.js с https://nodejs.org/$(RESET)\n"; \
		exit 1; \
	fi
	@if ! command -v markdownlint >/dev/null 2>&1; then \
		printf "Установка markdownlint-cli...\n"; \
		npm install -g markdownlint-cli; \
	else \
		printf "$(GREEN)markdownlint-cli уже установлен$(RESET)\n"; \
	fi

## setup_ssh: Настраивает SSH-доступ к GitHub (проверка, создание ключа при необходимости)
setup_ssh:
	@printf "$(YELLOW)Проверка SSH-доступа к GitHub...$(RESET)\n"
	@if ssh -T git@github.com 2>&1 | grep -q "successfully authenticated"; then \
		printf "$(GREEN)SSH-доступ к GitHub уже настроен$(RESET)\n"; \
		exit 0; \
	fi
	@# Проверка наличия jq
	@if ! command -v jq >/dev/null 2>&1; then \
		printf "$(YELLOW)Утилита jq не найдена. Устанавливаю через Homebrew...$(RESET)\n"; \
		if command -v brew >/dev/null 2>&1; then brew install jq; else printf "$(RED)Homebrew не найден. Установите jq вручную и повторите.$(RESET)\n"; exit 1; fi; \
	fi
	@# Создание каталога ~/.ssh при необходимости
	@if [ ! -d $$HOME/.ssh ]; then \
		mkdir -p $$HOME/.ssh; \
		printf "$(GREEN)Создана папка ~/.ssh$(RESET)\n"; \
	fi
	@# Создание ключа, если отсутствует
	@if [ ! -f $$HOME/.ssh/id_ed25519 ]; then \
		read -p "Введите email для комментария ключа: " KEY_EMAIL; \
		while [ -z "$$KEY_EMAIL" ]; do read -p "Email не может быть пустым. Введите email: " KEY_EMAIL; done; \
		printf "$(YELLOW)Создаю новый SSH-ключ id_ed25519...$(RESET)\n"; \
		ssh-keygen -t ed25519 -N "" -C "$$KEY_EMAIL" -f $$HOME/.ssh/id_ed25519; \
	else \
		printf "$(GREEN)SSH-ключ $$HOME/.ssh/id_ed25519 уже существует$(RESET)\n"; \
	fi
	@# Запуск ssh-agent и добавление ключа
	@eval "$$((ssh-agent -s) 2>/dev/null)" >/dev/null || true
	@ssh-add -K $$HOME/.ssh/id_ed25519 >/dev/null 2>&1 || ssh-add $$HOME/.ssh/id_ed25519 >/dev/null 2>&1 || true
	@# Настройка ~/.ssh/config для github.com
	@CONFIG_FILE="$$HOME/.ssh/config"; \
	HOST_ENTRY="Host github.com\n  HostName github.com\n  User git\n  AddKeysToAgent yes\n  UseKeychain yes\n  IdentityFile $$HOME/.ssh/id_ed25519\n"; \
	if [ -f "$$CONFIG_FILE" ]; then \
		if ! grep -q "Host github.com" "$$CONFIG_FILE"; then \
			echo "$$HOST_ENTRY" >> "$$CONFIG_FILE"; \
			printf "$(GREEN)Добавлена секция для github.com в ~/.ssh/config$(RESET)\n"; \
		else \
			printf "$(GREEN)Секция для github.com уже есть в ~/.ssh/config$(RESET)\n"; \
		fi; \
	else \
		echo "$$HOST_ENTRY" > "$$CONFIG_FILE"; \
		chmod 600 "$$CONFIG_FILE"; \
		printf "$(GREEN)Создан ~/.ssh/config с секцией для github.com$(RESET)\n"; \
	fi
	@# Предложение добавить публичный ключ в аккаунт GitHub через API
	@printf "$(YELLOW)Добавление публичного ключа в ваш аккаунт GitHub через API...$(RESET)\n"; \
	printf "Требуется персональный токен GitHub с правом 'admin:public_key'.\n"; \
	read -p "Добавить ключ в GitHub через API? [y/N]: " ADD_GH; \
	if [[ "$$ADD_GH" =~ ^[Yy]$$ ]]; then \
		read -p "Введите ваш GitHub Personal Access Token: " TOKEN; \
		read -p "Введите название для SSH-ключа (например, 'work-macbook'): " TITLE; \
		if [ -z "$$TITLE" ]; then TITLE="JetpackDays key"; fi; \
		PUB_KEY=$$(cat $$HOME/.ssh/id_ed25519.pub); \
		DATA=$$(jq -n --arg title "$$TITLE" --arg key "$$PUB_KEY" '{title:$$title, key:$$key}'); \
		RESPONSE=$$(curl -s -w "\n%{http_code}" -X POST "https://api.github.com/user/keys" -H "Accept: application/vnd.github+json" -H "Authorization: token $$TOKEN" -d "$$DATA"); \
		BODY=$$(echo "$$RESPONSE" | sed '$$d'); \
		STATUS=$$(echo "$$RESPONSE" | tail -n 1); \
		if [ "$$STATUS" = "201" ]; then \
			printf "$(GREEN)SSH-ключ успешно добавлен в GitHub$(RESET)\n"; \
		elif [ "$$STATUS" = "422" ]; then \
			printf "$(YELLOW)Ключ уже добавлен или недопустим. Сообщение GitHub:$(RESET)\n"; \
			echo "$$BODY"; \
		else \
			printf "$(RED)Ошибка при добавлении ключа в GitHub (HTTP $$STATUS)$(RESET)\n"; \
			echo "$$BODY"; \
		fi; \
	else \
		printf "$(YELLOW)Пропускаю авто-добавление ключа. Добавьте его вручную: $(RESET)https://github.com/settings/keys\n"; \
	fi
	@printf "$(YELLOW)Проверка соединения с github.com...$(RESET)\n"; \
	ssh -T git@github.com || true

## setup_git_hooks: Настроить Git hooks для автоматического обновления README.md
setup_git_hooks:
	@printf "$(YELLOW)Настройка Git hooks...$(RESET)\n"
	@if [ ! -d ".githooks" ]; then \
		mkdir -p .githooks; \
		printf "$(GREEN)Создана директория .githooks$(RESET)\n"; \
	fi
	@if [ ! -f ".githooks/pre-commit" ]; then \
		printf "$(RED)Файл .githooks/pre-commit не найден. Создайте его вручную.$(RESET)\n"; \
		exit 1; \
	fi
	@chmod +x .githooks/pre-commit
	@git config core.hooksPath .githooks
	@printf "$(GREEN)Git hooks настроены: core.hooksPath = .githooks$(RESET)\n"
	@printf "$(YELLOW)Теперь pre-commit хук проверяет схемы Room (bump версии), чистоту домена и обновляет версии в README.md$(RESET)\n"

# Дополнительно
# Скриншоты для маркетплейса
DEVICE_PNG_DIR := /storage/emulated/0/Android/data/com.dayscounter/files/Pictures/screenshots
META_DIR := fastlane/metadata/android
# Компонент instrumentation: пакет test-APK (namespace) + runner
SCREENSHOTS_COMPONENT := com.dayscounter.screenshots/androidx.test.runner.AndroidJUnitRunner
LOCALES ?= ru-RU en-US

ifeq ($(strip $(LOCALES)),)
$(error LOCALES is empty. Expected: ru-RU en-US)
endif
ifneq ($(filter ru-RU en-US,$(LOCALES)),$(LOCALES))
$(error Unknown LOCALES=$(LOCALES). Expected: ru-RU en-US)
endif

# Ручной am instrument вместо :screenshot-tests:connectedDebugAndroidTest:
# AGP после connected-прогона удаляет оба APK, а вместе с приложением и его
# app-specific каталог с PNG — adb pull после задачи забирал бы пустоту.
# Собираем и ставим сами, pull — между итерациями цикла, анинсталла нет.
# Успех прогона распознаём по '^OK' в выводе: am instrument всегда exit 0,
# даже при FAILURES.
# `sleep 5` после set-app-locales — пауза на применение локали перед
# запуском instrumentation; тост IME "Changed the keyboard language..."
# она не накрывает: тост публикуется при старте activity, его пережидает
# тест паузой перед первым кадром (один раз на прогон локали).
# Каталог PNG чистим по-локально внутри цикла: обёртки screenshots-ru/-en
# не должны сносить снимки второй локали.
# adb root на user-образах (Google Play) выходит с 0 даже при отказе —
# после него проверяем фактический uid устройства.
# README обновляем прямыми вызовами скриптов вместо $(MAKE): рецепт — одна
# логическая строка (склейка \), и $(MAKE) в ней make исполняет даже под -n —
# dry-run превращался в живой прогон.
# При сбое set-app-locales цикл прекращается, локаль восстанавливается гарантированно.

## screenshots: Генерировать скриншоты для локалей LOCALES (по умолчанию ru-RU en-US) в fastlane/metadata
screenshots: _ensure_secrets _require_device
	@adb root && adb wait-for-device; \
	[ "$$(adb shell id -u)" = "0" ] || { printf "$(RED)adb root недоступен: нужен образ без Google Play (см. docs/deployment.md)$(RESET)\n"; exit 1; }; \
	./gradlew :app:assembleRustoreDebug :screenshot-tests:assembleDebug --console=plain || exit 1; \
	adb install -r -t app/build/outputs/apk/rustore/debug/app-rustore-debug.apk || exit 1; \
	adb install -r -t screenshot-tests/build/outputs/apk/debug/screenshot-tests-debug.apk || exit 1; \
	adb shell rm -rf $(DEVICE_PNG_DIR); \
	status=0; \
	for locale in $(LOCALES); do \
		printf "$(YELLOW)Локаль $$locale...$(RESET)\n"; \
		adb shell cmd locale set-app-locales com.dayscounter --user 0 --locales $$locale || { status=1; break; }; \
		sleep 5; \
		rm -rf $(META_DIR)/$$locale/images/phoneScreenshots; \
		out=$$(adb shell am instrument -w -e locale $$locale $(SCREENSHOTS_COMPONENT)); \
		printf '%s\n' "$$out"; \
		printf '%s' "$$out" | grep -q '^OK' || status=1; \
		mkdir -p $(META_DIR)/$$locale/images/phoneScreenshots; \
		adb pull $(DEVICE_PNG_DIR)/$$locale/. $(META_DIR)/$$locale/images/phoneScreenshots/ || status=1; \
	done; \
	adb shell cmd locale set-app-locales com.dayscounter --user 0 || status=1; \
	if [ $$status -ne 0 ]; then exit $$status; fi; \
	printf "$(GREEN)Скриншоты готовы: fastlane/metadata/android$(RESET)\n"; \
	python3 scripts/update_readme.py && \
	bash "$$(git rev-parse --show-toplevel)/scripts/update_readme_versions.sh" "$$(git rev-parse --show-toplevel)"

## screenshots-ru: Генерировать скриншоты только для ru-RU
screenshots-ru: ; $(MAKE) screenshots LOCALES=ru-RU

## screenshots-en: Генерировать скриншоты только для en-US
screenshots-en: ; $(MAKE) screenshots LOCALES=en-US


## update_readme: Обновить таблицу со скриншотами и версии в README.md
update_readme:
	@printf "$(YELLOW)Обновляю таблицу со скриншотами в README.md...$(RESET)\\n"
	@if [ -f "scripts/update_readme.py" ]; then \
		python3 scripts/update_readme.py; \
	else \
		printf "$(RED)Скрипт обновления не найден: scripts/update_readme.py$(RESET)\\n"; \
		exit 1; \
	fi
	@$(MAKE) update_readme_versions

## update_readme_versions: Обновить только версии в README.md (Kotlin, Android SDK, Gradle, AGP)
update_readme_versions:
	@printf "$(YELLOW)Обновляю версии в README.md...$(RESET)\n"
	@bash "$$(git rev-parse --show-toplevel)/scripts/update_readme_versions.sh" "$$(git rev-parse --show-toplevel)"
	@printf "$(GREEN)Версии обновлены успешно$(RESET)\n"

## android-test-report: Открыть HTML отчет интеграционных тестов в браузере
# AGP 9 складывает отчет в connected/<buildType>/flavors/<flavor>/, до AGP 9 был connected/<variant>/
android-test-report:
	@if [ -f app/build/reports/androidTests/connected/debug/flavors/$(FLAVOR)/index.html ]; then \
		open app/build/reports/androidTests/connected/debug/flavors/$(FLAVOR)/index.html; \
	elif [ -f app/build/reports/androidTests/connected/$(FLAVOR)Debug/index.html ]; then \
		open app/build/reports/androidTests/connected/$(FLAVOR)Debug/index.html; \
	else \
		printf "Отчет не найден. Сначала запустите: make android-test FLAVOR=$(FLAVOR)\n"; \
	fi

# Подготовка к публикации
# VERSION_NAME и _WHATS_NEW_FILE используются target-ами whats-new,
# rustore, rustore-draft. Берутся из gradle.properties при каждом запуске.
VERSION_NAME := $(shell grep '^VERSION_NAME=' gradle.properties | cut -d= -f2)
_WHATS_NEW_FILE := fastlane/metadata/android/ru-RU/whats_new/$(VERSION_NAME).txt

# APP-специфичные значения: единственное место с app-id в репо; export обязателен — скрипт тулкита читает RUSTORE_APP_ID из env.
RUSTORE_APP_ID ?= com.dayscounter
export RUSTORE_APP_ID
APP_NAME ?= dayscounter
# Пакет release-smoke: установка/запуск release-APK на эмуляторе
SMOKE_PACKAGE ?= com.dayscounter
# Пауза перед проверкой живости процесса (сек)
SMOKE_WAIT ?= 8

# Общий prerequisite для rustore и rustore-draft: инкремент VERSION_CODE,
# build AAB, upload Crashlytics mapping, копирование в корень.
_rustore_build_aab: _ensure_secrets
	@printf "$(YELLOW)Увеличиваю VERSION_CODE...$(RESET)\n"
	@CURRENT_VERSION_CODE=$$(grep "^VERSION_CODE=" gradle.properties | cut -d'=' -f2); \
	NEW_VERSION_CODE=$$((CURRENT_VERSION_CODE + 1)); \
	sed -i.tmp "s/^VERSION_CODE=.*/VERSION_CODE=$$NEW_VERSION_CODE/" gradle.properties && rm -f gradle.properties.tmp; \
	printf "$(GREEN)VERSION_CODE обновлен с $$CURRENT_VERSION_CODE на $$NEW_VERSION_CODE$(RESET)\n"
	@printf "$(YELLOW)Создаю релиз-сборку (AAB)...$(RESET)\n"
	@./gradlew bundleRustoreRelease uploadCrashlyticsMappingFileRustoreRelease --console=plain
	@VERSION_CODE=$$(grep "^VERSION_CODE=" gradle.properties | cut -d'=' -f2); \
	OUTPUT_FILE="$(APP_NAME)$$VERSION_CODE.aab"; \
	cp app/build/outputs/bundle/rustoreRelease/app-rustore-release.aab "$$OUTPUT_FILE"; \
	printf "$(GREEN)AAB создан и mapping files загружены в Firebase: $$OUTPUT_FILE$(RESET)\n"
	@printf "$(YELLOW)Версия для публикации: $$(grep "^VERSION_NAME=" gradle.properties | cut -d'=' -f2)$(RESET)\n"

## whats-new: Сгенерировать fastlane/metadata/android/ru-RU/whats_new/<VERSION>.txt из git log
##   Если файл уже существует — печатает содержимое и НЕ перезаписывает.
##   Используется автоматически как prerequisite для rustore/rustore-draft.
whats-new:
	@./tools/release/scripts/_generate_whats_new.sh "$(VERSION_NAME)" "$(_WHATS_NEW_FILE)"

## rustore: Собрать AAB и опубликовать в RuStore (смоук release на эмуляторе, затем auth → draft → upload → commit). Файл: $(APP_NAME){VERSION_CODE}.aab
##   SKIP_PUBLISH=1 — собрать AAB без загрузки в RuStore (escape hatch для локальной отладки)
rustore: _rustore_build_aab whats-new
	@$(call maybe_release_smoke,rustore)
	@VERSION_CODE=$$(grep "^VERSION_CODE=" gradle.properties | cut -d'=' -f2); \
	OUTPUT_FILE="$(APP_NAME)$$VERSION_CODE.aab"; \
	if [ -z "$(SKIP_PUBLISH)" ]; then \
		printf "$(YELLOW)Загружаю в RuStore...$(RESET)\n"; \
		./tools/release/scripts/rustore_publish.sh .secrets/rustore-credentials.json "$$OUTPUT_FILE"; \
	else \
		printf "$(YELLOW)SKIP_PUBLISH=1 — пропускаю загрузку в RuStore. AAB готов: $$OUTPUT_FILE$(RESET)\n"; \
	fi

## rustore-draft: Собрать AAB и создать черновик в RuStore (смоук release на эмуляторе, без отправки на модерацию).
##   Используется для двухшагового workflow: draft → проверка в Console → make rustore-commit VID=<vid>.
rustore-draft: _rustore_build_aab whats-new
	@$(call maybe_release_smoke,rustore)
	@VERSION_CODE=$$(grep "^VERSION_CODE=" gradle.properties | cut -d'=' -f2); \
	OUTPUT_FILE="$(APP_NAME)$$VERSION_CODE.aab"; \
	printf "$(YELLOW)Загружаю в RuStore (auth → draft → upload, без commit)...$(RESET)\n"; \
	RUSTORE_MODE=upload ./tools/release/scripts/rustore_publish.sh .secrets/rustore-credentials.json "$$OUTPUT_FILE"; \
	VID=$$(cat .secrets/.last_rustore_vid 2>/dev/null); \
	printf "\n$(GREEN)Черновик создан в RuStore Console: VID=%s$(RESET)\n" "$$VID"; \
	printf "Следующий шаг: $(YELLOW)make rustore-commit VID=%s$(RESET)\n" "$$VID"

## rustore-commit: Отправить черновик VID=<versionId> на модерацию.
##   Использование: make rustore-commit VID=12345
rustore-commit:
	@if [ -z "$(VID)" ]; then \
		echo "usage: make rustore-commit VID=<versionId>" >&2; \
		echo "Найдите versionId в RuStore Console → Черновики." >&2; \
		exit 1; \
	fi
	@printf "$(YELLOW)Отправляю черновик VID=$(VID) на модерацию...$(RESET)\n"
	RUSTORE_MODE=commit RUSTORE_VID=$(VID) ./tools/release/scripts/rustore_publish.sh \
		.secrets/rustore-credentials.json ""

# Запуск всех задач
## all: Полная проверка (сборка + тесты + линтер) и установка APK на устройство
all: check install

.PHONY: build clean test scripts-test guard_domain lint lint-android format check install all android-test memory-check test-all android-test-report screenshots screenshots-ru screenshots-en update_readme update_readme_versions _ensure_secrets _ensure_animations_off _require_device _require_emulator setup setup_ssh setup_git_hooks help rustore rustore-draft rustore-commit whats-new apk release-smoke _load_secrets _check_markdownlint emulator-fast seed-demo-db
