package com.example.ui.i18n

import android.content.Context
import kotlin.random.Random

data class NotificationStrings(
    val channelRemindersName: String,
    val channelRemindersDesc: String,
    val channelSyncName: String,
    val channelSyncDesc: String,
    val channelApprovalName: String,
    val channelApprovalDesc: String,
    val channelMomentsName: String,
    val channelMomentsDesc: String,
    val reminderTitle: (groupName: String) -> String,
    val reminderActionShare: String,
    val reminderActionOpen: String,
    val approvalTitle: (groupName: String) -> String,
    val approvalBody: (memberName: String, code: String) -> String,
    val commentTitle: (groupName: String) -> String,
    val newVideoLabel: String,
    val newPhotoLabel: String,
    val newMomentActionOpen: String,
    val sampleAuthorName: String,
    val sampleCaption: String,
    val testReminderSent: String,
    val testMomentSent: String,
    val notificationsDenied: String
)

private val DeNotif = NotificationStrings(
    channelRemindersName = "Erinnerungen",
    channelRemindersDesc = "Witzige Erinnerungen für Foto- und Video-Tage.",
    channelSyncName = "Synchronisierung",
    channelSyncDesc = "Hält deine Gruppen im Hintergrund aktuell.",
    channelApprovalName = "Anfragen",
    channelApprovalDesc = "Neue Beitrittsanfragen für deine Gruppen.",
    channelMomentsName = "Neue Momente",
    channelMomentsDesc = "Benachrichtigt dich sofort bei neuen Fotos, Videos und Kommentaren.",
    reminderTitle = { g -> "📸 Zeit für „$g“" },
    reminderActionShare = "Foto teilen",
    reminderActionOpen = "Öffnen",
    approvalTitle = { g -> "Beitrittsanfrage · $g" },
    approvalBody = { m, c -> "$m wartet auf Freigabe · Code $c" },
    commentTitle = { g -> "Kommentar · $g" },
    newVideoLabel = "ein neues Video",
    newPhotoLabel = "ein neues Foto",
    newMomentActionOpen = "Ansehen",
    sampleAuthorName = "Alex",
    sampleCaption = "Kleiner Test-Schnappschuss vom Gipfel!",
    testReminderSent = "Test-Erinnerung gesendet.",
    testMomentSent = "Test-Nachricht für neues Bild gesendet.",
    notificationsDenied = "Benachrichtigungen abgelehnt."
)

private val EnNotif = NotificationStrings(
    channelRemindersName = "Reminders",
    channelRemindersDesc = "Fun reminders for your photo and video days.",
    channelSyncName = "Sync",
    channelSyncDesc = "Keeps your groups up to date in the background.",
    channelApprovalName = "Join requests",
    channelApprovalDesc = "New membership requests for your groups.",
    channelMomentsName = "New moments",
    channelMomentsDesc = "Alerts you right away when new photos, videos or comments arrive.",
    reminderTitle = { g -> "📸 Time for “$g”" },
    reminderActionShare = "Share photo",
    reminderActionOpen = "Open",
    approvalTitle = { g -> "Join request · $g" },
    approvalBody = { m, c -> "$m is waiting for approval · Code $c" },
    commentTitle = { g -> "Comment · $g" },
    newVideoLabel = "a new video",
    newPhotoLabel = "a new photo",
    newMomentActionOpen = "View",
    sampleAuthorName = "Alex",
    sampleCaption = "Quick test snapshot from the summit!",
    testReminderSent = "Test reminder sent.",
    testMomentSent = "Test incoming-photo alert sent.",
    notificationsDenied = "Notifications disabled."
)

fun notificationStringsFor(selected: AppLanguage): NotificationStrings =
    when (resolveEffectiveLanguage(selected)) {
        AppLanguage.DE -> DeNotif
        AppLanguage.EN -> EnNotif
        AppLanguage.ES -> EnNotif.copy(
            channelRemindersName = "Recordatorios",
            channelRemindersDesc = "Recordatorios divertidos para compartir fotos y vídeos.",
            channelSyncName = "Sincronización",
            channelSyncDesc = "Mantiene tus grupos actualizados en segundo plano.",
            channelApprovalName = "Solicitudes",
            channelApprovalDesc = "Nuevas solicitudes para unirse a tus grupos.",
            channelMomentsName = "Nuevos momentos",
            channelMomentsDesc = "Avisa al instante cuando llegan fotos, vídeos o comentarios.",
            reminderTitle = { g -> "📸 Momento en «$g»" },
            reminderActionShare = "Compartir foto",
            reminderActionOpen = "Abrir",
            approvalTitle = { g -> "Solicitud · $g" },
            approvalBody = { m, c -> "$m espera aprobación · Código $c" },
            commentTitle = { g -> "Comentario · $g" },
            newVideoLabel = "un vídeo nuevo",
            newPhotoLabel = "una foto nueva",
            newMomentActionOpen = "Ver",
            sampleCaption = "¡Pequeña foto de prueba desde la cima!",
            testReminderSent = "Recordatorio de prueba enviado.",
            testMomentSent = "Prueba de nuevo momento enviada.",
            notificationsDenied = "Notificaciones desactivadas."
        )
        AppLanguage.FR -> EnNotif.copy(
            channelRemindersName = "Rappels",
            channelRemindersDesc = "Des rappels amusants pour vos jours photo et vidéo.",
            channelSyncName = "Synchronisation",
            channelSyncDesc = "Garde vos groupes à jour en arrière-plan.",
            channelApprovalName = "Demandes",
            channelApprovalDesc = "Nouvelles demandes d'adhésion.",
            channelMomentsName = "Nouveaux moments",
            channelMomentsDesc = "Alerte dès qu'une photo, vidéo ou un commentaire arrive.",
            reminderTitle = { g -> "📸 Moment dans « $g »" },
            reminderActionShare = "Partager",
            reminderActionOpen = "Ouvrir",
            approvalTitle = { g -> "Demande · $g" },
            approvalBody = { m, c -> "$m attend une validation · Code $c" },
            commentTitle = { g -> "Commentaire · $g" },
            newVideoLabel = "une nouvelle vidéo",
            newPhotoLabel = "une nouvelle photo",
            newMomentActionOpen = "Voir",
            sampleCaption = "Petit cliché test depuis le sommet !",
            testReminderSent = "Rappel de test envoyé.",
            testMomentSent = "Alerte photo de test envoyée.",
            notificationsDenied = "Notifications refusées."
        )
        AppLanguage.IT -> EnNotif.copy(
            channelRemindersName = "Promemoria",
            channelRemindersDesc = "Promemoria simpatici per i giorni foto e video.",
            channelSyncName = "Sincronizzazione",
            channelSyncDesc = "Mantiene i gruppi aggiornati in background.",
            channelApprovalName = "Richieste",
            channelApprovalDesc = "Nuove richieste di partecipazione.",
            channelMomentsName = "Nuovi momenti",
            channelMomentsDesc = "Avvisa subito all'arrivo di foto, video o commenti.",
            reminderTitle = { g -> "📸 È ora per «$g»" },
            reminderActionShare = "Condividi foto",
            reminderActionOpen = "Apri",
            approvalTitle = { g -> "Richiesta · $g" },
            approvalBody = { m, c -> "$m attende approvazione · Codice $c" },
            commentTitle = { g -> "Commento · $g" },
            newVideoLabel = "un nuovo video",
            newPhotoLabel = "una nuova foto",
            newMomentActionOpen = "Apri",
            sampleCaption = "Piccolo scatto di prova dalla vetta!",
            testReminderSent = "Promemoria di prova inviato.",
            testMomentSent = "Avviso foto di prova inviato.",
            notificationsDenied = "Notifiche disattivate."
        )
        AppLanguage.PT -> EnNotif.copy(
            channelRemindersName = "Lembretes",
            channelRemindersDesc = "Lembretes divertidos para os dias de foto e vídeo.",
            channelSyncName = "Sincronização",
            channelSyncDesc = "Mantém seus grupos atualizados.",
            channelApprovalName = "Pedidos",
            channelApprovalDesc = "Novos pedidos de entrada.",
            channelMomentsName = "Novos momentos",
            channelMomentsDesc = "Avisa quando chegam novas fotos, vídeos ou comentários.",
            reminderTitle = { g -> "📸 Hora de «$g»" },
            reminderActionShare = "Compartilhar",
            reminderActionOpen = "Abrir",
            approvalTitle = { g -> "Pedido · $g" },
            approvalBody = { m, c -> "$m aguarda aprovação · Código $c" },
            commentTitle = { g -> "Comentário · $g" },
            newVideoLabel = "um novo vídeo",
            newPhotoLabel = "uma nova foto",
            newMomentActionOpen = "Ver",
            sampleCaption = "Pequena foto de teste do topo!",
            testReminderSent = "Lembrete de teste enviado.",
            testMomentSent = "Teste de nova foto enviado.",
            notificationsDenied = "Notificações negadas."
        )
        AppLanguage.NL -> EnNotif.copy(
            channelRemindersName = "Herinneringen",
            channelRemindersDesc = "Leuke herinneringen voor foto- en videodagen.",
            channelSyncName = "Synchronisatie",
            channelSyncDesc = "Houdt je groepen automatisch up-to-date.",
            channelApprovalName = "Verzoeken",
            channelApprovalDesc = "Nieuwe groepsverzoeken.",
            channelMomentsName = "Nieuwe momenten",
            channelMomentsDesc = "Melding bij nieuwe foto's, video's en reacties.",
            reminderTitle = { g -> "📸 Tijd voor ‘$g’" },
            reminderActionShare = "Foto delen",
            reminderActionOpen = "Openen",
            approvalTitle = { g -> "Verzoek · $g" },
            approvalBody = { m, c -> "$m wacht op goedkeuring · Code $c" },
            commentTitle = { g -> "Reactie · $g" },
            newVideoLabel = "een nieuwe video",
            newPhotoLabel = "een nieuwe foto",
            newMomentActionOpen = "Bekijken",
            sampleCaption = "Korte testfoto vanaf de top!",
            testReminderSent = "Testherinnering verzonden.",
            testMomentSent = "Testmelding verzonden.",
            notificationsDenied = "Meldingen uitgeschakeld."
        )
        AppLanguage.PL -> EnNotif.copy(
            channelRemindersName = "Przypomnienia",
            channelRemindersDesc = "Zabawne przypomnienia o zdjęciach i filmach.",
            channelSyncName = "Synchronizacja",
            channelSyncDesc = "Aktualizuje Twoje grupy w tle.",
            channelApprovalName = "Prośby",
            channelApprovalDesc = "Nowe prośby o dołączenie.",
            channelMomentsName = "Nowe chwile",
            channelMomentsDesc = "Powiadomienia o nowych zdjęciach i komentarzach.",
            reminderTitle = { g -> "📸 Czas na „$g”" },
            reminderActionShare = "Udostępnij",
            reminderActionOpen = "Otwórz",
            approvalTitle = { g -> "Prośba · $g" },
            approvalBody = { m, c -> "$m czeka na zgodę · Kod $c" },
            commentTitle = { g -> "Komentarz · $g" },
            newVideoLabel = "nowy film",
            newPhotoLabel = "nowe zdjęcie",
            newMomentActionOpen = "Zobacz",
            sampleCaption = "Krótkie zdjęcie testowe ze szczytu!",
            testReminderSent = "Wysłano przypomnienie testowe.",
            testMomentSent = "Wysłano test nowego zdjęcia.",
            notificationsDenied = "Powiadomienia wyłączone."
        )
        AppLanguage.TR -> EnNotif.copy(
            channelRemindersName = "Hatırlatıcılar",
            channelRemindersDesc = "Fotoğraf ve video günleri için eğlenceli hatırlatmalar.",
            channelSyncName = "Eşitleme",
            channelSyncDesc = "Gruplarını arka planda güncel tutar.",
            channelApprovalName = "İstekler",
            channelApprovalDesc = "Yeni katılım istekleri.",
            channelMomentsName = "Yeni anlar",
            channelMomentsDesc = "Yeni fotoğraf, video ve yorum geldiğinde bildirir.",
            reminderTitle = { g -> "📸 “$g” zamanı" },
            reminderActionShare = "Fotoğraf paylaş",
            reminderActionOpen = "Aç",
            approvalTitle = { g -> "İstek · $g" },
            approvalBody = { m, c -> "$m onay bekliyor · Kod $c" },
            commentTitle = { g -> "Yorum · $g" },
            newVideoLabel = "yeni bir video",
            newPhotoLabel = "yeni bir fotoğraf",
            newMomentActionOpen = "Gör",
            sampleCaption = "Zirveden küçük bir test fotoğrafı!",
            testReminderSent = "Test hatırlatıcısı gönderildi.",
            testMomentSent = "Test fotoğraf bildirimi gönderildi.",
            notificationsDenied = "Bildirimler kapalı."
        )
        AppLanguage.RU -> EnNotif.copy(
            channelRemindersName = "Напоминания",
            channelRemindersDesc = "Весёлые напоминания о днях фото и видео.",
            channelSyncName = "Синхронизация",
            channelSyncDesc = "Обновляет группы в фоновом режиме.",
            channelApprovalName = "Заявки",
            channelApprovalDesc = "Новые заявки на вступление.",
            channelMomentsName = "Новые моменты",
            channelMomentsDesc = "Уведомления о новых фото, видео и комментариях.",
            reminderTitle = { g -> "📸 Время для «$g»" },
            reminderActionShare = "Поделиться",
            reminderActionOpen = "Открыть",
            approvalTitle = { g -> "Заявка · $g" },
            approvalBody = { m, c -> "$m ждёт подтверждения · Код $c" },
            commentTitle = { g -> "Комментарий · $g" },
            newVideoLabel = "новое видео",
            newPhotoLabel = "новое фото",
            newMomentActionOpen = "Смотреть",
            sampleCaption = "Тестовый снимок с вершины!",
            testReminderSent = "Тестовое напоминание отправлено.",
            testMomentSent = "Тестовое уведомление отправлено.",
            notificationsDenied = "Уведомления отключены."
        )
        AppLanguage.JA -> EnNotif.copy(
            channelRemindersName = "リマインダー",
            channelRemindersDesc = "写真・動画シェア日の楽しいお知らせ。",
            channelSyncName = "同期",
            channelSyncDesc = "バックグラウンドでグループを最新に保ちます。",
            channelApprovalName = "参加リクエスト",
            channelApprovalDesc = "新しいメンバー参加リクエスト。",
            channelMomentsName = "新しい瞬間",
            channelMomentsDesc = "新しい写真やコメントが届いたらすぐ通知します。",
            reminderTitle = { g -> "📸 「$g」の時間です" },
            reminderActionShare = "写真をシェア",
            reminderActionOpen = "開く",
            approvalTitle = { g -> "参加リクエスト · $g" },
            approvalBody = { m, c -> "$m が承認待ち · コード $c" },
            commentTitle = { g -> "コメント · $g" },
            newVideoLabel = "新しい動画",
            newPhotoLabel = "新しい写真",
            newMomentActionOpen = "見る",
            sampleCaption = "山頂からのテストスナップ！",
            testReminderSent = "テストリマインダーを送信しました。",
            testMomentSent = "テスト通知を送信しました。",
            notificationsDenied = "通知が無効です。"
        )
        AppLanguage.KO -> EnNotif.copy(
            channelRemindersName = "알림",
            channelRemindersDesc = "사진·영상 공유일 재미있는 알림.",
            channelSyncName = "동기화",
            channelSyncDesc = "백그라운드에서 그룹을 최신 상태로 유지합니다.",
            channelApprovalName = "참여 요청",
            channelApprovalDesc = "새로운 그룹 참여 요청.",
            channelMomentsName = "새 순간",
            channelMomentsDesc = "새 사진, 영상, 댓글 도착 시 즉시 알립니다.",
            reminderTitle = { g -> "📸 ‘$g’ 공유 시간" },
            reminderActionShare = "사진 공유",
            reminderActionOpen = "열기",
            approvalTitle = { g -> "참여 요청 · $g" },
            approvalBody = { m, c -> "$m 승인 대기 중 · 코드 $c" },
            commentTitle = { g -> "댓글 · $g" },
            newVideoLabel = "새 동영상",
            newPhotoLabel = "새 사진",
            newMomentActionOpen = "보기",
            sampleCaption = "정상에서 보낸 테스트 스냅!",
            testReminderSent = "테스트 알림을 보냈습니다.",
            testMomentSent = "테스트 사진 알림을 보냈습니다.",
            notificationsDenied = "알림이 꺼져 있습니다."
        )
        AppLanguage.ZH -> EnNotif.copy(
            channelRemindersName = "提醒",
            channelRemindersDesc = "有趣的拍照与视频分享提醒。",
            channelSyncName = "同步",
            channelSyncDesc = "在后台保持群组最新。",
            channelApprovalName = "加入请求",
            channelApprovalDesc = "新的群组加入请求。",
            channelMomentsName = "新瞬间",
            channelMomentsDesc = "有新照片、视频或评论时立即提醒。",
            reminderTitle = { g -> "📸 该在「$g」分享啦" },
            reminderActionShare = "分享照片",
            reminderActionOpen = "打开",
            approvalTitle = { g -> "加入请求 · $g" },
            approvalBody = { m, c -> "$m 等待批准 · 代码 $c" },
            commentTitle = { g -> "评论 · $g" },
            newVideoLabel = "一段新视频",
            newPhotoLabel = "一张新照片",
            newMomentActionOpen = "查看",
            sampleCaption = "来自山顶的测试快照！",
            testReminderSent = "已发送测试提醒。",
            testMomentSent = "已发送新照片测试通知。",
            notificationsDenied = "通知已被禁用。"
        )
        AppLanguage.SYSTEM -> DeNotif
    }

/**
 * Picks non-repeating witty quotes from the 100 reminder and 100 incoming-moment pools,
 * persisted with a shuffle-bag cursor in SharedPreferences.
 */
object NotificationQuotePicker {
    private const val PREFS_NAME = "onceaweek_prefs"
    private const val KEY_REMINDER_ORDER = "notif_reminder_order_v1"
    private const val KEY_REMINDER_IDX = "notif_reminder_idx_v1"
    private const val KEY_MOMENT_ORDER = "notif_moment_order_v1"
    private const val KEY_MOMENT_IDX = "notif_moment_idx_v1"

    fun nextReminderQuote(context: Context, language: AppLanguage, groupName: String): String {
        val pool = when (resolveEffectiveLanguage(language)) {
            AppLanguage.DE -> NotificationQuotesDe.reminderQuotes
            else -> NotificationQuotesEn.reminderQuotes
        }
        val index = nextShuffledIndex(context, KEY_REMINDER_ORDER, KEY_REMINDER_IDX, pool.size)
        return pool[index].replace("{group}", groupName)
    }

    fun nextIncomingMomentQuote(
        context: Context,
        language: AppLanguage,
        authorName: String,
        groupName: String
    ): String {
        val pool = when (resolveEffectiveLanguage(language)) {
            AppLanguage.DE -> NotificationQuotesDe.incomingMomentQuotes
            else -> NotificationQuotesEn.incomingMomentQuotes
        }
        val index = nextShuffledIndex(context, KEY_MOMENT_ORDER, KEY_MOMENT_IDX, pool.size)
        return pool[index]
            .replace("{author}", authorName)
            .replace("{group}", groupName)
    }

    private fun nextShuffledIndex(
        context: Context,
        orderKey: String,
        indexKey: String,
        size: Int
    ): Int {
        if (size <= 0) return 0
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawOrder = prefs.getString(orderKey, null)
        var order = rawOrder
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 0 until size }
            ?.distinct()
            .orEmpty()
        var cursor = prefs.getInt(indexKey, 0)

        if (order.size != size || cursor !in 0 until size) {
            order = (0 until size).shuffled(Random(System.nanoTime()))
            cursor = 0
        }
        val chosen = order[cursor]
        prefs.edit()
            .putString(orderKey, order.joinToString(","))
            .putInt(indexKey, (cursor + 1) % size)
            .apply()
        return chosen
    }
}
