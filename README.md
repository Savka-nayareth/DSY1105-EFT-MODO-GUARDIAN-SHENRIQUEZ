<p align="center">
  <img src="docs/guardian-logo.svg" width="145" alt="Modo Guardián">
</p>

# Modo Guardián | Evaluación Final Transversal DSY1105

**Estudiante:** Savka Henríquez
**Proyecto base:** Savka Henríquez y Valentín Montesino
**Institución:** Duoc UC - Sede Alameda
**Asignatura:** Desarrollo de Aplicaciones Móviles
**Modalidad de entrega:** Individual
**Versión del código fuente:** 1.0.6

## 1. Descripción del proyecto

Modo Guardián es una aplicación móvil nativa para Android orientada a la gestión de incidentes y monitoreo de seguridad. Permite administrar eventos, consultar estados de cámaras, registrar evidencias fotográficas, obtener la ubicación del dispositivo y consultar condiciones ambientales.

La aplicación utiliza autenticación real, perfiles de usuario con diferentes permisos, persistencia de datos y comunicación con microservicios REST.

## 2. Descarga de la aplicación

[Descargar APK firmado v1.0.3](https://github.com/Savka-nayareth/DSY1105-EFT-MODO-GUARDIAN-SHENRIQUEZ/releases/download/v1.0.3-eft/app-release.apk)

[Consultar versiones publicadas](https://github.com/Savka-nayareth/DSY1105-EFT-MODO-GUARDIAN-SHENRIQUEZ/releases)

## 3. Tecnologías utilizadas

| Tecnología | Función |
|---|---|
| Kotlin | Desarrollo nativo Android |
| Jetpack Compose | Interfaces gráficas |
| MVVM | Organización y separación de responsabilidades |
| Room | Persistencia local de eventos y referencias de evidencias |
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

- Inicio y cierre de sesión.
- Registro y actualización de perfil.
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

La contraseña de las cuentas ficticias de demostración es 123456. No utilizar estas credenciales para producción.

## 8. Microservicios y endpoints

Las solicitudes protegidas utilizan X-Guardian-Key y, cuando corresponde, Authorization: Bearer.

### Usuarios - Puerto interno 8081

| Método | Endpoint | Operación |
|---|---|---|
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

### Iniciar el backend

Desde la raíz del repositorio:

```bash
bash backend/start.sh
```

Comprobar disponibilidad:

```bash
curl -fsS http://127.0.0.1:8080/health
```

Los tres microservicios deben responder con estado UP.

Desde GitHub Codespaces, habilitar el puerto 8080 para una demostración controlada. Mantener los puertos internos privados.

Configurar en la aplicación la URL HTTPS del gateway y la clave generada en backend/runtime/gateway.key.

Detener los servicios después de la demostración:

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

Resultados de cobertura de líneas de la versión 1.0.3:

| Componente | Líneas cubiertas | Cobertura |
|---|---|---|
| EventsViewModel | 170 de 191 | 89,01% |
| AuthValidator | 26 de 26 | 100% |

Las dos clases evaluadas superan el umbral del 80%. Los porcentajes corresponden a las clases analizadas y no a la totalidad del proyecto.

[Evidencia de compilación y pruebas Android](https://github.com/Savka-nayareth/DSY1105-EFT-MODO-GUARDIAN-SHENRIQUEZ/actions/runs/49859545390)

[Evidencia de pruebas de integración del backend](https://github.com/Savka-nayareth/DSY1105-EFT-MODO-GUARDIAN-SHENRIQUEZ/actions/runs/49676679560)

## 12. Validación funcional en dispositivo Android

El 16 de diciembre de 2026 se realizaron las siguientes pruebas manuales:

- Inicio de sesión como supervisor.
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

Tablero Trello: [Gestion del proyecto Modo Guardian](https://trello.com/b/yacGbaNO/dsy1105-eft-modo-guardian-shenriquez)

## 15. Alcance y consideraciones

- El backend de demostración utiliza H2 persistente.
- Las fotografías y videos permanecen almacenados localmente en el dispositivo.
- El módulo de cámaras gestiona un catálogo y estados registrados; no transmite video CCTV en vivo.
- La recuperación de contraseña admite SMTP configurable; en el entorno de demostración se utiliza un código generado en el registro privado del servicio.
- La incorporación de Google como proveedor de autenticación no forma parte de la versión de autenticación validada.
- El backend en Codespaces debe estar activo durante la demostración.

## 16. Conclusión

Modo Guardián integra desarrollo móvil nativo, recursos del dispositivo, arquitectura modular, servicios REST, persistencia y pruebas automatizadas. La versión final incorpora mejoras obtenidas durante las pruebas funcionales realizadas en un dispositivo Android real.
