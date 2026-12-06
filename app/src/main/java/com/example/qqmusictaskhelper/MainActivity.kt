package com.example.qqmusictaskhelper

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { TaskHelperApp(this) } }
    }
}

data class TaskItem(
    val name: String,
    val packageName: String,
    val seconds: Int,
    val note: String
)
data class HistoryItem(val name: String, val result: String, val at: String)

private val defaultTasks = listOf(
    TaskItem("菜鸟集运", "com.cainiao.wireless", 15, "打开应用并按活动要求浏览"),
    TaskItem("唯品会", "com.achievo.vipshop", 5, "打开应用并按活动要求浏览"),
    TaskItem("阿里巴巴", "com.alibaba.wireless", 0, "截图显示 4 天后开放；请以活动页面为准")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskHelperApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("task_helper", Context.MODE_PRIVATE) }
    var targetText by remember { mutableStateOf(prefs.getInt("target", 1).toString()) }
    var completed by remember { mutableIntStateOf(prefs.getInt("completed", 0)) }
    var activeName by remember { mutableStateOf("") }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }
    var currentStatus by remember { mutableStateOf("等待你选择任务") }
    var tab by remember { mutableIntStateOf(0) }
    var history by remember { mutableStateOf(loadHistory(prefs)) }
    var tasks by remember { mutableStateOf(defaultTasks) }
    val target = targetText.toIntOrNull()?.coerceIn(1, 10000) ?: 1

    fun saveState() {
        prefs.edit().putInt("target", target).putInt("completed", completed).apply()
    }
    fun addHistory(name: String, result: String) {
        history = listOf(HistoryItem(name, result, now())) + history
        val arr = JSONArray()
        history.take(300).forEach {
            arr.put(JSONObject().put("name", it.name).put("result", it.result).put("at", it.at))
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }
    fun openTask(task: TaskItem) {
        if (task.seconds <= 0) {
            currentStatus = "该任务尚未开放，请按金币中心倒计时等待"
            Toast.makeText(context, currentStatus, Toast.LENGTH_LONG).show()
            return
        }
        try {
            val launch = context.packageManager.getLaunchIntentForPackage(task.packageName)
            if (launch == null) {
                currentStatus = "${task.name} 尚未安装。请先从官方应用商店手动安装，再回来打开。"
                Toast.makeText(context, currentStatus, Toast.LENGTH_LONG).show()
                addHistory(task.name, "未安装：未启动")
                return
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            activeName = task.name
            secondsLeft = task.seconds
            timerRunning = true
            currentStatus = "已打开 ${task.name}；请按活动要求真实浏览"
        } catch (e: Exception) {
            currentStatus = "无法打开应用：${e.message ?: "未知错误"}"
        }
    }

    LaunchedEffect(timerRunning, secondsLeft) {
        if (timerRunning && secondsLeft > 0) {
            kotlinx.coroutines.delay(1000)
            secondsLeft -= 1
        } else if (timerRunning && secondsLeft == 0) {
            timerRunning = false
            currentStatus = "$activeName 计时结束。请返回金币中心确认任务是否完成。"
            addHistory(activeName, "计时结束；待用户核验金币中心状态")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Column {
                    Text("QQ 音乐金币任务助手", fontWeight = FontWeight.Bold)
                    Text("下载后打开 · 浏览计时 · 人工核验", style = MaterialTheme.typography.labelSmall)
                } },
                actions = { Icon(Icons.Default.MonetizationOn, null, Modifier.padding(16.dp)) }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 },
                    icon = { Icon(Icons.Default.TaskAlt, null) }, label = { Text("任务") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.History, null) }, label = { Text("记录") })
            }
        }
    ) { padding ->
        if (tab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("循环计划", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = targetText, onValueChange = { targetText = it.filter(Char::isDigit); saveState() },
                                modifier = Modifier.fillMaxWidth(), label = { Text("目标完成轮数 N") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                supportingText = { Text("最多记录 10000 轮；重复领奖是否有效由活动规则决定") }
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("已核验记录：$completed / $target", fontWeight = FontWeight.SemiBold)
                                Text("可继续手动执行")
                            }
                            LinearProgressIndicator(
                                progress = { (completed.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (timerRunning) {
                                Text("$activeName 浏览计时：${secondsLeft}s", color = MaterialTheme.colorScheme.primary)
                                LinearProgressIndicator(
                                    progress = { 1f - secondsLeft.toFloat() / (tasks.find { it.name == activeName }?.seconds?.coerceAtLeast(1) ?: 15) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(currentStatus, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    timerRunning = false; secondsLeft = 0
                                    currentStatus = "计时已取消"
                                }, enabled = timerRunning) { Text("停止计时") }
                                Button(onClick = {
                                    completed = (completed + 1).coerceAtMost(target)
                                    saveState()
                                    currentStatus = "已由你确认一轮完成；请确保金币中心已显示完成"
                                    addHistory(activeName.ifBlank { "手动确认" }, "用户确认完成第 $completed 轮")
                                }, enabled = !timerRunning && completed < target) {
                                    Text("我已在金币中心核验完成")
                                }
                            }
                        }
                    }
                }
                item {
                    Text("金币中心任务", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("根据你提供的截图建立任务模板；奖励和可用状态以金币中心实时页面为准。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(tasks) { task ->
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(task.name, fontWeight = FontWeight.Bold)
                                    Text(if (task.seconds > 0) "打开后计时 ${task.seconds} 秒" else task.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (task.seconds > 0) {
                                    Button(onClick = { openTask(task) }) {
                                        Icon(Icons.Default.OpenInNew, null); Spacer(Modifier.width(4.dp)); Text("打开应用")
                                    }
                                } else {
                                    AssistChip(onClick = { currentStatus = "此任务未到开放时间，请稍后在金币中心查看" },
                                        label = { Text("未开放") }, leadingIcon = { Icon(Icons.Default.Schedule, null) })
                                }
                            }
                            Text("包名：${task.packageName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
                item {
                    Card {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("使用说明", fontWeight = FontWeight.Bold)
                            Text("1. 如应用未安装，请从官方应用商店手动安装。 2. 点击“打开应用”。 3. 按活动要求真实浏览。 4. 计时结束后返回金币中心，确认完成状态。 5. 点击“我已在金币中心核验完成”记录一轮。", style = MaterialTheme.typography.bodySmall)
                            Text("本助手不自动安装应用、不模拟点击或虚构浏览，不会自动重复提交领奖请求。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                Text("任务执行记录", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                if (history.isEmpty()) Text("暂无记录")
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(history) { h ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(h.name, fontWeight = FontWeight.Bold)
                                Text(h.result, style = MaterialTheme.typography.bodySmall)
                                Text(h.at, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun loadHistory(prefs: android.content.SharedPreferences): List<HistoryItem> = try {
    val a = JSONArray(prefs.getString("history", "[]"))
    (0 until a.length()).map { i ->
        val o = a.getJSONObject(i)
        HistoryItem(o.getString("name"), o.getString("result"), o.getString("at"))
    }.reversed()
} catch (_: Exception) { emptyList() }

fun now(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
