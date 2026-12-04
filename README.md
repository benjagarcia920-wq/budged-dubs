# Budged dubs

**App nativa de Android para control de gastos y finanzas personales, 100% local, gratuita y de código abierto.**

[![Platform](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?logo=android&logoColor=white)](#compilación-y-pruebas)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white)](#arquitectura)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](#diseño-original-y-personalizable)
[![Privacy](https://img.shields.io/badge/Privacidad-100%25%20Local-165E4F)](#privacidad-por-diseño)
[![License: MIT](https://img.shields.io/badge/Licencia-MIT-B07222)](LICENSE)

---

## Descripción

**Budged dubs** está diseñada para ofrecer control financiero completo sin cuentas, sin login, sin anuncios y sin servidores externos. Toda la información financiera vive únicamente en una base de datos local **SQLite/Room** en el teléfono del usuario, con respaldo manual portable en JSON/CSV y bloqueo local opcional por huella o PIN.

---

## Privacidad por diseño

- **Sin cuentas ni inicio de sesión:** la app abre directo a tus finanzas.
- **Cero SDKs de analíticas, publicidad o telemetría.**
- **Exclusión total de respaldos en la nube:** `android:allowBackup="false"` más reglas explícitas en `backup_rules.xml` y `data_extraction_rules.xml` para que Android/Google no copien la base de datos.
- **Funciona 100% sin conexión (modo avión).**
- **Internet opcional y apagado por defecto:** únicamente existe un módulo aislado (`ExchangeRateNetworkClient.kt` con `HttpURLConnection` estándar, cero librerías de red externas) que, si el usuario lo activa manualmente en Ajustes, consulta tasas públicas enviando solo códigos de moneda y muestra la fecha de la última consulta.

---

## Funcionalidades principales

### Gestión diaria y libertad de pagos
- **Registro rápido (≤ 3 toques):** monto, categoría y cuenta/tarjeta, con fecha de hoy editable a cualquier fecha pasada o futura.
- **Traspasos entre cuentas** y tipos claros al crear cuentas (**Efectivo**, **Débito**, **Ahorro**, **Crédito**, **Otra**).
- **Pagos flexibles:** marcar como pagado en una fecha distinta a la programada, con un monto real distinto, o mediante **pagos parciales** sin doble conteo en saldos.
- **Pagos vencidos** destacados con iconos y etiquetas semánticas sin bloquear ninguna acción.

### Programados, suscripciones y calendario
- **Motor de recurrencias completo:** único, diario, semanal, cada *N* días/semanas/meses, mensual (con ajuste seguro en meses cortos y años bisiestos), anual, día fijo del mes, último día del mes, **días múltiples del mes** (ej. quincena `15, 30`) y **días específicos de la semana**.
- **Edición por alcance:** editar *solo esta ocurrencia*, *esta y las siguientes* o *todas*; mover fecha o saltar ocurrencias.
- **Suscripciones personalizables:** ciclo/plan, costo mensual y anual equivalente, color/icono propio y alertas de fin de prueba gratis.
- **Programación por lote en N días:** asistente para crear series repetidas o listas múltiples de movimientos próximos en un solo paso.
- **Calendario mensual interactivo:** mes y año destacados, saldo proyectado por día, marcadores de **corte y fecha límite de tarjetas** y mini-menús contextuales por fecha.
- **Recordatorios locales** mediante `WorkManager`.

### Motor «Seguro para gastar hoy» y dashboards explicativos
- **Cálculo de Seguro para gastar hoy:** `Disponible (cuentas gastables convertidas a moneda base) − Comprometido (pendientes y vencidos hasta el próximo ingreso o fin de mes)`, presupuesto diario y detección automática de déficit.
- **Proyección diaria a 30 días** (global y por cuenta) con identificación de zonas negativas (`< 0`).
- **Dashboards animados con Canvas propio** (cero librerías externas de gráficas) y frases explicativas generadas localmente en español de México:
  - Indicador circular *Seguro para gastar hoy*, curva proyectada, ingresos vs gastos, gasto por categoría con variación vs periodo anterior, presupuestos con semáforo, próximos pagos, tarjetas, préstamos y tasa de ahorro.
  - Accesibilidad: los colores semánticos siempre van acompañados de icono y texto.

### Tarjetas, préstamos, multidivisa y respaldo
- **Tarjetas ilimitadas:** límite, uso, día de corte, día de pago, pago mínimo manual, flujo individual del periodo, **color y símbolo personalizable**, e **historial desplegable** dentro de cada tarjeta además del historial general.
- **Préstamos:** capital, tasa anual opcional, plazo, cuota estimada, saldo restante y calendario de pagos automático.
- **Multidivisa:** moneda base configurable (`MXN` por defecto), tasas manuales y conversión directa/inversa/pivote.
- **Bloqueo local:** PIN (hash SHA-256 con sal) y biometría (`androidx.biometric`).
- **Respaldo e importación:** exportar/importar JSON completo (reemplazar o combinar con confirmación), exportar CSV compatible con Excel, aviso cada *N* días sin respaldar e **importador local de CSV bancarios con reglas de palabras clave** (sin IA en la nube).

### Diseño original y personalizable (*Estudio Visual*)
- **12 paletas artesanales + Material You** (*Jade Mineral*, *Terracota Oaxaca*, *Índigo Talavera*, *Ámbar Copal*, *Cuarzo & Ciruela*, *Bosque Pino*, *Obsidiana & Oro*, *Coral Pacífico*, *Lavanda Sierra*, *Cacao & Canela*, *Azul Agave*, *Noche Neón*).
- **Modos:** Sistema, Claro, Oscuro y **Negro AMOLED**.
- **6 estilos tipográficos**, **5 estilos de tarjeta**, **4 presentaciones de gráficas** (*Editorial*, *Minimalista*, *Bloques* y *Analítico*), densidad ajustable y **reordenamiento/visibilidad de widgets en Inicio**.
- **2 Widgets nativos para la pantalla de inicio de Android:** *Registro rápido* (acceso en 1 toque a gasto/ingreso) y *Gráficas y resumen* en vivo.

---

## Arquitectura

Proyecto Android nativo en un único módulo (`:app`) con separación limpia por capas para facilitar contribuciones open-source:

```text
app/src/main/kotlin/com/budgeddubs/app/
├── data/
│   ├── db/            # Room Database (v2 con MIGRATION_1_2), 11 entidades y DAOs reactivos (Flow)
│   ├── model/         # Enums serializables (recurrencias, paletas, fuentes, estilos de gráfica)
│   ├── network/       # ExchangeRateNetworkClient.kt (único archivo de red, apagado por defecto)
│   └── repository/    # FinanceRepository, BackupManager (JSON/CSV) y SeedData
├── domain/            # Motores 100% Kotlin puro: RecurrenceEngine, SafeToSpendEngine,
│                      # BalanceCalculator, AnalyticsEngine, CurrencyConverter, LoanCalculator, BankCsvImporter
├── notifications/     # ReminderScheduler (WorkManager local)
├── security/          # AppLockManager (PIN SHA-256 con sal + BiometricPrompt)
├── widget/            # AppWidgetProviders nativos (Registro rápido y Gráficas en Canvas)
└── ui/
    ├── theme/         # Motor extensible de 12 paletas, 6 tipografías y 5 estilos de tarjeta
    ├── components/    # Gráficas Canvas animadas, Registro rápido, botones ? de ayuda y bloqueo
    ├── screens/       # 9 pantallas completas en Jetpack Compose + Material 3
    ├── previews/      # @Preview de Jetpack Compose con datos de ejemplo
    └── state/         # AppViewModel (StateFlow reactivo)
```

---

## Compilación y pruebas

Requisitos: **Android SDK (API 36)** y **JDK 17+** (Gradle gestiona el toolchain automáticamente).

```bash
# Ejecutar las pruebas unitarias (19 pruebas en dominio, recurrencias, seguro para gastar, respaldo y CSV)
./gradlew testDebugUnitTest

# Compilar APK de depuración
./gradlew assembleDebug
```

El APK generado se guarda en `app/build/outputs/apk/debug/app-debug.apk`.

---

## Contribuciones y licencia

Las contribuciones, nuevas paletas artesanales, reglas locales de importación bancaria y mejoras son bienvenidas mediante *Issues* y *Pull Requests*.

Distribuido bajo la licencia **MIT**. Consulta [LICENSE](LICENSE) para más detalles.
