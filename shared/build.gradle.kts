plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm()
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation("io.github.panpf.sketch4:sketch-compose:4.7.0")
            implementation("io.github.panpf.sketch4:sketch-svg:4.7.0")
            implementation("io.github.panpf.sketch4:sketch-compose-resources:4.7.0")
            implementation("com.google.code.gson:gson:2.15.0")
            implementation("org.apache.logging.log4j:log4j-core:3.0.0-beta3")
            // log4j-core 3.0.0-beta3 的 BOM 把 API 钉在 2.24.1 上，这里与它对齐。
            implementation("org.apache.logging.log4j:log4j-api:2.24.1")
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}
