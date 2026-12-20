package com.dfuse.app.data.reminder

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import com.dfuse.app.R
import com.dfuse.app.domain.model.DefaultAlarmSound

object AlarmSoundResolver {

    fun rawResForDefault(sound: DefaultAlarmSound): Int = when (sound) {
        DefaultAlarmSound.SYSTEM,
        DefaultAlarmSound.DIGITAL_CLOCK -> R.raw.alarm_digital_clock
        DefaultAlarmSound.STUDIO_ALERT -> R.raw.alarm_alert
        DefaultAlarmSound.EAS_ALERT -> R.raw.alarm_eas_siren
    }

    fun createAlarmMediaPlayer(
        context: Context,
        soundId: String,
        looping: Boolean
    ): MediaPlayer {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val defaultSound = DefaultAlarmSound.fromId(soundId)
        val player = when {
            defaultSound == DefaultAlarmSound.SYSTEM -> {
                val systemUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                createUriPlayerOrFallback(context, systemUri, attributes, looping)
            }

            defaultSound != null -> {
                createRawPlayer(context, rawResForDefault(defaultSound), attributes, looping)
            }

            else -> {
                createUriPlayerOrFallback(context, Uri.parse(soundId), attributes, looping)
            }
        }

        if (looping) {
            player.setOnCompletionListener { mp ->
                runCatching {
                    mp.seekTo(0)
                    mp.start()
                }
            }
        }
        return player
    }

    private fun createUriPlayerOrFallback(
        context: Context,
        uri: Uri?,
        attributes: AudioAttributes,
        looping: Boolean
    ): MediaPlayer {
        if (uri == null) {
            return createRawPlayer(context, R.raw.alarm_digital_clock, attributes, looping)
        }
        return try {
            MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(context, uri)
                isLooping = looping
                prepare()
            }
        } catch (_: Exception) {
            createRawPlayer(context, R.raw.alarm_digital_clock, attributes, looping)
        }
    }

    private fun createRawPlayer(
        context: Context,
        rawRes: Int,
        attributes: AudioAttributes,
        looping: Boolean
    ): MediaPlayer {
        val afd = context.resources.openRawResourceFd(rawRes)
        return MediaPlayer().apply {
            setAudioAttributes(attributes)
            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            isLooping = looping
            prepare()
        }
    }
}
