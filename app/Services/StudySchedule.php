<?php

namespace App\Services;

final class StudySchedule
{
    public static function days(int $lessons): array
    {
        $days = [];
        $lesson = 0;
        $end = (int) ceil($lessons / 90) * 180;
        for ($day = 1; $day <= $end; $day++) {
            $span = $day % 90 === 0 ? 90 : ($day % 30 === 0 ? 30 : ($day % 7 === 0 ? 7 : 0));
            if (!$span && $lesson < $lessons) {
                $days[$day] = ['mode' => 'daily', 'first' => ++$lesson, 'last' => $lesson];
            } elseif ($span) {
                // Mỗi mốc chỉ lấy bài mới trong khoảng ngày của nó.
                $window = array_filter($days, fn ($entry, $number) => $number > $day - $span && $entry['mode'] === 'daily', ARRAY_FILTER_USE_BOTH);
                if ($window) {
                    $days[$day] = ['mode' => [7 => 'week', 30 => 'month', 90 => 'quarter'][$span],
                        'first' => reset($window)['first'], 'last' => end($window)['last']];
                }
                if ($span === 90 && $lesson === $lessons) {
                    break;
                }
            }
        }
        return $days;
    }
}
