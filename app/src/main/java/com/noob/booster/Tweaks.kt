package com.noob.booster

enum class Tier(val level: Int, val label: String) {
    SAFE(1, "Safe"),
    MODERATE(2, "Moderate"),
    AGGRESSIVE(3, "Aggressive");
    companion object { fun from(level: Int) = entries.first { it.level == level } }
}

data class Command(
    val id: String,
    val label: String,
    val tier: Tier,
    val shell: String,
    val revert: String,
    val description: String
)

object Tweaks {

    const val ANIM = "0.5"

    val all: List<Command> = listOf(

        // ---- SAFE ----
        Command("anim_window", "Window animation", Tier.SAFE,
            "settings put global window_animation_scale $ANIM",
            "settings put global window_animation_scale 1.0",
            "Cut window open/close animation duration."),
        Command("anim_transition", "Transition animation", Tier.SAFE,
            "settings put global transition_animation_scale $ANIM",
            "settings put global transition_animation_scale 1.0",
            "Cut activity transition animation."),
        Command("anim_animator", "Animator duration", Tier.SAFE,
            "settings put global animator_duration_scale $ANIM",
            "settings put global animator_duration_scale 1.0",
            "Cut property animator duration."),
        Command("trim_caches", "Trim caches", Tier.SAFE,
            "pm trim-caches 999G",
            "pm trim-caches 0",
            "Clear app cache files."),
        Command("bg_limit", "Background proc limit", Tier.SAFE,
            "settings put global background_process_limit 4",
            "settings put global background_process_limit -1",
            "Cap concurrent background processes."),
        Command("kill_bg", "Kill background apps", Tier.SAFE,
            "am kill-all",
            "",
            "Kill only background processes — foreground untouched."),

        // ---- MODERATE ----
        Command("doze_force_idle", "Force doze idle", Tier.MODERATE,
            "cmd deviceidle force-idle",
            "cmd deviceidle unforce",
            "Push device into doze now; revert wakes it."),
        Command("doze_light", "Doze light maint off", Tier.MODERATE,
            "device_config put device_idle light_after_inactive_to 0",
            "device_config delete device_idle light_after_inactive_to",
            "Skip light-doze window between cycles."),
        Command("jobsched_cap", "JobScheduler relax", Tier.MODERATE,
            "device_config put jobscheduler max_job_count_override 20",
            "device_config delete jobscheduler max_job_count_override",
            "Loosen JobScheduler job-count cap."),
        Command("bg_dexopt", "Background dexopt", Tier.MODERATE,
            "cmd package bg-dexopt-job",
            "",
            "Recompile apps — one-shot, no revert needed."),
        Command("cached_procs", "Cached proc cap", Tier.MODERATE,
            "device_config put activity_manager max_cached_processes 16",
            "device_config delete activity_manager max_cached_processes",
            "Cap cached process count at 16."),

        // ---- AGGRESSIVE ----
        Command("cached_procs_aggr", "Cached proc cap (aggr)", Tier.AGGRESSIVE,
            "device_config put activity_manager max_cached_processes 8",
            "device_config delete activity_manager max_cached_processes",
            "Tighter cached process cap — may cost multitask speed."),
    )

    fun forTier(t: Tier): List<Command> = all.filter { it.tier.level <= t.level }
}
