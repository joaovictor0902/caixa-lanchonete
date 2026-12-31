pluginManagement {
    repositories {
        maven { url = uri("https://dl.google.com/dl/android/maven2/") }
        maven { url = uri("https://repo.huaweicloud.com/repository/maven/") }
        maven {
            url = uri("https://maven.aliyun.com/repository/central")
            content {
                excludeModule("com.google.devtools.ksp", "com.google.devtools.ksp.gradle.plugin")
            }
        }
        maven {
            url = uri("https://maven.aliyun.com/repository/gradle-plugin")
            content {
                excludeModule("com.google.devtools.ksp", "com.google.devtools.ksp.gradle.plugin")
            }
        }
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.google.devtools.ksp") {
                useModule("com.google.devtools.ksp:symbol-processing-gradle-plugin:${requested.version}")
            }
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("https://dl.google.com/dl/android/maven2/") }
        maven { url = uri("https://repo.huaweicloud.com/repository/maven/") }
        maven {
            url = uri("https://maven.aliyun.com/repository/central")
            content {
                excludeModule("com.google.devtools.ksp", "com.google.devtools.ksp.gradle.plugin")
            }
        }
        maven {
            url = uri("https://maven.aliyun.com/repository/gradle-plugin")
            content {
                excludeModule("com.google.devtools.ksp", "com.google.devtools.ksp.gradle.plugin")
            }
        }
    }
}

rootProject.name = "CaixaLanchonete"
include(":app")
