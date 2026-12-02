package com.noob.booster

import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
import java.util.concurrent.TimeUnit

data class ShellResult(val code: Int, val out: String, val err: String) {
    val ok get() = code == 0
}

object ShellRunner {

    fun available(): Boolean =
        try { Shizuku.pingBinder() && Shizuku.checkSelfPermission() == 0 }
        catch (_: Throwable) { false }

    fun run(cmd: String, timeoutMs: Long = 10_000): ShellResult {
        if (!available()) return ShellResult(-1, "", "shizuku unavailable")
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            val proc = method.invoke(null, arrayOf("sh", "-c", cmd), null, null) as ShizukuRemoteProcess

            val outBuilder = StringBuilder()
            val errBuilder = StringBuilder()
            val t1 = Thread { proc.inputStream.bufferedReader().forEachLine { outBuilder.appendLine(it) } }
            val t2 = Thread { proc.errorStream.bufferedReader().forEachLine { errBuilder.appendLine(it) } }
            t1.start(); t2.start()

            val finished = proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                proc.destroy()
                return ShellResult(-2, outBuilder.toString(), "timeout")
            }
            t1.join(1000); t2.join(1000)
            ShellResult(proc.exitValue(), outBuilder.toString(), errBuilder.toString())
        } catch (t: Throwable) {
            ShellResult(-3, "", t.message ?: "shell error")
        }
    }
}
