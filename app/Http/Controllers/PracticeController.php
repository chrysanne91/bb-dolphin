<?php

namespace App\Http\Controllers;

use Illuminate\Http\Request;
use App\Models\Material;
use App\Models\Sentence;
use App\Models\User;
use App\Services\DocumentProcessorService;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\Rule;
use Illuminate\Validation\ValidationException;
use App\Services\BookLessonParser;
use App\Services\StudySchedule;

class PracticeController extends Controller
{
    protected $processor;

    public function __construct(DocumentProcessorService $processor)
    {
        $this->processor = $processor;
    }

    public function index(Request $request)
    {
        $languages = config('study.languages');
        $materialId = $request->query('material_id');
        $requested = $materialId === null ? null : Material::findOrFail($materialId);
        $language = $requested?->Language ?? $request->query('language', $request->session()->get('study_language', 'en-US'));
        $language = is_string($language) && isset($languages[$language]) ? $language : 'en-US';
        $request->session()->put('study_language', $language);
        $materials = Material::where('Language', $language)->orderByDesc('MaterialID')->get(['MaterialID', 'Title', 'Language']);
        $currentMaterial = $materials->firstWhere('MaterialID', $materialId) ?? $materials->first();
        $schedule = StudySchedule::days((int) $currentMaterial?->sentences()->max('DayNumber'));
        $selectedDay = (int) $request->query('day', 1);
        if (!isset($schedule[$selectedDay])) {
            $selectedDay = array_key_last(array_filter($schedule, fn ($day) => $day <= $selectedDay, ARRAY_FILTER_USE_KEY)) ?? 1;
        }
        $slot = $schedule[$selectedDay] ?? ['mode' => 'daily', 'first' => 1, 'last' => 1];
        $sentences = $currentMaterial
            ? $currentMaterial->sentences()->whereBetween('DayNumber', [$slot['first'], $slot['last']])->orderBy('DayNumber')
                ->orderBy('OrderIndex')->orderBy('SentenceID')->get()
            : collect();

        $lesson = [
            'material' => (int) $currentMaterial?->MaterialID,
            'day' => $selectedDay,
            'slot' => $slot,
            'language' => $language,
            'sentences' => $sentences->map(fn ($sentence) => [
                'id' => (int) $sentence->SentenceID,
                'text' => $sentence->TextEn,
                'translation' => $sentence->TextVi,
            ])->values()->all(),
        ];
        if ($request->expectsJson()) {
            return response()->json($lesson);
        }
        return view('practice', compact('materials', 'currentMaterial', 'schedule', 'selectedDay', 'sentences', 'language', 'languages', 'lesson'));
    }

    public function upload(Request $request)
    {
        $request->validate([
            'title' => 'required|string|max:255',
            'file' => 'nullable|prohibits:audio|file|mimes:pdf,jpg,jpeg,png,webp,txt|max:65536',
            'audio' => 'nullable|prohibits:file|file|mimes:mp3,m4a,mp4,wav|extensions:mp3,m4a,wav|max:24414',
            'audio_consent' => 'exclude_without:audio|required_with:audio|accepted',
            'raw_text' => 'nullable|string',
            'language' => ['nullable', Rule::in(array_keys(config('study.languages')))],
        ], [
            'audio_consent.required_with' => config('speech.api_key')
                ? 'Vui lòng đồng ý gửi audio tới OpenAI để chép lời.'
                : 'Cần cấu hình OPENAI_API_KEY trên máy chủ để chép lời audio.',
            'audio_consent.accepted' => 'Vui lòng đồng ý gửi audio tới OpenAI để chép lời.',
        ]);

        $language = $request->input('language') ?? 'en-US';
        $rawText = '';
        $fileType = 'text';

        if ($request->hasFile('audio')) {
            $rawText = app(\App\Services\AudioTranscriber::class)->transcribe($request->file('audio'), $request->ip());
        } elseif ($request->hasFile('file')) {
            $file = $request->file('file');
            $ext = strtolower($file->getClientOriginalExtension());
            if ($ext !== 'pdf' && $file->getSize() > 15 * 1024 * 1024) {
                throw ValidationException::withMessages(['file' => 'Ảnh và TXT tối đa 15 MiB.']);
            }
            if ($ext === 'pdf') {
                $imports = app(\App\Services\PdfImportService::class);
                $id = $language === 'en-US'
                    ? $imports->start($file, $request->input('title'))
                    : $imports->start($file, $request->input('title'), $language);
                $request->session()->put('pdf_imports.' . $id, true);
                return redirect()->route('pdf-import.show', ['id' => $id]);
            }
            $fileType = $ext === 'txt' ? 'text' : 'image';
            if ($fileType === 'image' && $language !== 'en-US') {
                throw ValidationException::withMessages(['file' => 'OCR ảnh trên web hiện đọc tiếng Anh. Hãy dùng TXT, PDF có lớp chữ hoặc dán văn bản.']);
            }
            $rawText = $this->processor->extractText($file);
        } elseif ($request->filled('raw_text')) {
            $rawText = $request->raw_text;
        }

        if (empty(trim($rawText))) {
            return back()->with('error', 'Vui lòng nhập văn bản hoặc chọn file tải lên!');
        }

        // Tách câu tiếng Anh và dịch nghĩa tiếng Việt
        $sentencesList = $language === 'en-US'
            ? $this->processor->processSentencesWithTranslation($rawText)
            : app(BookLessonParser::class)->plain($rawText);

        if (empty($sentencesList)) {
            return back()->with('error', 'Không tìm thấy câu phù hợp để luyện tập!');
        }

        $user = User::firstOrCreate(
            ['email' => 'admin@bbdolphin.com'],
            ['name' => 'Demo User', 'password' => bcrypt('123456')]
        );

        $material = DB::transaction(function () use ($request, $user, $fileType, $rawText, $sentencesList, $language) {
            $material = Material::create([
                'UserID' => $user->id,
                'Title' => $request->title,
                'Language' => $language,
                'FileType' => $fileType,
                'OriginalText' => $rawText,
                'Status' => 'processed'
            ]);

            $order = 1;
            $dataToInsert = [];
            foreach ($sentencesList as $item) {
                $dataToInsert[] = [
                    'MaterialID' => $material->MaterialID,
                    'DayNumber' => Sentence::dayForPosition($order - 1),
                    'TextEn' => $item['text_en'],
                    'TextVi' => $item['text_vi'],
                    'WordCount' => $item['word_count'],
                    'OrderIndex' => $order++,
                    'CreatedAt' => now(),
                ];
            }

            foreach (array_chunk($dataToInsert, 500) as $batch) {
                Sentence::insert($batch);
            }
            return $material;
        });

        return redirect()->route('practice.index', ['material_id' => $material->MaterialID, 'day' => 1])
            ->with('success', 'Đã chia tài liệu thành lộ trình 10 câu/ngày, khoảng 15 phút luyện tập!');
    }

    public function destroy($id)
    {
        $material = Material::findOrFail($id);
        $material->sentences()->delete();
        $material->delete();

        return redirect()->route('practice.index')->with('success', 'Đã xoá bài học!');
    }
}
