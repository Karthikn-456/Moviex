package com.moviex.app

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.moviex.app.ui.theme.MovieXTheme

private data class VideoItem(val name: String, val uri: Uri)

class MainActivity : ComponentActivity() {
    private var videoPicker: androidx.activity.result.ActivityResultLauncher<Array<String>>? = null
    private var addVideos: ((List<VideoItem>) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        videoPicker = registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) { uris ->
            val videos = uris.mapNotNull { uri ->
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) { }
                VideoItem(displayName(uri) ?: uri.lastPathSegment ?: "Untitled video", uri)
            }
            addVideos?.invoke(videos)
        }

        setContent {
            MovieXTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF090A10)
                ) {
                    var videos by remember { mutableStateOf(emptyList<VideoItem>()) }
                    var selectedVideo by remember { mutableStateOf<VideoItem?>(null) }
                    var selectedTab by remember { mutableStateOf(0) }
                    addVideos = { picked -> videos = (picked + videos).distinctBy { it.uri } }

                    if (selectedVideo != null) {
                        PlayerScreen(
                            video = selectedVideo!!,
                            onBack = { selectedVideo = null }
                        )
                    } else {
                        MainScreen(
                            videos = videos,
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            onPickVideos = { videoPicker?.launch(arrayOf("video/*")) },
                            onVideoSelected = { selectedVideo = it }
                        )
                    }
                }
            }
        }
    }

    private fun displayName(uri: Uri): String? {
        var name: String? = null
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) name = cursor.getString(index)
        }
        return name
    }
}

@Composable
private fun MainScreen(
    videos: List<VideoItem>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onPickVideos: () -> Unit,
    onVideoSelected: (VideoItem) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(videos, search) {
        videos.filter { it.name.contains(search, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF17182A), Color(0xFF090A10), Color(0xFF090A10))
                    )
                )
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item {
                Header(onAdd = onPickVideos)
            }
            item {
                if (selectedTab == 1) {
                    LibrarySearch(search = search, onSearch = { search = it })
                    LibrarySection(
                        videos = if (search.isBlank()) videos else filtered,
                        onPickVideos = onPickVideos,
                        onVideoSelected = onVideoSelected
                    )
                } else {
                    FeaturedSection(onAdd = onPickVideos)
                    if (videos.isNotEmpty()) {
                        LocalVideosSection(videos = filtered, onVideoSelected = onVideoSelected)
                    }
                    CatalogueSection()
                }
            }
        }

        NavigationBar(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(24.dp)),
            containerColor = Color(0xE61A1B27),
            tonalElevation = 0.dp
        ) {
            NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { onTabSelected(0) },
                icon = { Icon(Icons.Default.Home, null) },
                label = { Text("Home") },
                colors = navColors()
            )
            NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { onTabSelected(1) },
                icon = { Icon(Icons.Default.LibraryBooks, null) },
                label = { Text("Library") },
                colors = navColors()
            )
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Color(0xFFFF4057),
    selectedTextColor = Color(0xFFFF4057),
    indicatorColor = Color(0x33FF4057),
    unselectedIconColor = Color(0xFF9294A6),
    unselectedTextColor = Color(0xFF9294A6)
)

@Composable
private fun Header(onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "MovieX",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp
        )
        IconButton(
            onClick = onAdd,
            modifier = Modifier
                .size(44.dp)
                .background(Color(0x35FFFFFF), CircleShape)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add videos", tint = Color.White)
        }
    }
}

@Composable
private fun FeaturedSection(onAdd: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF362D78), Color(0xFFB22E67), Color(0xFF12131D))
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(130.dp)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC090A10)))
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {
                Text("FEATURED", color = Color(0xFFFFB5C1), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Your personal cinema", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onAdd,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4057)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Add videos")
                }
            }
        }
    }
}

@Composable
private fun LibrarySearch(search: String, onSearch: (String) -> Unit) {
    OutlinedTextField(
        value = search,
        onValueChange = onSearch,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        placeholder = { Text("Search videos") },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFFFF4057),
            unfocusedBorderColor = Color(0x28FFFFFF),
            focusedContainerColor = Color(0x18FFFFFF),
            unfocusedContainerColor = Color(0x18FFFFFF)
        )
    )
}

@Composable
private fun LibrarySection(
    videos: List<VideoItem>,
    onPickVideos: () -> Unit,
    onVideoSelected: (VideoItem) -> Unit
) {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        SectionTitle("My Library")
        if (videos.isEmpty()) {
            EmptyLibrary(onPickVideos)
        } else {
            videos.forEach { video ->
                VideoRow(video = video, onClick = { onVideoSelected(video) })
            }
        }
    }
}

@Composable
private fun LocalVideosSection(
    videos: List<VideoItem>,
    onVideoSelected: (VideoItem) -> Unit
) {
    Column(modifier = Modifier.padding(top = 26.dp)) {
        SectionTitle("Continue watching")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos) { video ->
                VideoCard(video = video, onClick = { onVideoSelected(video) })
            }
        }
    }
}

@Composable
private fun CatalogueSection() {
    Column(modifier = Modifier.padding(top = 26.dp, bottom = 20.dp)) {
        SectionTitle("Public-domain picks")
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .height(88.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF151620))
                .padding(16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Text("Catalogue coming soon", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Only rights-checked films will appear here.",
                    color = Color(0xFF9A9CAB),
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun EmptyLibrary(onPickVideos: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF151620))
            .clickable(onClick = onPickVideos),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.LibraryBooks, null, tint = Color(0xFFFF4057), modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(8.dp))
            Text("Import your first video", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun VideoCard(video: VideoItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(170.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .width(170.dp)
                .height(110.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF2A315E), Color(0xFF8C334F)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(42.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(video.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun VideoRow(video: VideoItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF151620))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF30344F)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.PlayArrow, null, tint = Color(0xFFFF4057))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = video.name,
            modifier = Modifier.weight(1f),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayerScreen(video: VideoItem, onBack: () -> Unit) {
    val context = LocalContext.current
    val exoPlayer = remember(video.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(video.uri))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = video.name,
                modifier = Modifier.weight(1f),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        player = exoPlayer
                        useController = true
                    }
                },
                update = { it.player = exoPlayer }
            )
        }
    }
}
