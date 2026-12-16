#!/usr/bin/env bash
set -euo pipefail

BASE="$(cd "$(dirname "$0")" && pwd)"
RUNTIME="$BASE/runtime"

mkdir -p "$RUNTIME"
umask 077

if ! command -v mvn >/dev/null; then
    echo "Maven no está instalado."
    exit 1
fi

for file in "$RUNTIME"/*.pid; do
    [ -f "$file" ] || continue
    pid="$(cat "$file")"
    if kill -0 "$pid" 2>/dev/null; then
        echo "Ya hay servicios activos. Ejecuta bash backend/stop.sh"
        exit 1
    fi
done

mvn -B -f "$BASE/pom.xml" package -DskipTests

if [ ! -f "$RUNTIME/gateway.key" ]; then
    python3 -c "import secrets; print(secrets.token_urlsafe(32))" \
        > "$RUNTIME/gateway.key"
fi

# Códigos de autorización permanentes por cargo

for cargo in admin supervisor; do

    archivo="$RUNTIME/$cargo-invite.key"

    if [ "$cargo" = "admin" ]; then
        codigo="${GUARDIAN_ADMIN_INVITE:-}"
    else
        codigo="${GUARDIAN_SUPERVISOR_INVITE:-}"
    fi

    if [ -n "$codigo" ]; then
        printf '%s\n' "$codigo" > "$archivo"
    fi

    if [ ! -s "$archivo" ]; then
        echo "Falta configurar el código de $cargo en Codespaces."
        exit 1
    fi

    chmod 600 "$archivo"

done

export GUARDIAN_ADMIN_INVITE="$(cat "$RUNTIME/admin-invite.key")"
export GUARDIAN_SUPERVISOR_INVITE="$(cat "$RUNTIME/supervisor-invite.key")"

if [[ ! "$GUARDIAN_ADMIN_INVITE" =~ ^[A-Za-z0-9_-]{43}$ ]] ||
   [[ ! "$GUARDIAN_SUPERVISOR_INVITE" =~ ^[A-Za-z0-9_-]{43}$ ]]; then
    echo "Formato de código de autorización inválido."
    exit 1
fi

if [ "$GUARDIAN_ADMIN_INVITE" = "$GUARDIAN_SUPERVISOR_INVITE" ]; then
    echo "Los códigos deben ser diferentes."
    exit 1
fi

echo "Código de administrador configurado correctamente."
echo "Código de supervisor configurado correctamente."

cd "$RUNTIME"

export GUARDIAN_DEMO=true
export AUTH_URL=http://127.0.0.1:8081

for service in usuarios eventos camaras; do
    nohup java -Xmx384m \
        -jar "$BASE/ms-$service/target/ms-$service-1.0.0.jar" \
        --server.address=127.0.0.1 \
        > "$RUNTIME/$service.log" 2>&1 &

    echo "$!" > "$RUNTIME/$service.pid"
done

export GUARDIAN_GATEWAY_KEY="$(cat "$RUNTIME/gateway.key")"

nohup python3 "$BASE/gateway.py" \
    > "$RUNTIME/gateway.log" 2>&1 &

echo "$!" > "$RUNTIME/gateway.pid"

for i in $(seq 1 90); do
    if curl -fsS http://127.0.0.1:8080/health; then
        echo
        echo "Todos los servicios están activos."
        exit 0
    fi
    sleep 1
done

echo "Revisar los registros en backend/runtime/"
exit 1
