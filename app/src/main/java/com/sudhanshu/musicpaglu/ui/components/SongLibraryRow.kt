package com.sudhanshu.musicpaglu.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudhanshu.musicpaglu.data.SongLibrary
import com.sudhanshu.musicpaglu.data.model.Song
import com.sudhanshu.musicpaglu.ui.MainViewModel

/**
 * The library row a song menu shows for [song], from the menu's own lookup
 * ([MainViewModel.loadSongMenu]). Null where the row is not offered. Kept out
 * of MainActivity.kt so its big menu lambda reads one value, not the flow.
 */
@Composable
internal fun rememberSongLibraryRow(viewModel: MainViewModel, song: Song, signedIn: Boolean): SongLibrary.Row? {
    val load by viewModel.songMenuLoad.collectAsStateWithLifecycle()
    return if (SongLibrary.offeredFor(song, signedIn)) SongLibrary.rowFor(load, song.videoId) else null
}
