package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.SoundEffectsManager
import com.example.data.AppNotification
import com.example.data.DiamondRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

object ArenaNotificationHelper {
    const val CHANNEL_DIAMONDS = "sk_arena_diamonds"
    const val CHANNEL_MATCHES = "sk_arena_matches"
    const val CHANNEL_GENERAL = "sk_arena_general"

    private const val PREFS_NOTIFIED = "sk_arena_notified_ids"
    private const val KEY_IDS = "notified_keys"
    private const val SYNC_JOB_ID = 4091

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channels = listOf(
            NotificationChannel(
                CHANNEL_DIAMONDS,
                "Diamond & Wallet Approvals",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when your Diamond deposit or withdrawal is approved."
                setSound(soundUri, audioAttr)
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_MATCHES,
                "Tournament Match Timers",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sound alerts when your scheduled Free Fire match starts."
                setSound(soundUri, audioAttr)
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_GENERAL,
                "Winner Titles & Arena Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Tournament winner announcements, VIP badges, and admin updates."
                setSound(soundUri, audioAttr)
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showSystemNotification(
        context: Context,
        channelId: String,
        uniqueKey: String,
        title: String,
        body: String
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            uniqueKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(soundUri)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(uniqueKey.hashCode(), notification)
    }

    fun markNotified(context: Context, key: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NOTIFIED, Context.MODE_PRIVATE)
        val existing = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toMutableSet()
        if (existing.contains(key)) return false
        if (existing.size > 400) {
            val trimmed = existing.toList().takeLast(200).toMutableSet()
            trimmed.add(key)
            prefs.edit().putStringSet(KEY_IDS, trimmed).apply()
        } else {
            existing.add(key)
            prefs.edit().putStringSet(KEY_IDS, existing).apply()
        }
        return true
    }

    fun scheduleTournamentAlarm(
        context: Context,
        tournamentId: String,
        title: String,
        matchTimestampMillis: Long,
        matchTimeLabel: String
    ) {
        if (matchTimestampMillis <= System.currentTimeMillis() + 5_000L) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, MatchAlertReceiver::class.java).apply {
            putExtra("tournament_id", tournamentId)
            putExtra("title", title)
            putExtra("match_time", matchTimeLabel)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            tournamentId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                matchTimestampMillis,
                pendingIntent
            )
        } catch (_: SecurityException) {
            // Best-effort non-exact scheduling fallback
        }
    }

    fun scheduleBackgroundSyncJob(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val existing = scheduler.allPendingJobs.any { it.id == SYNC_JOB_ID }
        if (existing) return

        val component = ComponentName(context, BackgroundSyncJobService::class.java)
        val job = JobInfo.Builder(SYNC_JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(15L * 60_000L)
            .build()
        scheduler.schedule(job)
    }
}

class MatchAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tourId = intent.getStringExtra("tournament_id") ?: return
        val title = intent.getStringExtra("title") ?: "SK Tournament"
        val matchTime = intent.getStringExtra("match_time").orEmpty()
        val key = "match_start_$tourId"
        if (ArenaNotificationHelper.markNotified(context, key)) {
            SoundEffectsManager.playTournamentAlert()
            ArenaNotificationHelper.showSystemNotification(
                context = context,
                channelId = ArenaNotificationHelper.CHANNEL_MATCHES,
                uniqueKey = key,
                title = "Match Starting: $title",
                body = if (matchTime.isNotBlank()) {
                    "Scheduled match time ($matchTime) has started! Open SK Arena now."
                } else {
                    "Your scheduled tournament match is starting now!"
                }
            )
        }
    }
}

class BackgroundSyncJobService : JobService() {
    private val serviceJob = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onStartJob(params: JobParameters?): Boolean {
        val currentUser = Firebase.auth.currentUser ?: return false
        val uid = currentUser.uid

        scope.launch {
            try {
                val dbId = applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)

                val approvedSnap = db.collection("diamond_requests")
                    .whereEqualTo("userId", uid)
                    .whereEqualTo("status", "APPROVED")
                    .get()
                    .await()
                val approved = approvedSnap.toObjects(
                    DiamondRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                for (req in approved) {
                    val key = "dep_approved_${req.id}"
                    if (ArenaNotificationHelper.markNotified(applicationContext, key)) {
                        SoundEffectsManager.playDiamondChime()
                        ArenaNotificationHelper.showSystemNotification(
                            context = applicationContext,
                            channelId = ArenaNotificationHelper.CHANNEL_DIAMONDS,
                            uniqueKey = key,
                            title = "Diamond Request Approved!",
                            body = "+${req.amountDiamonds} Diamonds credited to your SK Wallet (TID: ${req.transactionRef})."
                        )
                    }
                }

                val notifSnap = db.collection("notifications")
                    .whereEqualTo("userId", uid)
                    .whereEqualTo("read", false)
                    .get()
                    .await()
                val notifications = notifSnap.toObjects(
                    AppNotification::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                for (n in notifications) {
                    val key = "notif_${n.id}"
                    if (ArenaNotificationHelper.markNotified(applicationContext, key)) {
                        val channel = when (n.category.uppercase()) {
                            "WALLET" -> ArenaNotificationHelper.CHANNEL_DIAMONDS
                            "TOURNAMENT" -> ArenaNotificationHelper.CHANNEL_MATCHES
                            else -> ArenaNotificationHelper.CHANNEL_GENERAL
                        }
                        when (n.category.uppercase()) {
                            "WINNER" -> SoundEffectsManager.playVictoryFanfare()
                            "WALLET" -> SoundEffectsManager.playDiamondChime()
                            "TOURNAMENT" -> SoundEffectsManager.playTournamentAlert()
                            else -> SoundEffectsManager.playSuccess()
                        }
                        ArenaNotificationHelper.showSystemNotification(
                            context = applicationContext,
                            channelId = channel,
                            uniqueKey = key,
                            title = n.title,
                            body = n.body
                        )
                    }
                }
            } catch (_: Throwable) {
                // Silent resilience on background check
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        serviceJob.cancel()
        return true
    }
}
