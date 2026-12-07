# 📄 Facturación e-CF

App Android (Kotlin + Jetpack Compose) para el curso de **Facturación Electrónica DGII**, que consume la API
[`https://factura.ia3x.com/apix`](https://factura.ia3x.com/apix) y emite comprobantes electrónicos reales en el
entorno de pruebas **TesteCF** de la DGII.

## Módulos de la rúbrica

| # | Módulo | Dónde está |
|---|--------|------------|
| I | Cuenta y sesión | `ui/pantallas/auth/`, `ui/pantallas/perfil/` — registro, login, clave temporal, cambio de clave, foto de perfil (cámara/galería), logout |
| II | Clientes y productos + consulta RNC DGII | `ui/pantallas/clientes/`, `ui/pantallas/productos/` — CRUD con búsqueda, paginación y `GET /rnc/{rnc}` |
| III | Emitir factura 31/32 con GPS real | `ui/pantallas/facturas/EmisionScreen.kt` — cálculo previo (`/facturas/calcular`), GPS real, confirmación y polling de estado cada 3 s |
| IV | Mis facturas | `ui/pantallas/facturas/FacturasScreen.kt` — lista paginada, mapa con marcadores (osmdroid), **borradores** (guardar, editar, emitir y proforma PDF), detalle con PDF y compartir |
| V | Dashboard | `ui/pantallas/dashboard/DashboardScreen.kt` — resumen, gráficos dibujados con Canvas y **tasas de cambio** (`GET /tasas`) |
| VI | Foto, adjuntos y nota de crédito | adjuntos en `FacturaDetalleScreen.kt`, nota de crédito en `NotaCreditoScreen.kt` |
| VII | Contenido y comunidad | `ui/pantallas/comunidad/` — noticias, videos y foro |
| VIII | Calidad y presentación | este README, tema propio, ícono del equipo, validaciones y mensajes de error claros |

## Arquitectura

```
app/src/main/java/com/example/appfacturacion/
├── core/            Config, grafo de DI, red (interceptor de auth), sesión cifrada, utilidades
├── data/            ApiService (Retrofit) + DTOs (Gson)
└── ui/
    ├── components/  Estados (carga/error/vacío) y controles reutilizables
    ├── navegacion/  Rutas y pestañas
    ├── pantallas/   Una carpeta por módulo de la rúbrica
    └── AppRoot.kt   NavHost principal + expiración de sesión
```

- **MVVM** con `ViewModel` por pantalla y estado en Compose (`mutableStateOf`).
- **DI manual** mediante `AppGraph` + `LocalGrafo` (sin framework).
- **Sin claves duras**: el header `Authorization` lleva la matrícula antes del login y el token después
  (sin prefijo `Bearer`); el token se guarda cifrado con `EncryptedSharedPreferences`.
- **Errores claros**: todo los errores de la API se traducen a `ApiError` con el mensaje del servidor;
  ante un **429** se muestra el tiempo de espera y el botón de reintentar queda bloqueado hasta terminar
  la cuenta regresiva (nunca se reintenta en bucle).

## Compilar

```powershell
.\gradlew.bat assembleDebug      # APK de prueba
.\gradlew.bat assembleRelease    # APK firmado (requiere keystore.properties)
```

> La firma de release (`keystore/app-release.jks` + `keystore.properties`) **no se sube a git**.

## Publicar en GitHub

```powershell
git remote add origin https://github.com/TU-USUARIO/TU-REPO.git
git push -u origin main --tags
```
