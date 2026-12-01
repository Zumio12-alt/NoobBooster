package com.noob.booster

import android.content.Context
import android.content.SharedPreferences

class BoostEngine(ctx: Context) {

    private val prefs: SharedPreferences =
        ctx.getSharedPreferences("noob_booster", Context.MODE_PRIVATE)

    data class Outcome(val id: String, val label: String, val ok: Boolean, val detail: String)

    fun boost(
        tier: Tier,
        suspendPkgs: List<String>,
        forceStopPkgs: List<String>,
        appopsPkgs: List<String>
    ): List<Outcome> {
        val out = mutableListOf<Outcome>()

        // 1. Static tweaks
        for (c in Tweaks.forTier(tier)) {
            val r = ShellRunner.run(c.shell)
            prefs.edit().putBoolean("applied_${c.id}", r.ok).apply()
            out += Outcome(c.id, c.label, r.ok, (r.err.ifBlank { r.out }).trim())
        }

        // 2. AppOps deny background (Moderate+)
        if (tier.level >= Tier.MODERATE.level) {
            for (pkg in appopsPkgs) {
                val r = ShellRunner.run("cmd appops set $pkg RUN_ANY_IN_BACKGROUND deny")
                if (r.ok) prefs.edit().putBoolean("appops_$pkg", true).apply()
                out += Outcome("appops_$pkg", "Deny bg run $pkg", r.ok, r.err.ifBlank { r.out })
            }
        }

        // 3. Suspend (Aggressive)
        if (tier.level >= Tier.AGGRESSIVE.level) {
            for (pkg in suspendPkgs) {
                val r = ShellRunner.run("cmd package suspend --user 0 $pkg")
                if (r.ok) prefs.edit().putBoolean("suspended_$pkg", true).apply()
                out += Outcome("suspend_$pkg", "Suspend $pkg", r.ok, r.err.ifBlank { r.out })
            }
            for (pkg in forceStopPkgs) {
                val r = ShellRunner.run("am force-stop $pkg")
                if (r.ok) prefs.edit().putBoolean("fstopped_$pkg", true).apply()
                out += Outcome("fstop_$pkg", "Force-stop $pkg", r.ok, r.err.ifBlank { r.out })
            }
            // 4. Memory pressure trim
            val memAvailKb = readMemAvailableKb()
            if (memAvailKb in 1 until 300_000) {
                val topPids = topMemoryPids(limit = 3)
                for (pid in topPids) {
                    val r = ShellRunner.run("am send-trim-memory $pid RUNNING_LOW")
                    out += Outcome("trim_$pid", "Trim memory pid $pid", r.ok, r.err.ifBlank { r.out })
                }
            }
        }

        // 5. Persist profile
        saveProfile(tier, suspendPkgs, forceStopPkgs, appopsPkgs)
        return out
    }

    fun revert(): List<Outcome> {
        val out = mutableListOf<Outcome>()

        for (c in Tweaks.all) {
            if (c.revert.isBlank()) continue
            if (!prefs.getBoolean("applied_${c.id}", false)) continue
            val r = ShellRunner.run(c.revert)
            out += Outcome(c.id, "revert ${c.label}", r.ok, r.err.ifBlank { r.out })
            prefs.edit().putBoolean("applied_${c.id}", false).apply()
        }

        for ((k, v) in prefs.all) {
            if (v != true) continue
            when {
                k.startsWith("suspended_") -> {
                    val pkg = k.removePrefix("suspended_")
                    val r = ShellRunner.run("cmd package unsuspend --user 0 $pkg")
                    out += Outcome("unsuspend_$pkg", "Unsuspend $pkg", r.ok, r.err.ifBlank { r.out })
                    prefs.edit().putBoolean(k, false).apply()
                }
                k.startsWith("appops_") -> {
                    val pkg = k.removePrefix("appops_")
                    val r = ShellRunner.run("cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow")
                    out += Outcome("appops_undo_$pkg", "Restore bg $pkg", r.ok, r.err.ifBlank { r.out })
                    prefs.edit().putBoolean(k, false).apply()
                }
                k.startsWith("fstopped_") -> {
                    prefs.edit().putBoolean(k, false).apply()
                }
            }
        }
        return out
    }

    private fun saveProfile(tier: Tier, s: List<String>, f: List<String>, a: List<String>) {
        prefs.edit()
            .putInt("profile_tier", tier.level)
            .putStringSet("profile_suspend", s.toSet())
            .putStringSet("profile_fstop", f.toSet())
            .putStringSet("profile_appops", a.toSet())
            .apply()
    }

    fun loadProfile(): Triple<Tier, Set<String>, Set<String>> {
        val tier = Tier.from(prefs.getInt("profile_tier", 1))
        val s = prefs.getStringSet("profile_suspend", emptySet()) ?: emptySet()
        val f = prefs.getStringSet("profile_fstop", emptySet()) ?: emptySet()
        return Triple(tier, s, f)
    }

    private fun readMemAvailableKb(): Int {
        val r = ShellRunner.run("cat /proc/meminfo | grep MemAvailable")
        if (!r.ok) return -1
        return Regex("(\\d+)").find(r.out)?.value?.toIntOrNull() ?: -1
    }

    private fun topMemoryPids(limit: Int): List<Int> {
        val r = ShellRunner.run("dumpsys meminfo | grep -E '^ *[0-9]+' | sort -k3 -nr | head -$limit")
        if (!r.ok) return emptyList()
        return r.out.lineSequence()
            .mapNotNull { Regex("^\\s*(\\d+)").find(it)?.value?.trim()?.toIntOrNull() }
            .toList()
    }
}
