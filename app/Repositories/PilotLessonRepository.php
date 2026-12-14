<?php

namespace App\Repositories;

final class PilotLessonRepository
{
    public function welcomeCard(): array
    {
        // Cùng một nguồn nội dung được đóng gói cho web và Android.
        return json_decode(file_get_contents(resource_path('lessons/a1-welcome-card.json')), true, 512, JSON_THROW_ON_ERROR);
    }
}
