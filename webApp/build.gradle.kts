import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.Base64
import java.util.zip.GZIPOutputStream

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    wasmJs {
        browser {
            commonWebpackConfig { outputFileName = "webApp.js" }
        }
        binaries.executable()
    }

    sourceSets {
        wasmJsMain.dependencies {
            implementation(project(":shared"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.browser)
        }
    }
}

/** The site as it's published: what webpack made, with the service worker that keeps it for use without a connection. */
val buildSite = tasks.register<BuildSite>("site") {
    group = "distribution"
    description = "Builds the website into build/site."
    dependsOn("wasmJsBrowserDistribution")
    built = layout.buildDirectory.dir("dist/wasmJs/productionExecutable")
    serviceWorker = layout.projectDirectory.file("service-worker.js")
    site = layout.buildDirectory.dir("site")
}

/** What a first visit downloads. If it's worth more than this, raise it on purpose (docs/development.md). */
tasks.register<CheckSiteSize>("checkSiteSize") {
    group = "verification"
    description = "Fails when a first visit downloads more than the limit."
    site = buildSite.flatMap { it.site }
    maxKilobytes = 5_250
}

abstract class BuildSite : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val built: DirectoryProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val serviceWorker: RegularFileProperty

    @get:OutputDirectory
    abstract val site: DirectoryProperty

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun build() {
        files.sync {
            from(built)
            into(site)
        }
        val root = site.get().asFile
        val kept = keptFiles(root)

        // The browser would only find these out one after the other: webApp.js, then Wasm, then the fonts.
        val fetched = kept.keys.filter { it.endsWith(".wasm") } + kept.keys.filter { it.endsWith(".ttf") }
        val preloads = listOf("""<link rel="preload" href="webApp.js" as="script">""") +
            fetched.map { """<link rel="preload" href="$it" as="fetch" crossorigin>""" }
        // Before the hashes: this changes index.html.
        root.resolve("index.html").fill(Regex("<!-- preloads.*?-->"), preloads.joinToString("\n    "))

        val hashes = kept.entries.joinToString(",\n", prefix = "{\n", postfix = "\n}") { (path, file) ->
            val hash = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(file.readBytes()))
            """    "$path": "$hash""""
        }
        serviceWorker.get().asFile.copyTo(root.resolve("service-worker.js")).fill(Regex("""\{/\* files \*/}"""), hashes)
    }

    private fun File.fill(place: Regex, text: String) {
        val before = readText()
        check(place.findAll(before).count() == 1) { "$name should have one place for $place" }
        writeText(before.replace(place, Regex.escapeReplacement(text)))
    }

    companion object {
        /** What the app needs to run, by its address. Not what only developers or the home screen ask for. */
        fun keptFiles(site: File): Map<String, File> = site.walkTopDown()
            .filter { it.isFile }
            .associateBy { it.relativeTo(site).invariantSeparatorsPath }
            .filterKeys { path ->
                path != "service-worker.js" && !path.endsWith(".map") && !path.endsWith(".LICENSE.txt") &&
                    !path.endsWith(".DS_Store") && !(path.startsWith("icons/") && path.endsWith(".png"))
            }
            .toSortedMap()
    }
}

abstract class CheckSiteSize : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val site: DirectoryProperty

    @get:Input
    abstract val maxKilobytes: Property<Int>

    @TaskAction
    fun check() {
        val sizes = BuildSite.keptFiles(site.get().asFile).mapValues { (_, file) -> gzipped(file.readBytes()) }
        val total = sizes.values.sum() / 1000
        val largest = sizes.entries.sortedByDescending { it.value }.take(4).joinToString("\n") { (path, size) -> "  ${size / 1000} kB  $path" }
        val report = "A first visit downloads $total kB, gzipped. The limit is ${maxKilobytes.get()} kB.\n$largest"
        if (total > maxKilobytes.get()) throw GradleException(report)
        logger.lifecycle(report)
    }

    private fun gzipped(bytes: ByteArray): Int =
        ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(bytes) } }.size()
}
