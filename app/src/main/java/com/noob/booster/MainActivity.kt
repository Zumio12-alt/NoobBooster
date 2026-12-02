package com.noob.booster

import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private val REQ = 4242
    private lateinit var engine: BoostEngine

    private lateinit var tierSlider: SeekBar
    private lateinit var tierLabel: TextView
    private lateinit var boostBtn: Button
    private lateinit var revertBtn: Button
    private lateinit var diagBtn: Button
    private lateinit var thermalBtn: Button
    private lateinit var status: TextView
    private lateinit var appList: ListView

    private var packages = mutableListOf<String>()
    private var appNames = mutableListOf<String>()

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { req, grant ->
        if (req == REQ) {
            status.text = if (grant == PackageManager.PERMISSION_GRANTED)
                "Shizuku granted. Ready." else "Shizuku denied."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        engine = BoostEngine(this)

        tierSlider = findViewById(R.id.tier_slider)
        tierLabel = findViewById(R.id.tier_label)
        boostBtn = findViewById(R.id.boost_btn)
        revertBtn = findViewById(R.id.revert_btn)
        diagBtn = findViewById(R.id.diag_btn)
        thermalBtn = findViewById(R.id.thermal_btn)
        status = findViewById(R.id.status)
        appList = findViewById(R.id.app_list)

        Shizuku.addRequestPermissionResultListener(shizukuListener)
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED)
            Shizuku.requestPermission(REQ)

        tierSlider.max = 2
        tierSlider.progress = 0
        tierLabel.text = "Tier: Safe"
        tierSlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                tierLabel.text = "Tier: " + Tier.from(p + 1).label
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        boostBtn.setOnClickListener { preflightAndBoost() }
        revertBtn.setOnClickListener { doRevert() }
        diagBtn.setOnClickListener { doDiagnostics() }
        thermalBtn.setOnClickListener {
            startForegroundService(Intent(this, ThermalService::class.java))
            status.text = "Thermal watch started."
        }

package com.noob.booster

import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private val REQ = 4242
    private lateinit var engine: BoostEngine

    private lateinit var tierSlider: SeekBar
    private lateinit var tierLabel: TextView
    private lateinit var boostBtn: Button
    private lateinit var revertBtn: Button
    private lateinit var diagBtn: Button
    private lateinit var thermalBtn: Button
    private lateinit var status: TextView
    private lateinit var appList: ListView

    private var packages = mutableListOf<String>()
    private var appNames = mutableListOf<String>()

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { req, grant ->
        if (req == REQ) {
            status.text = if (grant == PackageManager.PERMISSION_GRANTED)
                "Shizuku granted. Ready." else "Shizuku denied."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        engine = BoostEngine(this)

        tierSlider = findViewById(R.id.tier_slider)
        tierLabel = findViewById(R.id.tier_label)
        boostBtn = findViewById(R.id.boost_btn)
        revertBtn = findViewById(R.id.revert_btn)
        diagBtn = findViewById(R.id.diag_btn)
        thermalBtn = findViewById(R.id.thermal_btn)
        status = findViewById(R.id.status)
        appList = findViewById(R.id.app_list)

        Shizuku.addRequestPermissionResultListener(shizukuListener)
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED)
            Shizuku.requestPermission(REQ)

        tierSlider.max = 2
        tierSlider.progress = 0
        tierLabel.text = "Tier: Safe"
        tierSlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                tierLabel.text = "Tier: " + Tier.from(p + 1).label
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        boostBtn.setOnClickListener { preflightAndBoost() }
        revertBtn.setOnClickListener { doRevert() }
        diagBtn.setOnClickListener { doDiagnostics() }
        thermalBtn.setOnClickListener {
            startForegroundService(Intent(this, ThermalService::class.java))
            status.text = "Thermal watch started."
        }

        loadApps()
    }

    private fun loadApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null)
        intent.addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = pm.queryIntentActivities(intent, 0)

        packages.clear()
        appNames.clear()

        for (info in resolveInfos) {
            val pkg = info.activityInfo.packageName
            if (pkg != packageName) { // Don't list ourselves
                packages.add(pkg)
                appNames.add(info.loadLabel(pm).toString())
            }
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, appNames)
        appList.adapter = adapter

        appList.setOnItemClickListener { _, _, position, _ ->
            launchGame(packages[position], appNames[position])
        }
    }

    private fun launchGame(pkg: String, name: String) {
        status.text = "Boosting for $name..."
        val tier = Tier.from(tierSlider.progress + 1)
        
        Thread {
            if (ShellRunner.available()) {
                engine.boost(tier, emptyList(), emptyList(), emptyList())
            }
            runOnUiThread {
                status.text = "Launching $name..."
                val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) startActivity(launchIntent)
            }
        }.start()
    }

    private fun preflightAndBoost() {
        val tier = Tier.from(tierSlider.progress + 1)
        if (!ShellRunner.available()) { status.text = "Shizuku not available."; return }
        val battery = (getSystemService(BATTERY_SERVICE) as BatteryManager)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        if (battery in 0..14) {
            AlertDialog.Builder(this).setTitle("Battery low")
                .setMessage("Battery $battery%. Continue anyway?")
                .setPositiveButton("Continue") { _, _ -> doBoost(tier, emptyList(), emptyList(), emptyList()) }
                .setNegativeButton("Cancel", null).show()
            return
        }
        doBoost(tier, emptyList(), emptyList(), emptyList())
    }

    private fun doBoost(tier: Tier, s: List<String>, f: List<String>, a: List<String>) {
        status.text = "Boosting ${tier.label}…"
        Thread {
            val outcomes = engine.boost(tier, s, f, a)
            val ok = outcomes.count { it.ok }
            runOnUiThread {
                status.text = "Done — $ok/${outcomes.size}. Tier ${tier.label}."
                AlertDialog.Builder(this).setTitle("Results")
                    .setMessage(outcomes.joinToString("\n") {
                        "${if (it.ok) "✓" else "✗"} ${it.label}${if (it.detail.isNotBlank()) " — ${it.detail}" else ""}"
                    }).setPositiveButton("OK", null).show()
            }
        }.start()
    }

    private fun doRevert() {
        if (!ShellRunner.available()) { status.text = "Shizuku not available."; return }
        status.text = "Reverting…"
        Thread {
            val o = engine.revert()
            runOnUiThread {
                status.text = "Reverted ${o.size} change(s)."
                AlertDialog.Builder(this).setTitle("Revert")
                    .setMessage(o.joinToString("\n") { "${if (it.ok) "✓" else "✗"} ${it.label}" })
                    .setPositiveButton("OK", null).show()
            }
        }.start()
    }

    private fun doDiagnostics() {
        if (!ShellRunner.available()) { status.text = "Shizuku not available."; return }
        Thread {
            val mem = ShellRunner.run("dumpsys meminfo | head -40").out
            val th = ShellRunner.run("dumpsys thermalservice | head -25").out
            val top = ShellRunner.run("top -b -n 1 -m 8").out
            runOnUiThread {
                AlertDialog.Builder(this).setTitle("Diagnostics")
                    .setMessage("=== MEM ===\n$mem\n=== THERMAL ===\n$th\n=== TOP ===\n$top")
                    .setPositiveButton("OK", null).show()
            }
        }.start()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuListener)
        super.onDestroy()
    }
}
