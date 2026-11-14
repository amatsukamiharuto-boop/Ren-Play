pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "RenPlay"
include(":app")
// Dibuat oleh tools/prepare_renpy.py (salinan modul Android resmi Ren'Py).
include(":renpyandroid")
