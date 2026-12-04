package com.budgeddubs.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class AccountType(val labelEs: String, val defaultSpendable: Boolean) {
    CASH("Efectivo", true),
    CHECKING("Débito", true),
    SAVINGS("Ahorro", false),
    CREDIT_CARD("Crédito", false),
    OTHER("Otra", true),
}

@Serializable
enum class CategoryType(val labelEs: String) {
    EXPENSE("Gasto"),
    INCOME("Ingreso"),
}

@Serializable
enum class TransactionType(val labelEs: String) {
    EXPENSE("Gasto"),
    INCOME("Ingreso"),
    TRANSFER("Transferencia"),
}

@Serializable
enum class TransactionStatus(val labelEs: String) {
    PENDING("Pendiente"),
    PARTIAL("Parcial"),
    PAID("Pagado"),
}

@Serializable
enum class RecurrenceFrequency(val labelEs: String) {
    ONCE("Único"),
    DAILY("Diaria"),
    WEEKLY("Semanal"),
    EVERY_N_DAYS("Cada N días"),
    EVERY_N_WEEKS("Cada N semanas"),
    EVERY_N_MONTHS("Cada N meses"),
    MONTHLY("Mensual"),
    YEARLY("Anual"),
    FIXED_DAY_OF_MONTH("Día fijo del mes"),
    LAST_DAY_OF_MONTH("Último día del mes"),
    MULTI_DAYS_OF_MONTH("Varios días del mes (ej. 15 y 30)"),
    CUSTOM_WEEKDAYS("Días de la semana (ej. Lun/Mié/Vie)"),
}

@Serializable
enum class OccurrenceStatus(val labelEs: String) {
    PENDING("Pendiente"),
    PARTIAL("Parcial"),
    PAID("Pagado"),
    SKIPPED("Saltado"),
}

@Serializable
enum class OccurrenceEditScope(val labelEs: String) {
    THIS_ONLY("Solo esta ocurrencia"),
    THIS_AND_FOLLOWING("Esta y las siguientes"),
    ALL("Todas las ocurrencias"),
}

@Serializable
enum class BudgetPeriod(val labelEs: String) {
    MONTHLY("Mensual"),
    YEARLY("Anual"),
}

@Serializable
enum class RateSource(val labelEs: String) {
    MANUAL("Manual"),
    INTERNET("Internet"),
}

@Serializable
enum class ThemePalette(val labelEs: String, val subtitleEs: String) {
    JADE_MINERAL("Jade Mineral", "Papel cálido, jade profundo y ocre"),
    TERRACOTA_OAXACA("Terracota Oaxaca", "Barro cocido, agave y crema"),
    INDIGO_TALAVERA("Índigo Talavera", "Azul cobalto, cempasúchil y porcelana"),
    AMBAR_COPAL("Ámbar Copal", "Resina dorada, tinta obsidiana y arena"),
    CUARZO_CIRUELA("Cuarzo & Ciruela", "Ciruela mineral, rosa polvo y perla"),
    BOSQUE_PINO("Bosque Pino", "Verde pino, cobre y neblina"),
    OBSIDIANA_ORO("Obsidiana & Oro", "Tinta profunda, oro viejo y marfil"),
    CORAL_PACIFICO("Coral Pacífico", "Coral vibrante, turquesa y arena"),
    LAVANDA_SIERRA("Lavanda Sierra", "Lavanda mineral, pizarra y menta"),
    CACAO_CANELA("Cacao & Canela", "Expreso cálido, canela tostada y leche"),
    AZUL_AGAVE("Azul Agave", "Agave tequilero, caliza y plata"),
    NOCHE_NEON("Noche Neón", "Cian eléctrico, lima y grafito"),
    DYNAMIC("Material You", "Colores dinámicos del fondo (Android 12+)"),
}

@Serializable
enum class ThemeMode(val labelEs: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro"),
    AMOLED("Negro AMOLED"),
}

@Serializable
enum class CardStyle(val labelEs: String, val descriptionEs: String) {
    EDITORIAL("Editorial", "Bordes finos y esquinas suaves"),
    CAPSULE("Cápsula", "Superficies redondeadas y táctiles"),
    TECHNICAL("Técnico", "Geometría nítida y líneas precisas"),
    GLASS_TONAL("Tonal suave", "Capas traslúcidas sin contorno duro"),
    BOLD_OUTLINE("Neo-Táctil", "Borde marcado con contraste firme"),
}

@Serializable
enum class FontStyleOption(val labelEs: String, val descriptionEs: String) {
    EDITORIAL("Editorial", "Títulos Serif + texto moderno limpio"),
    MODERN_SANS("Moderna", "Geométrica limpia en toda la app"),
    CLASSIC_SERIF("Clásica", "Serif atemporal tipo prensa financiera"),
    SWISS_CONDENSED("Suiza compacta", "Condensada nítida para números altos"),
    TECH_MONO("Técnica Mono", "Monoespaciada en cifras y fechas"),
    CASUAL_FRIENDLY("Amigable", "Títulos orgánicos relajados + cuerpo limpio"),
}

@Serializable
enum class ChartStyleOption(val labelEs: String, val descriptionEs: String) {
    CLASSIC_CURVE("Editorial", "Curva suave, dona y barras redondeadas"),
    MINIMAL_FINE("Minimalista", "Trazos finos sin rellenos pesados"),
    BOLD_BLOCKS("Bloques", "Área intensa, barras gruesas y etiquetas"),
    ANALYTICAL_BARS("Analítico", "Proyección escalonada y barras horizontales"),
}

@Serializable
enum class DensityMode(val labelEs: String) {
    SPACIOUS("Amplia"),
    BALANCED("Equilibrada"),
    COMPACT("Compacta"),
}

@Serializable
enum class PeriodFilter(val labelEs: String) {
    THIS_MONTH("Este mes"),
    LAST_MONTH("Mes pasado"),
    LAST_90_DAYS("Últimos 90 días"),
    THIS_YEAR("Este año"),
    ALL_TIME("Todo"),
}

@Serializable
enum class HomeWidgetId(val labelEs: String, val subtitleEs: String) {
    SAFE_TO_SPEND("Seguro para gastar hoy", "Indicador circular y presupuesto diario"),
    PROJECTED_BALANCE("Saldo proyectado", "Línea temporal con zonas de riesgo"),
    INCOME_VS_EXPENSE("Ingresos vs gastos", "Comparativa mensual en barras"),
    CATEGORY_DONUT("Gasto por categoría", "Dona o barras, top 3 y variación"),
    BUDGETS("Presupuestos", "Avance por categoría con semáforo"),
    UPCOMING_PAYMENTS("Próximos pagos", "Agenda cronológica y vencidos"),
    CARDS("Tarjetas de crédito", "Uso de límite, corte y fecha límite"),
    LOANS("Préstamos", "Avance de pago y saldo pendiente"),
    SAVINGS_RATE("Tasa de ahorro", "Porcentaje ahorrado en el periodo");

    companion object {
        val DEFAULT_ORDER: List<HomeWidgetId> = entries.toList()
        fun parseOrder(csv: String): List<HomeWidgetId> {
            if (csv.isBlank()) return DEFAULT_ORDER
            val parsed = csv.split(",")
                .mapNotNull { name -> entries.firstOrNull { it.name == name.trim() } }
                .distinct()
            val missing = DEFAULT_ORDER.filterNot { it in parsed }
            return parsed + missing
        }

        fun parseSet(csv: String): Set<HomeWidgetId> {
            if (csv.isBlank()) return emptySet()
            return csv.split(",")
                .mapNotNull { name -> entries.firstOrNull { it.name == name.trim() } }
                .toSet()
        }
    }
}
