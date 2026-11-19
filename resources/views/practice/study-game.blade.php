@include('practice.study-controls')
<script id="study-ai-config" type="application/json">@json(['ready' => app(\App\Services\SemanticSpeechGrader::class)->enabled(), 'endpoint' => route('speech.grade')], JSON_HEX_TAG | JSON_HEX_AMP)</script>
    <script id="study-data" type="application/json">@json($lesson, JSON_HEX_TAG | JSON_HEX_AMP | JSON_HEX_APOS | JSON_HEX_QUOT)</script>
<script type="module" src="{{ asset('js/study-game.js') }}"></script>
<script src="{{ asset('js/study-days.js') }}" defer></script>
