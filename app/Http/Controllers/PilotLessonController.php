<?php

namespace App\Http\Controllers;

use App\Repositories\PilotLessonRepository;

final class PilotLessonController
{
    public function __invoke(PilotLessonRepository $lessons)
    {
        return view('practice.pilot', ['lesson' => $lessons->welcomeCard()]);
    }
}
