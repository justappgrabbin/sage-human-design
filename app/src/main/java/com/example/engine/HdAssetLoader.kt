package com.example.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream

data class GateBadgeCoord(val gate: Int, val cx: Float, val cy: Float)

data class BodyGraphTemplateData(
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,
    val gateSpanPath: String,
    val gatePaths: Map<String, String>,
    val centerPaths: Map<String, String>,
    val gateBadges: Map<Int, GateBadgeCoord>,
)

data class GateMetaData(
    val gate: Int,
    val center: CenterId,
    val quarter: String,
    val name: String,
    val hexagram: String,
    val keyword: String,
)

data class ChannelMetaData(
    val id: String,
    val paddedId: String,
    val gateA: Int,
    val gateB: Int,
    val centerA: CenterId,
    val centerB: CenterId,
    val name: String,
    val circuitGroup: String,
    val subCircuit: String,
    val userLine: String,
)

data class CenterMetaData(
    val id: CenterId,
    val name: String,
    val definedTheme: String,
    val undefinedTheme: String,
)

data class TypeMetaData(
    val id: HumanDesignTypeId,
    val name: String,
    val strategy: String,
    val strategyShort: String,
    val signature: String,
    val notSelf: String,
    val aura: String,
)

data class AuthorityMetaData(
    val id: InnerAuthorityId,
    val name: String,
    val guidance: String,
)

data class DefinitionMetaData(
    val id: DefinitionId,
    val name: String,
    val note: String,
)

data class ProfileMetaData(
    val code: String,
    val name: String,
    val angle: CrossAngleId,
    val line1Theme: String,
    val line2Theme: String,
)

data class QuarterMetaData(
    val id: String,
    val name: String,
    val theme: String,
)

data class CrossMetaData(
    val rightAngle: String,
    val juxtaposition: String,
    val leftAngle: String,
)

data class HdConstantsBundle(
    val raveMandalaOrder: IntArray,
    val gatesMeta: Map<Int, GateMetaData>,
    val channels: List<ChannelMetaData>,
    val centersMeta: Map<CenterId, CenterMetaData>,
    val typeMeta: Map<HumanDesignTypeId, TypeMetaData>,
    val authorityMeta: Map<InnerAuthorityId, AuthorityMetaData>,
    val definitionMeta: Map<DefinitionId, DefinitionMetaData>,
    val profilesMeta: Map<String, ProfileMetaData>,
    val quarterMeta: Map<String, QuarterMetaData>,
    val phsColors: Map<String, List<String>>,
    val crossesBySunGate: Map<Int, CrossMetaData>,
)

data class VsopTerm(val amp: Double, val phase: Double, val freq: Double)

data class ChironTableData(
    val startMs: Long,
    val endMs: Long,
    val stepMs: Long,
    val unitsPerDeg: Int,
    val longitudes: IntArray,
)

object HdAssetLoader {
    @Volatile
    private var constantsCache: HdConstantsBundle? = null

    @Volatile
    private var templateCache: BodyGraphTemplateData? = null

    @Volatile
    private var vsopCache: Map<String, Array<Array<Array<VsopTerm>>>>? = null

    @Volatile
    private var chironCache: ChironTableData? = null

    private fun openAsset(context: Context?, assetName: String): InputStream {
        if (context != null) {
            return context.assets.open(assetName)
        }
        val candidates = listOf(
            File("app/src/main/assets/$assetName"),
            File("src/main/assets/$assetName"),
            File("../app/src/main/assets/$assetName"),
        )
        val file = candidates.firstOrNull { it.exists() }
        if (file != null) return file.inputStream()
        return HdAssetLoader::class.java.classLoader?.getResourceAsStream("assets/$assetName")
            ?: throw IllegalStateException("Unable to locate asset: $assetName")
    }

    private fun readAssetText(context: Context?, assetName: String): String =
        openAsset(context, assetName).bufferedReader().use { it.readText() }

    fun constants(context: Context? = null): HdConstantsBundle {
        constantsCache?.let { return it }
        synchronized(this) {
            constantsCache?.let { return it }
            val root = JSONObject(readAssetText(context, "hd_constants.json"))

            val mandalaJson = root.getJSONArray("raveMandalaOrder")
            val mandala = IntArray(mandalaJson.length()) { mandalaJson.getInt(it) }

            val gatesJson = root.getJSONObject("gatesMeta")
            val gatesMap = buildMap<Int, GateMetaData> {
                val keys = gatesJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = gatesJson.getJSONObject(key)
                    val gate = obj.getInt("gate")
                    put(
                        gate,
                        GateMetaData(
                            gate = gate,
                            center = CenterId.fromWire(obj.getString("center")),
                            quarter = obj.getString("quarter"),
                            name = obj.getString("name"),
                            hexagram = obj.getString("hexagram"),
                            keyword = obj.getString("keyword"),
                        )
                    )
                }
            }

            val channelsArr = root.getJSONArray("channels")
            val channels = (0 until channelsArr.length()).map { idx ->
                val obj = channelsArr.getJSONObject(idx)
                val gates = obj.getJSONArray("gates")
                val centers = obj.getJSONArray("centers")
                ChannelMetaData(
                    id = obj.getString("id"),
                    paddedId = obj.getString("paddedId"),
                    gateA = gates.getInt(0),
                    gateB = gates.getInt(1),
                    centerA = CenterId.fromWire(centers.getString(0)),
                    centerB = CenterId.fromWire(centers.getString(1)),
                    name = obj.getString("name"),
                    circuitGroup = obj.getString("circuitGroup"),
                    subCircuit = obj.getString("subCircuit"),
                    userLine = obj.getString("userLine"),
                )
            }

            val centersJson = root.getJSONObject("centersMeta")
            val centersMap = CenterId.entries.associateWith { cid ->
                val obj = centersJson.getJSONObject(cid.wireId)
                CenterMetaData(
                    id = cid,
                    name = obj.getString("name"),
                    definedTheme = obj.getString("definedTheme"),
                    undefinedTheme = obj.getString("undefinedTheme"),
                )
            }

            val typesJson = root.getJSONObject("typeMeta")
            val typeMap = HumanDesignTypeId.entries.associateWith { tid ->
                val obj = typesJson.getJSONObject(tid.wireId)
                TypeMetaData(
                    id = tid,
                    name = obj.getString("name"),
                    strategy = obj.getString("strategy"),
                    strategyShort = obj.getString("strategyShort"),
                    signature = obj.getString("signature"),
                    notSelf = obj.getString("notSelf"),
                    aura = obj.getString("aura"),
                )
            }

            val authJson = root.getJSONObject("authorityMeta")
            val authMap = InnerAuthorityId.entries.associateWith { aid ->
                val obj = authJson.getJSONObject(aid.wireId)
                AuthorityMetaData(
                    id = aid,
                    name = obj.getString("name"),
                    guidance = obj.getString("guidance"),
                )
            }

            val defJson = root.getJSONObject("definitionMeta")
            val defMap = DefinitionId.entries.associateWith { did ->
                val obj = defJson.getJSONObject(did.wireId)
                DefinitionMetaData(
                    id = did,
                    name = obj.getString("name"),
                    note = obj.getString("note"),
                )
            }

            val profilesJson = root.getJSONObject("profilesMeta")
            val profilesMap = buildMap<String, ProfileMetaData> {
                val keys = profilesJson.keys()
                while (keys.hasNext()) {
                    val code = keys.next()
                    val obj = profilesJson.getJSONObject(code)
                    val angle = CrossAngleId.entries.first { it.wireId == obj.getString("angle") }
                    put(
                        code,
                        ProfileMetaData(
                            code = code,
                            name = obj.getString("name"),
                            angle = angle,
                            line1Theme = obj.getString("line1Theme"),
                            line2Theme = obj.getString("line2Theme"),
                        )
                    )
                }
            }

            val quarterJson = root.getJSONObject("quarterMeta")
            val quarterMap = buildMap<String, QuarterMetaData> {
                val keys = quarterJson.keys()
                while (keys.hasNext()) {
                    val qid = keys.next()
                    val obj = quarterJson.getJSONObject(qid)
                    put(
                        qid,
                        QuarterMetaData(
                            id = qid,
                            name = obj.getString("name"),
                            theme = obj.getString("theme"),
                        )
                    )
                }
            }

            val phsJson = root.getJSONObject("phsColors")
            val phsMap = buildMap<String, List<String>> {
                val keys = phsJson.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val arr = phsJson.getJSONArray(k)
                    put(k, List(arr.length()) { arr.getString(it) })
                }
            }

            val crossesJson = root.getJSONObject("crossesBySunGate")
            val crossesMap = buildMap<Int, CrossMetaData> {
                val keys = crossesJson.keys()
                while (keys.hasNext()) {
                    val gStr = keys.next()
                    val obj = crossesJson.getJSONObject(gStr)
                    put(
                        gStr.toInt(),
                        CrossMetaData(
                            rightAngle = obj.getString("rightAngle"),
                            juxtaposition = obj.getString("juxtaposition"),
                            leftAngle = obj.getString("leftAngle"),
                        )
                    )
                }
            }

            val parsed = HdConstantsBundle(
                raveMandalaOrder = mandala,
                gatesMeta = gatesMap,
                channels = channels,
                centersMeta = centersMap,
                typeMeta = typeMap,
                authorityMeta = authMap,
                definitionMeta = defMap,
                profilesMeta = profilesMap,
                quarterMeta = quarterMap,
                phsColors = phsMap,
                crossesBySunGate = crossesMap,
            )
            constantsCache = parsed
            return parsed
        }
    }

    fun bodyGraphTemplate(context: Context? = null): BodyGraphTemplateData {
        templateCache?.let { return it }
        synchronized(this) {
            templateCache?.let { return it }
            val root = JSONObject(readAssetText(context, "bodygraph_template.json"))
            val gatePathsJson = root.getJSONObject("gatePaths")
            val gatePaths = buildMap<String, String> {
                val keys = gatePathsJson.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, gatePathsJson.getString(k))
                }
            }
            val centerPathsJson = root.getJSONObject("centerPaths")
            val centerPaths = buildMap<String, String> {
                val keys = centerPathsJson.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, centerPathsJson.getString(k))
                }
            }
            val badgesJson = root.getJSONObject("gateBadges")
            val badges = buildMap<Int, GateBadgeCoord> {
                val keys = badgesJson.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val obj = badgesJson.getJSONObject(k)
                    val g = k.toInt()
                    put(g, GateBadgeCoord(g, obj.getDouble("cx").toFloat(), obj.getDouble("cy").toFloat()))
                }
            }
            val parsed = BodyGraphTemplateData(
                viewBoxWidth = root.getDouble("viewBoxWidth").toFloat(),
                viewBoxHeight = root.getDouble("viewBoxHeight").toFloat(),
                gateSpanPath = root.getString("gateSpan"),
                gatePaths = gatePaths,
                centerPaths = centerPaths,
                gateBadges = badges,
            )
            templateCache = parsed
            return parsed
        }
    }

    fun vsopTables(context: Context? = null): Map<String, Array<Array<Array<VsopTerm>>>> {
        vsopCache?.let { return it }
        synchronized(this) {
            vsopCache?.let { return it }
            val root = JSONObject(readAssetText(context, "ephemeris_vsop.json"))
            val map = mutableMapOf<String, Array<Array<Array<VsopTerm>>>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val body = keys.next()
                val coordsJson = root.getJSONArray(body)
                val coords = Array(coordsJson.length()) { ci ->
                    val seriesListJson = coordsJson.getJSONArray(ci)
                    Array(seriesListJson.length()) { si ->
                        val termsJson = seriesListJson.getJSONArray(si)
                        Array(termsJson.length()) { ti ->
                            val tuple = termsJson.getJSONArray(ti)
                            VsopTerm(tuple.getDouble(0), tuple.getDouble(1), tuple.getDouble(2))
                        }
                    }
                }
                map[body] = coords
            }
            vsopCache = map
            return map
        }
    }

    fun chironTable(context: Context? = null): ChironTableData {
        chironCache?.let { return it }
        synchronized(this) {
            chironCache?.let { return it }
            val root = JSONObject(readAssetText(context, "ephemeris_chiron.json"))
            val arr: JSONArray = root.getJSONArray("longitudes")
            val lons = IntArray(arr.length()) { arr.getInt(it) }
            val parsed = ChironTableData(
                startMs = root.getLong("startMs"),
                endMs = root.getLong("endMs"),
                stepMs = root.getLong("stepMs"),
                unitsPerDeg = root.getInt("unitsPerDeg"),
                longitudes = lons,
            )
            chironCache = parsed
            return parsed
        }
    }
}
