<?php

namespace App\Http\Controllers;

class RoadmapController
{
    public function __invoke(?string $topic = null)
    {
        $chapters = config('roadmap');
        $lesson = null;
        $title = null;
        $chapterIndex = null;
        if ($topic !== null) {
            foreach ($chapters as $index => $chapter) {
                if (empty($chapter['topics'][$topic][2])) {
                    continue;
                }
                [$title, , $examples] = $chapter['topics'][$topic];
                $chapterIndex = $index;
                $sentences = [];
                foreach ($examples as $position => [$text, $translation]) {
                    $sentences[] = ['id' => $position + 1, 'text' => $text, 'translation' => $translation];
                }
                // Material dùng slug riêng để tiến độ không trùng với tài liệu tải lên.
                $lesson = [
                    'material' => 'roadmap-en-' . $topic,
                    'language' => 'en-US',
                    'day' => 1,
                    'slot' => ['mode' => 'daily', 'first' => 1, 'last' => 1],
                    'sentences' => $sentences,
                ];
                break;
            }
            abort_if($lesson === null, 404);
        }

        return view('practice.roadmap', compact('chapters', 'lesson', 'title', 'chapterIndex'));
    }
}
