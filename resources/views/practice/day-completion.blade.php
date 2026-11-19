@if($sentences->isNotEmpty())
    <div class="text-center mt-8">
        <button type="button" id="complete-study-day" data-material="{{ $currentMaterial->MaterialID }}" data-day="{{ $selectedDay }}"
                class="bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl px-5 py-3 text-sm font-bold">
            Đánh dấu hoàn thành Day {{ $selectedDay }}
        </button>
        <p id="completion-status" role="status" class="text-xs text-slate-500 mt-2"></p>
        @if($selectedDay < $totalDays)
            <a href="{{ route('practice.index', ['material_id' => $currentMaterial->MaterialID, 'day' => $selectedDay + 1]) }}" class="inline-block mt-4 text-indigo-600 font-bold text-sm">Sang Day {{ $selectedDay + 1 }} →</a>
        @endif
    </div>
@endif
<script src="{{ asset('js/study-days.js') }}" defer></script>
