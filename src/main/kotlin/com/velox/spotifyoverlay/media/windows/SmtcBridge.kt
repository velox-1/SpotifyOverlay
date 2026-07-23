package com.velox.spotifyoverlay.media.windows

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.velox.spotifyoverlay.media.NowPlaying
import com.velox.spotifyoverlay.media.NowPlayingSource
import org.slf4j.LoggerFactory
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.io.InputStreamReader
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicBoolean


class SmtcBridge(
    private val configDir: Path
) : NowPlayingSource {


    companion object {

        private var activeBridge: SmtcBridge? = null

            fun sendCommand(command: String) {
                activeBridge?.send(command)
            }
    }


    private val logger =
    LoggerFactory.getLogger("spotifyoverlay/smtc")


    private val gson = Gson()


    private var helperExe: Process? = null

        private var commandWriter: BufferedWriter? = null

            private var readerThread: Thread? = null


                private val running =
                AtomicBoolean(false)



                private data class RawEvent(

                    val active: Boolean = false,

                    val title: String? = null,

                    val artist: String? = null,

                    val album: String? = null,

                    val status: String? = null,


                    @SerializedName("positionMs")
                    val positionMs: Long = 0,


                    @SerializedName("durationMs")
                    val durationMs: Long = 0,


                    @SerializedName("appId")
                    val appId: String? = null,


                    val artwork: String? = null,

                    @SerializedName("volume")
                    val volume: Float = 0f
                )



                override fun start(
                    onUpdate: (NowPlaying) -> Unit
                ) {


                    if (running.get()) {

                        logger.warn(
                            "SmtcBridge already running"
                        )

                        return
                    }



                    logger.info(
                        "Starting SmtcBridge with config dir: {}",
                        configDir
                    )


                    activeBridge = this


                    val helperPath =
                    extractHelper()



                    running.set(true)



                    readerThread =
                    Thread({


                        try {


                            val builder =
                            ProcessBuilder(
                                helperPath
                                .toAbsolutePath()
                                .toString()
                            )


                            // Keep stdout clean because it is JSON only
                            builder.redirectError(
                                ProcessBuilder.Redirect.DISCARD
                            )


                            val process =
                            builder.start()



                            helperExe = process



                            logger.info(
                                "Helper started PID={}",
                                process.pid()
                            )



                            commandWriter =
                            process.outputStream
                            .bufferedWriter()



                            val reader =
                            BufferedReader(
                                InputStreamReader(
                                    process.inputStream
                                )
                            )



                            while (running.get()) {


                                val line =
                                reader.readLine()
                                ?: break



                                if (line.isNotBlank()) {


                                    handleLine(
                                        line.trim(),
                                               onUpdate
                                    )

                                }

                            }



                        } catch (e: Exception) {


                            if (running.get()) {

                                logger.warn(
                                    "Helper crashed: {}",
                                    e.message
                                )

                            }



                        } finally {


                            cleanupHelper()



                            if (running.get()) {

                                logger.warn(
                                    "Helper stopped unexpectedly"
                                )


                                // do NOT recursively call start()
                                // the next Minecraft tick/start will recreate it

                            }

                        }


                    }, "spotifyoverlay-helper-reader")



                    readerThread!!.isDaemon = true

                    readerThread!!.start()

                }





                override fun sendCommand(command: String) {

                    send(command)
                }


                override fun stop() {


                    logger.info(
                        "Stopping SmtcBridge"
                    )


                    running.set(false)


                    activeBridge = null



                    cleanupHelper()

                    readerThread?.interrupt()

                    readerThread?.join(500)

                    readerThread = null


                    readerThread = null

                }




                private fun cleanupHelper() {

                    try {

                        // Tell helper to exit cleanly first
                        commandWriter?.apply {
                            write("shutdown")
                            newLine()
                            flush()
                        }

                    } catch (_: Exception) {}


                    try {

                        commandWriter?.close()

                    } catch (_: Exception) {}


                    try {

                        helperExe?.let { process ->

                            if (!process.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) {

                                logger.warn(
                                    "Helper did not exit normally, forcing shutdown"
                                )

                                process.destroyForcibly()

                                process.waitFor(
                                    2,
                                    java.util.concurrent.TimeUnit.SECONDS
                                )

                            }

                        }

                    } catch (_: Exception) {}


                    commandWriter = null
                    helperExe = null
                }




                private fun send(command: String) {


                    try {


                        commandWriter?.apply {


                            write(command)

                            newLine()

                            flush()

                        }


                    } catch (e: Exception) {


                        logger.warn(
                            "Failed sending command {}: {}",
                            command,
                            e.message
                        )

                    }

                }





                private fun handleLine(
                    json: String,
                    onUpdate: (NowPlaying) -> Unit
                ) {


                    try {


                        val raw =
                        gson.fromJson(
                            json,
                            RawEvent::class.java
                        )



                        val snapshot =

                        if (!raw.active) {

                            NowPlaying.INACTIVE

                        } else {


                            NowPlaying(

                                active = true,
                                title = raw.title,
                                artist = raw.artist,
                                album = raw.album,

                                isPlaying =
                                raw.status.equals(
                                    "Playing",
                                    true
                                ),

                                positionMs = raw.positionMs,
                                durationMs = raw.durationMs,

                                thumbnailBase64 =
                                raw.artwork,

                                volume = raw.volume

                            )

                        }



                        onUpdate(snapshot)



                    } catch (e: Exception) {


                        logger.warn(
                            "Invalid helper JSON ignored: {}",
                            json
                        )

                    }

                }





                private fun extractHelper(): Path {


                    val target =
                    configDir.resolve(
                        "SpotifyOverlayHelper.exe"
                    )



                    Files.createDirectories(
                        configDir
                    )



                    javaClass
                    .getResourceAsStream(
                        "/assets/spotifyoverlay/bin/SpotifyOverlayHelper.exe"
                    )
                    .use { input ->


                        checkNotNull(input) {
                            "SpotifyOverlayHelper.exe missing"
                        }



                        try {


                            Files.copy(
                                input,
                                target,
                                StandardCopyOption.REPLACE_EXISTING
                            )


                        } catch (e: IOException) {


                            logger.warn(
                                "Helper locked, using existing file"
                            )



                            if (!Files.exists(target)) {

                                throw e

                            }

                        }

                    }



                    return target

                }

}
