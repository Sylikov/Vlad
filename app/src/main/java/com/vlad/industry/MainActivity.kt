package com.vlad.industry

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.widget.ScrollView
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import java.io.File

class MainActivity : Activity() {
    lateinit var world: World
    private lateinit var view: GameView
    private val saveFile get() = File(filesDir, "save.json")
    private var gameOverShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        var loaded = false
        world = try {
            if (saveFile.exists()) Save.fromJson(saveFile.readText()).also { loaded = true } else newWorld()
        } catch (e: Exception) { N = 56; newWorld() }
        view = GameView(this)
        showMenu(loaded)
        hideBars()
    }

    private var inGame = false
    private var menu: MenuView? = null

    private fun showMenu(canContinue: Boolean) {
        if (inGame) save()
        inGame = false
        menu = MenuView(this, canContinue)
        setContentView(menu)
    }

    private fun enterGame() {
        if (!inGame) { setContentView(view); inGame = true; menu = null }
    }

    fun continueGame() { enterGame(); world.notify("Игра загружена") }

    fun startTutorial() {
        Tutorial.reset()
        val w = newWorld(0, 80, 5, 2, 1900, 150_000, 0)
        w.tutStep = 0
        start(w, help = false)
        view.centerOn(w.cities[0].cx + 5f, w.cities[0].cy + 3f)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (inGame) showMenu(true) else @Suppress("DEPRECATION") super.onBackPressed()
    }

    private fun newWorld() = World().also { it.generate() }

    private fun newWorld(sc: Int, size: Int, cities: Int, ai: Int, year: Int, money: Long, dif: Int): World {
        N = size
        val w = World()
        w.difficulty = dif
        w.scenario = sc; w.startYear = year; w.money = money * longArrayOf(14, 10, 7)[dif] / 10
        w.generate(cities, ai)
        for (co in w.companies) co.money = maxOf(250_000L, money * 3 / 2) * longArrayOf(7, 10, 14)[dif] / 10
        w.notify("🎯 Цель: ${SCENARIOS[sc].goal}")
        return w
    }

    fun newGameDialog(first: Boolean = false) {
        val items = SCENARIOS.map { "${it.title}\n    ${it.desc}\n    🎯 ${it.goal}" }.toTypedArray()
        show(dlg(if (first) "Индустрия — выберите сценарий" else "Новая игра").setItems(items) { _, k ->
            if (k == 0) customDialog() else difficultyDialog { dif ->
                val sc = SCENARIOS[k]
                val ai = if (k == 4) 4 else 3
                start(newWorld(k, 96, if (k == 3) 8 else 6, ai, sc.year, sc.money, dif))
            }
        }.also { if (!first) it.setNegativeButton("Отмена", null) })
    }

    private fun customDialog() {
        val sizes = intArrayOf(64, 96, 128); val sizeN = arrayOf("Маленькая 64×64 (4 города)", "Средняя 96×96 (6 городов)", "Большая 128×128 (9 городов)")
        val cityN = intArrayOf(4, 6, 9)
        show(dlg("Размер карты").setItems(sizeN) { _, s ->
            val ais = arrayOf("Без конкурентов", "1 конкурент", "2 конкурента", "3 конкурента", "4 конкурента", "5 конкурентов")
            show(dlg("Конкуренты").setItems(ais) { _, a ->
                val years = intArrayOf(1900, 1930, 1960); val money = longArrayOf(150_000, 400_000, 1_500_000)
                val yn = arrayOf("1900 — эпоха пара (150 000 \$)", "1930 — эпоха моторов (400 000 \$)", "1960 — эпоха электроники (1 500 000 \$)")
                show(dlg("Стартовый год").setItems(yn) { _, y -> difficultyDialog { dif -> start(newWorld(0, sizes[s], cityN[s], a, years[y], money[y], dif)) } })
            })
        })
    }

    private fun difficultyDialog(then: (Int) -> Unit) {
        val items = arrayOf(
            "🟢 Лёгкая\n    +40% стартовых денег, кредит 4%, конкуренты начинают через 2 года",
            "🟡 Обычная\n    кредит 6%, конкуренты начинают через 10 месяцев",
            "🔴 Сложная\n    −30% денег, кредит 8%, богатые конкуренты стартуют сразу")
        show(dlg("Сложность").setItems(items) { _, k -> then(k) })
    }

    private fun start(w: World, help: Boolean = true) {
        enterGame()
        Tutorial.reset()
        world = w
        view.world = w
        view.tool = Tool.INFO; view.routeFrom = null; view.placeType = null
        view.centerOn(N / 2f, N / 2f)
        gameOverShown = false
        save()
        if (help && w.buildings.none { it.owner == 0 }) view.post {
            show(dlg("Новая игра").setMessage("🎯 ${SCENARIOS[w.scenario].goal}\n\nВпервые играете? Пройдите 🎓 обучение из главного меню (кнопка «Назад»).").setPositiveButton("Начать", null))
        }
    }

    @Suppress("DEPRECATION")
    private fun hideBars() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) hideBars() }

    override fun onPause() {
        super.onPause()
        if (inGame) save()
    }

    private fun save() {
        try { saveFile.writeText(Save.toJson(world)) } catch (_: Exception) {}
    }

    private var openDialogs = 0

    private fun show(b: AlertDialog.Builder) {
        openDialogs++; world.paused = true
        b.setOnDismissListener { if (--openDialogs <= 0) { openDialogs = 0; world.paused = false }; hideBars() }
        b.show()
    }

    private fun dlg(title: String) = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(title)

    // --------------------------------------------------------------- menus
    fun buildMenu() {
        val types = BType.entries.filter { world.typeAvail(it) }
        val groups = listOf(
            Triple("B_COW", "🌾", "Фермы и сады") to types.filter { it.isFarm },
            Triple("B_MINE", "⛏", "Добыча сырья") to types.filter { it.kind == Kind.RAW && !it.isFarm },
            Triple("STEEL", "🏭", "Перерабатывающие заводы") to types.filter { it.kind == Kind.FACTORY && it.output?.consumer == false },
            Triple("BREAD", "🛍", "Заводы потребительских товаров") to types.filter { it.kind == Kind.FACTORY && it.output?.consumer == true },
            Triple("B_SHOP", "🏪", "Магазины") to types.filter { it.kind == Kind.SHOP }.sortedBy { if (it == BType.SHOP) 1 else 0 },
            Triple("B_WAREHOUSE", "🚉", "Логистика") to types.filter { it.kind == Kind.WAREHOUSE || it.isHub })
        val p = Panel(this, "Строительство", null, "🏗", "Выберите группу зданий")
        p.section()
        for ((g, list) in groups) p.row(g.first, g.second, g.third, "${list.size}", list.joinToString(" ") { it.icon }, Ui.DIM) { pickBuilding(g.third, list) }
        p.show()
    }

    private fun pickBuilding(group: String, list: List<BType>) {
        val p = Panel(this, group, null, "🏗", "Цена зависит от места: у города дороже, вдали дешевле")
        p.section()
        for (t in list) {
            val where = when (t.need) {
                Need.FOREST_ADJ -> " · у леса"; Need.ORE -> " · на руде"; Need.COAL -> " · на угле"
                Need.SAND -> " · на песке"; Need.OIL -> " · на нефти"; Need.NEAR_CITY -> " · в городе, у улицы"; Need.RAIL_ADJ -> " · у рельсов"; else -> ""
            }
            p.row(Sprites.keyOf(t), t.icon, "${t.title}  ${t.size}×${t.size}", "${fmt(t.cost)} \$", "${t.recipe()}$where · ${fmt(t.upkeep)} \$/мес", Ui.ACCENT) {
                view.placeType = t; view.tool = Tool.BUILD; view.routeFrom = null
            }
        }
        p.show()
    }

    fun pickGood(from: Building, to: Building) {
        val goods = Good.entries.filter { world.accepts(to, it) && world.goodAvail(it) }.sortedByDescending { from.stock[it.ordinal] }
        if (goods.isEmpty()) { view.msg("❌ ${to.type.title} ничего не принимает"); return }
        val items = goods.map { "${it.icon} ${it.title} (на складе ${from.stock[it.ordinal]})" }.toTypedArray()
        show(dlg("Какой товар возить?").setItems(items) { _, k -> vehicleDialog(from, to, goods[k]) }
            .setNegativeButton("Отмена") { _, _ -> view.routeFrom = null })
    }

    fun vehicleDialog(from: Building, to: Building, g: Good) {
        val list = VType.entries.filter { world.vAvail(it) }
        val p = Panel(this, "Транспорт", g.name, g.icon, "${g.title}: ${from.type.title} → ${to.type.title}")
        p.onClose = { if (view.routeStops.isEmpty() && view.tool == Tool.ROUTE) view.routeFrom = null }
        p.section()
        for (vt in list) p.row(Sprites.keyOf(vt), vt.icon, vt.title, "${fmt(vt.cost)} \$", "${vt.netName} · груз ${vt.cap} · скорость ${vt.speed} · ${vt.upkeep} \$/мес", Ui.ACCENT) {
            if (vt.net == ROAD && world.findPath(from, to, ROAD) == null) offerAutoRoad(from, to, g, vt) else askBack(from, to, g, vt)
        }
        p.button("＋ Остановки") {
            view.routeStops.clear(); view.routeStops.add(from); view.routeStops.add(to)
            view.msg("Маршрут с остановками: нажимайте следующие здания; чтобы завершить — нажмите первую остановку")
        }
        p.show()
    }

    /** Configure what to load at each stop of a multi-stop route, then choose the vehicle. */
    fun configureStops(bs: List<Building>) {
        val loads = arrayOfNulls<Good>(bs.size)
        fun ask(i: Int) {
            if (i == bs.size) { chooseRouteVehicle(bs.mapIndexed { k, b -> Stop(b, loads[k]) }); return }
            val b = bs[i]
            val opts = world.loadable(b)
            if (opts.isEmpty()) { ask(i + 1); return }
            val items = (listOf("Ничего — только разгрузка") + opts.map { "${it.icon} ${it.title} (есть ${b.stock[it.ordinal]})" }).toTypedArray()
            show(dlg("Остановка ${i + 1}: ${b.type.title}\nЧто грузить?").setItems(items) { _, k -> loads[i] = if (k == 0) null else opts[k - 1]; ask(i + 1) }
                .setNegativeButton("Отмена") { _, _ -> view.routeStops.clear(); view.routeFrom = null })
        }
        ask(0)
    }

    private fun chooseRouteVehicle(stops: List<Stop>) {
        // warn about goods nobody on the route accepts
        val orphan = stops.mapNotNull { it.load }.filter { g -> stops.none { s -> s.load != g && world.accepts(s.b, g) } }
        val list = VType.entries.filter { world.vAvail(it) }
        val items = list.map { v -> "${v.icon} ${v.title} — ${fmt(v.cost)} \$\n    ${v.netName}, груз ${v.cap}, скорость ${v.speed}" }.toTypedArray()
        val title = stops.joinToString(" → ") { it.b.type.icon } + " ↺" + if (orphan.isNotEmpty()) "\n⚠ Никто на маршруте не принимает: ${orphan.joinToString { it.title }}" else ""
        show(dlg(title).setItems(items) { _, k ->
            val vt = list[k]
            if (vt.net == ROAD) {
                val tiles = LinkedHashSet<Int>(); var cost = 0L; var fail = false
                for (i in stops.indices) {
                    val a = stops[i].b; val b = stops[(i + 1) % stops.size].b
                    if (world.findPath(a, b, ROAD) != null) continue
                    val p = world.planRoad(a, b); if (p == null) { fail = true; break }
                    tiles.addAll(p.first); cost += p.second
                }
                if (!fail && tiles.isNotEmpty()) {
                    show(dlg("Не хватает дорог").setMessage("Проложить недостающие дороги автоматически? Около ${fmt(cost)} \$.")
                        .setPositiveButton("Проложить") { _, _ ->
                            val err = world.buildRoadTiles(tiles.toList())
                            if (err != null) view.msg("❌ $err") else finishRoute(vt, stops)
                        }.setNegativeButton("Отмена", null))
                    return@setItems
                }
            }
            finishRoute(vt, stops)
        }.setNegativeButton("Отмена") { _, _ -> view.routeStops.clear(); view.routeFrom = null })
    }

    private fun finishRoute(vt: VType, stops: List<Stop>) {
        val err = world.addRoute(vt, stops)
        if (err != null) view.msg("❌ $err") else { view.msg("✅ Маршрут из ${stops.size} остановок: ${vt.title}"); view.routeStops.clear(); view.routeFrom = null }
    }

    private fun offerAutoRoad(from: Building, to: Building, g: Good, vt: VType) {
        val plan = world.planRoad(from, to)
        if (plan == null) { view.msg("❌ Невозможно проложить дорогу между зданиями"); return }
        show(dlg("Нет дороги").setMessage("Проложить дорогу автоматически?\nНовых клеток: ${plan.first.size}, стоимость ${fmt(plan.second)} \$.\n(Существующие дороги используются бесплатно.)")
            .setPositiveButton("Проложить") { _, _ ->
                val err = world.buildRoadTiles(plan.first)
                if (err != null) view.msg("❌ $err") else { view.msg("🛣 Дорога проложена"); askBack(from, to, g, vt) }
            }.setNegativeButton("Отмена") { _, _ -> view.routeFrom = null })
    }

    private fun askBack(from: Building, to: Building, g: Good, vt: VType) {
        val opts = world.backOptions(from, to)
        if (opts.isEmpty()) { buyVehicle(from, to, g, vt, null); return }
        val items = (listOf("Обратно порожняком") + opts.map { "${it.icon} ${it.title} (обратный груз)" }).toTypedArray()
        show(dlg("Что везти обратно из «${to.type.title}»?").setItems(items) { _, k ->
            buyVehicle(from, to, g, vt, if (k == 0) null else opts[k - 1])
        })
    }

    private fun buyVehicle(from: Building, to: Building, g: Good, vt: VType, back: Good?) {
        val err = world.addVehicle(vt, from, to, g, back)
        if (err != null) view.msg("❌ $err") else { view.msg("✅ Маршрут создан: ${vt.title}" + (back?.let { ", обратно ${it.title}" } ?: "")); view.routeFrom = null }
    }

    fun panelShown(d: android.app.Dialog, onClose: () -> Unit) {
        openDialogs++; world.paused = true
        d.setOnDismissListener { if (--openDialogs <= 0) { openDialogs = 0; world.paused = false }; hideBars(); onClose() }
    }

    fun buildingDialog(b: Building) {
        val w = world
        val t = b.type
        val key = Sprites.keyOf(t)
        if (b.owner > 0) {
            val co = w.companies[b.owner - 1]
            Panel(this, t.title, key, t.icon, "Конкурент: ${co.name}").section("Торгует")
                .also { p -> co.goods.forEach { g -> p.row(g.name, g.icon, g.title) } }
                .button("Выкупить компанию…") { ratingDialog() }.show()
            return
        }
        val state = when {
            b.idleReason.isEmpty() -> "работает"
            else -> "простой: ${b.idleReason}"
        }
        val sub = if (b.size > 1) "Уровень ${b.level}/$MAX_LEVEL · $state" else state
        val p = Panel(this, t.title, key, t.icon, sub)
        when (t.kind) {
            Kind.SHOP -> {
                val city = w.cities.getOrNull(b.city)
                p.section("Магазин").row(null, "🏙", city?.name ?: "—", "${w.catchment(b)} домов", "зона охвата — радиус $SHOP_R клеток")
                    .row(null, "💰", "Выручка", "${fmt(b.revLast)} \$", "в этом месяце ${fmt(b.revMonth)} \$", Ui.GOOD)
                p.section("Товары · цена (−/+) · продано/спрос в месяц")
                var any = false
                for (g in t.sells) if (g.consumer && w.goodAvail(g)) {
                    val o = g.ordinal
                    val dem = w.zoneDemand(b, g).toInt()
                    if (b.stock[o] == 0 && b.soldL[o] == 0 && dem < 1) continue
                    any = true
                    val base = city?.price(g) ?: g.base
                    val rival = w.buildings.filter { it !== b && it.city == b.city && g in it.type.sells && it.stock[o] > 0 }.minOfOrNull { it.pm[o] }
                    p.stepper(g.name, g.icon, g.title, {
                        "склад ${b.stock[o]} · продано ${b.soldL[o]}/$dem" + (if (b.emptyL[o] > 3) " · ⚠ не было ${b.emptyL[o]} дн." else "") +
                            (rival?.let { " · конкурент ${(base * it).toInt()} \$" } ?: "")
                    }, { "${(base * b.pm[o]).toInt()} \$ ${pct(b.pm[o])}" },
                        { b.pm[o] = (Math.round(b.pm[o] * 20) - 1).coerceAtLeast(10) / 20.0 },
                        { b.pm[o] = (Math.round(b.pm[o] * 20) + 1).coerceAtMost(40) / 20.0 })
                }
                if (!any) p.text("Нет товаров и спроса. Привезите товар маршрутом с завода.")
                p.text("Спрос — сколько купят жители зоны по рыночной цене; везите примерно столько же в месяц. Покупатели идут туда, где дешевле.")
                val ads = arrayOf("нет", "листовки", "газеты", "радио и плакаты")
                p.section("Реклама").stepper(null, "📣", "Реклама", { if (b.ad == 0) "покупатели чаще выбирают рекламируемый магазин" else "${400 * b.ad} \$/мес" },
                    { ads[b.ad] }, { if (b.ad > 0) b.ad-- }, { if (b.ad < 3) b.ad++ })
            }
            Kind.WAREHOUSE -> {
                p.section("Склад")
                var any = false
                for (g in Good.entries) if (b.stock[g.ordinal] > 0) { any = true; p.row(g.name, g.icon, g.title, "${b.stock[g.ordinal]} / $WH_CAP") }
                if (!any) p.text("Пусто")
            }
            Kind.STATION, Kind.PORT, Kind.AIRPORT -> {
                val served = w.buildings.filter { it.owner == 0 && it !== b && it.dist(b.x, b.y) <= t.hubRadius }
                p.section("Обслуживает здания (радиус ${t.hubRadius})")
                for (s2 in served) p.row(Sprites.keyOf(s2.type), s2.type.icon, s2.type.title)
                if (served.isEmpty()) p.text("Рядом нет ваших зданий")
            }
            else -> {
                p.section("Производство")
                t.output?.let { p.row(it.name, it.icon, it.title, "${b.producedLast}/мес", t.recipe()) }
                if (t.isFarm) {
                    p.row(null, "🌱", "Поля / пастбища", "${b.fields}/8", "урожай ×${"%.2f".format(0.3 + 0.7 * b.fields / 8.0)}")
                    p.row(null, "📅", "Сезон", "×${"%.2f".format(w.farmFactor(b))}", when {
                        t == BType.ORCHARD -> "урожай в сентябре–октябре, излишки гниют"
                        t.isCrop -> "лето/осень ×1,6, зима ×0,4"
                        else -> "круглый год"
                    })
                }
                if (t.kind == Kind.RAW) p.row(null, "⛰", if (t.isFarm) "Плодородие" else "Богатство месторождения", "${(w.richOf(b) * 100).toInt()}%")
                if (w.stationsFor(b).isNotEmpty()) p.row(null, "🚉", "Рядом ж/д станция")
                p.section("Склад")
                for (inp in t.inputs) p.bar("${inp.g.icon} ${inp.g.title} (вход)", b.stock[inp.g.ordinal], b.capFor(inp.g), if (b.lacking == inp.g) Ui.BAD else Ui.ACCENT)
                t.output?.let { p.bar("${it.icon} ${it.title} (выход)", b.stock[it.ordinal], b.capFor(it), Ui.GOOD) }
            }
        }
        val vs = w.vehicles.filter { it.involves(b) }
        p.section("Транспорт · ${vs.size}")
        for (v in vs.take(6)) p.row(Sprites.keyOf(v.type), v.type.icon, v.describe(), if (v.stuck) "⚠" else "", "перевезено ${v.delivered}", Ui.BAD)
        if (vs.isEmpty()) p.text("Нет маршрутов. Инструмент «Маршрут» → нажмите это здание.")
        p.row(null, "🧾", "Содержание", "${fmt(w.upkeepOf(b))} \$/мес")
        p.button("Снести", danger = true) { demolishDialog(b) }
        if (vs.size > 6) p.button("Весь транспорт") { vehicleList(vs) }
        if (b.size > 1 && b.level < MAX_LEVEL) p.button("★ Улучшить · ${fmt(t.upgradeCost(b.level))} \$", primary = true) {
            val err = w.upgrade(b); view.msg(err?.let { "❌ $it" } ?: "⬆ ${t.title}: уровень ${b.level}")
        }
        p.show()
    }

    private fun pct(m: Double) = (Math.round((m - 1) * 100)).toInt().let { if (it > 0) "+$it%" else if (it < 0) "$it%" else "рынок" }

    private fun shopPrices(b: Building) {
        val w = world
        val c = w.cities.getOrNull(b.city) ?: return
        val goods = b.type.sells.filter { it.consumer && w.goodAvail(it) }
        val items = (listOf("📣 Реклама: ${if (b.ad == 0) "нет" else "уровень ${b.ad}"}") + goods.map { g ->
            val o = g.ordinal
            val rivals = w.buildings.filter { it !== b && it.city == b.city && g in it.type.sells }
            val rv = rivals.minOfOrNull { it.pm[o] }?.let { " · конкуренты от ${(c.price(g) * it).toInt()} \$" } ?: ""
            "${g.icon} ${g.title}: ${(c.price(g) * b.pm[o]).toInt()} \$ (${pct(b.pm[o])})$rv"
        }).toTypedArray()
        show(dlg("Цены в магазине · ${c.name}").setItems(items) { _, k ->
            if (k == 0) {
                val lv = arrayOf("Без рекламы", "Листовки — 400 \$/мес", "Газеты — 800 \$/мес", "Радио и плакаты — 1 200 \$/мес")
                show(dlg("Реклама магазина (покупатели чаще выбирают ваш магазин)").setItems(lv) { _, a -> b.ad = a; view.msg("📣 Реклама: ${lv[a]}") })
            } else {
                val g = goods[k - 1]
                val lv = doubleArrayOf(0.6, 0.7, 0.8, 0.9, 0.95, 1.0, 1.05, 1.1, 1.2, 1.35, 1.5)
                val names = lv.map { m -> "${(c.price(g) * m).toInt()} \$ (${pct(m)})" + when { m < 0.9 -> " — больше покупателей"; m > 1.2 -> " — меньше покупателей"; else -> "" } }.toTypedArray()
                show(dlg("${g.icon} ${g.title}: цена").setItems(names) { _, a -> b.pm[g.ordinal] = lv[a]; view.msg("💲 ${g.title}: ${names[a]}"); shopPrices(b) })
            }
        })
    }

    private fun vehicleList(vs: List<Vehicle>) {
        if (vs.isEmpty()) { view.msg("Транспорта нет"); return }
        val items = vs.map { v ->
            val st = when { v.stuck -> "⚠ нет пути"; v.moving -> "в пути к «${v.stops[v.cur].b.type.title}», груз ${v.cargo}"; else -> "на остановке «${v.stops[v.cur].b.type.title}»" }
            "${v.describe()}\n    $st, перевезено ${v.delivered}"
        }.toTypedArray()
        show(dlg("Транспорт").setItems(items) { _, k ->
            val v = vs[k]
            show(dlg(v.describe()).setMessage("Вместимость ${v.type.cap}, скорость ${v.type.speed}, содержание ${v.type.upkeep} \$/мес.\nПеревезено всего: ${v.delivered}")
                .setPositiveButton("Купить ещё такой (${fmt(v.type.cost)} \$)") { _, _ ->
                    val err = world.addRoute(v.type, v.stops); view.msg(err?.let { "❌ $it" } ?: "✅ Куплен ${v.type.title}")
                }
                .setNegativeButton("Продать (${fmt(v.type.cost * 3 / 10)} \$)") { _, _ -> world.sellVehicle(v); view.msg("Транспорт продан") }
                .setNeutralButton("Закрыть", null))
        })
    }

    fun demolishDialog(b: Building) {
        show(dlg("Снести ${b.type.title}?").setMessage("Вернётся ${fmt(b.type.cost / 4)} \$. Транспорт маршрутов будет продан.")
            .setPositiveButton("Снести") { _, _ -> world.demolishBuilding(b); view.msg("Здание снесено") }
            .setNegativeButton("Отмена", null))
    }

    fun cityDialog(c: City) {
        val w = world
        val ci = w.cities.indexOf(c); w.refreshHomes(ci)
        val richN = c.rich.count { it }
        val shops = w.buildings.filter { it.type.kind == Kind.SHOP && it.city == ci }
        val p = Panel(this, c.name, null, "🏙", "Население ${fmt(c.pop)} · магазины: ваши ${shops.count { it.owner == 0 }}, конкурентов ${shops.count { it.owner > 0 }}")
        p.section("Районы")
            .row(null, "🏛", "Центр — зажиточные", "$richN домов", "больше покупают 💎 дорогие товары")
            .row(null, "🏘", "Окраины — рабочие", "${c.homes.size - richN} домов", "больше покупают 🔧 повседневные товары")
            .text("Жители ходят в магазины в радиусе $SHOP_R клеток от дома. Город растёт быстрее, когда в нём продаётся больше разных товаров.")
        p.section("Рынок · цена · спрос в месяц · продано (вами)")
        for (g in Good.entries) if (g.consumer && w.goodAvail(g)) {
            val m = c.priceMult[g.ordinal]
            val trend = if (m > 1.15) " ↑" else if (m < 0.85) " ↓" else ""
            val tag = if (g in LUXURY) " 💎" else if (g in BASIC) " 🔧" else ""
            p.row(g.name, g.icon, g.title + tag, "${c.price(g)} \$$trend",
                "спрос ${c.monthlyDemand(g).toInt()} · продано ${c.soldLast[g.ordinal]} (вами ${c.playerSoldLast[g.ordinal]})",
                if (m > 1.15) Ui.GOOD else if (m < 0.85) Ui.BAD else Ui.TEXT)
        }
        p.show()
    }

    fun companyMenu() {
        val w = world
        val p = Panel(this, "Компания", null, "🏢", "Деньги ${fmt(w.money)} \$ · кредит ${fmt(w.loan)} \$ · стоимость ${fmt(w.companyValue())} \$")
        p.section("Отчёты")
            .row(null, "📊", "Финансовый отчёт", onClick = { financeDialog() })
            .row(null, "📈", "Графики и статистика", onClick = { statsDialog() })
            .row(null, "🏆", "Рейтинг компаний", onClick = { ratingDialog() })
            .row(null, "🚚", "Весь транспорт", "${w.vehicles.count { it.owner == 0 }}", onClick = { vehicleList(w.vehicles.filter { it.owner == 0 }) })
            .row(null, "💡", "Технологии и изобретения", onClick = { techDialog() })
        p.section("Банк · ${w.loanRate}% годовых, лимит ${fmt(w.maxLoan)} \$")
            .row(null, "🏦", "Взять кредит 50 000 \$", onClick = {
                if (w.loan + 50_000 > w.maxLoan) view.msg("❌ Банк отказал: лимит ${fmt(w.maxLoan)} \$")
                else { w.loan += 50_000; w.money += 50_000; view.msg("🏦 Получен кредит 50 000 \$") }
            })
            .row(null, "💸", "Погасить 50 000 \$", onClick = {
                val v = minOf(50_000L, w.loan)
                if (v <= 0) view.msg("Кредита нет") else if (w.money < v) view.msg("❌ Недостаточно денег")
                else { w.loan -= v; w.money -= v; view.msg("Погашено ${fmt(v)} \$") }
            })
        p.section("Игра")
            .row(null, "💾", "Сохранить", onClick = { save(); view.msg("💾 Сохранено") })
            .row(null, "❓", "Справка", onClick = { helpDialog() })
            .row(null, "🏠", "Главное меню", onClick = { showMenu(true) })
            .row(null, "🆕", "Новая игра", onClick = {
                show(dlg("Начать новую игру?").setMessage("Текущий прогресс будет потерян.")
                    .setPositiveButton("Да") { _, _ -> newGameDialog() }.setNegativeButton("Нет", null))
            })
        p.show()
    }


    private fun financeDialog() {
        val w = world
        val sb = StringBuilder("Прошлый месяц:\n")
        var tot = 0L
        for (i in w.finLast.indices) { sb.append("  ${FIN_NAMES[i]}: ${fmt(w.finLast[i])} \$\n"); tot += w.finLast[i] }
        sb.append("  Итого: ${fmt(tot)} \$\n\nТекущий месяц:\n")
        tot = 0
        for (i in w.fin.indices) { sb.append("  ${FIN_NAMES[i]}: ${fmt(w.fin[i])} \$\n"); tot += w.fin[i] }
        sb.append("  Итого: ${fmt(tot)} \$\n\n")
        sb.append("Деньги: ${fmt(w.money)} \$\nКредит: ${fmt(w.loan)} \$ (лимит ${fmt(w.maxLoan)})\nИмущество: ${fmt(w.assets())} \$\nСтоимость компании: ${fmt(w.companyValue())} \$\n")
        val sc = SCENARIOS[w.scenario]
        sb.append("Сценарий: ${sc.title}\n🎯 ${sc.goal}${if (w.won) " — ДОСТИГНУТА 🏆" else ""}\n\n")
        sb.append("Зданий: ${w.buildings.count { it.owner == 0 }}, транспорта: ${w.vehicles.size}")
        show(dlg("📊 Финансы").setMessage(sb).setPositiveButton("OK", null))
    }

    private fun statsDialog() {
        val items = arrayOf("💰 Деньги и стоимость компании", "📊 Прибыль по месяцам", "🛒 Выручка от продаж", "🍞 Ваши продажи по товарам (прошлый месяц)", "🏙 Население городов", "📈 Рост городов (история)", "🏭 Выпуск ваших заводов (прошлый месяц)")
        show(dlg("📈 Графики").setItems(items) { _, k ->
            val w = world
            val chart = when (k) {
                0 -> ChartView(this, listOf(Series("Деньги", Color.rgb(255, 202, 40), w.histMoney), Series("Капитал", Color.rgb(102, 187, 106), w.histValue)))
                1 -> ChartView(this, listOf(Series("Прибыль", Color.rgb(66, 165, 245), w.histProfit)))
                2 -> ChartView(this, listOf(Series("Выручка", Color.rgb(239, 83, 80), w.histSales)))
                3 -> {
                    val gs = Good.entries.filter { it.consumer && w.goodAvail(it) }
                    ChartView(this, listOf(Series("", Color.rgb(255, 167, 38), gs.map { g -> w.cities.sumOf { it.playerSoldLast[g.ordinal] }.toLong() })), gs.map { "${it.icon} ${it.title}" }, true)
                }
                4 -> ChartView(this, listOf(Series("", Color.rgb(171, 71, 188), w.cities.map { it.pop.toLong() })), w.cities.map { it.name }, true)
                5 -> {
                    val cols = intArrayOf(Color.rgb(239, 83, 80), Color.rgb(66, 165, 245), Color.rgb(102, 187, 106), Color.rgb(255, 202, 40), Color.rgb(171, 71, 188), Color.rgb(38, 198, 218), Color.rgb(255, 112, 67), Color.rgb(141, 110, 99), Color.rgb(236, 64, 122))
                    ChartView(this, w.cities.mapIndexed { i, c -> Series(c.name, cols[i % cols.size], c.histPop) })
                }
                else -> {
                    val bs = w.buildings.filter { it.owner == 0 && it.type.output != null }
                    if (bs.isEmpty()) { view.msg("У вас пока нет заводов"); return@setItems }
                    ChartView(this, listOf(Series("", Color.rgb(38, 166, 154), bs.map { it.producedLast.toLong() })), bs.map { "${it.type.icon} ${it.type.title}" }, true)
                }
            }
            val sv = ScrollView(this); sv.addView(chart); sv.setPadding(16, 16, 16, 16)
            show(dlg(items[k]).setView(sv).setPositiveButton("OK", null))
        })
    }

    private fun ratingDialog() {
        val rows = mutableListOf("Вы" to world.companyValue())
        for (k in world.companies.indices) if (!world.companies[k].acquired) rows.add(world.companies[k].name to world.aiValue(k))
        rows.sortByDescending { it.second }
        val sb = StringBuilder()
        for ((i, r) in rows.withIndex()) sb.append("${i + 1}. ${r.first} — ${fmt(r.second)} \$\n")
        sb.append("\nКонкуренты строят заводы и магазины и отбирают у вас покупателей. Можно выкупить конкурента целиком — его здания станут вашими.")
        val live = world.companies.indices.filter { !world.companies[it].acquired }
        val d = dlg("🏆 Рейтинг").setMessage(sb).setPositiveButton("OK", null)
        if (live.isNotEmpty()) d.setNeutralButton("💼 Выкупить…") { _, _ ->
            val items = live.map { "${world.companies[it].name} — ${fmt(world.buyoutPrice(it))} \$" }.toTypedArray()
            show(dlg("Выкупить компанию").setItems(items) { _, k ->
                val i = live[k]
                show(dlg("Выкупить ${world.companies[i].name}?").setMessage("Цена ${fmt(world.buyoutPrice(i))} \$. Все её заводы и магазины станут вашими (склады пусты, транспорт нужно будет создать).")
                    .setPositiveButton("Купить") { _, _ -> view.msg(world.buyout(i)?.let { "❌ $it" } ?: "💼 Компания ${world.companies[i].name} теперь ваша!") }
                    .setNegativeButton("Отмена", null))
            })
        }
        show(d)
    }

    private fun techDialog() {
        val y = world.year()
        val sb = StringBuilder("Доступные товары:\n")
        for (g in Good.entries.filter { world.goodAvail(it) }) sb.append("${g.icon} ${g.title}  ")
        sb.append("\n\nБудущие изобретения:\n")
        for (g in Good.entries.filter { !world.goodAvail(it) }) sb.append("${g.year}: ${g.icon} ${g.title}\n")
        for (v in VType.entries.filter { !world.vAvail(it) }) sb.append("${v.year}: ${v.icon} ${v.title}\n")
        sb.append("\nИзобретения в пределах 15 лет можно исследовать досрочно за деньги.")
        show(dlg("💡 Технологии").setMessage(sb).setPositiveButton("OK", null).setNeutralButton("🔬 Исследовать…") { _, _ -> researchDialog() })
    }

    private fun researchDialog() {
        val y = world.year()
        val opts = Good.entries.filter { !world.goodAvail(it) && it.year - y <= 15 }.map { Triple(it.name, "${it.icon} ${it.title} (${it.year})", world.researchCost(it.year, it.base)) } +
            VType.entries.filter { !world.vAvail(it) && it.year - y <= 15 }.map { Triple(it.name, "${it.icon} ${it.title} (${it.year})", world.researchCost(it.year, it.cost / 50)) }
        if (opts.isEmpty()) { view.msg("Сейчас нечего исследовать — ближайшие изобретения дальше 15 лет"); return }
        val items = opts.map { "${it.second} — ${fmt(it.third)} \$" }.toTypedArray()
        show(dlg("🔬 Исследования").setItems(items) { _, k ->
            val o = opts[k]
            view.msg(world.research(o.first, o.third)?.let { "❌ $it" } ?: "🔬 Исследовано досрочно: ${o.second}. Сначала спрос будет небольшим.")
        })
    }

    fun helpDialog() {
        show(dlg("Индустрия — как играть").setMessage(
            """
            Вы — промышленник. Цель сценария: ${SCENARIOS[world.scenario].goal}.

            1. 🏗 Строить → «Добыча сырья»: ферма, лесозаготовка (рядом с лесом), шахты (на месторождениях — цветные точки на карте).
            2. Постройте завод, который перерабатывает это сырьё (например: Ферма → Мельница → Пекарня).
            3. 🏪 Поставьте Универмаг в городе.
            4. 🛣 Проложите дорогу (или 🛤 рельсы), примыкающую к зданиям.
            5. 🛤 Для поездов поставьте 🚉 станции у рельсов — поезд обслуживает здания в радиусе 2 клеток от станции.
            ↶ Кнопка «Отмена» возвращает деньги за последние постройки, дороги и транспорт (до конца месяца).
            🛣 Если между зданиями нет дороги, при создании маршрута игра предложит проложить её автоматически.
            🌾 Фермы обрабатывают поля вокруг себя (до 8 клеток, оставьте место). Зерно и хлопок дают больше урожая летом, сад плодоносит только в сентябре–октябре, животные — круглый год. Фермы нельзя ставить у самого города.
            🏪 Магазины бывают разные: продуктовый, одежда, хозтовары, игрушки, электроника, автосалон. Универмаг продаёт всё, но покупатели любят специализированные магазины. Чем больше видов магазинов, тем быстрее растёт город. Спрос зависит от сезона.
            ↺ Маршрут с остановками: при выборе транспорта нажмите «＋ Остановки» и указывайте здания по порядку.
            ⇄ Транспорт может везти обратный груз — например, сталь на автозавод, а назад автомобили на склад.
            📣 Реклама в магазине привлекает покупателей, 🔬 исследования открывают товары досрочно, 💼 конкурентов можно выкупить.
            ⚓ Порты у воды и 🛫 аэропорты работают так же (радиус 3): баржи ходят по рекам и озёрам, самолёты летят напрямую.
            📦 Склады принимают любые товары: через них удобно перегружать грузы с поездов на повозки.
            ⬆ Заводы 2×2 можно улучшать до 3 уровня (кнопка в окне здания) — производство растёт.
            6. 🚚 Маршрут: нажмите отправителя, затем получателя и купите транспорт.
            7. Горожане покупают товары в ваших магазинах. Цена растёт при дефиците и падает при избытке.

            Простой пример цепочки: 🌾 Ферма → ⚙ Мельница → 🍞 Пекарня → 🏪 Универмаг.

            Со временем изобретаются новые товары (автомобили, радио, телевизоры, компьютеры) и транспорт.
            Следите за финансами в 📊 Компания: можно взять кредит. Долгий минус на счету ведёт к банкротству.

            Управление: палец — двигать карту, щипок — масштаб. В режиме дороги/рельсов палец прокладывает путь, а карта двигается двумя пальцами.
            """.trimIndent()
        ).setPositiveButton("Начать", null))
    }

    fun onGameOver() {
        if (gameOverShown) return
        gameOverShown = true
        runOnUiThread {
            AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("💀 Банкротство")
                .setMessage(world.gameOverReason)
                .setCancelable(false)
                .setPositiveButton("Новая игра") { _, _ -> newGameDialog(first = true) }.show()
        }
    }
}
