package vn.bbdolphin.offline.domain

object StudySchedule {
    const val SENTENCES_PER_DAY = 10

    fun days(studyDays: Int): Map<Int, ScheduleSlot> {
        val schedule = linkedMapOf<Int, ScheduleSlot>()
        var day = 0
        var windowStart = 1
        var monthStart = 1
        var quarterStart = 1

        for (studyDay in 1..maxOf(0, studyDays)) {
            day++
            schedule[day] = ScheduleSlot(day, "daily", studyDay, studyDay)
            if (studyDay % 7 == 0) {
                day++
                schedule[day] = ScheduleSlot(day, "week", windowStart, studyDay)
                windowStart = studyDay + 1
            }
            if (studyDay % 30 == 0) {
                day++
                schedule[day] = ScheduleSlot(day, "month", monthStart, studyDay)
                monthStart = studyDay + 1
            }
            if (studyDay % 90 == 0) {
                day++
                schedule[day] = ScheduleSlot(day, "quarter", quarterStart, studyDay)
                quarterStart = studyDay + 1
            }
        }
        return schedule
    }

    fun select(schedule: Map<Int, ScheduleSlot>, requested: Int): Int {
        if (schedule.isEmpty()) return 1
        if (schedule.containsKey(requested)) return requested
        return schedule.keys.first()
    }

    fun label(day: Int, slot: ScheduleSlot): String = when (slot.mode) {
        "week" -> "Ngày $day · ⭐ Ôn tập"
        "month" -> "Ngày $day · 🏆 Test tháng"
        "quarter" -> "Ngày $day · 🏅 Kiểm tra 3 tháng"
        else -> "Ngày $day · Bài ${slot.firstDay}"
    }
}
