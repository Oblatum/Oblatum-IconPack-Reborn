import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.*
import org.gradle.process.ExecOperations
import javax.inject.Inject

abstract class IconVariantTask : DefaultTask() {
    @get:Inject abstract val runner: ExecOperations
    @get:InputFile abstract val script: RegularFileProperty
    @get:InputFile abstract val catalog: RegularFileProperty
    @get:OutputDirectory abstract val assetsDir: DirectoryProperty
    @get:Input val python: String = System.getenv("PYTHON") ?: "python3"
}

abstract class GenerateIconMappings : IconVariantTask() {
    @get:InputFile abstract val appfilter: RegularFileProperty
    @get:InputFile abstract val picker: RegularFileProperty
    @get:OutputDirectory abstract val resDir: DirectoryProperty
    @get:Input abstract val preview: Property<Boolean>

    @TaskAction fun generate() {
        runner.exec {
            commandLine(python, script.get().asFile, "prepare",
                "--res", resDir.get().asFile, "--assets", assetsDir.get().asFile)
            if (preview.get()) args("--preview")
        }
    }
}

abstract class GenerateIconSplits : IconVariantTask() {
    @get:InputFile abstract val symbols: RegularFileProperty
    @get:InputFile abstract val platform: RegularFileProperty
    @get:Input abstract val tools: Property<String>
    @get:Input abstract val appId: Property<String>
    @get:Input abstract val version: Property<Int>
    @get:Input abstract val minSdk: Property<Int>
    @get:Optional @get:InputFile abstract val store: RegularFileProperty
    @get:Optional @get:Input abstract val alias: Property<String>
    @get:Internal abstract val storePassword: Property<String>
    @get:Internal abstract val keyPassword: Property<String>

    @TaskAction fun generate() {
        if (!store.isPresent || !alias.isPresent || !storePassword.isPresent || !keyPassword.isPresent) {
            throw GradleException("Icon splits must match the base signature. Set OBLATUM_KEYSTORE and " +
                "SIGNING_KEY_ALIAS, SIGNING_STORE_PASSWORD, SIGNING_KEY_PASSWORD, or build a local " +
                "preview using -PoblatumPreview=true.")
        }
        runner.exec {
            environment("SIGNING_STORE_PASSWORD", storePassword.get())
            environment("SIGNING_KEY_PASSWORD", keyPassword.get())
            commandLine(python, script.get().asFile, "build",
                "--symbols", symbols.get().asFile, "--platform", platform.get().asFile,
                "--tools", tools.get(), "--package", appId.get(), "--version", version.get(),
                "--min-sdk", minSdk.get(), "--store", store.get().asFile, "--key-alias", alias.get(),
                "--out", assetsDir.get().asFile)
        }
    }
}
