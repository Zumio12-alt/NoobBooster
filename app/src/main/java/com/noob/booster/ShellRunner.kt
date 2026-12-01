package com.noob.booster

import rikka.shizuku.Shizuku
import java.io.BufferedReader

data class ShellResult(val code: Int, val out: String, val err: String) {
    val ok get() = code == 0
}

object ShellRunner {

    fun available(): Boolean =
        try { Shizuku.pingBinder() && Shizuku.checkSelfPermission() == 0 }
        catch (_: Throwable) { false }

    fun run(cmd: String, timeoutMs: Long = 20_000): ShellResult {
        if (!available()) return ShellResult(-1, "", "shizuku unavailable")
        return try {
            val proc = Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null)
            val out = proc.inputStream.bufferedReader().use(BufferedReader::readText)
            val err = proc.errorStream.bufferedReader().use(BufferedReader::readText)
            val finished = proc.waitFor()
            if (!finished) { proc.destroy(); ShellResult(-2, out, "timeout") }
            else ShellResult(proc.exitValue(), out, err)
        } catch (t: Throwable) {
            ShellResult(-3, "", t.message ?: "shell error")
        }
    }
}
