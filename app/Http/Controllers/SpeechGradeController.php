<?php

namespace App\Http\Controllers;

use App\Services\SemanticSpeechGrader;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;
use Symfony\Component\HttpKernel\Exception\HttpException;

final class SpeechGradeController extends Controller
{
    public function web(Request $request, SemanticSpeechGrader $grader)
    {
        return $this->respond($request, $grader);
    }

    public function mobile(Request $request, SemanticSpeechGrader $grader)
    {
        $token = (string) config('speech.mobile_token');
        if ($token === '' || !hash_equals($token, (string) $request->bearerToken())) {
            return response()->json(['message' => 'Kết nối AI chưa được cấp quyền. Kiểm tra mã kết nối.'], 401);
        }
        return $this->respond($request, $grader);
    }

    private function respond(Request $request, SemanticSpeechGrader $grader)
    {
        $data = $request->validate([
            'target' => 'required|string|max:1500',
            'translation' => 'nullable|string|max:1500',
            'language' => ['required', Rule::in(array_keys(config('study.languages')))],
            'kind' => ['required', Rule::in(['sentence', 'word'])],
            'candidates' => 'required|array|min:1|max:3',
            'candidates.*' => 'required|string|max:1500',
        ]);
        if (!array_is_list($data['candidates'])) {
            return response()->json(['message' => 'Danh sách câu nhận dạng chưa hợp lệ.'], 422);
        }
        try {
            return response()->json($grader->grade($data))->header('Cache-Control', 'no-store');
        } catch (HttpException $exception) {
            return response()->json(['message' => $exception->getMessage()], $exception->getStatusCode());
        }
    }
}
