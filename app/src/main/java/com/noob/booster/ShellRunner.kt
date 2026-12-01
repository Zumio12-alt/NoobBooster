package com.noob.booster

import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
import java.io.BufferedReader
import java.util.concurrent.TimeUnit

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
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            val proc = method.invoke(null, arrayOf("sh", "-c", cmd), null, null) as ShizukuRemoteProcess

            val out = proc.inputStream.bufferedReader().use(BufferedReader::readText)
            val err = proc.errorStream.bufferedReader().use(BufferedReader::readText)
            
            val finished = proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) { 
                proc.destroy() 
                ShellResult(-2, out, "timeout") 
            } else {
                ShellResult(proc.exitValue(), out, err)
            }
        } catch (t: Throwable) {
            ShellResult(-3, "", t.message ?: "shell error")
        }
    }
}
