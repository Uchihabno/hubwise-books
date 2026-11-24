// Projeto Android do HubWise Books (Etapa 2).
// Decisão E1: um módulo só. A pasta android/app é ao mesmo tempo o projeto e o app.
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
rootProject.name = "hubwise-books"
