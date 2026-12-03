package com.vlad.industry

import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimTest {
    private fun free(w: World, t: BType, near: Pair<Int, Int>): Building {
        val c = (0 until N * N).map { it % N to it / N }.filter { w.canPlace(t, it.first, it.second) == null }
            .minBy { Math.abs(it.first - near.first) + Math.abs(it.second - near.second) }
        return w.place(t, c.first, c.second)
    }
    private fun line(w: World, a: Pair<Int, Int>, b: Pair<Int, Int>, bit: Int) {
        var x = a.first; var y = a.second
        val prev = HashSet<Int>()
        while (true) {
            if (!w.inMap(x, y)) break
            val i = w.idx(x, y)
            if (w.bld[i] == -1 && w.house[i] == -1) w.buildNet(x, y, bit)
            if (x == b.first && y == b.second) break
            if (x != b.first) x += if (b.first > x) 1 else -1 else y += if (b.second > y) 1 else -1
            if (!prev.add(i)) break
        }
    }
    private fun ring(w: World, b: Building, bit: Int) = b.perimeter().forEach { w.buildNet(it.first, it.second, bit) }

    @Test
    fun chainSells() {
        val w = World(); w.generate(); w.money = 10_000_000
        val city = w.cities[0]
        val shop = free(w, BType.SHOP, city.cx to city.cy)
        val bak = free(w, BType.BAKERY, city.cx + 6 to city.cy + 6)
        val mill = free(w, BType.MILL, bak.x + 4 to bak.y)
        val farm = free(w, BType.FARM, mill.x + 4 to mill.y)
        fun connect(a: Building, b: Building) { if (w.findPath(a, b, ROAD) == null) assertNull(w.buildRoadTiles(w.planRoad(a, b)!!.first)) }
        connect(farm, mill); connect(mill, bak); connect(bak, shop)
        assertNull(w.upgrade(farm))
        repeat(3) { assertNull(w.addVehicle(VType.CART, farm, mill)); w.addVehicle(VType.CART, mill, bak); w.addVehicle(VType.CART, bak, shop) }
        // rail: second farm far away -> station -> train -> warehouse next to mill
        val farm2 = free(w, BType.FARM, farm.x + 12 to farm.y)
        val wh = free(w, BType.WAREHOUSE, mill.x to mill.y + 4)
        fun station(b: Building): Building {
            for (d in 1..3) for (sy in b.y - d..b.y + b.size - 1 + d) for (sx in b.x - d..b.x + b.size - 1 + d) {
                if (b.dist(sx, sy) > 2 || !w.inMap(sx + 1, sy)) continue
                val ok = { i: Int -> w.bld[i] == -1 && w.house[i] == -1 && w.field[i] == -1 && w.terrain[i] == T_GRASS && w.net[i] == 0 }
                if (!ok(w.idx(sx, sy)) || !ok(w.idx(sx + 1, sy))) continue
                w.buildNet(sx + 1, sy, RAIL)
                if (w.canPlace(BType.STATION, sx, sy) == null) return w.place(BType.STATION, sx, sy)
            }
            throw org.junit.AssumptionViolatedException("no station site on this random map")
        }
        val stA = station(farm2); val stB = station(wh)
        line(w, stA.x + 1 to stA.y, stB.x + 1 to stB.y, RAIL)
        println("stations ${stA.x},${stA.y} ${stB.x},${stB.y}")
        println(w.addVehicle(VType.STEAM, farm2, wh))
        connect(wh, mill)
        println(w.addVehicle(VType.CART, wh, mill, Good.GRAIN))
        val m0 = w.money
        repeat(360 * 5 * 10) { w.update(0.1) }
        println("delta=${w.money - m0} pop=${city.pop} year=${w.year()} sold=${city.playerSoldLast[Good.BREAD.ordinal]} veh=${w.vehicles.map { it.type.name + ":" + it.delivered }} hist=${w.histValue.size}")
        assertTrue(w.vehicles.take(9).count { it.delivered > 0 } >= 7)
    }

    @Test
    fun aiAndShips() {
        N = 56
        val w = World(); w.generate(6, 3); w.money = 10_000_000
        repeat(360 * 10 * 10) { w.update(0.1) }
        for ((k, co) in w.companies.withIndex())
            println("${co.name}: money=${co.money} goods=${co.goods} blds=${w.buildings.count { it.owner == k + 1 }} veh=${w.vehicles.count { it.owner == k + 1 }} delivered=${w.vehicles.filter { it.owner == k + 1 }.sumOf { it.delivered }} value=${w.aiValue(k)}")
        println("sold total=${w.cities.sumOf { it.soldLast.sum() }}")
        assertTrue(w.buildings.any { it.owner > 0 && it.type.kind == Kind.FACTORY })
        // ships: two ports on the river, farm near each
        val water = (0 until N * N).filter { w.terrain[it] == T_WATER && it / N in 8 until N - 8 }
        fun portNear(i: Int): Building? = w.findSite(BType.PORT, i % N, i / N, 4)?.let { w.place(BType.PORT, it.first, it.second) }
        val pA = portNear(water.first())?: return; val pB = portNear(water.last())?: return
        val farm = (w.findSite(BType.FARM, pA.x, pA.y, 3) ?: return).let { w.place(BType.FARM, it.first, it.second) }
        val wh = (w.findSite(BType.WAREHOUSE, pB.x, pB.y, 3) ?: return).let { w.place(BType.WAREHOUSE, it.first, it.second) }
        val err = w.addVehicle(VType.BARGE, farm, wh)
        println("barge: $err ports ${pA.x},${pA.y} ${pB.x},${pB.y}")
        if (err == null) { repeat(600) { w.update(0.1) }; println("barge delivered ${w.vehicles.last().delivered}") }
        for (s in SCENARIOS) println(s.title + " " + s.check(w))
    }

    @Test
    fun v04Features() {
        N = 56
        val w = World(); w.generate(6, 3); w.money = 5_000_000
        val city = w.cities[0]
        val steelSite = w.findSite(BType.STEEL_MILL, city.cx + 8, city.cy + 8)!!
        val steel = w.place(BType.STEEL_MILL, steelSite.first, steelSite.second)
        val tool = w.findSite(BType.TOOL_F, city.cx - 8, city.cy - 8)!!.let { w.place(BType.TOOL_F, it.first, it.second) }
        val wh = w.findSite(BType.WAREHOUSE, steel.x + 4, steel.y)!!.let { w.place(BType.WAREHOUSE, it.first, it.second) }
        val plan = w.planRoad(steel, wh)!!
        println("plan tiles=${plan.first.size} cost=${plan.second}")
        assertNull(w.buildRoadTiles(plan.first))
        assertTrue(w.findPath(steel, wh, ROAD) != null)
        // undo road
        val m = w.money; w.undoLast(); assertTrue(w.money > m); assertTrue(w.findPath(steel, wh, ROAD) == null)
        assertNull(w.buildRoadTiles(w.planRoad(steel, wh)!!.first))
        // back cargo: steel -> warehouse, back ore from warehouse
        wh.stock[Good.ORE.ordinal] = 100
        steel.stock[Good.STEEL.ordinal] = 50
        println("back opts=${w.backOptions(steel, wh)}")
        assertNull(w.addVehicle(VType.CART, steel, wh, Good.STEEL, Good.ORE))
        repeat(400) { w.update(0.1) }
        val v = w.vehicles.last()
        println("delivered=${v.delivered} whSteel=${wh.stock[Good.STEEL.ordinal]} whOre=${wh.stock[Good.ORE.ordinal]}")
        assertTrue(wh.stock[Good.ORE.ordinal] < 100)
        // research
        assertNull(w.research("CAR", w.researchCost(1925, 1100))); assertTrue(w.typeAvail(BType.CAR_F))
        // buyout
        repeat(360 * 3 * 10) { w.update(0.1) }
        val n = w.buildings.count { it.owner == 1 }
        println("ai1 blds=$n price=${w.buyoutPrice(0)} era bike=${w.eraMult[Good.BICYCLE.ordinal]}")
        assertNull(w.buyout(0)); assertTrue(w.buildings.none { it.owner == 1 })
        println("houses=${w.house.count { it == 0 }} pop=${city.pop} hist=${city.histPop.size}")
    }

    @Test
    fun tutorialFlow() {
        N = 56
        val w = World(); w.difficulty = 0; w.generate(6, 2); w.tutStep = 1
        Tutorial.reset()
        val order = listOf(BType.FARM, BType.MILL, BType.BAKERY, BType.FOOD_SHOP)
        val built = HashMap<BType, Building>()
        for (t in order) {
            val (i, _) = Tutorial.site(w, t)!!
            built[t] = w.place(t, i % N, i / N)
            assertTrue(Tutorial.steps[w.tutStep].done(w)); w.tutStep++
        }
        for ((a, b) in listOf(BType.FARM to BType.MILL, BType.MILL to BType.BAKERY, BType.BAKERY to BType.FOOD_SHOP)) {
            val from = built[a]!!; val to = built[b]!!
            if (w.findPath(from, to, ROAD) == null) assertNull(w.buildRoadTiles(w.planRoad(from, to)!!.first))
            assertNull(w.addVehicle(VType.CART, from, to))
            assertTrue(Tutorial.steps[w.tutStep].done(w)); w.tutStep++
        }
        var days = 0
        while (!Tutorial.steps[w.tutStep].done(w) && days < 400) { repeat(10) { w.update(0.1) }; days++ }
        println("tutorial: first sale after $days days, money=${w.money}, ai buildings=${w.buildings.count { it.owner > 0 }}")
        assertTrue(days < 400)
    }

    @Test
    fun multiStopAndFarms() {
        N = 56
        val w = World(); w.generate(6, 0); w.money = 5_000_000
        val c = w.cities[0]
        fun put(t: BType, x: Int, y: Int) = w.findSite(t, x, y)!!.let { w.place(t, it.first, it.second) }
        val farm = put(BType.FARM, c.cx + 9, c.cy)
        println("farm fields=${farm.fields}")
        assertTrue(farm.fields > 0)
        val mill = put(BType.MILL, c.cx + 6, c.cy + 5)
        val wh = put(BType.WAREHOUSE, c.cx + 5, c.cy - 5)
        val shop = put(BType.FOOD_SHOP, c.cx + 1, c.cy + 1)
        val bak = put(BType.BAKERY, c.cx - 6, c.cy + 5)
        // 4-stop loop: farm(load grain) -> mill(load flour) -> bakery(load bread) -> shop
        val stops = listOf(Stop(farm, Good.GRAIN), Stop(mill, Good.FLOUR), Stop(bak, Good.BREAD), Stop(shop, null))
        for (i in stops.indices) { val a = stops[i].b; val b = stops[(i + 1) % stops.size].b
            if (w.findPath(a, b, ROAD) == null) assertNull(w.buildRoadTiles(w.planRoad(a, b)!!.first)) }
        repeat(2) { assertNull(w.addRoute(VType.CART, stops)) }
        repeat(360 * 10) { w.update(0.1) }
        for (st in stops) println("  stop ${st.b.type.title}: " + Good.entries.filter { st.b.stock[it.ordinal] > 0 }.joinToString { it.name + "=" + st.b.stock[it.ordinal] })
        println("  state=" + w.vehicles.map { v -> "cur=${v.cur} moving=${v.moving} stuck=${v.stuck} wait=${v.wait.toInt()} p=${v.p.toInt()}/${v.path.size}" })
        println("  holds=" + w.vehicles.map { v -> Good.entries.filter { v.hold[it.ordinal] > 0 }.joinToString { it.name + "=" + v.hold[it.ordinal] } })
        println("multistop delivered=${w.vehicles.map { it.delivered }} soldBread=${w.cities.sumOf { it.playerSoldLast[Good.BREAD.ordinal] }} shopStock=${shop.stock[Good.BREAD.ordinal]}")
        assertTrue(w.vehicles.all { it.delivered > 0 })
        assertTrue(w.accepts(shop, Good.BREAD) && !w.accepts(shop, Good.CAR))
        // orchard: only harvests in Sep-Oct
        val orch = put(BType.ORCHARD, c.cx - 10, c.cy - 8)
        w.day = 360 * 2 + 30 * 3
        repeat(30 * 10) { w.update(0.1) }
        println("orchard in April: ${orch.stock[Good.FRUIT.ordinal]}")
        assertTrue(orch.stock[Good.FRUIT.ordinal] == 0)
        w.day = 360 * 2 + 30 * 8
        repeat(30 * 10) { w.update(0.1) }
        println("orchard in September: ${orch.stock[Good.FRUIT.ordinal]}")
        assertTrue(orch.stock[Good.FRUIT.ordinal] > 0)
        assertTrue(w.canPlace(BType.DAIRY_FARM, c.cx + 2, c.cy + 2) != null)
    }
}
