package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The colour behind the pages, drawn under them: the ambient blobs. */
@Composable
fun DialTileBackdropLayer(blobs: AmbientBlobs?) {
    Box(Modifier.fillMaxSize().ambientBlobs(blobs))
}
