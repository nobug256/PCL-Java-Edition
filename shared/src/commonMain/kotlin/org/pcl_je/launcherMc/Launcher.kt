package org.pcl_je.launcherMc

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.zip.ZipFile

private val logger: Logger = LogManager.getLogger("Core")
private val gson: Gson = Gson()
private val prettyGson: Gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()

/** 版本设置里没有指定 Java 时使用的可执行文件名（依赖 PATH）。 */
const val DEFAULT_JAVA_EXECUTABLE: String = "java"

/** 版本设置文件名，位于 `versions/<版本名>/` 下。 */
const val VERSION_SETTINGS_FILE_NAME: String = "settings.json"

/**
 * 微软登录使用的 Azure 应用（公共客户端）ID。
 *
 * 申请方式：https://portal.azure.com → Microsoft Entra ID → 应用注册 → 新注册，
 * 平台选「移动和桌面应用程序」，勾选「允许公共客户端流」，
 * 然后把「应用程序(客户端) ID」填到下面。
 */
const val MICROSOFT_CLIENT_ID: String = "REPLACE_WITH_YOUR_AZURE_CLIENT_ID"


// ======================================================================
// 一、底层阻塞式启动
// ======================================================================

/**
 * 阻塞式启动 Minecraft Java 版。
 */
fun launchMc(
    // ===== Java 运行时 =====
    javaExecutable: String = "java",
    javaHome: String? = null,

    // ===== JVM 内存 =====
    minMemoryMb: Int = 1024,
    maxMemoryMb: Int = 4096,

    // ===== JVM 性能 / GC =====
    useG1GC: Boolean = true,
    gcThreads: Int? = null,
    extraJvmArgs: List<String> = emptyList(),

    // ===== 原生库与系统属性 =====
    nativesDirectory: File,
    jnaTmpDir: File? = null,
    lwjglExtractPath: File? = null,
    nettyWorkDir: File? = null,
    extraSystemProperties: Map<String, String> = emptyMap(),

    // ===== 类路径与主类 =====
    classpath: List<File>,
    mainClass: String = "net.minecraft.client.main.Main",

    // ===== 游戏目录 =====
    gameDirectory: File,
    assetsDirectory: File,
    assetsIndex: String? = null,

    // ===== 认证与身份 =====
    username: String,
    versionName: String,
    uuid: String,
    accessToken: String,
    userType: String = "msa",
    userProperties: String? = null,

    // ===== 窗口与显示 =====
    width: Int? = null,
    height: Int? = null,
    fullscreen: Boolean = false,
    demoMode: Boolean = false,

    // ===== 快速游玩 / 服务器 =====
    quickPlaySingleplayer: String? = null,
    quickPlayMultiplayer: String? = null,
    quickPlayRealms: String? = null,
    serverAddress: String? = null,
    serverPort: Int? = null,

    // ===== 高级游戏参数 =====
    javaAgents: List<File> = emptyList(),
    extraGameArgs: List<String> = emptyList(),

    // ===== 进程控制 =====
    workingDirectory: File? = null,
    redirectErrorStream: Boolean = true,
    inheritIO: Boolean = false,
    environment: Map<String, String> = emptyMap(),
    timeout: Long? = null,
    timeoutUnit: TimeUnit = TimeUnit.MILLISECONDS,
    destroyOnTimeout: Boolean = true,
    skipGameArgs: Boolean = false
): Int {

    logger.info(
        "启动 Minecraft 进程 username=" + username +
            "，version=" + versionName +
            "，mainClass=" + mainClass +
            "，javaExecutable=" + javaExecutable +
            "，javaHome=" + (javaHome ?: "<null>") +
            "，gameDir=" + gameDirectory.absolutePath +
            "，memory=" + minMemoryMb + "-" + maxMemoryMb + "MB" +
            "，useG1GC=" + useG1GC +
            "，fullscreen=" + fullscreen +
            "，demoMode=" + demoMode
    )
    logger.trace(
        "launchMc 参数 classpathEntries=" + classpath.size +
            "，javaAgents=" + javaAgents.size +
            "，extraJvmArgs=" + extraJvmArgs.size +
            "，extraGameArgs=" + extraGameArgs.size +
            "，timeout=" + timeout + " " + timeoutUnit +
            "，destroyOnTimeout=" + destroyOnTimeout +
            "，inheritIO=" + inheritIO +
            "，skipGameArgs=" + skipGameArgs
    )

    // ---------- 1. 解析 java 可执行文件 ----------
    val javaPath: String = if (javaHome != null) {
        val exe = if (currentOsName() == "windows") "java.exe" else "java"
        File(File(javaHome, "bin"), exe).absolutePath
    } else {
        javaExecutable
    }
    logger.debug("解析 java 可执行文件 javaPath=" + javaPath + "，javaHome=" + (javaHome ?: "<null>"))

    // ---------- 2. 构建 JVM 参数 ----------
    val jvmArgs = mutableListOf<String>()
    jvmArgs += "-Xms${minMemoryMb}m"
    jvmArgs += "-Xmx${maxMemoryMb}m"
    if (useG1GC) jvmArgs += "-XX:+UseG1GC"
    gcThreads?.let { jvmArgs += "-XX:ParallelGCThreads=$it" }

    // 原生库路径（java.library.path 给 JNI 用，org.lwjgl.librarypath 给 LWJGL 优先使用）
    jvmArgs += "-Djava.library.path=${nativesDirectory.absolutePath}"
    jvmArgs += "-Dorg.lwjgl.librarypath=${nativesDirectory.absolutePath}"
    jnaTmpDir?.let { jvmArgs += "-Djna.tmpdir=${it.absolutePath}" }
    lwjglExtractPath?.let {
        jvmArgs += "-Dorg.lwjgl.system.SharedLibraryExtractPath=${it.absolutePath}"
    }
    nettyWorkDir?.let { jvmArgs += "-Dio.netty.native.workdir=${it.absolutePath}" }
    extraSystemProperties.forEach { (k, v) -> jvmArgs += "-D$k=$v" }

    // Java Agent
    javaAgents.forEach { jvmArgs += "-javaagent:${it.absolutePath}" }

    // 额外 JVM 参数
    jvmArgs += extraJvmArgs

    // ---------- 3. 类路径 ----------
    val classpathString = classpath.joinToString(File.pathSeparator) { it.absolutePath }
    jvmArgs += "-cp"
    jvmArgs += classpathString
    logger.trace("JVM 类路径已组装，条目数=" + classpath.size)

    // ---------- 4. 主类 ----------
    jvmArgs += mainClass

    // ---------- 5. 游戏参数 ----------
    val gameArgs = mutableListOf<String>()

    if (!skipGameArgs) {
        gameArgs += "--username"; gameArgs += username
        gameArgs += "--version"; gameArgs += versionName
        gameArgs += "--gameDir"; gameArgs += gameDirectory.absolutePath
        gameArgs += "--assetsDir"; gameArgs += assetsDirectory.absolutePath
        assetsIndex?.let { gameArgs += "--assetsIndex"; gameArgs += it }

        gameArgs += "--uuid"; gameArgs += uuid
        gameArgs += "--accessToken"; gameArgs += accessToken
        gameArgs += "--userType"; gameArgs += userType
        userProperties?.let { gameArgs += "--userProperties"; gameArgs += it }

        width?.let { gameArgs += "--width"; gameArgs += it.toString() }
        height?.let { gameArgs += "--height"; gameArgs += it.toString() }
        if (fullscreen) gameArgs += "--fullscreen"
        if (demoMode) gameArgs += "--demo"

        quickPlaySingleplayer?.let {
            gameArgs += "--quickPlaySingleplayer"; gameArgs += it
        }
        quickPlayMultiplayer?.let {
            gameArgs += "--quickPlayMultiplayer"; gameArgs += it
        }
        quickPlayRealms?.let {
            gameArgs += "--quickPlayRealms"; gameArgs += it
        }

        serverAddress?.let { gameArgs += "--server"; gameArgs += it }
        serverPort?.let { gameArgs += "--port"; gameArgs += it.toString() }
    }

    gameArgs += extraGameArgs

    // ---------- 6. 组装完整命令 ----------
    val command = mutableListOf(javaPath)
    command += jvmArgs
    command += gameArgs
    logger.trace("完整启动命令已组装，参数总数=" + command.size + "，gameArgCount=" + gameArgs.size)

    // ---------- 7. 启动进程 ----------
    val pb = ProcessBuilder(command)
    pb.directory(workingDirectory ?: gameDirectory)

    if (inheritIO) {
        pb.inheritIO()
    } else {
        pb.redirectErrorStream(redirectErrorStream)
    }

    if (environment.isNotEmpty()) {
        pb.environment().putAll(environment)
    }

    val process = pb.start()
    logger.info(
        "Minecraft 进程已启动 workingDirectory=" + (workingDirectory ?: gameDirectory).absolutePath +
            "，inheritIO=" + inheritIO +
            "，redirectErrorStream=" + redirectErrorStream
    )

    // ---------- 8. 阻塞等待 ----------
    val exitCode: Int = if (timeout != null) {
        logger.debug("等待 Minecraft 进程结束，超时=" + timeout + " " + timeoutUnit)
        val finished = process.waitFor(timeout, timeoutUnit)
        if (!finished) {
            logger.warn(
                "Minecraft 进程等待超时 timeout=" + timeout + " " + timeoutUnit +
                    "，destroyOnTimeout=" + destroyOnTimeout
            )
            if (destroyOnTimeout) {
                process.destroyForcibly()
            }
            process.waitFor()
        } else {
            process.exitValue()
        }
    } else {
        process.waitFor()
    }

    logger.info("Minecraft 进程已退出 exitCode=" + exitCode + "，version=" + versionName)
    return exitCode
}


// ======================================================================
// 二、版本 JSON 数据模型与平台判断
// ======================================================================

data class Rule(
    val action: String = "allow",
    val os: OsRule? = null,
    val features: Map<String, Boolean>? = null
)

data class OsRule(
    val name: String? = null,
    val arch: String? = null,
    val version: String? = null
)

private fun currentOsName(): String {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val name = when {
        os.contains("win") -> "windows"
        os.contains("mac") || os.contains("darwin") -> "osx"
        os.contains("linux") -> "linux"
        else -> "unknown"
    }
    logger.trace("判定当前操作系统 os=" + os + " -> " + name)
    return name
}

private fun currentArch(): String {
    val arch = System.getProperty("os.arch").orEmpty().lowercase()
    val normalized = when (arch) {
        "amd64", "x86_64" -> "x86_64"
        "x86", "i386", "i486", "i586", "i686" -> "x86"
        "aarch64", "arm64" -> "arm64"
        else -> arch
    }
    logger.trace("判定当前 CPU 架构 arch=" + arch + " -> " + normalized)
    return normalized
}

// ======================================================================
// 三、JSON 小工具
// ======================================================================

private fun JsonObject.str(key: String): String? =
    get(key)?.takeIf { it.isJsonPrimitive }?.asString

private fun JsonObject.optInt(key: String): Int? =
    get(key)?.takeIf { it.isJsonPrimitive }?.let { runCatching { it.asInt }.getOrNull() }

private fun JsonObject.optLong(key: String): Long? =
    get(key)?.takeIf { it.isJsonPrimitive }?.let { runCatching { it.asLong }.getOrNull() }

private fun JsonObject.optBool(key: String): Boolean? =
    get(key)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive?.takeIf { it.isBoolean }?.asBoolean

private fun JsonObject.optStringList(key: String): List<String> {
    val el = get(key) ?: return emptyList()
    if (!el.isJsonArray) return emptyList()
    return el.asJsonArray.mapNotNull { e -> e.takeIf { it.isJsonPrimitive }?.asString }
}

private fun readVersionJsonFile(jsonFile: File): JsonObject {
    val element = JsonParser.parseString(jsonFile.readText(Charsets.UTF_8))
    if (!element.isJsonObject) {
        throw IOException("版本 JSON 根节点不是对象: ${jsonFile.absolutePath}")
    }
    return element.asJsonObject
}

// ======================================================================
// 四、版本列表扫描（识别可启动文件夹）
// ======================================================================

/**
 * 一个 `versions/` 下的版本文件夹。
 *
 * 可启动的判定：文件夹名即版本 id，且文件夹内同时存在 [id].json 与 [id].jar。
 */
data class VersionInfo(
    val id: String,
    val dir: File,
    val jsonFile: File,
    val jarFile: File,
    /** 是否可启动：json 存在且可解析 + jar 存在。 */
    val launchable: Boolean,
    val type: String? = null,
    val inheritsFrom: String? = null,
    val mainClass: String? = null,
    val lastModified: Long = 0L,
    /** 是否像 PCL 一样做了版本隔离（版本文件夹内存在 mods/saves/options.txt 等）。 */
    val isolatedGameDir: Boolean = false
)

/** 判断单个文件夹是否为可启动版本文件夹（需要 xxx.json 与 xxx.jar，xxx = 文件夹名）。 */
fun isLaunchableVersionDir(dir: File): Boolean {
    if (!dir.isDirectory) return false
    val id = dir.name
    return File(dir, "$id.json").isFile && File(dir, "$id.jar").isFile
}

/** 版本隔离的判定标记：版本文件夹里出现任一，就认为它自己就是游戏目录。 */
private val GAME_DIR_MARKERS = listOf(
    "mods", "saves", "options.txt", "servers.dat",
    "config", "screenshots", "resourcepacks", "shaderpacks"
)

/** 判断版本文件夹是否被当作独立游戏目录（PCL 版本隔离）。 */
fun detectIsolatedGameDir(versionDir: File): Boolean {
    val isolated = GAME_DIR_MARKERS.any { File(versionDir, it).exists() }
    logger.trace("版本隔离判定 dir=" + versionDir.absolutePath + " -> " + isolated)
    return isolated
}

/**
 * 解析游戏目录（决定 mods / saves / options.txt 从哪读）：
 * 1. settings.gameDir 非空 → 用它；
 * 2. settings.isolateGameDir 非 null → 按它；
 * 3. 否则自动探测版本文件夹（有 mods / saves / options.txt 等 → 版本隔离），没有就用 versions 的上一级。
 */
fun resolveGameDir(versionsDir: File, versionDir: File, settings: VersionSettings = VersionSettings()): File {
    val explicit = settings.gameDir.trim()
    if (explicit.isNotEmpty()) {
        val dir = File(explicit)
        logger.debug("游戏目录使用版本设置覆盖 gameDir=" + dir.absolutePath)
        return dir
    }
    val isolate = settings.isolateGameDir ?: detectIsolatedGameDir(versionDir)
    val dir = if (isolate) versionDir else versionsDir.parentFile
    logger.debug("游戏目录解析完成 isolated=" + isolate + " -> " + dir.absolutePath)
    return dir
}

private fun inspectVersionDir(dir: File): VersionInfo {
    val id = dir.name
    val jsonFile = File(dir, "$id.json")
    val jarFile = File(dir, "$id.jar")
    val hasJson = jsonFile.isFile
    val hasJar = jarFile.isFile

    var type: String? = null
    var inheritsFrom: String? = null
    var mainClass: String? = null
    var jsonReadable = false

    if (hasJson) {
        try {
            val obj = readVersionJsonFile(jsonFile)
            type = obj.str("type")
            inheritsFrom = obj.str("inheritsFrom")
            mainClass = obj.str("mainClass")
            jsonReadable = true
        } catch (e: Exception) {
            logger.warn("版本 JSON 解析失败 dir=" + dir.absolutePath + " : " + e.message, e)
        }
    }

    val launchable = hasJson && hasJar && jsonReadable
    if (launchable) {
        logger.debug(
            "识别到可启动版本 id=" + id + "，type=" + type +
                "，inheritsFrom=" + inheritsFrom +
                "，版本隔离=" + detectIsolatedGameDir(dir)
        )
    } else {
        logger.debug(
            "非可启动版本文件夹 id=" + id +
                "，json存在=" + hasJson + "，jar存在=" + hasJar + "，json可解析=" + jsonReadable
        )
    }

    return VersionInfo(
        id = id,
        dir = dir,
        jsonFile = jsonFile,
        jarFile = jarFile,
        launchable = launchable,
        type = type,
        inheritsFrom = inheritsFrom,
        mainClass = mainClass,
        lastModified = dir.lastModified(),
        isolatedGameDir = detectIsolatedGameDir(dir)
    )
}

/**
 * 扫描 `versions/` 目录。
 *
 * @param onlyLaunchable 为 true 只返回包含 `<目录名>.json` 与 `<目录名>.jar` 的可启动版本。
 */
fun getVersionList(versionsDir: File, onlyLaunchable: Boolean = true): List<VersionInfo> {
    if (!versionsDir.isDirectory) {
        logger.warn("versions 目录不存在 dir=" + versionsDir.absolutePath)
        return emptyList()
    }
    val dirs = versionsDir.listFiles { file -> file.isDirectory }
        ?.sortedBy { it.name.lowercase() }
        ?: emptyList()
    logger.debug("开始扫描版本目录 versionsDir=" + versionsDir.absolutePath + "，子目录数=" + dirs.size)

    val result = ArrayList<VersionInfo>(dirs.size)
    for (dir in dirs) {
        val info = inspectVersionDir(dir)
        if (onlyLaunchable && !info.launchable) continue
        result += info
    }
    logger.info(
        "版本扫描完成 versionsDir=" + versionsDir.absolutePath +
            "，返回=" + result.size + "，仅可启动=" + onlyLaunchable
    )
    return result
}

/** 按版本 id 取单个版本信息（不要求可启动）。 */
fun getVersion(versionsDir: File, versionId: String): VersionInfo? {
    val dir = File(versionsDir, versionId)
    if (!dir.isDirectory) {
        logger.warn("版本文件夹不存在 dir=" + dir.absolutePath)
        return null
    }
    return inspectVersionDir(dir)
}

// ======================================================================
// 五、版本设置（读写 versions/<id>/settings.json）
// ======================================================================

/**
 * 单个版本的启动设置，保存为 `versions/<版本名>/settings.json`。
 */
data class VersionSettings(
    val minMemoryMb: Int = 1024,
    val maxMemoryMb: Int = 4096,
    /** 为空表示用 PATH 里的 java。 */
    val javaPath: String = "",
    val width: Int? = null,
    val height: Int? = null,
    val fullscreen: Boolean = false,
    /** 游戏目录（版本隔离）显式覆盖，空字符串 = 自动。 */
    val gameDir: String = "",
    /** true 强制版本隔离（游戏目录 = versions/<版本名>），false 用根目录，null = 自动探测。 */
    val isolateGameDir: Boolean? = null,
    val jvmArgs: List<String> = emptyList(),
    val gameArgs: List<String> = emptyList()
) {
    /** 修正非法值（内存下限 128MB、minMs 不大于 maxMb、去掉空白参数）。 */
    fun normalized(): VersionSettings {
        val max = maxMemoryMb.coerceAtLeast(128)
        val min = minMemoryMb.coerceIn(128, max)
        return copy(
            minMemoryMb = min,
            maxMemoryMb = max,
            javaPath = javaPath.trim(),
            gameDir = gameDir.trim(),
            width = width?.takeIf { it > 0 },
            height = height?.takeIf { it > 0 },
            jvmArgs = jvmArgs.map { it.trim() }.filter { it.isNotEmpty() },
            gameArgs = gameArgs.map { it.trim() }.filter { it.isNotEmpty() }
        )
    }

    fun toJson(): JsonObject = JsonObject().apply {
        addProperty("minMemoryMb", minMemoryMb)
        addProperty("maxMemoryMb", maxMemoryMb)
        addProperty("javaPath", javaPath)
        width?.let { addProperty("width", it) }
        height?.let { addProperty("height", it) }
        addProperty("fullscreen", fullscreen)
        addProperty("gameDir", gameDir)
        isolateGameDir?.let { addProperty("isolateGameDir", it) }
        add("jvmArgs", JsonArray().apply { jvmArgs.forEach { add(it) } })
        add("gameArgs", JsonArray().apply { gameArgs.forEach { add(it) } })
    }

    companion object {
        fun fromJson(obj: JsonObject): VersionSettings {
            val defaults = VersionSettings()
            return VersionSettings(
                minMemoryMb = obj.optInt("minMemoryMb") ?: defaults.minMemoryMb,
                maxMemoryMb = obj.optInt("maxMemoryMb") ?: defaults.maxMemoryMb,
                javaPath = obj.str("javaPath") ?: defaults.javaPath,
                width = obj.optInt("width"),
                height = obj.optInt("height"),
                fullscreen = obj.optBool("fullscreen") ?: defaults.fullscreen,
                gameDir = obj.str("gameDir") ?: defaults.gameDir,
                isolateGameDir = obj.optBool("isolateGameDir"),
                jvmArgs = obj.optStringList("jvmArgs"),
                gameArgs = obj.optStringList("gameArgs")
            )
        }
    }
}

/** 版本设置文件路径：`versions/<版本名>/settings.json`。 */
fun versionSettingsFile(versionDir: File): File = File(versionDir, VERSION_SETTINGS_FILE_NAME)

/** 读取版本设置；文件缺失或损坏时回退默认值。 */
fun loadVersionSettings(versionDir: File): VersionSettings {
    val file = versionSettingsFile(versionDir)
    if (!file.isFile) {
        logger.debug("版本设置文件不存在，使用默认值 file=" + file.absolutePath)
        return VersionSettings()
    }
    return try {
        val obj = readVersionJsonFile(file)
        val settings = VersionSettings.fromJson(obj).normalized()
        logger.debug("读取版本设置 file=" + file.absolutePath + "，maxMemoryMb=" + settings.maxMemoryMb)
        settings
    } catch (e: Exception) {
        logger.warn("版本设置解析失败，回退默认值 file=" + file.absolutePath + " : " + e.message, e)
        VersionSettings()
    }
}

/** 写入版本设置（先规范化再落盘），返回写入的文件。 */
fun saveVersionSettings(versionDir: File, settings: VersionSettings): File {
    val normalized = settings.normalized()
    val file = versionSettingsFile(versionDir)
    versionDir.mkdirs()
    file.writeText(prettyGson.toJson(normalized.toJson()), Charsets.UTF_8)
    logger.info(
        "版本设置已保存 file=" + file.absolutePath +
            "，memory=" + normalized.minMemoryMb + "-" + normalized.maxMemoryMb + "MB" +
            "，javaPath=" + normalized.javaPath.ifBlank { "<default>" } +
            "，window=" + (normalized.width ?: 0) + "x" + (normalized.height ?: 0) +
            "，fullscreen=" + normalized.fullscreen +
            "，gameDir=" + normalized.gameDir.ifBlank { "<auto>" } +
            "，isolateGameDir=" + (normalized.isolateGameDir?.toString() ?: "<auto>")
    )
    return file
}

/** 读取 → 修改 → 保存，返回修改后的设置。 */
fun updateVersionSettings(versionDir: File, transform: (VersionSettings) -> VersionSettings): VersionSettings {
    val updated = transform(loadVersionSettings(versionDir)).normalized()
    saveVersionSettings(versionDir, updated)
    return updated
}

/** 按版本 id 修改版本设置，版本文件夹必须已存在。 */
fun updateVersionSettings(
    versionsDir: File,
    versionId: String,
    transform: (VersionSettings) -> VersionSettings
): VersionSettings {
    val versionDir = File(versionsDir, versionId)
    if (!versionDir.isDirectory) {
        logger.error("未找到版本文件夹，无法修改设置 dir=" + versionDir.absolutePath)
        throw IllegalArgumentException("版本文件夹不存在: ${versionDir.absolutePath}")
    }
    return updateVersionSettings(versionDir, transform)
}

// ======================================================================
// 六、微软账号登录（设备码流程 → Xbox Live → XSTS → Minecraft）
// ======================================================================

private const val MSA_DEVICE_CODE_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode"
private const val MSA_TOKEN_URL = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token"
private const val MSA_SCOPE = "XboxLive.signin offline_access"
private const val XBL_AUTH_URL = "https://user.auth.xboxlive.com/user/authenticate"
private const val XSTS_AUTH_URL = "https://xsts.auth.xboxlive.com/xsts/authorize"
private const val MC_LOGIN_URL = "https://api.minecraftservices.com/authentication/login_with_xbox"
private const val MC_PROFILE_URL = "https://api.minecraftservices.com/minecraft/profile"

private val authHttpClient: HttpClient = HttpClient.newBuilder()
    .connectTimeout(Duration.ofSeconds(15))
    .followRedirects(HttpClient.Redirect.NORMAL)
    .build()

/** 微软登录链路的异常，[errorCode] 为微软返回的 error / XErr。 */
class MicrosoftAuthException(
    message: String,
    val errorCode: String? = null,
    cause: Throwable? = null
) : RuntimeException(message, cause)

/** 设备码流程返回给用户的信息。 */
data class MicrosoftDeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val expiresInSeconds: Int,
    val intervalSeconds: Int,
    val message: String
)

/** 登录成功后的账号信息，可直接传给 [launchMcFromJson]。 */
data class MicrosoftAccount(
    /** Minecraft 服务令牌（不是微软 access_token）。 */
    val accessToken: String,
    val refreshToken: String,
    val uuid: String,
    val name: String,
    val xuid: String = "",
    val userType: String = "msa",
    /** 令牌过期时间（毫秒时间戳）。 */
    val expiresAt: Long = 0L
) {
    fun isValid(now: Long = System.currentTimeMillis()): Boolean =
        accessToken.isNotBlank() && expiresAt > now + 60_000L
}

private fun urlEncode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)

private fun parseJsonBody(resp: HttpResponse<String>, what: String): JsonObject {
    val body = resp.body().orEmpty()
    if (resp.statusCode() !in 200..299) {
        val err = runCatching { JsonParser.parseString(body).asJsonObject.str("error") }.getOrNull()
        logger.error("$what 失败 HTTP ${resp.statusCode()}: $body")
        throw MicrosoftAuthException("$what 失败（HTTP ${resp.statusCode()}）：$body", err)
    }
    val element = runCatching { JsonParser.parseString(body) }.getOrElse {
        throw MicrosoftAuthException("$what 响应不是合法 JSON：$body", cause = it)
    }
    if (!element.isJsonObject) throw MicrosoftAuthException("$what 响应不是 JSON 对象：$body")
    return element.asJsonObject
}

private fun postForm(url: String, form: Map<String, String>): HttpResponse<String> {
    val body = form.entries.joinToString("&") { "${urlEncode(it.key)}=${urlEncode(it.value)}" }
    val request = HttpRequest.newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(20))
        .header("Content-Type", "application/x-www-form-urlencoded")
        .header("Accept", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
        .build()
    return authHttpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
}

private fun postJsonRaw(url: String, body: JsonObject): HttpResponse<String> {
    val request = HttpRequest.newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(20))
        .header("Content-Type", "application/json")
        .header("Accept", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
        .build()
    return authHttpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
}

private fun postJson(url: String, body: JsonObject, what: String): JsonObject =
    parseJsonBody(postJsonRaw(url, body), what)

/** 第一步：申请设备码，把 [MicrosoftDeviceCode.message] 展示给用户。 */
fun requestMicrosoftDeviceCode(clientId: String = MICROSOFT_CLIENT_ID): MicrosoftDeviceCode {
    logger.info("请求微软设备码 clientId=" + clientId)
    val resp = postForm(MSA_DEVICE_CODE_URL, mapOf("client_id" to clientId, "scope" to MSA_SCOPE))
    val obj = parseJsonBody(resp, "申请微软设备码")
    val verificationUri = obj.str("verification_uri") ?: obj.str("verification_url") ?: "https://www.microsoft.com/link"
    val code = MicrosoftDeviceCode(
        deviceCode = obj.str("device_code") ?: throw MicrosoftAuthException("设备码响应缺少 device_code"),
        userCode = obj.str("user_code") ?: throw MicrosoftAuthException("设备码响应缺少 user_code"),
        verificationUri = verificationUri,
        expiresInSeconds = obj.optInt("expires_in") ?: 900,
        intervalSeconds = (obj.optInt("interval") ?: 5).coerceAtLeast(1),
        message = obj.str("message") ?: "请在浏览器打开 $verificationUri 并输入代码完成微软账号登录"
    )
    logger.debug("设备码获取成功 userCode=" + code.userCode + "，interval=" + code.intervalSeconds + "s")
    return code
}

/**
 * 完整微软正版登录：设备码 → 微软令牌 → Xbox Live → XSTS → Minecraft 令牌 → 档案。
 *
 * @param onDeviceCode 收到设备码后的回调，默认直接打印提示（浏览器链接 + 用户代码）。
 */
fun loginMicrosoft(
    clientId: String = MICROSOFT_CLIENT_ID,
    onDeviceCode: (MicrosoftDeviceCode) -> Unit = { println(it.message) },
    timeoutSeconds: Long = 900L
): MicrosoftAccount {
    val device = requestMicrosoftDeviceCode(clientId)
    onDeviceCode(device)
    logger.info("等待微软账号授权 userCode=" + device.userCode)

    val deadline = System.currentTimeMillis() +
        minOf(timeoutSeconds, device.expiresInSeconds.toLong()) * 1000L
    var interval = device.intervalSeconds.toLong()

    while (true) {
        if (System.currentTimeMillis() > deadline) {
            logger.warn("微软设备码登录超时 userCode=" + device.userCode)
            throw MicrosoftAuthException("微软设备码登录超时，请重新登录", "expired_token")
        }
        Thread.sleep(interval * 1000L)

        val resp = postForm(
            MSA_TOKEN_URL,
            mapOf(
                "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
                "client_id" to clientId,
                "device_code" to device.deviceCode
            )
        )
        val body = resp.body().orEmpty()
        val obj = runCatching { JsonParser.parseString(body).asJsonObject }.getOrNull()

        if (resp.statusCode() in 200..299 && obj != null) {
            val msaAccessToken = obj.str("access_token")
                ?: throw MicrosoftAuthException("微软令牌响应缺少 access_token")
            val refreshToken = obj.str("refresh_token").orEmpty()
            logger.info("微软账号授权成功，进入 Xbox Live / Minecraft 认证链")
            return loginMinecraftWithMsaToken(msaAccessToken, refreshToken)
        }

        when (val error = obj?.str("error")) {
            "authorization_pending" -> logger.debug("用户尚未完成授权，继续等待")
            "slow_down" -> {
                interval += 5
                logger.debug("微软要求放慢轮询，interval=" + interval + "s")
            }
            "expired_token" -> throw MicrosoftAuthException("设备码已过期，请重新登录", error)
            "authorization_declined" -> throw MicrosoftAuthException("用户拒绝了微软账号授权", error)
            "bad_verification_code" -> throw MicrosoftAuthException("设备码无效", error)
            else -> {
                logger.error("微软令牌轮询失败 HTTP ${resp.statusCode()}: $body")
                throw MicrosoftAuthException("微软令牌轮询失败（HTTP ${resp.statusCode()}）：$body", error)
            }
        }
    }
}

/** 用 refresh_token 刷新登录态（重新走一遍 Xbox/Minecraft 认证链）。 */
fun refreshMicrosoftAccount(
    refreshToken: String,
    clientId: String = MICROSOFT_CLIENT_ID
): MicrosoftAccount {
    logger.info("刷新微软登录令牌")
    val resp = postForm(
        MSA_TOKEN_URL,
        mapOf(
            "grant_type" to "refresh_token",
            "client_id" to clientId,
            "refresh_token" to refreshToken,
            "scope" to MSA_SCOPE
        )
    )
    val obj = parseJsonBody(resp, "刷新微软令牌")
    val msaAccessToken = obj.str("access_token")
        ?: throw MicrosoftAuthException("刷新响应缺少 access_token")
    val newRefreshToken = obj.str("refresh_token") ?: refreshToken
    return loginMinecraftWithMsaToken(msaAccessToken, newRefreshToken)
}

private fun loginMinecraftWithMsaToken(msaAccessToken: String, refreshToken: String): MicrosoftAccount {
    val [xblToken, _] = xboxLiveAuthenticate(msaAccessToken)
    (val token, val uhs, val xid) = xstsAuthorize(xblToken)
    val [mcToken, expiresInSeconds] = minecraftServicesLogin(uhs, token)
    (val first, val second) = minecraftProfile(mcToken)
    val account = MicrosoftAccount(
        accessToken = mcToken,
        refreshToken = refreshToken,
        uuid = first,
        name = second,
        xuid = xid,
        userType = "msa",
        expiresAt = System.currentTimeMillis() + expiresInSeconds * 1000L
    )
    logger.info("Minecraft 正版登录成功 name=" + account.name + "，uuid=" + account.uuid + "，xuid=" + account.xuid)
    return account
}

private fun xboxLiveAuthenticate(msaAccessToken: String): Pair<String, String> {
    val body = JsonObject().apply {
        add("Properties", JsonObject().apply {
            addProperty("AuthMethod", "RPS")
            addProperty("SiteName", "user.auth.xboxlive.com")
            addProperty("RpsTicket", "d=$msaAccessToken")
        })
        addProperty("RelyingParty", "http://auth.xboxlive.com")
        addProperty("TokenType", "JWT")
    }
    val obj = postJson(XBL_AUTH_URL, body, "Xbox Live 认证")
    val token = obj.str("Token") ?: throw MicrosoftAuthException("Xbox Live 响应缺少 Token")
    val uhs = obj.getAsJsonObject("DisplayClaims")
        ?.getAsJsonArray("xui")
        ?.firstOrNull()
        ?.takeIf { it.isJsonObject }
        ?.asJsonObject
        ?.str("uhs")
        ?: throw MicrosoftAuthException("Xbox Live 响应缺少 DisplayClaims.xui[0].uhs")
    logger.debug("Xbox Live 认证成功 uhs=" + uhs)
    return token to uhs
}

private data class XstsResult(val token: String, val uhs: String, val xid: String)

private fun xstsAuthorize(xblToken: String): XstsResult {
    val body = JsonObject().apply {
        add("Properties", JsonObject().apply {
            addProperty("SandboxId", "RETAIL")
            add("UserTokens", JsonArray().apply { add(xblToken) })
        })
        addProperty("RelyingParty", "rp://api.minecraftservices.com/")
        addProperty("TokenType", "JWT")
    }
    val resp = postJsonRaw(XSTS_AUTH_URL, body)
    if (resp.statusCode() !in 200..299) {
        val errObj = runCatching { JsonParser.parseString(resp.body().orEmpty()).asJsonObject }.getOrNull()
        val xerr = errObj?.optLong("XErr")?.toString()
        logger.error("XSTS 授权失败 XErr=" + xerr + " body=" + resp.body())
        val message = when (xerr) {
            "2148916233" -> "该微软账号没有 Xbox 档案，请先到 xbox.com 创建"
            "2148916235" -> "该微软账号所在地区不支持 Xbox Live"
            "2148916236", "2148916237" -> "该微软账号需要完成年龄验证（xbox.com）"
            "2148916238" -> "该微软账号是未成年人账号，需要家长同意"
            else -> "XSTS 授权失败（HTTP ${resp.statusCode()}）：${resp.body()}"
        }
        throw MicrosoftAuthException(message, xerr)
    }
    val obj = parseJsonBody(resp, "XSTS 授权")
    val token = obj.str("Token") ?: throw MicrosoftAuthException("XSTS 响应缺少 Token")
    val xui = obj.getAsJsonObject("DisplayClaims")
        ?.getAsJsonArray("xui")
        ?.firstOrNull()
        ?.takeIf { it.isJsonObject }
        ?.asJsonObject
        ?: throw MicrosoftAuthException("XSTS 响应缺少 DisplayClaims.xui")
    val uhs = xui.str("uhs") ?: throw MicrosoftAuthException("XSTS 响应缺少 uhs")
    val xid = xui.str("xid").orEmpty()
    logger.debug("XSTS 授权成功 uhs=" + uhs + "，xid=" + xid)
    return XstsResult(token, uhs, xid)
}

private fun minecraftServicesLogin(uhs: String, xstsToken: String): Pair<String, Long> {
    val body = JsonObject().apply { addProperty("identityToken", "XBL3.0 x=$uhs;$xstsToken") }
    val obj = postJson(MC_LOGIN_URL, body, "Minecraft 登录")
    val token = obj.str("access_token") ?: throw MicrosoftAuthException("Minecraft 登录响应缺少 access_token")
    val expiresIn = obj.optLong("expires_in") ?: 86400L
    logger.debug("Minecraft 令牌获取成功 expires_in=" + expiresIn)
    return token to expiresIn
}

private fun minecraftProfile(mcAccessToken: String): Pair<String, String> {
    val request = HttpRequest.newBuilder(URI.create(MC_PROFILE_URL))
        .timeout(Duration.ofSeconds(20))
        .header("Authorization", "Bearer $mcAccessToken")
        .header("Accept", "application/json")
        .GET()
        .build()
    val resp = authHttpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
    if (resp.statusCode() == 404) {
        logger.error("Minecraft 档案 404：该账号未拥有 Java 版")
        throw MicrosoftAuthException("该微软账号没有购买 Minecraft Java 版", "NOT_ENTITLED")
    }
    val obj = parseJsonBody(resp, "获取 Minecraft 档案")
    val uuid = obj.str("id") ?: throw MicrosoftAuthException("Minecraft 档案缺少 id")
    val name = obj.str("name") ?: throw MicrosoftAuthException("Minecraft 档案缺少 name")
    logger.debug("Minecraft 档案获取成功 name=" + name + "，uuid=" + uuid)
    return uuid to name
}

// ======================================================================
// 七、离线账号辅助
// ======================================================================

/** 与官方离线 UUID 一致的 v3 UUID（MD5("OfflinePlayer:<name>")）。 */
fun offlineUuid(playerName: String): String =
    UUID.nameUUIDFromBytes("OfflinePlayer:$playerName".toByteArray(Charsets.UTF_8)).toString()

// ======================================================================
// 七之二、Java 运行时探测与选择
// ======================================================================

/** 解析 `java -version` 里的版本号文本（"1.8.0_451" -> 8，"21.0.3" -> 21，"25" -> 25）。 */
internal fun parseJavaMajorVersion(version: String): Int? {
    val v = version.trim()
    if (v.startsWith("1.")) {
        return v.removePrefix("1.").substringBefore('.').substringBefore('-').toIntOrNull()
    }
    return v.substringBefore('.').substringBefore('-').substringBefore('+').toIntOrNull()
}

/** 运行 `<exe> -version` 读取主版本号，失败返回 null。 */
fun probeJavaMajorVersion(javaExecutable: String): Int? {
    return try {
        val process = ProcessBuilder(javaExecutable, "-version")
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        process.waitFor(5, TimeUnit.SECONDS)
        val version = Regex("version \"([^\"]+)\"").find(output)?.groupValues?.getOrNull(1)
        val major = version?.let { parseJavaMajorVersion(it) }
        logger.trace("探测 Java 版本 exe=" + javaExecutable + " version=" + version + " major=" + major)
        major
    } catch (e: Exception) {
        logger.debug("探测 Java 版本失败 exe=" + javaExecutable + " : " + e.message)
        null
    }
}

private fun javaExeInHome(home: File): File? {
    val exe = if (currentOsName() == "windows") "java.exe" else "java"
    val file = File(File(home, "bin"), exe)
    return file.takeIf { it.isFile }
}

/** 探测候选 java 的大版本：优先读 JDK/JRE 的 `release` 文件，读不到再跑 `-version`。 */
fun probeJavaCandidate(path: String): Int? {
    val file = File(path)
    if (file.isAbsolute) {
        val home = file.parentFile?.parentFile
        val release = home?.let { File(it, "release") }
        if (release != null && release.isFile) {
            val version = Regex("JAVA_VERSION=\"([^\"]+)\"").find(release.readText())?.groupValues?.getOrNull(1)
            if (version != null) {
                val major = parseJavaMajorVersion(version)
                logger.trace("从 release 读 Java 版本 path=" + path + " version=" + version + " major=" + major)
                if (major != null) return major
            }
        }
    }
    return probeJavaMajorVersion(path)
}

/** 扫描各磁盘常见 JDK 安装目录（Java / Adoptium / Microsoft / Zulu / BellSoft / Azul / Corretto 等）。 */
private fun commonJdkHomes(): List<File> {
    val subDirs = listOf(
        "Program Files/Java", "Program Files/Eclipse Adoptium", "Program Files/AdoptOpenJDK",
        "Program Files/Microsoft", "Program Files/Zulu", "Program Files/BellSoft",
        "Program Files/Amazon Corretto", "Program Files/Azul", "Program Files/Temurin",
        "Program Files (x86)/Java"
    )
    val homes = LinkedHashSet<File>()
    val roots = File.listRoots()?.filter { it.isDirectory } ?: emptyList()
    for (root in roots) {
        for (sub in subDirs) {
            val base = File(root, sub)
            if (!base.isDirectory) continue
            if (javaExeInHome(base) != null) homes += base
            base.listFiles { file -> file.isDirectory }
                ?.sortedByDescending { it.name }
                ?.forEach { dir -> if (javaExeInHome(dir) != null) homes += dir }
        }
    }
    return homes.toList()
}

/** 收集候选 java：启动器自身 JVM → JAVA_HOME → 游戏目录下 jre/runtime → PATH。 */
private fun collectJavaCandidates(gameRoot: File, preferred: String?): List<String> {
    val candidates = LinkedHashSet<String>()
    preferred?.takeIf { it.isNotBlank() }?.let { candidates += it }
    System.getProperty("java.home")?.let { File(it) }?.let { home ->
        javaExeInHome(home)?.let { candidates += it.absolutePath }
    }
    System.getenv("JAVA_HOME")?.takeIf { it.isNotBlank() }?.let { File(it) }?.let { home ->
        javaExeInHome(home)?.let { candidates += it.absolutePath }
    }
    for (base in listOf(File(gameRoot, "jre"), File(gameRoot, "runtime"))) {
        base.listFiles { file -> file.isDirectory }
            ?.sortedByDescending { it.name }
            ?.forEach { dir -> javaExeInHome(dir)?.let { candidates += it.absolutePath } }
    }
    candidates += DEFAULT_JAVA_EXECUTABLE
    commonJdkHomes().forEach { home -> javaExeInHome(home)?.let { candidates += it.absolutePath } }
    return candidates.toList()
}

/**
 * 选出启动用的 java。
 *
 * - 调用方显式传了 `javaExecutable` / `javaHome`，或版本设置里写了 `javaPath` → 直接用（版本不符只告警）；
 * - 否则按版本 JSON 的 `javaVersion.majorVersion` 自动挑选匹配的 java
 *   （启动器自身 JVM → JAVA_HOME → `<gameRoot>/jre` 与 `<gameRoot>/runtime` 下的各版本 → PATH）。
 */
fun resolveJavaExecutable(
    gameRoot: File,
    requiredMajor: Int?,
    settings: VersionSettings = VersionSettings(),
    explicit: String? = null
): String {
    val preferred = explicit?.takeIf { it.isNotBlank() } ?: settings.javaPath.trim().ifBlank { null }
    if (preferred != null) {
        val actual = probeJavaCandidate(preferred)
        if (requiredMajor != null && actual != null && actual != requiredMajor) {
            logger.warn(
                "指定的 Java 大版本不匹配 path=" + preferred +
                    "，需要=" + requiredMajor + "，实际=" + actual
            )
        }
        logger.info("Java 使用指定值 path=" + preferred + "，major=" + actual)
        return preferred
    }

    val candidates = collectJavaCandidates(gameRoot, null)
    val probed = candidates.map { it to probeJavaCandidate(it) }
    logger.debug(
        "Java 候选列表 " + probed.joinToString { "${it.first}->${it.second ?: "?"}" } +
            "，版本要求 major=" + (requiredMajor ?: "<未指定>")
    )
    if (requiredMajor == null) return candidates.first()
    val matched = probed.firstOrNull { it.second == requiredMajor }
    if (matched != null) {
        logger.info("Java 自动选择 path=" + matched.first + "，major=" + matched.second + "（符合版本要求 $requiredMajor）")
        return matched.first
    }
    val fallback = probed.first()
    logger.warn(
        "没有找到符合版本要求（Java $requiredMajor）的 Java，回退到 " + fallback.first +
            "，其大版本=" + fallback.second
    )
    return fallback.first
}

// ======================================================================
// 八、规则匹配 / 库路径 / 参数解析 / natives 解压
// ======================================================================

private fun ruleMatches(rule: Rule, features: Map<String, Boolean>): Boolean {
    rule.os?.name?.let {
        if (!currentOsName().equals(it, true)) {
            logger.trace("规则不匹配：os.name=" + it + " action=" + rule.action)
            return false
        }
    }
    rule.os?.arch?.let {
        if (!currentArch().equals(it, true)) {
            logger.trace("规则不匹配：os.arch=" + it + " action=" + rule.action)
            return false
        }
    }
    rule.features?.let { feats ->
        for ((k, v) in feats) {
            if ((features[k] ?: false) != v) {
                logger.trace("规则不匹配：feature " + k + " 期望=" + v + " 实际=" + (features[k] ?: false))
                return false
            }
        }
    }
    logger.trace("规则匹配成功 action=" + rule.action)
    return true
}

private fun checkRules(rules: List<Rule>, features: Map<String, Boolean>): Boolean {
    if (rules.isEmpty()) return true
    var allowed = false
    for (rule in rules) {
        if (ruleMatches(rule, features)) allowed = rule.action == "allow"
    }
    logger.trace("规则组校验结果 rules=" + rules.size + " allowed=" + allowed)
    return allowed
}

private fun libraryPath(libDir: File, name: String): File {
    val parts = name.split(":")
    val group = parts.getOrElse(0) { name }
    val artifact = parts.getOrElse(1) { name }
    val version = parts.getOrElse(2) { "0" }
    val classifier = parts.getOrNull(3)
    val groupPath = group.replace('.', '/')
    val fileName = if (classifier != null) "$artifact-$version-$classifier.jar"
    else "$artifact-$version.jar"
    val file = File(libDir, "$groupPath/$artifact/$version/$fileName")
    logger.trace("计算库文件路径 name=" + name + " -> " + file.absolutePath)
    return file
}

/**
 * 解析单个库文件路径：优先用 JSON 里 `downloads.artifact.path`（或 `downloads.classifiers[classifier].path`），
 * 没有时按 Maven 坐标 [libraryPath] 计算。
 *
 * 不同版本各自的库只取自己的 JSON 里声明的坐标/版本号，因此共享的 libraries 目录里
 * 多个版本的同名库（如 fabric-loader 0.16.14 与 0.20.1）不会互相串用。
 */
private fun libraryFile(libDir: File, lib: JsonObject, name: String, classifier: String? = null): File {
    val downloads = lib.getAsJsonObject("downloads")
    val path = if (classifier == null) {
        downloads?.getAsJsonObject("artifact")?.str("path")
    } else {
        downloads?.getAsJsonObject("classifiers")?.getAsJsonObject(classifier)?.str("path")
            ?: downloads?.getAsJsonObject("artifact")?.str("path")
    }
    if (!path.isNullOrBlank()) {
        return File(libDir, path.replace('/', File.separatorChar))
    }
    val coordinate = if (classifier == null) name else "$name:$classifier"
    return libraryPath(libDir, coordinate)
}

/** 把 `-Dxxx=path` 里的目录预先建出来，返回原参数。 */
private fun ensureDirArg(arg: String, prefix: String): String {
    val path = arg.removePrefix(prefix)
    if (path.isNotBlank()) File(path).mkdirs()
    return arg
}

/**
 * 判断 natives classifier 是否匹配当前 CPU 架构。
 *
 * 典型 classifier：
 *   - natives-windows / natives-linux / natives-macos          -> x86_64
 *   - natives-windows-x86 / natives-windows-32                 -> x86
 *   - natives-windows-arm64 / natives-macos-arm64              -> arm64
 */
private fun classifierMatchesArch(classifier: String): Boolean {
    val arch = currentArch()
    val matched = when {
        classifier.endsWith("-x86") || classifier.endsWith("-32") -> arch == "x86"
        classifier.endsWith("-arm64") -> arch == "arm64"
        else -> arch == "x86_64"
    }
    logger.trace("natives classifier 架构匹配 classifier=" + classifier + " arch=" + arch + " matched=" + matched)
    return matched
}

private fun replaceVariables(input: String, vars: Map<String, String>): String {
    var result = input
    for ((k, v) in vars) result = result.replace("\${$k}", v)
    logger.trace("变量替换完成 input=" + input + " -> " + result)
    return result
}

private fun parseArguments(
    elements: List<JsonElement>,
    features: Map<String, Boolean>,
    vars: Map<String, String>
): List<String> {
    val result = mutableListOf<String>()
    for (el in elements) {
        when {
            el.isJsonPrimitive && el.asJsonPrimitive.isString -> {
                result += replaceVariables(el.asString, vars)
            }
            el.isJsonObject -> {
                val obj = el.asJsonObject
                val rulesEl = obj.getAsJsonArray("rules")
                val allowed = if (rulesEl != null) {
                    val rules = rulesEl.map { gson.fromJson(it, Rule::class.java) }
                    checkRules(rules, features)
                } else true
                if (!allowed) continue
                val value = obj.get("value") ?: continue
                when {
                    value.isJsonPrimitive -> result += replaceVariables(value.asString, vars)
                    value.isJsonArray -> value.asJsonArray.forEach {
                        if (it.isJsonPrimitive) result += replaceVariables(it.asString, vars)
                    }
                }
            }
        }
    }
    logger.trace("解析参数数组完成 elements=" + elements.size + " resultCount=" + result.size)
    return result
}

private fun extractNatives(nativesJar: File, nativesDir: File) {
    if (!nativesJar.isFile) {
        logger.warn("原生库 jar 不存在，跳过解压 path=" + nativesJar.absolutePath)
        return
    }
    logger.debug("开始解压原生库 jar={} -> dir={}", nativesJar.absolutePath, nativesDir.absolutePath)
    nativesDir.mkdirs()
    ZipFile(nativesJar).use { zip ->
        for (entry in zip.entries()) {
            if (entry.isDirectory) continue
            val name = entry.name
            if (name.startsWith("META-INF/")) continue
            val lower = name.lowercase()
            if (lower.endsWith(".so") || lower.endsWith(".dll") ||
                lower.endsWith(".dylib") || lower.endsWith(".jnilib")
            ) {
                // 平铺到 natives 目录，java.library.path 与 org.lwjgl.librarypath 都能找到
                val target = File(nativesDir, File(name).name)
                try {
                    zip.getInputStream(entry).use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    logger.trace("已解压原生库 entry={} -> {}", entry.name, target.absolutePath)
                } catch (e: Exception) {
                    logger.error("原生库解压失败 entry=${entry.name} -> ${target.absolutePath}: ${e.message}", e)
                }
            }
        }
    }
    logger.debug("原生库解压完成 jar={}", nativesJar.absolutePath)
}

// ======================================================================
// 九、版本 JSON 继承合并（Forge / Fabric / NeoForge 等）
// ======================================================================

/**
 * 解析版本 JSON：若含 inheritsFrom，递归合并父版本。
 * 子版本覆盖父版本的同名字段；libraries / arguments 采用「父在前、子在后」拼接。
 */
private fun resolveVersionJson(versionsDir: File, jsonFile: File, depth: Int = 0): JsonObject {
    val child = readVersionJsonFile(jsonFile)
    val parentId = child.str("inheritsFrom")
    if (parentId.isNullOrBlank() || depth >= 8) return child
    val parentFile = File(File(versionsDir, parentId), "$parentId.json")
    if (!parentFile.isFile) {
        logger.warn("父版本 JSON 不存在，按无继承处理 parentId=" + parentId + "，child=" + jsonFile.absolutePath)
        return child
    }
    logger.debug("合并继承版本 parentId=" + parentId + " -> " + jsonFile.name)
    val parent = resolveVersionJson(versionsDir, parentFile, depth + 1)
    return mergeVersionJson(parent, child)
}

private fun mergeVersionJson(parent: JsonObject, child: JsonObject): JsonObject {
    val merged = parent.deepCopy()
    for ((key, value) in child.entrySet()) {
        when (key) {
            "inheritsFrom" -> logger.trace("忽略 inheritsFrom 字段")
            "libraries" -> merged.add("libraries", mergeLibraries(parent.getAsJsonArray("libraries"), value.takeIf { it.isJsonArray }?.asJsonArray))
            "arguments" -> merged.add("arguments", mergeArguments(parent.getAsJsonObject("arguments"), value.takeIf { it.isJsonObject }?.asJsonObject))
            else -> merged.add(key, value)
        }
    }
    return merged
}

private fun mergeLibraries(parent: JsonArray?, child: JsonArray?): JsonArray {
    val byName = LinkedHashMap<String, JsonElement>()
    fun putAll(array: JsonArray?) {
        array?.forEach { el ->
            val name = (el.takeIf { it.isJsonObject }?.asJsonObject)?.str("name") ?: el.toString()
            byName[name] = el
        }
    }
    putAll(parent)
    putAll(child)
    val result = JsonArray()
    byName.values.forEach { result.add(it) }
    logger.trace("合并 libraries 完成 count=" + result.size())
    return result
}

private fun mergeArguments(parent: JsonObject?, child: JsonObject?): JsonObject {
    val result = parent?.deepCopy() ?: JsonObject()
    if (child == null) return result
    for ((key, value) in child.entrySet()) {
        if (value.isJsonArray) {
            val existing = result.get(key)?.takeIf { it.isJsonArray }?.asJsonArray
            val target = existing ?: JsonArray().also { result.add(key, it) }
            value.asJsonArray.forEach { target.add(it) }
        } else {
            result.add(key, value)
        }
    }
    logger.trace("合并 arguments 完成 keys=" + result.keySet())
    return result
}

// ======================================================================
// 十、下载辅助
// ======================================================================

private fun downloadFile(url: String, target: File) {
    val client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(15))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()
    val request = HttpRequest.newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(30))
        .GET()
        .build()
    val resp = client.send(request, HttpResponse.BodyHandlers.ofInputStream())
    if (resp.statusCode() !in 200..299) {
        resp.body().close()
        throw IOException("HTTP ${resp.statusCode()}")
    }
    target.parentFile?.mkdirs()
    resp.body().use { input -> target.outputStream().use { output -> input.copyTo(output) } }
}

// ======================================================================
// 十一、高层启动入口（读版本 JSON + 版本设置）
// ======================================================================

/**
 * 读取版本 JSON 并启动 Minecraft。
 *
 * 账号信息可以用 [account]（微软正版登录结果）传入，也可以用 playerName / uuid / accessToken 手动传入；
 * 两者都为空时自动退化为离线账号（令牌为 "0"，UUID 由玩家名推导）。
 *
 * 内存、窗口、Java、附加参数会优先取调用方显式传入的非 null 值，
 * 其次取 [VersionSettings]（默认读取 `versions/<版本名>/settings.json`），最后用内置默认值。
 */
fun launchMcFromJson(
    // 必填
    versionsDir: File,
    libDir: File,
    jsonFile: File,
    playerName: String = "",
    uuid: String = "",
    accessToken: String = "",

    // 认证补充
    clientId: String = "",
    xuid: String = "",
    userType: String = "msa",
    versionType: String = "release",
    /** 微软正版账号；传入时覆盖 playerName / uuid / accessToken / xuid / userType。 */
    account: MicrosoftAccount? = null,

    /** 版本设置；为 null 时读取 `versions/<版本名>/settings.json`。 */
    settings: VersionSettings? = null,

    // 目录（null = 自动：gameDir 走版本隔离判定；assetsDir 优先版本自带 assets，其次根目录 assets）
    gameDir: File? = null,
    assetsDir: File? = null,
    nativesDir: File = File(jsonFile.parentFile, "natives"),
    clientJar: File? = null,

    // 启动器标识
    launcherName: String = "KotlinLauncher",
    launcherVersion: String = "0.0.1-alpha-2",

    // Java 与内存（null = 用版本设置）
    javaExecutable: String? = null,
    javaHome: String? = null,
    minMemoryMb: Int? = null,
    maxMemoryMb: Int? = null,

    // 窗口与快速游玩（null = 用版本设置）
    width: Int? = null,
    height: Int? = null,
    fullscreen: Boolean? = null,
    demoMode: Boolean = false,
    quickPlayPath: String = "",
    quickPlaySingleplayer: String = "",
    quickPlayMultiplayer: String = "",
    quickPlayRealms: String = "",

    // 扩展
    extraJvmArgs: List<String> = emptyList(),
    extraGameArgs: List<String> = emptyList(),

    // 进程控制
    inheritIO: Boolean = true,
    timeout: Long? = null
): Int {

    require(jsonFile.isFile) { "版本 JSON 不存在: ${jsonFile.absolutePath}" }
    val versionDir = jsonFile.parentFile

    val versionSettings = (settings ?: loadVersionSettings(versionDir)).normalized()
    val memMin = (minMemoryMb ?: versionSettings.minMemoryMb).coerceAtLeast(128)
    val memMax = (maxMemoryMb ?: versionSettings.maxMemoryMb).coerceAtLeast(memMin)
    val windowWidth = width ?: versionSettings.width
    val windowHeight = height ?: versionSettings.height
    val isFullscreen = fullscreen ?: versionSettings.fullscreen

    val gameRoot = versionsDir.parentFile
    val resolvedGameDir = gameDir ?: resolveGameDir(versionsDir, versionDir, versionSettings)
    val resolvedAssetsDir = assetsDir
        ?: File(versionDir, "assets").takeIf { File(it, "indexes").isDirectory }
        ?: File(gameRoot, "assets")
    logger.debug(
        "目录解析完成 versionDir=" + versionDir.absolutePath +
            "，gameDir=" + resolvedGameDir.absolutePath +
            "，assetsDir=" + resolvedAssetsDir.absolutePath +
            "，版本隔离=" + (resolvedGameDir == versionDir)
    )

    val loginName = account?.name?.takeIf { it.isNotBlank() } ?: playerName
    val loginUuid = account?.uuid?.takeIf { it.isNotBlank() } ?: uuid.ifBlank { offlineUuid(loginName) }
    val loginToken = account?.accessToken?.takeIf { it.isNotBlank() } ?: accessToken.ifBlank { "0" }
    val loginUserType = account?.userType?.takeIf { it.isNotBlank() } ?: userType
    val loginXuid = account?.xuid?.takeIf { it.isNotBlank() } ?: xuid
    val onlineMode = loginToken != "0"

    logger.info(
        "launchMcFromJson 开始 jsonFile=" + jsonFile.absolutePath +
            "，libDir=" + libDir.absolutePath +
            "，gameDir=" + resolvedGameDir.absolutePath +
            "，assetsDir=" + resolvedAssetsDir.absolutePath +
            "，playerName=" + loginName +
            "，userType=" + loginUserType +
            "，onlineMode=" + onlineMode +
            "，memory=" + memMin + "-" + memMax + "MB"
    )

    // ---------- 1. 解析版本 JSON（含 inheritsFrom 合并）----------
    val json = resolveVersionJson(versionsDir, jsonFile)
    val id = json.str("id") ?: jsonFile.nameWithoutExtension
    val mainClass = json.str("mainClass") ?: "net.minecraft.client.main.Main"
    val assetsIndexName = json.str("assets")
        ?: json.getAsJsonObject("assetIndex")?.str("id")
        ?: "legacy"
    val clientVersion = json.str("clientVersion") ?: id

    // ---------- 1.5 选 Java（按版本 JSON 的 javaVersion.majorVersion）----------
    val requiredJavaMajor = json.getAsJsonObject("javaVersion")?.optInt("majorVersion")
    val explicitJava = javaExecutable?.takeIf { it.isNotBlank() }
        ?: javaHome?.let { home -> javaExeInHome(File(home))?.absolutePath }
    val javaPath = resolveJavaExecutable(
        gameRoot = gameRoot,
        requiredMajor = requiredJavaMajor,
        settings = versionSettings,
        explicit = explicitJava
    )
    logger.info("Java 已选定 path=" + javaPath + "，版本要求 major=" + (requiredJavaMajor ?: "<未指定>"))

    val assetsIndexFile = File(resolvedAssetsDir, "indexes/$assetsIndexName.json")
    if (assetsIndexFile.isFile) {
        logger.debug("资源索引已找到 assetsIndex=" + assetsIndexName + " file=" + assetsIndexFile.absolutePath)
    } else {
        logger.warn(
            "资源索引不存在 assetsIndex=" + assetsIndexName + " file=" + assetsIndexFile.absolutePath +
                "（该版本启动后可能缺少声音/语言资源）"
        )
    }
    logger.debug(
        "版本 JSON 解析完成 id=" + id +
            "，mainClass=" + mainClass +
            "，assetsIndex=" + assetsIndexName +
            "，clientVersion=" + clientVersion
    )

    val features = mapOf(
        "is_demo_user" to demoMode,
        "has_custom_resolution" to (windowWidth != null && windowHeight != null),
        "has_quick_plays_support" to quickPlayPath.isNotEmpty(),
        "is_quick_play_singleplayer" to quickPlaySingleplayer.isNotEmpty(),
        "is_quick_play_multiplayer" to quickPlayMultiplayer.isNotEmpty(),
        "is_quick_play_realms" to quickPlayRealms.isNotEmpty()
    )
    logger.trace("版本特性开关 features=" + features)

    // ---------- 2. 遍历 libraries ----------
    val classpath = LinkedHashSet<File>()
    val nativesJars = LinkedHashSet<File>()
    val libraries = json.get("libraries")?.takeIf { it.isJsonArray }?.asJsonArray ?: JsonArray()

    for (libEl in libraries) {
        if (!libEl.isJsonObject) continue
        val lib = libEl.asJsonObject
        val name = lib.str("name") ?: continue

        val rulesEl = lib.getAsJsonArray("rules")
        if (rulesEl != null) {
            val rules = rulesEl.map { gson.fromJson(it, Rule::class.java) }
            if (!checkRules(rules, features)) continue
        }

        val parts = name.split(":")
        val classifier = parts.getOrNull(3)
        val nativesSpec = lib.getAsJsonObject("natives")

        when {
            classifier?.startsWith("natives") == true -> {
                // 新格式：classifier 直接写在 name 里
                if (classifierMatchesArch(classifier)) {
                    nativesJars += libraryFile(libDir, lib, name)
                } else {
                    logger.trace("跳过架构不匹配的 natives 库 name=" + name + "，classifier=" + classifier)
                }
            }
            nativesSpec != null -> {
                // 旧格式：natives 是 { windows: "natives-windows-${arch}", ... }
                val classifierTemplate = nativesSpec.str(currentOsName())
                if (classifierTemplate == null) {
                    logger.trace("库不适用于当前系统 name=" + name + "，os=" + currentOsName())
                } else {
                    val archBits = if (currentArch() == "x86") "32" else "64"
                    val resolvedClassifier = classifierTemplate.replace("\${arch}", archBits)
                    if (classifierMatchesArch(resolvedClassifier)) {
                        nativesJars += libraryFile(libDir, lib, name, resolvedClassifier)
                    } else {
                        logger.trace("跳过架构不匹配的 natives 库 name=" + name + "，classifier=" + resolvedClassifier)
                    }
                }
            }
            else -> classpath += libraryFile(libDir, lib, name)
        }
    }
    logger.info(
        "依赖库收集完成 classpathCount=" + classpath.size +
            "，nativesJarCount=" + nativesJars.size
    )

    // ---------- 3. 客户端 jar ----------
    val versionFolderName = versionDir.name
    val resolvedClientJar = clientJar
        ?: File(versionDir, "$versionFolderName.jar").takeIf { it.isFile }
        ?: File(versionDir, "$id.jar").takeIf { it.isFile }
        ?: File(versionDir, "$clientVersion.jar").takeIf { it.isFile }
        ?: File(versionDir, "$versionFolderName.jar")
    classpath += resolvedClientJar
    logger.debug("确定客户端 jar clientJar=" + resolvedClientJar.absolutePath + "，exists=" + resolvedClientJar.isFile)

    val missingClasspath = classpath.count { !it.isFile }
    if (missingClasspath > 0) {
        logger.warn("classpath 中有 " + missingClasspath + " 个文件不存在，缺失的库会导致启动失败")
    }
    if (!resolvedClientJar.isFile) {
        logger.error("客户端 jar 不存在 path=" + resolvedClientJar.absolutePath)
    }

    // ---------- 4. 解压 natives（仅匹配当前架构的）----------
    nativesDir.mkdirs()
    nativesDir.listFiles()?.forEach { it.deleteRecursively() }
    logger.debug("清理旧 natives 目录完成 path=" + nativesDir.absolutePath)
    for (jar in nativesJars) extractNatives(jar, nativesDir)
    logger.info("natives 解压完成 dir=" + nativesDir.absolutePath + "，jarCount=" + nativesJars.size)

    // ---------- 5. 变量表 ----------
    val classpathString = classpath.joinToString(File.pathSeparator) { it.absolutePath }
    val vars = mapOf(
        "auth_player_name" to loginName,
        "version_name" to clientVersion,
        "game_directory" to resolvedGameDir.absolutePath,
        "assets_root" to resolvedAssetsDir.absolutePath,
        "assets_index_name" to assetsIndexName,
        "auth_uuid" to loginUuid,
        "auth_access_token" to loginToken,
        "auth_session" to "token:$loginToken:$loginUuid",
        "user_properties" to "{}",
        "clientid" to clientId,
        "auth_xuid" to loginXuid,
        "user_type" to loginUserType,
        "version_type" to versionType,
        "natives_directory" to nativesDir.absolutePath,
        "launcher_name" to launcherName,
        "launcher_version" to launcherVersion,
        "classpath" to classpathString,
        "classpath_separator" to File.pathSeparator,
        "library_directory" to libDir.absolutePath,
        "resolution_width" to (windowWidth ?: 854).toString(),
        "resolution_height" to (windowHeight ?: 480).toString(),
        "quickPlayPath" to quickPlayPath,
        "quickPlaySingleplayer" to quickPlaySingleplayer,
        "quickPlayMultiplayer" to quickPlayMultiplayer,
        "quickPlayRealms" to quickPlayRealms
    )

    // ---------- 6. 解析参数 ----------
    val argsObj = json.getAsJsonObject("arguments")
    val rawJvmArgs = if (argsObj != null) {
        parseArguments(argsObj.getAsJsonArray("jvm")?.toList() ?: emptyList(), features, vars)
    } else {
        emptyList()
    }
    val gameArgs = if (argsObj != null) {
        parseArguments(argsObj.getAsJsonArray("game")?.toList() ?: emptyList(), features, vars)
    } else {
        // 1.12 及更早版本用 minecraftArguments 字符串
        json.str("minecraftArguments")
            ?.split(" ")
            ?.filter { it.isNotBlank() }
            ?.map { replaceVariables(it, vars) }
            ?: emptyList()
    }
    logger.debug("版本 JSON 参数解析完成 jvmArgs=" + rawJvmArgs.size + "，gameArgs=" + gameArgs.size)

    // 过滤 JSON 里自带的 -cp，统一由 launchMc 注入
    val jvmArgs = mutableListOf<String>()
    var i = 0
    while (i < rawJvmArgs.size) {
        val arg = rawJvmArgs[i]
        if (arg == "-cp" || arg == "-classpath" || arg == "--class-path") {
            i += 2
            continue
        }
        jvmArgs += arg
        i++
    }
    logger.trace("过滤 -cp 后的 JVM 参数数量=" + jvmArgs.size)

    // 新版版本 JSON 会把原生库路径写成 ${natives_directory}/java、/jna、/lwjgl、/netty 等子目录；
    // 原生库是平铺解压到 nativesDir 的，所以把 nativesDir 追加进 java.library.path，
    // 并把 JSON 引用到的临时目录提前建好。
    val normalizedJvmArgs = jvmArgs.map { arg ->
        when {
            arg.startsWith("-Djava.library.path=") -> {
                val value = arg.removePrefix("-Djava.library.path=")
                val parts = value.split(File.pathSeparator).filter { it.isNotBlank() }
                val nativeRoot = nativesDir.absolutePath
                if (nativeRoot in parts) arg
                else "-Djava.library.path=" + (listOf(nativeRoot) + parts).joinToString(File.pathSeparator)
            }
            arg.startsWith("-Djna.tmpdir=") -> ensureDirArg(arg, "-Djna.tmpdir=")
            arg.startsWith("-Dorg.lwjgl.system.SharedLibraryExtractPath=") ->
                ensureDirArg(arg, "-Dorg.lwjgl.system.SharedLibraryExtractPath=")
            arg.startsWith("-Dio.netty.native.workdir=") -> ensureDirArg(arg, "-Dio.netty.native.workdir=")
            else -> arg
        }
    }
    logger.trace("原生库路径参数已归一化 jvmArgs=" + normalizedJvmArgs.size)

    // ---------- 7. logging ----------
    val loggingArgs = mutableListOf<String>()
    json.getAsJsonObject("logging")?.getAsJsonObject("client")?.let { logging ->
        val argTemplate = logging.str("argument")
        val fileObj = logging.getAsJsonObject("file")
        if (argTemplate != null && fileObj != null && fileObj.str("url") != null && fileObj.str("id") != null) {
            val logConfigDir = File(resolvedAssetsDir, "log_configs")
            logConfigDir.mkdirs()
            val logConfigFile = File(logConfigDir, fileObj.str("id")!!)
            if (!logConfigFile.isFile) {
                try {
                    downloadFile(fileObj.str("url")!!, logConfigFile)
                } catch (e: Exception) {
                    logger.warn("下载 log 配置失败，忽略 file=" + logConfigFile.absolutePath + ": " + e.message, e)
                }
            } else {
                logger.trace("log 配置文件已存在 file=" + logConfigFile.absolutePath)
            }
            if (logConfigFile.isFile) {
                loggingArgs += argTemplate.replace("\${path}", logConfigFile.absolutePath)
            }
        }
    }
    logger.debug("启动日志参数数量=" + loggingArgs.size)

    // ---------- 8. 启动 ----------
    val finalJvmArgs = loggingArgs + normalizedJvmArgs + versionSettings.jvmArgs + extraJvmArgs
    val finalGameArgs = gameArgs + versionSettings.gameArgs + extraGameArgs
    logger.info(
        "参数准备完成，交由 launchMc 启动 version=" + id +
            "，classpathCount=" + classpath.size +
            "，jvmArgs=" + finalJvmArgs.size +
            "，gameArgs=" + finalGameArgs.size
    )
    return launchMc(
        javaExecutable = javaPath,
        javaHome = null,
        minMemoryMb = memMin,
        maxMemoryMb = memMax,
        fullscreen = isFullscreen,
        useG1GC = true,
        nativesDirectory = nativesDir,
        extraSystemProperties = emptyMap(),
        extraJvmArgs = finalJvmArgs,
        classpath = classpath.toList(),
        mainClass = mainClass,
        gameDirectory = resolvedGameDir,
        assetsDirectory = resolvedAssetsDir,
        skipGameArgs = true,
        username = "",
        versionName = "",
        uuid = "",
        accessToken = "",
        extraGameArgs = finalGameArgs,
        workingDirectory = resolvedGameDir,
        inheritIO = inheritIO,
        timeout = timeout
    )
}

// ======================================================================
// 十二、独立入口示例
// ======================================================================

fun main() {
    val gameRoot = File("D:\\Desktop\\.minecraft\\")
    val versionsDir = File(gameRoot, "versions")
    println("launcherMc 独立入口启动 gameRoot=" + gameRoot.absolutePath)

    // ---------- 1. 识别可启动版本（xxx.json + xxx.jar）----------
    val versions = getVersionList(versionsDir)
    if (versions.isEmpty()) {
        logger.warn("versions 目录下没有可启动版本 dir=" + versionsDir.absolutePath)
        println("未找到可启动版本：版本文件夹里需要同时存在 <版本名>.json 与 <版本名>.jar")
        return
    }
    println("可启动版本：" + versions.joinToString { it.id })
    val version = getVersion(versionsDir, "BC-26.3")?.takeIf { it.launchable } ?: versions.first()
    println("选定版本 id=" + version.id + "，type=" + version.type + "，inheritsFrom=" + version.inheritsFrom)

    // ---------- 2. 登录（正版登录；注释掉则使用离线账号）----------
    // val account: MicrosoftAccount? = loginMicrosoft { code -> println(code.message) }
    val account: MicrosoftAccount? = null
    val playerName = account?.name ?: "Steve"

    // ---------- 3. 修改版本设置 ----------
    val settings = updateVersionSettings(versionsDir, version.id) { old ->
        old.copy(
            minMemoryMb = 1024,
            maxMemoryMb = 6144,
            width = 1280,
            height = 720
        )
    }
    logger.info("版本设置已更新 id=" + version.id + "，maxMemoryMb=" + settings.maxMemoryMb)

    // ---------- 4. 启动 ----------
    val exitCode = launchMcFromJson(
        versionsDir = versionsDir,
        libDir = File(gameRoot, "libraries"),
        jsonFile = version.jsonFile,
        clientJar = version.jarFile,
        playerName = playerName,
        uuid = account?.uuid ?: offlineUuid(playerName),
        accessToken = account?.accessToken ?: "0",
        account = account,
        settings = settings,
        extraJvmArgs = listOf(
            "-Dfile.encoding=UTF-8",
            "-Dstdout.encoding=UTF-8",
            "-Dstderr.encoding=UTF-8"
        )
    )
    logger.info("Minecraft 已退出，退出码=" + exitCode)
    println("Minecraft 已退出，退出码 = $exitCode")
}
