package org.uyghurai.hyrplayer.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.uyghurai.hyrplayer.R
import org.uyghurai.hyrplayer.data.model.VideoFolder
import org.uyghurai.hyrplayer.ui.components.KutadguQuoteBanner

@Composable
fun FoldersScreen(
    folders: List<VideoFolder>,
    onOpenFolder: (String) -> Unit
) {
    if (folders.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            KutadguQuoteBanner(R.string.kutadgu_quote_empty)
        }
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
        items(folders, key = { it.name }) { folder ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 5.dp)
                    .clickable { onOpenFolder(folder.name) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(folder.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${stringResource(R.string.videos_count, folder.videoCount)} • ${formatSize(folder.totalSizeBytes)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
