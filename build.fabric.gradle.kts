plugins {
    // Applies the Loom variant that matches the Minecraft version.
    id("dev.kikugie.loom-back-compat")
}

val node = project.name
val target = LegacyTarget(sc.current.version, "fabric", { sc.current.parsed >= it }, { runCatching { sc.properties[it] }.getOrNull() })
// Unobfuscated versions have no remapping, so mods go on the plain configurations.
val unobfuscated = loomx.isUnobfuscated
val modImplementation = if (unobfuscated) "implementation" else "modImplementation"

industrialLegacy(target, mapOf(
    "loader_range" to target.prop("deps.fabric_loader"),
))

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/") { name = "FabricMC" }
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    loomx.applyMojangMappings()

    modImplementation("net.fabricmc:fabric-loader:${target.prop("deps.fabric_loader")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${target.prop("deps.fabric_api")}")
}

loom {
    fabricModJsonPath = rootProject.file("src/overlays/fabric/fabric.mod.json")

    runConfigs.all {
        runDirectory = rootProject.file("run/$node")
        vmArgs("-Xmx3G")
    }
}

collectJar(target, loomx.modJar.flatMap { it.archiveFile })
