package com.dfuse.app.data.local

import androidx.room.TypeConverter
import com.dfuse.app.domain.model.ReminderConfig

class ReminderTypeConverter {
    @TypeConverter
    fun fromReminderConfig(config: ReminderConfig?): String? = config?.toStorageString()

    @TypeConverter
    fun toReminderConfig(raw: String?): ReminderConfig? = ReminderConfig.parse(raw)
}
