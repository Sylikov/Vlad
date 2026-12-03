package com.vlad.industry

import org.junit.Assert.assertTrue
import org.junit.Test

class SimTest {
    private fun free(w: World, t: BType, near: Pair<Int, Int>? = null): Pair<Int, Int> {
        val cands = (0 until N * N).map { it % N to it / N }.filter { w.canPlace(t, it.first, it.second) == null }
        return if (near == null) cands.first() else cands.minBy { Math.abs(it.first - near.first) + Math.abs(it.second - near.second) }
    }
    private fun roadAround(w: World, x: Int, y: Int) {
        for (d in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) w.buildNet(x + d.first, y + d.second, ROAD)
    }
    private fun roadLine(w: World, a: Pair<Int, Int>, b: Pair<Int, Int>) {
        var x = a.first; var y = a.second
        while (x != b.first || y != b.second) {
            if (x != b.first) x += if (b.first > x) 1 else -1 else y += if (b.second > y) 1 else -1
            if (w.bld[w.idx(x, y)] == -1 && w.house[w.idx(x, y)] == -1) w.buildNet(x, y, ROAD)
        }
    }

    @Test
    fun chainSells() {
        val w = World(); w.generate(); w.money = 10_000_000
        val city = w.cities[0]
        val shopP = free(w, BType.SHOP, city.cx to city.cy); val shop = w.place(BType.SHOP, shopP.first, shopP.second)
        val bakP = free(w, BType.BAKERY, city.cx + 5 to city.cy + 5); val bak = w.place(BType.BAKERY, bakP.first, bakP.second)
        val millP = free(w, BType.MILL, bakP.first + 2 to bakP.second); val mill = w.place(BType.MILL, millP.first, millP.second)
        val farmP = free(w, BType.FARM, millP.first + 2 to millP.second); val farm = w.place(BType.FARM, farmP.first, farmP.second)
        for (b in listOf(shop, bak, mill, farm)) roadAround(w, b.x, b.y)
        roadLine(w, farmP.first + 1 to farmP.second, millP.first + 1 to millP.second)
        roadLine(w, millP.first + 1 to millP.second, bakP.first + 1 to bakP.second)
        roadLine(w, bakP.first + 1 to bakP.second, city.cx to city.cy)
        roadLine(w, shopP.first + 1 to shopP.second, city.cx to city.cy)
        repeat(3) { w.addVehicle(VType.CART, farm, mill); w.addVehicle(VType.CART, mill, bak); w.addVehicle(VType.CART, bak, shop) }
        val m0 = w.money
        repeat(360 * 5 * 10) { w.update(0.1) }
        println("delta=${w.money-m0} pop=${city.pop} year=${w.year()} money=${w.money} sold=${city.soldLast.sum()} player=${city.playerSoldLast[Good.BREAD.ordinal]} veh=${w.vehicles.map { it.delivered }}")
        println(w.messages.map { it.first })
        assertTrue(w.vehicles.all { it.delivered > 0 })
    }
}
