# --- Imports --------------------------------------------------------------------
# json/os/pathlib: leer y escribir usuarios en disco y rutas portables.
# Flask: servidor web, rutas, plantillas HTML y datos del formulario (request).
# werkzeug.security: crear hash de contraseña al registrar y comprobarla al iniciar sesión.

import json
import os
from datetime import datetime
from pathlib import Path

from flask import Flask, redirect, render_template, request, url_for
from werkzeug.security import check_password_hash, generate_password_hash

# --- Rutas de archivos (relativas a esta carpeta) -------------------------------
BASE_DIR = Path(__file__).resolve().parent
DATA_DIR = BASE_DIR / "data"
USERS_FILE = DATA_DIR / "users.json"  # Base de datos simple: diccionario de usuarios en JSON
LOG_DIR = BASE_DIR / "logs"
LOG_FILE = LOG_DIR / "eventos.log"  # Una línea por evento (append); persiste entre ejecuciones

# Dirección usada solo en los mensajes de log (ejercicio / “IP simulada”)
SIMULATED_IP = "192.168.0.100"

# --- Aplicación Flask ------------------------------------------------------------
# template_folder: HTML Jinja (login, registro).
# static_folder + static_url_path: CSS en public/ servido bajo /static/...
app = Flask(
    __name__,
    template_folder="templates",
    static_folder="public",
    static_url_path="/static",
)


def email_ok(value: str) -> bool:
    """
    Validación mínima del correo: debe tener '@' y al menos un punto en la parte del dominio.
    También descarta cadenas vacías a izquierda o derecha del '@'.
    """
    if "@" not in value:
        return False
    local, _, domain = value.partition("@")
    if not local.strip() or not domain.strip():
        return False
    return "." in domain


def load_users() -> dict:
    """Carga el mapa usuario -> datos desde JSON. Si no existe el archivo o falla la lectura, devuelve {}."""
    if not USERS_FILE.exists():
        return {}
    try:
        raw = USERS_FILE.read_text(encoding="utf-8")
        data = json.loads(raw) if raw.strip() else {}
        return data.get("users", {})
    except (json.JSONDecodeError, OSError):
        return {}


def save_users(users: dict) -> None:
    """Persiste todo el diccionario de usuarios en users.json (crea la carpeta data/ si hace falta)."""
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    payload = {"users": users}
    USERS_FILE.write_text(
        json.dumps(payload, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )


def log_event(event_type: str, username: str, resultado: str) -> None:
    """
    Escribe un evento en el archivo de log en modo append (no sobrescribe el historial).
    Formato por línea: fecha | tipo (LOGIN/REGISTRO) | usuario | texto del resultado.
    Sanitiza '|' en el nombre de usuario y saltos de línea en el resultado para no romper el formato.
    """
    try:
        LOG_DIR.mkdir(parents=True, exist_ok=True)
        ts = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
        safe_user = username.replace("|", "/")
        safe_result = resultado.replace("\n", " ").replace("\r", "")
        line = f"{ts} | {event_type} | {safe_user} | {safe_result}\n"
        with LOG_FILE.open("a", encoding="utf-8") as f:
            f.write(line)
    except OSError as err:
        print(f"No se pudo escribir el log: {err}")


# --- Rutas HTTP -----------------------------------------------------------------


@app.route("/")
def root():
    """Entrada de la web: redirige a la pantalla de login."""
    return redirect(url_for("login_form"))


@app.route("/login", methods=["GET", "POST"])
def login_form():
    """
    GET: muestra el formulario de login.
    POST: lee usuario y contraseña; comprueba existencia y contraseña; registra el resultado en log y muestra mensaje.
    """
    if request.method == "GET":
        return render_template("login.html")

    # Datos enviados por el formulario (POST). strip() evita espacios accidentales en el usuario.
    username = (request.form.get("username") or "").strip()
    password = request.form.get("password") or ""
    users = load_users()
    clock = datetime.now().strftime("%H:%M:%S")

    # Usuario no dado de alta: no se compara contraseña; se deja constancia en el log.
    if username not in users:
        log_event(
            "LOGIN",
            username or "(vacío)",
            f"Fallo — Intento de acceso a usuario inexistente '{username or '(vacío)'}'",
        )
        return render_template(
            "login.html",
            message="Ese usuario no está registrado.",
            message_type="error",
        )

    # Usuario existe: la contraseña debe coincidir con el hash guardado al registrarse.
    stored = users[username].get("password_hash", "")
    if not stored or not check_password_hash(stored, password):
        log_event(
            "LOGIN",
            username,
            f"Fallo — Intento fallido para usuario '{username}' desde IP {SIMULATED_IP} (simulada) - contraseña incorrecta",
        )
        return render_template(
            "login.html",
            message="Contraseña incorrecta.",
            message_type="error",
        )

    # Credenciales correctas: log de éxito y mensaje de bienvenida en la misma plantilla.
    log_event(
        "LOGIN",
        username,
        f"Exitoso — Acceso exitoso de '{username}' a las {clock}",
    )
    return render_template(
        "login.html",
        message=f"Bienvenido, {username}. Has iniciado sesión correctamente.",
        message_type="success",
    )


@app.route("/register", methods=["GET", "POST"])
def register():
    """
    GET: muestra el formulario de registro (usuario, correo, contraseña).
    POST: valida datos; si todo es válido, guarda solo el hash de la contraseña y escribe el log de éxito.
    """
    if request.method == "GET":
        return render_template("register.html")

    username = (request.form.get("username") or "").strip()
    email = (request.form.get("email") or "").strip()
    password = request.form.get("password") or ""
    clock = datetime.now().strftime("%H:%M:%S")

    # Validaciones en orden: usuario obligatorio, formato de correo, longitud mínima de contraseña.
    # En cada fallo se registra en log y se muestra mensaje sin guardar nada en users.json.
    if not username:
        log_event(
            "REGISTRO",
            "(vacío)",
            "Fallo — falta nombre de usuario",
        )
        return render_template(
            "register.html",
            message="Indica un nombre de usuario.",
            message_type="error",
        )

    if not email_ok(email):
        log_event(
            "REGISTRO",
            username,
            "Fallo (correo inválido)",
        )
        return render_template(
            "register.html",
            message="El correo debe incluir @ y al menos un punto en el dominio (ej. usuario@correo.com).",
            message_type="error",
        )

    if len(password) < 6:
        log_event(
            "REGISTRO",
            username,
            "Fallo (contraseña insuficiente: mínimo 6 caracteres)",
        )
        return render_template(
            "register.html",
            message="La contraseña debe tener al menos 6 caracteres.",
            message_type="error",
        )

    users = load_users()
    # Evita dos cuentas con el mismo nombre de usuario (clave del diccionario).
    if username in users:
        log_event(
            "REGISTRO",
            username,
            "Fallo (usuario ya existe)",
        )
        return render_template(
            "register.html",
            message="Ese nombre de usuario ya está registrado.",
            message_type="error",
        )

    # Persistencia: correo en claro (para contacto/demo) y contraseña solo como hash irreversible.
    users[username] = {
        "email": email,
        "password_hash": generate_password_hash(password),
    }
    save_users(users)

    log_event(
        "REGISTRO",
        username,
        f"Exitoso — Usuario '{username}' se registró exitosamente desde IP {SIMULATED_IP} (simulada) a las {clock}",
    )
    return render_template(
        "register.html",
        message=f"Cuenta creada. Ya puedes iniciar sesión con el usuario «{username}».",
        message_type="success",
    )


@app.route("/api/health")
def health():
    """Endpoint mínimo para comprobar que el proceso del servidor responde (monitorización o pruebas)."""
    return {"ok": True}


# --- Punto de entrada al ejecutar: python app.py -------------------------------
if __name__ == "__main__":
    port = int(os.environ.get("PORT", "3000"))
    print(f"Servidor en http://localhost:{port}")
    print(f"Usuarios (JSON): {USERS_FILE}")
    print(f"Logs: {LOG_FILE}")
    # host 0.0.0.0: acepta conexiones desde la red local, no solo localhost.
    app.run(host="0.0.0.0", port=port)
