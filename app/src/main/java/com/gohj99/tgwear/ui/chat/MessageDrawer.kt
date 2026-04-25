/*
 * Copyright (c) 2025 gohj99. Lorem ipsum dolor sit amet, consectetur adipiscing elit.
 * Morbi non lorem porttitor neque feugiat blandit. Ut vitae ipsum eget quam lacinia accumsan.
 * Etiam sed turpis ac ipsum condimentum fringilla. Maecenas magna.
 * Proin dapibus sapien vel ante. Aliquam erat volutpat. Pellentesque sagittis ligula eget metus.
 * Vestibulum commodo. Ut rhoncus gravida arcu.
 */

package com.gohj99.tgwear.ui.chat

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gohj99.tgwear.R
import com.gohj99.tgwear.TgApiManager.tgApi
import com.gohj99.tgwear.ui.main.SplashLoadingScreen
import com.gohj99.tgwear.utils.telegram.*
import org.drinkless.tdlib.TdApi

@Composable
fun messageDrawer(
    onLinkClick: (String) -> Unit,
    content: TdApi.MessageContent,
    stateDownload: MutableState<Boolean>,
    stateDownloadDone: MutableState<Boolean>,
    textColor: Color,
    showUnknownMessageType: Boolean,
    onCall: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val onEntityClick = { clickedText: String, entityType: TdApi.TextEntityType ->
        // 根据 entityType 执行不同的操作
        when (entityType) {
            is TdApi.TextEntityTypeUrl -> {
                // 打开链接
                println("Clicked URL: $clickedText")
                onLinkClick(clickedText)
            }
            is TdApi.TextEntityTypeTextUrl -> {
                // 打开 TextUrl 中包含的链接
                val url = entityType.url
                try {
                    println("Attempted to open TextUrl: $url (display text: $clickedText)")
                    onLinkClick(url)
                } catch (e: Exception) {
                    println("Failed to open TextUrl: $e")
                }
            }
            is TdApi.TextEntityTypeBotCommand -> {
                // 执行机器人命令의 로직, 직접 전송
                println("Bot Command clicked: $clickedText. Sending...")
                tgApi?.sendMessage(
                    chatId = tgApi!!.saveChatId,
                    message = TdApi.InputMessageText().apply {
                        text = TdApi.FormattedText().apply {
                            this.text = clickedText
                        }
                    }
                )
                Unit
            }
            is TdApi.TextEntityTypeMention -> {
                println("Clicked Mention: $clickedText")
                if (clickedText.startsWith("@")) {
                    onLinkClick("https://t.me/${clickedText}")
                }
            }
            is TdApi.TextEntityTypeHashtag -> {
                println("Hashtag clicked: $clickedText. Implement searching hashtag.")
            }
            is TdApi.TextEntityTypeEmailAddress -> {
                val emailUri = Uri.fromParts("mailto", clickedText, null)
                try {
                    val intent = Intent(Intent.ACTION_SENDTO, emailUri)
                    context.startActivity(intent)
                    println("Attempted to send email to: $clickedText")
                } catch (e: Exception) {
                    println("Failed to open email app: $e")
                }
            }
            is TdApi.TextEntityTypePhoneNumber -> {
                val telUri = Uri.fromParts("tel", clickedText.replace("[^\\d+]".toRegex(), ""), null)
                try {
                    val intent = Intent(Intent.ACTION_DIAL, telUri)
                    context.startActivity(intent)
                    println("Attempted to dial number: $clickedText")
                } catch (e: Exception) {
                    println("Failed to open dialer: $e")
                }
            }
            is TdApi.TextEntityTypeBankCardNumber -> {
                println("Bank Card Number clicked: $clickedText. Implement copy to clipboard.")
                copyText(clickedText, context)
            }
            is TdApi.TextEntityTypeBlockQuote -> {
                println("Block Quote clicked: $clickedText. Implement blockquote specific action if any.")
            }
            else -> {
                println("Clicked on entity type without specific handler: ${entityType::class.java.simpleName}")
            }
        }
        Unit
    }

    when (content) {
        is TdApi.MessageText -> {
            SelectionContainer {
                FormattedText(
                    text = content.text.text,
                    entities = content.text.entities,
                    modifier = modifier,
                    style = MaterialTheme.typography.bodyMedium,
                    onEntityClick = onEntityClick
                )
            }
        }
        is TdApi.MessagePhoto -> {
            val thumbnail = content.photo.sizes.minByOrNull { it.width * it.height }
            if (thumbnail != null) {
                ThumbnailImage(
                    thumbnail = thumbnail.photo,
                    imageWidth = thumbnail.width,
                    imageHeight = thumbnail.height,
                    textColor = Color(0xFFFEFEFE),
                    modifier = modifier
                )
            } else {
                Text(
                    text = stringResource(id = R.string.No_thumbnail_available),
                    color = Color(0xFFFEFEFE),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = modifier
                )
            }
            // 图片文字
            content.caption?.text?.let {
                SelectionContainer {
                    FormattedText(
                        text = it,
                        entities = content.caption.entities,
                        modifier = modifier,
                        style = MaterialTheme.typography.bodyMedium,
                        onEntityClick = onEntityClick
                    )
                }
            }
        }
        is TdApi.MessageVideo -> {
            val thumbnail = content.video.thumbnail
            Box(
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    ThumbnailImage(
                        thumbnail = thumbnail.file,
                        imageWidth = thumbnail.width,
                        imageHeight = thumbnail.height,
                        textColor = Color(0xFFFEFEFE),
                        modifier = modifier
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.5f))
                    )
                } else {
                    Text(
                        text = stringResource(id = R.string.No_thumbnail_available),
                        color = Color(0xFFFEFEFE),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = modifier
                    )
                }

                if (stateDownload.value) SplashLoadingScreen()
                val videoFile = content.video.video
                if (videoFile.local.isDownloadingCompleted) {
                    stateDownloadDone.value = true
                }
                if (stateDownloadDone.value) {
                    Image(
                        painter = painterResource(id = R.drawable.play),
                        contentDescription = null,
                        modifier = modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                    )
                } else {
                    if (!stateDownload.value) {
                        Image(
                            painter = painterResource(id = R.drawable.download),
                            contentDescription = null,
                            modifier = modifier
                                .align(Alignment.Center)
                                .size(36.dp)
                        )
                    }
                }
            }

            // 视频文字
            content.caption?.text?.let {
                SelectionContainer {
                    FormattedText(
                        text = it,
                        entities = content.caption.entities,
                        modifier = modifier,
                        style = MaterialTheme.typography.bodyMedium,
                        onEntityClick = onEntityClick
                    )
                }
            }
        }
        is TdApi.MessageAnimation -> {
            val thumbnail = content.animation.thumbnail
            if (thumbnail != null) {
                ThumbnailImage(
                    thumbnail = thumbnail.file,
                    imageWidth = thumbnail.width,
                    imageHeight = thumbnail.height,
                    textColor = textColor,
                    modifier = modifier
                )
            }

            // GIF文字
            content.caption?.text?.let {
                SelectionContainer {
                    FormattedText(
                        text = it,
                        entities = content.caption.entities,
                        modifier = modifier,
                        style = MaterialTheme.typography.bodyMedium,
                        onEntityClick = onEntityClick
                    )
                }
            }
        }
        is TdApi.MessageAnimatedEmoji -> {
            val emoji = content.emoji
            val thumbnail = content.animatedEmoji.sticker?.thumbnail
            if (thumbnail != null) {
                ThumbnailImage(
                    thumbnail = thumbnail.file,
                    imageWidth = thumbnail.width,
                    imageHeight = thumbnail.height,
                    textColor = textColor,
                    loadingText = emoji,
                    modifier = modifier
                )
            } else {
                SelectionContainer {
                    Text(
                        text = emoji,
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = modifier
                    )
                }
            }
        }
        is TdApi.MessageSticker -> {
            val emoji = content.sticker.emoji
            val thumbnail = content.sticker.thumbnail
            if (thumbnail != null) {
                ThumbnailImage(
                    thumbnail = thumbnail.file,
                    imageWidth = thumbnail.width,
                    imageHeight = thumbnail.height,
                    textColor = textColor,
                    loadingText = emoji,
                    modifier = modifier
                )
            } else {
                SelectionContainer {
                    Text(
                        text = emoji,
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = modifier
                    )
                }
            }
        }
        is TdApi.MessageVoiceNote -> {
            MessageVideoNote(
                messageVideoNote = content,
                modifier = modifier
            )
        }
        is TdApi.MessageDocument -> {
            MessageFile(
                content = content,
                stateDownload = stateDownload,
                stateDownloadDone = stateDownloadDone,
                modifier = modifier
            )

            // 文件文字
            content.caption?.text?.let {
                SelectionContainer {
                    FormattedText(
                        text = it,
                        entities = content.caption.entities,
                        modifier = modifier,
                        style = MaterialTheme.typography.bodyMedium,
                        onEntityClick = onEntityClick
                    )
                }
            }
        }
        is TdApi.MessageCall -> {
            val callDuration = content.duration
            val discardReason = content.discardReason
            val callDurationText = if (callDuration > 0) {
                val minutes = callDuration / 60
                val secs = callDuration % 60
                String.format("%02d:%02d", minutes, secs)
            } else {
                ""
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.call_icon),
                    contentDescription = "call",
                    modifier = Modifier
                        .size(width = 32.dp, height = 32.dp)
                        .clip(CircleShape)
                        .clickable {
                            onCall.invoke()
                        }
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    when (discardReason) {
                        is TdApi.CallDiscardReasonMissed -> {
                            Text(
                                text = stringResource(id = R.string.Missed_call),
                                color = textColor,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = modifier
                            )
                        }

                        is TdApi.CallDiscardReasonDeclined -> {
                            Text(
                                text = stringResource(id = R.string.Declined_call),
                                color = textColor,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = modifier
                            )
                        }

                        is TdApi.CallDiscardReasonDisconnected -> {
                            Text(
                                text = stringResource(id = R.string.Disconnected_client),
                                color = textColor,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = modifier
                            )
                        }

                        is TdApi.CallDiscardReasonEmpty -> {
                            Text(
                                text = stringResource(id = R.string.Failed_call),
                                color = textColor,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = modifier
                            )
                        }

                        is TdApi.CallDiscardReasonHungUp -> {
                            Text(
                                text = stringResource(id = R.string.Hung_up),
                                color = textColor,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = modifier
                            )
                        }

                        else -> {
                            Text(
                                text = stringResource(id = R.string.Unknown),
                                color = textColor,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = modifier
                            )
                        }
                    }
                    if (callDurationText.isNotBlank()) {
                        Text(
                            text = callDurationText,
                            color = textColor,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = modifier
                        )
                    }
                }
            }
        }
        is TdApi.MessageVideoNote -> {
            val thumbnail = content.videoNote.thumbnail
            Box(
                modifier = Modifier.clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    ThumbnailImage(
                        thumbnail = thumbnail.file,
                        imageWidth = thumbnail.width,
                        imageHeight = thumbnail.height,
                        textColor = Color(0xFFFEFEFE),
                        modifier = modifier
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.5f))
                    )
                } else {
                    Text(
                        text = stringResource(id = R.string.No_thumbnail_available),
                        color = Color(0xFFFEFEFE),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = modifier
                    )
                }

                if (stateDownload.value) SplashLoadingScreen()
                val videoFile = content.videoNote.video
                if (videoFile.local.isDownloadingCompleted) {
                    stateDownloadDone.value = true
                }
                if (stateDownloadDone.value) {
                    Image(
                        painter = painterResource(id = R.drawable.play),
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                    )
                } else {
                    if (!stateDownload.value) {
                        Image(
                            painter = painterResource(id = R.drawable.download),
                            contentDescription = null,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(36.dp)
                        )
                    }
                }
            }
        }
        else -> {
            SelectionContainer {
                Text(
                    text = stringResource(id = R.string.Unknown_Message) + if (showUnknownMessageType) "\nType: TdApi." + getMessageContentTypeName(content) else "",
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = modifier
                )
            }
        }
    }
}
