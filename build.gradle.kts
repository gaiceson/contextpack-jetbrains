import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

val idePath: String = providers.gradleProperty("idePath").orElse("/workspace/.local/opt/idea").get()

group = "com.ohtoson"
version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // Local IntelliJ IDEA Community 2024.1.7 (IC-241.19416.15) installation
        local(idePath)
        // Note: the IntelliJ Platform test framework (BasePlatformTestCase etc.) is not added here;
        // core logic is pure Java and is unit-tested with JUnit 5. Platform-level checks are done
        // with buildPlugin + verifyPlugin.
    }
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

intellijPlatform {
    pluginConfiguration {
        id = "com.ohtoson.contextpack"
        name = "ContextPack - AI Code Context & Secret Masker"
        version = project.version.toString()

        ideaVersion {
            sinceBuild = "241"
            // untilBuild intentionally left unset: open-ended compatibility (2024.1+)
        }
    }

    pluginVerification {
        ides {
            local(idePath)
        }
    }
}

tasks {
    test {
        useJUnitPlatform()
        systemProperty("java.awt.headless", "true")
        maxHeapSize = "1024m"
    }

    buildSearchableOptions {
        enabled = false
    }

    named("prepareJarSearchableOptions") {
        enabled = false
    }

    named("jarSearchableOptions") {
        enabled = false
    }
}
