package org.pcl_je.launcherMc

import java.io.File
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import java.net.URI
import java.util.concurrent.TimeUnit
import java.util.zip.ZipFile
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger

private val logger: Logger = LogManager.getLogger("Core")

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
    val javaPath: String = when {
        javaHome != null -> File(javaHome, "bin").resolve(
            if (System.getProperty("os.name").lowercase().contains("win")) "java.exe" else "java"
        ).absolutePath
        else -> javaExecutable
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


// ====================== 数据模型 ======================

private val gson = Gson()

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

// ====================== 平台判断 ======================

private fun currentOsName(): String {
    val os = System.getProperty("os.name").lowercase()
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
    val arch = System.getProperty("os.arch").lowercase()
    val normalized = when (arch) {
        "amd64", "x86_64" -> "x86_64"
        "x86", "i386", "i486", "i586", "i686" -> "x86"
        "aarch64", "arm64" -> "arm64"
        else -> arch
    }
    logger.trace("判定当前 CPU 架构 arch=" + arch + " -> " + normalized)
    return normalized
}

// ====================== 规则匹配 ======================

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

// ====================== 库路径计算 ======================

private fun libraryPath(libDir: File, name: String): File {
    val parts = name.split(":")
    val group = parts[0]
    val artifact = parts[1]
    val version = parts[2]
    val classifier = parts.getOrNull(3)
    val groupPath = group.replace('.', '/')
    val fileName = if (classifier != null) "$artifact-$version-$classifier.jar"
    else "$artifact-$version.jar"
    val file = File(libDir, "$groupPath/$artifact/$version/$fileName")
    logger.trace("计算库文件路径 name={} -> {}", name, file.absolutePath)
    return file
}

// ====================== 原生库架构匹配 ======================

/**
 * 判断 natives classifier 是否匹配当前 CPU 架构。
 *
 * Mojang JSON 里 natives 的 classifier 形如：
 *   - natives-windows           -> x86_64
 *   - natives-windows-x86       -> x86
 *   - natives-windows-arm64     -> arm64
 *   - natives-linux             -> x86_64
 *   - natives-macos             -> x86_64
 *   - natives-macos-arm64       -> arm64
 *   - natives-macos-patch       -> x86_64（老 mac patch，非 arm）
 *
 * JSON 的 rules 通常只判断 os.name，不判断 arch，所以必须在这里按架构过滤，
 * 否则 x86 / arm64 / x86_64 三个 jar 会被同时解压到同一目录，互相覆盖。
 */
private fun classifierMatchesArch(classifier: String): Boolean {
    val arch = currentArch()
    val matched = when {
        classifier.endsWith("-x86") -> arch == "x86"
        classifier.endsWith("-arm64") -> arch == "arm64"
        else -> arch == "x86_64"
    }
    logger.trace("natives classifier 架构匹配 classifier=" + classifier + " arch=" + arch + " matched=" + matched)
    return matched
}

// ====================== 变量替换 ======================

private fun replaceVariables(input: String, vars: Map<String, String>): String {
    var r = input
    for ((k, v) in vars) r = r.replace("\${$k}", v)
    logger.trace("变量替换完成 input=" + input + " -> " + r)
    return r
}

// ====================== 参数数组解析 ======================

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
                if (allowed) {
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
    }
    logger.trace("解析参数数组完成 elements=" + elements.size + " resultCount=" + result.size)
    return result
}

// ====================== natives 解压 ======================

private fun extractNatives(nativesJar: File, nativesDir: File) {
    if (!nativesJar.exists()) {
        logger.warn("原生库 jar 不存在，跳过解压 path=${nativesJar.absolutePath}")
        println("[natives] 警告：原生库 jar 不存在，跳过：${nativesJar.absolutePath}")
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
                // 平铺到 natives 目录，方便 java.library.path 与 org.lwjgl.librarypath 都能找到
                val target = File(nativesDir, File(name).name)
                try {
                    zip.getInputStream(entry).use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    logger.trace("已解压原生库 entry={} -> {}", entry.name, target.absolutePath)
                } catch (e: Exception) {
                    logger.error(
                        "原生库解压失败 entry=${entry.name} -> ${target.absolutePath}: ${e.message}",
                        e
                    )
                    println("[natives] 解压失败：${entry.name} -> ${target.absolutePath} : ${e.message}")
                }
            }
        }
    }
    logger.debug("原生库解压完成 jar={}", nativesJar.absolutePath)
}

// ====================== 高层启动函数 ======================

fun launchMcFromJson(
    // 必填
    versionsDir: File,
    libDir: File,
    jsonFile: File,
    playerName: String,
    uuid: String,
    accessToken: String,

    // 认证补充
    clientId: String = "",
    xuid: String = "",
    userType: String = "msa",
    versionType: String = "release",

    // 目录
    gameDir: File = versionsDir.parentFile,
    assetsDir: File = File(gameDir, "assets"),
    nativesDir: File = File(versionsDir, "natives"),
    clientJar: File? = null,

    // 启动器标识
    launcherName: String = "KotlinLauncher",
    launcherVersion: String = "1.0.0",

    // Java 与内存
    javaExecutable: String = "java",
    minMemoryMb: Int = 1024,
    maxMemoryMb: Int = 4096,

    // 窗口与快速游玩
    width: Int? = null,
    height: Int? = null,
    fullscreen: Boolean = false,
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

    logger.info(
        "launchMcFromJson 开始 jsonFile=" + jsonFile.absolutePath +
            "，libDir=" + libDir.absolutePath +
            "，gameDir=" + gameDir.absolutePath +
            "，playerName=" + playerName +
            "，userType=" + userType +
            "，memory=" + minMemoryMb + "-" + maxMemoryMb + "MB"
    )
    val json = gson.fromJson(jsonFile.readText(), JsonObject::class.java)
    val id = json.get("id").asString
    val mainClass = json.get("mainClass").asString
    val assetsIndexName = json.get("assets").asString
    val clientVersion = json.get("clientVersion")?.asString ?: id
    val versionNameForIgnore = clientVersion
    logger.debug(
        "版本 JSON 解析完成 id=" + id +
            "，mainClass=" + mainClass +
            "，assetsIndex=" + assetsIndexName +
            "，clientVersion=" + clientVersion
    )

    val features = mapOf(
        "is_demo_user" to demoMode,
        "has_custom_resolution" to (width != null && height != null),
        "has_quick_plays_support" to quickPlayPath.isNotEmpty(),
        "is_quick_play_singleplayer" to quickPlaySingleplayer.isNotEmpty(),
        "is_quick_play_multiplayer" to quickPlayMultiplayer.isNotEmpty(),
        "is_quick_play_realms" to quickPlayRealms.isNotEmpty()
    )
    logger.trace("版本特性开关 features=" + features)

    // ---------- 遍历 libraries ----------
    val classpath = mutableListOf<File>()
    val nativesJars = mutableListOf<File>()

    for (libEl in json.getAsJsonArray("libraries")) {
        val lib = libEl.asJsonObject
        val name = lib.get("name").asString

        // rules 过滤（os.name / os.arch / features）
        val rulesEl = lib.getAsJsonArray("rules")
        if (rulesEl != null) {
            val rules = rulesEl.map { gson.fromJson(it, Rule::class.java) }
            if (!checkRules(rules, features)) continue
        }

        val jarFile = libraryPath(libDir, name)
        val classifier = name.split(":").getOrNull(3)
        val isNatives = classifier?.startsWith("natives") == true

        if (isNatives) {
            // ★ 关键修复：natives jar 必须按 CPU 架构过滤，
            //   否则 x86 / arm64 / x86_64 三个 jar 会同时解压到同一目录互相覆盖。
            if (classifierMatchesArch(classifier)) {
                nativesJars += jarFile
            } else {
                logger.trace("跳过架构不匹配的 natives 库 name=" + name + "，classifier=" + classifier)
            }
        } else {
            classpath += jarFile
        }
    }
    logger.info(
        "依赖库收集完成 classpathCount=" + classpath.size +
            "，nativesJarCount=" + nativesJars.size
    )

    // ---------- client jar ----------
    val resolvedClientJar = clientJar
        ?: File(versionsDir, "$clientVersion/$clientVersion.jar").takeIf { it.exists() }
        ?: File(versionsDir, "$id/$id.jar").takeIf { it.exists() }
        ?: File(versionsDir, "$clientVersion/$clientVersion.jar")
    logger.debug("确定客户端 jar clientJar=" + resolvedClientJar.absolutePath + "，exists=" + resolvedClientJar.exists())
    classpath += resolvedClientJar

    // ---------- 解压 natives（仅匹配当前架构的）----------
    nativesDir.mkdirs()
    // 清空旧的 natives 目录内容，避免上一次残留的错误架构文件干扰
    nativesDir.listFiles()?.forEach { it.deleteRecursively() }
    logger.debug("清理旧 natives 目录完成 path=" + nativesDir.absolutePath)
    for (jar in nativesJars) extractNatives(jar, nativesDir)
    logger.info("natives 解压完成 dir=" + nativesDir.absolutePath + "，jarCount=" + nativesJars.size)

    // ---------- 变量表 ----------
    val classpathString = classpath.joinToString(File.pathSeparator) { it.absolutePath }
    val vars = mapOf(
        "auth_player_name" to playerName,
        "version_name" to versionNameForIgnore,
        "game_directory" to gameDir.absolutePath,
        "assets_root" to assetsDir.absolutePath,
        "assets_index_name" to assetsIndexName,
        "auth_uuid" to uuid,
        "auth_access_token" to accessToken,
        "clientid" to clientId,
        "auth_xuid" to xuid,
        "user_type" to userType,
        "version_type" to versionType,
        "natives_directory" to nativesDir.absolutePath,
        "launcher_name" to launcherName,
        "launcher_version" to launcherVersion,
        "classpath" to classpathString,
        "classpath_separator" to File.pathSeparator,
        "library_directory" to libDir.absolutePath,
        "resolution_width" to (width?.toString() ?: "854"),
        "resolution_height" to (height?.toString() ?: "480"),
        "quickPlayPath" to quickPlayPath,
        "quickPlaySingleplayer" to quickPlaySingleplayer,
        "quickPlayMultiplayer" to quickPlayMultiplayer,
        "quickPlayRealms" to quickPlayRealms
    )

    // ---------- 解析参数 ----------
    val argsObj = json.getAsJsonObject("arguments")
    val rawJvmArgs = parseArguments(argsObj.getAsJsonArray("jvm").toList(), features, vars)
    val gameArgs = parseArguments(argsObj.getAsJsonArray("game").toList(), features, vars)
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

    // ---------- logging ----------
    val loggingArgs = mutableListOf<String>()
    json.getAsJsonObject("logging")?.getAsJsonObject("client")?.let { logging ->
        val argTemplate = logging.get("argument")?.asString
        val fileObj = logging.getAsJsonObject("file")
        if (argTemplate != null && fileObj != null) {
            val logConfigDir = File(assetsDir, "log_configs")
            logConfigDir.mkdirs()
            val logConfigFile = File(logConfigDir, fileObj.get("id").asString)
            if (!logConfigFile.exists()) {
                try {
                    URI(fileObj.get("url").asString).toURL().openStream().use { input ->
                        logConfigFile.outputStream().use { output -> input.copyTo(output) }
                    }
                } catch (e: Exception) {
                    logger.warn("下载 log 配置失败，忽略 file=" + logConfigFile.absolutePath + ": " + e.message, e)
                    println("[launchMc] 下载 log 配置失败，忽略：${e.message}")
                }
            } else {
                logger.trace("log 配置文件已存在 file=" + logConfigFile.absolutePath)
            }
            if (logConfigFile.exists()) {
                loggingArgs += argTemplate.replace("\${path}", logConfigFile.absolutePath)
            }
        }
    }
    logger.debug("启动日志参数数量=" + loggingArgs.size)

    // ---------- 启动 ----------
    logger.info("参数准备完成，交由 launchMc 启动 version=" + id + "，classpathCount=" + classpath.size)
    return launchMc(
        javaExecutable = javaExecutable,
        minMemoryMb = minMemoryMb,
        maxMemoryMb = maxMemoryMb,
        fullscreen = fullscreen,
        useG1GC = true,
        nativesDirectory = nativesDir,
        extraSystemProperties = emptyMap(),
        extraJvmArgs = loggingArgs + jvmArgs + extraJvmArgs,
        classpath = classpath,
        mainClass = mainClass,
        gameDirectory = gameDir,
        assetsDirectory = assetsDir,
        skipGameArgs = true,
        username = "",
        versionName = "",
        uuid = "",
        accessToken = "",
        extraGameArgs = gameArgs + extraGameArgs,
        workingDirectory = gameDir,
        inheritIO = inheritIO,
        timeout = timeout
    )
}


fun main() {
    val gameRoot = File("D:\\Desktop\\.minecraft\\")
    logger.info("launcherMc 独立入口启动 gameRoot=" + gameRoot.absolutePath)

    val exitCode = launchMcFromJson(
        versionsDir = File(gameRoot, "versions"),
        libDir = File(gameRoot, "libraries"),
        jsonFile = File(gameRoot, "versions/1.21.1/1.21.1.json"),
        playerName = "Steve",
        uuid = "00000000000000000000000000000000",
        accessToken = "offline-token",
        clientJar = File(gameRoot, "versions/1.21.1/1.21.1.jar"),
        maxMemoryMb = 6144,
        width = 1280,
        height = 720,
        quickPlayMultiplayer = "play.example.com:25565",
        extraJvmArgs = listOf(
            "-Dfile.encoding=UTF-8",
            "-Dstdout.encoding=UTF-8",
            "-Dstderr.encoding=UTF-8"
        )
    )
    logger.info("Minecraft 已退出，退出码=" + exitCode)
    println("Minecraft 已退出，退出码 = $exitCode")
}