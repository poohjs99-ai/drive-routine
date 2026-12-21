package com.driveroutine.app

/** Korean → English for [L]. One "korean|english|chinese|japanese" row per line; spaces at the ends matter. */
object Dict {
    private const val TEXT = """
나만의 루틴|My Routine|我的例程|マイルーティン
나만의루틴-백업-|MyRoutine-backup-|我的例程-备份-|マイルーティン-バックアップ-
루틴|Routines|例程|ルーティン
캘린더|Calendar|日历|カレンダー
통계|Stats|统计|統計
카테고리 편집|Edit categories|编辑分类|カテゴリ編集
실행 기록|Run log|运行记录|実行ログ
설정·권한|Settings|设置|設定
버전 |Version |版本 |バージョン 
지금 버전 |Current version |当前版本 |現在のバージョン 
오늘 올라온 영상 없음|No video posted today|今天没有新视频|今日の新しい動画なし
링크 열기|Open link|打开链接|リンクを開く
링크 열기 (|Open link (|打开链接（|リンクを開く（
소리 모드 → |Sound mode → |声音模式 → |サウンドモード → 
소리 모드 실패: '방해 금지 권한'을 허용해 주세요|Sound mode failed: allow 'Do Not Disturb access'|声音模式失败：请允许"勿扰权限"|サウンドモード失敗：「おやすみモードへのアクセス」を許可してください
루틴이 실행됐어요|Routine ran|例程已运行|ルーティンを実行しました
알림: |Notification: |通知：|通知：
눌러서 음악 재생|Tap to play music|点按播放音乐|タップして音楽を再生
플레이리스트 링크가 없어요|No playlist link|没有播放列表链接|プレイリストのリンクがありません
검색어가 없어요|No search words|没有搜索词|検索ワードがありません
음악 멈춤|Music paused|音乐已暂停|音楽を停止
소리 모드는 권한이 없어 못 되돌림|Couldn't restore sound mode (no permission)|没有权限，无法恢复声音模式|権限がないためサウンドモードを戻せません
(으)로 되돌림| restored| 已恢复| に戻しました
유튜브 뮤직|YouTube Music|YouTube Music|YouTube Music
유튜브 뮤직 재생: |YouTube Music playing: |YouTube Music 播放：|YouTube Music で再生：
유튜브 재생: |YouTube playing: |YouTube 播放：|YouTube で再生：
앱을 찾을 수 없음: |App not found: |找不到应用：|アプリが見つかりません：
 실행 (| opened (| 已打开（| を起動（
화면에 열림|opened on screen|已在屏幕上打开|画面に表示
알림으로 보냄 · '다른 앱 위에 표시'를 허용하면 바로 열려요|sent as notification · allow 'Display over other apps' to open it directly|已作为通知发送 · 允许"显示在其他应用上层"即可直接打开|通知で送信 · 「他のアプリの上に表示」を許可するとすぐ開きます
잠금 상태로 뒤에서 열림|opened behind the lock screen|在锁屏后台打开|ロックしたまま裏で起動
 · 재생 확인| · playback confirmed| · 已确认播放| · 再生を確認
 · 재생이 시작되지 않음| · playback didn't start| · 未开始播放| · 再生が始まりませんでした
 · 재생 신호 보냄| · play signal sent| · 已发送播放信号| · 再生信号を送信
잠금 화면이라 잠금 해제를 요청함|asked to unlock (phone was locked)|手机已锁定，已请求解锁|ロック中のため解除を要求
루틴이 언제 실행되고 건너뛰었는지 날짜별로 보여줘요.|See by date when routines ran or were skipped.|按日期显示例程何时运行或被跳过。|ルーティンがいつ実行・スキップされたかを日付ごとに表示します。
전체|All|全部|すべて
이 날은 실행된 루틴이 없어요.|No routines ran on this day.|这天没有运行的例程。|この日に実行されたルーティンはありません。
루틴을 묶어서 한눈에 보이게 정리해요. 눌러서 이름·아이콘·색을 바꾸고, 화살표로 순서를 바꿔요.|Group routines to keep them tidy. Tap to change name, icon and color; use the arrows to reorder.|将例程分组整理。点按可更改名称、图标和颜色，用箭头调整顺序。|ルーティンをまとめて整理します。タップで名前・アイコン・色を変更、矢印で並べ替え。
카테고리가 없어요. 아래에서 추가해 주세요.|No categories yet. Add one below.|还没有分类。请在下方添加。|カテゴリがありません。下から追加してください。
+  새 카테고리|+  New category|+  新分类|+  新しいカテゴリ
카테고리 이름 (예: 운동)|Category name (e.g. Workout)|分类名称（例：运动）|カテゴリ名（例：運動）
아이콘|Icon|图标|アイコン
색|Color|颜色|色
새 카테고리|New category|新分类|新しいカテゴリ
카테고리 수정|Edit category|编辑分类|カテゴリを編集
저장|Save|保存|保存
취소|Cancel|取消|キャンセル
삭제|Delete|删除|削除
이름을 입력해 주세요|Please enter a name|请输入名称|名前を入力してください
」 카테고리를 삭제할까요?\n안에 있던 루틴은 지워지지 않고 '미분류'로 옮겨져요.|」 category?\nIts routines won't be deleted; they move to 'Uncategorized'.|」分类吗？\n其中的例程不会被删除，会移到"未分类"。|」カテゴリを削除しますか？\n中のルーティンは削除されず「未分類」に移動します。
새 루틴|New routine|新例程|新しいルーティン
루틴 수정|Edit routine|编辑例程|ルーティンを編集
이름|Name|名称|名前
예: 출근길 유튜브|e.g. YouTube on the way to work|例：上班路上看 YouTube|例：通勤中に YouTube
▶  지금 테스트 실행|▶  Test now|▶  立即测试|▶  今すぐテスト
테스트는 트리거·조건과 상관없이 동작만 바로 실행해요.|A test runs only the actions right away, ignoring the trigger and conditions.|测试会忽略触发器和条件，直接运行动作。|テストはトリガー・条件に関係なく動作だけをすぐ実行します。
이 루틴 삭제|Delete this routine|删除此例程|このルーティンを削除
카테고리|Category|分类|カテゴリ
1. 언제 (트리거)|1. When (trigger)|1. 何时（触发器）|1. いつ（トリガー）
2. 조건 (선택)|2. Conditions (optional)|2. 条件（可选）|2. 条件（任意）
3. 동작|3. Actions|3. 动作|3. アクション
기기를 골라야 동작해요. 차, 이어폰 등 선택한 기기에만 반응해요.|Pick a device. It reacts only to the devices you choose, like your car or earbuds.|请选择设备。只对所选设备（如汽车、耳机）作出反应。|デバイスを選んでください。車やイヤホンなど選んだデバイスにだけ反応します。
페어링된 기기에서 선택|Choose from paired devices|从已配对设备中选择|ペアリング済みデバイスから選択
와이파이 이름을 추가해 주세요.|Add a Wi-Fi name.|请添加 Wi-Fi 名称。|Wi-Fi 名を追加してください。
와이파이 이름|Wi-Fi name|Wi-Fi 名称|Wi-Fi 名
추가|Add|添加|追加
지금 연결된 와이파이 추가|Add the current Wi-Fi|添加当前 Wi-Fi|接続中の Wi-Fi を追加
장소 이름|Place name|地点名称|場所の名前
예: 회사, 집, 헬스장|e.g. Office, Home, Gym|例：公司、家、健身房|例：会社、家、ジム
📍  현재 위치|📍  Current location|📍  当前位置|📍  現在地
🔍  주소·링크 검색|🔍  Search address/link|🔍  搜索地址/链接|🔍  住所・リンク検索
반경|Radius|半径|半径
⚠ 앱을 닫아도 감지하려면 위치를 '항상 허용'으로  ›|⚠ To detect with the app closed, set location to 'Allow all the time'  ›|⚠ 关闭应用后仍要检测，请将位置设为"始终允许"  ›|⚠ アプリを閉じても検知するには位置情報を「常に許可」に  ›
어떤 활동|Which activity|哪种活动|どの活動
휴대폰 움직임으로 추정해서, 실제보다 1~2분 늦게 알아챌 수 있어요.|It's guessed from the phone's motion, so it may notice 1–2 minutes late.|根据手机动作推测，可能比实际晚 1~2 分钟察觉。|スマホの動きから推定するため、実際より1〜2分遅れることがあります。
매일  |Every day at  |每天  |毎日  
  에 실행|  |  运行|  に実行
시계에 맞춰 실행해요 (30분마다 = 매시 00분, 30분). 아래 '시간대'로 범위를 정할 수 있어요.|Runs on the clock (every 30 min = :00 and :30). Limit the range with 'Time window' below.|按整点运行（每 30 分钟 = 每小时 00 分和 30 分）。可在下方"时间段"中限定范围。|時計に合わせて実行します（30分ごと = 毎時00分・30分）。下の「時間帯」で範囲を決められます。
정각|On time|准时|ちょうど
서울 기준이에요. 다른 지역이면 위치를 정해 주세요.|Based on Seoul. Set your location if you're elsewhere.|以首尔为准。如在其他地区，请设置位置。|ソウル基準です。他の地域なら位置を設定してください。
지금 있는 곳 기준으로|Use where I am now|以当前位置为准|現在地を基準にする
일정 제목에 들어간 단어 (비우면 모든 일정)|Word in the event title (empty = all events)|日程标题中的词（留空 = 所有日程）|予定のタイトルに含む語（空欄 = すべての予定）
하루 종일 일정은 제외해요. 휴대폰 캘린더(삼성·구글)의 일정을 읽어요.|All-day events are skipped. Reads events from the phone calendar (Samsung/Google).|不包括全天日程。读取手机日历（三星/谷歌）中的日程。|終日の予定は除きます。スマホのカレンダー（Samsung・Google）の予定を読み取ります。
앱 선택|Choose app|选择应用|アプリを選択
모든 앱  ▾|All apps  ▾|所有应用  ▾|すべてのアプリ  ▾
알림에 들어간 단어 (비우면 모든 알림)|Word in the notification (empty = all)|通知中的词（留空 = 所有通知）|通知に含む語（空欄 = すべての通知）
홈 화면에 이 루틴 버튼을 만들어요. 누르면 조건 없이 바로 실행돼요.|Adds a button for this routine to the home screen. Tapping it runs it right away.|在主屏幕上添加此例程按钮，点按即可立即运行。|ホーム画面にこのルーティンのボタンを作ります。タップするとすぐ実行されます。
홈 화면에 버튼 추가|Add button to home screen|添加到主屏幕|ホーム画面にボタンを追加
아직 등록한 태그가 없어요. 쓰기 가능한 NFC 스티커(NTAG213 등)를 준비해 주세요.|No tag registered yet. Get a writable NFC sticker (e.g. NTAG213).|还没有注册标签。请准备可写入的 NFC 贴纸（如 NTAG213）。|登録したタグがありません。書き込み可能な NFC シール（NTAG213 など）を用意してください。
🏷️ 태그 등록됨. 휴대폰 잠금을 풀고 태그에 대면 실행돼요.|🏷️ Tag registered. Unlock the phone and touch the tag to run.|🏷️ 标签已注册。解锁手机后贴近标签即可运行。|🏷️ タグ登録済み。ロックを解除してタグにかざすと実行されます。
태그를 휴대폰 뒷면에 대 주세요…|Hold the tag to the back of the phone…|请将标签贴近手机背面…|タグをスマホの背面にかざしてください…
NFC 태그 등록|Register NFC tag|注册 NFC 标签|NFC タグを登録
휴대폰을 세게 세 번 흔들면 실행돼요. 화면이 꺼져 있으면 동작하지 않을 수 있어요.|Shake the phone hard three times to run. May not work while the screen is off.|用力摇手机三次即可运行。屏幕关闭时可能无效。|スマホを強く3回振ると実行されます。画面オフ時は動かないことがあります。
책상 위에 화면이 바닥을 향하게 1~2초 두면 '뒤집힘'으로 봐요.|Placing it face down on a desk for 1–2 seconds counts as 'face down'.|屏幕朝下放在桌上 1~2 秒即视为"翻转"。|机の上に画面を下にして1〜2秒置くと「伏せた」とみなします。
 때 실행해요.| — runs then.| 时运行。| ときに実行します。
트리거 선택|Choose trigger|选择触发器|トリガーを選択
닫기|Close|关闭|閉じる
위치 권한이 꺼져 있어요|Location permission is off|位置权限已关闭|位置情報の権限がオフです
설정 → 권한 → 위치에서 '앱 사용 중에만 허용'과 '정확한 위치'를 켜 주세요.|In Settings → Permissions → Location, turn on 'Allow only while using the app' and 'Use precise location'.|请在 设置 → 权限 → 位置 中开启"仅在使用应用时允许"和"精确位置"。|設定 → 権限 → 位置情報 で「アプリの使用中のみ許可」と「正確な位置情報」をオンにしてください。
휴대폰 위치가 꺼져 있어요|Phone location is off|手机定位已关闭|スマホの位置情報がオフです
빠른 설정에서 '위치'를 켜거나, 아래 버튼으로 위치 설정을 켜 주세요.|Turn on 'Location' in Quick settings, or use the button below.|请在快捷设置中开启"位置"，或用下方按钮开启。|クイック設定で「位置情報」をオンにするか、下のボタンでオンにしてください。
위치를 못 찾았어요. 창가나 밖에서 다시 눌러 주세요|Couldn't find your location. Try again near a window or outside|找不到位置。请在窗边或室外再试|位置が見つかりません。窓際か屋外でもう一度タップしてください
대략적인 위치라 오차가 커요. 권한에서 '정확한 위치'를 켜면 더 정확해요|Approximate location only. Turn on 'Use precise location' for better accuracy|仅大致位置，误差较大。在权限中开启"精确位置"会更准确|おおよその位置のため誤差が大きいです。権限で「正確な位置情報」をオンにするとより正確です
위치를 '항상 허용'으로 바꿔 주세요|Set location to 'Allow all the time'|请将位置改为"始终允许"|位置情報を「常に許可」にしてください
앱을 닫아 두어도 장소에 도착·출발하는 걸 알려면 필요해요.\n\n다음 화면에서 '항상 허용'을 골라 주세요.|Needed to notice arriving at or leaving a place while the app is closed.\n\nChoose 'Allow all the time' on the next screen.|关闭应用时仍要检测到达/离开地点，需要此权限。\n\n请在下一个画面选择"始终允许"。|アプリを閉じていても場所への到着・出発を知るために必要です。\n\n次の画面で「常に許可」を選んでください。
설정하기|Set up|去设置|設定する
나중에|Later|以后|後で
설정 열기|Open settings|打开设置|設定を開く
루틴 장소|Routine place|例程地点|ルーティンの場所
카카오맵|Kakao Map|Kakao 地图|カカオマップ
네이버 지도|Naver Map|Naver 地图|NAVER 地図
구글 지도|Google Maps|谷歌地图|Google マップ
어느 지도로 볼까요?|Open in which map?|用哪个地图查看？|どの地図で見ますか？
어느 곳인가요?|Which place?|是哪个地点？|どの場所ですか？
지도 ›|Map ›|地图 ›|地図 ›
위치를 찾는 중…|Finding location…|正在定位…|位置を検索中…
찾는 중…|Searching…|正在查找…|検索中…
검색|Search|搜索|検索
주소, 장소 이름, 또는 지도 앱 공유 링크|Address, place name, or map app share link|地址、地点名称或地图应用分享链接|住所、場所名、または地図アプリの共有リンク
결과가 없어요|No results|没有结果|結果がありません
유튜브 재생목록, 지도 길찾기 링크 등. 맞는 앱이 있으면 그 앱으로 열려요.|YouTube playlists, map directions links, etc. Opens in the matching app if there is one.|YouTube 播放列表、地图导航链接等。有对应应用时会用该应用打开。|YouTube の再生リスト、地図の経路リンクなど。対応アプリがあればそのアプリで開きます。
소리|Sound|响铃|サウンド
진동|Vibrate|振动|バイブ
무음|Silent|静音|サイレント
예: 우산 챙기세요|e.g. Take an umbrella|例：记得带伞|例：傘を持っていこう
지금 재생 중인 음악을 멈춰요.|Pauses the music that's playing.|暂停正在播放的音乐。|再生中の音楽を止めます。
휴대폰이 잠겨 있을 때|When the phone is locked|手机锁定时|スマホがロックされているとき
🔒 잠금 그대로 재생|🔒 Play while locked|🔒 锁屏状态下播放|🔒 ロックしたまま再生
🔓 잠금 해제 요청|🔓 Ask to unlock|🔓 请求解锁|🔓 ロック解除を要求
화면은 잠긴 채로 앱을 뒤에서 열고 재생을 눌러요. 블루투스로 소리만 들을 때 좋아요 (백그라운드 재생: 유튜브 프리미엄).|Opens the app behind the lock screen and presses play. Good for audio over Bluetooth (background play needs YouTube Premium).|保持锁屏，在后台打开应用并点按播放。适合通过蓝牙只听声音（后台播放需 YouTube Premium）。|画面はロックしたまま裏でアプリを開き再生します。Bluetooth で音だけ聴くときに便利です（バックグラウンド再生：YouTube Premium）。
화면을 켜고 잠금 해제를 요청한 뒤 앱을 열어요.|Turns the screen on, asks you to unlock, then opens the app.|点亮屏幕并请求解锁后打开应用。|画面をオンにしてロック解除を求めてからアプリを開きます。
어디서 재생|Play in|在哪里播放|再生アプリ
유튜브 (영상)|YouTube (video)|YouTube（视频）|YouTube（動画）
유튜브 뮤직 (소리만)|YouTube Music (audio)|YouTube Music（仅音频）|YouTube Music（音声のみ）
 설치하기| — install| — 安装| をインストール
에서 마지막으로 듣던 곡을 이어서 틀어요.| resumes the last song you played.| 继续播放上次听的歌曲。| で最後に聴いていた曲の続きを再生します。
플레이리스트 공유 링크 붙여넣기|Paste a playlist share link|粘贴播放列表分享链接|プレイリストの共有リンクを貼り付け
또는 플레이리스트 공유 링크 붙여넣기|Or paste a playlist share link|或粘贴播放列表分享链接|またはプレイリストの共有リンクを貼り付け
내 플레이리스트|My playlists|我的播放列表|マイプレイリスト
에서 플레이리스트 화면 → 공유(⋮ 또는 ↗) → 링크 복사 후 붙여넣으면 돼요. |: open the playlist → Share (⋮ or ↗) → Copy link, then paste it here. |：打开播放列表 → 分享（⋮ 或 ↗）→ 复制链接，然后粘贴到这里。|：プレイリスト画面 → 共有（⋮ または ↗）→ リンクをコピーして貼り付けてください。
링크만 열리고 재생이 안 되면 재생 버튼을 대신 눌러요.|If only the link opens without playing, the play button is pressed for you.|如果只打开链接而未播放，会自动帮你点按播放。|リンクが開くだけで再生されない場合は再生ボタンを代わりに押します。
예: 출근길 신나는 노래, 아이유|e.g. upbeat commute songs, IU|例：通勤欢快歌曲、IU|例：通勤用のアップテンポな曲、IU
검색 결과 중 가장 잘 맞는 곡이나 재생목록을 바로 틀어요.|Plays the best matching song or playlist right away.|直接播放最匹配的歌曲或播放列表。|検索結果で最も合う曲やプレイリストをすぐ再生します。
은(는) 플레이리스트 링크를 지원하지 않아 '최근 듣던 곡'만 쓸 수 있어요.| doesn't support playlist links, so only 'Recently played' is available.| 不支持播放列表链接，只能使用"最近播放"。| はプレイリストのリンクに対応していないため「最近聴いた曲」のみ使えます。
은(는) '검색해서 재생'을 지원하지 않아요.| doesn't support 'Search and play'.| 不支持"搜索并播放"。| は「検索して再生」に対応していません。
  (설치 안 됨)|  (not installed)|  （未安装）|  （未インストール）
기타 앱 고르기…|Choose another app…|选择其他应用…|その他のアプリを選ぶ…
음악 앱|Music app|音乐应用|音楽アプリ
채널을 찾는 중…|Looking up channel…|正在查找频道…|チャンネルを検索中…
 추가됨| added| 已添加| を追加しました
추가 실패: |Couldn't add: |添加失败：|追加に失敗：
앱 목록을 불러오는 중…|Loading apps…|正在加载应用列表…|アプリ一覧を読み込み中…
모든 앱|All apps|所有应用|すべてのアプリ
블루투스 기기를 골라 주세요|Choose a Bluetooth device|请选择蓝牙设备|Bluetooth デバイスを選んでください
와이파이 이름을 추가해 주세요|Add a Wi-Fi name|请添加 Wi-Fi 名称|Wi-Fi 名を追加してください
장소 위치를 정해 주세요|Set the place's location|请设置地点位置|場所の位置を設定してください
앱을 골라 주세요|Choose an app|请选择应用|アプリを選んでください
NFC 태그를 등록해 주세요|Register an NFC tag|请注册 NFC 标签|NFC タグを登録してください
요일을 하나 이상 골라 주세요|Choose at least one day|请至少选择一天|曜日を1つ以上選んでください
동작을 하나 이상 추가해 주세요|Add at least one action|请至少添加一个动作|アクションを1つ以上追加してください
유튜브 채널을 추가해 주세요|Add a YouTube channel|请添加 YouTube 频道|YouTube チャンネルを追加してください
실행할 앱을 골라 주세요|Choose the app to open|请选择要打开的应用|起動するアプリを選んでください
저장했어요|Saved|已保存|保存しました
동작을 먼저 추가해 주세요|Add an action first|请先添加动作|先にアクションを追加してください
실행 중…|Running…|运行中…|実行中…
」 루틴을 삭제할까요?|」?|」例程吗？|」ルーティンを削除しますか？
삭제할까요?|Delete?|删除吗？|削除しますか？
」 건너뜀: |」 skipped: |」已跳过：|」スキップ：
」 되돌림: |」 restored: |」已恢复：|」元に戻す：
오늘 이미 실행함|already ran today|今天已运行过|今日はすでに実行済み
동작이 없어요|No actions|没有动作|アクションがありません
 실패: | failed: | 失败：| 失敗：
」 실행: |」 ran: |」已运行：|」実行：
」 테스트: |」 test: |」测试：|」テスト：
」 실행|」 started|」已运行|」を実行
붙여넣은 좌표|Pasted coordinates|粘贴的坐标|貼り付けた座標
실행|Ran|运行|実行
건너뜀|Skipped|跳过|スキップ
실패|Failed|失败|失敗
되돌림|Restored|恢复|元に戻す
지우기|Clear|清除|消去
루틴이 실행되거나 건너뛴 이유가 최근 50개까지 남아요.|The last 50 runs and skip reasons are kept here.|保留最近 50 条运行或跳过的原因。|ルーティンの実行・スキップ理由を最新50件まで残します。
아직 기록이 없어요.|No records yet.|还没有记录。|まだ記録がありません。
아직 기록이 없어요|No records yet|还没有记录|まだ記録がありません
+  새 루틴 만들기|+  New routine|+  新建例程|+  新しいルーティンを作成
조건이 맞으면 휴대폰이 알아서 움직여요|Your phone acts on its own when conditions match|条件满足时，手机会自动执行|条件が合えばスマホが自動で動きます
오늘 실행|Ran today|今日运行|今日の実行
✎ 카테고리 편집|✎ Edit categories|✎ 编辑分类|✎ カテゴリ編集
첫 루틴을 만들어 보세요|Create your first routine|创建你的第一个例程|最初のルーティンを作ってみましょう
」에 루틴이 없어요|」 has no routines|」中没有例程|」にルーティンがありません
예: 차에 타면 유튜브, 회사 와이파이에 연결되면 진동, 밤 11시에 볼륨 줄이기|e.g. YouTube when you get in the car, vibrate on office Wi-Fi, lower volume at 11 pm|例：上车就放 YouTube、连上公司 Wi-Fi 就振动、晚上 11 点调低音量|例：車に乗ったら YouTube、会社の Wi-Fi でバイブ、夜11時に音量を下げる
동작 없음|No actions|没有动作|アクションなし
하나씩 눌러 허용해 주세요|Tap each one to allow|请逐个点按允许|1つずつタップして許可してください
허용해야 루틴이 제대로 동작해요|Routines need these to work properly|需要允许后例程才能正常运行|許可するとルーティンが正しく動きます
접기|Hide|收起|閉じる
허용|Allow|允许|許可
새 버전 내려받기|Download new version|下载新版本|新しいバージョンをダウンロード
다운로드가 끝나면 알림을 눌러 설치해 주세요|When the download finishes, tap the notification to install|下载完成后点按通知进行安装|ダウンロードが終わったら通知をタップしてインストールしてください
미분류|Uncategorized|未分类|未分類
운전|Driving|驾驶|運転
출근·업무|Work|工作|仕事
집|Home|家|家
수면|Sleep|睡眠|睡眠
연결|Connections|连接|接続
장소·움직임|Places & motion|地点与移动|場所・動き
시간|Time|时间|時間
휴대폰 상태|Phone state|手机状态|スマホの状態
앱·소통|Apps & calls|应用与通话|アプリ・連絡
직접 실행|Run manually|手动运行|手動で実行
블루투스 기기 연결|Bluetooth device connected|蓝牙设备已连接|Bluetooth デバイス接続
블루투스 기기 연결 해제|Bluetooth device disconnected|蓝牙设备已断开|Bluetooth デバイス切断
와이파이 연결|Wi-Fi connected|Wi-Fi 已连接|Wi-Fi 接続
와이파이 연결 해제|Wi-Fi disconnected|Wi-Fi 已断开|Wi-Fi 切断
유선 이어폰 꽂음|Wired earphones plugged in|插入有线耳机|有線イヤホン接続
유선 이어폰 뺌|Wired earphones unplugged|拔出有线耳机|有線イヤホン取り外し
장소 도착|Arrive at a place|到达地点|場所に到着
장소 떠남|Leave a place|离开地点|場所を出発
활동 시작 (운전·걷기 등)|Activity starts (driving, walking…)|活动开始（驾驶、步行等）|活動開始（運転・歩行など）
활동 끝남|Activity ends|活动结束|活動終了
휴대폰 흔들기|Shake the phone|摇动手机|スマホを振る
화면이 바닥으로 뒤집힘|Phone placed face down|屏幕朝下放置|画面を伏せる
뒤집힌 휴대폰을 다시 듦|Face-down phone picked up|拿起朝下的手机|伏せたスマホを持ち上げる
특정 시각|At a set time|指定时间|指定時刻
주기적으로 반복|Repeat on an interval|定期重复|定期的に繰り返す
일출|Sunrise|日出|日の出
일몰|Sunset|日落|日の入り
캘린더 일정 시작|Calendar event starts|日历日程开始|カレンダーの予定開始
캘린더 일정 끝남|Calendar event ends|日历日程结束|カレンダーの予定終了
충전 시작|Charging starts|开始充电|充電開始
충전 해제|Charging stops|停止充电|充電終了
배터리가 정한 %보다 낮아짐|Battery drops below %|电量低于设定值|バッテリーが設定%を下回る
배터리가 정한 %보다 높아짐|Battery rises above %|电量高于设定值|バッテリーが設定%を上回る
화면 켜짐|Screen on|屏幕亮起|画面オン
화면 꺼짐|Screen off|屏幕关闭|画面オフ
잠금 해제|Phone unlocked|手机解锁|ロック解除
비행기 모드 켜짐|Airplane mode on|飞行模式开启|機内モードオン
비행기 모드 꺼짐|Airplane mode off|飞行模式关闭|機内モードオフ
방해 금지 켜짐|Do Not Disturb on|勿扰模式开启|おやすみモードオン
방해 금지 꺼짐|Do Not Disturb off|勿扰模式关闭|おやすみモードオフ
휴대폰 켜짐(재시작)|Phone turned on (restart)|手机开机（重启）|スマホ起動（再起動）
특정 앱을 열었을 때|When an app is opened|打开指定应用时|特定のアプリを開いたとき
알림을 받았을 때|When a notification arrives|收到通知时|通知を受け取ったとき
전화가 올 때|Incoming call|来电时|電話がかかってきたとき
통화가 끝났을 때|Call ended|通话结束时|通話が終わったとき
홈 화면 버튼|Home screen button|主屏幕按钮|ホーム画面ボタン
NFC 태그|NFC tag|NFC 标签|NFC タグ
활동이 끝나면|when the activity ends|活动结束时|活動が終わったら
장소를 떠나면|when you leave the place|离开地点时|場所を離れたら
통화가 끝나면|when the call ends|通话结束时|通話が終わったら
🚗 차량 이동|🚗 In a vehicle|🚗 乘车|🚗 車で移動
🚶 걷기|🚶 Walking|🚶 步行|🚶 歩行
🏃 달리기|🏃 Running|🏃 跑步|🏃 ランニング
🚴 자전거|🚴 Cycling|🚴 骑行|🚴 自転車
🧍 가만히 있기|🧍 Still|🧍 静止|🧍 静止
차량 이동|in a vehicle|乘车|車で移動
걷기|walking|步行|歩行
달리기|running|跑步|ランニング
자전거|cycling|骑行|自転車
가만히 있기|still|静止|静止
유튜브 오늘 영상 재생|Play today's YouTube video|播放今天的 YouTube 视频|今日の YouTube 動画を再生
앱 실행|Open app|打开应用|アプリを起動
링크 열기|Open link|打开链接|リンクを開く
소리 모드 바꾸기|Change sound mode|更改声音模式|サウンドモードを変更
미디어 볼륨 맞추기|Set media volume|设置媒体音量|メディア音量を設定
알림 띄우기|Show notification|显示通知|通知を表示
음악 재생|Play music|播放音乐|音楽を再生
음악 일시정지|Pause music|暂停音乐|音楽を一時停止
최근 듣던 곡|Recently played|最近播放|最近聴いた曲
플레이리스트|Playlist|播放列表|プレイリスト
검색해서 재생|Search and play|搜索并播放|検索して再生
유튜브 (채널 없음)|YouTube (no channel)|YouTube（无频道）|YouTube（チャンネルなし）
유튜브: |YouTube: |YouTube：|YouTube：
앱 실행: |Open app: |打开应用：|アプリ起動：
(선택 안 함)|(not chosen)|（未选择）|（未選択）
링크: |Link: |链接：|リンク：
(없음)|(none)|（无）|（なし）
소리 모드: |Sound mode: |声音模式：|サウンドモード：
(내용 없음)|(empty)|（无内容）|（内容なし）
유튜브|YouTube|YouTube|YouTube
링크|Link|链接|リンク
알림|Notification|通知|通知
일시정지|Pause|暂停|一時停止
(기기 선택 안 함)|(no device chosen)|（未选择设备）|（デバイス未選択）
 연결 해제| disconnected| 断开| 切断
 연결| connected| 连接| 接続
(와이파이 선택 안 함)|(no Wi-Fi chosen)|（未选择 Wi-Fi）|（Wi-Fi 未選択）
(장소)|(place)|（地点）|（場所）
 도착| · arrive| 到达| に到着
"""
    private const val TEXT2 = """ 떠남| · leave| 离开| を出発
 시작| starts| 开始| 開始
 끝남| ends| 结束| 終了
모든 일정|All events|所有日程|すべての予定
' 일정|' events|' 日程|' の予定
(앱)|(app)|（应用）|（アプリ）
 열 때| opened| 打开时| を開いたとき
 알림| notification| 通知| の通知
' 포함)|' included)|'）|' を含む）
끝나면 되돌림|restore at end|结束时恢复|終了時に戻す
평일|Weekdays|工作日|平日
주말|Weekends|周末|週末
백그라운드 감시 시작 실패: |Background monitor failed to start: |后台监控启动失败：|バックグラウンド監視の開始に失敗：
오류: |Error: |错误：|エラー：
루틴 대기 중|Routines on standby|例程待命中|ルーティン待機中
휴대폰 상태 변화를 지켜보고 있어요|Watching for changes on your phone|正在监测手机状态变化|スマホの状態の変化を見守っています
와이파이 감시 실패: |Wi-Fi monitor failed: |Wi-Fi 监控失败：|Wi-Fi 監視に失敗：
좋아요 표시한 음악|Liked music|喜欢的音乐|高く評価した曲
마이 슈퍼믹스|My Supermix|我的超级合辑|マイスーパーミックス
멜론|Melon|Melon|Melon
지니뮤직|Genie Music|Genie Music|Genie Music
스포티파이|Spotify|Spotify|Spotify
좋아요 표시한 곡|Liked songs|已点赞的歌曲|お気に入りの曲
바이브(VIBE)|VIBE|VIBE|VIBE
벅스|Bugs|Bugs|Bugs
삼성 뮤직|Samsung Music|三星音乐|Samsung Music
사운드클라우드|SoundCloud|SoundCloud|SoundCloud
애플 뮤직|Apple Music|Apple Music|Apple Music
앱이 설치돼 있지 않아요|App isn't installed|应用未安装|アプリがインストールされていません
이어 재생|resumed|已继续播放|続きを再生
앱을 열고 재생|opened app and played|已打开应用并播放|アプリを開いて再生
앱을 열고 재생 신호를 보냄|opened app and sent play signal|已打开应用并发送播放信号|アプリを開いて再生信号を送信
' 검색해서 재생|' search and play|' 搜索并播放|' を検索して再生
근처 기기(블루투스)|Nearby devices (Bluetooth)|附近设备（蓝牙）|付近のデバイス（Bluetooth）
블루투스 연결을 알아채려면 필요해요|Needed to notice Bluetooth connections|用于检测蓝牙连接|Bluetooth 接続を検知するために必要です
위치|Location|位置|位置情報
와이파이 이름과 장소 도착을 알려면 필요해요|Needed for Wi-Fi names and place arrivals|用于获取 Wi-Fi 名称和到达地点|Wi-Fi 名と場所への到着を知るために必要です
위치: 항상 허용|Location: allow all the time|位置：始终允许|位置情報：常に許可
앱을 닫아도 동작하려면 '항상 허용'을 골라 주세요|Choose 'Allow all the time' so it works with the app closed|要在关闭应用后仍能运行，请选择"始终允许"|アプリを閉じても動くよう「常に許可」を選んでください
신체 활동|Physical activity|身体活动|身体活動
운전·걷기 같은 활동을 알아채려면 필요해요|Needed to notice activities like driving or walking|用于检测驾驶、步行等活动|運転・歩行などの活動を検知するために必要です
전화|Phone|电话|電話
전화가 오고 끝나는 걸 알려면 필요해요 (번호는 읽지 않아요)|Needed to know when calls start and end (numbers aren't read)|用于知道来电和通话结束（不读取号码）|電話の着信と終了を知るために必要です（番号は読みません）
일정 시작·끝 시각을 알려면 필요해요|Needed to know when events start and end|用于获取日程开始和结束时间|予定の開始・終了時刻を知るために必要です
사용 정보 접근|Usage access|使用情况访问权限|使用状況へのアクセス
어떤 앱을 열었는지 알려면 필요해요. 목록에서 '나만의 루틴'을 켜 주세요|Needed to know which app was opened. Turn on 'My Routine' in the list|用于知道打开了哪个应用。请在列表中开启"我的例程"|どのアプリを開いたか知るために必要です。一覧で「マイルーティン」をオンにしてください
알림 읽기|Notification access|通知读取权限|通知へのアクセス
받은 알림에 반응하려면 필요해요. 내용은 저장·전송하지 않아요|Needed to react to notifications. Contents are never stored or sent|用于响应收到的通知。内容不会被保存或发送|受け取った通知に反応するために必要です。内容は保存・送信しません
알림 읽기 (재생 제어)|Notification access (playback control)|通知读取（播放控制）|通知へのアクセス（再生操作）
유튜브·음악 앱이 잠금 상태에서도 재생을 시작하게 하려면 필요해요. 알림 내용은 읽지 않아요|Needed to start YouTube or music apps while locked. Notification contents aren't read|用于在锁屏时让 YouTube 或音乐应用开始播放。不读取通知内容|ロック中でも YouTube・音楽アプリの再生を始めるために必要です。通知内容は読みません
NFC 켜기|Turn on NFC|开启 NFC|NFC をオンにする
태그를 읽으려면 NFC가 켜져 있어야 해요|NFC must be on to read tags|读取标签需要开启 NFC|タグを読むには NFC をオンにする必要があります
다른 앱 위에 표시|Display over other apps|显示在其他应用上层|他のアプリの上に表示
화면을 안 만져도 앱·영상을 바로 열려면 필요해요|Needed to open apps and videos without touching the screen|用于无需触摸屏幕即可直接打开应用和视频|画面に触れずにアプリ・動画をすぐ開くために必要です
방해 금지 권한|Do Not Disturb access|勿扰权限|おやすみモードへのアクセス
무음·진동 모드로 바꾸거나 되돌리려면 필요해요|Needed to switch to silent/vibrate and back|用于切换到静音/振动模式并恢复|サイレント・バイブへの切り替えと復元に必要です
알람 및 리마인더|Alarms & reminders|闹钟和提醒|アラームとリマインダー
정확한 시각에 실행하려면 필요해요|Needed to run at exact times|用于在准确时间运行|正確な時刻に実行するために必要です
루틴 결과와 알림 동작에 필요해요|Needed for routine results and notification actions|用于例程结果和通知动作|ルーティンの結果と通知アクションに必要です
배터리 최적화 제외|Exclude from battery optimization|不进行电池优化|電池の最適化から除外
절전 때문에 루틴이 멈추지 않게 해줘요|Keeps power saving from stopping routines|防止省电功能停止例程|省電力でルーティンが止まらないようにします
목록에서 '나만의 루틴'을 찾아 '최적화 안 함'으로 바꿔 주세요|Find 'My Routine' in the list and set it to 'Don't optimize'|请在列表中找到"我的例程"并设为"不优化"|一覧で「マイルーティン」を探し「最適化しない」にしてください
장소 등록 실패: 위치를 '항상 허용'으로 해 주세요|Couldn't register place: set location to 'Allow all the time'|地点注册失败：请将位置设为"始终允许"|場所の登録に失敗：位置情報を「常に許可」にしてください
장소 등록 실패: |Couldn't register place: |地点注册失败：|場所の登録に失敗：
활동 감지 등록 실패: |Couldn't register activity detection: |活动检测注册失败：|活動検知の登録に失敗：
권한|Permissions|权限|権限
지금 켜 둔 루틴에 필요한 것만 보여줘요.|Shows only what your active routines need.|仅显示已开启例程所需的权限。|オンのルーティンに必要なものだけ表示します。
✓ 허용됨|✓ Allowed|✓ 已允许|✓ 許可済み
업데이트|Updates|更新|アップデート
새 버전 확인|Check for updates|检查更新|アップデートを確認
Play 스토어에서 자동으로 업데이트돼요.|Updates come automatically from the Play Store.|通过 Play 商店自动更新。|Play ストアから自動で更新されます。
백업|Backup|备份|バックアップ
루틴과 카테고리를 파일로 저장해 두면, 앱을 다시 깔거나 휴대폰을 바꿔도 그대로 되살릴 수 있어요.|Save routines and categories to a file to restore them after reinstalling or changing phones.|将例程和分类保存为文件，重装应用或换手机后可原样恢复。|ルーティンとカテゴリをファイルに保存すれば、再インストールや機種変更後もそのまま復元できます。
백업 파일로 저장|Save backup file|保存备份文件|バックアップファイルに保存
백업 파일에서 되살리기|Restore from backup file|从备份文件恢复|バックアップファイルから復元
데이터|Data|数据|データ
루틴과 기록은 이 휴대폰에만 저장되고 어디로도 보내지 않아요.|Routines and logs are stored only on this phone and never sent anywhere.|例程和记录只保存在这部手机上，不会发送到任何地方。|ルーティンと記録はこのスマホにだけ保存され、どこにも送信されません。
실행 이력 지우기 (캘린더·통계)|Clear run history (calendar & stats)|清除运行历史（日历和统计）|実行履歴を消去（カレンダー・統計）
캘린더와 통계에 쓰이는 실행 이력을 모두 지울까요?|Clear all run history used by the calendar and stats?|要清除日历和统计使用的全部运行历史吗？|カレンダーと統計で使う実行履歴をすべて消去しますか？
지웠어요|Cleared|已清除|消去しました
백업 파일을 저장했어요|Backup file saved|备份文件已保存|バックアップファイルを保存しました
저장하지 못했어요|Couldn't save|保存失败|保存できませんでした
지금 있는 루틴과 카테고리를 백업 파일 내용으로 바꿀까요?|Replace your current routines and categories with the backup?|用备份文件替换当前的例程和分类吗？|今のルーティンとカテゴリをバックアップの内容に置き換えますか？
되살리기|Restore|恢复|復元
백업 파일을 읽지 못했어요|Couldn't read the backup file|无法读取备份文件|バックアップファイルを読み込めませんでした
확인 중…|Checking…|检查中…|確認中…
최신 버전이에요|You're up to date|已是最新版本|最新バージョンです
새 버전이 있어요.|A new version is available.|有新版本。|新しいバージョンがあります。
내려받기|Download|下载|ダウンロード
언어|Language|语言|言語
시스템 설정 따름|Follow system|跟随系统|システム設定に従う
한국어|한국어|한국어|한국어
English|English|English|English
최근 7일|Last 7 days|最近 7 天|過去7日間
최근 30일|Last 30 days|最近 30 天|過去30日間
최근 90일|Last 90 days|最近 90 天|過去90日間
성공률|Success rate|成功率|成功率
성공률 = 실행 ÷ (실행 + 실패). 조건이 안 맞아 건너뛴 건 실패로 치지 않아요.|Success rate = ran ÷ (ran + failed). Skips because conditions didn't match aren't failures.|成功率 = 运行 ÷（运行 + 失败）。因条件不符而跳过的不算失败。|成功率 = 実行 ÷（実行 + 失敗）。条件が合わずスキップしたものは失敗に含めません。
루틴이 실행되면 날짜별·시간대별로 여기에 쌓여요.|Once routines run, they add up here by date and hour.|例程运行后，会按日期和时段在这里累积。|ルーティンが実行されると日付・時間帯ごとにここに記録されます。
날짜별|By date|按日期|日付別
시간대별 실행|Runs by hour|按时段运行|時間帯別の実行
루틴이 실제로 실행된 시각이에요.|When routines actually ran.|例程实际运行的时间。|ルーティンが実際に実行された時刻です。
루틴별|By routine|按例程|ルーティン別
 · 마지막 | · last | · 最近 | · 最終 
나만의 루틴 백업 파일이 아니에요|Not a My Routine backup file|这不是"我的例程"备份文件|マイルーティンのバックアップファイルではありません
차 타면 유튜브|YouTube in the car|上车就放 YouTube|車に乗ったら YouTube
삭제된 루틴이에요|This routine was deleted|该例程已被删除|削除されたルーティンです
루틴 실행|Routine runs|例程运行|ルーティンの実行
  부터  |  to  |  至  |  から  
  까지| | |  まで
 · 오차 약 | · accuracy ±| · 误差约 | · 誤差約 
 바뀐 소리 설정을 그대로 둬요.|, the changed sound settings stay as they are.|，保留已更改的声音设置。|、変更したサウンド設定をそのままにします。
 원래대로 되돌릴 수 있어요.|.|可恢复原状。|元に戻せます。
 음악·영상은 멈추고, 소리 모드와 미디어 볼륨은 루틴 실행 전으로 되돌려요. 앱 실행·링크 같은 동작은 되돌리지 않아요.|, music and video stop, and sound mode and media volume go back to how they were before the routine. Actions like opening apps or links aren't undone.|，停止音乐和视频，并将声音模式和媒体音量恢复到例程运行前。打开应用、链接等动作不会恢复。|、音楽・動画を止め、サウンドモードとメディア音量をルーティン実行前に戻します。アプリ起動・リンクなどは戻しません。
소리 모드·미디어 볼륨·음악·유튜브 재생 동작이 있으면, |With a sound mode, media volume, music or YouTube action, you can undo it |如有声音模式、媒体音量、音乐或 YouTube 播放动作，|サウンドモード・メディア音量・音楽・YouTube 再生のアクションがあれば、
'항상 허용'이 켜졌어요|'Allow all the time' is on|已开启"始终允许"|「常に許可」がオンになりました
+ 동작 추가|+ Add action|+ 添加动作|+ アクションを追加
2. 조건|2. Conditions|2. 条件|2. 条件
3. 무엇을 (동작)|3. What to do (actions)|3. 做什么（动作）|3. 何をする（アクション）
4. 끝났을 때|4. When it ends|4. 结束时|4. 終わったとき
@채널핸들 또는 채널 주소|@channel handle or channel URL|@频道账号或频道网址|@チャンネルハンドルまたはチャンネルURL
NFC를 켜 주세요|Please turn on NFC|请开启 NFC|NFC をオンにしてください
같은 영상을 유튜브 뮤직에서 틀어요. 잠금 상태·백그라운드 재생에 더 잘 맞아요.|Plays the same video in YouTube Music. Works better while locked or in the background.|在 YouTube Music 中播放同一视频，更适合锁屏和后台播放。|同じ動画を YouTube Music で再生します。ロック中・バックグラウンド再生に向いています。
그곳에 있다면 '현재 위치', 아니면 주소나 지도 앱의 공유 링크로 찾아 주세요.|If you're there, use 'Current location'; otherwise search an address or a map app share link.|如果你在那里，请用"当前位置"；否则请搜索地址或地图应用的分享链接。|その場所にいるなら「現在地」、そうでなければ住所か地図アプリの共有リンクで探してください。
그대로 두기|Leave as is|保持不变|そのままにする
원래대로 되돌리기|Restore|恢复原状|元に戻す
내 위치 기준 (%.2f, %.2f)|Based on my location (%.2f, %.2f)|以我的位置为准 (%.2f, %.2f)|現在地基準 (%.2f, %.2f)
눌러서 열기|Tap to open|点按打开|タップして開く
동작 선택|Choose action|选择动作|アクションを選択
동작을 하나 이상 추가해 주세요. 위에서부터 순서대로 실행돼요.|Add at least one action. They run in order from the top.|请至少添加一个动作。将从上到下依次运行。|アクションを1つ以上追加してください。上から順に実行されます。
등록된 채널이 없어요|No channels added|没有已添加的频道|登録されたチャンネルがありません
링크가 비어 있음|link is empty|链接为空|リンクが空です
먼저 저장한 뒤에 버튼을 만들 수 있어요|Save first, then you can add the button|请先保存，然后才能创建按钮|先に保存してからボタンを作れます
백그라운드 감시|Background monitor|后台监控|バックグラウンド監視
블루투스 기기 선택|Choose Bluetooth device|选择蓝牙设备|Bluetooth デバイスを選択
블루투스를 쓸 수 없어요|Bluetooth isn't available|无法使用蓝牙|Bluetooth を使えません
선택한 위치|Selected location|所选位置|選択した位置
쇼츠(Shorts) 제외|Exclude Shorts|排除 Shorts|ショート（Shorts）を除外
시간대 정하기|Set a time window|设置时间段|時間帯を設定
아직 장소를 정하지 않았어요|No place set yet|尚未设置地点|まだ場所を設定していません
예: 천안시청 · 서울 중구 세종대로 110 · 구글/네이버/카카오 지도에서 '공유 → 링크 복사'한 주소|e.g. a place name, a street address, or a link from 'Share → Copy link' in Google/Naver/Kakao maps|例：地点名称、街道地址，或在谷歌/Naver/Kakao 地图中"分享 → 复制链接"得到的地址|例：場所名、住所、または Google/NAVER/カカオ地図で「共有 → リンクをコピー」したアドレス
오늘 영상이 없으면 가장 최근 영상|If there's no video today, play the latest|今天没有视频时播放最新视频|今日の動画がなければ最新の動画
와이파이 이름을 못 읽었어요. 위치(GPS)가 켜져 있는지 확인해 주세요.|Couldn't read the Wi-Fi name. Check that location (GPS) is on.|无法读取 Wi-Fi 名称。请确认定位（GPS）已开启。|Wi-Fi 名を読み取れませんでした。位置情報（GPS）がオンか確認してください。
요일|Days|星期|曜日
위치 권한이 없으면 현재 위치를 쓸 수 없어요|Current location needs location permission|没有位置权限就无法使用当前位置|位置情報の権限がないと現在地を使えません
유튜브 앱에서 채널 → 공유 → 링크 복사 후 붙여넣으면 돼요. 내 계정(프리미엄)으로 열려요.|In the YouTube app: channel → Share → Copy link, then paste. Opens with your account (Premium).|在 YouTube 应用中：频道 → 分享 → 复制链接后粘贴即可。会用你的账号（Premium）打开。|YouTube アプリでチャンネル → 共有 → リンクをコピーして貼り付けてください。自分のアカウント（Premium）で開きます。
이 홈 화면은 버튼 추가를 지원하지 않아요|This home screen doesn't support adding buttons|此主屏幕不支持添加按钮|このホーム画面はボタンの追加に対応していません
이 휴대폰은 NFC가 없어요|This phone has no NFC|这部手机没有 NFC|このスマホには NFC がありません
인터넷 연결을 확인해 주세요|Check your internet connection|请检查网络连接|インターネット接続を確認してください
장소 검색|Search place|搜索地点|場所を検索
장소 이름도 적어 주세요 (예: 회사)|Also enter a place name (e.g. Office)|也请填写地点名称（例：公司）|場所の名前も入力してください（例：会社）
주소, 장소 이름 또는 지도 링크|Address, place name or map link|地址、地点名称或地图链接|住所、場所名または地図リンク
지도 링크 위치|Map link location|地图链接位置|地図リンクの位置
찾기|Find|查找|検索
찾지 못했어요. 주소를 더 자세히 쓰거나 지도 앱의 공유 링크를 붙여넣어 주세요|Not found. Write a more detailed address or paste a map app share link|未找到。请填写更详细的地址或粘贴地图应用的分享链接|見つかりませんでした。住所を詳しく書くか地図アプリの共有リンクを貼り付けてください
채널을 입력해 주세요|Enter a channel|请输入频道|チャンネルを入力してください
채널을 찾지 못했어요|Channel not found|找不到频道|チャンネルが見つかりませんでした
채널을 추가해 주세요.|Add a channel.|请添加频道。|チャンネルを追加してください。
최대 20초 걸려요. 실내라면 창가에서 더 빨라요.|Takes up to 20 seconds. Faster near a window indoors.|最多需要 20 秒。在室内靠近窗边会更快。|最大20秒かかります。屋内なら窓際の方が速いです。
태그를 등록했어요. 저장을 눌러 주세요|Tag registered. Tap Save|标签已注册。请点按保存|タグを登録しました。保存をタップしてください
태그에 쓰지 못했어요. 쓰기 가능한 NFC 스티커인지 확인해 주세요|Couldn't write the tag. Check that it's a writable NFC sticker|无法写入标签。请确认是可写入的 NFC 贴纸|タグに書き込めませんでした。書き込み可能な NFC シールか確認してください
페어링된 기기가 없어요. 먼저 기기와 연결해 주세요.|No paired devices. Pair with the device first.|没有已配对的设备。请先与设备配对。|ペアリング済みデバイスがありません。先にデバイスと接続してください。
플레이리스트 재생|Play playlist|播放播放列表|プレイリストを再生
하루에 한 번만 실행|Run only once a day|每天只运行一次|1日1回だけ実行
확인|OK|确定|OK
📡  현재 위치를 찾는 중…|📡  Finding current location…|📡  正在查找当前位置…|📡  現在地を検索中…
잠금 해제 상태 유지 중이라 화면에 열림|opened on screen (Extend Unlock is on)|已在屏幕上打开（保持解锁已开启）|画面に表示（ロック解除の延長中）
💡 갤럭시 '잠금 해제 상태 유지'에 차 블루투스를 신뢰할 수 있는 기기로 등록하면, 차에서는 잠금이 바로 풀려 앱이 화면에 열리고 재생이 확실해져요  ›|💡 Add your car's Bluetooth as a trusted device in Galaxy 'Extend Unlock': in the car the phone stays unlocked, so the app opens on screen and plays reliably  ›|💡 在 Galaxy"保持解锁"中把车载蓝牙添加为受信任设备后，在车上会直接解锁，应用会在屏幕上打开并可靠播放  ›|💡 Galaxy の「ロック解除の延長」で車の Bluetooth を信頼できるデバイスに登録すると、車内ではすぐロックが解除され、アプリが画面に開いて確実に再生されます  ›
잠금화면 → 잠금 해제 상태 유지 → 신뢰할 수 있는 기기|Lock screen → Extend Unlock → Trusted devices|锁定屏幕 → 保持解锁 → 受信任的设备|ロック画面 → ロック解除の延長 → 信頼できるデバイス
길안내 시작|Start navigation|开始导航|ナビを開始
주차 위치 저장|Save parking spot|保存停车位置|駐車位置を保存
음성으로 읽어주기|Read aloud|语音朗读|音声で読み上げ
잠깐 기다리기|Wait|稍等|待機
슬립 타이머|Sleep timer|睡眠定时器|スリープタイマー
길안내: |Navigate: |导航：|ナビ：
(목적지 없음)|(no destination)|（无目的地）|（目的地なし）
읽어주기: |Read aloud: |朗读：|読み上げ：
날씨|weather|天气|天気
일정|events|日程|予定
 기다리기| wait| 等待| 待機
 뒤 음악 끄기| then stop music| 后停止音乐| 後に音楽を停止
길안내|Navigation|导航|ナビ
주차 위치|Parking spot|停车位置|駐車位置
오늘은 쉬기로 함|resting today|今天休息|今日はお休み
오늘은 공휴일|today is a public holiday|今天是公众假日|今日は祝日
이어폰이 연결돼 있지 않음|no earphones connected|未连接耳机|イヤホンが接続されていません
충전 중이 아님|not charging|未在充电|充電中ではありません
현재 위치를 알 수 없음|current location unknown|无法获取当前位置|現在地が分かりません
」 실행할지 알림으로 물어봄|」 asked by notification whether to run|」已通过通知询问是否运行|」実行するか通知で確認
 뒤 이어서 실행| later, the rest runs| 后继续运行| 後に続きを実行
」 이어서 실행: |」 continued: |」继续运行：|」続きを実行：
목적지가 없어요|No destination|没有目的地|目的地がありません
길안내 앱이 없어요|No navigation app|没有导航应用|ナビアプリがありません
눌러서 길안내 시작|Tap to start navigation|点按开始导航|タップしてナビを開始
주차 위치를 못 찾았어요 (위치 권한·GPS 확인)|Couldn't find the parking spot (check location permission/GPS)|找不到停车位置（请检查位置权限/GPS）|駐車位置が見つかりません（位置情報の権限・GPSを確認）
🅿️ 주차 위치를 저장했어요|🅿️ Parking spot saved|🅿️ 已保存停车位置|🅿️ 駐車位置を保存しました
눌러서 지도에서 보기|Tap to see it on a map|点按在地图上查看|タップして地図で表示
읽어줌: |Read aloud: |已朗读：|読み上げ：
읽어줄 내용이 없어요|Nothing to read|没有要朗读的内容|読み上げる内容がありません
음성 읽기를 쓸 수 없어요 (TTS 엔진 확인)|Text-to-speech isn't available (check the TTS engine)|无法使用语音朗读（请检查 TTS 引擎）|音声読み上げを使えません（TTS エンジンを確認）
 뒤 음악 끄기 예약| — music will stop then| 后停止音乐（已预约）| 後に音楽停止を予約
티맵|TMAP|TMAP|TMAP
💤 슬립 타이머: |💤 Sleep timer: |💤 睡眠定时器：|💤 スリープタイマー：
」 실행할까요?|」 — run now?|」要运行吗？|」を実行しますか？
▶ 실행|▶ Run|▶ 运行|▶ 実行
오늘은 쉬기|Rest today|今天休息|今日は休む
」 오늘은 쉬기로 함|」 resting today|」今天休息|」今日はお休み
공휴일에는 쉬기|Skip public holidays|公众假日休息|祝日は休む
이어폰이 연결돼 있을 때만|Only with earphones connected|仅在连接耳机时|イヤホン接続中のみ
충전 중일 때만|Only while charging|仅在充电时|充電中のみ
특정 장소에 있을 때만|Only at a certain place|仅在指定地点时|特定の場所にいるときのみ
반경 300m 안에 있을 때만 실행해요. 확인할 때 위치를 한 번 읽어요.|Runs only within 300 m. Reads your location once to check.|仅在 300 米范围内运行。检查时会读取一次位置。|半径300m以内にいるときだけ実行します。確認時に一度位置を読み取ります。
실행 전에 물어보기|Ask before running|运行前询问|実行前に確認
조건이 맞으면 알림으로 [실행] / [오늘은 쉬기]를 물어봐요. 15분 안에 안 누르면 넘어가요.|When conditions match, a notification asks [Run] / [Rest today]. Skipped if not tapped within 15 minutes.|条件满足时，会通过通知询问 [运行] / [今天休息]。15 分钟内未点按则跳过。|条件が合うと通知で [実行] / [今日は休む] を確認します。15分以内に押さなければスキップします。
오늘만 쉬기|Rest today only|仅今天休息|今日だけ休む
현재 위치|Current location|当前位置|現在地
아직 목적지를 정하지 않았어요|No destination set yet|尚未设置目的地|まだ目的地を設定していません
🔍  목적지 찾기|🔍  Find destination|🔍  查找目的地|🔍  目的地を検索
카카오맵·네이버 지도·티맵·구글 지도 중 하나를 설치해 주세요.|Install Kakao Map, Naver Map, TMAP or Google Maps.|请安装 Kakao 地图、Naver 地图、TMAP 或谷歌地图之一。|カカオマップ・NAVER 地図・TMAP・Google マップのいずれかをインストールしてください。
길안내 앱|Navigation app|导航应用|ナビアプリ
지금 위치를 주차 위치로 저장하고 알림으로 알려 줘요. 첫 화면에서도 볼 수 있어요. '블루투스 기기 연결 해제'(차) 트리거와 함께 쓰면 좋아요.|Saves where you are as the parking spot and tells you in a notification. It also shows on the home screen. Works well with the 'Bluetooth device disconnected' (car) trigger.|将当前位置保存为停车位置并通过通知告知，也会显示在首页。适合与"蓝牙设备已断开"（汽车）触发器一起使用。|現在地を駐車位置として保存し通知でお知らせします。トップ画面にも表示されます。「Bluetooth デバイス切断」（車）トリガーと組み合わせると便利です。
읽어줄 말 (선택) 예: 좋은 아침이에요|Words to read (optional), e.g. Good morning|要朗读的话（可选）例：早上好|読み上げる言葉（任意）例：おはようございます
오늘 날씨 읽어주기|Read today's weather|朗读今天天气|今日の天気を読み上げ
오늘 남은 일정 읽어주기|Read the rest of today's events|朗读今天剩余日程|今日の残りの予定を読み上げ
차나 이어폰으로 연결된 스피커에서 음성으로 읽어 줘요. 날씨는 대략적인 위치로 Open-Meteo에서 가져와요.|Reads aloud through the car or earphones. Weather comes from Open-Meteo using your approximate location.|通过汽车或耳机朗读。天气根据大致位置从 Open-Meteo 获取。|車やイヤホンのスピーカーで読み上げます。天気はおおよその位置で Open-Meteo から取得します。
기다린 뒤 아래에 있는 동작을 이어서 실행해요.|After waiting, the actions below run.|等待后继续运行下方的动作。|待った後、下のアクションを続けて実行します。
정한 시간이 지나면 재생 중인 음악·영상을 멈춰요.|After the set time, stops the music or video that's playing.|到时间后停止正在播放的音乐或视频。|設定時間が過ぎると再生中の音楽・動画を止めます。
길안내 목적지를 정해 주세요|Set the navigation destination|请设置导航目的地|ナビの目的地を設定してください
조건의 장소를 정해 주세요|Set the place for the condition|请设置条件中的地点|条件の場所を設定してください
💤 오늘 쉼|💤 Resting today|💤 今天休息|💤 今日はお休み
💤 오늘 쉬기 취소|💤 Don't rest today|💤 取消今天休息|💤 今日のお休みを取り消す
💤 오늘만 쉬기|💤 Rest today only|💤 仅今天休息|💤 今日だけ休む
▶ 지금 실행|▶ Run now|▶ 立即运行|▶ 今すぐ実行
⧉ 복제|⧉ Duplicate|⧉ 复制|⧉ 複製
지도 앱이 없어요|No map app|没有地图应用|地図アプリがありません
와이파이 이름, 장소, 주차 위치를 알려면 필요해요|Needed for Wi-Fi names, places and the parking spot|用于获取 Wi-Fi 名称、地点和停车位置|Wi-Fi 名・場所・駐車位置を知るために必要です
일정 시각을 알고 읽어주려면 필요해요|Needed to know and read out your events|用于获取并朗读日程|予定を知って読み上げるために必要です
방금 저장|saved just now|刚刚保存|たった今保存
켜진 루틴 |Active routines |已开启例程 |オンのルーティン 
월|M|一|月
화|T|二|火
수|W|三|水
목|T|四|木
금|F|五|金
토|S|六|土
일|S|日|日
언제 실행할까요?|When should it run?|什么时候运行？|いつ実行しますか？
무엇을 할까요?|What should it do?|要做什么？|何をしますか？
블루투스·와이파이·이어폰이 연결되거나 끊길 때|When Bluetooth, Wi-Fi or earphones connect or disconnect|蓝牙、Wi-Fi、耳机连接或断开时|Bluetooth・Wi-Fi・イヤホンの接続や切断時
장소 도착·출발, 운전·걷기, 흔들기·뒤집기|Arriving or leaving, driving or walking, shaking or flipping|到达或离开、驾驶或步行、摇晃或翻转|場所の到着・出発、運転・歩行、振る・伏せる
정한 시각, 반복, 일출·일몰, 캘린더 일정|Set times, repeats, sunrise and sunset, calendar events|定时、重复、日出日落、日历日程|指定時刻、繰り返し、日の出・日の入り、カレンダー予定
충전, 배터리, 화면, 잠금, 비행기·방해 금지|Charging, battery, screen, lock, airplane and Do Not Disturb|充电、电池、屏幕、锁屏、飞行模式和勿扰|充電、バッテリー、画面、ロック、機内・おやすみモード
앱을 열 때, 알림·전화가 올 때|When you open an app or get a notification or call|打开应用或收到通知、来电时|アプリを開いた時、通知・電話が来た時
홈 화면 버튼, NFC 태그|Home screen button, NFC tag|主屏幕按钮、NFC 标签|ホーム画面ボタン、NFC タグ
미디어|Media|媒体|メディア
차·이동|Car & travel|汽车与出行|車・移動
알림·음성|Notify & speak|通知与语音|通知・音声
앱·링크|Apps & links|应用与链接|アプリ・リンク
흐름|Flow|流程|フロー
유튜브·음악 재생, 일시정지, 슬립 타이머|Play YouTube or music, pause, sleep timer|播放 YouTube 或音乐、暂停、睡眠定时|YouTube・音楽の再生、一時停止、スリープタイマー
소리 모드, 미디어 볼륨|Sound mode, media volume|声音模式、媒体音量|サウンドモード、メディア音量
길안내, 주차 위치 저장|Navigation, save parking spot|导航、保存停车位置|ナビ、駐車位置の保存
알림 띄우기, 날씨·일정 읽어주기|Show a notification, read weather and schedule aloud|显示通知、朗读天气和日程|通知を表示、天気・予定の読み上げ
앱 실행, 링크 열기|Open apps, open links|打开应用、打开链接|アプリ起動、リンクを開く
잠깐 기다렸다가 이어서 실행|Wait a moment, then continue|稍等后继续执行|少し待ってから続けて実行
고른 채널에 오늘 올라온 영상을 틀어요|Plays today's video from the channels you pick|播放所选频道今天发布的视频|選んだチャンネルの今日の動画を再生
원하는 앱을 열어요|Opens the app you choose|打开你选择的应用|選んだアプリを開く
웹페이지·재생목록·지도 링크를 열어요|Opens a web page, playlist or map link|打开网页、播放列表或地图链接|ウェブページ・プレイリスト・地図リンクを開く
소리·진동·무음으로 바꿔요|Switches to sound, vibrate or silent|切换为响铃、振动或静音|サウンド・バイブ・サイレントに切り替え
음악·영상 볼륨을 맞춰요|Sets the music and video volume|设置音乐和视频音量|音楽・動画の音量を設定
원하는 문구로 알림을 띄워요|Shows a notification with your text|用你的文字显示通知|好きな文言で通知を表示
최근 곡·플레이리스트·검색어로 음악을 틀어요|Plays recent songs, a playlist or a search|播放最近歌曲、播放列表或搜索结果|最近の曲・プレイリスト・検索で音楽を再生
재생 중인 음악·영상을 멈춰요|Pauses the music or video playing|暂停正在播放的音乐或视频|再生中の音楽・動画を一時停止
카카오맵·네이버·티맵으로 목적지를 안내해요|Starts directions in Kakao Map, Naver or TMAP|用 Kakao 地图、Naver 或 TMAP 导航|カカオマップ・NAVER・TMAP で案内
지금 위치를 주차 위치로 저장해요|Saves where you are as your parking spot|把当前位置保存为停车位置|現在地を駐車位置として保存
인사말·날씨·일정을 소리로 읽어줘요|Reads a greeting, the weather and your schedule aloud|朗读问候、天气和日程|あいさつ・天気・予定を読み上げ
기다렸다가 다음 동작을 실행해요|Waits, then runs the next action|等待后执行下一个动作|待ってから次の動作を実行
정한 시간 뒤 음악을 꺼요|Stops music after the time you set|在设定时间后停止音乐|指定時間後に音楽を停止
지금 위치를 주차 위치로 저장하고 알림으로 알려 줘요. 첫 화면에서도 볼 수 있어요.|Saves where you are as your parking spot and lets you know. You can also see it on the home screen.|把当前位置保存为停车位置并通知你，首页也能查看。|現在地を駐車位置として保存し通知します。ホーム画面でも確認できます。
'블루투스 기기 연결 해제'(차) 트리거와 함께 쓰면 좋아요.|Works well with the “Bluetooth device disconnected” (car) trigger.|搭配“蓝牙设备断开”（车）触发器使用效果最好。|「Bluetooth デバイス切断」（車）トリガーと一緒に使うと便利です。
미디어 볼륨은 출력 기기가 바뀌어 그대로 둠|media volume left as is (audio output changed)|音频输出已变化，媒体音量保持不变|出力先が変わったためメディア音量はそのまま
되돌릴 것 없음|nothing to restore|无需恢复|戻すものなし
조건 더 보기|More conditions|更多条件|条件をもっと見る
공휴일 쉬기 · 이어폰 · 충전 중 · 장소 · 실행 전 확인 · 오늘만 쉬기|Holidays · earphones · charging · place · ask first · rest today|节假日 · 耳机 · 充电中 · 地点 · 运行前确认 · 今天休息|祝日 · イヤホン · 充電中 · 場所 · 実行前に確認 · 今日は休む
정한 장소|the chosen place|指定地点|指定の場所
추천 루틴|Ideas|推荐例程|おすすめ
눌러서 불러온 뒤, 빈 곳만 채워 저장하면 돼요.|Tap one to load it, fill in the blanks and save.|点按载入，补全空白后保存即可。|タップして読み込み、空欄を埋めて保存するだけです。
✨  나에게 맞춘 제안|✨  Suggested for you|✨  为你推荐|✨  あなたへの提案
추가 ›|Add ›|添加 ›|追加 ›
💡 이런 루틴은 어때요?|💡 How about this routine?|💡 试试这个例程？|💡 こんなルーティンはどうですか？
괜찮아요|No thanks|不用了|結構です
만들기|Create|创建|作成
💡  추천 루틴 둘러보기|💡  Browse ideas|💡  浏览推荐例程|💡  おすすめを見る
💡 추천 루틴에서 고르기|💡 Pick from ideas|💡 从推荐中选择|💡 おすすめから選ぶ
"""

    private val rows = (TEXT + "\n" + TEXT2).lines().filter { '|' in it }.map { line -> line.split('|').map { it.replace("\\n", "\n") } }

    /** Whole phrases for each language other than Korean. */
    val all: Map<String, Map<String, String>> = listOf(L.EN, L.ZH, L.JA).withIndex().associate { (i, lang) ->
        lang to rows.associate { it[0] to it[i + 1] }
    }
    val words: Map<String, String> get() = all[L.lang] ?: all.getValue(L.EN)
    val keys: Set<String> = rows.map { it[0] }.toSet()

    /** Any known phrase of four or more letters inside longer text, longest first. */
    private val names = setOf("유튜브", "멜론", "벅스")
    val pieces = Regex(keys.filter { it.length >= 4 || (it.length >= 3 && it.any { c -> c !in '가'..'힣' }) || it in names }
        .sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) })

    private val dayEn = mapOf('월' to "Mon", '화' to "Tue", '수' to "Wed", '목' to "Thu", '금' to "Fri", '토' to "Sat", '일' to "Sun")
    private fun dayList(s: String) = when (L.lang) {
        L.EN -> s.map { dayEn[it] ?: it.toString() }.joinToString(" ")
        else -> s.map { words[it.toString()] ?: it.toString() }.joinToString(if (L.lang == L.ZH) "、" else "・")
    }
    private fun w(k: String) = words[k] ?: k
    /** Picks the English, Chinese or Japanese form. */
    private fun p(en: String, zh: String, ja: String) = when (L.lang) { L.ZH -> zh; L.JA -> ja; else -> en }

    /** Text with numbers or names in it. */
    val patterns: List<Pair<Regex, (MatchResult) -> String>> = listOf(
        Regex("(\\d+)(분|시간) 전에 저장") to { m -> val (n, u) = m.destructured
            if (u == "분") p("saved $n min ago", "$n 分钟前保存", "${n}分前に保存") else p("saved $n h ago", "$n 小时前保存", "${n}時間前に保存") },
        Regex("^([▸▾])  조건 더 보기(?: · (\\d+)개 켜짐)?$") to { m -> val (a, n) = m.destructured
            "$a  ${w("조건 더 보기")}" + if (n.isEmpty()) "" else " · " + p("$n on", "已开启 $n 个", "$n 件オン") },
        Regex("(\\d+)초") to { m -> val n = m.groupValues[1]; p("$n sec", "$n 秒", "${n}秒") },
        Regex("'([^']+)'에 있지 않음") to { m -> val x = m.groupValues[1]; p("not at '$x'", "不在'$x'", "「$x」にいません") },
        Regex("켜진 루틴 (\\d+)개 · 전체 (\\d+)개") to { m -> val (a, b) = m.destructured
            p("$a on · $b total", "已开启 $a 个 · 共 $b 个", "オン $a 件 · 全 $b 件") },
        Regex("^전체 (\\d+)$") to { m -> "${w("전체")} ${m.groupValues[1]}" },
        Regex("⚠ 권한 (\\d+)개가 필요해요") to { m -> val n = m.groupValues[1]
            p("⚠ $n permissions needed", "⚠ 需要 $n 项权限", "⚠ 権限が $n 件必要です") },
        Regex("🎉 새 버전이 있어요 \\(1\\.(\\d+)\\)") to { m -> "🎉 ${p("New version available", "有新版本", "新しいバージョンがあります")} (1.${m.groupValues[1]})" },
        Regex("새 버전 1\\.(\\d+)") to { m -> "${p("New version", "新版本", "新バージョン")} 1.${m.groupValues[1]}" },
        Regex("루틴 (\\d+)개를 되살렸어요") to { m -> val n = m.groupValues[1]
            p("Restored $n routines", "已恢复 $n 个例程", "ルーティンを $n 件復元しました") },
        Regex("^루틴 (\\d+)개$") to { m -> val n = m.groupValues[1]; p("$n routines", "$n 个例程", "ルーティン $n 件") },
        Regex("(일출|일몰) (\\d+)분 (전|후)") to { m -> val (sun, n, side) = m.destructured
            if (side == "전") p("$n min before ${w(sun).lowercase()}", "${w(sun)}前 $n 分钟", "${w(sun)}の${n}分前")
            else p("$n min after ${w(sun).lowercase()}", "${w(sun)}后 $n 分钟", "${w(sun)}の${n}分後") },
        Regex("'([^']*)' 일정 (시작|끝남)") to { m -> val (k, e) = m.destructured
            if (e == "시작") p("Event '$k' starts", "日程'$k'开始", "予定「$k」開始") else p("Event '$k' ends", "日程'$k'结束", "予定「$k」終了") },
        Regex("모든 일정 (시작|끝남)") to { m ->
            if (m.groupValues[1] == "시작") p("Any event starts", "任意日程开始", "いずれかの予定開始") else p("Any event ends", "任意日程结束", "いずれかの予定終了") },
        Regex("(차량 이동|걷기|달리기|자전거|가만히 있기) (시작|끝남)") to { m -> val (a, e) = m.destructured
            if (L.lang == L.EN) "${w(a).replaceFirstChar { it.uppercase() }} ${if (e == "시작") "starts" else "ends"}"
            else w(a) + w(" $e") },
        Regex("^(.+) (도착|떠남)(?= · |$)") to { m -> val (x, e) = m.destructured
            if (e == "도착") p("Arrive at $x", "到达 $x", "${x}に到着") else p("Leave $x", "离开 $x", "${x}を出発") },
        Regex("(\\d+)분 전") to { m -> val n = m.groupValues[1]; p("$n min before", "$n 分钟前", "${n}分前") },
        Regex("(\\d+)분 후") to { m -> val n = m.groupValues[1]; p("$n min after", "$n 分钟后", "${n}分後") },
        Regex("(\\d+)시간마다") to { m -> val n = m.groupValues[1]; p("Every $n h", "每 $n 小时", "${n}時間ごと") },
        Regex("(\\d+)분마다") to { m -> val n = m.groupValues[1]; p("Every $n min", "每 $n 分钟", "${n}分ごと") },
        Regex("(\\d+)시간") to { m -> val n = m.groupValues[1]; p("$n h", "$n 小时", "${n}時間") },
        Regex("(\\d+)분") to { m -> val n = m.groupValues[1]; p("$n min", "$n 分钟", "${n}分") },
        Regex("오늘\\((.)\\)은 설정한 요일이 아님") to { m -> val d = dayList(m.groupValues[1])
            p("today ($d) isn't a chosen day", "今天（$d）不是所选日期", "今日（$d）は設定した曜日ではありません") },
        Regex("시간대\\(([^)]*)\\) 밖") to { m -> val r = m.groupValues[1]
            p("outside the time window ($r)", "不在时间段内（$r）", "時間帯（$r）の外") },
        Regex("배터리 (\\d+)% 이하") to { m -> val n = m.groupValues[1]; p("Battery ≤ $n%", "电量 ≤ $n%", "バッテリー $n% 以下") },
        Regex("배터리 (\\d+)% 이상") to { m -> val n = m.groupValues[1]; p("Battery ≥ $n%", "电量 ≥ $n%", "バッテリー $n% 以上") },
        Regex("미디어 볼륨 (\\d+)%") to { m -> val n = m.groupValues[1]; p("Media volume $n%", "媒体音量 $n%", "メディア音量 $n%") },
        Regex("볼륨 (\\d+)%") to { m -> val n = m.groupValues[1]; p("Volume $n%", "音量 $n%", "音量 $n%") },
        Regex("매일 (\\d\\d:\\d\\d)") to { m -> val t = m.groupValues[1]; p("Daily at $t", "每天 $t", "毎日 $t") },
        Regex(" · 채널 (\\d+)개") to { m -> val n = m.groupValues[1]; p(" · $n channels", " · $n 个频道", " · $n チャンネル") },
        Regex("반경 (\\S+) 안에 들어오면 감지") to { m -> val r = m.groupValues[1]; p("Detected within $r", "进入 $r 范围内时检测", "半径 $r 以内で検知") },
        Regex(" · 오차 약 (\\d+)m") to { m -> val n = m.groupValues[1]; p(" · accuracy ±${n}m", " · 误差约 ${n}m", " · 誤差 約${n}m") },
        Regex("실행 (\\d+) · 건너뜀 (\\d+) · 실패 (\\d+)") to { m -> val (a, b, c) = m.destructured
            p("Ran $a · Skipped $b · Failed $c", "运行 $a · 跳过 $b · 失败 $c", "実行 $a · スキップ $b · 失敗 $c") },
        Regex("자주 건너뛴 이유: (.*) \\((\\d+)번\\)") to { m -> val (r, n) = m.destructured
            p("Most common skip reason: $r (×$n)", "最常见的跳过原因：$r（$n 次）", "よくあるスキップ理由：$r（${n}回）") },
        Regex("'([^']+)' 때") to { m -> val x = m.groupValues[1]; p("when '$x'", "'$x'时", "「$x」のとき") },
        Regex("(?<=^| · )([월화수목금토일]+)(?= · |$)") to { m -> dayList(m.groupValues[1]) },
        Regex("'([^']*)' 검색해서 재생") to { m -> val q = m.groupValues[1]; p("Search and play '$q'", "搜索并播放'$q'", "「$q」を検索して再生") },
        Regex("소리 모드 (무음|진동|소리)") to { m -> p("Sound mode", "声音模式", "サウンドモード") + " " + w(m.groupValues[1]) },
    )
}
