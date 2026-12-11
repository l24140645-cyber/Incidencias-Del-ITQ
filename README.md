# 🏫 FixITQ - Sistema de Reporte de Incidencias en Campus (TecNM ITQ)

![Android](https://img.shields.io/badge/Platform-Android-green.svg)
![Java](https://img.shields.io/badge/Language-Java-orange.svg)
![Firebase](https://img.shields.io/badge/Backend-Firebase-FFCA28.svg)
![OSMDroid](https://img.shields.io/badge/Maps-OSMDroid-blue.svg)
![License](https://img.shields.io/badge/License-MIT-brightgreen.svg)

**FixITQ** es una aplicación móvil nativa para Android desarrollada en **Java** diseñada para la gestión, reporte y seguimiento en tiempo real de incidencias de infraestructura dentro del campus Centro del **Tecnológico Nacional de México Campus Querétaro (ITQ Centro)**.

---

## 🚀 Características Principales

### 🔐 Autenticación y Control de Roles
* **Validación de Correo Institucional**: Registro e inicio de sesión restringido exclusivamente a cuentas con dominio `@itq.edu.mx`.
* **Dos Roles de Usuario**:
  * **Alumno / Docente**: Puede reportar incidencias dentro del campus, adjuntar fotografías, ver sus propios reportes o la lista pública global del campus.
  * **Administrador**: Puede explorar el mapa interactivo y la lista global, actualizar el estatus de los reportes (*Pendiente*, *En proceso*, *Resuelto*) y eliminar incidencias. Tiene restringida la creación de nuevos reportes.
* **Alta de Administradores Segura**: Requiere una clave secreta de autorización institucional (`ITQ2025`) al registrarse.

### 🗺️ Mapa Interactivo Satelital sin API Key (OSMDroid)
* **Visualización sin costos de Google Cloud**: Utiliza la librería libre **OSMDroid** conectada al servidor satelital de **ArcGIS World Imagery** y **OpenStreetMap (MAPNIK)**.
* **Geofencing Perimetral del Campus**: Delimita e ilustra visualmente una zona circular de **200 metros** en color guinda institucional alrededor del punto central del ITQ Centro (`20.594° N, -100.405° O`).
* **Pines Dinámicos**:
  * 🟠 **Pendiente**: Pin naranja con icono de alerta (`!`).
  * 🔵 **En Proceso**: Pin azul con icono de engranaje.
  * 🟢 **Resuelto**: Pin verde con icono de confirmación (`✓`).
* **Alternado de Mapa**: Botón integrado para cambiar entre la vista vectorial y la vista de fotos satelitales en tiempo real.

### 📸 Captura y Compresión de Fotos (0% Costo de Storage)
* **Permisos Dinámicos y Cámara Nativa**: Captura fotos utilizando `FileProvider` con solicitud dinámica del permiso `Manifest.permission.CAMERA`.
* **Compresión a Base64**: Redimensiona las fotografías a un tamaño óptimo (máx. 600px) y las comprime en formato JPEG (60% calidad) convirtiéndolas a cadenas **Base64** que se almacenan directamente en los documentos de **Firestore**. Esto elimina la dependencia de servicios pagados de *Firebase Storage*.

### ⚡ Sincronización en Tiempo Real (Firestore)
* **Actualización Multidispositivo Instantánea**: Utiliza escuchadores `addSnapshotListener` de Firestore. Cuando un usuario envía un reporte desde un teléfono, aparece al instante en la lista y mapa de los demás dispositivos.
* **Filtros Dinámicos**: Permite filtrar las incidencias por *Todas*, *Mis reportes*, *Pendientes*, *En proceso* y *Resueltas*.

### 🔔 Notificaciones Push
* Servicio en segundo plano mediante `FirebaseMessagingService` (`FixItqMessagingService`) que envía el token FCM del usuario y notifica cuando cambia el estatus de un reporte.

---

## 🛠️ Tecnologías y Librerías

| Tecnología | Descripción |
| :--- | :--- |
| **Java (Android SDK)** | Lenguaje principal de desarrollo nativo. |
| **Material Design 3** | UI moderna con componentes adaptativos y paleta de colores institucional ITQ. |
| **Firebase Auth** | Autenticación y gestión de usuarios. |
| **Cloud Firestore** | Base de datos NoSQL en tiempo real para usuarios e incidencias. |
| **OSMDroid 6.1.18** | Motor de mapas interactivos de código abierto sin dependencias de Google Maps API. |
| **ArcGIS World Imagery** | Proveedor de imágenes satelitales de alta resolución. |
| **Glide 4.16.0** | Carga y renderizado fluido de imágenes y decodificación de cadenas Base64. |
| **Play Services Location** | Obtención de coordenadas GPS precisas con `FusedLocationProviderClient`. |

---

## 📁 Estructura del Proyecto

```text
com.itq.itqinsidencias
├── adapter
│   └── IncidenciaAdapter.java         # Adaptador para el RecyclerView con decodificador Base64
├── model
│   ├── Incidencia.java                # Modelo de datos de Incidencias (Firestore)
│   └── Usuario.java                   # Modelo de datos de Usuario
├── service
│   └── FixItqMessagingService.java    # Servicio de notificaciones push de Firebase FCM
├── util
│   └── CampusGeoUtils.java            # Utilidades de geofencing y fórmula de Haversine (200m)
├── DetalleIncidenciaActivity.java     # Vista detallada y panel de administración
├── LoginActivity.java                 # Inicio de sesión con validación @itq.edu.mx
├── MainActivity.java                  # Pantalla principal con filtros en tiempo real
├── MapaIncidenciasActivity.java       # Mapa satelital OSMDroid con zona de 200m y pines
├── NuevaIncidenciaActivity.java        # Formulario de reportes, GPS y cámara/Base64
└── RegisterActivity.java              # Registro con opción de alta de Administradores
```

---

## 📋 Requisitos de Instalación y Ejecución

1. **Android Studio**: Jellyfish (2024.1.1) o superior.
2. **Android SDK**:
   * Minimum SDK: `24` (Android 7.0 Nougat)
   * Target SDK: `35` (Android 15)
3. **Java Development Kit (JDK)**: JDK 11 o superior.
4. **Conexión a Firebase**: El proyecto incluye la configuración para conectarse al proyecto de Firebase Firestore y Auth.

---

## 🔑 Credenciales e Información de Prueba

* **Dominio Requerido para Correos**: `@itq.edu.mx` *(ejemplo: `alumno@itq.edu.mx` o `admin@itq.edu.mx`)*
* **Clave de Autorización para Registro de Administrador**: `ITQ2025`
* **Coordenadas del Campus ITQ Centro**: `20.594° N, -100.405° O` (Radio perimetral: `200 metros`)

---

## 📄 Licencia

Este proyecto está bajo la Licencia **MIT**. Consulta el archivo `LICENSE` para más detalles.
