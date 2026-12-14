<!doctype html>
<html lang="vi">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <title>{{ $title ?? 'Lộ trình tiếng Anh' }} · BB Dolphin</title>
    <link rel="stylesheet" href="{{ asset('css/study-game.css') }}">
    <link rel="stylesheet" href="{{ asset('css/study-shell.css') }}">
    <link rel="stylesheet" href="{{ asset('css/roadmap.css') }}">
    @if($lesson)
        <link rel="stylesheet" href="{{ asset('css/study-guided.css') }}">
    @endif
</head>
<body class="study-shell roadmap-shell" data-screen="{{ $lesson ? 'lesson' : 'path' }}">
    <main class="study-screen">
        @if($lesson)
            @include('practice.guided-controls')
            <script id="study-data" type="application/json">@json($lesson + ['title' => $title], JSON_HEX_TAG | JSON_HEX_AMP | JSON_HEX_APOS | JSON_HEX_QUOT)</script>
            <script type="module" src="{{ asset('js/study-guided.js') }}"></script>
        @else
            <header class="roadmap-intro">
                <div><p>BB Dolphin · Tiếng Anh</p><h1>Lộ trình giao tiếp</h1></div>
                <span class="study-path-mascot" aria-hidden="true"></span>
            </header>
            <nav class="roadmap-chapters" aria-label="Chặng học">
                <a href="{{ route('roadmap.pilot') }}">🎓 Học thử Level 1 · Unit 1: All About Me</a>
                @foreach($chapters as $index => $chapter)
                    <a href="#chang-{{ $index }}">{{ $chapter['title'] }}</a>
                @endforeach
            </nav>
            @foreach($chapters as $index => $chapter)
                <section class="roadmap-chapter" id="chang-{{ $index }}">
                    <h2>{{ $chapter['title'] }}</h2>
                    <ol class="roadmap-stops">
                        @foreach($chapter['topics'] as $slug => [$name, $icon, $examples])
                            <li>
                                @if($examples)
                                <a href="{{ route('roadmap', $slug) }}" data-study-day="1" data-material="roadmap-en-{{ $slug }}" data-slot="1">
                                    <span class="roadmap-badge" aria-hidden="true">{{ $icon }}</span>
                                    <span>{{ $name }}</span>
                                    <span data-completed aria-label="Đã hoàn thành" hidden>✓</span>
                                </a>
                                @else
                                <div class="roadmap-stop-unavailable">
                                    <span class="roadmap-badge" aria-hidden="true">{{ $icon }}</span>
                                    <span>{{ $name }}<small>Chưa có bài luyện</small></span>
                                </div>
                                @endif
                            </li>
                        @endforeach
                    </ol>
                </section>
            @endforeach
            <script src="{{ asset('js/study-days.js') }}" defer></script>
        @endif
    </main>
    <nav class="study-tabbar study-tabbar--learning" aria-label="Điều hướng học tập">
        <a href="{{ route('roadmap') }}{{ $chapterIndex === null ? '' : '#chang-' . $chapterIndex }}" aria-current="page">🐬 BB Dolphin</a>
        <a href="{{ route('practice.index', ['screen' => 'path']) }}">📚 Tài liệu của tôi</a>
        <a href="{{ route('reading') }}">📖 Luyện đọc</a>
    </nav>
</body>
</html>
