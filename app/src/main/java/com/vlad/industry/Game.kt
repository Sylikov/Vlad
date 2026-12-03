package com.vlad.industry

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

var N = 56
const val OUT_CAP = 60
const val IN_CAP = 40
const val SHOP_CAP = 80
const val WH_CAP = 200
const val MAX_LEVEL = 3
const val HIST = 240
const val ROAD = 1
const val RAIL = 2
const val WATER = 4
const val AIR = 8
const val ROAD_COST = 25
const val RAIL_COST = 80
const val FOREST_CLEAR = 40
const val WIN_VALUE = 5_000_000L

const val T_GRASS = 0
const val T_WATER = 1
const val T_FOREST = 2

const val D_NONE = 0
const val D_ORE = 1
const val D_COAL = 2
const val D_SAND = 3
const val D_OIL = 4

// Finance categories
const val F_SALES = 0
const val F_BUILD = 1
const val F_UPKEEP = 2
const val F_TRANSPORT = 3
const val F_INTEREST = 4
val FIN_NAMES = arrayOf("Продажи", "Строительство", "Содержание зданий", "Транспорт", "Проценты по кредиту")

val MONTHS = arrayOf("Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек")

fun fmt(v: Long): String {
    val s = abs(v).toString().reversed().chunked(3).joinToString(" ").reversed()
    return if (v < 0) "-$s" else s
}
fun fmt(v: Int) = fmt(v.toLong())

enum class Good(val title: String, val icon: String, val year: Int, val base: Int, val consumer: Boolean, val need: Double = 0.0) {
    WOOD("Древесина", "🪵", 1900, 5, false),
    GRAIN("Зерно", "🌾", 1900, 4, false),
    COTTON("Хлопок", "☁", 1900, 5, false),
    ORE("Руда", "🪨", 1900, 6, false),
    COAL("Уголь", "⚫", 1900, 5, false),
    SAND("Песок", "🟨", 1900, 3, false),
    OIL("Нефть", "🛢", 1920, 10, false),
    PLANKS("Доски", "🟫", 1900, 12, false),
    FLOUR("Мука", "⚪", 1900, 10, false),
    STEEL("Сталь", "🔩", 1900, 22, false),
    GLASS("Стекло", "🔷", 1900, 14, false),
    FABRIC("Ткань", "🧵", 1900, 12, false),
    PLASTIC("Пластик", "🧪", 1935, 25, false),
    ELECTRONICS("Электроника", "💾", 1950, 60, false),
    BREAD("Хлеб", "🍞", 1900, 30, true, 40.0),
    CLOTHES("Одежда", "👕", 1900, 55, true, 10.0),
    FURNITURE("Мебель", "🪑", 1900, 90, true, 5.0),
    DISHES("Посуда", "🍽", 1900, 35, true, 8.0),
    TOOLS("Инструменты", "🔨", 1905, 95, true, 4.0),
    BICYCLE("Велосипед", "🚲", 1905, 160, true, 2.5),
    CAR("Автомобиль", "🚗", 1925, 1100, true, 0.8),
    RADIO("Радиоприёмник", "📻", 1935, 300, true, 1.8),
    TOYS("Игрушки", "🧸", 1945, 70, true, 6.0),
    TV("Телевизор", "📺", 1955, 700, true, 1.2),
    COMPUTER("Компьютер", "💻", 1980, 1600, true, 0.8),
    PHONE("Мобильный телефон", "📱", 1995, 900, true, 1.8),
    EGGS("Яйца", "🥚", 1900, 12, true, 35.0),
    MILK("Молоко", "🥛", 1900, 14, true, 30.0),
    MEAT("Мясо", "🍖", 1900, 15, false),
    SAUSAGE("Колбаса", "🌭", 1900, 40, true, 12.0),
    FRUIT("Фрукты", "🍎", 1900, 16, true, 22.0);
}

enum class Kind { RAW, FACTORY, SHOP, WAREHOUSE, STATION, PORT, AIRPORT }
enum class Need { GRASS, FOREST_ADJ, ORE, COAL, SAND, OIL, NEAR_CITY, RAIL_ADJ, WATER_ADJ }
class Inp(val g: Good, val n: Int)

private fun c(v: Long) = v.toInt()

enum class BType(
    val title: String, val icon: String, val cost: Int, val upkeep: Int, val kind: Kind, val need: Need,
    val inputs: List<Inp>, val output: Good?, val outQty: Int, val cycle: Int, val year: Int, val color: Int
) {
    FARM("Ферма", "🌾", 8000, 100, Kind.RAW, Need.GRASS, listOf(), Good.GRAIN, 4, 1, 1900, c(0xFFE6C84Bu.toLong())),
    COTTON_FARM("Хлопковая плантация", "☁", 9000, 150, Kind.RAW, Need.GRASS, listOf(), Good.COTTON, 3, 1, 1900, c(0xFFF5F5F5u.toLong())),
    LUMBER("Лесозаготовка", "🪓", 7000, 120, Kind.RAW, Need.FOREST_ADJ, listOf(), Good.WOOD, 3, 1, 1900, c(0xFF8D6E63u.toLong())),
    ORE_MINE("Рудник", "⛏", 15000, 250, Kind.RAW, Need.ORE, listOf(), Good.ORE, 3, 1, 1900, c(0xFFA1887Fu.toLong())),
    COAL_MINE("Угольная шахта", "⚒", 14000, 250, Kind.RAW, Need.COAL, listOf(), Good.COAL, 3, 1, 1900, c(0xFF616161u.toLong())),
    SAND_PIT("Песчаный карьер", "⛰", 6000, 100, Kind.RAW, Need.SAND, listOf(), Good.SAND, 4, 1, 1900, c(0xFFFFE082u.toLong())),
    OIL_WELL("Нефтевышка", "🛢", 25000, 400, Kind.RAW, Need.OIL, listOf(), Good.OIL, 3, 1, 1920, c(0xFF424242u.toLong())),

    SAWMILL("Пилорама", "🪚", 14000, 250, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.WOOD, 2)), Good.PLANKS, 2, 1, 1900, c(0xFFBCAAA4u.toLong())),
    MILL("Мельница", "⚙", 12000, 150, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.GRAIN, 2)), Good.FLOUR, 3, 1, 1900, c(0xFFFFF59Du.toLong())),
    STEEL_MILL("Сталелитейный завод", "🏭", 40000, 600, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.ORE, 2), Inp(Good.COAL, 1)), Good.STEEL, 1, 1, 1900, c(0xFF78909Cu.toLong())),
    GLASS_F("Стекольный завод", "🔷", 22000, 350, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.SAND, 2), Inp(Good.COAL, 1)), Good.GLASS, 2, 1, 1900, c(0xFF80DEEAu.toLong())),
    WEAVING("Ткацкая фабрика", "🧵", 18000, 300, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.COTTON, 2)), Good.FABRIC, 2, 1, 1900, c(0xFFCE93D8u.toLong())),
    PLASTIC_F("Химический завод", "🧪", 50000, 700, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.OIL, 2)), Good.PLASTIC, 1, 1, 1935, c(0xFFA5D6A7u.toLong())),
    ELECTRO_F("Завод электроники", "💾", 80000, 1000, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.PLASTIC, 1), Inp(Good.GLASS, 1)), Good.ELECTRONICS, 1, 2, 1950, c(0xFF90CAF9u.toLong())),

    BAKERY("Пекарня", "🍞", 12000, 150, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.FLOUR, 1)), Good.BREAD, 3, 1, 1900, c(0xFFFFCC80u.toLong())),
    TAILOR("Швейная фабрика", "👕", 18000, 300, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.FABRIC, 2)), Good.CLOTHES, 1, 1, 1900, c(0xFFF48FB1u.toLong())),
    FURNITURE_F("Мебельная фабрика", "🪑", 20000, 300, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.PLANKS, 3)), Good.FURNITURE, 1, 1, 1900, c(0xFFD7CCC8u.toLong())),
    DISH_F("Посудная фабрика", "🍽", 16000, 250, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.GLASS, 1)), Good.DISHES, 1, 1, 1900, c(0xFFE1F5FEu.toLong())),
    TOOL_F("Инструментальный завод", "🔨", 25000, 400, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.STEEL, 1), Inp(Good.PLANKS, 1)), Good.TOOLS, 1, 1, 1905, c(0xFFB0BEC5u.toLong())),
    BIKE_F("Велосипедный завод", "🚲", 30000, 450, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.STEEL, 2)), Good.BICYCLE, 1, 2, 1905, c(0xFFFFAB91u.toLong())),
    CAR_F("Автозавод", "🚗", 120000, 1500, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.STEEL, 3), Inp(Good.GLASS, 1), Inp(Good.FABRIC, 1)), Good.CAR, 1, 3, 1925, c(0xFFEF5350u.toLong())),
    RADIO_F("Радиозавод", "📻", 60000, 800, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.PLASTIC, 1), Inp(Good.GLASS, 1), Inp(Good.STEEL, 1)), Good.RADIO, 1, 2, 1935, c(0xFFFFD54Fu.toLong())),
    TOY_F("Фабрика игрушек", "🧸", 30000, 400, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.PLASTIC, 1)), Good.TOYS, 2, 1, 1945, c(0xFFFFF176u.toLong())),
    TV_F("Завод телевизоров", "📺", 120000, 1500, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.ELECTRONICS, 1), Inp(Good.GLASS, 1), Inp(Good.PLASTIC, 1)), Good.TV, 1, 2, 1955, c(0xFF7986CBu.toLong())),
    PC_F("Компьютерный завод", "💻", 200000, 2500, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.ELECTRONICS, 2), Inp(Good.PLASTIC, 1)), Good.COMPUTER, 1, 2, 1980, c(0xFF4DB6ACu.toLong())),
    PHONE_F("Завод мобильных телефонов", "📱", 180000, 2200, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.ELECTRONICS, 1), Inp(Good.PLASTIC, 1)), Good.PHONE, 1, 1, 1995, c(0xFF9575CDu.toLong())),

    SHOP("Универмаг", "🏬", 25000, 350, Kind.SHOP, Need.NEAR_CITY, listOf(), null, 0, 1, 1900, c(0xFF42A5F5u.toLong())),
    WAREHOUSE("Склад", "📦", 8000, 100, Kind.WAREHOUSE, Need.GRASS, listOf(), null, 0, 1, 1900, c(0xFFFFB74Du.toLong())),
    STATION("Ж/д станция", "🚉", 5000, 80, Kind.STATION, Need.RAIL_ADJ, listOf(), null, 0, 1, 1900, c(0xFF8D6E63u.toLong())),
    PORT("Порт", "⚓", 12000, 150, Kind.PORT, Need.WATER_ADJ, listOf(), null, 0, 1, 1900, c(0xFF5C6BC0u.toLong())),
    AIRPORT("Грузовой аэропорт", "🛫", 50000, 600, Kind.AIRPORT, Need.GRASS, listOf(), null, 0, 1, 1925, c(0xFF90A4AEu.toLong())),

    CHICKEN_FARM("Птицеферма", "🐔", 9000, 120, Kind.RAW, Need.GRASS, listOf(), Good.EGGS, 3, 1, 1900, c(0xFFFFF9C4u.toLong())),
    DAIRY_FARM("Молочная ферма", "🐄", 12000, 160, Kind.RAW, Need.GRASS, listOf(), Good.MILK, 3, 1, 1900, c(0xFFECEFF1u.toLong())),
    PIG_FARM("Мясная ферма", "🐖", 11000, 150, Kind.RAW, Need.GRASS, listOf(), Good.MEAT, 2, 1, 1900, c(0xFFF8BBD0u.toLong())),
    ORCHARD("Фруктовый сад", "🍎", 8000, 100, Kind.RAW, Need.GRASS, listOf(), Good.FRUIT, 6, 1, 1900, c(0xFF81C784u.toLong())),
    BUTCHERY("Мясокомбинат", "🌭", 16000, 250, Kind.FACTORY, Need.GRASS, listOf(Inp(Good.MEAT, 2)), Good.SAUSAGE, 2, 1, 1900, c(0xFFEF9A9Au.toLong())),

    FOOD_SHOP("Продуктовый магазин", "🛒", 7000, 120, Kind.SHOP, Need.NEAR_CITY, listOf(), null, 0, 1, 1900, c(0xFF66BB6Au.toLong())),
    CLOTHES_SHOP("Магазин одежды", "👗", 8000, 130, Kind.SHOP, Need.NEAR_CITY, listOf(), null, 0, 1, 1900, c(0xFFEC407Au.toLong())),
    HOME_SHOP("Хозтовары и мебель", "🛋", 9000, 140, Kind.SHOP, Need.NEAR_CITY, listOf(), null, 0, 1, 1900, c(0xFF8D6E63u.toLong())),
    TOY_SHOP("Игрушки и спорт", "⚽", 8000, 130, Kind.SHOP, Need.NEAR_CITY, listOf(), null, 0, 1, 1905, c(0xFFFFCA28u.toLong())),
    ELECTRO_SHOP("Магазин электроники", "🔌", 15000, 220, Kind.SHOP, Need.NEAR_CITY, listOf(), null, 0, 1, 1935, c(0xFF5C6BC0u.toLong())),
    CAR_SHOP("Автосалон", "🚘", 30000, 400, Kind.SHOP, Need.NEAR_CITY, listOf(), null, 0, 1, 1925, c(0xFF78909Cu.toLong()));

    /** Goods a shop of this type can sell. */
    val sells: Set<Good> get() = when (this) {
        SHOP -> Good.entries.filter { it.consumer }.toSet()
        FOOD_SHOP -> setOf(Good.BREAD, Good.EGGS, Good.MILK, Good.SAUSAGE, Good.FRUIT)
        CLOTHES_SHOP -> setOf(Good.CLOTHES)
        HOME_SHOP -> setOf(Good.FURNITURE, Good.DISHES, Good.TOOLS)
        TOY_SHOP -> setOf(Good.TOYS, Good.BICYCLE)
        ELECTRO_SHOP -> setOf(Good.RADIO, Good.TV, Good.COMPUTER, Good.PHONE)
        CAR_SHOP -> setOf(Good.CAR)
        else -> emptySet()
    }
    /** Shoppers prefer specialised shops over the department store. */
    val appeal get() = if (this == SHOP) 0.75 else 1.25
    val isFarm get() = this in FARMS
    val isCrop get() = this == FARM || this == COTTON_FARM || this == ORCHARD

    companion object {
        val FARMS by lazy { setOf(FARM, COTTON_FARM, CHICKEN_FARM, DAIRY_FARM, PIG_FARM, ORCHARD) }
    }

    val size get() = if (kind == Kind.RAW || kind == Kind.FACTORY || kind == Kind.AIRPORT) 2 else 1
    val hubRadius get() = when (kind) { Kind.STATION -> 2; Kind.PORT, Kind.AIRPORT -> 3; else -> 0 }
    val isHub get() = hubRadius > 0
    fun upgradeCost(level: Int) = cost * 6 / 10 * level

    fun recipe(): String {
        if (kind == Kind.SHOP) return "продаёт: " + sells.filter { it.consumer }.joinToString(" ") { it.icon }
        if (kind == Kind.WAREHOUSE) return "хранит любые товары (до $WH_CAP каждого) для перевалки"
        if (kind == Kind.STATION) return "поезда грузятся у зданий в радиусе 2 клеток от станции"
        if (kind == Kind.PORT) return "суда грузятся у зданий в радиусе 3 клеток от порта"
        if (kind == Kind.AIRPORT) return "самолёты грузятся у зданий в радиусе 3 клеток от аэропорта"
        val o = "${output!!.icon} ${output.title} ×$outQty"
        val t = if (cycle == 1) "в день" else "за $cycle дн."
        if (inputs.isEmpty()) return "$o $t"
        return inputs.joinToString(" + ") { "${it.g.icon}${it.g.title} ×${it.n}" } + " → $o $t"
    }
}

enum class VType(val title: String, val icon: String, val net: Int, val year: Int, val cap: Int, val speed: Double, val cost: Int, val upkeep: Int, val color: Int) {
    CART("Конная повозка", "🐴", ROAD, 1900, 10, 4.0, 800, 30, c(0xFF8D6E63u.toLong())),
    TRUCK("Грузовик", "🚚", ROAD, 1915, 16, 5.0, 3000, 120, c(0xFFE53935u.toLong())),
    BIG_TRUCK("Тяжёлый грузовик", "🚛", ROAD, 1950, 30, 7.0, 9000, 250, c(0xFF1E88E5u.toLong())),
    STEAM("Паровоз", "🚂", RAIL, 1900, 50, 5.0, 15000, 400, c(0xFF212121u.toLong())),
    DIESEL("Тепловоз", "🚆", RAIL, 1940, 90, 7.0, 35000, 700, c(0xFF2E7D32u.toLong())),
    ELECTRIC("Электровоз", "🚄", RAIL, 1970, 150, 10.0, 70000, 1000, c(0xFFC62828u.toLong())),
    BARGE("Баржа", "⛴", WATER, 1900, 60, 3.0, 9000, 200, c(0xFF6D4C41u.toLong())),
    SHIP("Грузовое судно", "🚢", WATER, 1930, 160, 5.0, 40000, 600, c(0xFF37474Fu.toLong())),
    PLANE("Грузовой самолёт", "✈", AIR, 1925, 15, 14.0, 60000, 1500, c(0xFFECEFF1u.toLong())),
    JET("Реактивный транспортник", "🛩", AIR, 1960, 50, 24.0, 160000, 3500, c(0xFFFFFFFFu.toLong()));

    val netName get() = when (net) { ROAD -> "по дороге"; RAIL -> "по рельсам"; WATER -> "по воде"; else -> "по воздуху" }
}

class City(val name: String, val cx: Int, val cy: Int, var pop: Int) {
    val priceMult = DoubleArray(Good.entries.size) { 1.0 }
    val acc = DoubleArray(Good.entries.size)
    val soldMonth = IntArray(Good.entries.size)
    val soldLast = IntArray(Good.entries.size)
    val playerSoldMonth = IntArray(Good.entries.size)
    val playerSoldLast = IntArray(Good.entries.size)
    fun price(g: Good) = (g.base * priceMult[g.ordinal]).toInt()
    var era = DoubleArray(Good.entries.size) { 1.0 }
    val histPop = ArrayList<Long>()
    fun monthlyDemand(g: Good) = pop / 1000.0 * g.need * era[g.ordinal]
    /** House tiles of the city and whether each is in the wealthy centre (refreshed monthly). */
    var homes = IntArray(0)
    var rich = BooleanArray(0)
    var homesStamp = -1
}

/** Goods wanted mostly by the wealthy centre / by working-class outskirts. */
val LUXURY = setOf(Good.CAR, Good.TV, Good.COMPUTER, Good.PHONE, Good.FURNITURE, Good.RADIO, Good.TOYS, Good.SAUSAGE, Good.FRUIT)
val BASIC = setOf(Good.BREAD, Good.MILK, Good.EGGS, Good.CLOTHES, Good.TOOLS, Good.DISHES, Good.MEAT, Good.BICYCLE)
fun districtMult(g: Good, rich: Boolean) = when (g) {
    in LUXURY -> if (rich) 1.8 else 0.6
    in BASIC -> if (rich) 0.7 else 1.2
    else -> 1.0
}
/** How far (in tiles) customers walk to a shop. */
const val SHOP_R = 5

class Building(val id: Int, val type: BType, val x: Int, val y: Int, var owner: Int) {
    var ad = 0
    /** Shop price multiplier per good (1.0 = city market price). */
    val pm = DoubleArray(Good.entries.size) { 1.0 }
    var fields = 0
    var farmAcc = 0.0
    var lacking: Good? = null
    var revToday = 0L
    val size = type.size
    var level = 1
    val stock = IntArray(Good.entries.size)
    fun tiles(): List<Pair<Int, Int>> = (0 until size).flatMap { dy -> (0 until size).map { dx -> (x + dx) to (y + dy) } }
    fun perimeter(): List<Pair<Int, Int>> {
        val r = ArrayList<Pair<Int, Int>>()
        for (k in 0 until size) { r.add(x + k to y - 1); r.add(x + k to y + size); r.add(x - 1 to y + k); r.add(x + size to y + k) }
        return r.filter { it.first in 0 until N && it.second in 0 until N }
    }
    fun dist(px: Int, py: Int) = max(max(x - px, px - (x + size - 1)), max(y - py, py - (y + size - 1))).coerceAtLeast(0)
    fun capFor(g: Good): Int = when (type.kind) {
        Kind.SHOP -> SHOP_CAP
        Kind.RAW -> if (type == BType.ORCHARD) 400 * level else OUT_CAP * level
        Kind.WAREHOUSE -> WH_CAP
        else -> if (g == type.output) OUT_CAP * level else IN_CAP * level
    }
    var progress = 0
    var city = -1
    var revMonth = 0L
    val soldM = IntArray(Good.entries.size)
    val soldL = IntArray(Good.entries.size)
    /** Days in the month a good was out of stock while customers wanted it. */
    val emptyM = IntArray(Good.entries.size)
    val emptyL = IntArray(Good.entries.size)
    var revLast = 0L
    var producedMonth = 0
    var producedLast = 0
    var idleReason = ""
}

enum class VState { LOAD, GO, UNLOAD, BACK }

class Stop(val b: Building, val load: Good?)

class Vehicle(val id: Int, val type: VType, val stops: List<Stop>) {
    val hold = IntArray(Good.entries.size)
    var cur = 0            // stop we are at (or heading to while moving)
    var moving = false
    var path: IntArray = IntArray(0)
    var pathVer = -1
    var p = 0.0
    var wait = 0.0
    var stuck = false
    var delivered = 0
    val owner get() = stops[0].b.owner
    val cargo get() = hold.sum()
    val from get() = stops[0].b
    val to get() = stops[1].b
    val good get() = stops.firstNotNullOfOrNull { it.load } ?: Good.GRAIN
    val backGood get() = if (stops.size == 2) stops[1].load else null
    val state get() = when { moving && cur == 0 -> VState.BACK; moving -> VState.GO; stops[cur].load != null -> VState.LOAD; else -> VState.UNLOAD }
    fun involves(b: Building) = stops.any { it.b === b }
    fun describe() = "${type.icon} ${type.title}: " + stops.joinToString(" → ") { s -> s.b.type.title + (s.load?.let { " [${it.icon}]" } ?: "") } + if (stops.size > 2) " ↺" else ""
}

class Company(val name: String, val color: Int) {
    var money = 250_000L
    val inv = IntArray(Good.entries.size)
    var target: Good? = null
    var base = 0
    val goods = mutableSetOf<Good>()
    var profitMonth = 0L
    var profitLast = 0L
    var acquired = false
}

class UndoAct(val desc: String, val revert: () -> Unit)

class World {
    val rnd = Random(System.nanoTime())
    val terrain = IntArray(N * N)
    val deposit = IntArray(N * N)
    /** Soil fertility / deposit richness in percent (50..160). */
    val rich = IntArray(N * N) { 100 }
    /** Day until which the city won't rebuild a lot (after the player demolished a house). */
    val lotUntil = IntArray(N * N)

    /** Distance (Chebyshev) from the tile to the nearest city centre. */
    fun cityDist(x: Int, y: Int): Int = cities.minOfOrNull { max(abs(it.cx - x), abs(it.cy - y)) } ?: 99
    /** Radius around a city centre where industry is forbidden (grows with the city). */
    fun zoneR(c: City) = cityR(c) + 3
    /** Land price multiplier: expensive near cities, cheap far away. */
    fun landMult(x: Int, y: Int): Double {
        val d = cityDist(x, y)
        return when { d <= 9 -> 1.6; d <= 13 -> 1.25; d <= 19 -> 1.0; else -> 0.75 }
    }
    fun costAt(t: BType, x: Int, y: Int): Long = if (t.kind == Kind.SHOP) t.cost.toLong() else (t.cost * landMult(x, y)).toLong()
    fun upkeepOf(b: Building): Long = (b.type.upkeep * b.level * (if (b.type.kind == Kind.SHOP) 1.0 else landMult(b.x, b.y))).toLong()
    fun siteNote(t: BType, x: Int, y: Int): String {
        val sb = StringBuilder()
        if (t.kind == Kind.SHOP) {
            val ci = cityNear(x, y)
            if (ci >= 0) { val c = cities[ci]; if (c.homesStamp != day / 30) refreshHomes(ci)
                var n = 0; var r = 0
                for (k in c.homes.indices) if (max(abs(c.homes[k] % N - x), abs(c.homes[k] / N - y)) <= SHOP_R) { n++; if (c.rich[k]) r++ }
                sb.append(" · охват $n домов" + if (r * 2 > n) " (центр)" else " (окраина)") }
        }
        if (t.kind != Kind.SHOP) { val m = landMult(x, y); sb.append(when { m > 1.4 -> " · земля дорогая"; m > 1.1 -> " · земля дороже"; m < 0.9 -> " · земля дешёвая"; else -> "" }) }
        if (t.kind == Kind.RAW) {
            val ts = Building(0, t, x, y, 0).tiles().filter { inMap(it.first, it.second) }
            if (ts.isNotEmpty()) { val r = ts.sumOf { rich[idx(it.first, it.second)] } / ts.size
                sb.append(if (t.isFarm) " · плодородие $r%" else " · запасы $r%") }
        }
        return sb.toString()
    }
    /** Average fertility/richness under a building, as a multiplier. */
    fun richOf(b: Building): Double { val ts = b.tiles(); return ts.sumOf { rich[idx(it.first, it.second)] } / (100.0 * ts.size) }
    val net = IntArray(N * N)
    val bld = IntArray(N * N) { -1 }
    val house = IntArray(N * N) { -1 }
    val cities = mutableListOf<City>()
    val buildings = mutableListOf<Building>()
    val bById = HashMap<Int, Building>()
    val vehicles = mutableListOf<Vehicle>()
    val companies = mutableListOf<Company>()
    var money = 150_000L
    var loan = 0L
    var day = 0
    var timeAcc = 0.0
    var nextId = 1
    var netVersion = 0
    var paused = false
    var won = false
    var gameOver = false
    var redFlags = 0
    val fin = LongArray(5)
    val finLast = LongArray(5)
    val messages = ArrayList<Pair<String, Long>>()
    val histMoney = ArrayList<Long>()
    val histValue = ArrayList<Long>()
    val histProfit = ArrayList<Long>()
    val histSales = ArrayList<Long>()

    var startYear = 1900
    var scenario = 0
    var gameOverReason = ""
    val researched = mutableSetOf<String>()
    val field = IntArray(N * N) { -1 }

    fun claimFields(b: Building) {
        if (!b.type.isFarm) return
        val cand = ArrayList<Pair<Int, Int>>()
        for (y in b.y - 2 until b.y + b.size + 2) for (x in b.x - 2 until b.x + b.size + 2) {
            if (!inMap(x, y) || b.dist(x, y) == 0) continue
            if (y >= b.y && x >= b.x) continue // south & east sides stay free for road access
            val i = idx(x, y)
            if (field[i] != -1 || bld[i] != -1 || house[i] != -1 || net[i] != 0 || terrain[i] != T_GRASS) continue
            cand.add(i to b.dist(x, y))
        }
        cand.sortBy { it.second }
        b.fields = 0
        for ((i, _) in cand.take(8)) { field[i] = b.id; b.fields++ }
    }
    fun releaseFields(b: Building) { for (i in field.indices) if (field[i] == b.id) field[i] = -1 }

    /** Seasonal and field-based yield multiplier for farms. */
    fun farmFactor(b: Building): Double {
        val t = b.type
        if (!t.isFarm) return 1.0
        val m = (day % 360) / 30
        val f = 0.3 + 0.7 * b.fields / 8.0
        val season = when {
            t == BType.ORCHARD -> if (m == 8 || m == 9) 1.0 else 0.0           // harvest in September–October
            t.isCrop -> when (m) { in 6..9 -> 1.6; 10, 11, 0, 1, 2 -> 0.4; else -> 1.0 } // summer harvest, poor winter
            else -> 1.0                                                          // animals: all year
        }
        return f * season
    }
    var tutStep = -1
    var difficulty = 1
    val loanRate get() = intArrayOf(4, 6, 8)[difficulty]
    val aiGraceMonths get() = intArrayOf(24, 10, 2)[difficulty]
    class Floater(val x: Float, val y: Float, val text: String, val t0: Long)
    val floaters = ArrayList<Floater>()
    val eraMult = DoubleArray(Good.entries.size) { 1.0 }
    val undo = ArrayList<UndoAct>()
    private var batch: ArrayList<Triple<Int, Int, Int>>? = null

    fun pushUndo(desc: String, f: () -> Unit) { undo.add(UndoAct(desc, f)); if (undo.size > 15) undo.removeAt(0) }
    fun undoLast(): String? {
        val u = undo.removeLastOrNull() ?: return null
        u.revert(); return u.desc
    }
    fun beginBatch() { batch = ArrayList() }
    fun endBatch(desc: String) {
        val b = batch ?: return
        batch = null
        if (b.isEmpty()) return
        pushUndo(desc) {
            for ((i, bit, cost) in b) if (net[i] and bit != 0 && bld[i] == -1) { net[i] = net[i] and bit.inv(); earn(cost.toLong(), F_BUILD) }
            netVersion++
        }
    }

    // --- availability & research
    fun goodAvail(g: Good) = g.year <= year() || g.name in researched
    fun vAvail(v: VType) = v.year <= year() || v.name in researched
    fun typeAvail(t: BType) = t.year <= year() || (t.output != null && t.output.name in researched) || (t == BType.AIRPORT && "PLANE" in researched)
    fun researchCost(year: Int, base: Int) = 40_000L + (year - year()) * 20_000L + base * 50L
    fun research(name: String, cost: Long): String? {
        if (money < cost) return "Недостаточно денег"
        spend(cost, F_BUILD); researched.add(name); updateEra(); return null
    }

    fun updateEra() {
        val replaced = mapOf(Good.BICYCLE to Good.CAR, Good.RADIO to Good.TV, Good.DISHES to Good.PLASTIC)
        for (g in Good.entries) {
            var f = 1.0
            val rep = replaced[g]
            if (rep != null && goodAvail(rep)) f *= if (rep == Good.PLASTIC) 0.7 else 0.4
            if (g.base >= 250) f *= min(1.0, 0.35 + max(0, year() - g.year) * 0.05) // new hi-tech catches on slowly
            f *= 1.0 + max(0, year() - 1900) * 0.004 // growing prosperity
            eraMult[g.ordinal] = f
        }
        // seasons: winter clothes, Christmas toys, summer bicycles, autumn fruit
        val m = (day % 360) / 30
        fun season(g: Good) = when (g) {
            Good.CLOTHES -> if (m >= 9 || m <= 1) 1.4 else if (m in 4..7) 0.75 else 1.0
            Good.TOYS -> if (m == 11) 2.2 else 0.9
            Good.BICYCLE -> if (m in 3..7) 1.4 else if (m >= 10 || m <= 1) 0.5 else 1.0
            Good.FRUIT -> if (m in 8..10) 1.5 else 0.8
            else -> 1.0
        }
        for (g in Good.entries) eraMult[g.ordinal] *= season(g)
        for (c in cities) c.era = eraMult
    }

    // --- auto road: cheapest road between two buildings (existing roads are almost free)
    fun planRoad(a: Building, b: Building): Pair<List<Int>, Long>? {
        val dist = LongArray(N * N) { Long.MAX_VALUE }
        val prev = IntArray(N * N) { -1 }
        val pq = java.util.PriorityQueue<Pair<Long, Int>>(compareBy { it.first })
        fun stepCost(i: Int): Long? {
            if (net[i] and ROAD != 0) return 1
            if (bld[i] != -1 || house[i] != -1) return null
            var c = ROAD_COST.toLong()
            if (field[i] != -1) c *= 4 // avoid ruining fields unless there is no other way
            if (deposit[i] != D_NONE) c *= 6 // keep deposits free
            if (terrain[i] == T_WATER) c *= 6
            if (terrain[i] == T_FOREST) c += FOREST_CLEAR
            return c
        }
        for ((x, y) in a.perimeter()) { val i = idx(x, y); val c = stepCost(i) ?: continue; dist[i] = c; pq.add(c to i) }
        val targets = b.perimeter().map { idx(it.first, it.second) }.toHashSet()
        while (pq.isNotEmpty()) {
            val (d, cur) = pq.poll()!!
            if (d > dist[cur]) continue
            if (cur in targets) {
                val tiles = ArrayList<Int>(); var k = cur
                while (k != -1) { if (net[k] and ROAD == 0) tiles.add(k); k = prev[k] }
                return tiles to tiles.sumOf { stepCost(it)!! }
            }
            for (n in neighbors4(cur % N, cur / N)) {
                val c = stepCost(n) ?: continue
                if (d + c < dist[n]) { dist[n] = d + c; prev[n] = cur; pq.add(d + c to n) }
            }
        }
        return null
    }

    fun buildRoadTiles(tiles: List<Int>): String? {
        beginBatch()
        var err: String? = null
        for (i in tiles) { err = buildNet(i % N, i / N, ROAD); if (err != null) break }
        endBatch("автодорога")
        return err
    }

    fun buyout(k: Int): String? {
        val co = companies[k]
        val price = buyoutPrice(k)
        if (money < price) return "Нужно ${fmt(price)} \$"
        spend(price, F_BUILD)
        for (b in buildings) if (b.owner == k + 1) b.owner = 0
        co.acquired = true; co.money = 0; co.goods.clear()
        netVersion++
        return null
    }
    fun buyoutPrice(k: Int) = max(100_000L, aiValue(k) * 3 / 2)
    fun year() = startYear + day / 360
    fun dateStr() = "${day % 30 + 1} ${MONTHS[(day % 360) / 30]} ${year()}"
    fun idx(x: Int, y: Int) = y * N + x
    fun inMap(x: Int, y: Int) = x in 0 until N && y in 0 until N
    val maxLoan get() = 100_000L + max(0L, companyValue() / 2)

    fun notify(s: String) {
        messages.add(s to System.currentTimeMillis())
        if (messages.size > 6) messages.removeAt(0)
    }

    fun spend(v: Long, cat: Int) { money -= v; fin[cat] -= v }
    fun fundsOf(owner: Int) = if (owner == 0) money else companies[owner - 1].money
    fun pay(owner: Int, v: Long, cat: Int) { if (owner == 0) spend(v, cat) else companies[owner - 1].money -= v }
    fun refund(owner: Int, v: Long, cat: Int) { if (owner == 0) earn(v, cat) else companies[owner - 1].money += v }
    fun earn(v: Long, cat: Int) { money += v; fin[cat] += v }

    fun neighbors4(x: Int, y: Int): IntArray {
        val r = ArrayList<Int>(4)
        if (x > 0) r.add(idx(x - 1, y)); if (x < N - 1) r.add(idx(x + 1, y))
        if (y > 0) r.add(idx(x, y - 1)); if (y < N - 1) r.add(idx(x, y + 1))
        return r.toIntArray()
    }

    // ---------------- Generation ----------------
    fun generate(numCities: Int = 6, numAI: Int = 3) {
        fun blob(cx: Int, cy: Int, r: Int, f: (Int) -> Unit) {
            for (y in cy - r..cy + r) for (x in cx - r..cx + r) {
                if (!inMap(x, y)) continue
                val d = (x - cx) * (x - cx) + (y - cy) * (y - cy)
                if (d <= r * r + rnd.nextInt(r + 1) - r / 2) f(idx(x, y))
            }
        }
        val sc = N * N / 3136.0
        repeat((5 * sc).toInt()) { blob(rnd.nextInt(N), rnd.nextInt(N), 2 + rnd.nextInt(4)) { terrain[it] = T_WATER } }
        // river from top edge to bottom edge
        var rx = N / 4 + rnd.nextInt(N / 2)
        for (ry in 0 until N) {
            terrain[idx(rx, ry)] = T_WATER
            if (rx + 1 < N) terrain[idx(rx + 1, ry)] = T_WATER
            if (rnd.nextInt(3) == 0) rx = (rx + rnd.nextInt(3) - 1).coerceIn(2, N - 3)
        }
        repeat((16 * sc).toInt()) { blob(rnd.nextInt(N), rnd.nextInt(N), 1 + rnd.nextInt(3)) { if (terrain[it] == T_GRASS) terrain[it] = T_FOREST } }
        // deposits are rare: a few compact fields per resource, each with its own richness
        for (d in 1..4) repeat(max(2, (2.2 * sc).toInt())) {
            val x = rnd.nextInt(N); val y = rnd.nextInt(N)
            val q = 70 + rnd.nextInt(90)
            blob(x, y, 1 + rnd.nextInt(2)) { if (terrain[it] == T_GRASS && rnd.nextInt(4) > 0) { deposit[it] = d; rich[it] = q } }
        }
        repeat((30 * sc).toInt()) {
            val v = (if (rnd.nextBoolean()) 1 else -1) * (15 + rnd.nextInt(30))
            blob(rnd.nextInt(N), rnd.nextInt(N), 3 + rnd.nextInt(5)) { rich[it] = (rich[it] + v).coerceIn(50, 160) }
        }
        val names = mutableListOf("Новоград", "Заречье", "Сталинск", "Береговой", "Каменск", "Светлогорск", "Озёрск", "Дубров").shuffled(rnd)
        var tries = 0
        val names2 = names + listOf("Гранитный", "Солнечный", "Ветрогорск", "Приречье")
        val minDist = 25
        while (cities.size < numCities && tries < 6000) {
            tries++
            val x = 4 + rnd.nextInt(N - 8); val y = 4 + rnd.nextInt(N - 8)
            if (cities.any { max(abs(it.cx - x), abs(it.cy - y)) < minDist }) continue
            var water = false
            for (yy in y - 3..y + 3) for (xx in x - 3..x + 3) if (terrain[idx(xx, yy)] == T_WATER) water = true
            if (water) continue
            for (yy in y - 4..y + 4) for (xx in x - 4..x + 4) if (inMap(xx, yy)) {
                val i = idx(xx, yy)
                if (terrain[i] == T_FOREST) terrain[i] = T_GRASS
                deposit[i] = D_NONE
            }
            val c = City(names2[cities.size], x, y, 2500 + rnd.nextInt(7000))
            cities.add(c)
            for (k in -3..3) { net[idx(x + k, y)] = net[idx(x + k, y)] or ROAD; net[idx(x, y + k)] = net[idx(x, y + k)] or ROAD }
        }
        // intercity roads
        val connected = mutableListOf(0)
        while (connected.size < cities.size) {
            var best = -1; var bestFrom = -1; var bd = Int.MAX_VALUE
            for (i in cities.indices) if (i !in connected) for (j in connected) {
                val d = abs(cities[i].cx - cities[j].cx) + abs(cities[i].cy - cities[j].cy)
                if (d < bd) { bd = d; best = i; bestFrom = j }
            }
            buildRoadBetween(cities[bestFrom], cities[best])
            connected.add(best)
        }
        for (i in deposit.indices) if (net[i] != 0) deposit[i] = D_NONE
        updateEra()
        for (i in cities.indices) growHouses(i)
        for (g in Good.entries) if (g.consumer) for (c in cities) c.priceMult[g.ordinal] = 1.0 + rnd.nextDouble() * 0.3
        val aiDefs = listOf("Ростех-Торг" to 0xFFE53935u, "Ласточка и Ко" to 0xFF8E24AAu, "Север-Индастри" to 0xFFFF6F00u, "Южный Трест" to 0xFF00897Bu, "Монолит" to 0xFF3949ABu)
        for (k in 0 until numAI.coerceAtMost(aiDefs.size)) {
            val co = Company(aiDefs[k].first, c(aiDefs[k].second.toLong()))
            co.base = rnd.nextInt(cities.size)
            companies.add(co)
        }
        notify("Добро пожаловать! Постройте производственную цепочку и продавайте товары в городах.")
    }

    private fun buildRoadBetween(a: City, b: City) {
        if (!roadBfs(a, b, false)) roadBfs(a, b, true)
    }

    private fun roadBfs(a: City, b: City, bridges: Boolean): Boolean {
        val prev = IntArray(N * N) { -2 }
        val s = idx(a.cx, a.cy); val t = idx(b.cx, b.cy)
        val q = ArrayDeque<Int>(); q.add(s); prev[s] = -1
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            if (cur == t) break
            val nb = neighbors4(cur % N, cur / N).toMutableList().shuffled(rnd).sortedBy { if (net[it] and ROAD != 0) 0 else 1 }
            for (n in nb) if (prev[n] == -2 && (bridges || terrain[n] != T_WATER)) { prev[n] = cur; q.add(n) }
        }
        if (prev[t] == -2) return false
        var cur = t
        while (cur != -1) {
            net[cur] = net[cur] or ROAD
            if (terrain[cur] == T_FOREST) terrain[cur] = T_GRASS
            cur = prev[cur]
        }
        return true
    }

    /** City radius in tiles: grows with population. */
    fun cityR(c: City) = (2 + Math.sqrt(c.pop.toDouble()).toInt() / 24).coerceAtMost(14)

    /** IG2-style city: a street grid every 4 tiles with dense blocks of buildings between the streets. */
    fun growHouses(ci: Int) {
        val c = cities[ci]
        val R = cityR(c)
        // streets
        for (y in c.cy - R..c.cy + R) for (x in c.cx - R..c.cx + R) {
            if (!inMap(x, y)) continue
            if ((x - c.cx) % 4 != 0 && (y - c.cy) % 4 != 0) continue
            val i = idx(x, y)
            if (net[i] != 0 || house[i] != -1 || bld[i] != -1 || field[i] != -1 || terrain[i] == T_WATER) continue
            if (cityOwner(x, y) != ci) continue
            net[i] = ROAD; deposit[i] = D_NONE; if (terrain[i] == T_FOREST) terrain[i] = T_GRASS
            netVersion++
        }
        val target = c.pop / 110 + 6
        var have = 0
        for (y in c.cy - R..c.cy + R) for (x in c.cx - R..c.cx + R) if (inMap(x, y) && house[idx(x, y)] == ci) have++
        if (have >= target) return
        val cand = ArrayList<Pair<Int, Int>>()
        for (y in c.cy - R..c.cy + R) for (x in c.cx - R..c.cx + R) {
            if (!inMap(x, y)) continue
            val i = idx(x, y)
            if (house[i] != -1 || net[i] != 0 || bld[i] != -1 || field[i] != -1 || terrain[i] == T_WATER || lotUntil[i] > day) continue
            if (cityOwner(x, y) != ci) continue
            val d = max(abs(x - c.cx), abs(y - c.cy))
            val road = neighbors4(x, y).any { net[it] and ROAD != 0 }
            cand.add(i to d * 3 - (if (road) 2 else 0))
        }
        cand.sortBy { it.second }
        for ((i, _) in cand) { if (have >= target) break; house[i] = ci; terrain[i] = T_GRASS; deposit[i] = D_NONE; have++ }
        c.homesStamp = -1
    }

    fun coreR(c: City) = (1 + c.pop / 7000).coerceAtMost(cityR(c) - 1)

    fun refreshHomes(ci: Int) {
        val c = cities[ci]
        val R = cityR(c) + 1
        val hs = ArrayList<Int>()
        for (y in c.cy - R..c.cy + R) for (x in c.cx - R..c.cx + R) if (inMap(x, y) && house[idx(x, y)] == ci) hs.add(idx(x, y))
        c.homes = hs.toIntArray()
        val core = coreR(c)
        c.rich = BooleanArray(hs.size) { k -> max(abs(hs[k] % N - c.cx), abs(hs[k] / N - c.cy)) <= core }
        c.homesStamp = day / 30
    }

    /** Houses of the city within reach of a shop. */
    fun catchment(b: Building): Int {
        val c = cities.getOrNull(b.city) ?: return 0
        if (c.homesStamp != day / 30) refreshHomes(b.city)
        return c.homes.count { max(abs(it % N - b.x), abs(it / N - b.y)) <= SHOP_R }
    }

    /** Monthly demand for a good from the houses within a shop's reach (at market price). */
    fun zoneDemand(b: Building, g: Good): Double {
        val c = cities.getOrNull(b.city) ?: return 0.0
        if (c.homesStamp != day / 30) refreshHomes(b.city)
        if (c.homes.isEmpty()) return 0.0
        var sum = 0.0
        for (k in c.homes.indices) if (max(abs(c.homes[k] % N - b.x), abs(c.homes[k] / N - b.y)) <= SHOP_R) sum += districtMult(g, c.rich[k])
        return c.monthlyDemand(g) * sum / c.homes.size
    }

    /** Which city a tile belongs to (nearest centre within its radius). */
    fun cityOwner(x: Int, y: Int): Int {
        var best = -1; var bd = 999
        for ((i, c) in cities.withIndex()) {
            val d = max(abs(c.cx - x), abs(c.cy - y))
            if (d <= cityR(c) && d < bd) { bd = d; best = i }
        }
        return best
    }

    fun cityNear(x: Int, y: Int): Int {
        var best = -1; var bd = 99
        for ((i, c) in cities.withIndex()) {
            val d = max(abs(c.cx - x), abs(c.cy - y))
            if (d <= cityR(c) + 1 && d < bd) { bd = d; best = i }
        }
        return best
    }

    // ---------------- Construction ----------------
    fun canPlace(t: BType, x: Int, y: Int): String? {
        val sz = t.size
        val probe = Building(0, t, x, y, 0)
        for ((tx, ty) in probe.tiles()) {
            if (!inMap(tx, ty)) return "За пределами карты"
            val i = idx(tx, ty)
            if (bld[i] != -1 || (house[i] != -1 && t.kind != Kind.SHOP)) return "Место занято (здание ${sz}×${sz})"
            if (net[i] != 0) return "Здесь дорога или рельсы"
            if (terrain[i] == T_WATER) return "Нельзя строить на воде"
            if (terrain[i] == T_FOREST) return if (t.need == Need.FOREST_ADJ) "Ставьте рядом с лесом, а не в лесу" else "Сначала вырубите лес (снос)"
        }
        fun anyDep(d: Int) = probe.tiles().any { deposit[idx(it.first, it.second)] == d }
        when (t.need) {
            Need.FOREST_ADJ -> if (probe.perimeter().none { terrain[idx(it.first, it.second)] == T_FOREST }) return "Нужен лес рядом"
            Need.ORE -> if (!anyDep(D_ORE)) return "Нужно месторождение руды"
            Need.COAL -> if (!anyDep(D_COAL)) return "Нужно месторождение угля"
            Need.SAND -> if (!anyDep(D_SAND)) return "Нужно месторождение песка"
            Need.OIL -> if (!anyDep(D_OIL)) return "Нужно месторождение нефти"
            Need.NEAR_CITY -> {
                if (cityNear(x, y) < 0) return "Магазин нужно ставить в городе"
                if (probe.perimeter().none { net[idx(it.first, it.second)] and ROAD != 0 }) return "Магазин должен выходить на улицу"
            }
            Need.WATER_ADJ -> if (probe.perimeter().none { terrain[idx(it.first, it.second)] == T_WATER }) return "Порт должен стоять у воды"
            Need.RAIL_ADJ -> if (probe.perimeter().none { net[idx(it.first, it.second)] and RAIL != 0 }) return "Станция должна примыкать к рельсам"
            Need.GRASS -> {}
        }
        if (t.isFarm) {
            for (c in cities) if (max(abs(c.cx - x), abs(c.cy - y)) <= zoneR(c)) return "Слишком близко к городу: запах фермы мешает жителям"
        }
        if (t.kind == Kind.FACTORY || (t.kind == Kind.RAW && !t.isFarm)) for (c in cities) {
            val d = max(abs(c.cx - x), abs(c.cy - y)) - (t.size - 1)
            if (d <= zoneR(c) + 1) return "Слишком близко к г. ${c.name}: промзона от ${zoneR(c) + 2} клеток"
        }
        for ((tx, ty) in probe.tiles()) if (field[idx(tx, ty)] != -1) return "Здесь поля фермы"
        if (t.kind != Kind.SHOP && t.kind != Kind.RAW && cityNear(x, y) >= 0) {
            val c = cities[cityNear(x, y)]
            if (max(abs(c.cx - x), abs(c.cy - y)) <= 3) return "Заводы нельзя ставить в центре города"
        }
        return null
    }

    fun place(t: BType, x: Int, y: Int, owner: Int = 0): Building {
        val b = Building(nextId++, t, x, y, owner)
        if (t.kind == Kind.SHOP) b.city = cityNear(x, y)
        buildings.add(b); bById[b.id] = b
        for ((tx, ty) in b.tiles()) { bld[idx(tx, ty)] = b.id; house[idx(tx, ty)] = -1 }
        if (t.isHub) netVersion++
        claimFields(b)
        if (owner == 0) {
            val paid = costAt(t, x, y); spend(paid, F_BUILD)
            pushUndo("${t.title}") {
                if (b in buildings) {
                    for (v in vehicles.filter { it.involves(b) }) { vehicles.remove(v); earn(v.type.cost.toLong(), F_TRANSPORT) }
                    releaseFields(b)
                    buildings.remove(b); bById.remove(b.id)
                    for ((tx, ty) in b.tiles()) bld[idx(tx, ty)] = -1
                    earn(paid, F_BUILD); netVersion++
                }
            }
        }
        return b
    }

    fun demolishBuilding(b: Building) {
        val vs = vehicles.filter { it.involves(b) }
        for (v in vs) sellVehicle(v)
        buildings.remove(b); bById.remove(b.id)
        for ((tx, ty) in b.tiles()) bld[idx(tx, ty)] = -1
        releaseFields(b)
        if (b.owner == 0) earn(costAt(b.type, b.x, b.y) / 4, F_BUILD)
        if (b.type.isHub) netVersion++
    }

    fun upgrade(b: Building): String? {
        if (b.size < 2) return "Это здание нельзя улучшить"
        if (b.level >= MAX_LEVEL) return "Максимальный уровень"
        val cost = b.type.upgradeCost(b.level).toLong()
        if (money < cost) return "Недостаточно денег"
        spend(cost, F_BUILD); b.level++
        return null
    }

    fun sellVehicle(v: Vehicle) {
        vehicles.remove(v)
        refund(v.owner, v.type.cost * 3L / 10, F_TRANSPORT)
    }

    /** returns error message or null */
    fun buildNet(x: Int, y: Int, bit: Int): String? {
        if (!inMap(x, y)) return "За пределами карты"
        val i = idx(x, y)
        if (net[i] and bit != 0) return null
        if (bld[i] != -1 || house[i] != -1) return "Клетка занята"
        var cost = if (bit == ROAD) ROAD_COST else RAIL_COST
        if (terrain[i] == T_WATER) cost *= 6
        if (terrain[i] == T_FOREST) cost += FOREST_CLEAR
        if (money < cost) return "Недостаточно денег"
        spend(cost.toLong(), F_BUILD)
        batch?.add(Triple(i, bit, cost))
        if (field[i] != -1) { bById[field[i]]?.let { it.fields-- }; field[i] = -1 } // the road takes the field
        if (terrain[i] == T_FOREST) terrain[i] = T_GRASS
        deposit[i] = D_NONE // the road covers the deposit
        net[i] = net[i] or bit
        netVersion++
        return null
    }

    fun bulldoze(x: Int, y: Int): String? {
        if (!inMap(x, y)) return null
        val i = idx(x, y)
        if (house[i] != -1) {
            val c = cities[house[i]]
            if (max(abs(x - c.cx), abs(y - c.cy)) <= 1 && (x - c.cx) == (y - c.cy)) return "Ратушу, церковь и площадь снести нельзя"
            val rich = max(abs(x - c.cx), abs(y - c.cy)) <= coreR(c)
            val cost = (if (rich) 6000L else 2500L) * (if (year() >= 1950) 2 else 1)
            if (money < cost) return "Снос дома стоит ${fmt(cost)} \$ — недостаточно денег"
            spend(cost, F_BUILD)
            house[i] = -1; c.pop = max(500, c.pop - 110); c.homesStamp = -1
            lotUntil[i] = day + 180 // the city will not rebuild this lot for half a year
            return null
        }
        if (net[i] != 0) {
            if (net[i] and RAIL != 0) net[i] = net[i] and RAIL.inv() else net[i] = 0
            netVersion++
            spend(5, F_BUILD)
            return null
        }
        if (terrain[i] == T_FOREST) {
            if (money < FOREST_CLEAR) return "Недостаточно денег"
            spend(FOREST_CLEAR.toLong(), F_BUILD); terrain[i] = T_GRASS; return null
        }
        return "Здесь нечего сносить"
    }

    private fun passable(i: Int, bit: Int) = if (bit == WATER) terrain[i] == T_WATER else net[i] and bit != 0

    fun findPath(a: Building, b: Building, bit: Int): IntArray? {
        if (bit == AIR) {
            val s = endpoints(a, AIR).firstOrNull() ?: return null
            val t = endpoints(b, AIR).firstOrNull() ?: return null
            if (s == t) return null
            val sx = s % N; val sy = s / N; val tx = t % N; val ty = t / N
            val steps = max(abs(tx - sx), abs(ty - sy))
            return IntArray(steps + 1) { k -> idx(sx + (tx - sx) * k / steps, sy + (ty - sy) * k / steps) }
        }
        val prev = IntArray(N * N) { -2 }
        val q = ArrayDeque<Int>()
        for (n in endpoints(a, bit)) if (prev[n] == -2) { prev[n] = -1; q.add(n) }
        val targets = endpoints(b, bit).toHashSet()
        if (targets.isEmpty() || q.isEmpty()) return null
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            if (cur in targets) {
                val out = ArrayList<Int>()
                var k = cur
                while (k != -1) { out.add(k); k = prev[k] }
                out.reverse()
                return out.toIntArray()
            }
            for (n in neighbors4(cur % N, cur / N)) if (prev[n] == -2 && passable(n, bit)) { prev[n] = cur; q.add(n) }
        }
        return null
    }

    /** Network tiles where vehicles of given network serve the building. Trains need a station within 2 tiles. */
    fun endpoints(b: Building, bit: Int): List<Int> {
        val hubKind = when (bit) { RAIL -> Kind.STATION; WATER -> Kind.PORT; AIR -> Kind.AIRPORT; else -> null }
        if (hubKind == null) return b.perimeter().map { idx(it.first, it.second) }.filter { net[it] and ROAD != 0 }
        if (b.type.kind == hubKind) return when (bit) {
            AIR -> listOf(idx(b.x, b.y))
            else -> b.perimeter().map { idx(it.first, it.second) }.filter { passable(it, bit) }
        }
        return hubsFor(b, hubKind).flatMap { endpoints(it, bit) }
    }

    fun hubsFor(b: Building, k: Kind) = buildings.filter { it.type.kind == k && it.owner == b.owner && it !== b && b.dist(it.x, it.y) <= it.type.hubRadius }
    fun stationsFor(b: Building) = hubsFor(b, Kind.STATION)

    fun accepts(b: Building, g: Good): Boolean = when (b.type.kind) {
        Kind.SHOP -> g in b.type.sells
        Kind.FACTORY -> b.type.inputs.any { it.g == g }
        Kind.WAREHOUSE -> true
        else -> false
    }

    fun shopTypeFor(g: Good): BType = BType.entries.firstOrNull { it != BType.SHOP && it.kind == Kind.SHOP && g in it.sells && typeAvail(it) } ?: BType.SHOP

    /** Goods a building can hand over to a vehicle. */
    fun loadable(b: Building): List<Good> = when {
        b.type.kind == Kind.WAREHOUSE -> Good.entries.filter { goodAvail(it) }.sortedByDescending { b.stock[it.ordinal] }
        b.type.output != null -> listOf(b.type.output)
        else -> emptyList()
    }

    fun backOptions(from: Building, to: Building): List<Good> = Good.entries.filter { g ->
        goodAvail(g) && accepts(from, g) && (to.type.output == g || to.type.kind == Kind.WAREHOUSE)
    }

    fun netError(net: Int, a: Building, b: Building) = when (net) {
        ROAD -> "Нет дороги: ${a.type.title} → ${b.type.title} (дорога должна примыкать к обоим)"
        RAIL -> "Нет рельсового пути ${a.type.title} → ${b.type.title}: нужны 🚉 станции (радиус 2), соединённые рельсами"
        WATER -> "Нет водного пути ${a.type.title} → ${b.type.title}: нужны ⚓ порты (радиус 3) на одном водоёме"
        else -> "Нужны разные 🛫 аэропорты рядом с «${a.type.title}» и «${b.type.title}» (радиус 3)"
    }

    fun addVehicle(vt: VType, from: Building, to: Building, good: Good? = null, back: Good? = null): String? {
        val g = good ?: from.type.output ?: return "Здание ничего не производит"
        if (!accepts(to, g)) return "${to.type.title} не принимает ${g.title}"
        return addRoute(vt, listOf(Stop(from, g), Stop(to, back)))
    }

    /** Creates a vehicle running the cyclic list of stops. Paid by the owner of the first stop. */
    fun addRoute(vt: VType, stops: List<Stop>): String? {
        if (stops.size < 2) return "Нужно минимум 2 остановки"
        for (k in stops.indices) {
            val a = stops[k].b; val b = stops[(k + 1) % stops.size].b
            if (a === b) return "Две одинаковые остановки подряд"
            if (findPath(a, b, vt.net) == null) return netError(vt.net, a, b)
        }
        val owner = stops[0].b.owner
        if (fundsOf(owner) < vt.cost) return "Недостаточно денег"
        pay(owner, vt.cost.toLong(), F_TRANSPORT)
        val v = Vehicle(nextId++, vt, stops)
        vehicles.add(v)
        if (owner == 0) pushUndo("покупка ${vt.title}") { if (vehicles.remove(v)) earn(vt.cost.toLong(), F_TRANSPORT) }
        return null
    }

    fun available(y: Int) = y <= year()

    // ---------------- Simulation ----------------
    fun update(dtDays: Double) {
        if (paused || gameOver || dtDays <= 0) return
        for (v in vehicles) moveVehicle(v, dtDays)
        timeAcc += dtDays
        while (timeAcc >= 1.0) { timeAcc -= 1.0; dayTick() }
    }

    private fun moveVehicle(v: Vehicle, dt: Double) {
        val n = v.stops.size
        if (v.moving) {
            if (v.pathVer != netVersion) {
                val prev = v.stops[(v.cur - 1 + n) % n].b
                val np = findPath(prev, v.stops[v.cur].b, v.type.net)
                v.pathVer = netVersion
                if (np == null) { v.stuck = true; return }
                val frac = if (v.path.size > 1) v.p / (v.path.size - 1) else 0.0
                v.path = np; v.stuck = false; v.p = frac * (np.size - 1)
            }
            if (v.stuck) return
            v.p += v.type.speed * dt
            val last = (v.path.size - 1).toDouble()
            if (v.p >= last) { v.p = last; v.moving = false; v.wait = 0.0 }
            return
        }
        if (v.stuck && v.pathVer == netVersion) return
        v.wait += dt
        if (v.wait < 1.0) return
        val s = v.stops[v.cur]; val b = s.b
        // unload everything this stop accepts
        var pending = false
        for (g in Good.entries) {
            val h = v.hold[g.ordinal]
            if (h == 0 || g == s.load || !accepts(b, g)) continue
            // at an exchange stop the building takes up to one vehicle load over its norm, so swaps never deadlock
            val cap = b.capFor(g) + if (s.load != null) v.type.cap else 0
            val put = max(0, min(h, cap - b.stock[g.ordinal]))
            b.stock[g.ordinal] += put; v.hold[g.ordinal] -= put; v.delivered += put
            if (v.hold[g.ordinal] > 0) pending = true
        }
        // load
        val ld = s.load
        if (ld != null) {
            // on multi-stop routes every loaded good gets its own share of the capacity, so no good can crowd out another
            val kinds = v.stops.mapNotNull { it.load }.toSet().size
            val share = if (n > 2 && kinds > 1) v.type.cap / kinds - v.hold[ld.ordinal] else v.type.cap
            val take = max(0, minOf(v.type.cap - v.cargo, share, b.stock[ld.ordinal]))
            v.hold[ld.ordinal] += take; b.stock[ld.ordinal] -= take
        }
        val leave = when {
            ld != null -> v.cargo >= v.type.cap || (n > 2 && v.hold[ld.ordinal] >= v.type.cap / max(1, v.stops.mapNotNull { it.load }.toSet().size)) ||
                (v.wait >= 4.0 && v.hold[ld.ordinal] > 0) || (v.wait >= 30.0 && v.cargo > 0) ||
                (n > 2 && v.wait >= 6.0) // multi-stop routes don't wait forever at one stop
            else -> !pending || v.wait >= 4.0
        }
        if (!leave) return
        val next = (v.cur + 1) % n
        val np = findPath(b, v.stops[next].b, v.type.net)
        v.pathVer = netVersion
        if (np == null) { v.stuck = true; return }
        v.stuck = false
        v.path = np; v.p = 0.0; v.cur = next; v.moving = true; v.wait = 0.0
    }

    private fun dayTick() {
        day++
        for (b in buildings) produce(b)
        sellInCities()
        val now = System.currentTimeMillis()
        for (b in buildings) if (b.revToday > 0) {
            if (floaters.size < 40) floaters.add(Floater(b.x + 0.5f, b.y + 0.5f, "+${fmt(b.revToday)} \$", now))
            b.revToday = 0
        }
        if (day % 30 == 0) monthEnd()
        if (day % 360 == 0) yearEnd()
    }

    private fun produce(b: Building) {
        val t = b.type
        val out = t.output ?: return
        val lv = b.level
        val st = b.stock
        val cap = b.capFor(out)
        val qty = if (t.kind == Kind.RAW) {
            b.farmAcc += t.outQty * lv * farmFactor(b) * richOf(b)
            val q = b.farmAcc.toInt(); b.farmAcc -= q; q
        } else t.outQty * lv
        if (t.kind == Kind.RAW && qty == 0) { b.idleReason = if (farmFactor(b) == 0.0) "не сезон" else ""; return }
        if (st[out.ordinal] + qty > cap) {
            b.idleReason = "склад продукции полон"
            if (t == BType.ORCHARD) st[out.ordinal] = cap // the rest of the harvest rots
            return
        }
        b.lacking = null
        for (inp in t.inputs) if (st[inp.g.ordinal] < inp.n * lv) { b.idleReason = "не хватает: ${inp.g.title}"; b.lacking = inp.g; return }
        b.idleReason = ""
        b.progress++
        if (b.progress >= t.cycle) {
            b.progress = 0
            for (inp in t.inputs) st[inp.g.ordinal] -= inp.n * lv
            st[out.ordinal] += qty
            b.producedMonth += qty
        }
    }

    private fun sellInCities() {
        val shopsByCity = buildings.filter { it.type.kind == Kind.SHOP && it.city >= 0 }.groupBy { it.city }
        for ((ci, c) in cities.withIndex()) {
            val shops = shopsByCity[ci] ?: emptyList()
            for (g in Good.entries) {
                if (!g.consumer || !goodAvail(g)) continue
                val o = g.ordinal
                for (sb in shops) if (sb.stock[o] == 0 && g in sb.type.sells) sb.emptyM[o]++
                fun has(it: Building) = it.stock[o] > 0 && g in it.type.sells
                val sellers = shops.filter { has(it) }
                // price elasticity: the cheapest offer sets how many people buy at all
                val cheapest = sellers.minOfOrNull { it.pm[o] } ?: 1.0
                // districts and shop catchment: each house has its own demand and only reaches nearby shops
                if (c.homesStamp != day / 30) refreshHomes(ci)
                val reach = HashMap<Building, Double>()
                var total = 0.0; var covered = 0.0
                for (k in c.homes.indices) {
                    val h = c.homes[k]; val hx = h % N; val hy = h / N
                    val dm = districtMult(g, c.rich[k]); total += dm
                    var any = false
                    for (sb in sellers) if (max(abs(hx - sb.x), abs(hy - sb.y)) <= SHOP_R) { reach[sb] = (reach[sb] ?: 0.0) + dm; any = true }
                    if (any) covered += dm
                }
                val share = if (total > 0) (covered + 0.15 * (total - covered)) / total * (total / max(1, c.homes.size)) else 1.0
                val daily = c.monthlyDemand(g) / 30.0 * share * Math.pow(cheapest, -1.6).coerceIn(0.25, 1.9)
                c.acc[o] += daily
                val capAcc = daily * 3 + 1
                var unmet = false
                if (c.acc[o] > capAcc) { c.acc[o] = capAcc; unmet = true }
                var playerStock = 0
                for (s in shops) if (s.owner == 0) playerStock += s.stock[o]
                while (c.acc[o] >= 1.0) {
                    val live = sellers.filter { has(it) }
                    if (live.isEmpty()) break
                    fun wt(b: Building) = (b.type.appeal + 0.6 * b.ad) * Math.pow(b.pm[o], -5.0) * (0.15 + (reach[b] ?: 0.0))
                    val tw = live.sumOf { wt(it) }
                    var pick = rnd.nextDouble() * tw
                    var s = live.last()
                    for (cand in live) { pick -= wt(cand); if (pick <= 0) { s = cand; break } }
                    val price = (c.price(g) * s.pm[o]).toLong()
                    if (s.owner == 0) {
                        s.soldM[o]++; s.stock[o]--; earn(price, F_SALES); s.revMonth += price; s.revToday += price; c.playerSoldMonth[o]++
                    } else {
                        val co = companies[s.owner - 1]; s.soldM[o]++; s.stock[o]--; co.money += price; co.profitMonth += price
                    }
                    c.soldMonth[o]++
                    c.acc[o] -= 1.0
                }
                val m = c.priceMult[o]
                c.priceMult[o] = when {
                    unmet && sellers.isEmpty() -> min(1.8, m + 0.004)
                    playerStock > c.monthlyDemand(g) + 10 -> max(0.5, m - 0.004)
                    sellers.size >= 3 -> max(0.6, m - 0.002)
                    else -> m + (1.0 - m) * 0.01
                }
            }
        }
    }

    /** Competitors react to the player's prices. */
    private fun aiPricing() {
        for (s in buildings) if (s.owner > 0 && s.type.kind == Kind.SHOP) for (g in s.type.sells) {
            val o = g.ordinal
            val rival = buildings.filter { it.owner == 0 && it.city == s.city && g in it.type.sells }.minOfOrNull { it.pm[o] }
            s.pm[o] = if (rival != null) max(0.8, min(s.pm[o], rival - 0.05)) else min(1.15, s.pm[o] + 0.03)
        }
    }

    private fun monthEnd() {
        aiPricing()
        for (b in buildings) if (b.owner == 0) spend(upkeepOf(b), F_UPKEEP)
        for (v in vehicles) pay(v.owner, v.type.upkeep.toLong(), F_TRANSPORT)
        for (b in buildings) if (b.owner == 0 && b.ad > 0) spend(400L * b.ad, F_UPKEEP)
        undo.clear()
        updateEra()
        if (loan > 0) spend(loan * loanRate / 100 / 12, F_INTEREST)
        for (b in buildings) { b.revLast = b.revMonth; b.revMonth = 0; b.soldM.copyInto(b.soldL); b.soldM.fill(0); b.emptyM.copyInto(b.emptyL); b.emptyM.fill(0); b.producedLast = b.producedMonth; b.producedMonth = 0 }
        for ((ci, c) in cities.withIndex()) {
            val avail = Good.entries.filter { it.consumer && goodAvail(it) }
            val supplied = avail.count { c.soldMonth[it.ordinal] > 0 }.toDouble() / avail.size
            val shopKinds = buildings.filter { it.type.kind == Kind.SHOP && it.city == ci }.map { it.type }.toSet().size
            c.pop = (c.pop * (1.0 + 0.0008 + 0.008 * supplied + 0.0008 * shopKinds)).toInt() + rnd.nextInt(20)
            for (i in c.soldMonth.indices) {
                c.soldLast[i] = c.soldMonth[i]; c.soldMonth[i] = 0
                c.playerSoldLast[i] = c.playerSoldMonth[i]; c.playerSoldMonth[i] = 0
            }
            growHouses(ci)
            c.histPop.add(c.pop.toLong()); if (c.histPop.size > HIST) c.histPop.removeAt(0)
        }
        aiMonth()
        for (i in fin.indices) { finLast[i] = fin[i]; fin[i] = 0 }
        fun push(l: ArrayList<Long>, v: Long) { l.add(v); if (l.size > HIST) l.removeAt(0) }
        push(histMoney, money); push(histValue, companyValue())
        push(histProfit, finLast.sum()); push(histSales, finLast[F_SALES])
        if (money < 0) {
            redFlags++
            if (redFlags == 1) notify("⚠ Баланс отрицательный! Возьмите кредит или сократите расходы.")
            if (redFlags >= 6) { gameOver = true; gameOverReason = "Ваша компания разорилась в ${year()} году."; notify("💀 Банкротство!") }
        } else redFlags = 0
        val sc = SCENARIOS[scenario]
        if (!won && sc.check(this)) { won = true; notify("🏆 Победа! ${sc.goal}") }
        if (!won && !gameOver && sc.deadline > 0 && year() >= sc.deadline) {
            gameOver = true; gameOverReason = "Сценарий провален: к ${sc.deadline} году цель не достигнута.\n${sc.goal}"
        }
    }

    fun producerOf(g: Good) = BType.entries.first { it.output == g }

    fun chainFor(g: Good): List<BType> {
        val out = LinkedHashSet<BType>()
        fun add(x: Good) { val t = producerOf(x); if (out.add(t)) t.inputs.forEach { add(it.g) } }
        add(g)
        return out.toList()
    }

    fun findSite(t: BType, nx: Int, ny: Int, maxR: Int = N): Pair<Int, Int>? {
        for (r in 0..maxR) {
            val cand = ArrayList<Pair<Int, Int>>()
            for (y in ny - r..ny + r) for (x in nx - r..nx + r)
                if (max(abs(x - nx), abs(y - ny)) == r && inMap(x, y) && canPlace(t, x, y) == null) cand.add(x to y)
            if (cand.isNotEmpty()) return cand.random(rnd)
        }
        return null
    }

    private fun aiBuild(k: Int, co: Company, t: BType, near: City): Boolean {
        if (co.money < t.cost + 15_000) return false
        val site = findSite(t, near.cx, near.cy, if (t.kind == Kind.SHOP) 6 else N) ?: return false
        val cost = costAt(t, site.first, site.second)
        if (co.money < cost + 15_000) return false
        place(t, site.first, site.second, k + 1); co.money -= cost
        return true
    }

    private fun bestRoadVehicle() = VType.entries.filter { it.net == ROAD && it.year <= year() }.maxBy { it.year }

    /** AI: connect producers to consumers with roads and buy trucks. */
    private fun aiLogistics(k: Int, co: Company): Int {
        val own = buildings.filter { it.owner == k + 1 }
        val vt = bestRoadVehicle()
        var actions = 0
        for (dst in own) {
            val needs = when (dst.type.kind) {
                Kind.FACTORY -> dst.type.inputs.map { it.g }
                Kind.SHOP -> co.goods.filter { it in dst.type.sells }
                else -> emptyList()
            }
            for (g in needs) {
                val src = own.filter { it.type.output == g }.minByOrNull { abs(it.x - dst.x) + abs(it.y - dst.y) } ?: continue
                val existing = vehicles.count { it.owner == k + 1 && it.stops.size == 2 && it.to === dst && it.stops[0].b === src }
                val busy = src.stock[g.ordinal] > 30
                if (existing > 0 && !(busy && existing < 4)) continue
                if (findPath(src, dst, ROAD) == null) {
                    val plan = planRoad(src, dst) ?: continue
                    if (co.money < plan.second + vt.cost + 10_000) continue
                    for (i in plan.first) {
                        if (bld[i] != -1 || house[i] != -1) continue
                        if (field[i] != -1) { bById[field[i]]?.let { it.fields-- }; field[i] = -1 }
                        var cost = ROAD_COST.toLong(); if (terrain[i] == T_WATER) cost *= 6; if (terrain[i] == T_FOREST) cost += FOREST_CLEAR
                        co.money -= cost
                        if (terrain[i] == T_FOREST) terrain[i] = T_GRASS
                        net[i] = net[i] or ROAD
                    }
                    netVersion++
                }
                if (co.money < vt.cost + 10_000) return actions
                if (addRoute(vt, listOf(Stop(src, g), Stop(dst, null))) == null) actions++
                if (actions >= 4) return actions
            }
        }
        return actions
    }

    private fun aiMonth() {
        for ((k, co) in companies.withIndex()) {
            if (co.acquired) continue
            if (day / 30 < aiGraceMonths) continue
            val own = buildings.filter { it.owner == k + 1 }
            val upkeep = own.sumOf { upkeepOf(it) }
            co.money -= upkeep
            co.profitLast = co.profitMonth - upkeep; co.profitMonth = 0
            if (co.money < 0 && own.size > 2 && rnd.nextDouble() < 0.3) {
                val b = own.filter { it.type.kind == Kind.SHOP }.randomOrNull(rnd)
                if (b != null) { demolishBuilding(b); co.money += b.type.cost / 4 }
            }
            if (aiLogistics(k, co) > 0) continue
            val home = cities[co.base.coerceIn(0, cities.size - 1)]
            val tgt = co.target
            if (tgt == null || (tgt in co.goods && co.money > 150_000 && rnd.nextDouble() < 0.12)) {
                val opts = Good.entries.filter { it.consumer && available(it.year) && it !in co.goods }
                if (opts.isNotEmpty()) co.target = opts.minBy { g ->
                    val taken = companies.count { o -> o !== co && !o.acquired && (o.target == g || g in o.goods) }
                    chainFor(g).sumOf { t -> t.cost } + rnd.nextInt(60_000) + taken * 90_000
                }
                if (tgt == null) continue
            }
            val cur = co.target ?: continue
            val missing = chainFor(cur).reversed().firstOrNull { t -> own.none { it.type == t } }
            if (missing != null) {
                if (aiBuild(k, co, missing, home)) notify("${co.name} строит ${missing.icon} ${missing.title}")
                continue
            }
            if (cur !in co.goods) { co.goods.add(cur); notify("${co.name} начал выпуск: ${cur.icon} ${cur.title}") }
            // a shop that sells each of our goods in the home city
            val homeIdx = cities.indexOf(home)
            val unsold = co.goods.firstOrNull { g -> own.none { it.type.kind == Kind.SHOP && it.city == homeIdx && g in it.type.sells } }
            if (unsold != null) {
                val st = shopTypeFor(unsold)
                if (aiBuild(k, co, st, home)) notify("${co.name} открыл ${st.title.lowercase()} в г. ${home.name}")
                continue
            }
            val starving = own.firstNotNullOfOrNull { it.lacking }
            if (starving != null && rnd.nextDouble() < 0.35) { aiBuild(k, co, producerOf(starving), home); continue }
            val surplus = own.any { it.type.output != null && it.stock[it.type.output.ordinal] > 40 }
            if (surplus || rnd.nextDouble() < 0.12) {
                val g = co.goods.randomOrNull(rnd) ?: continue
                val st = shopTypeFor(g)
                val c = cities.filterIndexed { i, _ -> own.none { it.type == st && it.city == i } }.randomOrNull(rnd) ?: continue
                if (aiBuild(k, co, st, c)) notify("${co.name} открыл ${st.title.lowercase()} в г. ${c.name}")
            }
        }
    }

    private fun yearEnd() {
        val y = year()
        for (g in Good.entries) if (g.year == y) notify("💡 Изобретение: ${g.icon} ${g.title}")
        for (t in BType.entries) if (t.year == y) notify("🏗 Доступно здание: ${t.icon} ${t.title}")
        for (v in VType.entries) if (v.year == y) notify("🚦 Новый транспорт: ${v.icon} ${v.title}")
    }

    fun assets(): Long = buildings.filter { it.owner == 0 }.sumOf { (it.type.cost + (1 until it.level).sumOf { l -> it.type.upgradeCost(l) }) / 2L } + vehicles.filter { it.owner == 0 }.sumOf { it.type.cost / 2L }
    fun companyValue(): Long = money - loan + assets()
    fun aiValue(k: Int): Long = companies[k].money + buildings.filter { it.owner == k + 1 }.sumOf { it.type.cost / 2L } +
        vehicles.filter { it.owner == k + 1 }.sumOf { it.type.cost / 2L }
}

class Scenario(val title: String, val desc: String, val goal: String, val year: Int, val money: Long, val deadline: Int, val check: (World) -> Boolean)

val SCENARIOS = listOf(
    Scenario("Свободная игра", "Настройте карту сами и играйте сколько угодно.", "Стоимость компании ${fmt(WIN_VALUE)} \$", 0, 0, 0) { it.companyValue() >= WIN_VALUE },
    Scenario("Хлебный король", "1900 год. Накормите города хлебом раньше конкурентов.", "Продавать 1 500 буханок хлеба в месяц (до 1912 года)", 1900, 150_000, 1912) {
        it.cities.sumOf { c -> c.playerSoldLast[Good.BREAD.ordinal] } >= 1500
    },
    Scenario("Автомобильная эра", "1920 год. Скоро изобретут автомобиль — займите рынок первым.", "Продать 60 автомобилей за месяц (до 1945 года)", 1920, 400_000, 1945) {
        it.cities.sumOf { c -> c.playerSoldLast[Good.CAR.ordinal] } >= 60
    },
    Scenario("Река и порты", "1900 год. Большая река делит страну — стройте порты и баржи.", "Продавать товары во всех городах одновременно (до 1930 года)", 1900, 250_000, 1930) { w ->
        w.cities.all { c -> c.playerSoldLast.sum() > 0 }
    },
    Scenario("Гонка технологий", "1960 год, 4 конкурента. Станьте лидером рынка.", "Капитал 20 000 000 \$ и 1-е место в рейтинге (до 2000 года)", 1960, 2_000_000, 2000) { w ->
        val v = w.companyValue(); v >= 20_000_000 && w.companies.indices.all { w.aiValue(it) < v }
    },
)
