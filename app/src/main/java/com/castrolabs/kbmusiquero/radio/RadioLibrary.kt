package com.castrolabs.kbmusiquero.radio

import org.json.JSONArray
import org.json.JSONObject

/**
 * Estado persistente del modo radio (inmutable; cada operación devuelve una copia).
 *  - [memories]: 20 posiciones (banco A = 1..10, banco B = 11..20) con el id de la emisora o null.
 *  - [favorites]: orden manual; [groups] agrupa favoritas por nombre de grupo.
 *  - [deletedFactory]: ids de fábrica que el usuario borró: una actualización del catálogo NO los resucita.
 */
data class RadioLibrary(
    val schema: Int = SCHEMA,
    val catalogVersion: Int = 0,
    val stations: List<Station> = emptyList(),
    val memories: List<String?> = List(MEMORIES) { null },
    val favorites: List<String> = emptyList(),
    val groups: Map<String, String> = emptyMap(),
    val recents: List<String> = emptyList(),
    val deletedFactory: Set<String> = emptySet(),
    val lastStationId: String? = null,
) {
    fun byId(id: String?): Station? = id?.let { i -> stations.firstOrNull { it.id == i } }
    fun isFavorite(id: String) = id in favorites
    fun memoryOf(id: String): Int? = memories.indexOf(id).takeIf { it >= 0 }?.plus(1)

    // ---------- Emisoras ----------
    /** Agrega o actualiza. Si la URL ya existe en otra emisora, devuelve la existente sin duplicar. */
    fun upsert(s: Station): RadioLibrary {
        val i = stations.indexOfFirst { it.id == s.id }
        if (i >= 0) return copy(stations = stations.toMutableList().also { it[i] = s })
        if (findDuplicate(s) != null) return this
        return copy(stations = stations + s)
    }

    fun findDuplicate(s: Station): Station? {
        val key = UrlSafety.dedupKey(s.url)
        return stations.firstOrNull { it.id == s.id || UrlSafety.dedupKey(it.url) == key ||
            (s.rbUuid != null && it.rbUuid == s.rbUuid) }
    }

    /** Edición del usuario: marca la emisora como personalizada para que el catálogo no la pise. */
    fun edit(s: Station): RadioLibrary = upsert(s.copy(customized = true))

    fun delete(id: String): RadioLibrary {
        val s = byId(id) ?: return this
        return copy(
            stations = stations.filterNot { it.id == id },
            memories = memories.map { if (it == id) null else it },
            favorites = favorites - id, groups = groups - id, recents = recents - id,
            deletedFactory = if (s.source == StationSource.FACTORY) deletedFactory + id else deletedFactory,
            lastStationId = lastStationId.takeIf { it != id },
        )
    }

    fun markVerified(id: String, ok: Boolean, now: Long): RadioLibrary {
        val s = byId(id) ?: return this
        if (!ok) return this // un fallo puntual no borra una verificación anterior; se informa en la UI
        return upsert(s.copy(verified = true, lastOkAt = now))
    }

    // ---------- Memorias ----------
    fun assignMemory(slot: Int, id: String?): RadioLibrary {
        if (slot !in 1..MEMORIES) return this
        if (id != null && byId(id) == null) return this
        return copy(memories = memories.toMutableList().also { it[slot - 1] = id })
    }
    fun clearMemory(slot: Int) = assignMemory(slot, null)
    fun moveMemory(from: Int, to: Int): RadioLibrary {
        if (from !in 1..MEMORIES || to !in 1..MEMORIES || from == to) return this
        val m = memories.toMutableList(); val a = m[from - 1]; m[from - 1] = m[to - 1]; m[to - 1] = a
        return copy(memories = m)
    }

    // ---------- Favoritas ----------
    fun toggleFavorite(id: String): RadioLibrary =
        if (id in favorites) copy(favorites = favorites - id, groups = groups - id)
        else if (byId(id) != null) copy(favorites = favorites + id) else this
    fun moveFavorite(from: Int, to: Int): RadioLibrary {
        if (from !in favorites.indices || to !in favorites.indices) return this
        val f = favorites.toMutableList(); f.add(to, f.removeAt(from)); return copy(favorites = f)
    }
    fun setGroup(id: String, group: String?): RadioLibrary =
        if (group.isNullOrBlank()) copy(groups = groups - id) else copy(groups = groups + (id to group.trim().take(30)))

    // ---------- Recientes ----------
    fun played(id: String): RadioLibrary =
        copy(recents = (listOf(id) + (recents - id)).take(MAX_RECENTS), lastStationId = id)

    // ---------- Navegación por banda (el dial solo recorre emisoras reales) ----------
    fun bandStations(band: Band): List<Station> = stations.filter { it.band == band }
        .sortedWith(compareBy<Station>({ it.freqValue ?: Double.MAX_VALUE }, { it.name.lowercase() }))

    fun step(currentId: String?, band: Band, delta: Int): Station? {
        val list = bandStations(band)
        if (list.isEmpty()) return null
        val i = list.indexOfFirst { it.id == currentId }
        val n = list.size
        return list[(((if (i < 0) (if (delta > 0) -1 else 0) else i) + delta) % n + n) % n]
    }

    /** Emisoras que coinciden con una frecuencia escrita por el usuario ("99,9" ≈ "99.9"). Puede haber varias. */
    fun byFrequency(band: Band, text: String): List<Station> {
        val v = text.replace(',', '.').trim().toDoubleOrNull() ?: return emptyList()
        return bandStations(band).filter { s -> s.freqValue?.let { kotlin.math.abs(it - v) < 0.051 } == true }
    }

    // ---------- Serialización ----------
    fun toJson(): String = JSONObject().apply {
        put("schema", schema); put("catalogVersion", catalogVersion)
        put("stations", Station.listToJson(stations))
        put("memories", JSONArray().apply { memories.forEach { put(it ?: JSONObject.NULL) } })
        put("favorites", JSONArray(favorites))
        put("groups", JSONObject().apply { groups.forEach { (k, v) -> put(k, v) } })
        put("recents", JSONArray(recents))
        put("deletedFactory", JSONArray(deletedFactory.toList()))
        lastStationId?.let { put("lastStationId", it) }
    }.toString()

    companion object {
        const val SCHEMA = 1
        const val MEMORIES = 20
        const val MAX_RECENTS = 30
        const val MAX_STATIONS = 2000

        /** Lee y migra. Un JSON dañado devuelve null (el repositorio conserva una copia y arranca del catálogo). */
        fun fromJson(json: String): RadioLibrary? = runCatching {
            val o = JSONObject(json)
            val arr = o.optJSONArray("stations") ?: JSONArray()
            val seen = HashSet<String>()
            val stations = (0 until minOf(arr.length(), MAX_STATIONS)).mapNotNull { i ->
                arr.optJSONObject(i)?.let { Station.fromJson(it) }?.takeIf { seen.add(it.id) }
            }
            val ids = stations.map { it.id }.toSet()
            fun strList(k: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).ifBlank { null } } } ?: emptyList()
            val memArr = o.optJSONArray("memories")
            val mem = List(MEMORIES) { i -> memArr?.takeIf { i < it.length() && !it.isNull(i) }?.optString(i)?.takeIf { it in ids } }
            val g = o.optJSONObject("groups")
            RadioLibrary(
                schema = SCHEMA, // migraciones futuras: leer o.optInt("schema") y transformar aquí
                catalogVersion = o.optInt("catalogVersion", 0),
                stations = stations, memories = mem,
                favorites = strList("favorites").filter { it in ids }.distinct(),
                groups = g?.keys()?.asSequence()?.filter { it in ids }?.associateWith { g.optString(it) } ?: emptyMap(),
                recents = strList("recents").filter { it in ids }.distinct().take(MAX_RECENTS),
                deletedFactory = strList("deletedFactory").toSet(),
                lastStationId = o.optString("lastStationId").takeIf { it in ids },
            )
        }.getOrNull()

        /**
         * Fusión del catálogo de fábrica con la biblioteca del usuario:
         *  - instalación nueva: todas las emisoras + memorias 1..20 preasignadas;
         *  - actualización: agrega SOLO las emisoras nuevas que no existían, no resucita las borradas,
         *    no pisa las personalizadas, no duplica por URL; las de fábrica sin cambios del usuario se actualizan;
         *  - las memorias del usuario nunca se tocan (solo se llenan posiciones vacías en la primera instalación).
         */
        fun mergeCatalog(lib: RadioLibrary?, cat: FactoryCatalog, now: Long = 0): RadioLibrary {
            if (lib == null) {
                val st = cat.stations.map { it.copy(createdAt = now) }
                val mem = List(MEMORIES) { i -> cat.memories[i + 1]?.takeIf { id -> st.any { it.id == id } } }
                return RadioLibrary(catalogVersion = cat.version, stations = st, memories = mem)
            }
            if (cat.version <= lib.catalogVersion) return lib
            var out: RadioLibrary = lib
            for (f in cat.stations) {
                if (f.id in lib.deletedFactory) continue
                val cur = lib.byId(f.id)
                out = when {
                    cur == null -> if (out.findDuplicate(f) == null) out.copy(stations = out.stations + f.copy(createdAt = now)) else out
                    cur.customized -> out
                    else -> out.upsert(f.copy(verified = cur.verified, lastOkAt = cur.lastOkAt, createdAt = cur.createdAt))
                }
            }
            return out.copy(catalogVersion = cat.version)
        }

        /** Acción explícita del usuario ("Restaurar emisoras de fábrica"): vuelve a agregar las borradas. */
        fun restoreFactory(lib: RadioLibrary, cat: FactoryCatalog, now: Long = 0): RadioLibrary {
            var out = lib.copy(deletedFactory = emptySet())
            for (f in cat.stations) if (out.byId(f.id) == null && out.findDuplicate(f) == null) out = out.copy(stations = out.stations + f.copy(createdAt = now))
            return out
        }
    }
}
