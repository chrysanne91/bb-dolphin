package vn.bbdolphin.offline.domain

class DailyStudyGoal(
    initialDay: String,
    initialMinutes: Int,
    initialElapsedMillis: Long
) {
    var day: String = initialDay
        private set
    var minutes: Int = normalize(initialMinutes)
        private set
    var elapsedMillis: Long = maxOf(0L, initialElapsedMillis)
        private set

    fun add(currentDay: String, millis: Long) {
        if (day != currentDay) {
            day = currentDay
            elapsedMillis = 0L
        }
        if (millis > 0L) elapsedMillis += millis
    }

    fun select(newMinutes: Int) {
        minutes = normalize(newMinutes)
    }

    fun isComplete(): Boolean = elapsedMillis >= minutes * 60_000L

    fun remainingMillis(): Long = maxOf(0L, minutes * 60_000L - elapsedMillis)

    companion object {
        val OPTIONS = intArrayOf(5, 10, 15, 30)

        fun normalize(minutes: Int): Int =
            if (OPTIONS.contains(minutes)) minutes else 5
    }
}
