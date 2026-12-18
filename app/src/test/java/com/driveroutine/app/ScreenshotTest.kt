package com.driveroutine.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders each screen with sample routines as PNGs in build/screens for a visual check. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    private fun seed() {
        val ctx = RuntimeEnvironment.getApplication()
        L.set(ctx, L.KO)
        Store.categories(ctx)
        Store.save(ctx, Routine(0, "출근길 유튜브", categoryId = 1, trigger = TriggerType.BT_CONNECT,
            devices = mutableListOf(Device("AA:BB", "내 차")), timeLimit = true, days = mutableSetOf(1, 2, 3, 4, 5),
            oncePerDay = true,
            actions = mutableListOf(Action(ActionType.YOUTUBE_TODAY, channels = mutableListOf(Channel("UCx", "슈카월드"))),
                Action(ActionType.MEDIA_VOLUME, volume = 60))))
        Store.save(ctx, Routine(0, "회사 도착하면 진동", categoryId = 2, trigger = TriggerType.WIFI_CONNECT,
            ssids = mutableListOf("Office-5G"), actions = mutableListOf(Action(ActionType.SOUND_MODE, ringerMode = 1))))
        Store.save(ctx, Routine(0, "퇴근하면 소리 켜기", categoryId = 2, trigger = TriggerType.WIFI_DISCONNECT,
            ssids = mutableListOf("Office-5G"), enabled = false,
            actions = mutableListOf(Action(ActionType.SOUND_MODE, ringerMode = 2))))
        Store.save(ctx, Routine(0, "충전하면 수면 모드", categoryId = 4, trigger = TriggerType.POWER_CONNECT,
            timeLimit = true, startMinute = 22 * 60, endMinute = 2 * 60,
            actions = mutableListOf(Action(ActionType.SOUND_MODE, ringerMode = 0), Action(ActionType.MEDIA_VOLUME, volume = 20),
                Action(ActionType.NOTIFY, text = "내일 일정 확인하기"), Action(ActionType.LAUNCH_APP, appLabel = "캘린더", pkg = "x"))))
        // A month of history: mostly runs, some skips, a few failures.
        val list = Store.routines(ctx)
        val names = listOf(0, 1, 3).associate { list[it].id to list[it].name }
        val midnight = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        for (day in 0 until 30) for ((id, name) in names) {
            val k = (day * 7 + id * 3) % 11
            val hour = when (name) { "출근길 유튜브" -> 7; "회사 도착하면 진동" -> 9; else -> 23 }
            if (day == 0 && hour > 12) continue
            val status = when { k == 0 -> RunStatus.FAIL; k < 3 -> RunStatus.SKIP; else -> RunStatus.RUN }
            History.add(ctx, Record(midnight - day * 86_400_000L + hour * 3_600_000L + (k * 4) * 60_000L, id, name, status,
                when (status) { RunStatus.SKIP -> "시간대가 아님"; RunStatus.FAIL -> "오늘 올라온 영상 없음"; else -> "실행됨" }))
        }
        Store.log(ctx, "「출근길 유튜브」 실행: 유튜브 재생: [슈카월드] 오늘의 경제 뉴스")
        Store.log(ctx, "「회사 도착하면 진동」 실행: 소리 모드 → 진동")
    }

    /** Draws the top bar and the whole scrolled page below it, or just the screen when [drawer] is open. */
    private fun shoot(activity: Activity, name: String, drawer: Boolean = false, screen: Boolean = drawer) {
        val frame = activity.window.decorView.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ViewGroup
        L.walk(frame)
        val w = activity.resources.displayMetrics.widthPixels
        val bmp: Bitmap
        if (screen) {
            ((frame.getChildAt(0) as ViewGroup).getChildAt(1) as ScrollView).isVerticalScrollBarEnabled = false
            val h = activity.resources.displayMetrics.heightPixels
            if (drawer) {
                frame.getChildAt(1).apply { visibility = View.VISIBLE; alpha = 1f }
                frame.getChildAt(2).apply { visibility = View.VISIBLE; translationX = 0f }
            }
            frame.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            frame.layout(0, 0, w, h)
            bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            frame.draw(Canvas(bmp))
        } else {
            val column = frame.getChildAt(0) as ViewGroup
            val bar = column.getChildAt(0)
            val content = (column.getChildAt(1) as ScrollView).getChildAt(0)
            val exact = View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY)
            val free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            bar.measure(exact, free); bar.layout(0, 0, w, bar.measuredHeight)
            content.measure(exact, free); content.layout(0, 0, w, content.measuredHeight)
            val h = bar.measuredHeight + content.measuredHeight
            bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            frame.background?.apply { setBounds(0, 0, w, h); draw(c) }
            bar.draw(c)
            c.translate(0f, bar.measuredHeight.toFloat())
            content.draw(c)
        }
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** The main screens in English, with Korean routine names left as typed. */
    @Test fun english() {
        seed()
        val ctx = RuntimeEnvironment.getApplication()
        L.set(ctx, L.EN)
        L.refreshUserText(ctx)
        shoot(Robolectric.buildActivity(MainActivity::class.java).setup().get(), "en-1-main")
        shoot(Robolectric.buildActivity(MainActivity::class.java).setup().get(), "en-2-menu", drawer = true)
        val id = Store.routines(ctx)[0].id
        shoot(Robolectric.buildActivity(EditActivity::class.java, Intent(ctx, EditActivity::class.java).putExtra("id", id)).setup().get(), "en-3-edit")
        shoot(Robolectric.buildActivity(SettingsActivity::class.java).setup().get(), "en-4-settings")
        shoot(Robolectric.buildActivity(StatsActivity::class.java).setup().get(), "en-5-stats")
        shoot(Robolectric.buildActivity(CalendarActivity::class.java).setup().get(), "en-6-calendar")
        shoot(Robolectric.buildActivity(LogActivity::class.java).setup().get(), "en-7-log")
        shoot(Robolectric.buildActivity(CategoryActivity::class.java).setup().get(), "en-8-categories")
        for (l in listOf(L.ZH, L.JA)) {
            L.set(ctx, l)
            L.refreshUserText(ctx)
            shoot(Robolectric.buildActivity(MainActivity::class.java).setup().get(), "$l-1-main")
            shoot(Robolectric.buildActivity(EditActivity::class.java, Intent(ctx, EditActivity::class.java).putExtra("id", id)).setup().get(), "$l-3-edit")
            shoot(Robolectric.buildActivity(SettingsActivity::class.java).setup().get(), "$l-4-settings")
            shoot(Robolectric.buildActivity(CalendarActivity::class.java).setup().get(), "$l-6-calendar")
        }
        L.set(ctx, L.KO)
    }

    /** The car routine with the new actions and conditions, and the parking card. */
    @Test fun newFeatures() {
        seed()
        val ctx = RuntimeEnvironment.getApplication()
        Parking.save(ctx, 37.5665, 126.978, "서울 중구 세종대로 110")
        Store.save(ctx, Routine(0, "차에서 내리면", categoryId = 1, trigger = TriggerType.BT_DISCONNECT,
            devices = mutableListOf(Device("AA:BB", "내 차")), skipHolidays = true, needHeadset = true, atPlace = true,
            atName = "회사", atLat = 37.5, atLng = 127.0, confirm = true,
            actions = mutableListOf(Action(ActionType.PARK), Action(ActionType.WAIT, seconds = 30),
                Action(ActionType.SPEAK, text = "수고했어요"), Action(ActionType.SLEEP_TIMER, seconds = 1800),
                Action(ActionType.NAVIGATE, text = "서울역", lat = 37.55, lng = 126.97, lockMode = "UNLOCK"))))
        shoot(Robolectric.buildActivity(MainActivity::class.java).setup().get(), "12-main-parking")
        val id = Store.routines(ctx).last().id
        shoot(Robolectric.buildActivity(EditActivity::class.java, Intent(ctx, EditActivity::class.java).putExtra("id", id)).setup().get(), "13-edit-new")
        assertTrue(Holidays.isHoliday(java.time.LocalDate.of(2026, 9, 25)))
        L.set(ctx, L.EN)
        shoot(Robolectric.buildActivity(EditActivity::class.java, Intent(ctx, EditActivity::class.java).putExtra("id", id)).setup().get(), "en-13-edit-new")
        L.set(ctx, L.KO)
    }

    private fun shootDialog(name: String) {
        val d = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        val v = d.window!!.decorView
        L.walk(v)
        val res = RuntimeEnvironment.getApplication().resources.displayMetrics
        val w = res.widthPixels; val h = res.heightPixels
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF777777.toInt())
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST))
        v.layout(0, 0, w, v.measuredHeight)
        c.translate(0f, (h - v.measuredHeight).toFloat())
        v.draw(c)
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        d.dismiss()
    }

    /** Recommended routines, suggestions and the grouped pickers. */
    @Test fun gallery() {
        seed()
        val ctx = RuntimeEnvironment.getApplication()
        val raw = ctx.resources.openRawResource(R.raw.templates).bufferedReader().use { it.readText() }
        assertTrue("templates/routines.json and res/raw/templates.json must match",
            File("../templates/routines.json").readText().trim() == raw.trim())
        for (l in listOf(L.KO, L.EN, L.ZH, L.JA)) {
            L.set(ctx, l)
            val groups = Templates.load(ctx)
            val all = org.json.JSONObject(raw).getJSONArray("groups")
            val count = (0 until all.length()).sumOf { all.getJSONObject(it).getJSONArray("items").length() }
            assertTrue("every template parses in $l", groups.sumOf { it.items.size } == count)
            groups.flatMap { it.items }.forEach { t ->
                val r = Templates.routine(ctx, t.routine, t.title)
                assertTrue(r.id == -1 && r.name.isNotBlank() && r.actions.isNotEmpty())
            }
        }
        L.set(ctx, L.KO)
        // A car seen on several days gives a suggestion on the home screen.
        val now = System.currentTimeMillis()
        val sp = ctx.getSharedPreferences("events", 0)
        val arr = org.json.JSONArray()
        for (d in 0..4) arr.put(org.json.JSONObject().put("t", now - d * 86_400_000L).put("k", "wifi").put("a", "OFFICE-5G").put("n", "OFFICE-5G"))
        for (d in 0..3) arr.put(org.json.JSONObject().put("t", now - d * 86_400_000L).put("k", "headset").put("a", "").put("n", ""))
        sp.edit().putString("list", arr.toString()).commit()
        assertTrue(Suggest.compute(ctx).isNotEmpty())
        val main = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        Thread.sleep(500)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        shoot(main, "14-main-suggest")
        val g = Robolectric.buildActivity(GalleryActivity::class.java).setup().get()
        Thread.sleep(500)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        shoot(g, "15-gallery")
        val e = Robolectric.buildActivity(EditActivity::class.java).setup().get()
        e.pickTrigger(); shootDialog("16-picker-groups")
        val id = Store.routines(ctx)[0].id
        val e2 = Robolectric.buildActivity(EditActivity::class.java, Intent(ctx, EditActivity::class.java).putExtra("id", id)).setup().get()
        e2.pickTrigger(); shootDialog("17-picker-items")
        L.set(ctx, L.EN)
        shoot(Robolectric.buildActivity(GalleryActivity::class.java).setup().get(), "en-15-gallery")
        Robolectric.buildActivity(EditActivity::class.java).setup().get().pickTrigger(); shootDialog("en-16-picker-groups")
        L.set(ctx, L.KO)
    }

    @Test fun main() {
        seed()
        shoot(Robolectric.buildActivity(MainActivity::class.java).setup().get(), "1-main")
    }

    @Test @Config(qualifiers = "+night") fun mainNight() {
        seed()
        shoot(Robolectric.buildActivity(MainActivity::class.java).setup().get(), "4-main-dark")
    }

    @Test fun categories() {
        seed()
        shoot(Robolectric.buildActivity(CategoryActivity::class.java).setup().get(), "3-categories")
    }

    @Test fun edit() {
        seed()
        val i = Intent(RuntimeEnvironment.getApplication(), EditActivity::class.java).putExtra("id", 2)
        shoot(Robolectric.buildActivity(EditActivity::class.java, i).setup().get(), "2-edit")
    }

    @Test fun menu() {
        seed()
        shoot(Robolectric.buildActivity(MainActivity::class.java).setup().get(), "5-menu", drawer = true)
    }

    @Test fun calendar() {
        seed()
        shoot(Robolectric.buildActivity(CalendarActivity::class.java).setup().get(), "6-calendar")
    }

    @Test fun stats() {
        seed()
        shoot(Robolectric.buildActivity(StatsActivity::class.java).setup().get(), "7-stats")
    }

    @Test @Config(qualifiers = "+night") fun statsNight() {
        seed()
        shoot(Robolectric.buildActivity(StatsActivity::class.java).setup().get(), "8-stats-dark")
    }

    @Test fun settings() {
        seed()
        shoot(Robolectric.buildActivity(SettingsActivity::class.java).setup().get(), "9-settings")
    }

    @Test fun editPlace() {
        seed()
        val ctx = RuntimeEnvironment.getApplication()
        Store.save(ctx, Routine(0, "헬스장 도착하면 음악", categoryId = 3, trigger = TriggerType.PLACE_ENTER,
            placeName = "헬스장", placeAddress = "충청남도 천안시 동남구 신부동 123", lat = 37.5665, lng = 126.978, radius = 200, restoreOnEnd = true,
            actions = mutableListOf(Action(ActionType.MEDIA_VOLUME, volume = 80))))
        val id = Store.routines(ctx).maxOf { it.id }
        val i = Intent(ctx, EditActivity::class.java).putExtra("id", id)
        shoot(Robolectric.buildActivity(EditActivity::class.java, i).setup().get(), "10-edit-place")
    }

    @Test @Config(qualifiers = "+night") fun editPlaceNight() {
        seed()
        val ctx = RuntimeEnvironment.getApplication()
        Store.save(ctx, Routine(0, "회사 도착", categoryId = 2, trigger = TriggerType.PLACE_ENTER,
            placeName = "회사", placeAddress = "충청남도 천안시 서북구 불당동 456", lat = 36.9, lng = 127.1, radius = 500,
            actions = mutableListOf(Action(ActionType.SOUND_MODE, ringerMode = 1))))
        val id = Store.routines(ctx).maxOf { it.id }
        shoot(Robolectric.buildActivity(EditActivity::class.java, Intent(ctx, EditActivity::class.java).putExtra("id", id)).setup().get(),
            "12-edit-place-dark")
    }

    @Test fun editMusic() {
        seed()
        val ctx = RuntimeEnvironment.getApplication()
        Store.save(ctx, Routine(0, "차 타면 음악", categoryId = 1, trigger = TriggerType.BT_CONNECT,
            devices = mutableListOf(Device("AA:BB", "내 차")), restoreOnEnd = true,
            actions = mutableListOf(Action(ActionType.MEDIA_VOLUME, volume = 60),
                Action(ActionType.MUSIC, musicMode = "PLAYLIST", url = "LM", text = "좋아요 표시한 음악"))))
        val id = Store.routines(ctx).maxOf { it.id }
        val i = Intent(ctx, EditActivity::class.java).putExtra("id", id)
        shoot(Robolectric.buildActivity(EditActivity::class.java, i).setup().get(), "11-edit-music")
    }

    @Test fun playlistLinks() {
        fun u(s: String) = Music.playlistUri(s).toString()
        org.junit.Assert.assertEquals("https://music.youtube.com/watch?list=PLabc_1-x",
            u("https://music.youtube.com/playlist?list=PLabc_1-x&si=XyZ"))
        org.junit.Assert.assertEquals("https://music.youtube.com/watch?list=LM", u("LM"))
        org.junit.Assert.assertEquals("https://music.youtube.com/watch?list=OLAK5uy_q",
            u("https://music.youtube.com/watch?v=abc&list=OLAK5uy_q"))
        org.junit.Assert.assertEquals("spotify:playlist:37i9dQZF1DX",
            Music.playlistUri("https://open.spotify.com/playlist/37i9dQZF1DX?si=ab12", "com.spotify.music").toString())
        org.junit.Assert.assertEquals("https://www.melon.com/mymusic/playlist/1",
            Music.playlistUri("https://www.melon.com/mymusic/playlist/1", "com.iloen.melon").toString())
    }

    @Test fun mapLinks() {
        fun c(s: String) = Geo.coordsIn(s)
        org.junit.Assert.assertEquals(37.5665 to 126.978,
            c("https://www.google.com/maps/place/%EC%8B%9C%EC%B2%AD/@37.5665,126.978,17z/data=!3m1"))
        org.junit.Assert.assertEquals(36.81 to 127.11,
            c("https://www.google.com/maps/place/x/data=!4m6!3m5!1s0x0:0x0!8m2!3d36.81!4d127.11"))
        org.junit.Assert.assertEquals(36.90698 to 127.17127, c("36.90698, 127.17127"))
        org.junit.Assert.assertEquals(37.1 to 127.2, c("https://maps.google.com/?q=37.1,127.2"))
        org.junit.Assert.assertEquals(37.1 to 127.2, c("https://maps.google.com/?q=37.1%2C127.2"))
        org.junit.Assert.assertNull(c("https://maps.app.goo.gl/AbCdEf123"))
    }

    /** Seoul, 2026-12-17: sunrise about 07:43, sunset about 17:15 (KASI almanac). */
    @Test fun sunTimes() {
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Seoul"))
        val d = java.time.LocalDate.of(2026, 12, 17)
        val rise = Sun.time(d, 37.5665, 126.978, true)!!
        val set = Sun.time(d, 37.5665, 126.978, false)!!
        val riseMin = rise.hour * 60 + rise.minute
        val setMin = set.hour * 60 + set.minute
        org.junit.Assert.assertTrue("sunrise $rise", kotlin.math.abs(riseMin - (7 * 60 + 43)) <= 3)
        org.junit.Assert.assertTrue("sunset $set", kotlin.math.abs(setMin - (17 * 60 + 15)) <= 3)
    }

    /** Play Store phone screenshots: 1080 x 2160, the screen as a person sees it. */
    @Test @Config(qualifiers = "w360dp-h720dp-xxhdpi") fun storeShots() {
        seed()
        val ctx = RuntimeEnvironment.getApplication()
        fun <T : Activity> shot(c: Class<T>, name: String, i: Intent? = null, drawer: Boolean = false) =
            shoot((if (i == null) Robolectric.buildActivity(c) else Robolectric.buildActivity(c, i)).setup().get(),
                "store/$name", drawer = drawer, screen = true)
        File("build/screens/store").mkdirs()
        shot(MainActivity::class.java, "1-routines")
        shot(EditActivity::class.java, "2-edit", Intent(ctx, EditActivity::class.java).putExtra("id", Store.routines(ctx)[0].id))
        shot(CalendarActivity::class.java, "3-calendar")
        shot(StatsActivity::class.java, "4-stats")
        shot(MainActivity::class.java, "5-menu", drawer = true)
    }
}
