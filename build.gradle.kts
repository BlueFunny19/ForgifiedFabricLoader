// Modified for NeoForge 26.3 by BlueFunny and OpenAI Codex on 2026-12-30.
plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.moddev)
    alias(libs.plugins.licenser)
    alias(libs.plugins.spotless)
}

group = "org.sinytra"
version = "${libs.versions.loader.get()}+${libs.versions.fabric.get()}+${libs.versions.minecraft.get()}"

spotless {
    ratchetFrom("41d95140890c0e333d7b6e69ae33005fe98067e0")
    java {
        target("src/**/*.java")
        eclipse("4.35").configFile("codeformat/eclipse.xml")
        importOrderFile("codeformat/loader.importorder")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}

license {
    header("HEADER")
    exclude("net/fabricmc/loader/impl/lib/gson/**")
    exclude("**/*.properties")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withSourcesJar()
}

sourceSets {
    main {
        java {
            srcDir("src/main/legacyJava")
        }
    }
}

neoForge {
    enable {
        version = libs.versions.neoforge.get()
        isDisableRecompilation = true
    }
}

repositories {
    mavenCentral()
    maven {
        name = "FabricMC"
        url = uri("https://maven.fabricmc.net")
    }
    maven {
        name = "Mojank"
        url = uri("https://libraries.minecraft.net/")
    }
    maven {
        name = "NeoForged"
        url = uri("https://maven.neoforged.net/releases")
    }
}

dependencies {
    testCompileOnly(libs.annotations)
    testCompileOnly(libs.mixin)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
    withType<Jar>().configureEach {
        from("LICENSE") {
            into("META-INF/licenses")
            rename { "ForgifiedFabricLoader.txt" }
        }
    }

    jar {
        manifest.attributes(
            "FMLModType" to "LIBRARY",
            "Automatic-Module-Name" to "net.fabricmc.loader",
            "Implementation-Version" to archiveVersion.get()
        )
    }

    test {
        useJUnitPlatform()
    }

    processResources {
        val fabricVersion = libs.versions.fabric.get()
        inputs.property("fabricVersion", fabricVersion)
        filesMatching("net/fabricmc/loader/fabric_loader_version") {
            expand("fabric_loader_version" to fabricVersion)
        }
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}
