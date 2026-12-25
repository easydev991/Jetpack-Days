#!/bin/zsh
# Обёртка gradle-прогонов: печатает heartbeat раз в 30 с, пока gradle молчит.
# Полный вывод уходит во временный лог; по завершении печатается его хвост
# (3 строки — успех, 80 — при падении, чтобы видеть ошибку сборки/тестов).
# INTERVAL переопределяется в тестах (GRADLE_HEARTBEAT_INTERVAL)
INTERVAL=${GRADLE_HEARTBEAT_INTERVAL:-30}
LOG=$(mktemp)
"$@" >"$LOG" 2>&1 &
PID=$!
ELAPSED=0
TICKS=0
while kill -0 "$PID" 2>/dev/null; do
	sleep 1
	TICKS=$((TICKS + 1))
	if [ "$TICKS" -ge "$INTERVAL" ]; then
		ELAPSED=$((ELAPSED + INTERVAL))
		TICKS=0
		printf '[heartbeat +%ss] gradle ещё работает...\n' "$ELAPSED"
	fi
done
wait "$PID"
STATUS=$?
if [ "$STATUS" -eq 0 ]; then
	tail -n 3 "$LOG"
else
	tail -n 80 "$LOG"
fi
rm -f "$LOG"
exit "$STATUS"
