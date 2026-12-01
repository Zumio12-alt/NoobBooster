package com.noob.booster

object SuspendCandidates {

    private val knownBloat = setOf(
        "com.realme.as.activitycontainer",
        "com.coloros.assistantscreen",
        "com.coloros.healthcheck",
        "com.oplus.ota",
        "com.google.android.apps.turbo",
        "com.facebook.appmanager",
        "com.facebook.services",
        "com.facebook.system",
        "com.instagram.android",
        "com.tencent.soter.soterserver"
    )

    fun detect(): List<Pair<String, String>> {
        val r = ShellRunner.run("pm list packages")
        if (!r.ok) return emptyList()
        val installed = r.out.lineSequence()
            .mapNotNull { it.removePrefix("package:") }
            .toSet()
        return knownBloat.intersect(installed).map { it to "bloat" }
    }

    fun heavyBackground(): List<Pair<String, String>> {
        val r = ShellRunner.run("top -b -n 1 -o %CPU")
        if (!r.ok) return emptyList()
        return r.out.lineSequence()
            .drop(5)
            .mapNotNull { line ->
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size < 9) null
                else {
                    val cpu = parts[8].toDoubleOrNull() ?: return@mapNotNull null
                    val pkg = parts.lastOrNull() ?: return@mapNotNull null
                    if (cpu > 5.0 && pkg != "top" && !pkg.startsWith("system_"))
                        pkg to "CPU ${cpu}%"
                    else null
                }
            }
            .distinctBy { it.first }
            .take(12)
            .toList()
    }
}
