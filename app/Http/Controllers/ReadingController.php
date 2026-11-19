<?php

namespace App\Http\Controllers;

use Illuminate\View\View;

final class ReadingController extends Controller
{
    public function __invoke(string $mode = 'stories', ?string $lesson = null): View
    {
        $library = config("reading.$mode");
        $selected = $lesson ?? array_key_first($library);
        abort_unless(isset($library[$selected]), 404);

        return view('practice.reading', [
            'mode' => $mode,
            'library' => $library,
            'selected' => $selected,
            'lesson' => $library[$selected],
        ]);
    }
}
