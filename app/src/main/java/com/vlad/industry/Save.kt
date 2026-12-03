package com.vlad.industry

import org.json.JSONArray
import org.json.JSONObject

object Save {
    private fun ints(a: IntArray) = a.joinToString(",")
    private fun parseInts(s: String, into: IntArray) {
        val p = s.split(","); for (i in 0 until minOf(into.size, p.size)) into[i] = p[i].toInt()
    }

    fun toJson(w: World): String {
        val o = JSONObject()
        o.put("v", 3); o.put("n", N); o.put("sy", w.startYear); o.put("sc", w.scenario); o.put("tut", w.tutStep); o.put("dif", w.difficulty)
        o.put("terrain", ints(w.terrain)); o.put("deposit", ints(w.deposit)); o.put("rich", ints(w.rich))
        o.put("net", ints(w.net)); o.put("house", ints(w.house))
        o.put("money", w.money); o.put("loan", w.loan); o.put("day", w.day)
        o.put("nextId", w.nextId); o.put("won", w.won); o.put("redFlags", w.redFlags)
        o.put("finLast", JSONArray(w.finLast.toList()))
        val cs = JSONArray()
        for (c in w.cities) {
            val j = JSONObject()
            j.put("name", c.name); j.put("x", c.cx); j.put("y", c.cy); j.put("pop", c.pop)
            j.put("pm", JSONArray(c.priceMult.toList())); j.put("hp", JSONArray(c.histPop))
            j.put("sl", JSONArray(c.soldLast.toList())); j.put("psl", JSONArray(c.playerSoldLast.toList()))
            cs.put(j)
        }
        o.put("cities", cs)
        val bs = JSONArray()
        for (b in w.buildings) {
            val j = JSONObject()
            j.put("id", b.id); j.put("t", b.type.name); j.put("x", b.x); j.put("y", b.y); j.put("o", b.owner)
            j.put("lv", b.level); j.put("ad", b.ad); if (b.type.kind == Kind.SHOP) j.put("pm", ints(IntArray(b.pm.size) { (b.pm[it] * 100).toInt() })); j.put("p", b.progress); j.put("s", ints(b.stock)); j.put("rl", b.revLast); j.put("pl", b.producedLast)
            bs.put(j)
        }
        o.put("buildings", bs)
        val vs = JSONArray()
        for (v in w.vehicles) {
            val j = JSONObject()
            j.put("id", v.id); j.put("t", v.type.name)
            j.put("st", JSONArray(v.stops.map { s -> JSONArray(listOf(s.b.id, s.load?.name ?: "")) }))
            j.put("hold", ints(v.hold))
            j.put("d", v.delivered)
            vs.put(j)
        }
        o.put("vehicles", vs)
        val co = JSONArray()
        for (c in w.companies) {
            val j = JSONObject()
            j.put("name", c.name); j.put("color", c.color); j.put("money", c.money); j.put("pl", c.profitLast)
            j.put("goods", JSONArray(c.goods.map { it.name }))
            j.put("acq", c.acquired); j.put("inv", ints(c.inv)); j.put("base", c.base); j.put("tgt", c.target?.name ?: "")
            co.put(j)
        }
        o.put("companies", co)
        o.put("res", JSONArray(w.researched.toList()))
        o.put("hm", JSONArray(w.histMoney)); o.put("hv", JSONArray(w.histValue))
        o.put("hp", JSONArray(w.histProfit)); o.put("hs", JSONArray(w.histSales))
        return o.toString()
    }

    fun fromJson(s: String): World {
        val o = JSONObject(s)
        if (o.optInt("v") < 2) throw IllegalStateException("old save")
        N = o.optInt("n", 56)
        val w = World()
        w.startYear = o.optInt("sy", 1900); w.scenario = o.optInt("sc", 0)
        w.tutStep = o.optInt("tut", -1); w.difficulty = o.optInt("dif", 1)
        o.optJSONArray("res")?.let { a -> for (i in 0 until a.length()) w.researched.add(a.getString(i)) }
        for ((k, l) in listOf("hm" to w.histMoney, "hv" to w.histValue, "hp" to w.histProfit, "hs" to w.histSales))
            o.optJSONArray(k)?.let { a -> for (i in 0 until a.length()) l.add(a.getLong(i)) }
        parseInts(o.getString("terrain"), w.terrain); parseInts(o.getString("deposit"), w.deposit); if (o.has("rich")) parseInts(o.getString("rich"), w.rich)
        parseInts(o.getString("net"), w.net); parseInts(o.getString("house"), w.house)
        w.money = o.getLong("money"); w.loan = o.getLong("loan"); w.day = o.getInt("day")
        w.nextId = o.getInt("nextId"); w.won = o.optBoolean("won"); w.redFlags = o.optInt("redFlags")
        o.optJSONArray("finLast")?.let { a -> for (i in 0 until a.length()) w.finLast[i] = a.getLong(i) }
        val cs = o.getJSONArray("cities")
        for (i in 0 until cs.length()) {
            val j = cs.getJSONObject(i)
            val c = City(j.getString("name"), j.getInt("x"), j.getInt("y"), j.getInt("pop"))
            j.optJSONArray("hp")?.let { a -> for (k in 0 until a.length()) c.histPop.add(a.getLong(k)) }
            val pm = j.getJSONArray("pm"); for (k in 0 until minOf(pm.length(), c.priceMult.size)) c.priceMult[k] = pm.getDouble(k)
            val sl = j.getJSONArray("sl"); for (k in 0 until minOf(sl.length(), c.soldLast.size)) c.soldLast[k] = sl.getInt(k)
            val psl = j.getJSONArray("psl"); for (k in 0 until minOf(psl.length(), c.playerSoldLast.size)) c.playerSoldLast[k] = psl.getInt(k)
            w.cities.add(c)
        }
        val bs = o.getJSONArray("buildings")
        for (i in 0 until bs.length()) {
            val j = bs.getJSONObject(i)
            val b = Building(j.getInt("id"), BType.valueOf(j.getString("t")), j.getInt("x"), j.getInt("y"), j.getInt("o"))
            b.level = j.optInt("lv", 1); b.ad = j.optInt("ad"); if (j.has("pm")) { val a = IntArray(b.pm.size) { 100 }; parseInts(j.getString("pm"), a); for (k in a.indices) b.pm[k] = a[k] / 100.0 }; b.progress = j.getInt("p"); parseInts(j.getString("s"), b.stock)
            b.revLast = j.optLong("rl"); b.producedLast = j.optInt("pl")
            if (b.type.kind == Kind.SHOP) b.city = w.cityNear(b.x, b.y)
            w.buildings.add(b); w.bById[b.id] = b; for ((tx, ty) in b.tiles()) w.bld[w.idx(tx, ty)] = b.id
        }
        val vs = o.getJSONArray("vehicles")
        for (i in 0 until vs.length()) {
            val j = vs.getJSONObject(i)
            val vt = VType.valueOf(j.getString("t"))
            val stops = ArrayList<Stop>()
            val sa = j.optJSONArray("st")
            if (sa != null) {
                for (k in 0 until sa.length()) {
                    val e = sa.getJSONArray(k)
                    val b = w.bById[e.getInt(0)] ?: continue
                    stops.add(Stop(b, e.getString(1).takeIf { it.isNotEmpty() }?.let { Good.valueOf(it) }))
                }
            } else {
                val f = w.bById[j.getInt("f")] ?: continue
                val t = w.bById[j.getInt("to")] ?: continue
                stops.add(Stop(f, Good.valueOf(j.getString("g"))))
                stops.add(Stop(t, j.optString("bg").takeIf { it.isNotEmpty() }?.let { Good.valueOf(it) }))
            }
            if (stops.size < 2) continue
            val v = Vehicle(j.getInt("id"), vt, stops)
            j.optString("hold").takeIf { it.isNotEmpty() }?.let { parseInts(it, v.hold) }
            v.delivered = j.optInt("d")
            w.vehicles.add(v)
        }
        val co = o.getJSONArray("companies")
        for (i in 0 until co.length()) {
            val j = co.getJSONObject(i)
            val c = Company(j.getString("name"), j.getInt("color"))
            c.money = j.getLong("money"); c.profitLast = j.optLong("pl")
            j.optString("inv").takeIf { it.isNotEmpty() }?.let { parseInts(it, c.inv) }
            c.acquired = j.optBoolean("acq"); c.base = j.optInt("base"); c.target = j.optString("tgt").takeIf { it.isNotEmpty() }?.let { Good.valueOf(it) }
            val g = j.getJSONArray("goods"); for (k in 0 until g.length()) c.goods.add(Good.valueOf(g.getString(k)))
            w.companies.add(c)
        }
        for (b in w.buildings) w.claimFields(b)
        w.updateEra()
        return w
    }
}
