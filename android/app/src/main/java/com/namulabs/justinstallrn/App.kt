package com.namulabs.justinstallrn

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.namulabs.justinstallrn.core.Opts
import com.namulabs.theme.Look
import com.namulabs.theme.NowThemes
import java.util.Locale

class App : Application() {
    override fun onCreate() {
        super.onCreate(); ctx = this
        Log.init(this); Prefs.init(this); if (Ways.mainUser) Once.init(this)
        NowThemes.init(this, Look.simple(false, 0x6B3FD4), Look.simple(true, 0xA286E4)) { isKo() }
        Vault.init(this); History.init(this); Updater.init(this); Jobs.init(this); SessionWay.tidy(); Policy.load()
        // 지난번에 풀어 둔 임시 파일 정리
        bg { cacheDir.listFiles()?.filter { it.name in setOf("work", "report") }?.forEach { it.deleteRecursively() } }
    }
    companion object { lateinit var ctx: App; private set }
}

private val main = Handler(Looper.getMainLooper())
fun ui(a: () -> Unit) { if (Looper.myLooper() == Looper.getMainLooper()) a() else main.post(a) }
fun bg(a: () -> Unit) { kotlin.concurrent.thread { try { a() } catch (e: Throwable) { Log.e("bg", e) } } }

/** 한국어 · English: 설정의 언어 (자동 = 폰 언어를 따름) */
fun t(ko: String, en: String) = if (isKo()) ko else en
fun Pair<String, String>.t() = t(first, second)
fun com.namulabs.justinstallrn.core.Say.t() = t(ko, en)
fun isKo() = when (Prefs.lang) { "ko" -> true; "en" -> false; else -> Locale.getDefault().language == "ko" }
fun Throwable.say(): String = when (this) {
    is com.namulabs.justinstallrn.core.Say -> t(ko, en)
    is com.namulabs.adb.AdbException -> adbText(this)
    is java.net.UnknownHostException, is java.net.ConnectException -> t("인터넷에 연결되지 않아 받지 못했습니다", "Couldn't download: no internet connection")
    is java.net.SocketTimeoutException -> t("상대 서버가 응답하지 않습니다", "The server isn't answering")
    else -> if (message?.contains("ENOSPC") == true) t("저장 공간이 모자랍니다", "Not enough storage") else t("뜻밖의 문제가 생겼습니다: ", "Something unexpected happened: ") + (message ?: javaClass.simpleName).take(160)
}

const val SITE = "https://kgy9948.github.io/JustInstallrn/"
const val GITHUB = "https://github.com/kgy9948/JustInstallrn"
const val MAIL = "kgy9948@naver.com"
const val X_URL = "https://x.com/daenamu_Labs"
const val DONATE = "https://kgy9948.github.io/#support"

object Prefs {
    private lateinit var p: SharedPreferences
    var lang by mutableStateOf("auto"); private set
    /** auto · normal · adb · shizuku · root */
    var way by mutableStateOf("auto"); private set
    var setupDone = false; private set
    /** 앱마다 남겨 둘 버전 수 (고정한 것은 따로) */
    var keep by mutableStateOf(3); private set
    var opts by mutableStateOf(Opts()); private set
    var allApps by mutableStateOf(false); private set
    /** 설치할 때만 디버깅 켜기 · 물어봤는지 · 앱을 열 때마다 켜기(실험실). 앞뒤 둘은 함께 켜지 않음 */
    var once by mutableStateOf(false); private set
    var onceAsked = false; private set
    var keepOn by mutableStateOf(false); private set
    /** 막히면 검사받지 않는 길로 알아서 */
    var alwaysUnchecked by mutableStateOf(false); private set
    /** 첫 화면의 개발자 확인 띠를 닫았는지 */
    var noticeClosed by mutableStateOf(false); private set

    fun init(c: Context) {
        p = c.getSharedPreferences("justinstallrn", Context.MODE_PRIVATE)
        lang = p.getString("lang", "auto")!!; way = p.getString("way", "auto")!!; setupDone = p.getBoolean("setup.done", false); keep = p.getInt("keep", 3); allApps = p.getBoolean("allApps", false)
        // 0.9.0 에서는 권한이 있으면 곧 실험실 스위치를 켠 것이었음
        once = p.getBoolean("once", false); onceAsked = p.getBoolean("once.asked", false); keepOn = p.getBoolean("keepOn", !once && c.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED)
        opts = Opts(verify = p.getBoolean("o.verify", true), compile = p.getBoolean("o.compile", false), open = p.getBoolean("o.open", false), keepOld = p.getBoolean("o.keepOld", true))
        alwaysUnchecked = p.getBoolean("unchecked", false); noticeClosed = p.getBoolean("noticeClosed", false)
    }
    fun saveLang(v: String) { lang = v; p.edit().putString("lang", v).apply() }
    fun saveWay(v: String) { way = v; p.edit().putString("way", v).apply() }
    fun saveKeep(v: Int) { keep = v; p.edit().putInt("keep", v).apply() }
    fun saveAll(v: Boolean) { allApps = v; p.edit().putBoolean("allApps", v).apply() }
    /** 늘 쓸 기본값. 위험한 것(옛 버전 · 모든 권한 …)은 매번 직접 켜야 해서 저장하지 않음 */
    fun saveOpts(o: Opts) { opts = Opts(verify = o.verify, compile = o.compile, open = o.open, keepOld = o.keepOld); p.edit().putBoolean("o.verify", o.verify).putBoolean("o.compile", o.compile).putBoolean("o.open", o.open).putBoolean("o.keepOld", o.keepOld).apply() }
    /** 바로 뒤에 앱이 꺼질 수 있어(권한 돌려주기) 끝까지 적고 돌아옴 */
    fun saveOnce(v: Boolean) { ui { once = v }; p.edit().putBoolean("once", v).commit(); if (v) saveKeepOn(false); askedOnce() }
    fun saveKeepOn(v: Boolean) { ui { keepOn = v }; Adb.me.autoEnable = v; p.edit().putBoolean("keepOn", v).commit() }
    fun askedOnce() { onceAsked = true; p.edit().putBoolean("once.asked", true).apply() }
    fun doneSetup() { setupDone = true; p.edit().putBoolean("setup.done", true).apply() }
    fun saveAlwaysUnchecked(v: Boolean) { alwaysUnchecked = v; p.edit().putBoolean("unchecked", v).apply() }
    fun closeNotice() { noticeClosed = true; p.edit().putBoolean("noticeClosed", true).apply() }
}

fun sizeText(n: Long): String = when { n < 1024 -> "$n B"; n < 1 shl 20 -> "%.0f KB".format(n / 1024.0); n < 1 shl 30 -> "%.1f MB".format(n / 1048576.0); else -> "%.2f GB".format(n / 1073741824.0) }
fun dateText(t: Long): String = java.text.SimpleDateFormat(if (isKo()) "M월 d일 HH:mm" else "MMM d, HH:mm", if (isKo()) Locale.KOREAN else Locale.ENGLISH).format(java.util.Date(t))
