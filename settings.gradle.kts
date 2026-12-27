gradle.startParameter.excludedTaskNames.addAll(listOf(":buildSrc:testClasses"))

include(":app")

// Build the two checkouts together during development, without publishing an AAR.
if (!providers.gradleProperty("blueprintVersion").isPresent) {
    val localBlueprint = file(providers.gradleProperty("blueprintPath").orElse("../Blueprint").get())
    require(localBlueprint.resolve("library/build.gradle").isFile) {
        "Place the Oblatum Blueprint checkout next to this project or set -PblueprintPath=... " +
            "or -PblueprintVersion=<published tag with IconVariant>."
    }
    includeBuild(localBlueprint) {
        dependencySubstitution {
            substitute(module("com.github.Oblatum:Blueprint")).using(project(":library"))
        }
    }
}
