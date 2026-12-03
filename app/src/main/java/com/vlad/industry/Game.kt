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
    PHONE("Мобильный телефон", "📱", 1995, 900, true, 1.8);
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

    SHOP("Универмаг", "🏪", 10000, 150, Kind.SHOP, Need.NEAR_CITY, listOf(), null, 0, 1, 1900, c(0xFF42A5F5u.toLong())),
    WAREHOUSE("Склад", "📦", 8000, 100, Kind.WAREHOUSE, Need.GRASS, listOf(), null, 0, 1, 1900, c(0xFFFFB74Du.toLong())),
    STATION("Ж/д станция", "🚉", 5000, 80, Kind.STATION, Need.RAIL_ADJ, listOf(), null, 0, 1, 1900, c(0xFF8D6E63u.toLong())),
    PORT("Порт", "⚓", 12000, 150, Kind.PORT, Need.WATER_ADJ, listOf(), null, 0, 1, 1900, c(0xFF5C6BC0u.toLong())),
    AIRPORT("Грузовой аэропорт", "🛫", 50000, 600, Kind.AIRPORT, Need.GRASS, listOf(), null, 0, 1, 1925, c(0xFF90A4AEu.toLong()));

    val size get() = if (kind == Kind.RAW || kind == Kind.FACTORY || kind == Kind.AIRPORT) 2 else 1
    val hubRadius get() = when (kind) { Kind.STATION -> 2; Kind.PORT, Kind.AIRPORT -> 3; else -> 0 }
    val isHub get() = hubRadius > 0
    fun upgradeCost(level: Int) = cost * 6 / 10 * level

    fun recipe(): String {
        if (kind == Kind.SHOP) return "продаёт потребительские товары горожанам"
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
}

class Building(val id: Int, val type: BType, val x: Int, val y: Int, var owner: Int) {
    var ad = 0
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
        Kind.WAREHOUSE -> WH_CAP
        else -> if (g == type.output) OUT_CAP * level else IN_CAP * level
    }
    var progress = 0
    var city = -1
    var revMonth = 0L
    var revLast = 0L
    var producedMonth = 0
    var producedLast = 0
    var idleReason = ""
}

enum class VState { LOAD, GO, UNLOAD, BACK }

class Vehicle(val id: Int, val type: VType, val from: Building, val to: Building, val good: Good, val backGood: Good? = null) {
    var backCargo = 0
    var path: IntArray = IntArray(0)
    var pathVer = -1
    var p = 0.0
    var state = VState.LOAD
    var cargo = 0
    var wait = 0.0
    var stuck = false
    var delivered = 0
    fun describe() = "${type.icon} ${type.title}: ${good.icon} ${from.type.title} → ${to.type.title}" + (backGood?.let { " ⇄ ${it.icon}" } ?: "")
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
        for (d in 1..4) repeat((9 * sc).toInt()) {
            val x = rnd.nextInt(N); val y = rnd.nextInt(N)
            blob(x, y, 1) { if (terrain[it] == T_GRASS && rnd.nextInt(3) > 0) deposit[it] = d }
        }
        val names = mutableListOf("Новоград", "Заречье", "Сталинск", "Береговой", "Каменск", "Светлогорск", "Озёрск", "Дубров").shuffled(rnd)
        var tries = 0
        val names2 = names + listOf("Гранитный", "Солнечный", "Ветрогорск", "Приречье")
        var minDist = (N / 4.3).toInt()
        while (cities.size < numCities && tries < 6000) {
            tries++
            if (tries % 1500 == 0) minDist--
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

    fun growHouses(ci: Int) {
        val c = cities[ci]
        val target = c.pop / 450 + 1
        var have = house.count { it == ci }
        if (have >= target) return
        // candidates: free grass near the center or along roads; road-side lots preferred
        val cand = ArrayList<Pair<Int, Int>>()
        for (y in c.cy - 9..c.cy + 9) for (x in c.cx - 9..c.cx + 9) {
            if (!inMap(x, y)) continue
            val i = idx(x, y)
            if (house[i] != -1 || net[i] != 0 || bld[i] != -1 || terrain[i] != T_GRASS) continue
            val d = max(abs(x - c.cx), abs(y - c.cy))
            val road = neighbors4(x, y).any { net[it] and ROAD != 0 }
            if (d > 3 && !road) continue
            if (d > 2 && (x * 3 + y * 7) % 6 == 0) continue // leave gaps
            if (cityNear(x, y) != ci) continue
            cand.add(i to d * 2 - (if (road) 3 else 0))
        }
        cand.sortBy { it.second }
        for ((i, _) in cand) { if (have >= target) break; house[i] = ci; have++ }
    }

    fun cityNear(x: Int, y: Int): Int {
        var best = -1; var bd = 99
        for ((i, c) in cities.withIndex()) {
            val d = max(abs(c.cx - x), abs(c.cy - y))
            if (d <= 6 && d < bd) { bd = d; best = i }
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
            if (bld[i] != -1 || house[i] != -1) return "Место занято (здание ${sz}×${sz})"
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
            Need.NEAR_CITY -> if (cityNear(x, y) < 0) return "Магазин нужно ставить в городе"
            Need.WATER_ADJ -> if (probe.perimeter().none { terrain[idx(it.first, it.second)] == T_WATER }) return "Порт должен стоять у воды"
            Need.RAIL_ADJ -> if (probe.perimeter().none { net[idx(it.first, it.second)] and RAIL != 0 }) return "Станция должна примыкать к рельсам"
            Need.GRASS -> {}
        }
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
        for ((tx, ty) in b.tiles()) bld[idx(tx, ty)] = b.id
        if (t.isHub) netVersion++
        if (owner == 0) {
            spend(t.cost.toLong(), F_BUILD)
            pushUndo("${t.title}") {
                if (b in buildings) {
                    for (v in vehicles.filter { it.from === b || it.to === b }) { vehicles.remove(v); earn(v.type.cost.toLong(), F_TRANSPORT) }
                    buildings.remove(b); bById.remove(b.id)
                    for ((tx, ty) in b.tiles()) bld[idx(tx, ty)] = -1
                    earn(t.cost.toLong(), F_BUILD); netVersion++
                }
            }
        }
        return b
    }

    fun demolishBuilding(b: Building) {
        val vs = vehicles.filter { it.from === b || it.to === b }
        for (v in vs) sellVehicle(v)
        buildings.remove(b); bById.remove(b.id)
        for ((tx, ty) in b.tiles()) bld[idx(tx, ty)] = -1
        if (b.owner == 0) earn(b.type.cost / 4L, F_BUILD)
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
        earn(v.type.cost * 3L / 10, F_TRANSPORT)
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
        if (terrain[i] == T_FOREST) terrain[i] = T_GRASS
        net[i] = net[i] or bit
        netVersion++
        return null
    }

    fun bulldoze(x: Int, y: Int): String? {
        if (!inMap(x, y)) return null
        val i = idx(x, y)
        if (house[i] != -1) return "Нельзя сносить жилые дома"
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
        Kind.SHOP -> g.consumer
        Kind.FACTORY -> b.type.inputs.any { it.g == g }
        Kind.WAREHOUSE -> true
        else -> false
    }

    fun backOptions(from: Building, to: Building): List<Good> = Good.entries.filter { g ->
        goodAvail(g) && accepts(from, g) && (to.type.output == g || to.type.kind == Kind.WAREHOUSE)
    }

    fun addVehicle(vt: VType, from: Building, to: Building, good: Good? = null, back: Good? = null): String? {
        val g = good ?: from.type.output ?: return "Здание ничего не производит"
        if (!accepts(to, g)) return "${to.type.title} не принимает ${g.title}"
        val p = findPath(from, to, vt.net) ?: return when (vt.net) {
            ROAD -> "Нет дороги между зданиями (дорога должна примыкать к обоим)"
            RAIL -> "Нет рельсового пути: у обоих зданий нужна 🚉 станция (в радиусе 2 клеток), соединённая рельсами"
            WATER -> "Нет водного пути: у обоих зданий нужен ⚓ порт (в радиусе 3 клеток) на одном водоёме"
            else -> "Нужны два разных 🛫 аэропорта рядом (в радиусе 3 клеток) с отправителем и получателем"
        }
        if (money < vt.cost) return "Недостаточно денег"
        spend(vt.cost.toLong(), F_TRANSPORT)
        val v = Vehicle(nextId++, vt, from, to, g, back)
        v.path = p; v.pathVer = netVersion
        vehicles.add(v)
        pushUndo("покупка ${vt.title}") { if (vehicles.remove(v)) earn(vt.cost.toLong(), F_TRANSPORT) }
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
        if (v.pathVer != netVersion) {
            val np = findPath(v.from, v.to, v.type.net)
            v.pathVer = netVersion
            if (np == null) { v.stuck = true; return }
            val frac = if (v.path.size > 1) v.p / (v.path.size - 1) else 0.0
            v.path = np; v.stuck = false
            v.p = frac * (np.size - 1)
        }
        if (v.stuck) return
        val last = (v.path.size - 1).toDouble()
        when (v.state) {
            VState.LOAD -> {
                v.wait += dt
                if (v.wait >= 1.0 && v.backCargo > 0 && v.backGood != null) {
                    val bg = v.backGood
                    val put = max(0, min(v.backCargo, v.from.capFor(bg) - v.from.stock[bg.ordinal]))
                    v.from.stock[bg.ordinal] += put; v.backCargo -= put; v.delivered += put
                    if (v.backCargo > 0 && v.wait < 4.0) return
                }
                if (v.wait >= 1.0) {
                    val take = min(v.type.cap - v.cargo, v.from.stock[v.good.ordinal])
                    v.cargo += take; v.from.stock[v.good.ordinal] -= take
                    if (v.cargo >= v.type.cap || (v.cargo > 0 && v.wait >= 4.0)) { v.state = VState.GO; v.wait = 0.0 }
                }
            }
            VState.GO -> {
                v.p += v.type.speed * dt
                if (v.p >= last) { v.p = last; v.state = VState.UNLOAD; v.wait = 0.0 }
            }
            VState.UNLOAD -> {
                v.wait += dt
                if (v.wait >= 1.0) {
                    val cap = v.to.capFor(v.good)
                    val put = max(0, min(v.cargo, cap - v.to.stock[v.good.ordinal]))
                    v.to.stock[v.good.ordinal] += put; v.cargo -= put; v.delivered += put
                    if (v.cargo == 0 || v.wait >= 4.0) {
                        val bg = v.backGood
                        if (bg != null && v.cargo == 0) {
                            val src = v.to.stock
                            val take = min(v.type.cap - v.backCargo, src[bg.ordinal])
                            v.backCargo += take; src[bg.ordinal] -= take
                        }
                        v.state = VState.BACK; v.wait = 0.0
                    }
                }
            }
            VState.BACK -> {
                v.p -= v.type.speed * dt
                if (v.p <= 0) { v.p = 0.0; v.state = VState.LOAD; v.wait = 0.0 }
            }
        }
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
        val st = if (b.owner == 0) b.stock else companies[b.owner - 1].inv
        val cap = if (b.owner == 0) b.capFor(out) else 150
        if (st[out.ordinal] + t.outQty * lv > cap) { b.idleReason = "склад продукции полон"; return }
        for (inp in t.inputs) if (st[inp.g.ordinal] < inp.n * lv) { b.idleReason = "не хватает: ${inp.g.title}"; return }
        b.idleReason = ""
        b.progress++
        if (b.progress >= t.cycle) {
            b.progress = 0
            for (inp in t.inputs) st[inp.g.ordinal] -= inp.n * lv
            st[out.ordinal] += t.outQty * lv
            b.producedMonth += t.outQty * lv
        }
    }

    private fun sellInCities() {
        val shopsByCity = buildings.filter { it.type.kind == Kind.SHOP && it.city >= 0 }.groupBy { it.city }
        for ((ci, c) in cities.withIndex()) {
            val shops = shopsByCity[ci] ?: emptyList()
            for (g in Good.entries) {
                if (!g.consumer || !goodAvail(g)) continue
                val o = g.ordinal
                val daily = c.monthlyDemand(g) / 30.0
                c.acc[o] += daily
                val capAcc = daily * 3 + 1
                var unmet = false
                if (c.acc[o] > capAcc) { c.acc[o] = capAcc; unmet = true }
                fun has(it: Building) = if (it.owner == 0) it.stock[o] > 0 else companies[it.owner - 1].inv[o] > 0
                val sellers = shops.filter { has(it) }
                var playerStock = 0
                for (s in shops) if (s.owner == 0) playerStock += s.stock[o]
                while (c.acc[o] >= 1.0) {
                    val live = sellers.filter { has(it) }
                    if (live.isEmpty()) break
                    val tw = live.sumOf { 1.0 + 0.6 * it.ad }
                    var pick = rnd.nextDouble() * tw
                    var s = live.last()
                    for (cand in live) { pick -= 1.0 + 0.6 * cand.ad; if (pick <= 0) { s = cand; break } }
                    val price = c.price(g).toLong()
                    if (s.owner == 0) {
                        s.stock[o]--; earn(price, F_SALES); s.revMonth += price; s.revToday += price; c.playerSoldMonth[o]++
                    } else {
                        val co = companies[s.owner - 1]; co.inv[o]--; co.money += price; co.profitMonth += price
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

    private fun monthEnd() {
        for (b in buildings) if (b.owner == 0) spend(b.type.upkeep.toLong() * b.level, F_UPKEEP)
        for (v in vehicles) spend(v.type.upkeep.toLong(), F_TRANSPORT)
        for (b in buildings) if (b.owner == 0 && b.ad > 0) spend(400L * b.ad, F_UPKEEP)
        undo.clear()
        updateEra()
        if (loan > 0) spend(loan * loanRate / 100 / 12, F_INTEREST)
        for (b in buildings) { b.revLast = b.revMonth; b.revMonth = 0; b.producedLast = b.producedMonth; b.producedMonth = 0 }
        for ((ci, c) in cities.withIndex()) {
            val avail = Good.entries.filter { it.consumer && goodAvail(it) }
            val supplied = avail.count { c.soldMonth[it.ordinal] > 0 }.toDouble() / avail.size
            c.pop = (c.pop * (1.0 + 0.0008 + 0.008 * supplied)).toInt() + rnd.nextInt(20)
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
        place(t, site.first, site.second, k + 1); co.money -= t.cost
        return true
    }

    private fun aiMonth() {
        for ((k, co) in companies.withIndex()) {
            if (co.acquired) continue
            if (day / 30 < aiGraceMonths) continue
            val own = buildings.filter { it.owner == k + 1 }
            val upkeep = own.sumOf { it.type.upkeep.toLong() }
            co.money -= upkeep
            co.profitLast = co.profitMonth - upkeep; co.profitMonth = 0
            if (co.money < 0 && own.size > 2 && rnd.nextDouble() < 0.3) {
                val b = own.filter { it.type.kind == Kind.SHOP }.randomOrNull(rnd)
                if (b != null) { demolishBuilding(b); co.money += b.type.cost / 4 }
            }
            val home = cities[co.base.coerceIn(0, cities.size - 1)]
            val tgt = co.target
            if (tgt == null || (tgt in co.goods && co.money > 120_000 && rnd.nextDouble() < 0.12)) {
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
            val shopCities = own.filter { it.type.kind == Kind.SHOP }.map { it.city }.toSet()
            if (co.base !in shopCities) { if (aiBuild(k, co, BType.SHOP, home)) notify("${co.name} открыл магазин в г. ${home.name}"); continue }
            val starving = co.goods.flatMap { chainFor(it) }.flatMap { it.inputs }.map { it.g }.firstOrNull { co.inv[it.ordinal] == 0 }
            if (starving != null && rnd.nextDouble() < 0.35) { aiBuild(k, co, producerOf(starving), home); continue }
            val surplus = co.goods.any { co.inv[it.ordinal] > 60 }
            if ((surplus || rnd.nextDouble() < 0.15) && shopCities.size < cities.size) {
                val c = cities.filterIndexed { i, _ -> i !in shopCities }.random(rnd)
                if (aiBuild(k, co, BType.SHOP, c)) notify("${co.name} открыл магазин в г. ${c.name}")
            }
        }
    }

    private fun yearEnd() {
        val y = year()
        for (g in Good.entries) if (g.year == y) notify("💡 Изобретение: ${g.icon} ${g.title}")
        for (t in BType.entries) if (t.year == y) notify("🏗 Доступно здание: ${t.icon} ${t.title}")
        for (v in VType.entries) if (v.year == y) notify("🚦 Новый транспорт: ${v.icon} ${v.title}")
    }

    fun assets(): Long = buildings.filter { it.owner == 0 }.sumOf { (it.type.cost + (1 until it.level).sumOf { l -> it.type.upgradeCost(l) }) / 2L } + vehicles.sumOf { it.type.cost / 2L }
    fun companyValue(): Long = money - loan + assets()
    fun aiValue(k: Int): Long = companies[k].money + buildings.filter { it.owner == k + 1 }.sumOf { it.type.cost / 2L }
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
