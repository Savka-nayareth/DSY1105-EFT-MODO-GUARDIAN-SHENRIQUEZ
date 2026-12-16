<p align="center">
  <img src="docs/guardian-logo.svg" width="145" alt="Modo Guardián">
</p>

# Modo Guardián | Evaluación Final Transversal DSY1105

**Savka Henríquez** · Duoc UC, sede Alameda · Desarrollo de Aplicaciones Móviles<br>
Entrega individual · Proyecto base de Savka Henríquez y Valentín Montesino

[Descargar APK firmado 1.0.6](https://github.com/Savka-nayareth/DSY1105-EFT-MODO-GUARDIAN-SHENRIQUEZ/releases/download/v1.0.6-eft/app-release.apk) · [Instrucciones de ejecución](#10-instrucciones-de-ejecución) · [Pruebas y cobertura](#11-pruebas-y-cobertura) · [Trello](https://trello.com/b/yacGbaNO/dsy1105-eft-modo-guardian-shenriquez)

## 1. Descripción del proyecto

Modo Guardián es una aplicación móvil nativa para Android orientada a la gestión de incidentes y monitoreo de seguridad. Permite administrar eventos, consultar estados de cámaras, registrar evidencias fotográficas, obtener la ubicación del dispositivo y consultar condiciones ambientales.

La aplicación utiliza autenticación real, perfiles de usuario con diferentes permisos, persistencia de datos y comunicación con microservicios REST.

## 2. Instalación y primer acceso

La [versión 1.0.6](https://github.com/Savka-nayareth/DSY1105-EFT-MODO-GUARDIAN-SHENRIQUEZ/releases/tag/v1.0.6-eft) corresponde a la versión definitiva de la Evaluación Final Transversal, compatible con Android 13 o superior. El APK incluye la aplicación móvil. Los servicios se ejecutan por separado.

1. Instala `app-release.apk` en el teléfono. Si tienes una versión anterior con la misma firma, elige **Actualizar**.
2. Comprueba que el servidor esté activo. Para levantar tu propio entorno, sigue la sección 10 en la rama `main`.
3. En **Conexión al servidor**, ingresa la URL HTTPS del API Gateway y su clave. Pulsa **Guardar conexión**. Si usas el entorno de la demostración, solicita ambos datos a la responsable del proyecto por un canal privado.
4. Inicia sesión con una cuenta de demostración, crea una cuenta o selecciona **Continuar con Google**.

La aplicación comprueba la conexión y guarda la clave cifrada con AES-GCM mediante Android Keystore. Para cambiar la dirección o la clave, abre el engranaje de la pantalla de inicio de sesión.

## 3. Tecnologías utilizadas

| Tecnología | Función |
|---|---|
| Kotlin | Desarrollo nativo Android |
| Jetpack Compose | Interfaces gráficas |
| MVVM | Organización y separación de responsabilidades |
| Room | Persistencia local de eventos y referencias de evidencias |
| Credential Manager | Selección de cuenta de Google |
| Android Keystore | Protección de la clave que cifra los datos de conexión |
| Retrofit | Comunicación con APIs REST |
| Coroutines | Operaciones asíncronas |
| Spring Boot | Microservicios |
| H2 | Bases de datos persistentes del entorno de demostración |
| API Gateway | Centralización de solicitudes |
| Open-Meteo | API externa de condiciones ambientales |
| JUnit y JaCoCo | Pruebas unitarias y cobertura |
| GitHub Actions | Compilación, pruebas y firma del APK |

## 4. Arquitectura

```mermaid
flowchart TD
    A[Android - Jetpack Compose] --> B[ViewModels]
    B --> C[Repositorios]
    C --> D[Room]
    C --> E[Retrofit]
    E --> F[API Gateway]
    F --> G[Microservicio de usuarios]
    F --> H[Microservicio de eventos]
    F --> I[Microservicio de camaras]
    G --> J[(H2 Usuarios)]
    H --> K[(H2 Eventos)]
    I --> L[(H2 Camaras)]
    E --> M[API externa Open-Meteo]
```

## 5. Programación orientada a objetos

El proyecto utiliza clases, interfaces, encapsulamiento, abstracción y polimorfismo. La interfaz EventsRepository permite trabajar con distintas implementaciones, incluyendo GuardianRepository y repositorios de prueba.

Los ViewModels heredan de ViewModel y centralizan el estado y la lógica de presentación.

## 6. Funcionalidades

- Inicio de sesión con correo y contraseña o con Google, y cierre de sesión.
- Registro con selector de cargo, validaciones por campo y actualización de perfil.
- Recuperación y restablecimiento de contraseña.
- Navegación según roles.
- Registro, consulta, modificación y eliminación de incidentes.
- Confirmación y resolución de incidentes.
- Filtros por prioridad, estado y motivo de cierre.
- Exportación de reportes PDF.
- Fotografía mediante cámara nativa.
- Selección de fotografías y videos.
- Geolocalización mediante GPS y proveedores de red.
- Consulta del catálogo y estado de cámaras.
- Consulta de condiciones ambientales mediante Open-Meteo.

## 7. Roles de usuario

| Rol | Correo de demostración | Funciones principales |
|---|---|---|
| Administrador | admin@guardian.test | Administración, edición y eliminación de eventos |
| Supervisor | supervisor@guardian.test | Creación, edición y seguimiento de reportes |
| Operador | operador@guardian.test | Seguimiento y actualización de estados |
| Auditor | auditor@guardian.test | Consulta de información |

Las cuentas de demostración se crean con la contraseña inicial `123456` cuando el modo de demostración está activo. Usa datos ficticios y limita el acceso al entorno durante las pruebas.

### Registro y permisos

- **Operador** puede registrarse sin código de cargo.
- **Supervisor** y **Administrador** requieren un código de autorización distinto para cada cargo. El servidor valida el código antes de crear la cuenta. Cada código es compartido y reutilizable hasta que se cambie.
- **Auditor** está disponible como perfil de consulta y queda fuera del registro público.

La **clave del servidor** conecta la aplicación con el gateway. El **código de cargo** autoriza el registro privilegiado. La **contraseña personal** sirve para iniciar sesión con correo.

### Acceso con Google

Android solicita un desafío de un solo uso al servidor y abre el selector de cuentas. El microservicio valida la firma del token, su emisor, destinatario, vencimiento, correo verificado y desafío. Una cuenta nueva ingresa como operador. En los accesos posteriores se conserva el rol asignado en el servidor.

Si el correo ya se registró con contraseña, se debe usar el método original. Con OAuth en modo de prueba, utiliza una cuenta habilitada en Google Auth Platform. Para usar otra firma de Android, registra el paquete `com.example.modoguardian` y la huella SHA-1 correspondiente en el proyecto OAuth. El ID de cliente web configurado en Android debe coincidir con el que valida el backend.

## 8. Microservicios y endpoints

Las solicitudes protegidas utilizan X-Guardian-Key y, cuando corresponde, Authorization: Bearer.

### Usuarios - Puerto interno 8081

| Método | Endpoint | Operación |
|---|---|---|
| GET | /auth/health | Comprobar el servicio de usuarios y su base de datos |
| POST | /auth/google/challenge | Generar un desafío de un solo uso |
| POST | /auth/google | Validar la identidad de Google y abrir una sesión |
| POST | /auth/register | Registrar usuario |
| POST | /auth/login | Iniciar sesión |
| GET | /auth/me | Consultar perfil |
| PUT | /auth/profile | Actualizar perfil |
| POST | /auth/recover | Solicitar recuperación |
| POST | /auth/reset | Restablecer contraseña |
| POST | /auth/logout | Cerrar sesión |
| GET | /auth/users | Listar usuarios como administrador |
| PUT | /auth/users/{id}/role | Modificar rol |

### Eventos - Puerto interno 8082

| Método | Endpoint | Operación |
|---|---|---|
| GET | /events | Listar eventos |
| GET | /events/{id} | Consultar evento |
| POST | /events | Crear evento |
| PUT | /events/{id} | Editar evento |
| PATCH | /events/{id}/status | Cambiar estado |
| DELETE | /events/{id} | Eliminar evento |

### Cámaras - Puerto interno 8083

| Método | Endpoint | Operación |
|---|---|---|
| GET | /cameras | Listar cámaras |
| GET | /cameras/{id} | Consultar cámara |
| POST | /cameras | Crear cámara |
| PUT | /cameras/{id} | Editar cámara |
| PATCH | /cameras/{id}/status | Actualizar estado |
| DELETE | /cameras/{id} | Eliminar cámara |

## 9. Consumo de API externa

Open-Meteo permite consultar temperatura, velocidad del viento y condiciones ambientales de Santiago mediante Retrofit.

Endpoint: https://api.open-meteo.com/v1/forecast

La consulta meteorológica utiliza una ubicación predefinida de Santiago, independiente de la geolocalización de incidentes.

## 10. Instrucciones de ejecución

### Requisitos

- Android 13 o superior.
- Android SDK 35 para compilar.
- JDK 17.
- Maven, Python 3 y Gradle Wrapper.

### Preparar los códigos de autorización

Usa la rama **main** para incluir la actualización de `backend/start.sh` posterior a la publicación del APK 1.0.6. El script busca dos secretos distintos de 43 caracteres. Si faltan, intenta leer las copias privadas del entorno.

| Secreto personal de Codespaces | Archivo local de respaldo |
|---|---|
| `GUARDIAN_ADMIN_INVITE` | `backend/runtime/admin-invite.key` |
| `GUARDIAN_SUPERVISOR_INVITE` | `backend/runtime/supervisor-invite.key` |

Para un entorno independiente sin secretos previos, ejecuta este bloque una sola vez en Bash desde la raíz del proyecto. Crea únicamente los códigos que faltan y no imprime sus valores.

```bash
(
  set -e
  umask 077
  mkdir -p backend/runtime
  for cargo in admin supervisor; do
    archivo="backend/runtime/$cargo-invite.key"
    variable="GUARDIAN_${cargo^^}_INVITE"
    if [ -z "${!variable:-}" ] && [ ! -s "$archivo" ]; then
      python3 -c 'import secrets; print(secrets.token_urlsafe(32))' > "$archivo"
    fi
  done
)
```

Para conservar los mismos códigos al recrear un Codespace, guarda cada valor como secreto personal de Codespaces con acceso limitado al repositorio. Reinicia el Codespace para cargar los cambios. Los secretos disponibles al iniciar tienen prioridad sobre los archivos locales. Mantén las claves fuera del control de versiones y del video.

### Iniciar el backend

```bash
bash backend/start.sh
curl -fsS http://127.0.0.1:8080/health
```

Comprueba que `/auth`, `/events` y `/cameras` aparezcan como `UP`. El gateway genera su clave en `backend/runtime/gateway.key` al iniciar por primera vez.

En Codespaces, abre **Puertos** y copia la dirección HTTPS reenviada del puerto **8080**. Para probar desde un teléfono externo, permite el acceso público solo a ese puerto durante la demostración. Mantén privados 8081, 8082 y 8083. Después de reiniciar Codespaces, revisa la visibilidad de 8080 si la aplicación no puede conectarse.

Al terminar, vuelve a poner el puerto en privado y detén los servicios.

```bash
bash backend/stop.sh
```

### Ejecutar en Android Studio

1. Clonar el repositorio.
2. Abrir el proyecto raíz en Android Studio.
3. Sincronizar Gradle.
4. Conectar un dispositivo Android compatible.
5. Iniciar la aplicación y configurar el servidor.

También es posible generar el APK mediante GitHub Actions sin utilizar Android Studio.

## 11. Pruebas y cobertura

```bash
bash ./gradlew :app:testDebugUnitTest
bash ./gradlew :app:createDebugUnitTestCoverageReport
```

Resultados de cobertura de líneas de la versión 1.0.6:

| Componente | Líneas cubiertas | Cobertura |
|---|---|---|
| EventsViewModel | 170 de 191 | 89,01% |
| AuthValidator | 35 de 35 | 100% |

Las dos clases evaluadas superan el umbral del 80%. Los porcentajes corresponden a las clases analizadas y no a la totalidad del proyecto.

[Evidencia de compilación y pruebas Android](https://github.com/Savka-nayareth/DSY1105-EFT-MODO-GUARDIAN-SHENRIQUEZ/actions/runs/49898717199)

[Evidencia de pruebas de integración del backend](https://github.com/Savka-nayareth/DSY1105-EFT-MODO-GUARDIAN-SHENRIQUEZ/actions/runs/49902881712)

## 12. Validación funcional en dispositivo Android

El 16 de diciembre de 2026 se realizaron las siguientes pruebas manuales:

- Registro de supervisor con código de autorización e inicio de sesión.
- Acceso con Google, registro de administrador y recuperación de contraseña.
- Exportación del historial de eventos en PDF.
- Consulta de datos meteorológicos desde Open-Meteo.
- Obtención de ubicación del dispositivo.
- Captura de fotografía y visualización de evidencia.
- Creación y consulta de incidente.
- Edición de título y prioridad.
- Eliminación del incidente de prueba desde la cuenta administradora.

Durante las pruebas se detectaron y corrigieron inconvenientes de geolocalización y usabilidad del selector de prioridad.

## 13. Firma digital

El APK release utiliza un certificado digital asociado a Savka Henríquez, DSY1105, Duoc UC.

La firma se verifica automáticamente mediante apksigner en GitHub Actions.

El archivo JKS se conserva de forma privada en:

backend/runtime/firmas/modoguardian.jks

La integración continua utiliza los secretos:

- GUARDIAN_KEYSTORE_BASE64
- GUARDIAN_KEYSTORE_PASSWORD

Por seguridad no se publica el almacén de claves ni su contraseña en el repositorio. El JKS debe respaldarse y entregarse únicamente por un medio privado si lo solicita el profesor.

## 14. Gestión del proyecto

El historial de commits y las ejecuciones de GitHub Actions documentan las implementaciones, pruebas y correcciones realizadas durante la evaluación.

Tablero Trello: [Gestión del proyecto Modo Guardián](https://trello.com/b/yacGbaNO/dsy1105-eft-modo-guardian-shenriquez)

## 15. Alcance y consideraciones

- El backend de demostración utiliza H2 persistente.
- Las fotografías y videos permanecen almacenados localmente en el dispositivo.
- El módulo de cámaras gestiona un catálogo y estados registrados; no transmite video CCTV en vivo.
- La recuperación de contraseña admite SMTP configurable; en el entorno de demostración se utiliza un código generado en el registro privado del servicio.
- El acceso con Google requiere conexión a Internet y una cuenta autorizada durante la fase de pruebas.
- El backend en Codespaces debe estar activo durante la demostración.

## 16. Conclusión

Modo Guardián integra desarrollo móvil nativo, recursos del dispositivo, arquitectura modular, servicios REST, persistencia y pruebas automatizadas. La versión 1.0.6 incorpora mejoras obtenidas durante las pruebas funcionales realizadas en un dispositivo Android real.
