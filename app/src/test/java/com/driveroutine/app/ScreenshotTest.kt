package com.driveroutine.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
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
        Store.log(ctx, "「출근길 유튜브」 실행: 유튜브 재생: [슈카월드] 오늘의 경제 뉴스")
        Store.log(ctx, "「회사 도착하면 진동」 실행: 소리 모드 → 진동")
    }

    private fun shoot(activity: Activity, name: String) {
        val scroll = activity.window.decorView.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ScrollView
        val content = scroll.getChildAt(0)
        val w = activity.resources.displayMetrics.widthPixels
        content.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        content.layout(0, 0, w, content.measuredHeight)
        val bmp = Bitmap.createBitmap(w, content.measuredHeight, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        scroll.background?.apply { setBounds(0, 0, w, content.measuredHeight); draw(c) }
        content.draw(c)
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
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
}
