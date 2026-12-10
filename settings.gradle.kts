pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }

rootProject.name = "Sonavo"

include(":app")

// core: sem telas, reutilizável
include(":core:model", ":core:common", ":core:designsystem")
include(":core:database", ":core:data", ":core:network")
include(":core:player", ":core:updater")

// feature: uma tela/fluxo por módulo
include(":feature:home", ":feature:search", ":feature:library")
include(":feature:playlists", ":feature:nowplaying", ":feature:coverflow")
include(":feature:downloads", ":feature:settings")

// Futuro (não criar agora): :feature:auth, :core:sync
