<?php

namespace Tests\Feature;

use Illuminate\Http\Client\ConnectionException;
use Illuminate\Support\Facades\Http;
use Tests\TestCase;

final class SpeechGradeTest extends TestCase
{
    private function input(): array
    {
        return ['target' => 'I would like a glass of water.', 'translation' => 'Tôi muốn một ly nước.',
            'language' => 'en-US', 'kind' => 'sentence', 'candidates' => ['Can I have some water please?']];
    }

    private function configure(): void
    {
        config(['speech.enabled' => true, 'speech.api_key' => 'unit-test-key',
            'speech.mobile_token' => 'unit-test-connection-token', 'speech.daily_limit' => 10000]);
        Http::preventStrayRequests();
    }

    private function response(bool $correct = true, int $score = 95, string $feedback = 'Bạn truyền đạt đúng ý.'): array
    {
        return ['status' => 'completed', 'output' => [['type' => 'message', 'content' => [
            ['type' => 'output_text', 'text' => json_encode(compact('correct', 'score', 'feedback') + ['candidate' => 0])],
        ]]]];
    }

    public function test_missing_key_does_not_call_openai(): void
    {
        Http::fake();
        config(['speech.enabled' => false, 'speech.api_key' => '']);
        $this->postJson('/speech-grade', $this->input())->assertStatus(503);
        Http::assertNothingSent();
    }

    public function test_semantic_decision_accepts_paraphrase_without_word_overlap_threshold(): void
    {
        $this->configure();
        Http::fake(['api.openai.com/*' => Http::response($this->response(true, 70))]);
        $this->postJson('/speech-grade', $this->input())->assertOk()
            ->assertJsonPath('correct', true)->assertJsonPath('score', 70)
            ->assertJsonPath('semantic', true)->assertJsonPath('transcript', 'Can I have some water please?');
        Http::assertSent(fn ($request) => $request->url() === 'https://api.openai.com/v1/responses'
            && $request['store'] === false && $request['text']['format']['strict'] === true
            && json_decode($request['input'], true)['target'] === $this->input()['target']);
    }

    public function test_mobile_token_is_required_and_never_returns_api_key(): void
    {
        $this->configure();
        Http::fake(['api.openai.com/*' => Http::response($this->response())]);
        $this->postJson('/api/speech-grade', $this->input())->assertStatus(401);
        Http::assertNothingSent();
        $this->withToken('unit-test-connection-token')->postJson('/api/speech-grade', $this->input())
            ->assertOk()->assertJsonMissing(['api_key' => 'unit-test-key']);
    }

    public function test_wrong_answer_feedback_does_not_reveal_reference(): void
    {
        $this->configure();
        Http::fake(['api.openai.com/*' => Http::response($this->response(false, 20, $this->input()['target']))]);
        $this->postJson('/speech-grade', $this->input())->assertOk()
            ->assertJsonPath('correct', false)->assertJsonPath('feedback', 'AI chưa hiểu đúng ý. Hãy thử nói lại.');
    }

    public function test_invalid_input_is_rejected_before_paid_call(): void
    {
        $this->configure();
        Http::fake();
        $data = $this->input();
        $data['candidates'] = [];
        $this->postJson('/speech-grade', $data)->assertUnprocessable();
        Http::assertNothingSent();
        $data['candidates'] = ['named' => 'hello'];
        $this->postJson('/speech-grade', $data)->assertUnprocessable();
    }

    public function test_upstream_rate_limit_timeout_and_invalid_response_are_errors(): void
    {
        $this->configure();
        Http::fake(['api.openai.com/*' => Http::response(['error' => 'rate_limit'], 429)]);
        $this->postJson('/speech-grade', $this->input())->assertStatus(429)->assertJsonMissingPath('correct');
        Http::fake(fn () => throw new ConnectionException('test timeout'));
        $this->postJson('/speech-grade', $this->input())->assertStatus(503)->assertJsonMissingPath('correct');
        Http::fake(['api.openai.com/*' => Http::response(['status' => 'completed', 'output' => []])]);
        $this->postJson('/speech-grade', $this->input())->assertStatus(503);
        Http::fake(['api.openai.com/*' => Http::response(['status' => 'incomplete', 'output' => []])]);
        $this->postJson('/speech-grade', $this->input())->assertStatus(503);
        Http::fake(['api.openai.com/*' => Http::response(['status' => 'completed', 'output' => [
            ['type' => 'message', 'content' => [['type' => 'refusal', 'refusal' => 'test refusal']]],
        ]])]);
        $this->postJson('/speech-grade', $this->input())->assertStatus(503);
    }
}
