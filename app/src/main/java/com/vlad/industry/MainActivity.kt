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
        world = try {
            if (saveFile.exists()) Save.fromJson(saveFile.readText()).also { it.notify("Игра загружена") } else newWorld()
        } catch (e: Exception) { N = 56; newWorld() }
        view = GameView(this)
        setContentView(view)
        hideBars()
        if (world.day == 0 && world.buildings.isEmpty()) newGameDialog(first = true)
    }

    private fun newWorld() = World().also { it.generate() }

    private fun newWorld(sc: Int, size: Int, cities: Int, ai: Int, year: Int, money: Long): World {
        N = size
        val w = World()
        w.scenario = sc; w.startYear = year; w.money = money
        w.generate(cities, ai)
        for (co in w.companies) co.money = maxOf(250_000L, money * 3 / 2)
        w.notify("🎯 Цель: ${SCENARIOS[sc].goal}")
        return w
    }

    fun newGameDialog(first: Boolean = false) {
        val items = SCENARIOS.map { "${it.title}\n    ${it.desc}\n    🎯 ${it.goal}" }.toTypedArray()
        show(dlg(if (first) "Индустрия — выберите сценарий" else "Новая игра").setItems(items) { _, k ->
            if (k == 0) customDialog() else {
                val sc = SCENARIOS[k]
                val ai = if (k == 4) 4 else 3
                start(newWorld(k, 56, if (k == 3) 8 else 6, ai, sc.year, sc.money))
            }
        }.also { if (!first) it.setNegativeButton("Отмена", null) })
    }

    private fun customDialog() {
        val sizes = intArrayOf(40, 56, 72); val sizeN = arrayOf("Маленькая 40×40 (4 города)", "Средняя 56×56 (6 городов)", "Большая 72×72 (9 городов)")
        val cityN = intArrayOf(4, 6, 9)
        show(dlg("Размер карты").setItems(sizeN) { _, s ->
            val ais = arrayOf("Без конкурентов", "1 конкурент", "2 конкурента", "3 конкурента", "4 конкурента", "5 конкурентов")
            show(dlg("Конкуренты").setItems(ais) { _, a ->
                val years = intArrayOf(1900, 1930, 1960); val money = longArrayOf(150_000, 400_000, 1_500_000)
                val yn = arrayOf("1900 — эпоха пара (150 000 \$)", "1930 — эпоха моторов (400 000 \$)", "1960 — эпоха электроники (1 500 000 \$)")
                show(dlg("Стартовый год").setItems(yn) { _, y -> start(newWorld(0, sizes[s], cityN[s], a, years[y], money[y])) })
            })
        })
    }

    private fun start(w: World) {
        world = w
        view.world = w
        view.tool = Tool.INFO; view.routeFrom = null; view.placeType = null
        view.centerOn(N / 2f, N / 2f)
        gameOverShown = false
        save()
        if (w.buildings.none { it.owner == 0 }) view.post { helpDialog() }
    }

    @Suppress("DEPRECATION")
    private fun hideBars() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) hideBars() }

    override fun onPause() {
        super.onPause()
        save()
    }

    private fun save() {
        try { saveFile.writeText(Save.toJson(world)) } catch (_: Exception) {}
    }

    private fun show(b: AlertDialog.Builder) {
        world.paused = true
        b.setOnDismissListener { world.paused = false; hideBars() }
        b.show()
    }

    private fun dlg(title: String) = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle(title)

    // --------------------------------------------------------------- menus
    fun buildMenu() {
        val y = world.year()
        val types = BType.entries.filter { it.year <= y }
        val groups = listOf(Kind.RAW to "Добыча сырья", Kind.FACTORY to "Заводы", Kind.SHOP to "Торговля")
        val labels = arrayOf("⛏ Добыча сырья", "🏭 Перерабатывающие заводы", "🛍 Заводы потребительских товаров", "🏪 Торговля", "🚉 Логистика: склады, станции, порты, аэропорты")
        show(dlg("Строительство").setItems(labels) { _, which ->
            val list = when (which) {
                0 -> types.filter { it.kind == Kind.RAW }
                1 -> types.filter { it.kind == Kind.FACTORY && it.output?.consumer == false }
                2 -> types.filter { it.kind == Kind.FACTORY && it.output?.consumer == true }
                3 -> types.filter { it.kind == Kind.SHOP }
                else -> types.filter { it.kind == Kind.WAREHOUSE || it.isHub }
            }
            pickBuilding(list)
        })
        groups.size
    }

    private fun pickBuilding(list: List<BType>) {
        val items = list.map { t ->
            val where = when (t.need) {
                Need.FOREST_ADJ -> " [у леса]"; Need.ORE -> " [на руде]"; Need.COAL -> " [на угле]"
                Need.SAND -> " [на песке]"; Need.OIL -> " [на нефти]"; Need.NEAR_CITY -> " [в городе]"; Need.RAIL_ADJ -> " [у рельсов]"; else -> ""
            }
            "${t.icon} ${t.title} ${t.size}×${t.size} — ${fmt(t.cost)} \$$where\n    ${t.recipe()}\n    содержание ${fmt(t.upkeep)} \$/мес"
        }.toTypedArray()
        show(dlg("Выберите здание").setItems(items) { _, w ->
            view.placeType = list[w]; view.tool = Tool.BUILD; view.routeFrom = null
        })
    }

    fun pickGood(from: Building, to: Building) {
        val goods = Good.entries.filter { world.accepts(to, it) && it.year <= world.year() }.sortedByDescending { from.stock[it.ordinal] }
        if (goods.isEmpty()) { view.msg("❌ ${to.type.title} ничего не принимает"); return }
        val items = goods.map { "${it.icon} ${it.title} (на складе ${from.stock[it.ordinal]})" }.toTypedArray()
        show(dlg("Какой товар возить?").setItems(items) { _, k -> vehicleDialog(from, to, goods[k]) }
            .setNegativeButton("Отмена") { _, _ -> view.routeFrom = null })
    }

    fun vehicleDialog(from: Building, to: Building, g: Good) {
        val list = VType.entries.filter { it.year <= world.year() }
        val items = list.map { v ->
            "${v.icon} ${v.title} — ${fmt(v.cost)} \$\n    ${v.netName}, груз ${v.cap}, скорость ${v.speed}, ${v.upkeep} \$/мес"
        }.toTypedArray()
        show(dlg("Транспорт: ${g.icon} ${g.title}\n${from.type.title} → ${to.type.title}").setItems(items) { _, w ->
            val err = world.addVehicle(list[w], from, to, g)
            if (err != null) view.msg("❌ $err") else { view.msg("✅ Маршрут создан: ${list[w].title}"); view.routeFrom = null }
        }.setNegativeButton("Отмена") { _, _ -> view.routeFrom = null })
    }

    fun buildingDialog(b: Building) {
        val w = world
        val sb = StringBuilder()
        if (b.owner > 0) {
            val co = w.companies[b.owner - 1]
            sb.append("Принадлежит конкуренту: ${co.name}\n\nТоргует: ${co.goods.joinToString { it.icon + " " + it.title }}")
            show(dlg("${b.type.icon} ${b.type.title}").setMessage(sb).setPositiveButton("OK", null)); return
        }
        sb.append(b.type.recipe()).append("\n\n")
        when (b.type.kind) {
            Kind.SHOP -> {
                val city = if (b.city >= 0) w.cities[b.city] else null
                sb.append("Город: ${city?.name ?: "—"}\nВыручка за прошлый месяц: ${fmt(b.revLast)} \$\nВ этом месяце: ${fmt(b.revMonth)} \$\n\nСклад:\n")
                var any = false
                for (g in Good.entries) if (b.stock[g.ordinal] > 0) {
                    any = true
                    sb.append("  ${g.icon} ${g.title}: ${b.stock[g.ordinal]} шт. по ${city?.price(g) ?: g.base} \$\n")
                }
                if (!any) sb.append("  пусто — привезите товары маршрутом с завода\n")
            }
            Kind.WAREHOUSE -> {
                sb.append("Склад:\n")
                var any = false
                for (g in Good.entries) if (b.stock[g.ordinal] > 0) { any = true; sb.append("  ${g.icon} ${g.title}: ${b.stock[g.ordinal]}/$WH_CAP\n") }
                if (!any) sb.append("  пусто\n")
            }
            Kind.STATION, Kind.PORT, Kind.AIRPORT -> {
                val served = w.buildings.filter { it.owner == 0 && it !== b && it.dist(b.x, b.y) <= b.type.hubRadius }
                sb.append("Обслуживает здания:\n")
                for (s in served) sb.append("  ${s.type.icon} ${s.type.title}\n")
                if (served.isEmpty()) sb.append("  нет зданий рядом\n")
            }
            else -> {
                if (b.size > 1) sb.append("Уровень: ${b.level}/$MAX_LEVEL (производство ×${b.level})\n")
                if (b.type.kind != Kind.SHOP && w.stationsFor(b).isNotEmpty()) sb.append("🚉 Есть ж/д станция рядом\n")
                sb.append("Произведено за прошлый месяц: ${b.producedLast}\n")
                if (b.idleReason.isNotEmpty()) sb.append("Простой: ${b.idleReason}\n")
                sb.append("\nСклад:\n")
                for (inp in b.type.inputs) sb.append("  вход ${inp.g.icon} ${inp.g.title}: ${b.stock[inp.g.ordinal]}/${b.capFor(inp.g)}\n")
                b.type.output?.let { sb.append("  выход ${it.icon} ${it.title}: ${b.stock[it.ordinal]}/${b.capFor(it)}\n") }
            }
        }
        val vs = w.vehicles.filter { it.from === b || it.to === b }
        sb.append("\nТранспорт (${vs.size}):\n")
        for (v in vs) sb.append("  ${v.describe()}${if (v.stuck) " ⚠ нет пути" else ""}, перевезено ${v.delivered}\n")
        sb.append("\nСодержание: ${fmt(b.type.upkeep * b.level)} \$/мес")
        val d = dlg("${b.type.icon} ${b.type.title}").setMessage(sb)
        if (b.size > 1 && b.level < MAX_LEVEL) d.setPositiveButton("Улучшить ★ (${fmt(b.type.upgradeCost(b.level))} \$)") { _, _ ->
            val err = w.upgrade(b); view.msg(err?.let { "❌ $it" } ?: "⬆ ${b.type.title}: уровень ${b.level}")
        } else d.setPositiveButton("OK", null)
        d
            .setNegativeButton("Снести") { _, _ -> demolishDialog(b) }
        if (vs.isNotEmpty()) d.setNeutralButton("Транспорт") { _, _ -> vehicleList(vs) }
        show(d)
    }

    private fun vehicleList(vs: List<Vehicle>) {
        if (vs.isEmpty()) { view.msg("Транспорта нет"); return }
        val items = vs.map { v ->
            val st = when { v.stuck -> "⚠ нет пути"; v.state == VState.LOAD -> "погрузка"; v.state == VState.UNLOAD -> "разгрузка"; v.state == VState.GO -> "везёт ${v.cargo}"; else -> "возвращается" }
            "${v.describe()}\n    $st, перевезено ${v.delivered}"
        }.toTypedArray()
        show(dlg("Транспорт").setItems(items) { _, k ->
            val v = vs[k]
            show(dlg(v.describe()).setMessage("Вместимость ${v.type.cap}, скорость ${v.type.speed}, содержание ${v.type.upkeep} \$/мес.\nПеревезено всего: ${v.delivered}")
                .setPositiveButton("Купить ещё такой (${fmt(v.type.cost)} \$)") { _, _ ->
                    val err = world.addVehicle(v.type, v.from, v.to, v.good); view.msg(err?.let { "❌ $it" } ?: "✅ Куплен ${v.type.title}")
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
        val sb = StringBuilder("Население: ${fmt(c.pop)}\n\nТовар — цена — спрос/мес — продано всего / вами за прошлый месяц\n\n")
        for (g in Good.entries) if (g.consumer && g.year <= world.year()) {
            val m = c.priceMult[g.ordinal]
            val trend = if (m > 1.15) "↑" else if (m < 0.85) "↓" else ""
            sb.append("${g.icon} ${g.title}: ${c.price(g)} \$$trend — ${c.monthlyDemand(g).toInt()} — ${c.soldLast[g.ordinal]} / ${c.playerSoldLast[g.ordinal]}\n")
        }
        val shops = world.buildings.filter { it.type.kind == Kind.SHOP && it.city == world.cities.indexOf(c) }
        sb.append("\nМагазины: ваши ${shops.count { it.owner == 0 }}, конкурентов ${shops.count { it.owner > 0 }}")
        sb.append("\n\nГород растёт быстрее, если в нём продаётся больше разных товаров.")
        show(dlg("🏙 ${c.name}").setMessage(sb).setPositiveButton("OK", null))
    }

    fun companyMenu() {
        val items = arrayOf("📊 Финансовый отчёт", "📈 Графики и статистика", "🏦 Взять кредит 50 000 \$", "💸 Погасить кредит 50 000 \$", "🏆 Рейтинг компаний",
            "🚚 Весь транспорт", "💡 Технологии и изобретения", "❓ Справка", "💾 Сохранить", "🆕 Новая игра")
        show(dlg("Компания").setItems(items) { _, k ->
            when (k) {
                0 -> financeDialog()
                1 -> statsDialog()
                2 -> {
                    if (world.loan + 50_000 > world.maxLoan) view.msg("❌ Банк отказал: лимит ${fmt(world.maxLoan)} \$")
                    else { world.loan += 50_000; world.money += 50_000; view.msg("🏦 Получен кредит 50 000 \$ (6% годовых)") }
                }
                3 -> {
                    val v = minOf(50_000L, world.loan)
                    if (v <= 0) view.msg("Кредита нет") else if (world.money < v) view.msg("❌ Недостаточно денег")
                    else { world.loan -= v; world.money -= v; view.msg("Погашено ${fmt(v)} \$") }
                }
                4 -> ratingDialog()
                5 -> vehicleList(world.vehicles.toList())
                6 -> techDialog()
                7 -> helpDialog()
                8 -> { save(); view.msg("💾 Сохранено") }
                9 -> show(dlg("Начать новую игру?").setMessage("Текущий прогресс будет потерян.")
                    .setPositiveButton("Да") { _, _ -> newGameDialog() }.setNegativeButton("Нет", null))
            }
        })
    }

    private fun restart() {
        world = newWorld()
        view.world = world
        view.tool = Tool.INFO; view.routeFrom = null; view.placeType = null
        view.centerOn(N / 2f, N / 2f)
        gameOverShown = false
        save()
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
        val items = arrayOf("💰 Деньги и стоимость компании", "📊 Прибыль по месяцам", "🛒 Выручка от продаж", "🍞 Ваши продажи по товарам (прошлый месяц)", "🏙 Население городов", "🏭 Выпуск ваших заводов (прошлый месяц)")
        show(dlg("📈 Графики").setItems(items) { _, k ->
            val w = world
            val chart = when (k) {
                0 -> ChartView(this, listOf(Series("Деньги", Color.rgb(255, 202, 40), w.histMoney), Series("Капитал", Color.rgb(102, 187, 106), w.histValue)))
                1 -> ChartView(this, listOf(Series("Прибыль", Color.rgb(66, 165, 245), w.histProfit)))
                2 -> ChartView(this, listOf(Series("Выручка", Color.rgb(239, 83, 80), w.histSales)))
                3 -> {
                    val gs = Good.entries.filter { it.consumer && it.year <= w.year() }
                    ChartView(this, listOf(Series("", Color.rgb(255, 167, 38), gs.map { g -> w.cities.sumOf { it.playerSoldLast[g.ordinal] }.toLong() })), gs.map { "${it.icon} ${it.title}" }, true)
                }
                4 -> ChartView(this, listOf(Series("", Color.rgb(171, 71, 188), w.cities.map { it.pop.toLong() })), w.cities.map { it.name }, true)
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
        for (k in world.companies.indices) rows.add(world.companies[k].name to world.aiValue(k))
        rows.sortByDescending { it.second }
        val sb = StringBuilder()
        for ((i, r) in rows.withIndex()) sb.append("${i + 1}. ${r.first} — ${fmt(r.second)} \$\n")
        sb.append("\nКонкуренты открывают магазины в городах и отбирают у вас покупателей.")
        show(dlg("🏆 Рейтинг").setMessage(sb).setPositiveButton("OK", null))
    }

    private fun techDialog() {
        val y = world.year()
        val sb = StringBuilder("Доступные товары:\n")
        for (g in Good.entries.filter { it.year <= y }) sb.append("${g.icon} ${g.title}  ")
        sb.append("\n\nБудущие изобретения:\n")
        for (g in Good.entries.filter { it.year > y }) sb.append("${g.year}: ${g.icon} ${g.title}\n")
        for (v in VType.entries.filter { it.year > y }) sb.append("${v.year}: ${v.icon} ${v.title}\n")
        show(dlg("💡 Технологии").setMessage(sb).setPositiveButton("OK", null))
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
