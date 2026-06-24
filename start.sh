#!/usr/bin/env bash
set -euo pipefail

APP_NAME="amayfly-auto"
BASE_DIR="$(cd "$(dirname "$0")" && pwd)"
PID_FILE="$BASE_DIR/${APP_NAME}.pid"
LOG_DIR="$BASE_DIR/logs"
LOG_FILE="$LOG_DIR/${APP_NAME}.log"
JAVA_OPTS="${JAVA_OPTS:-}"
SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-local}"

find_jar() {
  find "$BASE_DIR/target" -maxdepth 1 -name "${APP_NAME}-*.jar" ! -name "*sources.jar" ! -name "*javadoc.jar" | head -n 1
}

is_running() {
  if [[ -f "$PID_FILE" ]]; then
    local pid
    pid="$(cat "$PID_FILE")"
    [[ -n "$pid" ]] && kill -0 "$pid" >/dev/null 2>&1
  else
    return 1
  fi
}

start_app() {
  if is_running; then
    echo "$APP_NAME is already running, pid=$(cat "$PID_FILE")"
    return 0
  fi

  local jar
  jar="$(find_jar || true)"
  if [[ -z "$jar" ]]; then
    echo "No application jar found under target/. Run: mvn package"
    exit 1
  fi

  mkdir -p "$LOG_DIR"
  echo "Starting $APP_NAME with profile=$SPRING_PROFILES_ACTIVE"
  nohup java $JAVA_OPTS -Dspring.profiles.active="$SPRING_PROFILES_ACTIVE" -jar "$jar" > "$LOG_FILE" 2>&1 &
  echo $! > "$PID_FILE"
  sleep 2
  if is_running; then
    echo "$APP_NAME started, pid=$(cat "$PID_FILE"), log=$LOG_FILE"
  else
    echo "$APP_NAME failed to start. Check log=$LOG_FILE"
    exit 1
  fi
}

stop_app() {
  if ! is_running; then
    echo "$APP_NAME is not running"
    rm -f "$PID_FILE"
    return 0
  fi

  local pid
  pid="$(cat "$PID_FILE")"
  echo "Stopping $APP_NAME, pid=$pid"
  kill "$pid"
  for _ in {1..20}; do
    if kill -0 "$pid" >/dev/null 2>&1; then
      sleep 1
    else
      rm -f "$PID_FILE"
      echo "$APP_NAME stopped"
      return 0
    fi
  done

  echo "Force stopping $APP_NAME, pid=$pid"
  kill -9 "$pid" >/dev/null 2>&1 || true
  rm -f "$PID_FILE"
}

status_app() {
  if is_running; then
    echo "$APP_NAME is running, pid=$(cat "$PID_FILE")"
  else
    echo "$APP_NAME is not running"
    return 1
  fi
}

case "${1:-}" in
  start)
    start_app
    ;;
  stop)
    stop_app
    ;;
  restart)
    stop_app
    start_app
    ;;
  status)
    status_app
    ;;
  *)
    echo "Usage: $0 {start|stop|restart|status}"
    exit 2
    ;;
esac
