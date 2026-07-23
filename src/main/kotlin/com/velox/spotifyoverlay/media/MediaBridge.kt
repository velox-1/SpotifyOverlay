package com.velox.spotifyoverlay.media

import com.velox.spotifyoverlay.media.windows.SmtcBridge
import com.velox.spotifyoverlay.media.linux.MprisBridge
import com.velox.spotifyoverlay.state.PlaybackState
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory


object MediaBridge {

    private val logger =
    LoggerFactory.getLogger("spotifyoverlay/media")


    private var source: NowPlayingSource? = null



        fun start() {


            if (source != null) {

                logger.info(
                    "MediaBridge already running"
                )

                return
            }



            logger.info(
                "Starting MediaBridge"
            )



            val osName =
            System.getProperty("os.name")
            .lowercase()



            val configDir =
            FabricLoader.getInstance()
            .configDir
            .resolve(
                "spotifyoverlay"
            )



            source =
            when {

                osName.contains("win") -> {

                    SmtcBridge(
                        configDir
                    )

                }


                osName.contains("linux") -> {

                    MprisBridge()

                }


                else -> {

                    logger.warn(
                        "No now-playing backend for os.name='{}'",
                        osName
                    )

                    null
                }
            }



            source?.start { snapshot ->

                PlaybackState.update(
                    snapshot
                )

            }



            logger.info(
                "MediaBridge started"
            )

        }

        fun stop() {


            logger.info(
                "Stopping MediaBridge"
            )



            source?.stop()


            source = null



            logger.info(
                "MediaBridge stopped"
            )

        }

        /**
         * Single OS-agnostic entry point for playback commands ("next",
         * "previous", "restart", "playpause", "volume_up", "volume_down").
         * Callers like [com.velox.spotifyoverlay.client.input.SpotifyKeybinds]
         * should route through here, never import a platform bridge directly —
         * that's exactly the bug that kept Linux keybinds silently doing nothing.
         */
        fun sendCommand(command: String) {

            logger.info(
                "MediaBridge.sendCommand('{}'), backend={}",
                        command,
                        source?.javaClass?.simpleName ?: "null"
            )

            source?.sendCommand(command)
            ?: logger.warn(
                "sendCommand('{}') ignored: no active backend",
                           command
            )
        }

}
