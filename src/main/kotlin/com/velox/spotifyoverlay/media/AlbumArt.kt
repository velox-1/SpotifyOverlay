package com.velox.spotifyoverlay.media

import net.minecraft.resources.Identifier

sealed interface AlbumArt {
    data object Loading : AlbumArt
    data class Ready(val textureId: Identifier, val width: Int, val height: Int) : AlbumArt
    data object Unavailable : AlbumArt
}