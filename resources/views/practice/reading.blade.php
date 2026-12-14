<!doctype html>
<html lang="vi">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>{{ $lesson['title'] }} · BB Dolphin</title>
    <link rel="stylesheet" href="{{ asset('css/study-game.css') }}">
    <link rel="stylesheet" href="{{ asset('css/study-shell.css') }}">
    <link rel="stylesheet" href="{{ asset('css/roadmap.css') }}">
    <link rel="stylesheet" href="{{ asset('css/reading.css') }}">
</head>
<body class="study-shell roadmap-shell study-app" data-screen="reading">
    <main class="study-screen">
        <header class="roadmap-intro">
            <div><p>BB Dolphin · Tiếng Anh</p><h1>Luyện đọc</h1></div>
            <span class="study-path-mascot" aria-hidden="true"></span>
        </header>
        <nav class="reading-modes" aria-label="Chế độ luyện đọc">
            <a href="{{ route('reading', 'stories') }}" @if($mode === 'stories') aria-current="page" @endif>Đọc truyện</a>
            <a href="{{ route('reading', 'speech') }}" @if($mode === 'speech') aria-current="page" @endif>Đọc speech</a>
        </nav>
        <nav class="roadmap-chapters" aria-label="Chọn bài đọc">
            @foreach($library as $slug => $item)
                <a href="{{ route('reading', [$mode, $slug]) }}" @if($slug === $selected) aria-current="page" @endif>
                    <span lang="en">{{ $item['title'] }}</span> · {{ $item['level'] }}
                </a>
            @endforeach
        </nav>
        <article class="study-game reading-lesson">
            <h2 lang="en">{{ $lesson['title'] }}</h2>
            <p>{{ $mode === 'stories' ? 'Bấm cụm từ được gạch chân để xem nghĩa.' : 'Nghe giọng MC mẫu rồi đọc theo từng câu.' }}</p>
            <label><input type="checkbox" id="reading-translations"> Hiện bản dịch tiếng Việt</label>
            <ol class="reading-lines">
                @foreach($lesson['lines'] as [$english, $vietnamese])
                    <li>
                        <p class="reading-line" lang="en">{{ $english }}</p>
                        <p class="reading-translation" hidden>{{ $vietnamese }}</p>
                        <button type="button" data-listen="{{ $loop->index }}">Nghe câu</button>
                        @if($mode === 'speech')
                            <button type="button" data-shadow="{{ $loop->index }}">Thu âm</button>
                            <div data-result hidden>
                                <p data-score aria-live="polite"></p>
                                <p lang="en" data-transcript></p>
                                <audio controls hidden aria-label="Nghe lại bản thu"></audio>
                            </div>
                        @endif
                    </li>
                @endforeach
            </ol>
            <p id="reading-status" role="status"></p>
            @if($mode === 'speech')
                <p class="reading-translation">Điểm dựa trên độ khớp của các từ nhận dạng được. Bản thu nghe lại có trong phiên này.</p>
            @endif
            <details class="study-voice-settings">
                <summary>Giọng và tốc độ đọc mẫu</summary>
                <div class="study-settings">
                    <label>Giọng đọc <select id="reading-voice"></select></label>
                    <label>Tốc độ <select id="reading-speed">
                        <option value="paced">Có ngắt cụm</option>
                        <option value="steady">Chậm</option>
                        <option value="normal">Tự nhiên</option>
                    </select></label>
                </div>
            </details>
        </article>
    </main>
    <nav class="study-tabbar study-tabbar--learning" aria-label="Điều hướng học tập">
        <a href="{{ route('roadmap') }}">🐬 BB Dolphin</a>
        <a href="{{ route('practice.index') }}">📚 Tài liệu của tôi</a>
        <a href="{{ route('reading') }}" aria-current="page">📖 Luyện đọc</a>
    </nav>
    <script id="reading-data" type="application/json">@json($lesson['lines'], JSON_HEX_TAG | JSON_HEX_AMP | JSON_HEX_APOS | JSON_HEX_QUOT)</script>
    <script type="module" src="{{ asset('js/reading.js') }}"></script>
</body>
</html>
