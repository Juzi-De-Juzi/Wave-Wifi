package com.jzh.wavewifi;

import android.content.Context;

/**
 * 150 个新工具的名词表：中 / 英 / 繁 / 日 / 韩 / 法 / 俄 / 西。
 * 每行一条：名称|English|繁體|日本語|한국어|Français|Русский|Español
 */
public class T2 {

    static final String[] ROWS = {
            "科学计算器Pro|Sci Calc Pro|科學計算器Pro|関数電卓Pro|공학 계산기Pro|Calcul sci. Pro|Науч. кальк. Pro|Calc. cient. Pro",
            "进制转换台|Radix Converter|進位轉換台|基数変換|진법 변환|Convertisseur base|Системы счисления|Conversor de base",
            "大数运算|Big Numbers|大數運算|巨大数計算|큰 수 연산|Grands nombres|Большие числа|Números grandes",
            "分数计算|Fractions|分數計算|分数計算|분수 계산|Fractions|Дроби|Fracciones",
            "百分比实验室|Percent Lab|百分比實驗室|割合ラボ|퍼센트 랩|Labo pourcent|Лаборатория %|Laboratorio %",
            "单位全能换算|Unit Converter|單位全能換算|単位まるごと換算|단위 만능 변환|Convertisseur d'unités|Все единицы|Conversor total",
            "汇率离线表|Offline FX|匯率離線表|為替オフライン表|환율 오프라인|Taux hors ligne|Курсы офлайн|Cambio offline",
            "油耗/电耗|Fuel & Power|油耗/電耗|燃費・電費|연비·전비|Conso carburant|Расход топлива|Consumo",
            "房贷车贷|Loan Calc|房貸車貸|ローン計算|대출 계산|Calcul prêt|Кредит|Calculadora préstamo",
            "复利与定投|Compound & SIP|複利與定投|複利と積立|복리·적립|Intérêts composés|Сложный процент|Interés compuesto",
            "小费与AA|Tip & Split|小費與AA|チップと割り勘|팁·더치페이|Pourboire & partage|Чаевые и счёт|Propina y cuenta",
            "折扣叠加|Discount Stack|折扣疊加|割引の重ね掛け|할인 중첩|Remises cumulées|Скидки подряд|Descuentos",
            "三角与几何|Trig & Geometry|三角與幾何|三角関数と図形|삼각·기하|Trigo & géométrie|Тригонометрия|Trigo y geometría",
            "矩阵计算|Matrix|矩陣計算|行列計算|행렬 계산|Matrices|Матрицы|Matrices",
            "统计速算|Quick Stats|統計速算|統計サッと|통계 계산|Stats express|Быстрая статистика|Estadística rápida",
            "字数统计|Word Count|字數統計|文字数カウント|글자 수|Compteur de mots|Счёт слов|Contar palabras",
            "大小写转换|Case Convert|大小寫轉換|大文字小文字|대소문자 변환|Casse|Регистр|Mayúsculas",
            "文本去重|Dedupe Lines|文字去重|重複行を削除|중복 줄 제거|Dédoublonner|Убрать повторы|Quitar duplicados",
            "行处理|Line Tools|行處理|行の整理|줄 정리|Outils de lignes|Работа со строками|Herramientas de líneas",
            "正则试验台|Regex Lab|正則試驗台|正規表現ラボ|정규식 랩|Labo regex|Лаборатория regex|Laboratorio regex",
            "文本差异对比|Text Diff|文字差異對比|テキスト差分|텍스트 비교|Diff texte|Сравнение текста|Diff de texto",
            "全半角转换|Full/Half Width|全半角轉換|全角半角変換|전각 반각|Pleine/demi largeur|Полная/полуширина|Ancho completo",
            "繁简转换|Trad ↔ Simp|繁簡轉換|繁体簡体変換|번체 간체|Trad ↔ simp|Трад ↔ упрощ|Trad ↔ simp",
            "拼音标注|Pinyin|拼音標註|ピンイン|병음 표기|Pinyin|Пиньинь|Pinyin",
            "敏感词自查|Word Check|敏感詞自查|NGワード確認|금칙어 검사|Mots sensibles|Стоп-слова|Palabras sensibles",
            "Markdown 预览|Markdown Preview|Markdown 預覽|Markdown プレビュー|마크다운 미리보기|Aperçu Markdown|Просмотр Markdown|Vista Markdown",
            "表格文本互转|Table ↔ Text|表格文字互轉|表とテキスト|표 ↔ 텍스트|Table ↔ texte|Таблица ↔ текст|Tabla ↔ texto",
            "占位文本生成|Placeholder Text|佔位文字生成|ダミーテキスト|더미 텍스트|Texte factice|Текст-заглушка|Texto de relleno",
            "文本加密便签|Encrypted Note|文字加密便籤|暗号メモ|암호 메모|Note chiffrée|Шифрозаписка|Nota cifrada",
            "排版清理|Typography Clean|排版清理|組版クリーニング|조판 정리|Nettoyage typo|Чистка текста|Limpieza de texto",
            "Base 全家桶|Base Toolkit|Base 全家桶|Base 一式|Base 모음|Base complet|Набор Base|Base completo",
            "URL 编解码|URL Codec|URL 編解碼|URL エンコード|URL 인코딩|Codec URL|URL кодек|Códec URL",
            "HTML 实体|HTML Entities|HTML 實體|HTML 実体参照|HTML 엔티티|Entités HTML|HTML-сущности|Entidades HTML",
            "Hex 与字符串|Hex ↔ String|Hex 與字串|Hex と文字列|Hex ↔ 문자열|Hex ↔ texte|Hex ↔ строка|Hex ↔ texto",
            "JWT 查看器|JWT Viewer|JWT 檢視器|JWT ビューア|JWT 뷰어|Visionneuse JWT|Просмотр JWT|Visor JWT",
            "时间戳转换|Timestamp|時間戳轉換|タイムスタンプ|타임스탬프|Horodatage|Метка времени|Marca de tiempo",
            "UUID 生成器|UUID Gen|UUID 產生器|UUID 生成|UUID 생성|Générateur UUID|Генератор UUID|Generador UUID",
            "随机密码|Password Gen|隨機密碼|パスワード生成|비밀번호 생성|Mot de passe|Генератор пароля|Contraseña",
            "哈希工具箱|Hash Toolbox|雜湊工具箱|ハッシュ道具箱|해시 도구함|Boîte à hash|Хеш-набор|Caja de hash",
            "文件校验器|File Checksum|檔案校驗器|ファイル検証|파일 검증|Somme de contrôle|Контрольная сумма|Suma de control",
            "对称加密|Symmetric Crypto|對稱加密|共通鍵暗号|대칭 암호|Chiffrement symétrique|Симметр. шифр|Cifrado simétrico",
            "摩斯与盲文|Morse & Braille|摩斯與盲文|モールスと点字|모스·점자|Morse & braille|Морзе и Брайль|Morse y braille",
            "条形码生成|Barcode Gen|條碼產生器|バーコード生成|바코드 생성|Code-barres|Штрихкод|Código de barras",
            "二维码识别|QR Scan|二維碼識別|QR 読み取り|QR 인식|Lecture QR|QR-скан|Escanear QR",
            "字符编码侦探|Charset Detective|字元編碼偵探|文字コード探偵|문자셋 탐정|Détective encodage|Детектив кодировки|Detective de codificación",
            "图片压缩|Image Compress|圖片壓縮|画像圧縮|이미지 압축|Compresser image|Сжатие фото|Comprimir imagen",
            "尺寸批量改|Resize Image|尺寸批次改|サイズ変更|크기 변경|Redimensionner|Изменить размер|Cambiar tamaño",
            "九宫格切图|9-Grid Cut|九宮格切圖|9分割|9분할 자르기|Découpe 9|Нарезка 9|Corte 9",
            "长图拼接|Image Stitch|長圖拼接|画像つなぎ|이미지 이어붙이기|Assemblage|Склейка|Unir imágenes",
            "水印工具|Watermark|水印工具|透かし|워터마크|Filigrane|Водяной знак|Marca de agua",
            "图片裁剪|Crop Image|圖片裁剪|画像切り抜き|이미지 자르기|Rogner image|Обрезка фото|Recortar imagen",
            "旋转翻转|Rotate & Flip|旋轉翻轉|回転・反転|회전·반전|Rotation & miroir|Поворот и отражение|Girar y voltear",
            "格式转换|Image Format|格式轉換|形式変換|형식 변환|Format image|Формат фото|Formato imagen",
            "取色器|Color Picker|取色器|スポイト|색 추출|Pipette|Пипетка|Cuentagotas",
            "配色方案|Palette|配色方案|配色パレット|배색 팔레트|Palette|Палитра|Paleta",
            "渐变生成|Gradient|漸變生成|グラデーション|그라데이션|Dégradé|Градиент|Degradado",
            "对比度检查|Contrast Check|對比度檢查|コントラスト検査|대비 검사|Contraste|Контраст|Contraste",
            "色盲模拟|Color Blindness|色盲模擬|色覚シミュレーション|색약 시뮬|Daltonisme|Дальтонизм|Daltonismo",
            "图片信息|Image Info|圖片資訊|画像情報|이미지 정보|Infos image|Инфо о фото|Info de imagen",
            "像素画板|Pixel Canvas|像素畫板|ドット絵キャンバス|픽셀 캔버스|Toile pixel|Пиксель-холст|Lienzo pixel",
            "文件指纹|File Fingerprint|檔案指紋|ファイル指紋|파일 지문|Empreinte fichier|Отпечаток файла|Huella de archivo",
            "批量重命名|Batch Rename|批次重新命名|一括リネーム|일괄 이름변경|Renommage en lot|Пакетное переименование|Renombrar en lote",
            "文件分类器|File Classifier|檔案分類器|ファイル分類|파일 분류|Classement fichiers|Сортировка файлов|Clasificador",
            "大文件查找|Big File Finder|大檔案查找|大きいファイル|큰 파일 찾기|Gros fichiers|Большие файлы|Archivos grandes",
            "重复文件查找|Duplicate Finder|重複檔案查找|重複ファイル|중복 파일|Doublons|Дубликаты|Duplicados",
            "空文件夹清理|Empty Folders|空資料夾清理|空フォルダ|빈 폴더|Dossiers vides|Пустые папки|Carpetas vacías",
            "文本合并拆分|Text Split|文字合併拆分|テキスト分割|텍스트 분할|Découpe texte|Разбивка текста|Dividir texto",
            "CSV 查看器|CSV Viewer|CSV 檢視器|CSV ビューア|CSV 뷰어|Visionneuse CSV|Просмотр CSV|Visor CSV",
            "PDF 工具箱|PDF Toolbox|PDF 工具箱|PDF 道具箱|PDF 도구함|Boîte PDF|PDF-инструменты|Caja PDF",
            "图片转 PDF|Image → PDF|圖片轉 PDF|画像 → PDF|이미지 → PDF|Image → PDF|Фото → PDF|Imagen → PDF",
            "音频裁剪|Audio Trim|音訊裁剪|音声カット|오디오 자르기|Couper audio|Обрезка аудио|Recortar audio",
            "音频变速变调|Audio Pitch/Speed|音訊變速變調|速度・音程|속도·음정|Vitesse & tonalité|Скорость и тон|Velocidad y tono",
            "录音转文字稿|Audio → Script|錄音轉文字稿|音声→台本|녹음→대본|Audio → texte|Аудио → текст|Audio → texto",
            "视频抽帧|Video Frames|影片抽格|動画フレーム|영상 프레임|Images vidéo|Кадры видео|Fotogramas",
            "压缩包预览|Archive Peek|壓縮檔預覽|書庫の中身|압축 미리보기|Aperçu archive|Просмотр архива|Ver archivo",
            "日期计算|Date Calc|日期計算|日付計算|날짜 계산|Calcul date|Расчёт дат|Cálculo de fechas",
            "倒数日|Countdown Days|倒數日|カウントダウン|디데이|Compte à rebours|Обратный отсчёт|Cuenta atrás",
            "番茄钟|Pomodoro|番茄鐘|ポモドーロ|뽀모도로|Pomodoro|Помодоро|Pomodoro",
            "习惯打卡|Habit Tracker|習慣打卡|習慣トラッカー|습관 체크|Suivi d'habitudes|Трекер привычек|Hábitos",
            "世界时钟|World Clock|世界時鐘|世界時計|세계 시계|Horloge mondiale|Мировые часы|Reloj mundial",
            "时区换算|Time Zone|時區換算|時差変換|시간대 변환|Fuseaux horaires|Часовые пояса|Zonas horarias",
            "农历查询|Lunar & Terms|農曆查詢|旧暦と節気|음력·절기|Calendrier lunaire|Лунный календарь|Calendario lunar",
            "生日提醒|Birthday|生日提醒|誕生日|생일 알림|Anniversaire|День рождения|Cumpleaños",
            "工时计算|Work Hours|工時計算|労働時間|근무 시간|Heures de travail|Рабочие часы|Horas de trabajo",
            "排班表|Shift Plan|排班表|シフト表|교대 근무표|Planning shifts|График смен|Turnos",
            "闹钟组|Alarm Plan|鬧鐘組|アラーム計画|알람 계획|Plan d'alarmes|План будильников|Plan de alarmas",
            "间隔计时|Interval Timer|間隔計時|インターバル|인터벌 타이머|Minuteur d'intervalles|Интервальный таймер|Temporizador",
            "年龄计算|Age Calc|年齡計算|年齢計算|나이 계산|Calcul d'âge|Расчёт возраста|Calcular edad",
            "周数看板|Week Board|週數看板|週番ボード|주차 보드|Tableau semaines|Недели года|Semanas",
            "时间账本|Time Ledger|時間帳本|時間の家計簿|시간 가계부|Journal du temps|Учёт времени|Registro de tiempo",
            "卡路里查询|Calories|卡路里查詢|カロリー検索|칼로리 조회|Calories|Калории|Calorías",
            "三大营养素|Macros|三大營養素|三大栄養素|3대 영양소|Macronutriments|БЖУ|Macronutrientes",
            "饮水提醒|Water Goal|飲水提醒|水分目標|물 목표|Objectif eau|Норма воды|Meta de agua",
            "步数与配速|Pace|步數與配速|ペース計算|페이스 계산|Allure|Темп|Ritmo",
            "心率区间|HR Zones|心率區間|心拍ゾーン|심박 구간|Zones cardiaques|Пульсовые зоны|Zonas de pulso",
            "BMI 与体脂|BMI|BMI 與體脂|BMI と体脂肪|BMI·체지방|IMC|ИМТ|IMC",
            "用药提醒|Med Reminder|用藥提醒|服薬リマインド|복약 알림|Rappel médicaments|Напоминание о лекарствах|Recordatorio de medicina",
            "体温血压记录|Vitals Log|體溫血壓記錄|体温血圧記録|체온·혈압 기록|Suivi tension|Дневник давления|Registro de signos",
            "生理期记录|Cycle Log|生理期記錄|生理記録|생리 기록|Cycle menstruel|Цикл|Ciclo menstrual",
            "睡眠记录|Sleep Log|睡眠記錄|睡眠記録|수면 기록|Suivi sommeil|Дневник сна|Registro de sueño",
            "菜谱换算|Recipe Scale|菜譜換算|レシピ換算|레시피 환산|Échelle recette|Пересчёт рецепта|Escalar receta",
            "咖啡因计算|Caffeine|咖啡因計算|カフェイン計算|카페인 계산|Caféine|Кофеин|Cafeína",
            "酒精度数|Alcohol|酒精度數|アルコール度数|알코올 도수|Alcoolémie|Алкоголь|Alcohol",
            "尺寸对照|Size Chart|尺寸對照|サイズ早見表|사이즈 표|Guide des tailles|Таблица размеров|Tabla de tallas",
            "证件照规格|ID Photo Specs|證件照規格|証明写真サイズ|증명사진 규격|Photo d'identité|Фото на документы|Foto carnet",
            "JSON 格式化|JSON Format|JSON 格式化|JSON 整形|JSON 정리|Format JSON|JSON формат|Formato JSON",
            "YAML ↔ JSON|YAML ↔ JSON|YAML ↔ JSON|YAML ↔ JSON|YAML ↔ JSON|YAML ↔ JSON|YAML ↔ JSON|YAML ↔ JSON",
            "XML 格式化|XML Format|XML 格式化|XML 整形|XML 정리|Format XML|XML формат|Formato XML",
            "SQL 美化|SQL Beautify|SQL 美化|SQL 整形|SQL 정리|Embellir SQL|Формат SQL|Embellecer SQL",
            "Cron 解析|Cron Parser|Cron 解析|Cron 解析|Cron 해석|Analyse Cron|Разбор Cron|Analizar Cron",
            "正则速查|Regex Cheat|正則速查|正規表現早見|정규식 치트|Aide regex|Шпаргалка regex|Chuleta regex",
            "HTTP 报文解析|HTTP Parser|HTTP 報文解析|HTTP 解析|HTTP 파싱|Analyse HTTP|Разбор HTTP|Analizar HTTP",
            "UA 解析|UA Parser|UA 解析|UA 解析|UA 분석|Analyse UA|Разбор UA|Analizar UA",
            "MIME 类型表|MIME Table|MIME 類型表|MIME 一覧|MIME 표|Table MIME|Таблица MIME|Tabla MIME",
            "端口速查|Port Table|埠號速查|ポート一覧|포트 표|Table des ports|Таблица портов|Tabla de puertos",
            "Git 命令小抄|Git Cheat|Git 指令小抄|Git 早見表|Git 치트시트|Aide Git|Шпаргалка Git|Chuleta Git",
            "命名规范器|Naming Case|命名規範器|命名変換|명명 규칙|Convention de nommage|Именование|Convención de nombres",
            "颜色代码转换|Color Code|顏色代碼轉換|カラーコード変換|색상 코드 변환|Code couleur|Код цвета|Código de color",
            "Diff 文本对比|Diff Compare|Diff 文字對比|Diff 比較|Diff 비교|Comparer diff|Сравнение diff|Comparar diff",
            "假数据生成|Fake Data|假資料生成|ダミーデータ|가짜 데이터|Fausses données|Фейковые данные|Datos falsos",
            "表格计算器|Table Calc|表格計算器|表計算|표 계산기|Calcul tableau|Табличный расчёт|Calculadora de tabla",
            "交叉统计|Cross Tab|交叉統計|クロス集計|교차 집계|Tableau croisé|Перекрёстный анализ|Tabla cruzada",
            "抽样工具|Sampling|抽樣工具|サンプリング|표본 추출|Échantillonnage|Выборка|Muestreo",
            "正态分布|Normal Dist|常態分布|正規分布|정규분포|Loi normale|Норм. распределение|Distribución normal",
            "假设检验|Hypothesis Test|假設檢驗|仮説検定|가설 검정|Test d'hypothèse|Проверка гипотез|Contraste de hipótesis",
            "相关系数|Correlation|相關係數|相関係数|상관계수|Corrélation|Корреляция|Correlación",
            "回归拟合|Regression|迴歸擬合|回帰分析|회귀 분석|Régression|Регрессия|Regresión",
            "增长曲线|Growth Curve|增長曲線|成長曲線|성장 곡선|Courbe de croissance|Кривая роста|Curva de crecimiento",
            "数据清洗|Data Clean|資料清洗|データクリーニング|데이터 정리|Nettoyage données|Очистка данных|Limpieza de datos",
            "编码映射|Encode Map|編碼映射|コード対応表|인코딩 매핑|Table d'encodage|Таблица кодировки|Mapa de códigos",
            "直方图|Histogram|直方圖|ヒストグラム|히스토그램|Histogramme|Гистограмма|Histograma",
            "抽奖转盘|Lottery Wheel|抽獎轉盤|抽選ルーレット|추첨 룰렛|Roue de loterie|Розыгрыш|Ruleta",
            "随机分组|Random Groups|隨機分組|ランダム分け|랜덤 조 나누기|Groupes aléatoires|Случайные группы|Grupos aleatorios",
            "名单轮值|Roster|名單輪值|当番表|순번표|Tableau de service|График дежурств|Turnos de lista",
            "数据脱敏|Mask Data|資料脫敏|データマスキング|데이터 마스킹|Masquage données|Маскировка данных|Enmascarar datos",
            "摸鱼日历|Slack Calendar|摸魚日曆|サボりカレンダー|딴짓 달력|Calendrier détente|Календарь отдыха|Calendario relax",
            "今天吃什么|What to Eat|今天吃什麼|今日のごはん|오늘 뭐 먹지|Quoi manger|Что поесть|Qué comer",
            "名字生成器|Name Gen|名字產生器|ネーム生成|이름 생성|Générateur de noms|Генератор имён|Generador de nombres",
            "起名评分|Name Score|起名評分|名前スコア|이름 점수|Score de nom|Оценка имени|Puntuar nombre",
            "每日一签|Daily Card|每日一籤|今日の一言|오늘의 카드|Carte du jour|Карта дня|Carta del día",
            "冷笑话库|Jokes|冷笑話庫|ジョーク集|아재 개그|Blagues|Шутки|Chistes",
            "骰子与抽牌|Dice & Cards|骰子與抽牌|サイコロとカード|주사위·카드|Dés & cartes|Кости и карты|Dados y cartas",
            "便签墙|Note Wall|便籤牆|付箋ボード|메모 보드|Mur de notes|Стена заметок|Muro de notas",
            "手绘板|Sketch Pad|手繪板|お絵かきボード|스케치 보드|Carnet croquis|Скетчпад|Bloc de dibujo",
            "像素头像|Pixel Avatar|像素頭像|ドットアイコン|픽셀 아바타|Avatar pixel|Пиксель-аватар|Avatar pixel",
            "弹幕生成|Danmaku Text|彈幕生成|弾幕テキスト|탄막 텍스트|Texte danmaku|Текст данмаку|Texto danmaku",
            "打字测速|Typing Test|打字測速|タイピング速度|타자 속도|Test de frappe|Скорость печати|Test de escritura",
            "反应力测试|Reaction Test|反應力測試|反射神経テスト|반응 속도|Test de réaction|Тест реакции|Test de reacción",
            "专注白噪音|Focus Noise|專注白噪音|集中ホワイトノイズ|집중 백색소음|Bruit blanc|Белый шум|Ruido blanco",
            "情绪日记|Mood Diary|情緒日記|気分日記|감정 일기|Journal d'humeur|Дневник настроения|Diario de ánimo",
            "视频去水印|Video Watermark Remover|影片去浮水印|動画の透かし除去|동영상 워터마크 제거|Retirer le filigrane|Убрать водяной знак|Quitar marca de agua|裁掉带水印的边缘，或把水印区打灰，本地重新编码导出|Crop the watermark edge or mask the area, re-encoded offline|裁掉帶浮水印的邊緣，或把水印區打灰，本機重新編碼匯出|透かしの縁を切るか塗りつぶして再エンコード|워터마크 가장자리를 자르거나 가려서 다시 인코딩|Rogner le bord ou masquer la zone, réencodage local|Обрезать край или замазать область, локальное перекодирование|Recortar el borde o tapar la zona, recodificado local",
    };

    static final String[] CATS = {
            "换算与算术|Convert & Math|換算與算術|換算と計算|변환·계산|Conversion & maths|Переводы и счёт|Conversión y cálculo",
            "文本处理|Text Tools|文字處理|テキスト処理|텍스트 처리|Outils texte|Текст|Herramientas de texto",
            "编码与安全|Codec & Security|編碼與安全|符号化と安全|인코딩·보안|Codage & sécurité|Кодирование|Códigos y seguridad",
            "图片与色彩|Image & Color|圖片與色彩|画像と色彩|이미지·색|Image & couleur|Фото и цвет|Imagen y color",
            "文件管理|Files|檔案管理|ファイル管理|파일 관리|Fichiers|Файлы|Archivos",
            "时间|Time|時間|時間|시간|Temps|Время|Tiempo",
            "健康与生活|Health & Life|健康與生活|健康と生活|건강·생활|Santé & vie|Здоровье и быт|Salud y vida",
            "开发小工具|Dev Tools|開發小工具|開発ツール|개발 도구|Outils dev|Для разработчиков|Herramientas dev",
            "数据统计|Data & Stats|數據統計|データ統計|데이터 통계|Données & stats|Данные и статистика|Datos y estadística",
            "随手玩|Just for Fun|隨手玩|ちょい遊び|소소한 재미|Pour le fun|Для fun|Para divertirse"
    };

    /** 每个工具自己的输入框名称（zh~en~zh-TW~ja~ko~fr~ru~es） */
    static final String[] FLD = {
            "sci#算式~Expression~算式~式~수식~Expression~Выражение~Expresión",
            "base#数值~Value~數值~値~값~Valeur~Значение~Valor|原进制~Source base~原進制~元の基数~원래 진수~Base source~Исходная база~Base origen|目标进制~Target base~目標進制~変換後の基数~목표 진수~Base cible~Целевая база~Base destino",
            "bignum#算式~Expression~算式~式~수식~Expression~Выражение~Expresión",
            "fraction#分数算式~Fraction~分數算式~分数式~분수식~Fraction~Дробь~Fracción",
            "percent#总数~Total~總數~合計~총계~Total~Всего~Total|百分比~Percent~百分比~パーセント~백분율~Pourcentage~Процент~Porcentaje",
            "unit#类别~Category~類別~種類~종류~Catégorie~Категория~Categoría|数值~Value~數值~値~값~Valeur~Значение~Valor|单位~Unit~單位~単位~단위~Unité~Единица~Unidad",
            "currency#金额~Amount~金額~金額~금액~Montant~Сумма~Importe|汇率~Rate~匯率~レート~환율~Taux~Курс~Tasa",
            "fuel#里程 (km)~Distance (km)~里程 (km)~距離 (km)~주행거리 (km)~Distance (km)~Пробег (км)~Distancia (km)|加油量 (L)~Fuel (L)~加油量 (L)~給油量 (L)~주유량 (L)~Carburant (L)~Топливо (л)~Combustible (L)",
            "loan#贷款金额~Loan amount~貸款金額~借入額~대출 금액~Montant du prêt~Сумма кредита~Importe del préstamo|年限 (年)~Term (years)~年限 (年)~期間 (年)~기간 (년)~Durée (ans)~Срок (лет)~Plazo (años)|年利率 (%)~Annual rate (%)~年利率 (%)~年利 (%)~연이율 (%)~Taux annuel (%)~Годовая ставка (%)~Tasa anual (%)",
            "compound#本金~Principal~本金~元本~원금~Capital~Основная сумма~Capital|每月定投~Monthly add~每月定投~毎月積立~매월 적립~Versement mensuel~Ежемесячно~Aporte mensual|年数~Years~年數~年数~연수~Années~Лет~Años|年利率 (%)~Annual rate (%)~年利率 (%)~年利 (%)~연이율 (%)~Taux annuel (%)~Годовая ставка (%)~Tasa anual (%)",
            "tip#账单金额~Bill~帳單金額~請求額~청구 금액~Addition~Счёт~Cuenta|人数~People~人數~人数~인원~Personnes~Человек~Personas|小费 (%)~Tip (%)~小費 (%)~チップ (%)~팁 (%)~Pourboire (%)~Чаевые (%)~Propina (%)",
            "discount#原价~Price~原價~定価~정가~Prix~Цена~Precio|折扣 (%)~Discount (%)~折扣 (%)~割引 (%)~할인 (%)~Remise (%)~Скидка (%)~Descuento (%)|优惠券~Coupon~優惠券~クーポン~쿠폰~Coupon~Купон~Cupón",
            "geometry#边 a~Side a~邊 a~辺 a~변 a~Côté a~Сторона a~Lado a|边 b~Side b~邊 b~辺 b~변 b~Côté b~Сторона b~Lado b|边 c~Side c~邊 c~辺 c~변 c~Côté c~Сторона c~Lado c",
            "matrix#矩阵 A~Matrix A~矩陣 A~行列 A~행렬 A~Matrice A~Матрица A~Matriz A|矩阵 B~Matrix B~矩陣 B~行列 B~행렬 B~Matrice B~Матрица B~Matriz B",
            "stats#数据 (逗号分隔)~Data (comma separated)~資料 (逗號分隔)~データ (カンマ区切り)~데이터 (쉼표 구분)~Données (séparées par virgule)~Данные (через запятую)~Datos (separados por coma)",
            "wc#文稿内容~Transcript text~文稿內容~書き起こし内容~받아쓰기 내용~Texte transcrit~Текст расшифровки~Texto transcrito",
            "case#文本~Text~文字~テキスト~텍스트~Texte~Текст~Texto|模式~Mode~模式~モード~모드~Mode~Режим~Modo",
            "lineops#文本~Text~文字~テキスト~텍스트~Texte~Текст~Texto|操作~Action~操作~操作~동작~Action~Действие~Acción",
            "regex#正则表达式~Pattern~正規表達式~正規表現~정규식~Motif~Шаблон~Patrón|测试文本~Test text~測試文字~テスト文字列~테스트 문자열~Texte de test~Тестовый текст~Texto de prueba",
            "lorem#段数~Paragraphs~段數~段落数~문단 수~Paragraphes~Абзацев~Párrafos|类型~Type~類型~種類~유형~Type~Тип~Tipo",
            "encnote#密码~Password~密碼~パスワード~비밀번호~Mot de passe~Пароль~Contraseña|内容~Content~內容~内容~내용~Contenu~Содержимое~Contenido",
            "basefam#文本~Text~文字~テキスト~텍스트~Texte~Текст~Texto|编码 (64/32/16)~Encoding (64/32/16)~編碼 (64/32/16)~エンコード (64/32/16)~인코딩 (64/32/16)~Encodage (64/32/16)~Кодировка (64/32/16)~Codificación (64/32/16)",
            "urlcode#文本~Text~文字~テキスト~텍스트~Texte~Текст~Texto|模式~Mode~模式~モード~모드~Mode~Режим~Modo",
            "htmlent#文本~Text~文字~テキスト~텍스트~Texte~Текст~Texto|模式~Mode~模式~モード~모드~Mode~Режим~Modo",
            "hexstr#Hex 字符串~Hex string~Hex 字串~Hex 文字列~Hex 문자열~Chaîne hex~Hex-строка~Cadena hex|模式~Mode~模式~モード~모드~Mode~Режим~Modo",
            "timestamp#时间戳或日期~Timestamp or date~時間戳或日期~タイムスタンプか日付~타임스탬프 또는 날짜~Horodatage ou date~Время или дата~Marca o fecha",
            "uuid#数量~Count~數量~個数~개수~Nombre~Количество~Cantidad",
            "pwd#长度~Length~長度~長さ~길이~Longueur~Длина~Longitud|符号 (0/1)~Symbols (0/1)~符號 (0/1)~記号 (0/1)~기호 (0/1)~Symboles (0/1)~Символы (0/1)~Símbolos (0/1)",
            "hash#文本~Text~文字~テキスト~텍스트~Texte~Текст~Texto|算法~Algorithm~演算法~アルゴリズム~알고리즘~Algorithme~Алгоритм~Algoritmo",
            "filehash#算法~Algorithm~演算法~アルゴリズム~알고리즘~Algorithme~Алгоритм~Algoritmo",
            "aes#文本~Text~文字~テキスト~텍스트~Texte~Текст~Texto|密码~Password~密碼~パスワード~비밀번호~Mot de passe~Пароль~Contraseña|模式~Mode~模式~モード~모드~Mode~Режим~Modo",
            "morse#文本~Text~文字~テキスト~텍스트~Texte~Текст~Texto|模式~Mode~模式~モード~모드~Mode~Режим~Modo",
            "barcode#条码内容~Barcode data~條碼內容~バーコード内容~바코드 내용~Données du code-barres~Данные штрихкода~Datos del código",
            "imgcompress#质量 (%)~Quality (%)~品質 (%)~画質 (%)~품질 (%)~Qualité (%)~Качество (%)~Calidad (%)",
            "imgresize#宽度 (px)~Width (px)~寬度 (px)~幅 (px)~너비 (px)~Largeur (px)~Ширина (px)~Ancho (px)",
            "watermark#水印文字~Watermark text~浮水印文字~透かし文字~워터마크 문구~Texte du filigrane~Текст водяного знака~Texto de marca",
            "imgcrop#宽比~Width ratio~寬比~横比~가로 비율~Ratio largeur~Доля ширины~Proporción ancho|高比~Height ratio~高比~縦比~세로 비율~Ratio hauteur~Доля высоты~Proporción alto",
            "imrotate#角度~Angle~角度~角度~각도~Angle~Угол~Ángulo",
            "imgformat#目标格式~Target format~目標格式~出力形式~대상 형식~Format cible~Формат~Formato",
            "palette#主色~Base color~主色~ベース色~기준색~Couleur de base~Основной цвет~Color base",
            "gradient#起始色~Start color~起始色~開始色~시작색~Couleur de départ~Начальный цвет~Color inicial|结束色~End color~結束色~終了色~끝색~Couleur de fin~Конечный цвет~Color final|层数~Steps~層數~段階数~단계 수~Étapes~Шагов~Pasos",
            "contrast#文字色~Text color~文字色~文字色~글자색~Couleur du texte~Цвет текста~Color del texto|背景色~Background~背景色~背景色~배경색~Fond~Фон~Fondo",
            "colorblind#颜色值~Color~顏色值~色の値~색상 값~Couleur~Цвет~Color|类型~Type~類型~種類~유형~Type~Тип~Tipo",
            "rename#原名示例~Sample name~原名範例~元の名前の例~원래 이름 예시~Exemple de nom~Пример имени~Nombre de ejemplo|新名模板~New pattern~新名範本~新しい名前の型~새 이름 패턴~Modèle de nom~Шаблон имени~Patrón de nombre",
            "audiotrim#起始 (秒)~Start (s)~起始 (秒)~開始 (秒)~시작 (초)~Début (s)~Начало (с)~Inicio (s)|结束 (秒)~End (s)~結束 (秒)~終了 (秒)~끝 (초)~Fin (s)~Конец (с)~Fin (s)",
            "audiospeed#倍速~Speed~倍速~倍速~배속~Vitesse~Скорость~Velocidad",
            "transcript#文稿内容~Transcript text~文稿內容~書き起こし内容~받아쓰기 내용~Texte transcrit~Текст расшифровки~Texto transcrito",
            "vframes#每秒帧数~Frames/sec~每秒影格數~毎秒フレーム~초당 프레임~Images/s~Кадров/с~Cuadros/s",
            "datecalc#开始日期~Start date~開始日期~開始日~시작일~Date de début~Дата начала~Fecha inicio|结束日期~End date~結束日期~終了日~종료일~Date de fin~Дата конца~Fecha fin",
            "countdown#目标日期~Target date~目標日期~目標日~목표일~Date cible~Целевая дата~Fecha objetivo",
            "tzconv#时间~Time~時間~時刻~시간~Heure~Время~Hora|城市~City~城市~都市~도시~Ville~Город~Ciudad",
            "lunar#日期~Date~日期~日付~날짜~Date~Дата~Fecha",
            "birthday#出生日期~Birth date~出生日期~生年月日~생년월일~Date de naissance~Дата рождения~Fecha de nacimiento",
            "workhours#上班时间~Start time~上班時間~出勤時刻~출근 시간~Heure d'arrivée~Начало работы~Hora de entrada|下班时间~End time~下班時間~退勤時刻~퇴근 시간~Heure de départ~Конец работы~Hora de salida",
            "shift#天数~Days~天數~日数~일수~Jours~Дней~Días|班次序列~Shift pattern~班次序列~シフト並び~근무 패턴~Cycle de shifts~Смены~Turnos",
            "alarms#闹钟时间~Alarms~鬧鐘時間~アラーム時刻~알람 시간~Alarmes~Будильники~Alarmas",
            "interval#准备 (秒)~Prep (s)~準備 (秒)~準備 (秒)~준비 (초)~Prépa (s)~Подготовка (с)~Preparación (s)|运动 (秒)~Work (s)~運動 (秒)~運動 (秒)~운동 (초)~Effort (s)~Работа (с)~Trabajo (s)|组数~Rounds~組數~セット数~세트 수~Séries~Подходы~Series",
            "age#出生日期~Birth date~出生日期~生年月日~생년월일~Date de naissance~Дата рождения~Fecha de nacimiento",
            "weeknum#日期~Date~日期~日付~날짜~Date~Дата~Fecha",
            "calorie#食物~Food~食物~食品~음식~Aliment~Еда~Alimento|克数 (g)~Grams (g)~克數 (g)~グラム (g)~그램 (g)~Grammes (g)~Граммы (г)~Gramos (g)",
            "macros#总热量 (kcal)~Total kcal~總熱量 (kcal)~合計カロリー (kcal)~총 칼로리 (kcal)~Calories totales~Всего ккал~Calorías totales|目标~Goal~目標~目標~목표~Objectif~Цель~Objetivo",
            "water#体重 (kg)~Weight (kg)~體重 (kg)~体重 (kg)~체중 (kg)~Poids (kg)~Вес (кг)~Peso (kg)|已喝 (ml)~Drank (ml)~已喝 (ml)~飲んだ量 (ml)~마신 양 (ml)~Bu (ml)~Выпито (мл)~Bebido (ml)",
            "pace#里程 (km)~Distance (km)~里程 (km)~距離 (km)~주행거리 (km)~Distance (km)~Пробег (км)~Distancia (km)|时间 (分钟)~Minutes~時間 (分鐘)~時間 (分)~시간 (분)~Minutes~Минуты~Minutos",
            "hrzones#年龄~Age~年齡~年齢~나이~Âge~Возраст~Edad",
            "bmi#身高 (cm)~Height (cm)~身高 (cm)~身長 (cm)~키 (cm)~Taille (cm)~Рост (см)~Altura (cm)|体重 (kg)~Weight (kg)~體重 (kg)~体重 (kg)~체중 (kg)~Poids (kg)~Вес (кг)~Peso (kg)",
            "recipe#菜名~Dish~菜名~料理名~요리명~Plat~Блюдо~Plato|几人份~Servings~幾人份~何人分~인분~Portions~Порций~Porciones|原几人份~Original servings~原幾人份~元の人数分~원래 인분~Portions d'origine~Исходных порций~Porciones originales",
            "caffeine#饮品~Drink~飲品~飲み物~음료~Boisson~Напиток~Bebida|毫升 (ml)~Volume (ml)~毫升 (ml)~量 (ml)~용량 (ml)~Volume (ml)~Объём (мл)~Volumen (ml)",
            "alcohol#毫升 (ml)~Volume (ml)~毫升 (ml)~量 (ml)~용량 (ml)~Volume (ml)~Объём (мл)~Volumen (ml)|酒精度 (%)~ABV (%)~酒精度 (%)~度数 (%)~도수 (%)~Alcool (%)~Крепость (%)~Graduación (%)|体重 (kg)~Weight (kg)~體重 (kg)~体重 (kg)~체중 (kg)~Poids (kg)~Вес (кг)~Peso (kg)",
            "cron#Cron 表达式~Cron expression~Cron 表達式~Cron 式~Cron 식~Expression cron~Cron-выражение~Expresión cron",
            "ua#UA 字符串~User-Agent~UA 字串~UA 文字列~UA 문자열~Chaîne UA~UA-строка~Cadena UA",
            "naming#文本~Text~文字~テキスト~텍스트~Texte~Текст~Texto|命名风格~Style~命名風格~命名規則~명명 규칙~Style~Стиль~Estilo",
            "colorcode#颜色值~Color~顏色值~色の値~색상 값~Couleur~Цвет~Color",
            "fake#数量~Count~數量~個数~개수~Nombre~Количество~Cantidad|类型~Type~類型~種類~유형~Type~Тип~Tipo",
            "tablecalc#表格数据~Table data~表格資料~表データ~표 데이터~Données du tableau~Данные таблицы~Datos de tabla",
            "crosstab#行标签~Row labels~行標籤~行ラベル~행 라벨~Étiquettes de ligne~Метки строк~Etiquetas de fila|列标签~Column labels~欄標籤~列ラベル~열 라벨~Étiquettes de colonne~Метки столбцов~Etiquetas de columna",
            "sampling#数据 (逗号分隔)~Data (comma separated)~資料 (逗號分隔)~データ (カンマ区切り)~데이터 (쉼표 구분)~Données (séparées par virgule)~Данные (через запятую)~Datos (separados por coma)|抽取数~Sample size~抽取數~抽出数~추출 수~Taille d'échantillon~Объём выборки~Tamaño de muestra",
            "normal#均值~Mean~平均值~平均~평균~Moyenne~Среднее~Media|标准差~Std dev~標準差~標準偏差~표준편차~Écart-type~Отклонение~Desviación|置信 (%)~Confidence (%)~信賴 (%)~信頼 (%)~신뢰 (%)~Confiance (%)~Доверие (%)~Confianza (%)",
            "ttest#样本 A~Sample A~樣本 A~標本 A~표본 A~Échantillon A~Выборка A~Muestra A|样本 B~Sample B~樣本 B~標本 B~표본 B~Échantillon B~Выборка B~Muestra B",
            "corr#序列 X~Series X~序列 X~系列 X~시리즈 X~Série X~Ряд X~Serie X|序列 Y~Series Y~序列 Y~系列 Y~시리즈 Y~Série Y~Ряд Y~Serie Y",
            "regress#X 值~X values~X 值~X 値~X 값~Valeurs X~Значения X~Valores X|Y 值~Y values~Y 值~Y 値~Y 값~Valeurs Y~Значения Y~Valores Y",
            "growth#数据序列~Data series~資料序列~データ系列~데이터 계열~Série de données~Ряд данных~Serie de datos",
            "dummy#类别列~Categories~類別欄~カテゴリ列~범주 열~Catégories~Категории~Categorías",
            "hist#数据 (逗号分隔)~Data (comma separated)~資料 (逗號分隔)~データ (カンマ区切り)~데이터 (쉼표 구분)~Données (séparées par virgule)~Данные (через запятую)~Datos (separados por coma)|分组数~Bins~分組數~区間数~구간 수~Classes~Интервалы~Intervalos",
            "lottery#参与者~Participants~參與者~参加者~참가자~Participants~Участники~Participantes|抽取数~Sample size~抽取數~抽出数~추출 수~Taille d'échantillon~Объём выборки~Tamaño de muestra",
            "groupshuffle#名单~Names~名單~名簿~명단~Liste~Список~Lista|组数~Rounds~組數~セット数~세트 수~Séries~Подходы~Series",
            "roster#名单~Names~名單~名簿~명단~Liste~Список~Lista|天数~Days~天數~日数~일수~Jours~Дней~Días",
            "eat#食物~Food~食物~食品~음식~Aliment~Еда~Alimento",
            "namegen#类型~Type~類型~種類~유형~Type~Тип~Tipo",
            "namescore#姓名~Name~姓名~名前~이름~Nom~Имя~Nombre",
            "danmaku#弹幕文字~Comment text~彈幕文字~コメント文字~댓글 문구~Texte du commentaire~Текст комментария~Texto del comentario",
            "typing#秒数~Seconds~秒數~秒数~초~Secondes~Секунды~Segundos"
    };

    static final String[] FIELDS = {
            "text|Text|文字|テキスト|텍스트|Texte|Текст|Texto",
            "num|Number|數值|数値|숫자|Nombre|Число|Número",
            "pick|Pick file|選檔|ファイル選択|파일 선택|Choisir un fichier|Выбрать файл|Elegir archivo",
            "date|Date|日期|日付|날짜|Date|Дата|Fecha",
            "unit|Unit|單位|単位|단위|Unité|Единица|Unidad",
            "mode|Mode|模式|モード|모드|Mode|Режим|Modo"
    };

    static final String[] UI = {
            "vid_method|处理方式|Method|處理方式|処理方法|처리 방식|Méthode|Способ|Método",
            "vid_ratio|比例 (%)|Ratio (%)|比例 (%)|割合 (%)|비율 (%)|Ratio (%)|Доля (%)|Proporción (%)",
            "vid_bottom|底部|Bottom|底部|下|하단|Bas|Низ|Abajo",
            "vid_top|顶部|Top|頂部|上|상단|Haut|Верх|Arriba",
            "vid_right|右侧|Right|右側|右|오른쪽|Droite|Справа|Derecha",
            "vid_left|左侧|Left|左側|左|왼쪽|Gauche|Слева|Izquierda",
            "vid_br|右下|Bottom right|右下|右下|우하단|Bas droite|Снизу справа|Abajo dcha.",
            "vid_bl|左下|Bottom left|左下|左下|좌하단|Bas gauche|Снизу слева|Abajo izq.",
            "vid_tl|左上|Top left|左上|左上|좌상단|Haut gauche|Сверху слева|Arriba izq.",
            "vid_tr|右上|Top right|右上|右上|우상단|Haut droite|Сверху справа|Arriba dcha.",
            "vid_tip|全程离线：只处理你选中的这个视频，把带水印的一条边裁掉、或把水印区域打灰，然后重新编码导出。裁掉会让画面变窄，打灰会盖住那块画面。|Offline only: crops the watermark edge or paints a gray block over it, then re-encodes. Cropping narrows the frame; masking covers that area.|全程離線：只處理你選中的這個影片，把帶浮水印的一條邊裁掉，或把水印區域打灰，然後重新編碼匯出。|完全オフライン：選んだ動画の透かし部分を切り落とすか灰色で塗り、再エンコードします。|완전 오프라인: 선택한 동영상의 워터마크 가장자리를 자르거나 회색으로 덮은 뒤 다시 인코딩합니다.|Hors ligne : rogne le bord ou masque la zone, puis réencode.|Офлайн: обрезает край или закрашивает область, затем перекодирует.|Sin conexión: recorta el borde o tapa la zona y recodifica.",
            "generate|生成|Generate|產生|生成|생성|Générer|Создать|Generar",
            "run|运行|Run|執行|実行|실행|Lancer|Запуск|Ejecutar",
            "scan|识别二维码|Scan QR|掃描 QR|QR を読み取る|QR 스캔|Lire le QR|Сканировать QR|Escanear QR",
            "pick|选择文件 / 图片|Pick a file|選擇檔案|ファイルを選ぶ|파일 선택|Choisir un fichier|Выбрать файл|Elegir archivo",
            "search|搜索|Search|搜尋|検索|검색|Rechercher|Поиск|Buscar",
            "empty|这里暂时是空的|Nothing here yet|這裡暫時是空的|ここは空です|아직 비어 있어요|Vide pour l'instant|Пока пусто|Aún vacío",
            "add_item|要加的内容|What to add|要加的內容|追加する内容|추가할 내용|À ajouter|Что добавить|Qué añadir",
            "add|添加|Add|新增|追加|추가|Ajouter|Добавить|Añadir",
            "list_empty|还没有条目，上面加一条试试|No items yet|還沒有項目|まだ項目がありません|항목이 없습니다|Aucun élément|Пока нет записей|Sin elementos",
            "minutes|分钟|Minutes|分鐘|分|분|Minutes|Минуты|Minutos|",
            "start|开始|Start|開始|開始|시작|Démarrer|Старт|Iniciar",
            "pause|暂停|Pause|暫停|一時停止|일시정지|Pause|Пауза|Pausar",
            "reset|重置|Reset|重設|リセット|초기화|Réinitialiser|Сброс|Reiniciar",
            "done|时间到|Time's up|時間到|時間です|시간 종료|Temps écoulé|Время вышло|Tiempo cumplido",
            "undo|撤销|Undo|復原|元に戻す|실행취소|Annuler|Отменить|Deshacer",
            "clear|清空|Clear|清空|クリア|지우기|Effacer|Очистить|Borrar",
            "save|保存|Save|儲存|保存|저장|Enregistrer|Сохранить|Guardar",
            "saved|已保存到相册「Wave」|Saved to gallery|已存到相簿|ギャラリーに保存|갤러리에 저장|Enregistré|Сохранено|Guardado",
            "pick_first|先选一个文件|Pick a file first|先選檔案|先にファイルを|파일을 먼저|Choisissez un fichier|Сначала файл|Elige un archivo",
            "copied|已复制|Copied|已複製|コピーしました|복사됨|Copié|Скопировано|Copiado",
            "no_code|没扫到二维码，换个清晰点的图|No code found|沒掃到 QR|QR が見つかりません|QR을 찾지 못했습니다|Aucun code trouvé|QR не найден|No se encontró código",
            "guess_hint|1 到 100 之间，猜中为止|Guess 1–100|1 到 100 之間|1〜100 で当ててね|1~100 사이|Devinez 1 à 100|Угадайте 1–100|Adivina 1–100",
            "your_guess|你的数字|Your guess|你的數字|予想|숫자 입력|Votre nombre|Ваше число|Tu número",
            "guess|猜|Guess|猜|予想する|맞히기|Deviner|Угадать|Adivinar",
            "win|猜中了 🎉|Got it 🎉|猜中了 🎉|当たり 🎉|정답 🎉|Trouvé 🎉|Угадали 🎉|¡Acertaste! 🎉",
            "low|小了，再大一点|Too low|太小了|小さいよ|작아요|Trop petit|Мало|Muy bajo",
            "high|大了，再小一点|Too high|太大了|大きいよ|커요|Trop grand|Много|Muy alto",
            "type_here|在这里照着打一遍|Type it here|在這裡照打|ここに入力|여기에 입력|Tapez ici|Наберите здесь|Escribe aquí",
            "typing|开始计时，再点一次结束|Timing… tap again|開始計時|計測中…|측정 중…|Chrono lancé|Идёт замер|Cronometrando",
            "typing_result|用时 %.1f 秒 · 每分钟 %.0f 字 · 正确率 %.0f%%|%.1fs · %.0f cpm · %.0f%%|耗時 %.1f 秒 · 每分鐘 %.0f 字 · 正確率 %.0f%%|%.1f 秒 · %.0f 文字/分 · 正解率 %.0f%%|%.1f초 · 분당 %.0f자 · 정확도 %.0f%%|%.1fs · %.0f mpm · %.0f%%|%.1f с · %.0f зн/мин · %.0f%%|%.1fs · %.0f ppm · %.0f%%",
            "tap_start|点我开始|Tap to start|點我開始|タップで開始|탭하여 시작|Touchez|Нажмите|Toca para empezar",
            "wait|等绿色再点|Wait for green|等綠色再點|緑になるまで待って|초록색을 기다려|Attendez le vert|Ждите зелёный|Espera el verde",
            "tap_now|点！|Tap!|點！|タップ！|탭!|Touchez !|Жми!|¡Toca!",
            "reaction_result|反应 %.0f ms|%.0f ms|反應 %.0f ms|%.0f ms|%.0f ms|%.0f ms|%.0f мс|%.0f ms",
            "too_early|太早了，重来|Too early|太早了|早すぎ|너무 빨라요|Trop tôt|Слишком рано|Muy pronto",
            "not_ready|这个工具还在路上|Not available yet|這個工具還在路上|この道具は準備中|준비 중입니다|Bientôt disponible|Скоро|Aún no disponible"
    };

    static String ui(Context c, String key) {
        int i = li(c);
        for (String row : UI) {
            String[] p = row.split("\\|", -1);
            if (p[0].equals(key)) return p[Math.min(i + 1, p.length - 1)];
        }
        return key;
    }

    static String[] langs = {"zh", "en", "zh-TW", "ja", "ko", "fr", "ru", "es"};

    static int li(Context c) {
        String l = LocaleHelper.get(c);
        if (l == null) l = "";
        if (l.isEmpty()) return 0;   // 默认简体中文
        for (int i = 0; i < langs.length; i++) if (langs[i].equals(l)) return i;
        if (l.startsWith("zh")) return l.contains("TW") || l.contains("HK") ? 2 : 0;
        return 1;
    }

    static String name(Context c, int idx) {
        if (idx < 0 || idx >= ROWS.length) return "";
        String[] p = ROWS[idx].split("\\|");
        int i = li(c);
        return p[Math.min(i, p.length - 1)];
    }

    static String catName(Context c, int cat) {
        String[] p = CATS[Math.max(0, Math.min(CATS.length - 1, cat))].split("\\|");
        return p[Math.min(li(c), p.length - 1)];
    }


    /** 取某个工具自己的输入框名称；没有登记则返回 null */
    static String[] labels(Context c, String op) {
        int li = li(c);
        for (String row : FLD) {
            int p = row.indexOf('#');
            if (p <= 0 || !row.substring(0, p).equals(op)) continue;
            String[] fs = row.substring(p + 1).split("\\|");
            String[] out = new String[fs.length];
            for (int i = 0; i < fs.length; i++) {
                String[] ls = fs[i].split("~");
                out[i] = ls[Math.min(li, ls.length - 1)];
            }
            return out;
        }
        return null;
    }

    static String field(Context c, String key) {
        for (String row : FIELDS) {
            String[] p = row.split("\\|");
            if (p[0].equals(key)) return p[Math.min(li(c), p.length - 1)];
        }
        return key;
    }

    static String count() {
        return ROWS.length + " / 151";
    }
}