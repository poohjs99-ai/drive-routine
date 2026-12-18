package com.driveroutine.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class I18nTest {
    @Test fun patterns() {
        L.force(L.EN)
        assertEquals("3 on · 5 total", L.t("켜진 루틴 3개 · 전체 5개"))
        assertEquals("Car connected · 07:00~09:00 · Mon Wed Fri", L.t("Car 연결 · 07:00~09:00 · 월수금"))
        assertEquals("Every 2 h", L.t("2시간마다"))
        L.force(L.KO)
        assertEquals("켜진 루틴 3개", L.t("켜진 루틴 3개"))
    }

    /** Lists source texts that still have Korean in English mode (file given by -Di18n.frags). */
    @Test fun leftovers() {
        val f = System.getProperty("i18n.frags")?.let(::File) ?: return
        L.force(L.EN)
        val left = f.readLines().map { it.replace("\\n", "\n") }.filter { Regex("[가-힣]").containsMatchIn(L.t(it)) }
        L.force(L.EN)
        val samples = listOf(
            "[12/18 07:37] 「출근길 유튜브」 실행: 유튜브 재생: [침착맨] 오늘의 영상 (잠금 상태로 뒤에서 열림 · 재생 확인)",
            "[12/18 07:37] 「출근」 건너뜀: 시간대(07:00~09:00) 밖",
            "「출근」 건너뜀: 오늘(토)은 설정한 요일이 아님",
            "「밤」 되돌림: 미디어 볼륨 40% · 소리 모드 진동(으)로 되돌림",
            "차 연결 · 07:00~09:00 · 평일 · 끝나면 되돌림", "회사 도착 · 월화수", "배터리 20% 이하", "30분마다", "일출 10분 전",
            "'유선 이어폰 뺌' 때", "모든 앱 알림 ('택배' 포함)", "'회의' 일정 시작", "매일 07:30", "걷기 시작",
            "🎬 유튜브 · 침착맨", "🎵 최근 듣던 곡", "🔊 볼륨 50%", "유튜브 뮤직: 최근 듣던 곡", "YouTube Music: '아이유'",
            "⚠ 권한 3개가 필요해요", "루틴 3개", "반경 200m 안에 들어오면 감지 · 오차 약 25m", "실행 3 · 건너뜀 1 · 실패 0 · 마지막 12/18 07:37",
            "자주 건너뛴 이유: 오늘 이미 실행함 (4번)", "소리 모드·미디어 볼륨·음악·유튜브 재생 동작이 있으면, '충전 해제' 때 원래대로 되돌릴 수 있어요.",
            "활동이 끝나면 음악·영상은 멈추고, 소리 모드와 미디어 볼륨은 루틴 실행 전으로 되돌려요. 앱 실행·링크 같은 동작은 되돌리지 않아요.",
            "멜론에서 마지막으로 듣던 곡을 이어서 틀어요.", "「운동」에 루틴이 없어요", "음악 재생 실패: 앱이 설치돼 있지 않아요",
        )
        val out = listOf(L.EN, L.ZH, L.JA).flatMap { l -> L.force(l); listOf("== $l") + samples.map { L.t(it) } }
        File(f.parentFile, "samples.txt").writeText(out.joinToString("\n"))
        L.force(L.EN)
        File(f.parentFile, "left.txt").writeText(left.joinToString("\n") { it.replace("\n", "\\n") + "  =>  " + L.t(it).replace("\n", "\\n") })
    }
}
