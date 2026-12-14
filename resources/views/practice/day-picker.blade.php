@if($currentMaterial)
    <section class="study-path" aria-label="{{ $screen === 'manage' ? 'Quản lý tài liệu' : 'Lộ trình học' }}">
        @if($screen === 'manage')
        <form action="{{ route('practice.index') }}" method="GET" class="mb-4">
            <input type="hidden" name="screen" value="manage">
            <label for="material-picker" class="block text-xs font-bold text-slate-500 mb-2">Chọn tài liệu</label>
            <div class="flex gap-2">
                <select id="material-picker" name="material_id" class="min-w-0 flex-1 border border-slate-200 rounded-xl p-2 text-sm">
                    @foreach($materials as $material)
                        <option value="{{ $material->MaterialID }}" @selected($material->MaterialID == $currentMaterial->MaterialID)>{{ $material->Title }}</option>
                    @endforeach
                </select>
                <button class="bg-[var(--bb-primary)] text-white rounded-xl px-3 text-sm">Mở</button>
            </div>
        </form>
        @endif
        <div class="study-path-heading">
            <div class="min-w-0">
                <h2 class="font-extrabold break-words">{{ $currentMaterial->Title }}</h2>
                <p>{{ array_key_last($schedule) ?? 0 }} ngày · khoảng 15 phút/ngày</p>
            </div>
            @if($screen === 'path')
                <span class="study-path-mascot" aria-hidden="true"></span>
            @endif
            @if($screen === 'manage')
            <form action="{{ route('practice.destroy', $currentMaterial->MaterialID) }}" method="POST" onsubmit="return confirm('Bạn có chắc muốn xoá tài liệu này?');">
                @csrf
                @method('DELETE')
                <button class="text-xs text-slate-500 hover:text-red-600 whitespace-nowrap">🗑️ Xoá</button>
            </form>
            @endif
        </div>
        @if($screen === 'path')
        @php
            $lastDay = array_key_last($schedule) ?? 1;
            $firstDay = intdiv($selectedDay - 1, 6) * 6 + 1;
        @endphp
        <nav aria-label="Chọn ngày học">
        <ol class="roadmap-stops roadmap-stops--material" start="{{ $firstDay }}">
            @foreach(array_slice($schedule, $firstDay - 1, 6, true) as $day => $slot)
                <li>
                <a href="{{ route('practice.index', ['material_id' => $currentMaterial->MaterialID, 'day' => $day, 'screen' => 'lesson']) }}"
                   data-study-day="{{ $day }}" data-material="{{ $currentMaterial->MaterialID }}" data-slot="{{ $slot['mode'] === 'daily' ? $slot['first'] : $slot['mode'] . '_' . $day }}"
                   @if($day === $selectedDay) aria-current="step" @endif>
                    <span class="roadmap-badge" aria-hidden="true">{{ ['daily' => '📘', 'week' => '⭐', 'month' => '🏆', 'quarter' => '🏅'][$slot['mode']] }}</span>
                    <span>Ngày {{ $day }}<small>{{ match ($slot['mode']) {
                        'daily' => 'Bài ' . $slot['first'],
                        'week' => 'Ôn tập',
                        'month' => 'Kiểm tra tháng',
                        'quarter' => 'Kiểm tra 3 tháng',
                    } }}</small></span>
                    <span data-completed hidden aria-label="Đã hoàn thành">✓</span>
                </a>
                </li>
            @endforeach
        </ol>
        </nav>
        <nav class="study-path-pages" aria-label="Chuyển nhóm ngày">
            @if($firstDay > 1)
                <a href="{{ route('practice.index', ['material_id' => $currentMaterial->MaterialID, 'day' => $firstDay - 6]) }}" aria-label="Nhóm ngày trước">←</a>
            @endif
            <span>{{ $firstDay }}–{{ min($firstDay + 5, $lastDay) }} / {{ $lastDay }}</span>
            @if($firstDay + 6 <= $lastDay)
                <a href="{{ route('practice.index', ['material_id' => $currentMaterial->MaterialID, 'day' => $firstDay + 6]) }}" aria-label="Nhóm ngày tiếp theo">→</a>
            @endif
        </nav>
        @endif
    </section>
@else
    <p class="text-center text-slate-500">Thêm tài liệu để bắt đầu lộ trình học.</p>
@endif
