package com.example.enhancementeffectgame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val Night = Color(0xFF10132A)
private val Panel = Color(0xFF202747)
private val Gold = Color(0xFFFFD77A)
private val Cyan = Color(0xFF7DEBFF)
private val Violet = Color(0xFFB99BFF)
private val Muted = Color(0xFFB8C0DD)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(16, 19, 42)
        window.navigationBarColor = android.graphics.Color.rgb(16, 19, 42)
        setContent { EnhancementGameApp() }
    }
}

private data class GameItem(
    val id: String,
    val name: String,
    val kind: String,
    val level: Int,
    val style: String,
    val acquired: Long,
    val maxed: Boolean = false
)

private enum class Page { HOME, GAME, INVENTORY, DETAIL, OPTIONS, DEVELOPER, SHOP, RANKING, RESULT }
private enum class GaugeStage { HORIZONTAL, CIRCLE, VERTICAL }

@Composable
private fun EnhancementGameApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("enhancement_local", android.content.Context.MODE_PRIVATE) }
    val items = remember { mutableStateListOf<GameItem>().apply { addAll(loadItems(prefs)) } }
    var page by remember { mutableStateOf(Page.HOME) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var showExit by remember { mutableStateOf(false) }
    var level by remember { mutableIntStateOf(0) }
    var attemptCount by remember { mutableIntStateOf(0) }
    var stageOneStartRight by remember { mutableStateOf(false) }
    var forceNext by remember { mutableStateOf(0) } // 1 success, -1 fail
    var autoInject by remember { mutableStateOf(false) }
    var autoDelay by remember { mutableLongStateOf(900L) }
    var autoAccuracy by remember { mutableFloatStateOf(0.65f) }
    var testCurrency by remember { mutableIntStateOf(1000) }
    var feedback by remember { mutableStateOf("마력의 흐름에 집중하세요.") }
    var music by remember { mutableStateOf(false) }
    var sfx by remember { mutableStateOf(true) }
    var voice by remember { mutableStateOf(false) }
    var vibration by remember { mutableStateOf(true) }
    var quality by remember { mutableStateOf("높음") }
    var backgroundIndex by remember { mutableIntStateOf(Random.nextInt(5)) }
    var resultText by remember { mutableStateOf("") }

    fun persist() = saveItems(prefs, items)
    fun currentItem(): GameItem? = items.firstOrNull { it.id == selectedId }
    fun beginGame() {
        val item = currentItem() ?: GameItem(System.currentTimeMillis().toString(), "초심자의 검", "검", 0, "성광", System.currentTimeMillis()).also { items.add(it); selectedId = it.id; persist() }
        level = item.level.coerceIn(0, 100)
        stageOneStartRight = Random.nextBoolean()
        attemptCount = 0
        feedback = "강화 게이지가 움직입니다. 원하는 순간 화면을 터치하세요."
        page = Page.GAME
    }
    fun finishAtHundred() {
        val old = currentItem() ?: return
        val updated = old.copy(level = 100, maxed = true)
        val index = items.indexOfFirst { it.id == old.id }
        if (index >= 0) items[index] = updated
        persist()
        resultText = "${updated.name}이(가) +100 최종 각성에 도달했습니다!"
        autoInject = false
        page = Page.RESULT
    }
    fun judge(gaugeSuccess: Boolean? = null) {
        if (page != Page.GAME || level >= 100) return
        val stage = when { level < 30 -> GaugeStage.HORIZONTAL; level < 60 -> GaugeStage.CIRCLE; else -> GaugeStage.VERTICAL }
        val threshold = when (stage) { GaugeStage.HORIZONTAL -> 0.56f; GaugeStage.CIRCLE -> 0.43f; GaugeStage.VERTICAL -> 0.30f }
        val success = when (forceNext) { 1 -> true; -1 -> false; else -> gaugeSuccess ?: (Random.nextFloat() < threshold) }
        forceNext = 0
        attemptCount += 1
        // Stage 1 chooses a fresh starting endpoint for every individual attempt.
        if (level < 30) stageOneStartRight = Random.nextBoolean()
        if (success) {
            level += 1
            feedback = "강화 성공! +$level"
            val old = currentItem()
            if (old != null) {
                val index = items.indexOfFirst { it.id == old.id }
                if (index >= 0) items[index] = old.copy(level = level)
                persist()
            }
            if (level >= 100) finishAtHundred()
        } else {
            feedback = "강화 실패. 다음 기회를 노리세요."
        }
    }

    LaunchedEffect(autoInject, page, autoDelay, autoAccuracy) {
        while (autoInject && page == Page.GAME) {
            delay(autoDelay.coerceIn(180L, 3000L))
            if (autoInject && page == Page.GAME) {
                forceNext = if (Random.nextFloat() < autoAccuracy) 1 else -1
                judge()
            }
        }
    }

    BackHandler(enabled = page != Page.HOME) {
        if (page == Page.GAME) showExit = true else page = when (page) { Page.DETAIL -> Page.INVENTORY; Page.RESULT -> Page.HOME; else -> Page.HOME }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Panel, primary = Gold, secondary = Cyan)) {
        Box(Modifier.fillMaxSize().background(Night)) {
            when (page) {
                Page.HOME -> HomeScreen(
                    item = currentItem(), backgroundIndex = backgroundIndex,
                    onPlay = { if (currentItem() == null) { selectedId = null; beginGame() } else beginGame() },
                    onItems = { page = Page.INVENTORY }, onOptions = { page = Page.OPTIONS },
                    onDeveloper = { page = Page.DEVELOPER }, onShop = { page = Page.SHOP }, onRanking = { page = Page.RANKING },
                    onBackground = { backgroundIndex = (backgroundIndex + 1) % 5 }
                )
                Page.GAME -> key(attemptCount) { GameScreen(level, stageOneStartRight, feedback, onTap = { gaugeSuccess -> judge(gaugeSuccess) }, onExit = { showExit = true }) }
                Page.INVENTORY -> InventoryScreen(items, onBack = { page = Page.HOME }, onSelect = { selectedId = it; page = Page.DETAIL }, onNew = {
                    val item = GameItem(System.currentTimeMillis().toString(), "새로운 장비", "검", 0, "성광", System.currentTimeMillis())
                    items.add(item); selectedId = item.id; persist()
                })
                Page.DETAIL -> {
                    val item = currentItem()
                    if (item == null) page = Page.INVENTORY else ItemDetailScreen(item, onBack = { page = Page.INVENTORY }, onRename = { name ->
                        val i = items.indexOfFirst { it.id == item.id }; if (i >= 0) items[i] = item.copy(name = name); persist()
                    }, onRepresent = { selectedId = item.id; page = Page.HOME }, onEnhance = { beginGame() }, onDelete = {
                        items.removeAll { it.id == item.id }; selectedId = items.firstOrNull()?.id; persist(); page = Page.INVENTORY
                    })
                }
                Page.OPTIONS -> OptionsScreen(music, sfx, voice, vibration, quality, onBack = { page = Page.HOME }, onMusic = { music = it }, onSfx = { sfx = it }, onVoice = { voice = it }, onVibration = { vibration = it }, onQuality = { quality = it })
                Page.DEVELOPER -> DeveloperScreen(autoInject, autoDelay, autoAccuracy, onBack = { page = Page.HOME }, onAuto = { autoInject = it }, onDelay = { autoDelay = it }, onAccuracy = { autoAccuracy = it }, onSuccess = { forceNext = 1 }, onFailure = { forceNext = -1 }, onSetLevel = { level = it.coerceIn(0, 99); currentItem()?.let { item -> val i = items.indexOfFirst { it.id == item.id }; if (i >= 0) items[i] = item.copy(level = level); persist() } }, onReset = { level = 0; autoInject = false })
                Page.SHOP -> SimplePage("마력 상점", "스타일 변경권과 마력 재화를 준비 중입니다.", onBack = { page = Page.HOME })
                Page.RANKING -> SimplePage("온라인 랭킹", "랭킹 서버 및 Google 로그인 연동 전입니다. 로컬 테스트 기록은 온라인 순위에 제출되지 않습니다.", onBack = { page = Page.HOME })
                Page.RESULT -> ResultScreen(resultText, onHome = { page = Page.HOME }, onItems = { page = Page.INVENTORY })
            }
            if (showExit) AlertDialog(
                onDismissRequest = { showExit = false },
                title = { Text("강화 플레이 종료") },
                text = { Text("현재 강화 단계와 획득한 아이템을 저장하고 메인 화면으로 돌아갈까요?") },
                confirmButton = { TextButton(onClick = { autoInject = false; persist(); showExit = false; page = Page.HOME }) { Text("저장 후 나가기") } },
                dismissButton = { TextButton(onClick = { showExit = false }) { Text("계속하기") } },
                containerColor = Panel
            )
        }
    }
}

@Composable
private fun FantasyBackdrop(index: Int, modifier: Modifier = Modifier) {
    val names = listOf("신비로운 마법 성소", "마법사의 탑", "고대 신전", "차원의 공간", "마력의 대장간")
    val transition = rememberInfiniteTransition(label = "ambient")
    val drift by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "drift")
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF11172F), Color(0xFF29234C), Color(0xFF0B1024))))
        val center = Offset(size.width * (0.5f + (drift - .5f) * .12f), size.height * .43f)
        drawCircle(Color(0x337DEBFF), size.minDimension * .34f, center)
        drawCircle(Color(0x227DEBFF), size.minDimension * .23f, center, style = Stroke(2.dp.toPx()))
        for (i in 0..42) {
            val x = (i * 97f % size.width)
            val y = (i * 173f % size.height)
            val r = (1.2f + (i % 4) * .65f).dp.toPx()
            drawCircle(if (i % 3 == 0) Gold.copy(alpha = .45f) else Cyan.copy(alpha = .30f), r, Offset(x, (y + drift * 28f) % size.height))
        }
        // stylized silhouette layers; final art can replace these independent background assets
        val baseY = size.height * .76f
        drawRect(Color(0x55202949), Offset(0f, baseY), Size(size.width, size.height - baseY))
        val towerColor = Color(0x774A426B)
        when (index) {
            0 -> { drawRect(towerColor, Offset(size.width*.18f, baseY-size.height*.20f), Size(size.width*.64f, size.height*.20f)); drawCircle(Gold.copy(alpha=.45f), 28.dp.toPx(), Offset(size.width*.5f, baseY-size.height*.2f)) }
            1 -> { drawRect(towerColor, Offset(size.width*.39f, baseY-size.height*.52f), Size(size.width*.22f, size.height*.52f)); drawCircle(towerColor, size.width*.15f, Offset(size.width*.5f, baseY-size.height*.52f)) }
            2 -> for (i in 0..4) drawRect(towerColor, Offset(size.width*(.08f+i*.19f), baseY-size.height*(.22f+(i%2)*.08f)), Size(size.width*.12f, size.height*(.22f+(i%2)*.08f)))
            3 -> { drawCircle(Color(0x554D68B5), size.minDimension*.32f, center, style=Stroke(5.dp.toPx())); drawCircle(Color(0x337DEBFF), size.minDimension*.22f, center, style=Stroke(2.dp.toPx())) }
            else -> { drawRect(towerColor, Offset(size.width*.12f, baseY-size.height*.24f), Size(size.width*.76f, size.height*.24f)); drawCircle(Color(0x55FF9C54), 32.dp.toPx(), Offset(size.width*.5f, baseY-size.height*.16f)) }
        }
    }
}

@Composable
private fun HomeScreen(item: GameItem?, backgroundIndex: Int, onPlay: () -> Unit, onItems: () -> Unit, onOptions: () -> Unit, onDeveloper: () -> Unit, onShop: () -> Unit, onRanking: () -> Unit, onBackground: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        FantasyBackdrop(backgroundIndex)
        Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column { Text("별빛의 대장간", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text("마력의 계승자 · Lv. 1", color = Muted, fontSize = 12.sp) }
                TextButton(onClick = onOptions) { Text("⚙ 설정", color = Color.White) }
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("✧", color = Gold, fontSize = 42.sp)
                Text(item?.name ?: "각성의 무기", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("${item?.level ?: 0} / 100", color = Gold, fontSize = 18.sp)
                Text("${item?.style ?: "성광"} 스타일", color = Muted)
                Spacer(Modifier.height(14.dp))
                Text("✦", color = Cyan, fontSize = 76.sp)
                Text("${listOf("신비로운 마법 성소", "마법사의 탑", "고대 신전", "차원의 공간", "마력의 대장간")[backgroundIndex]}", color = Muted, fontSize = 12.sp)
                TextButton(onClick = onBackground) { Text("배경 변경", color = Cyan) }
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = onPlay, Modifier.fillMaxWidth().height(58.dp), colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night), shape = RoundedCornerShape(18.dp)) { Text("강화 시작", fontSize = 19.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeButton("아이템 보기", Modifier.weight(1f), onItems)
                HomeButton("상점", Modifier.weight(1f), onShop)
                HomeButton("랭킹", Modifier.weight(1f), onRanking)
            }
            TextButton(onClick = onDeveloper) { Text("개발자 옵션", color = Muted, fontSize = 12.sp) }
        }
    }
}

@Composable private fun HomeButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier.height(46.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Violet.copy(alpha=.6f)), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White), shape = RoundedCornerShape(14.dp)) { Text(text, fontSize = 13.sp) }
}

@Composable
private fun GameScreen(level: Int, startRight: Boolean, feedback: String, onTap: (Boolean) -> Unit, onExit: () -> Unit) {
    val stage = when { level < 30 -> GaugeStage.HORIZONTAL; level < 60 -> GaugeStage.CIRCLE; else -> GaugeStage.VERTICAL }
    val transition = rememberInfiniteTransition(label = "gauge")
    // 이동과 회전은 서로 독립된 애니메이션 값으로 유지한다.
    val travel by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(if (level < 60) 1900 else 1400, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "travel"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "spin"
    )
    // pointerInput은 매 프레임 재시작하지 않는다. 터치 순간의 최신 애니메이션 값을 읽는다.
    val latestTravel by rememberUpdatedState(travel)
    val latestSpin by rememberUpdatedState(spin)
    val stageName = when(stage) { GaugeStage.HORIZONTAL -> "제1단계 · 수평 공명"; GaugeStage.CIRCLE -> "제2단계 · 원형 공명"; GaugeStage.VERTICAL -> "제3단계 · 수직 회전 공명" }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0E132C), Color(0xFF25244D), Color(0xFF080D20))))) {
        FantasyBackdrop((level / 20) % 5, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("강화 의식", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onExit) { Text("나가기", color = Color.White) }
            }
            Spacer(Modifier.height(18.dp))
            Text("+$level", color = Gold, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold)
            Text(stageName, color = Cyan, fontSize = 15.sp)
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth().height(270.dp).clip(RoundedCornerShape(28.dp)).background(Color(0x77212A4D)).border(1.dp, Violet.copy(alpha=.5f), RoundedCornerShape(28.dp)).pointerInput(level, startRight) { detectTapGestures {
                    // 터치는 1회 입력으로만 판정한다. 홀드/프레임 재호출은 발생하지 않는다.
                    val t = latestTravel
                    val rotation = latestSpin
                    val inZone = when (stage) {
                        GaugeStage.HORIZONTAL -> {
                            val x = if (startRight) .88f - .76f * t else .12f + .76f * t
                            x in .43f.. .57f
                        }
                        GaugeStage.CIRCLE -> t in .43f.. .57f
                        GaugeStage.VERTICAL -> {
                            // 수직 이동값으로 판정하고, 회전값은 실제 표시 애니메이션과
                            // 같은 프레임의 상태로 읽어 좌표 계산 시점이 어긋나지 않게 한다.
                            val y = .15f + .70f * t
                            val angle = rotation * PI / 180.0
                            val halfBarX = cos(angle).toFloat() * .19f
                            val halfBarY = sin(angle).toFloat() * .19f
                            // 회전 막대의 양 끝이 판정 중앙 구간을 통과하는 상태를 반영한다.
                            y in .43f.. .57f && (kotlin.math.abs(halfBarX) + kotlin.math.abs(halfBarY)) > .10f
                        }
                    }
                    onTap(inZone)
                } }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2f; val cy = size.height / 2f
                    drawCircle(Cyan.copy(alpha=.12f), size.minDimension*.36f, Offset(cx,cy))
                    drawCircle(Gold.copy(alpha=.28f), size.minDimension*.31f, Offset(cx,cy), style=Stroke(2.dp.toPx()))
                    for (i in 0..11) {
                        val a = i * PI / 6
                        drawLine(Violet.copy(alpha=.5f), Offset(cx+cos(a).toFloat()*size.minDimension*.31f, cy+sin(a).toFloat()*size.minDimension*.31f), Offset(cx+cos(a).toFloat()*size.minDimension*.35f, cy+sin(a).toFloat()*size.minDimension*.35f), 2.dp.toPx())
                    }
                    when(stage) {
                        GaugeStage.HORIZONTAL -> {
                            val x = if (startRight) size.width*(.88f-.76f*travel) else size.width*(.12f+.76f*travel)
                            drawLine(Color(0x557DEBFF), Offset(size.width*.10f,cy), Offset(size.width*.90f,cy), 4.dp.toPx(), cap=StrokeCap.Round)
                            drawLine(Gold, Offset(x,cy-58.dp.toPx()), Offset(x,cy+58.dp.toPx()), 7.dp.toPx(), cap=StrokeCap.Round)
                            drawCircle(Color.White, 7.dp.toPx(), Offset(x,cy))
                        }
                        GaugeStage.CIRCLE -> {
                            val a = travel * 2f * PI
                            val x = cx + cos(a).toFloat()*size.minDimension*.29f; val y = cy + sin(a).toFloat()*size.minDimension*.29f
                            drawCircle(Color(0x557DEBFF), size.minDimension*.29f, Offset(cx,cy), style=Stroke(4.dp.toPx()))
                            drawLine(Gold, Offset(x-25.dp.toPx(),y), Offset(x+25.dp.toPx(),y), 7.dp.toPx(), cap=StrokeCap.Round)
                            drawCircle(Color.White, 7.dp.toPx(), Offset(x,y))
                        }
                        GaugeStage.VERTICAL -> {
                            val y = size.height*(.15f+.70f*travel)
                            // The vertical translation and self-rotation are independent animations.
                            val rad = spin * PI / 180.0
                            val dx = cos(rad).toFloat()*52.dp.toPx(); val dy = sin(rad).toFloat()*52.dp.toPx()
                            drawLine(Color(0x557DEBFF), Offset(cx,size.height*.12f), Offset(cx,size.height*.88f), 4.dp.toPx(), cap=StrokeCap.Round)
                            drawLine(Gold, Offset(cx-dx,y-dy), Offset(cx+dx,y+dy), 8.dp.toPx(), cap=StrokeCap.Round)
                            drawCircle(Color.White, 7.dp.toPx(), Offset(cx,y))
                        }
                    }
                }
                Text("터치", color = Color.White.copy(alpha=.75f), fontSize = 13.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom=14.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(feedback, color = if (feedback.contains("성공")) Gold else Muted, textAlign = TextAlign.Center, minLines = 2)
            Text("화면의 게이지 영역을 한 번 터치해 판정", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun InventoryScreen(items: List<GameItem>, onBack: () -> Unit, onSelect: (String) -> Unit, onNew: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Night).padding(18.dp)) {
        Header("보유 아이템", onBack)
        Button(onClick = onNew, Modifier.fillMaxWidth()) { Text("새 아이템 등록") }
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) Text("저장된 아이템이 없습니다.", color = Muted)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.id }) { item ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).clickable { onSelect(item.id) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("✦", color = Gold, fontSize = 28.sp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(item.name, color = Color.White, fontWeight = FontWeight.Bold); Text("${item.kind} · ${item.style} · +${item.level}", color = Muted, fontSize = 12.sp) }
                    if (item.maxed) Text("+100", color = Gold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ItemDetailScreen(item: GameItem, onBack: () -> Unit, onRename: (String) -> Unit, onRepresent: () -> Unit, onEnhance: () -> Unit, onDelete: () -> Unit) {
    var name by remember(item.id) { mutableStateOf(item.name) }
    var confirmDelete by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Night).padding(18.dp)) {
        Header("아이템 상세", onBack)
        Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(24.dp)).background(Brush.radialGradient(listOf(Color(0xFF46527E), Color(0xFF1A2040)))), contentAlignment = Alignment.Center) { Text("✧", color = Gold, fontSize = 100.sp) }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(name, { name = it }, label = { Text("아이템 이름") }, modifier = Modifier.fillMaxWidth())
        Text("종류: ${item.kind}     강화 단계: +${item.level}", color = Color.White, modifier = Modifier.padding(top=12.dp))
        Text("강화 스타일: ${item.style}     최종 각성: ${if(item.maxed) "달성" else "미달성"}", color = Muted, modifier = Modifier.padding(top=6.dp))
        Spacer(Modifier.height(16.dp))
        Button(onClick = { onRename(name) }, Modifier.fillMaxWidth()) { Text("이름 저장") }
        OutlinedButton(onClick = onRepresent, Modifier.fillMaxWidth()) { Text("대표 아이템으로 설정") }
        OutlinedButton(onClick = onEnhance, Modifier.fillMaxWidth()) { Text("이 아이템 강화") }
        TextButton(onClick = { confirmDelete = true }) { Text("아이템 삭제", color = Color(0xFFFF8B91)) }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("아이템 삭제") }, text = { Text("이 아이템을 삭제할까요?") }, confirmButton = { TextButton(onClick = onDelete) { Text("삭제") } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("취소") } })
}

@Composable
private fun OptionsScreen(music: Boolean, sfx: Boolean, voice: Boolean, vibration: Boolean, quality: String, onBack: () -> Unit, onMusic: (Boolean) -> Unit, onSfx: (Boolean) -> Unit, onVoice: (Boolean) -> Unit, onVibration: (Boolean) -> Unit, onQuality: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(Night).padding(18.dp)) {
        Header("환경 설정", onBack)
        SettingSwitch("배경 음악", music, onMusic); SettingSwitch("효과음", sfx, onSfx); SettingSwitch("음성 안내", voice, onVoice); SettingSwitch("진동", vibration, onVibration)
        Text("그래픽 품질", color = Gold, modifier = Modifier.padding(top=18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("절전", "보통", "높음").forEach { FilterChip(selected = quality == it, onClick = { onQuality(it) }, label = { Text(it) }) } }
        Text("언어: 한국어", color = Muted, modifier = Modifier.padding(top=16.dp))
        Text("계정 및 저장 데이터: 로컬 저장 모드", color = Muted)
        Text("게임 정보 · 개인정보 및 서비스 안내", color = Muted)
    }
}

@Composable private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=8.dp), verticalAlignment = Alignment.CenterVertically) { Text(label, color = Color.White, modifier = Modifier.weight(1f)); Switch(checked, onChange) }
}

@Composable
private fun DeveloperScreen(auto: Boolean, delayMs: Long, accuracy: Float, onBack: () -> Unit, onAuto: (Boolean) -> Unit, onDelay: (Long) -> Unit, onAccuracy: (Float) -> Unit, onSuccess: () -> Unit, onFailure: () -> Unit, onSetLevel: (Int) -> Unit, onReset: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Night).padding(18.dp)) {
        Header("개발자 옵션", onBack)
        Text("테스트 전용 · 실제 랭킹 제출 제외", color = Gold, fontSize = 12.sp)
        SettingSwitch("자동 주입", auto, onAuto)
        Text("자동 주입 간격: ${delayMs}ms", color = Color.White)
        Slider(delayMs.toFloat(), { onDelay(it.toLong()) }, valueRange = 180f..3000f)
        Text("자동 주입 정확도: ${(accuracy*100).toInt()}%", color = Color.White)
        Slider(accuracy, onAccuracy, valueRange = .05f..1f)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = onSuccess, modifier=Modifier.weight(1f)) { Text("다음 판정 성공") }; Button(onClick = onFailure, modifier=Modifier.weight(1f)) { Text("다음 판정 실패") } }
        Text("강화 단계 직접 설정", color = Gold, modifier = Modifier.padding(top=14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(0, 29, 30, 59, 60, 99).forEach { OutlinedButton(onClick = { onSetLevel(it) }, contentPadding = PaddingValues(horizontal=9.dp, vertical=6.dp)) { Text("+$it") } } }
        OutlinedButton(onClick = onReset, Modifier.fillMaxWidth()) { Text("테스트 단계 초기화") }
        Text("게이지 속도·회전 속도·성공 영역 크기 및 확률 곡선의 세부 슬라이더는 후속 개발 항목입니다.", color = Muted, fontSize = 12.sp)
    }
}

@Composable private fun ResultScreen(message: String, onHome: () -> Unit, onItems: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF171B3D), Color(0xFF49366B)))), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("✦", color = Gold, fontSize = 84.sp)
            Text("최종 각성", color = Gold, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
            Text(message, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(20.dp))
            Button(onClick = onItems, Modifier.fillMaxWidth()) { Text("저장된 아이템 보기") }
            TextButton(onClick = onHome) { Text("메인 화면으로", color = Color.White) }
        }
    }
}

@Composable private fun SimplePage(title: String, message: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Night).padding(18.dp)) { Header(title, onBack); Text(message, color = Muted, modifier=Modifier.padding(top=20.dp)) }
}

@Composable private fun Header(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom=18.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text("‹ 뒤로", color = Cyan) }
        Text(title, color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

private fun saveItems(prefs: android.content.SharedPreferences, items: List<GameItem>) {
    val array = JSONArray()
    items.forEach { array.put(JSONObject().put("id", it.id).put("name", it.name).put("kind", it.kind).put("level", it.level).put("style", it.style).put("acquired", it.acquired).put("maxed", it.maxed)) }
    prefs.edit().putString("items", array.toString()).apply()
}

private fun loadItems(prefs: android.content.SharedPreferences): List<GameItem> {
    return try {
        val array = JSONArray(prefs.getString("items", "[]"))
        (0 until array.length()).map { i -> val o = array.getJSONObject(i); GameItem(o.optString("id"), o.optString("name"), o.optString("kind"), o.optInt("level"), o.optString("style"), o.optLong("acquired"), o.optBoolean("maxed")) }
    } catch (_: Exception) { emptyList() }
}
