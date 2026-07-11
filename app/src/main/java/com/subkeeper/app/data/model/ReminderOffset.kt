package com.subkeeper.app.data.model

/**
 * サブスクリプションごとに選択可能な通知タイミング。
 * 更新日当日の通知は行わない。
 */
enum class ReminderOffset(val daysBefore: Int) {
    ONE_WEEK_BEFORE(7),
    THREE_DAYS_BEFORE(3),
    ONE_DAY_BEFORE(1),
}

val DEFAULT_REMINDER_OFFSETS: Set<ReminderOffset> = setOf(ReminderOffset.ONE_DAY_BEFORE)
