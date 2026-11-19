<?php

namespace App\Services;

class BookLessonParser
{
    public function plain(string $text): array
    {
        $items = [];
        foreach (preg_split('/(?<=[.!?])\s+|(?<=[。！？])|\R+/u', trim($text)) ?: [] as $line) {
            $line = trim($line);
            if (!preg_match('/\p{L}/u', $line)) {
                continue;
            }
            $items[] = [
                'text_en' => $line,
                'text_vi' => '',
                'word_count' => count(preg_split('/\s+/u', $line)),
            ];
        }
        return $items;
    }

    public function parse(array $pages): array
    {
        $items = [];
        foreach ($pages as $page) {
            if (preg_match('/biên soạn|Loi mo đầu|Lời mở đầu/iu', $page['text'])) {
                continue;
            }
            $english = [];
            $vietnamese = [];
            $notes = false;
            $flush = function () use (&$items, &$english, &$vietnamese) {
                $text = trim(implode(' ', $english));
                if (preg_match('/[a-z]{2,}/i', $text)) {
                    $items[] = [
                        'text_en' => $text,
                        'text_vi' => trim(implode(' ', $vietnamese)),
                        'word_count' => count(preg_split('/\s+/u', $text, -1, PREG_SPLIT_NO_EMPTY)),
                    ];
                }
                $english = $vietnamese = [];
            };
            foreach (preg_split('/\R/u', $page['text']) as $line) {
                $line = trim($line);
                if ($line === '' || preg_match('/downloaded|127\.0\.0\.1|^\d+$/i', $line)) {
                    continue;
                }
                if (preg_match('/^(?:notes?\s*:|ghi chú|chú ý)/iu', $line)) {
                    $flush();
                    $notes = true;
                    continue;
                }
                $numbered = preg_match('/^\d+\s*[.\-–—)~]\s*[\-–—~]?\s*/u', $line);
                if ($numbered) {
                    $flush();
                    $notes = false;
                    $line = preg_replace('/^\d+\s*[.\-–—)~]\s*[\-–—~]?\s*/u', '', $line);
                }
                if ($notes) {
                    continue;
                }
                // Chữ có dấu nhận diện phần nghĩa Việt; giữ câu Anh xuống dòng cùng một mục.
                $hasVietnamese = preg_match('/[ăâđêôơưàáảãạằắẳẵặầấẩẫậèéẻẽẹềếểễệìíỉĩịòóỏõọồốổỗộờớởỡợùúủũụừứửữựỳýỷỹỵ]/iu', $line);
                if ($hasVietnamese) {
                    if ($english) {
                        $flush();
                    }
                    $vietnamese[] = $line;
                } elseif (preg_match('/\b(?:I|you|he|she|it|we|they|a|an|the|is|are|was|were|have|has|how|what|why|when|where|who|do|does|did|will|would|can|could|to|my|your|this|that|there|please|yes|no|not|for|of|and|in|on)\b/i', $line)
                    || ($english && preg_match('/[a-z]/i', $line))) {
                    $english[] = $line;
                }
            }
            $flush();
        }
        return $items;
    }
}
