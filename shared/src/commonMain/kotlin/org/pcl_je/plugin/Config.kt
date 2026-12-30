@file:Suppress("unused")

package org.pcl_je.plugin

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import java.math.BigDecimal
import java.nio.file.AccessDeniedException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.locks.ReentrantLock
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.isDirectory


import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import java.io.File
import java.util.UUID
import kotlin.io.path.createFile
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val gson : Gson = Gson() // 复用
private val prettyGson : Gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
private val logger: Logger = LogManager.getLogger("Core")

private const val MOVE_RETRY_LIMIT = 10
private const val MOVE_RETRY_DELAY_MS = 20L

fun json(entry: Pair<String, Any?>): JsonObject {
    logger.trace("building JSON object with key: {}", entry.first)
    return JsonObject().apply { add(entry.first, toJson(entry.second)) }
}

fun json(vararg entries: Pair<String, Any?>): JsonObject {
    logger.trace("building JSON object with keys: {}", entries.map { it.first })
    return JsonObject().apply { entries.forEach { [k, v] -> add(k, toJson(v)) } }
}

fun toJson(value: Any?): JsonElement {
    logger.trace("converting value to JSON: {}", value?.let { it::class.simpleName } ?: "null")
    return when (value) {
        null              -> JsonNull.INSTANCE
        is JsonElement    -> value
        is Boolean        -> JsonPrimitive(value)
        is Number         -> JsonPrimitive(value)          // Int/Long/Double/Float 全覆盖
        is String         -> JsonPrimitive(value)
        is Char           -> JsonPrimitive(value.toString())
        is Map<*, *>      -> JsonObject().apply {
            value.forEach { (k, v) -> add(k.toString(), toJson(v)) }
        }
        is Collection<*>  -> JsonArray().apply { value.forEach { add(toJson(it)) } }
        is Array<*>       -> JsonArray().apply { value.forEach { add(toJson(it)) } }
        is Function0<*>   -> toJson(value.invoke())
        is ConfigNode     -> value.requireJsonElement()
        else              -> gson.toJsonTree(value)        // 兜底：任意 POJO/Bean
    }
}

fun fileToJsonObject(file: File): JsonObject {
    logger.debug("reading JSON object from file: {}", file.path)
    val text = file.readText(Charsets.UTF_8)
    val element = JsonParser.parseString(text)
    if (!element.isJsonObject) {
        logger.warn("JSON root is not an object: ${file.path}")
    }
    require(element.isJsonObject) { "根节点不是 JSON 对象: ${file.path}" }
    return element.asJsonObject
}


/** 配置文件读写或路径访问失败。 */
open class ConfigException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/** 配置值类型不匹配时抛出（即示例中的 TypeError）。 */
class TypeError(message: String) : ConfigException(message)

/** 配置路径中的一段：对象键或数组下标。 */
internal sealed interface ConfigPathSegment {
    data class Key(val key: String) : ConfigPathSegment
    data class Index(val index: Int) : ConfigPathSegment
}

/**
 * 基于 JSON 文件的配置。
 *
 * 示例:
 *
 * ```kotlin
 * val config: Config = Config("config.json")
 *
 * config["test"]["a1"] = json("a" to 1, "b" to 2.1f, "c" to 2.55, "d" to "str", "e" to 12355346745L)
 *
 * config["test"]["a1"]["a"].toInt // 1
 * config["test"]["a1"]["b"].toInt // TypeError（小数不能转 Int）
 * config.toString() // {"test":{"a1":{"a":1,"b":2.1,"c":2.55,"d":"str","e":12355346745}}}
 * config.set(json("a" to 1, "b" to 2.4)) // 替换整个根对象
 * ```
 *
 * 所有写操作（[set]、[setAt]、[removeAt]、[clearAt] 等）都会在修改后自动写回文件；
 * 也可以手动调用 [save] / [reload]。
 */
class Config(val configFile: Path) {
    private val lock = ReentrantLock()
    private var root: JsonObject

    constructor(file: String) : this(Path(file))
    constructor(file: File) : this(file.toPath())

    init {
        if (configFile.exists() && configFile.isDirectory()) {
            logger.error("config path is a directory: $configFile")
            throw IllegalArgumentException("$configFile 为文件夹")
        }
        configFile.toAbsolutePath().parent?.createDirectories()
        if (configFile.exists()) {
            root = readRootFromDisk()
            logger.info("config loaded: $configFile (${root.size()} root keys)")
        } else {
            try {
                configFile.createFile()
                root = JsonObject()
                writeToFile(root)
                logger.info("config created: $configFile")
            } catch (_: FileAlreadyExistsException) {
                // 并发构造时另一个实例抢先建好了文件：按“已存在”处理，别再覆盖它。
                root = readRootFromDisk()
                logger.info("config loaded: $configFile (${root.size()} root keys)")
            }
        }
    }

    // ---------------------------------------------------------------------
    // 根对象访问
    // ---------------------------------------------------------------------

    /** 读取根对象副本。 */
    fun toJsonObject(): JsonObject {
        logger.trace("config read root: {}", configFile)
        return locked { root.deepCopy() }
    }

    val keys: Set<String>
        get() {
            logger.trace("config read root keys: {}", configFile)
            return locked { root.keySet().toSet() }
        }

    val size: Int
        get() {
            logger.trace("config read root size: {}", configFile)
            return locked { root.size() }
        }

    operator fun contains(key: String): Boolean {
        logger.trace("config check root key: {} [{}]", configFile, key)
        return locked { root.has(key) }
    }

    /** 用新的 JSON 对象替换整个根对象并保存。 */
    fun replaceRoot(value: Any?) {
        val element = toJson(value)
        val obj = element as? JsonObject
        if (obj == null) {
            logger.warn("config root replacement rejected (not a JSON object): $configFile")
            throw TypeError("TypeError: 配置根节点必须是 JSON 对象")
        }
        locked {
            root = obj
            writeToFile(root)
        }
        logger.info("config root replaced: $configFile")
    }

    /** 同 [replaceRoot]；支持 `config.set(json(...))`。 */
    fun set(value: Any?) = replaceRoot(value)

    /** 删除根对象下的一个键。 */
    fun remove(key: String): Boolean = removeAt(listOf(ConfigPathSegment.Key(key)))

    /** 清空根对象并保存。 */
    fun clear() {
        locked {
            if (root.size() == 0) {
                logger.trace("config clear skipped (already empty): {}", configFile)
                return@locked
            }
            root = JsonObject()
            writeToFile(root)
            logger.info("config cleared: $configFile")
        }
    }

    /** 重新从磁盘读取配置；文件不存在时重建为空对象。 */
    fun reload() {
        locked {
            configFile.toAbsolutePath().parent?.createDirectories()
            if (configFile.exists()) {
                root = readRootFromDisk()
            } else {
                configFile.createFile()
                root = JsonObject()
                writeToFile(root)
            }
        }
        logger.info("config reloaded: $configFile")
    }

    /** 将当前内存中的配置写回文件。 */
    fun save() {
        locked { writeToFile(root) }
        logger.info("config saved: $configFile")
    }

    // ---------------------------------------------------------------------
    // 节点访问（支持 config["a"]["b"] 与 config["a"]["b"] = ...）
    // ---------------------------------------------------------------------

    /** 取对象节点；未写入前节点可以继续向下索引。 */
    operator fun get(key: String): ConfigNode {
        val path = listOf(ConfigPathSegment.Key(key))
        logger.trace("config access node: {} {}", configFile, displayPath(path))
        return ConfigNode(this, path)
    }

    operator fun set(key: String, value: Any?) {
        setAt(listOf(ConfigPathSegment.Key(key)), value)
    }

    override fun toString(): String {
        logger.trace("config root toString: {}", configFile)
        return locked { root.toString() }
    }

    // ---------------------------------------------------------------------
    // 内部读写
    // ---------------------------------------------------------------------

    private fun <T> locked(block: () -> T): T {
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }

    private fun readRootFromDisk(): JsonObject {
        val text = configFile.toFile().readText(Charsets.UTF_8).removePrefix("\uFEFF").trim()
        if (text.isEmpty()) {
            logger.debug("config file is empty, using empty object: {}", configFile)
            return JsonObject()
        }
        val element = try {
            JsonParser.parseString(text)
        } catch (e: Exception) {
            logger.error("failed to parse config file: $configFile", e)
            throw ConfigException("配置文件不是合法 JSON: $configFile", e)
        }
        if (!element.isJsonObject) {
            logger.error("config root is not a JSON object: $configFile")
            throw ConfigException("配置文件根节点必须是 JSON 对象: $configFile")
        }
        return element.asJsonObject
    }

    private fun writeToFile(obj: JsonObject) {
        logger.debug("writing config file: {}", configFile)
        configFile.toAbsolutePath().parent?.createDirectories()
        // 临时文件名必须唯一：不同 Config 实例（或并发写）共用同一个 .tmp 时，
        // 后写者会覆盖前者的内容，移动阶段还会找不到文件。
        val tempFile = configFile.resolveSibling(
            configFile.fileName.toString() + "." + UUID.randomUUID() + ".tmp"
        )
        try {
            tempFile.toFile().writeText(prettyGson.toJson(obj), Charsets.UTF_8)
            moveIntoPlace(tempFile, configFile)
        } finally {
            Files.deleteIfExists(tempFile)
        }
        logger.debug("config file written: {}", configFile)
    }

    /**
     * 把临时文件换到目标位置。Windows 上目标文件正被另一个实例读取时，替换会抛
     * [AccessDeniedException]，短暂重试几次即可。
     */
    private fun moveIntoPlace(source: Path, target: Path) {
        var attempt = 1
        while (true) {
            try {
                try {
                    Files.move(
                        source,
                        target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                    )
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(source, target, StandardCopyOption.REPLACE_EXISTING)
                }
                return
            } catch (e: AccessDeniedException) {
                if (attempt >= MOVE_RETRY_LIMIT) throw e
                attempt++
                Thread.sleep(MOVE_RETRY_DELAY_MS)
            }
        }
    }

    internal fun resolveElement(
        path: List<ConfigPathSegment>,
        strict: Boolean = true
    ): JsonElement? {
        logger.trace("config resolve path: {} {} (strict={})", configFile, displayPath(path), strict)
        return locked {
            val element = resolveIn(root, path, strict) ?: return@locked null
            element.deepCopy()
        }
    }

    private fun resolveIn(
        start: JsonElement,
        path: List<ConfigPathSegment>,
        strict: Boolean
    ): JsonElement? {
        var current = start
        for (segment in path) {
            current = when (segment) {
                is ConfigPathSegment.Key -> {
                    val obj = current as? JsonObject
                    if (obj == null) {
                        if (strict) {
                            throw TypeError("TypeError: 配置项 ${displayPath(path)} 的上级不是 JSON 对象")
                        }
                        return null
                    }
                    obj.get(segment.key) ?: return null
                }

                is ConfigPathSegment.Index -> {
                    val arr = current as? JsonArray
                    if (arr == null) {
                        if (strict) {
                            throw TypeError("TypeError: 配置项 ${displayPath(path)} 的上级不是 JSON 数组")
                        }
                        return null
                    }
                    if (segment.index !in 0 until arr.size()) return null
                    arr.get(segment.index)
                }
            }
        }
        return current
    }

    internal fun setAt(path: List<ConfigPathSegment>, value: Any?) {
        val element = toJson(value)
        val pathText = displayPath(path)
        logger.trace("config set value: {} {} = {}", configFile, pathText, element.toString().take(256))
        locked {
            if (path.isEmpty()) {
                root = element as? JsonObject
                    ?: throw TypeError("TypeError: 配置根节点必须是 JSON 对象")
            } else {
                val last = path.last()
                val parent = ensureParent(path.dropLast(1), last, path)
                when (last) {
                    is ConfigPathSegment.Key -> {
                        val obj = parent as? JsonObject
                            ?: throw TypeError("TypeError: 配置项 ${displayPath(path)} 的父级不是 JSON 对象")
                        obj.add(last.key, element)
                    }

                    is ConfigPathSegment.Index -> {
                        val arr = parent as? JsonArray
                            ?: throw TypeError("TypeError: 配置项 ${displayPath(path)} 的父级不是 JSON 数组")
                        if (last.index < 0) {
                            throw ConfigException("配置数组下标不能为负: ${displayPath(path)}")
                        }
                        while (arr.size() < last.index) arr.add(JsonNull.INSTANCE)
                        if (last.index == arr.size()) arr.add(element) else arr.set(last.index, element)
                    }
                }
            }
            writeToFile(root)
        }
        logger.info("config set: $configFile $pathText")
    }

    /**
     * 沿着 parentPath 找到最终段的父容器，必要时按路径自动创建缺失的对象 / 数组。
     * 每一层需要创建成对象还是数组，由路径中的下一段决定（Key -> 对象，Index -> 数组）。
     */
    private fun ensureParent(
        parentPath: List<ConfigPathSegment>,
        finalSegment: ConfigPathSegment,
        fullPath: List<ConfigPathSegment>
    ): JsonElement {
        var container: JsonElement = root
        for (i in parentPath.indices) {
            val segment = parentPath[i]
            val next = if (i + 1 < parentPath.size) parentPath[i + 1] else finalSegment
            val needArray = next is ConfigPathSegment.Index
            container = when (segment) {
                is ConfigPathSegment.Key -> {
                    val obj = container as? JsonObject
                        ?: throw TypeError("TypeError: 配置项 ${displayPath(fullPath)} 的上级不是 JSON 对象")
                    val existing = obj.get(segment.key)
                    val child = containerOrNew(existing, needArray, fullPath)
                    if (existing == null) obj.add(segment.key, child)
                    child
                }

                is ConfigPathSegment.Index -> {
                    val arr = container as? JsonArray
                        ?: throw TypeError("TypeError: 配置项 ${displayPath(fullPath)} 的上级不是 JSON 数组")
                    if (segment.index < 0) {
                        throw ConfigException("配置数组下标不能为负: ${displayPath(fullPath)}")
                    }
                    while (arr.size() <= segment.index) arr.add(JsonNull.INSTANCE)
                    val existing = arr.get(segment.index)
                    val child = containerOrNew(existing, needArray, fullPath)
                    if (existing.isJsonNull) arr.set(segment.index, child)
                    child
                }
            }
        }
        return container
    }

    private fun containerOrNew(
        existing: JsonElement?,
        needArray: Boolean,
        fullPath: List<ConfigPathSegment>
    ): JsonElement = when {
        existing == null || existing.isJsonNull -> {
            logger.debug(
                "creating config {} for path: {}", if (needArray) "array" else "object", displayPath(fullPath))
            if (needArray) JsonArray() else JsonObject()
        }

        needArray && existing.isJsonArray -> existing
        !needArray && existing.isJsonObject -> existing
        else -> throw TypeError(
            "TypeError: 配置项 ${displayPath(fullPath)} 的路径类型不匹配（期望 ${if (needArray) "JSON 数组" else "JSON 对象"}）"
        )
    }

    internal fun removeAt(path: List<ConfigPathSegment>): Boolean {
        if (path.isEmpty()) return false
        return locked {
            val parent = resolveIn(root, path.dropLast(1), strict = false)
                ?: return@locked false
            val last = path.last()
            val removed = when (last) {
                is ConfigPathSegment.Key -> (parent as? JsonObject)?.remove(last.key) != null
                is ConfigPathSegment.Index -> {
                    val arr = parent as? JsonArray
                    if (arr != null && last.index in 0 until arr.size()) {
                        arr.remove(last.index)
                        true
                    } else {
                        false
                    }
                }
            }
            if (removed) {
                writeToFile(root)
                logger.info("config removed: $configFile ${displayPath(path)}")
            } else {
                logger.trace("config remove skipped (not found): {} {}", configFile, displayPath(path))
            }
            removed
        }
    }

    internal fun clearAt(path: List<ConfigPathSegment>): Boolean = locked {
        val element = resolveIn(root, path, strict = false) ?: return@locked false
        val changed = when {
            element.isJsonObject -> {
                val obj = element.asJsonObject
                val keys = obj.keySet().toList()
                keys.forEach { obj.remove(it) }
                keys.isNotEmpty()
            }

            element.isJsonArray -> {
                val arr = element.asJsonArray
                val hadElements = arr.size() > 0
                while (arr.size() > 0) arr.remove(arr.size() - 1)
                hadElements
            }

            else -> throw TypeError("TypeError: 配置项 ${displayPath(path)} 不是 JSON 对象或数组")
        }
        if (changed) {
            writeToFile(root)
            logger.info("config cleared node: $configFile ${displayPath(path)}")
        } else {
            logger.trace("config node clear skipped: {} {}", configFile, displayPath(path))
        }
        changed
    }

    internal fun displayPath(path: List<ConfigPathSegment>): String {
        if (path.isEmpty()) return "<root>"
        return buildString {
            path.forEachIndexed { index, segment ->
                when (segment) {
                    is ConfigPathSegment.Key -> {
                        if (index > 0) append('.')
                        append(segment.key)
                    }

                    is ConfigPathSegment.Index -> {
                        append('[').append(segment.index).append(']')
                    }
                }
            }
        }
    }
}

/**
 * 配置路径上的一个节点（对象键 / 数组下标 / 值）。
 *
 * 可以继续用 `node["key"]`、`node[index]` 向下访问，赋值时自动创建中间对象 / 数组，
 * 并通过 `toInt` / `toLong` / `toFloat` / `toDouble` / `toBoolean` / `toStr` 读取类型化值。
 */
class ConfigNode internal constructor(
    private val config: Config,
    internal val path: List<ConfigPathSegment>
) {
    operator fun get(key: String): ConfigNode {
        val childPath = path + ConfigPathSegment.Key(key)
        logger.trace("config access node: {} {}", config.configFile, config.displayPath(childPath))
        return ConfigNode(config, childPath)
    }

    operator fun get(index: Int): ConfigNode {
        val childPath = path + ConfigPathSegment.Index(index)
        logger.trace("config access node: {} {}", config.configFile, config.displayPath(childPath))
        return ConfigNode(config, childPath)
    }

    operator fun set(key: String, value: Any?) {
        config.setAt(path + ConfigPathSegment.Key(key), value)
    }

    operator fun set(index: Int, value: Any?) {
        config.setAt(path + ConfigPathSegment.Index(index), value)
    }

    operator fun contains(key: String): Boolean {
        val childPath = path + ConfigPathSegment.Key(key)
        val result = config.resolveElement(childPath, strict = false) != null
        logger.trace("config contains {} = {}", config.displayPath(childPath), result)
        return result
    }

    operator fun contains(index: Int): Boolean {
        val childPath = path + ConfigPathSegment.Index(index)
        val result = config.resolveElement(childPath, strict = false) != null
        logger.trace("config contains {} = {}", config.displayPath(childPath), result)
        return result
    }

    val exists: Boolean
        get() {
            val result = config.resolveElement(path, strict = false) != null
            logger.trace("config exists {} = {}", config.displayPath(path), result)
            return result
        }

    val isNull: Boolean
        get() {
            val result = config.resolveElement(path, strict = false)?.isJsonNull == true
            logger.trace("config isNull {} = {}", config.displayPath(path), result)
            return result
        }

    val isObject: Boolean
        get() {
            val result = config.resolveElement(path, strict = false)?.isJsonObject == true
            logger.trace("config isObject {} = {}", config.displayPath(path), result)
            return result
        }

    val isArray: Boolean
        get() {
            val result = config.resolveElement(path, strict = false)?.isJsonArray == true
            logger.trace("config isArray {} = {}", config.displayPath(path), result)
            return result
        }

    val isPrimitive: Boolean
        get() {
            val result = config.resolveElement(path, strict = false)?.isJsonPrimitive == true
            logger.trace("config isPrimitive {} = {}", config.displayPath(path), result)
            return result
        }

    /** 当前节点的 JSON 元素副本；不存在或路径类型不匹配时返回 null。 */
    fun toJsonElement(): JsonElement? {
        logger.trace("config read element: {}", config.displayPath(path))
        return config.resolveElement(path, strict = false)
    }

    /** 当前节点的 JSON 元素副本；不存在时抛出 [ConfigException]。 */
    fun requireJsonElement(): JsonElement {
        logger.trace("config require element: {}", config.displayPath(path))
        return config.resolveElement(path) ?: run {
            logger.debug("config key missing: {} {}", config.configFile, config.displayPath(path))
            throw ConfigException("配置项不存在: ${config.displayPath(path)}")
        }
    }

    fun toJsonObject(): JsonObject {
        logger.trace("config read object: {}", config.displayPath(path))
        return requireJsonElement() as? JsonObject
            ?: run {
                val message = "TypeError: 配置项 ${config.displayPath(path)} 不是 JSON 对象"
                logger.warn("config type mismatch: $message")
                throw TypeError(message)
            }
    }

    fun toJsonArray(): JsonArray {
        logger.trace("config read array: {}", config.displayPath(path))
        return requireJsonElement() as? JsonArray
            ?: run {
                val message = "TypeError: 配置项 ${config.displayPath(path)} 不是 JSON 数组"
                logger.warn("config type mismatch: $message")
                throw TypeError(message)
            }
    }

    val keys: Set<String>
        get() {
            logger.trace("config read keys: {}", config.displayPath(path))
            val element = config.resolveElement(path) ?: return emptySet()
            val obj = element as? JsonObject
                ?: run {
                    val message = "TypeError: 配置项 ${config.displayPath(path)} 不是 JSON 对象"
                    logger.warn("config type mismatch: $message")
                    throw TypeError(message)
                }
            return obj.keySet().toSet()
        }

    val size: Int
        get() {
            logger.trace("config read size: {}", config.displayPath(path))
            val element = config.resolveElement(path) ?: return 0
            return when {
                element.isJsonObject -> element.asJsonObject.size()
                element.isJsonArray -> element.asJsonArray.size()
                element.isJsonNull -> 0
                else -> {
                    val message = "TypeError: 配置项 ${config.displayPath(path)} 不是 JSON 对象或数组"
                    logger.warn("config type mismatch: $message")
                    throw TypeError(message)
                }
            }
        }

    fun remove(key: String): Boolean =
        config.removeAt(path + ConfigPathSegment.Key(key))

    fun remove(index: Int): Boolean =
        config.removeAt(path + ConfigPathSegment.Index(index))

    /** 清空当前节点（对象删除全部键 / 数组删除全部元素）。 */
    fun clear(): Boolean = config.clearAt(path)

    val toInt: Int
        get() {
            logger.trace("config read Int: {}", config.displayPath(path))
            val primitive = primitiveOrThrow()
            val decimal = primitive.decimalOrNull() ?: typeError("整数")
            return try {
                decimal.intValueExact()
            } catch (_: ArithmeticException) {
                typeError("可转换为 Int 的整数")
            }
        }

    val toLong: Long
        get() {
            logger.trace("config read Long: {}", config.displayPath(path))
            val primitive = primitiveOrThrow()
            val decimal = primitive.decimalOrNull() ?: typeError("整数")
            return try {
                decimal.longValueExact()
            } catch (_: ArithmeticException) {
                typeError("可转换为 Long 的整数")
            }
        }

    val toDouble: Double
        get() {
            logger.trace("config read Double: {}", config.displayPath(path))
            val primitive = primitiveOrThrow()
            if (primitive.isBoolean) typeError("数值")
            val value = primitive.asString.trim().toDoubleOrNull() ?: typeError("数值")
            if (!value.isFinite()) typeError("有限数值")
            return value
        }

    val toFloat: Float
        get() {
            logger.trace("config read Float: {}", config.displayPath(path))
            val value = toDouble
            if (value < -Float.MAX_VALUE || value > Float.MAX_VALUE) {
                typeError("可转换为 Float 的数值")
            }
            return value.toFloat()
        }

    val toBoolean: Boolean
        get() {
            logger.trace("config read Boolean: {}", config.displayPath(path))
            val primitive = primitiveOrThrow()
            if (primitive.isBoolean) return primitive.asBoolean
            if (primitive.isString) {
                return when (primitive.asString.trim().lowercase()) {
                    "true" -> true
                    "false" -> false
                    else -> typeError("布尔值")
                }
            }
            typeError("布尔值")
        }

    val toStr: String
        get() {
            logger.trace("config read String: {}", config.displayPath(path))
            return primitiveOrThrow().asString
        }

    fun toIntOrNull(): Int? = try { toInt } catch (_: ConfigException) { null }
    fun toLongOrNull(): Long? = try { toLong } catch (_: ConfigException) { null }
    fun toDoubleOrNull(): Double? = try { toDouble } catch (_: ConfigException) { null }
    fun toFloatOrNull(): Float? = try { toFloat } catch (_: ConfigException) { null }
    fun toBooleanOrNull(): Boolean? = try { toBoolean } catch (_: ConfigException) { null }
    fun toStrOrNull(): String? = try { toStr } catch (_: ConfigException) { null }

    fun toInt(default: Int): Int = toIntOrNull() ?: default
    fun toLong(default: Long): Long = toLongOrNull() ?: default
    fun toDouble(default: Double): Double = toDoubleOrNull() ?: default
    fun toFloat(default: Float): Float = toFloatOrNull() ?: default
    fun toBoolean(default: Boolean): Boolean = toBooleanOrNull() ?: default
    fun toStr(default: String): String = toStrOrNull() ?: default

    private fun primitiveOrThrow(): JsonPrimitive {
        val element = requireJsonElement()
        if (element.isJsonNull) {
            val message = "TypeError: 配置项 ${config.displayPath(path)} 为 null"
            logger.warn("config type mismatch: $message")
            throw TypeError(message)
        }
        return element as? JsonPrimitive
            ?: run {
                val message = "TypeError: 配置项 ${config.displayPath(path)} 不是基本类型"
                logger.warn("config type mismatch: $message")
                throw TypeError(message)
            }
    }

    private fun JsonPrimitive.decimalOrNull(): BigDecimal? {
        if (isBoolean) return null
        return asString.trim().toBigDecimalOrNull()
    }

    private fun typeError(expected: String): Nothing {
        val message = "TypeError: 配置项 ${config.displayPath(path)} 不是$expected"
        logger.warn("config type mismatch: $message")
        throw TypeError(message)
    }

    override fun toString(): String {
        logger.trace("config node toString: {}", config.displayPath(path))
        return toJsonElement()?.toString() ?: "null"
    }
}