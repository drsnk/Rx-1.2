package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.DiscoveredSyncPeer
import com.example.model.QrDeltaScope
import com.example.model.ServerlessSyncChannel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun ServerlessSyncStudioCard(
    activeChannel: ServerlessSyncChannel,
    onSelectChannel: (ServerlessSyncChannel) -> Unit,
    // Wi-Fi P2P Props
    isLanSyncActive: Boolean,
    autoSyncDiscoveredPeers: Boolean,
    localDeviceName: String,
    localNodeEndpoint: String,
    discoveredPeers: List<DiscoveredSyncPeer>,
    manualPeerIp: String,
    isSyncInProgress: Boolean,
    lastSyncSummary: String,
    onToggleLanSyncActive: (Boolean) -> Unit,
    onToggleAutoSyncPeers: (Boolean) -> Unit,
    onBroadcastBeaconNow: () -> Unit,
    onSyncWithPeer: (DiscoveredSyncPeer) -> Unit,
    onManualPeerIpChange: (String) -> Unit,
    onSyncWithManualIp: () -> Unit,
    // Linked Vault File Props
    linkedVaultFileName: String,
    isVaultFileLinked: Boolean,
    linkedFileAutoSync: Boolean,
    onLinkExistingVaultFile: () -> Unit,
    onCreateNewLinkedVaultFile: () -> Unit,
    onUnlinkVaultFile: () -> Unit,
    onToggleLinkedFileAutoSync: (Boolean) -> Unit,
    onPullAndMergeLinkedFileNow: () -> Unit,
    onPushToLinkedFileNow: () -> Unit,
    // Offline QR Delta Props
    selectedQrScope: QrDeltaScope,
    onSelectQrScope: (QrDeltaScope) -> Unit,
    onOpenQrDeltaModal: () -> Unit,
    onImportQrFromImageFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current

    ObsidianBlockContainer(
        modifier = modifier
            .fillMaxWidth()
            .testTag("serverless_sync_studio_card"),
        shape = RoundedCornerShape(8.dp),
        elevated = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(obsidian.accentSoftBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Serverless Multi-Device Vault Sync",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = obsidian.inkPrimary
                        )
                        Text(
                            text = "Zero-server P2P Wi-Fi, Linked Storage File & Offline QR Delta Merge",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = obsidian.inkSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = obsidian.accentSoftBg,
                    border = BorderStroke(1.dp, obsidian.accentColor)
                ) {
                    Text(
                        text = "SMART MERGE",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = obsidian.accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // 3 Serverless Channel Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ServerlessSyncChannel.entries.forEach { channel ->
                    val selected = channel == activeChannel
                    Surface(
                        onClick = { onSelectChannel(channel) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (selected) obsidian.accentColor else obsidian.elevatedSurface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) obsidian.accentColor else obsidian.borderColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sync_channel_tab_${channel.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = channel.shortTitle,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (selected) obsidian.onAccentColor else obsidian.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = channel.subtitle,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 9.sp,
                                color = if (selected) obsidian.onAccentColor.copy(alpha = 0.88f) else obsidian.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Active Channel Content
            when (activeChannel) {
                ServerlessSyncChannel.WIFI_P2P -> {
                    WifiLanP2pChannelPanel(
                        isLanSyncActive = isLanSyncActive,
                        autoSyncDiscoveredPeers = autoSyncDiscoveredPeers,
                        localDeviceName = localDeviceName,
                        localNodeEndpoint = localNodeEndpoint,
                        discoveredPeers = discoveredPeers,
                        manualPeerIp = manualPeerIp,
                        isSyncInProgress = isSyncInProgress,
                        onToggleLanSyncActive = onToggleLanSyncActive,
                        onToggleAutoSyncPeers = onToggleAutoSyncPeers,
                        onBroadcastBeaconNow = onBroadcastBeaconNow,
                        onSyncWithPeer = onSyncWithPeer,
                        onManualPeerIpChange = onManualPeerIpChange,
                        onSyncWithManualIp = onSyncWithManualIp
                    )
                }

                ServerlessSyncChannel.LINKED_FILE -> {
                    LinkedVaultFileChannelPanel(
                        linkedVaultFileName = linkedVaultFileName,
                        isVaultFileLinked = isVaultFileLinked,
                        linkedFileAutoSync = linkedFileAutoSync,
                        onLinkExistingVaultFile = onLinkExistingVaultFile,
                        onCreateNewLinkedVaultFile = onCreateNewLinkedVaultFile,
                        onUnlinkVaultFile = onUnlinkVaultFile,
                        onToggleLinkedFileAutoSync = onToggleLinkedFileAutoSync,
                        onPullAndMergeLinkedFileNow = onPullAndMergeLinkedFileNow,
                        onPushToLinkedFileNow = onPushToLinkedFileNow
                    )
                }

                ServerlessSyncChannel.QR_DELTA -> {
                    QrDeltaChannelPanel(
                        selectedQrScope = selectedQrScope,
                        onSelectQrScope = onSelectQrScope,
                        onOpenQrDeltaModal = onOpenQrDeltaModal,
                        onImportQrFromImageFile = onImportQrFromImageFile
                    )
                }
            }

            // Live Sync Ledger Status Strip
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = obsidian.pageBackground,
                border = BorderStroke(1.dp, obsidian.borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isLanSyncActive || isVaultFileLinked) {
                                        Color(0xFF2EA043)
                                    } else {
                                        obsidian.accentColor
                                    }
                                )
                        )
                        Text(
                            text = lastSyncSummary,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = obsidian.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WifiLanP2pChannelPanel(
    isLanSyncActive: Boolean,
    autoSyncDiscoveredPeers: Boolean,
    localDeviceName: String,
    localNodeEndpoint: String,
    discoveredPeers: List<DiscoveredSyncPeer>,
    manualPeerIp: String,
    isSyncInProgress: Boolean,
    onToggleLanSyncActive: (Boolean) -> Unit,
    onToggleAutoSyncPeers: (Boolean) -> Unit,
    onBroadcastBeaconNow: () -> Unit,
    onSyncWithPeer: (DiscoveredSyncPeer) -> Unit,
    onManualPeerIpChange: (String) -> Unit,
    onSyncWithManualIp: () -> Unit
) {
    val obsidian = LocalObsidianTheme.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Node Endpoint Badge + Active Switch
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = obsidian.pageBackground,
            border = BorderStroke(1.dp, obsidian.borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiTethering,
                            contentDescription = null,
                            tint = if (isLanSyncActive) Color(0xFF2EA043) else obsidian.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Local Wi-Fi / Hotspot P2P Node",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = obsidian.inkPrimary
                            )
                            Text(
                                text = "$localDeviceName • $localNodeEndpoint",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = obsidian.accentColor
                            )
                        }
                    }

                    Switch(
                        checked = isLanSyncActive,
                        onCheckedChange = onToggleLanSyncActive,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = obsidian.onAccentColor,
                            checkedTrackColor = obsidian.accentColor
                        ),
                        modifier = Modifier.testTag("wifi_p2p_active_switch")
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = obsidian.borderColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Zero-PIN Auto-Merge on Discovery",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = obsidian.inkPrimary
                        )
                        Text(
                            text = "Automatically merge newest edits when a clinic peer appears on the same Wi-Fi",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            color = obsidian.inkSecondary
                        )
                    }
                    Switch(
                        checked = autoSyncDiscoveredPeers,
                        onCheckedChange = onToggleAutoSyncPeers,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = obsidian.onAccentColor,
                            checkedTrackColor = obsidian.accentColor
                        ),
                        modifier = Modifier.testTag("wifi_p2p_auto_sync_switch")
                    )
                }
            }
        }

        // Discovered Peers Header + Scan Now Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Radar,
                    contentDescription = null,
                    tint = obsidian.accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Discovered Clinic Devices (${discoveredPeers.size})",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = obsidian.inkPrimary
                )
            }

            OutlinedButton(
                onClick = onBroadcastBeaconNow,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, obsidian.borderColor),
                modifier = Modifier.testTag("wifi_p2p_scan_now_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Scan LAN",
                    tint = obsidian.accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Scan LAN",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = obsidian.inkPrimary
                )
            }
        }

        // Discovered Peer List
        if (discoveredPeers.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = obsidian.elevatedSurface,
                border = BorderStroke(1.dp, obsidian.borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isLanSyncActive) {
                        "Listening on UDP :43822 & mDNS (_medglassrx._tcp.) — Open MedGlass Rx on another device connected to the same Wi-Fi or mobile hotspot, or enter its IP below."
                    } else {
                        "Turn on Local Wi-Fi / Hotspot P2P Node above to discover nearby clinic devices without external servers."
                    },
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    color = obsidian.inkSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                discoveredPeers.forEach { peer ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = obsidian.elevatedSurface,
                        border = BorderStroke(1.dp, obsidian.accentColor.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = peer.deviceName,
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = obsidian.inkPrimary
                                )
                                Text(
                                    text = "${peer.ipAddress}:${peer.tcpPort} • ${peer.recordsCount} Rec • ${peer.drugsCount} Drugs",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.inkSecondary
                                )
                            }

                            Button(
                                onClick = { onSyncWithPeer(peer) },
                                enabled = !isSyncInProgress,
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = obsidian.accentColor,
                                    contentColor = obsidian.onAccentColor
                                ),
                                modifier = Modifier.testTag("sync_peer_button_${peer.deviceId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = "Sync Peer",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Sync Now",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Direct Peer IP Connect Fallback (works across subplots/hotspots that block UDP broadcast)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = manualPeerIp,
                onValueChange = onManualPeerIpChange,
                label = { Text("Direct Peer IP (e.g. 192.168.1.42)") },
                singleLine = true,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_peer_ip_input")
            )

            Button(
                onClick = onSyncWithManualIp,
                enabled = manualPeerIp.isNotBlank() && !isSyncInProgress,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = obsidian.accentColor,
                    contentColor = obsidian.onAccentColor
                ),
                modifier = Modifier
                    .padding(top = 6.dp)
                    .height(50.dp)
                    .testTag("manual_peer_sync_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Sync,
                    contentDescription = "Direct IP Sync",
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Direct Sync",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun LinkedVaultFileChannelPanel(
    linkedVaultFileName: String,
    isVaultFileLinked: Boolean,
    linkedFileAutoSync: Boolean,
    onLinkExistingVaultFile: () -> Unit,
    onCreateNewLinkedVaultFile: () -> Unit,
    onUnlinkVaultFile: () -> Unit,
    onToggleLinkedFileAutoSync: (Boolean) -> Unit,
    onPullAndMergeLinkedFileNow: () -> Unit,
    onPushToLinkedFileNow: () -> Unit
) {
    val obsidian = LocalObsidianTheme.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = obsidian.pageBackground,
            border = BorderStroke(1.dp, obsidian.borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderSpecial,
                        contentDescription = null,
                        tint = if (isVaultFileLinked) Color(0xFF2EA043) else obsidian.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isVaultFileLinked) "Linked File: $linkedVaultFileName" else "No Local Vault File Linked",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = obsidian.inkPrimary
                        )
                        Text(
                            text = "Bind a local .JSON file (e.g. inside a Syncthing, FolderSync, Resilio, or shared drive folder) for automatic two-way timestamp merge",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = obsidian.inkSecondary
                        )
                    }
                }

                if (isVaultFileLinked) {
                    HorizontalDivider(thickness = 1.dp, color = obsidian.borderColor)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Sync Linked File on Any Vault Change",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = obsidian.inkPrimary
                            )
                            Text(
                                text = "Reads, smart-merges by timestamp, and writes back to the linked file automatically",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                color = obsidian.inkSecondary
                            )
                        }
                        Switch(
                            checked = linkedFileAutoSync,
                            onCheckedChange = onToggleLinkedFileAutoSync,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = obsidian.onAccentColor,
                                checkedTrackColor = obsidian.accentColor
                            ),
                            modifier = Modifier.testTag("linked_file_auto_sync_switch")
                        )
                    }
                }
            }
        }

        // Link / Create Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onLinkExistingVaultFile,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = obsidian.accentColor,
                    contentColor = obsidian.onAccentColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("link_existing_vault_file_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = "Link Existing File",
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Link Existing .JSON",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            OutlinedButton(
                onClick = onCreateNewLinkedVaultFile,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, obsidian.accentColor),
                modifier = Modifier
                    .weight(1f)
                    .testTag("create_linked_vault_file_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SaveAlt,
                    contentDescription = "Create Linked File",
                    tint = obsidian.accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Create Linked File",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = obsidian.inkPrimary
                )
            }
        }

        if (isVaultFileLinked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPullAndMergeLinkedFileNow,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, obsidian.borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pull_merge_linked_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = "Pull & Merge",
                        tint = obsidian.accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Pull & Smart Merge",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = obsidian.inkPrimary
                    )
                }

                OutlinedButton(
                    onClick = onPushToLinkedFileNow,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, obsidian.borderColor),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("push_linked_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SaveAlt,
                        contentDescription = "Write Now",
                        tint = obsidian.inkPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Write Vault Now",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = obsidian.inkPrimary
                    )
                }

                IconButton(
                    onClick = onUnlinkVaultFile,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, obsidian.borderColor, RoundedCornerShape(6.dp))
                        .testTag("unlink_vault_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.LinkOff,
                        contentDescription = "Unlink Vault File",
                        tint = obsidian.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QrDeltaChannelPanel(
    selectedQrScope: QrDeltaScope,
    onSelectQrScope: (QrDeltaScope) -> Unit,
    onOpenQrDeltaModal: () -> Unit,
    onImportQrFromImageFile: () -> Unit
) {
    val obsidian = LocalObsidianTheme.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Select Delta Payload Scope for Offline Air-Gapped QR Transfer:",
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = obsidian.inkPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QrDeltaScope.entries.forEach { scope ->
                val selected = scope == selectedQrScope
                Surface(
                    onClick = { onSelectQrScope(scope) },
                    shape = RoundedCornerShape(6.dp),
                    color = if (selected) obsidian.accentSoftBg else obsidian.pageBackground,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) obsidian.accentColor else obsidian.borderColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("select_qr_scope_${scope.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = scope.label,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (selected) obsidian.accentColor else obsidian.inkPrimary
                        )
                        Text(
                            text = scope.description,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 9.sp,
                            color = obsidian.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenQrDeltaModal,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = obsidian.accentColor,
                    contentColor = obsidian.onAccentColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_qr_delta_studio_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = "Generate QR Delta",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Generate / Paste QR Delta",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            OutlinedButton(
                onClick = onImportQrFromImageFile,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, obsidian.accentColor),
                modifier = Modifier
                    .weight(1f)
                    .testTag("import_qr_image_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.ImageSearch,
                    contentDescription = "Scan QR Image",
                    tint = obsidian.accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Scan QR from Image",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = obsidian.inkPrimary
                )
            }
        }
    }
}

/**
 * Interactive Modal Dialog for Offline QR Code Payload Transfer & Token Smart-Merge.
 */
@Composable
fun QrDeltaSyncDialog(
    selectedScope: QrDeltaScope,
    deltaToken: String,
    qrBitmap: Bitmap,
    onSelectScope: (QrDeltaScope) -> Unit,
    onSaveQrPngClicked: () -> Unit,
    onScanQrImageClicked: () -> Unit,
    onApplyIncomingToken: (String) -> Unit,
    onCopyTokenSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val obsidian = LocalObsidianTheme.current
    val clipboardManager = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    var incomingTokenInput by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = obsidian.blockSurface,
            border = BorderStroke(1.dp, obsidian.borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 600.dp)
                .testTag("qr_delta_sync_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Offline QR Delta Payload Transfer",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = obsidian.inkPrimary
                            )
                            Text(
                                text = "Air-gapped GZIP+Base64 clinical delta matrix (${deltaToken.length} chars)",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = obsidian.inkSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_qr_delta_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close QR Delta Dialog",
                            tint = obsidian.inkPrimary
                        )
                    }
                }

                // Scope Selector Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QrDeltaScope.entries.forEach { scope ->
                        val selected = scope == selectedScope
                        Surface(
                            onClick = { onSelectScope(scope) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) obsidian.accentColor else obsidian.elevatedSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) obsidian.accentColor else obsidian.borderColor
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = scope.label,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (selected) obsidian.onAccentColor else obsidian.inkPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                // High-Contrast Optical QR Matrix Display Card
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, obsidian.accentColor),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(vertical = 4.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "MedGlass Offline QR Delta Matrix",
                            modifier = Modifier.size(210.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "MEDGLASS-RX • ${selectedScope.name} • GZIP DELTA",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color(0xFF0A0E17)
                        )
                    }
                }

                // Outgoing Actions: Copy Token or Save QR PNG
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(deltaToken))
                            onCopyTokenSuccess()
                        },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = obsidian.accentColor,
                            contentColor = obsidian.onAccentColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_qr_delta_token_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy Delta Token",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy Sync Token",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onSaveQrPngClicked,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, obsidian.accentColor),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_qr_png_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SaveAlt,
                            contentDescription = "Save QR PNG",
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save QR .PNG",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = obsidian.inkPrimary
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = obsidian.borderColor)

                // Receive / Decode QR Delta Section
                Text(
                    text = "Receive & Smart-Merge Delta from Another Device:",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = obsidian.inkPrimary
                )

                OutlinedTextField(
                    value = incomingTokenInput,
                    onValueChange = { incomingTokenInput = it },
                    label = { Text("Paste MGRX1:... QR Delta Token or Raw JSON") },
                    maxLines = 3,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("incoming_qr_token_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clip = clipboardManager.getText()?.text.orEmpty()
                            if (clip.isNotBlank()) {
                                incomingTokenInput = clip
                            }
                        },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, obsidian.borderColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentPaste,
                            contentDescription = "Paste Clipboard",
                            tint = obsidian.inkPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Paste Clipboard",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = obsidian.inkPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = onScanQrImageClicked,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, obsidian.borderColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ImageSearch,
                            contentDescription = "Pick QR Image",
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Decode QR Image",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = obsidian.inkPrimary
                        )
                    }
                }

                Button(
                    onClick = { onApplyIncomingToken(incomingTokenInput) },
                    enabled = incomingTokenInput.isNotBlank(),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = obsidian.accentColor,
                        contentColor = obsidian.onAccentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apply_qr_delta_merge_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = "Smart Merge Delta",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Smart Timestamp Merge Incoming Delta",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
