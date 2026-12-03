package com.vlad.industry

/** One tutorial step: text, toolbar button to highlight, tile to highlight, completion check. */
class TutStep(
    val text: String,
    val tool: Tool? = null,
    val target: (World) -> Pair<Int, Int>? = { null }, // tile index + footprint size
    val tap: Boolean = false,
    val done: (World) -> Boolean = { false },
)

object Tutorial {
    private val sites = HashMap<BType, Int>()

    private fun home(w: World) = w.cities[0]

    /** Suggested free site for a building near the first city (cached while still valid). */
    fun site(w: World, t: BType): Pair<Int, Int>? {
        sites[t]?.let { if (w.canPlace(t, it % N, it / N) == null) return it to t.size }
        val c = home(w)
        val (nx, ny) = when (t) {
            BType.FARM -> c.cx + 11 to c.cy + 2
            BType.MILL -> c.cx + 8 to c.cy + 2
            BType.BAKERY -> c.cx + 5 to c.cy + 2
            else -> c.cx + 1 to c.cy + 1
        }
        val s = w.findSite(t, nx, ny, if (t.kind == Kind.SHOP) 6 else 12) ?: return null
        val i = w.idx(s.first, s.second)
        sites[t] = i
        return i to t.size
    }

    private fun has(w: World, t: BType) = w.buildings.any { it.owner == 0 && it.type == t }
    private fun route(w: World, a: BType, b: BType) = w.vehicles.any { it.from.type == a && it.to.type == b }
    private fun bldTile(w: World, t: BType) = w.buildings.firstOrNull { it.owner == 0 && it.type == t }?.let { w.idx(it.x, it.y) to it.size }

    fun reset() = sites.clear()

    val steps = listOf(
        TutStep("👋 Добро пожаловать! Вы — владелец молодой промышленной компании. Построим первую цепочку: 🌾 зерно → ⚙ мука → 🍞 хлеб → 🏪 магазин в городе.\nНажмите на эту подсказку, чтобы продолжить.", tap = true),
        TutStep("🌾 Шаг 1/8. Нажмите «🏗 Строить» → «Фермы и сады» → «Ферма». Ферма обрабатывает поля вокруг, поэтому оставьте рядом свободное место.. Потом нажмите на подсвеченное место (можно любое свободное) — появится зелёный предпросмотр — и нажмите ещё раз, чтобы построить.",
            Tool.BUILD, { site(it, BType.FARM) }, done = { has(it, BType.FARM) }),
        TutStep("⚙ Шаг 2/8. Мельница превращает зерно в муку. «🏗 Строить» → «Перерабатывающие заводы» → «Мельница». Лучше ставить рядом с фермой.",
            Tool.BUILD, { site(it, BType.MILL) }, done = { has(it, BType.MILL) }),
        TutStep("🍞 Шаг 3/8. Пекарня делает хлеб из муки. «🏗 Строить» → «Заводы потребительских товаров» → «Пекарня».",
            Tool.BUILD, { site(it, BType.BAKERY) }, done = { has(it, BType.BAKERY) }),
        TutStep("🏪 Шаг 4/8. Горожане покупают товары только в магазинах. «🏗 Строить» → «Магазины» → «Продуктовый магазин» — там продаётся хлеб. Ставить нужно в городе, рядом с домами.",
            Tool.BUILD, { site(it, BType.FOOD_SHOP) }, done = { w -> w.buildings.any { it.owner == 0 && it.type.kind == Kind.SHOP && Good.BREAD in it.type.sells } }),
        TutStep("🚚 Шаг 5/8. Нужен транспорт. Нажмите «🚚 Маршрут», затем ферму, затем мельницу и выберите «Конная повозка». Если дороги нет — игра предложит проложить её сама.",
            Tool.ROUTE, { bldTile(it, BType.FARM) }, done = { route(it, BType.FARM, BType.MILL) }),
        TutStep("🚚 Шаг 6/8. Так же создайте маршрут: мельница → пекарня.",
            Tool.ROUTE, { bldTile(it, BType.MILL) }, done = { route(it, BType.MILL, BType.BAKERY) }),
        TutStep("🚚 Шаг 7/8. И последний маршрут: пекарня → магазин. Хлеб поедет в город!",
            Tool.ROUTE, { bldTile(it, BType.BAKERY) }, done = { w -> w.vehicles.any { it.from.type == BType.BAKERY && it.to.type.kind == Kind.SHOP } }),
        TutStep("⏩ Шаг 8/8. Нажмите «Скорость», чтобы ускорить время. Повозки повезут грузы, а горожане начнут покупать хлеб — над магазином появится «+\$». Ждём первую продажу…",
            Tool.SPEED, { w -> w.buildings.firstOrNull { it.owner == 0 && it.type.kind == Kind.SHOP }?.let { w.idx(it.x, it.y) to 1 } }, done = { it.fin[F_SALES] > 0 || it.finLast[F_SALES] > 0 }),
        TutStep("🎉 Первая выручка! Дальше:\n• добавляйте повозки на загруженные маршруты (окно здания → «Транспорт»);\n• значки над зданиями: ❗ не хватает сырья, 📦 склад полон, ❓ нет маршрута;\n• улучшайте заводы ★, стройте новые цепочки, следите за 📊 Компания.\nНажмите, чтобы завершить обучение.", tap = true),
    )
}
