/*
 * Copyright (c) 2025 gohj99. Lorem ipsum dolor sit amet, consectetur adipiscing elit.
 * Morbi non lorem porttitor neque feugiat blandit. Ut vitae ipsum eget quam lacinia accumsan.
 * Etiam sed turpis ac ipsum condimentum fringilla. Maecenas magna.
 * Proin dapibus sapien vel ante. Aliquam erat volutpat. Pellentesque sagittis ligula eget metus.
 * Vestibulum commodo. Ut rhoncus gravida arcu.
 */

package com.gohj99.tgwear.ui.chat

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gohj99.tgwear.R
import com.gohj99.tgwear.TgApiManager.tgApi
import com.gohj99.tgwear.ui.CustomButton
import com.gohj99.tgwear.utils.formatTimestampToTime
import com.gohj99.tgwear.utils.telegram.*
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi

@Composable
fun MessageMainBodyCompose(
    message: TdApi.Message,
    editDate: Int,
    modifier: Modifier = Modifier,
    alignment: Arrangement.Horizontal = Arrangement.End,
    textColor: Color = Color.White,
    backgroundColor: Color = Color(0xFF3A4048),
    stateDownload: MutableState<Boolean>,
    stateDownloadDone: MutableState<Boolean>,
    showUnknownMessageType: Boolean,
    selectMessage: MutableState<TdApi.Message>,
    isLongPressed: MutableState<Boolean>,
    lastReadOutboxMessageId: MutableState<Long>,
    lastReadInboxMessageId: MutableState<Long>,
    onLinkClick: (String) -> Unit,
    press: (TdApi.Message) -> Unit,
    chatTopics: Map<Long, String>,
    isCurrentUser: Boolean,
    onCall: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    val forwardInfo = message.forwardInfo
    var authorSignature: String? = null
    if (!message.authorSignature.isEmpty()) authorSignature = message.authorSignature
    else if (forwardInfo != null) {
        if (forwardInfo.origin is TdApi.MessageOriginChannel) {
            authorSignature = (forwardInfo.origin as TdApi.MessageOriginChannel).authorSignature
        }
    }
    val editText = stringResource(R.string.edit)
    val timeShowText = remember(editDate) { if (editDate == 0) formatTimestampToTime(message.date)
    else "$editText ${formatTimestampToTime(editDate)}" }

    Row(
        modifier = Modifier
            .padding(
                start = 5.dp,
                end = 5.dp,
                top = 6.5.dp,
                bottom = 3.dp
            )
            .fillMaxWidth(),
        horizontalArrangement = alignment
    ) {
        Column(
            modifier = Modifier
                .background(
                    backgroundColor,
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(
                    start = 8.dp,
                    end = 8.dp,
                    top = 6.dp,
                    bottom = 0.5.dp
                )
        ) {
            // 메시지 본문 영역
            Column(
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = {
                                selectMessage.value = message
                                isLongPressed.value = true
                            },
                            onTap = {
                                if (!stateDownload.value) {
                                    val videoFile = when (message.content) {
                                        is TdApi.MessageVideo ->
                                            (message.content as TdApi.MessageVideo).video.video
                                        is TdApi.MessageVideoNote ->
                                            (message.content as TdApi.MessageVideoNote).videoNote.video
                                        else -> null
                                    }
                                    if (videoFile != null && !videoFile.local.isDownloadingCompleted) {
                                        tgApi!!.downloadFile(
                                            file = videoFile,
                                            schedule = { schedule ->
                                                println("下载进度: $schedule")
                                            },
                                            completion = { boolean, path ->
                                                println("下载完成情况: $boolean")
                                                println("下载路径: $path")
                                                stateDownload.value = false
                                                stateDownloadDone.value = true
                                            }
                                        )
                                        stateDownload.value = true
                                    }
                                    press(message)
                                }
                            }
                        )
                    }
            ) {
                val content = message.content
                // 渲染话题 정보
                if (chatTopics.keys.isNotEmpty()) {
                    val messageThreadId = message.messageThreadId
                    if (messageThreadId in chatTopics.keys) {
                        chatTopics[messageThreadId]?.let {
                            TopicInfoCompose(
                                it,
                                if (isCurrentUser) Color(0xFF49617A) else Color(0xFF344350))
                        }
                    } else {
                        chatTopics[0L]?.let {
                            TopicInfoCompose(it,
                                if (isCurrentUser) Color(0xFF49617A) else Color(0xFF344350))
                        }
                    }
                }

                // 绘制消息
                messageDrawer(
                    content = content,
                    onLinkClick = onLinkClick,
                    textColor = textColor,
                    stateDownload = stateDownload,
                    stateDownloadDone = stateDownloadDone,
                    onCall = onCall,
                    showUnknownMessageType = showUnknownMessageType
                )
            }

            // 인라인 키보드 (봇 버튼)
            message.replyMarkup?.let { markup ->
                if (markup is TdApi.ReplyMarkupInlineKeyboard) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        markup.rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                row.forEach { button ->
                                    var isButtonClicked by remember { mutableStateOf(false) }
                                    
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 32.dp)
                                            .background(
                                                if (isButtonClicked) Color(0xFF4CAF50) else Color(0xFF2C323A), 
                                                RoundedCornerShape(6.dp)
                                            )
                                            .clickable {
                                                val type = button.type
                                                if (type is TdApi.InlineKeyboardButtonTypeCallback) {
                                                    isButtonClicked = true
                                                    coroutineScope.launch {
                                                        try {
                                                            // 항상 최신 상태의 메시지 ID를 사용하도록 시도
                                                            val result = tgApi?.sendRequest(TdApi.GetCallbackQueryAnswer(
                                                                message.chatId,
                                                                message.id,
                                                                TdApi.CallbackQueryPayloadData(type.data)
                                                            ))
                                                            
                                                            if (result is TdApi.CallbackQueryAnswer) {
                                                                if (!result.text.isNullOrEmpty()) {
                                                                    Toast.makeText(context, result.text, Toast.LENGTH_SHORT).show()
                                                                }
                                                                // 버튼 클릭 성공 후 메시지 강제 갱신 시도
                                                                tgApi?.reloadMessageById(message.id)
                                                            }
                                                        } catch (e: Exception) {
                                                            val errorMsg = e.message ?: ""
                                                            println(">>> DEBUG: Callback Failed: $errorMsg")
                                                            
                                                            if (errorMsg.contains("MESSAGE_ID_INVALID")) {
                                                                Toast.makeText(context, "ID 만료. 다시 시도해 주세요.", Toast.LENGTH_SHORT).show()
                                                                // ID가 유효하지 않으면 메시지를 다시 불러옴
                                                                tgApi?.reloadMessageById(message.id)
                                                            } else {
                                                                Toast.makeText(context, "Error: $errorMsg", Toast.LENGTH_SHORT).show()
                                                            }
                                                        } finally {
                                                            kotlinx.coroutines.delay(500)
                                                            isButtonClicked = false
                                                        }
                                                    }
                                                } else if (type is TdApi.InlineKeyboardButtonTypeUrl) {
                                                    onLinkClick(type.url)
                                                }
                                            }
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = button.text,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = modifier
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 时间和已修改标记
                Text(
                    text = timeShowText,
                    modifier = modifier,
                    color = Color(0xFF6A86A3),
                    style = MaterialTheme.typography.bodySmall
                )

                // 已读未독标识
                if (message.isOutgoing) {
                    if (message.id <= lastReadOutboxMessageId.value) {
                        Image(
                            painter = painterResource(id = R.drawable.outgoing_read),
                            contentDescription = null,
                            modifier = Modifier
                                .size(19.4.dp, 12.dp)
                                .graphicsLayer(alpha = 0.5f)
                                .padding(start = 3.8.dp)
                        )
                    } else if (message.id <= lastReadInboxMessageId.value) {
                        Image(
                            painter = painterResource(id = R.drawable.outgoing),
                            contentDescription = null,
                            modifier = Modifier
                                .size(16.2.dp, 11.dp)
                                .graphicsLayer(alpha = 0.5f)
                                .padding(start = 3.5.dp)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.sending),
                            contentDescription = null,
                            modifier = Modifier
                                    .size(15.8.dp, 12.dp)
                                    .graphicsLayer(alpha = 0.5f)
                                    .padding(start = 3.5.dp)
                        )
                    }
                }

                // 署名
                authorSignature?.let {
                    Text(
                        text = it,
                        color = Color(0xFF6A86A3),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .weight(1f)
                            .wrapContentWidth(Alignment.End)
                    )
                }
            }
        }
    }
}
