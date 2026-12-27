// 여러 화면이 함께 쓰는 조각
package com.namulabs.justinstallrn

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.namulabs.justinstallrn.core.Issue
import com.namulabs.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable fun Body(s: String, bold: Boolean = false, modifier: Modifier = Modifier) = Text(s, modifier, color = LocalLook.current.text, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = if (bold) FontWeight.SemiBold else null)
@Composable fun Hint(s: String, modifier: Modifier = Modifier) = Text(s, modifier, color = LocalLook.current.sub, fontSize = 13.sp, lineHeight = 19.sp)
@Composable fun Buttons(content: @Composable FlowRowScope.() -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), content = content)

@Composable
fun AppIcon(b: Bitmap?, size: Dp = 44.dp) { if (b != null) Image(b.asImageBitmap(), null, Modifier.size(size)) else Box(Modifier.size(size).clip(androidx.compose.foundation.shape.RoundedCornerShape(size / 4)).background(LocalLook.current.surface2), Alignment.Center) { Icon(Icons.Outlined.Android, null, tint = LocalLook.current.sub) } }
/** 천천히 읽는 아이콘 (목록용) */
@Composable
fun LazyIcon(key: String, size: Dp = 40.dp, load: () -> android.graphics.drawable.Drawable?) { val b by produceState<Bitmap?>(null, key) { value = withContext(Dispatchers.IO) { runCatching { load()?.toBitmap(96, 96) }.getOrNull() } }; AppIcon(b, size) }

/** 이름 : 값 한 줄 */
@Composable fun Fact(k: String, v: String) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { Text(k, Modifier.width(104.dp), color = LocalLook.current.sub, fontSize = 13.sp, lineHeight = 19.sp); SelectionContainer(Modifier.weight(1f)) { Text(v, color = LocalLook.current.text, fontSize = 13.sp, lineHeight = 19.sp) } }

@Composable
fun Tick(title: String, sub: String?, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) { val l = LocalLook.current
    Row(Modifier.fillMaxWidth().clip(l.btn).then(if (enabled) Modifier.clickable(role = Role.Checkbox) { onChange(!on) } else Modifier).heightIn(min = 48.dp).padding(vertical = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { NowCheck(on, null, enabled = enabled); Column(Modifier.weight(1f)) { Text(title, color = if (enabled) l.text else l.sub, fontSize = 15.sp, lineHeight = 20.sp); if (sub != null) Hint(sub) } } }

@Composable
fun IssueRow(i: Issue, onFix: ((Issue.Fix) -> Unit)?) { val l = LocalLook.current; val c = when (i.level) { Issue.Level.STOP -> l.danger; Issue.Level.WARN -> l.warn; else -> l.sub }
    Row(Modifier.fillMaxWidth().clip(l.btn).background(l.surface2).padding(12.dp), Arrangement.spacedBy(10.dp)) {
        Icon(when (i.level) { Issue.Level.STOP -> Icons.Outlined.Block; Issue.Level.WARN -> Icons.Outlined.WarningAmber; else -> Icons.Outlined.Info }, when (i.level) { Issue.Level.STOP -> t("막힘", "Blocked"); Issue.Level.WARN -> t("주의", "Caution"); else -> null }, Modifier.size(20.dp), tint = c)
        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) { Text(t(i.ko, i.en), color = l.text, fontSize = 14.sp, lineHeight = 20.sp)
            if (i.fix != null && onFix != null) NowBtn(when (i.fix) { Issue.Fix.DOWNGRADE -> t("옛 버전 덮어쓰기 켜기", "Allow going back"); Issue.Fix.TEST -> t("시험용 앱 허용", "Allow test apps"); Issue.Fix.OLD_TARGET -> t("옛 앱 허용", "Allow old apps"); Issue.Fix.FRESH -> t("옛 앱을 지우고 설치", "Remove the old app first"); Issue.Fix.MODIFY -> t("바꿔서 설치", "Change first") }) { onFix(i.fix) } }
    } }

/** 창 하나: 제목 · 내용 · 버튼 */
@Composable
fun Ask(title: String, onClose: () -> Unit, buttons: @Composable FlowRowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) = Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) { val l = LocalLook.current
    Surface(Modifier.padding(16.dp).widthIn(max = 560.dp).fillMaxWidth(), l.card, l.surface, l.text, border = if (l.dark && l.simple) null else BorderStroke(1.dp, l.line)) { Column(Modifier.padding(20.dp), Arrangement.spacedBy(14.dp)) {
        Text(title, color = l.text, fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, fontFamily = l.serif); Column(Modifier.weight(1f, false).verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp), content = content); FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp), content = buttons) } } }

@Composable
fun RowItem(icon: @Composable () -> Unit, title: String, sub: String, onClick: (() -> Unit)?, lines: Int = 3, end: @Composable () -> Unit = {}) { val l = LocalLook.current
    Row(Modifier.fillMaxWidth().clip(l.btn).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).heightIn(min = 60.dp).padding(vertical = 8.dp, horizontal = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { icon(); Column(Modifier.weight(1f)) { Text(title, color = l.text, fontSize = 15.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis); Text(sub, color = l.sub, fontSize = 13.sp, lineHeight = 18.sp, maxLines = lines, overflow = TextOverflow.Ellipsis) }; end() } }
fun toast(s: String) = ui { android.widget.Toast.makeText(App.ctx, s, android.widget.Toast.LENGTH_LONG).show() }
