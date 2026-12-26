plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.licenser)
    alias(libs.plugins.shadow)
    alias(libs.plugins.spotless)
}

group = "org.sinytra"
version = "${libs.versions.loader.get()}+${libs.versions.fabric.get()}+${libs.versions.minecraft.get()}"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    withSourcesJar()
}

sourceSets.main {
    java.srcDir("src/main/legacyJava")
}

val mapping by sourceSets.creating
val clientMappings by configurations.creating
val serverMappings by configurations.creating
val yarnMappings by configurations.creating
val shade by configurations.creating

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net")
    maven("https://maven.neoforged.net/releases")
    maven("https://libraries.minecraft.net")

    // The version manifest identifies the two ProGuard mapping files by content hash.
    ivy("https://piston-data.mojang.com/v1/objects") {
        patternLayout {
            artifact("[revision]/[artifact].[ext]")
        }
        metadataSources {
            artifact()
        }
        content {
            includeGroup("mojang.mappings")
        }
    }
}

dependencies {
    clientMappings("mojang.mappings:client:${libs.versions.clientMappings.get()}@txt")
    serverMappings("mojang.mappings:server:${libs.versions.serverMappings.get()}@txt")
    yarnMappings(libs.yarn)
    "mappingImplementation"(libs.mapping.io)

    api(libs.srgutils)
    implementation(libs.sat4j)
    shade(libs.srgutils)
    shade(libs.sat4j)

    compileOnly(libs.fml)
    // Use the compile-time constants from Fabric. NeoForge supplies Mixin at runtime.
    compileOnly(libs.mixin)
    testCompileOnly(libs.mixin)
    compileOnly(libs.annotations)
    testCompileOnly(libs.annotations)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

val mappingOutput = layout.buildDirectory.dir("generated/mappings")
val generateMappings by tasks.registering(JavaExec::class) {
    classpath = mapping.runtimeClasspath
    mainClass = "org.sinytra.loader.GenerateMappings"

    inputs.files(clientMappings, serverMappings, yarnMappings).withPathSensitivity(PathSensitivity.NONE)
    outputs.dir(mappingOutput)
    doFirst {
        args(
            clientMappings.singleFile,
            serverMappings.singleFile,
            yarnMappings.singleFile,
            mappingOutput.get().asFile
        )
    }
}

tasks {
    processResources {
        from(generateMappings)
        val fabricVersion = libs.versions.fabric.get()
        inputs.property("fabricVersion", fabricVersion)
        filesMatching("net/fabricmc/loader/fabric_loader_version") {
            expand("fabric_loader_version" to fabricVersion)
        }
        exclude("META-INF/MANIFEST.MF")
    }

    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }

    withType<Jar>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }

    listOf(jar, shadowJar).forEach { archive ->
        archive.configure {
            manifest.attributes(
                "FMLModType" to "LIBRARY",
                "Automatic-Module-Name" to "net.fabricmc.loader",
                "Implementation-Version" to project.version
            )
        }
    }

    shadowJar {
        configurations = listOf(shade)
        relocate("net.neoforged.srgutils", "reloc.net.neoforged.srgutils")
        relocate("org.sat4j", "reloc.org.sat4j")
        archiveClassifier.set("full")
    }

    assemble {
        dependsOn(shadowJar)
    }

    test {
        useJUnitPlatform()
    }
}

license {
    header("HEADER")
    exclude("net/fabricmc/loader/impl/lib/gson/**")
    exclude("**/*.properties")
}

spotless {
    ratchetFrom("29b610cb7394e5702a6b99b5081218186acc8c6f")
    java {
        target("src/**/*.java")
        eclipse("4.35").configFile("codeformat/eclipse.xml")
        importOrderFile("codeformat/loader.importorder")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }

    repositories {
        providers.environmentVariable("MAVEN_URL").orNull?.let { endpoint ->
            maven(endpoint) {
                credentials {
                    username = providers.environmentVariable("MAVEN_USER").orNull
                    password = providers.environmentVariable("MAVEN_PASSWORD").orNull
                }
            }
        }
    }
}
