import { test } from 'node:test';
import assert from 'node:assert/strict';
import { studyGrading } from '../../public/js/study-grading.js';

function setup(t, ready = true, native) {
    const elements = new Map();
    const get = id => {
        if (!elements.has(id)) elements.set(id, { value: '', textContent: '', events: {},
            addEventListener(event, fn) { this.events[event] = fn; } });
        return elements.get(id);
    };
    get('study-ai-config').textContent = JSON.stringify({ ready, endpoint: '/speech-grade' });
    const globals = { window: { BBDolphin: native }, document: { getElementById: get,
        querySelector: () => ({ content: 'test-csrf-token' }) },
        localStorage: { getItem: () => null, setItem() {} }, fetch: globalThis.fetch };
    for (const [key, value] of Object.entries(globals)) {
        const old = globalThis[key];
        globalThis[key] = value;
        t.after(() => { globalThis[key] = old; });
    }
    const client = studyGrading();
    t.after(client.cancel);
    return { client, get };
}

test('web sends recognized text and accepts the semantic boolean without a score cutoff', async t => {
    const { client } = setup(t);
    globalThis.fetch = async (url, request) => {
        assert.equal(url, '/speech-grade');
        assert.equal(request.headers['X-CSRF-TOKEN'], 'test-csrf-token');
        assert.equal(JSON.parse(request.body).target, 'I would like some water');
        return { ok: true, json: async () => ({ correct: true, score: 70,
            transcript: 'Water please', feedback: 'Đúng ý.' }) };
    };
    const result = await client.grade({ text: 'I would like some water', kind: 'sentence' }, 'en-US', ['Water please']);
    assert.equal(result.correct, true);
    assert.equal(result.semantic, true);
});

test('missing configuration and HTTP errors do not manufacture a wrong grade', async t => {
    const { client } = setup(t, false);
    globalThis.fetch = () => { throw new Error('must not call'); };
    await assert.rejects(client.grade({ text: 'hello' }, 'en-US', ['hello']), /cấu hình/);
});

test('native cancellation ignores an old callback', async t => {
    let id;
    const native = { aiConfigured: () => true, cancelGrade() {},
        grade(payload, token) { id = token; assert.equal(JSON.parse(payload).target, 'hello'); } };
    const { client } = setup(t, true, native);
    const pending = client.grade({ text: 'hello' }, 'en-US', ['hi']);
    const rejected = assert.rejects(pending, error => error.name === 'AbortError');
    client.cancel();
    window.bbStudyGrade(id, { correct: true, score: 99, transcript: 'hi', feedback: 'Đúng.' });
    await rejected;
});

test('personal speaking falls back on network failure and missing configuration', async t => {
    const { client } = setup(t);
    let count = 0;
    globalThis.fetch = async () => { throw new TypeError('network unavailable'); };
    const offline = () => { count++; return { correct: true, score: 70, transcript: 'water please' }; };
    const result = await client.assess({ text: 'some water please' }, 'en-US', ['water please'], offline);
    assert.equal(result.offlineFallback, true); assert.equal(result.score, 70); assert.equal(count, 1);
});

test('personal speaking can grade locally without a configured service', async t => {
    const { client } = setup(t, false);
    globalThis.fetch = async () => { throw new Error('must not send user data'); };
    const result = await client.assess({ text: 'hello' }, 'en-US', ['hello'], () => ({ correct: true, score: 100, transcript: 'hello' }));
    assert.equal(result.semantic, false); assert.equal(result.offlineFallback, true);
});

test('a valid online rejection is preserved instead of being passed offline', async t => {
    const { client } = setup(t);
    globalThis.fetch = async () => ({ ok: true, json: async () => ({ correct: false, score: 50, transcript: 'no water', feedback: 'Khác ý.' }) });
    const result = await client.assess({ text: 'some water' }, 'en-US', ['no water'], () => { throw new Error('must not use fallback'); });
    assert.equal(result.correct, false); assert.equal(result.semantic, true);
});

test('cancelled personal grading never falls back on a stale recording', async t => {
    const native = { aiConfigured: () => true, cancelGrade() {}, grade() {} };
    const { client } = setup(t, true, native);
    const pending = client.assess({ text: 'hello' }, 'en-US', ['hello'], () => { throw new Error('must not use stale result'); });
    const rejected = assert.rejects(pending, error => error.name === 'AbortError');
    client.cancel(); await rejected;
});
