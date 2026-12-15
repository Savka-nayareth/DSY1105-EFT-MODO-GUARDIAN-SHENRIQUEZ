import json
import os
import re
import subprocess
import tempfile
import time
import urllib.request
import urllib.error
from pathlib import Path

ROOT = Path(__file__).resolve().parent

services = {
    "usuarios": (8081, "/auth/health"),
    "eventos": (8082, "/events/health"),
    "camaras": (8083, "/cameras/health")
}

processes = {}

def request(port, path, method="GET", body=None,
            token=None, expected=200):

    headers = {"Content-Type": "application/json"}

    if token:
        headers["Authorization"] = f"Bearer {token}"

    req = urllib.request.Request(
        f"http://127.0.0.1:{port}{path}",
        data=json.dumps(body).encode() if body is not None else None,
        method=method,
        headers=headers
    )

    try:
        with urllib.request.urlopen(req, timeout=10) as response:
            status = response.status
            raw = response.read()
    except urllib.error.HTTPError as e:
        status = e.code
        raw = e.read()

    if status != expected:
        raise AssertionError(
            f"{method} {path}: esperado {expected}, obtenido {status}"
        )

    return json.loads(raw) if raw else None

def start(name, folder):
    jar = ROOT / f"ms-{name}" / "target" / f"ms-{name}-1.0.0.jar"
    assert jar.exists(), f"Ejecutable no encontrado: {jar}"

    env = dict(os.environ)
    env["GUARDIAN_DEMO"] = "true"
    env["AUTH_URL"] = "http://127.0.0.1:8081"

    with open(folder / f"{name}.log", "ab") as log:
        processes[name] = subprocess.Popen(
            ["java", "-Xmx384m", "-jar", str(jar)],
            cwd=folder,
            env=env,
            stdout=log,
            stderr=subprocess.STDOUT
        )

def stop(name):
    p = processes.get(name)
    if p and p.poll() is None:
        p.terminate()
        try:
            p.wait(timeout=12)
        except subprocess.TimeoutExpired:
            p.kill()
            p.wait()

def wait_ready(name):
    port, path = services[name]

    for _ in range(90):
        if processes[name].poll() is not None:
            raise RuntimeError(f"{name} se detuvo")

        try:
            request(port, path)
            print(f"OK: {name} - servicio y base de datos activos", flush=True)
            return
        except Exception:
            time.sleep(1)

    raise RuntimeError(f"{name} no inició a tiempo")

def login(email, password="123456"):
    return request(8081, "/auth/login", "POST", {
        "email": email,
        "password": password
    })["token"]

with tempfile.TemporaryDirectory() as tmp:
    folder = Path(tmp)

    try:
        for name in services:
            start(name, folder)

        for name in services:
            wait_ready(name)

        time.sleep(3)

        admin = login("admin@guardian.test")
        supervisor = login("supervisor@guardian.test")
        operador = login("operador@guardian.test")
        auditor = login("auditor@guardian.test")

        print("OK: autenticación de los cuatro roles", flush=True)

        request(8081, "/auth/users", token=admin)
        request(8081, "/auth/users", token=auditor, expected=403)

        registro = request(8081, "/auth/register", "POST", {
            "nombre": "Usuario",
            "apellido": "Prueba",
            "domicilio": "Dirección de prueba",
            "telefono": "912345678",
            "email": "smoke@guardian.test",
            "password": "Guardian123!",
            "confirmarPassword": "Guardian123!"
        })

        nuevo = registro["token"]

        perfil = request(8081, "/auth/profile", "PUT", {
            "nombre": "Usuario actualizado",
            "apellido": "Prueba",
            "domicilio": "Dirección actualizada",
            "telefono": "987654321"
        }, token=nuevo)

        assert perfil["nombre"] == "Usuario actualizado"

        request(
            8081, "/auth/recover", "POST",
            {"email": "smoke@guardian.test"}, expected=202
        )

        log = (folder / "usuarios.log").read_text(errors="replace")
        match = re.search(
            r"RECUPERACION DEMO PARA smoke@guardian\.test: (\S+)",
            log
        )
        assert match, "Código de recuperación no generado"

        request(8081, "/auth/reset", "POST", {
            "token": match.group(1),
            "password": "NuevaClave123!"
        }, expected=204)

        request(
            8081, "/auth/me", token=nuevo, expected=401
        )

        login("smoke@guardian.test", "NuevaClave123!")

        print("OK: registro, perfil y recuperación de contraseña", flush=True)

        evento = request(8082, "/events", "POST", {
            "titulo": "Alerta de prueba",
            "descripcion": "Prueba de integración",
            "ubicacion": "Sector de prueba",
            "prioridad": "ALTA"
        }, supervisor, 201)

        eid = evento["id"]

        request(8082, f"/events/{eid}", "PUT", {
            "titulo": "Alerta editada",
            "descripcion": "Descripción actualizada",
            "ubicacion": "Sector de prueba",
            "prioridad": "MEDIA"
        }, supervisor)

        request(
            8082, f"/events/{eid}", token=auditor
        )

        request(
            8082, f"/events/{eid}/status", "PATCH",
            {"estado": "EN_PROCESO"}, auditor, 403
        )

        request(
            8082, f"/events/{eid}/status", "PATCH",
            {"estado": "EN_PROCESO"}, operador
        )

        request(
            8082, f"/events/{eid}/status", "PATCH",
            {
                "estado": "RESUELTO",
                "motivoCierre": "INCIDENTE_SOLUCIONADO"
            }, operador
        )

        stop("eventos")
        start("eventos", folder)
        wait_ready("eventos")

        persistido = request(
            8082, f"/events/{eid}", token=admin
        )
        assert persistido["estado"] == "RESUELTO"

        request(
            8082, f"/events/{eid}", "DELETE",
            token=admin, expected=204
        )

        request(
            8082, f"/events/{eid}", token=admin, expected=404
        )

        print("OK: CRUD de eventos, permisos y persistencia", flush=True)

        camara = request(8083, "/cameras", "POST", {
            "name": "Cámara de prueba",
            "zone": "Zona de prueba",
            "online": True
        }, admin, 201)

        cid = camara["id"]

        request(8083, f"/cameras/{cid}", "PUT", {
            "name": "Cámara actualizada",
            "zone": "Zona de prueba",
            "online": True
        }, admin)

        request(
            8083, f"/cameras/{cid}/status", "PATCH",
            {"online": False}, supervisor
        )

        request(
            8083, f"/cameras/{cid}", "DELETE",
            token=auditor, expected=403
        )

        stop("camaras")
        start("camaras", folder)
        wait_ready("camaras")

        persistida = request(
            8083, f"/cameras/{cid}", token=admin
        )

        assert persistida["name"] == "Cámara actualizada"
        assert persistida["online"] is False

        request(
            8083, f"/cameras/{cid}", "DELETE",
            token=admin, expected=204
        )

        print("OK: CRUD de cámaras, permisos y persistencia", flush=True)
        print("TODAS LAS PRUEBAS DE INTEGRACION SUPERADAS", flush=True)

    except Exception:
        for name in services:
            log = folder / f"{name}.log"
            if log.exists():
                print(f"\nLOG DE {name}:")
                for line in log.read_text(errors="replace").splitlines()[-60:]:
                    if "RECUPERACION DEMO" not in line:
                        print(line)
        raise

    finally:
        for name in services:
            stop(name)
