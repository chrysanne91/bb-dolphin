<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="csrf-token" content="{{ csrf_token() }}">
    <title>BB Dolphin · Luyện nói</title>
    <link rel="icon" type="image/png" href="{{ asset('bb-dolphin-logo.png') }}">
    <script src="https://cdn.tailwindcss.com"></script>
    <link rel="stylesheet" href="{{ asset('css/study-game.css') }}">
    <link rel="stylesheet" href="{{ asset('css/study-shell.css') }}">
    <link rel="stylesheet" href="{{ asset('css/roadmap.css') }}">
</head>
@php
    $screen = request('screen') === 'lesson' && $currentMaterial && $sentences->isNotEmpty()
        ? 'lesson'
        : (request('screen') === 'manage' || $errors->any() || session('error') ? 'manage' : 'path');
    $pathParams = $currentMaterial ? ['material_id' => $currentMaterial->MaterialID, 'day' => $selectedDay] : ['language' => $language];
@endphp
<body class="study-shell font-sans" data-screen="{{ $screen }}">
    <main class="study-screen">
        @if($screen === 'manage')
        
        <!-- Header -->
        <header class="text-center mb-8">
            <h1><img src="{{ asset('bb-dolphin-logo.png') }}" width="112" height="144" class="mx-auto" alt="BB Dolphin"></h1>
            <p class="text-xs uppercase tracking-widest text-slate-400 font-bold mt-1">Luyện nói 15 phút mỗi ngày · 10 câu/ngày</p>
        </header>

        <form action="{{ route('practice.index') }}" method="GET" class="mb-6">
            <input type="hidden" name="screen" value="manage">
            <label for="study-language" class="block text-sm font-bold mb-2">Ngôn ngữ học</label>
            <div class="flex gap-2">
                <select id="study-language" name="language" class="flex-1 rounded-xl border border-slate-200 bg-white p-3">
                    @foreach($languages as $code => $label)
                        <option value="{{ $code }}" @selected($language === $code)>{{ $label }}</option>
                    @endforeach
                </select>
                <button class="rounded-xl bg-[var(--bb-primary)] px-4 font-bold text-white">Chọn</button>
            </div>
        </form>

        <!-- Form nhập bài tập mới -->
        <div class="bg-white rounded-2xl shadow-sm border border-slate-200/80 p-6 mb-8">
            <h2 class="text-sm font-bold text-slate-700 uppercase tracking-wider mb-3">Thêm tài liệu / Sách PDF dài</h2>

            @if(session('success'))
                <div class="p-3 mb-4 text-xs font-semibold text-emerald-700 bg-emerald-50 rounded-xl border border-emerald-200">{{ session('success') }}</div>
            @endif
            @if($errors->any())
                <div role="alert" class="p-3 mb-4 text-xs font-semibold text-red-700 bg-red-50 rounded-xl border border-red-200">
                    @foreach($errors->all() as $error)
                        <p>{{ $error }}</p>
                    @endforeach
                </div>
            @endif
            @if(session('error'))
                <div class="p-3 mb-4 text-xs font-semibold text-red-700 bg-red-50 rounded-xl border border-red-200">{{ session('error') }}</div>
            @endif

            <form action="{{ route('practice.upload') }}" method="POST" enctype="multipart/form-data" class="space-y-4">
                @csrf
                <input type="hidden" name="language" value="{{ $language }}">
                <div>
                    <label class="block text-xs font-semibold text-slate-500 uppercase tracking-wider mb-1">Tên bài học</label>
                    <input type="text" name="title" required placeholder="Ví dụ: Daily Speaking Practice" 
                           class="w-full px-3.5 py-2.5 bg-slate-50 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-[var(--bb-primary)]">
                </div>

                <div>
                    <label class="block text-xs font-semibold text-slate-500 uppercase tracking-wider mb-1">Dán văn bản bài học</label>
                    <textarea name="raw_text" rows="3" placeholder="This summer I will visit a new country with two of my best friends. We will go sightseeing and stay at a resort by the ocean." 
                              class="w-full px-3.5 py-2.5 bg-slate-50 border border-slate-200 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-[var(--bb-primary)]"></textarea>
                </div>

                <div>
                    <label for="lesson-audio" class="block text-xs font-semibold text-slate-500 mb-1">Audio bài học · MP3, M4A, WAV · tối đa 25 MB</label>
                    <input id="lesson-audio" type="file" name="audio" accept=".mp3,.m4a,.wav" class="block max-w-full text-xs text-slate-500">
                    @if(config('speech.api_key'))
                        <label class="flex items-start gap-2 mt-2 text-xs text-slate-600">
                            <input type="checkbox" name="audio_consent" value="1">
                            Tôi đồng ý gửi audio đã chọn tới OpenAI để chép lời.
                        </label>
                    @else
                        <p class="mt-2 text-xs text-slate-600">Chép lời audio cần cấu hình OpenAI API key trên máy chủ.</p>
                    @endif
                </div>

                <div class="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 pt-1">
                    <input type="file" name="file" accept="image/*,.pdf,.txt" class="min-w-0 max-w-full text-xs text-slate-500 file:mr-3 file:py-1.5 file:px-3 file:rounded-lg file:border-0 file:text-xs file:font-semibold file:bg-[var(--bb-soft)] file:text-[var(--bb-dark)] hover:file:bg-[#c9e6dd]">
                    <button type="submit" class="bg-[var(--bb-primary)] hover:bg-[var(--bb-dark)] text-white text-xs font-bold uppercase tracking-wider px-5 py-2.5 rounded-xl transition shadow-sm">
                        Tạo lộ trình học
                    </button>
                </div>
            </form>
        </div>

            @include('practice.day-picker')
        @elseif($screen === 'lesson')
            @include('practice.study-game')
        @else
            <nav class="roadmap-chapters" aria-label="Luyện tiếng Anh">
                <a href="{{ route('roadmap') }}">🐬 Lộ trình BB Dolphin</a>
                <a href="{{ route('reading') }}">📖 Luyện đọc</a>
            </nav>
            @include('practice.day-picker')
            <script src="{{ asset('js/study-days.js') }}" defer></script>
        @endif
    </main>
    <nav class="study-tabbar" aria-label="Điều hướng học tập">
        <a href="{{ route('practice.index', $pathParams) }}" @if($screen === 'path') aria-current="page" @endif>
            <span aria-hidden="true">🏠</span> Lộ trình
        </a>
        <a href="{{ route('practice.index', $pathParams + ['screen' => 'manage']) }}" @if($screen === 'manage') aria-current="page" @endif>
            <span aria-hidden="true">📚</span> Quản lý
        </a>
    </nav>
</body>
</html>
