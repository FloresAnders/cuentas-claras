# Cuentas Claras

Aplicación Android personal para llevar el registro de deudas: **a quién le debes dinero y quién te debe a ti**. Funciona 100 % sin conexión y guarda todo solo en el teléfono.

Hecha para **FloresAnders** · Costa Rica · 2026.

## Descarga

El APK instalable está en la sección de releases:

- **[Última versión (APK)](https://github.com/FloresAnders/cuentas-claras/releases/latest)**
- Archivo: `CuentasClaras_1.0.0.apk` (Android 8.0 o superior)

### Cómo instalar

1. Abre el enlace del release en el teléfono y descarga el archivo `.apk`.
2. Si Android lo pide, permite instalar apps desconocidas para el navegador o el gestor de archivos.
3. Instala el APK y abre **Cuentas Claras**.

> El APK está firmado con la clave de depuración de Android, para uso personal. Por eso Android puede mostrar un aviso; es normal en apps que no vienen de la Play Store. La app no pide permisos de internet.

## Qué incluye

- **Inicio:** resumen con balance total, cuánto te deben, cuánto debes, avisos de deudas vencidas y por vencer, próximos vencimientos y movimiento reciente.
- **Deudas:** lista de deudas con búsqueda por persona, concepto, nota o teléfono, y filtros (todas, me deben, debo, vencidas, por vencer, pagadas).
- **Registro de deudas:** tipo (me deben / debo), persona, concepto, monto, moneda (CRC o USD), fecha, vencimiento opcional y nota.
- **Personas:** contactos con teléfono y nota opcionales; totales por persona (te debe / le debes) y lista de sus deudas. Al crear una deuda puedes crear la persona en ese momento.
- **Abonos:** pagos parciales con fecha, nota e historial. El saldo pendiente y la barra de progreso se calculan solos. Puedes eliminar un abono para corregir un error.
- **Marcar como pagada:** registra un abono por el saldo pendiente. Para reabrir la deuda, elimina ese abono.
- **Vencimientos:** aviso visual de deudas vencidas y próximas (7 días), con etiquetas como «Vencida hace 3 días» o «Vence mañana».
- **Monedas:** colones costarricenses (CRC) por defecto, con opción de dólares (USD). Cada deuda tiene su moneda y los totales se convierten con la tasa que tú fijes en Ajustes.
- **Formato costarricense:** los colones se muestran como `₡7.991.852,25` y los dólares como `$1,234.56`.
- **Tema:** modo claro y modo oscuro, con detección automática del sistema u opción manual (Sistema / Claro / Oscuro).
- **Edición y borrado:** todo se puede editar. Las acciones destructivas (borrar deuda, persona, abono) siempre piden confirmación. Si borras una persona, se borran también sus deudas y abonos (la app te avisa antes).
- **Guardado automático:** los datos se guardan solos en una base de datos local (Room) y sobreviven a cerrar la app.
- **Privacidad:** sin cuentas, sin nube, sin internet y sin permisos de red. La copia de seguridad en la nube está desactivada.

## Consejos de uso

- Toca el botón **Nueva deuda** en Inicio o Deudas para registrar una deuda. En Personas, el botón es **Nueva persona**.
- Al escribir montos puedes usar el formato que quieras: `7.991.852,25`, `7991852,25`, `7991852.25` o `1,234.56`.
- En **Ajustes → Tipo de cambio** escribe cuántos colones vale 1 dólar (por ejemplo `510,00`) y toca **Aplicar tipo de cambio**. Los totales generales y por persona se recalculan al instante.
- En **Ajustes → Moneda principal** eliges si los totales se muestran en colones o en dólares. Cada deuda conserva su moneda original.
- En **Ajustes → Apariencia** eliges Sistema, Claro u Oscuro.

## Capturas

*(Pendiente agregar capturas de pantalla.)*

## Tecnología

- Kotlin 2.0 + Jetpack Compose (Material 3)
- Navigation Compose
- Room (base de datos SQLite local) con KSP
- DataStore Preferences (ajustes locales)
- AGP 8.7, Gradle 8.11, compileSdk/targetSdk 35, minSdk 26
- Iconos de Material Icons Extended

No usa red, analítica, publicidad ni servicios de terceros.

## Compilar desde el código

La forma más fácil es abrir el proyecto en Android Studio (Ladybug o posterior) y usar **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.

También puedes compilar desde la terminal con JDK 17, Gradle 8.11.1 y el SDK de Android (platform 35 y build-tools 35.0.0):

```bash
gradle assembleRelease
```

El APK queda en `app/build/outputs/apk/release/app-release.apk`.

Pruebas unitarias de formatos, conversión y vencimientos:

```bash
gradle testDebugUnitTest
```

**Publicación automática:** el flujo de GitHub Actions (`.github/workflows/android-release.yml`) compila el APK, corre las pruebas y lo publica en el release `v1.0.0` en cada push a `main`.

## Estructura

```
app/src/main/java/cr/floresanders/cuentasclaras/
├── MainActivity.kt
├── CuentasApp.kt
├── data/            Modelos, DAOs, base de datos Room, repositorio y ajustes
├── util/            Formatos de moneda/fecha, conversión y vencimientos
└── ui/              ViewModel, navegación, tema y pantallas Compose
```

## Licencia

[MIT](LICENSE) © 2026 FloresAnders
