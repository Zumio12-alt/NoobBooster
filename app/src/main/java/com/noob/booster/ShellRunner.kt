package com.noob.booster

import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess

data class ShellResult(val code: Int, val out: String, val err: String) {
    val ok get() = code == 0
}

object ShellRunner {

    fun available(): Boolean =
        try { Shizuku.pingBinder() && Shizuku.checkSelfPermission() == 0 }
        catch (_: Throwable) { false }

    fun run(cmd: String): ShellResult {
        if (!available()) return ShellResult(-1, "", "shizuku unavailable")
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            
            // Append a marker with the exit code to the end of the command
            val fullCmd = "$cmd; echo \"\nEXIT_CODE:\$?\""
            val proc = method.invoke(null, arrayOf("sh", "-c", fullCmd), null, null) as ShizukuRemoteProcess

            // Read the streams directly. This blocks until the shell exits and closes the stream.
            val outStr = proc.inputStream.bufferedReader().use { it.readText() }
            val errStr = proc.errorStream.bufferedReader().use { it.readText() }
            
            val lines = outStr.trim().lines()
            var exitCode = -1
            val cleanOut = StringBuilder()
            
            // Parse the exit code from the end of the output
            for (line in lines) {
                if (line.startsWith("EXIT_CODE:")) {
                    exitCode = line.removePrefix("EXIT_CODE:").trim().toIntOrNull() ?: -1
                } else {
                    cleanOut.appendLine(line)
                }
            }
            
            ShellResult(exitCode, cleanOut.toString(), errStr)
        } catch (t: Throwable) {
            ShellResult(-3, "", t.message ?: "shell error")
        }
    }
}
