import { test } from 'node:test';
import assert from 'node:assert/strict';

test('personal speaking accepts 70 percent but keeps numbers and negation', () => {
    const options = { personalSpeaking: true };
    const target = 'We usually visit the beautiful garden near our home together';
    const partial = 'We usually visit the garden near home';
    assert.equal(matchWords(target, partial, 'en-US', options).score, 70);
    assert.equal(matchWords(target, partial, 'en-US', options).correct, true);
    assert.equal(matchWords(target, 'We visit the garden near home', 'en-US', options).correct, false);
    assert.equal(matchWords(target, partial, 'en-US').correct, false);
    assert.equal(matchWords('I do not want to visit the garden today', 'I do want to visit the garden today', 'en-US', options).correct, false);
    assert.equal(matchWords('We need two tickets for the trip tomorrow', 'We need three tickets for the trip tomorrow', 'en-US', options).correct, false);
    assert.equal(matchWords('I like the garden', 'I like garden', 'en-US', options).correct, true);
});
import { matchWords, reviewPeriod, reviewTasks, shortMeaning, itemScore } from '../../public/js/study-model.mjs';

test('English scoring accepts article and spelling variations while preserving key words', () => {
    assert.equal(matchWords('Bring an umbrella.', 'Bring umbrella', 'en-US').correct, true);
    assert.equal(matchWords('My favourite colour is grey.', 'My favorite color is gray', 'en-US').score, 100);
    assert.equal(matchWords('Bring the umbrella.', 'Bring the bag', 'en-US').correct, false);
    assert.equal(matchWords('Please send two boxes today.', 'Please send two two boxes today', 'en-US').correct, false);
    assert.equal(matchWords('Do not open the window.', 'Do open the window', 'en-US').correct, false);
});

test('word feedback preserves order, duplicates and Unicode', () => {
    const match = matchWords('We study study daily.', 'We study daily', 'en-US');
    assert.equal(match.correct, false);
    assert.equal(match.expected.filter(word => word.matched).length, 3);
    assert.equal(matchWords('こんにちは。元気ですか？', 'こんにちは 元気ですか', 'ja-JP').correct, true);
    assert.equal(matchWords('We practice English every morning.', 'We practice English morning', 'en-US').correct, true);
    assert.equal(matchWords('We do not work on Sundays.', 'We do work on Sundays', 'en-US').correct, false);
    assert.equal(matchWords('I want to buy 2 apples.', 'I want to buy 3 apples', 'en-US').correct, false);
    assert.equal(matchWords('I want to buy 2 apples.', 'I want to buy two apples', 'en-US').correct, true);
    assert.equal(matchWords('exam', 'um exam', 'en-US').correct, true);
    assert.equal(matchWords('exam', 'example', 'en-US').correct, false);
    assert.equal(shortMeaning('Sự di chuyển; Chuyển từ một nơi nào đó đến một nơi khác'), 'Sự di chuyển');
    assert.equal(itemScore(3, false), 100);
    assert.equal(matchWords('I am fine', "I'm fine", 'en-US').correct, true);
    assert.equal(matchWords("I don't know", 'I do not know', 'en-US').score, 100);
    assert.equal(matchWords("I can't go", 'I cannot go', 'en-US').correct, true);
    assert.equal(matchWords("I can't go", 'I can go', 'en-US').correct, false);
    assert.equal(matchWords('We were ready', "We're ready", 'en-US').correct, false);
    assert.equal(matchWords("I'll call you", 'I will call you', 'en-US').correct, true);
    assert.equal(matchWords("I'm fine", 'I am fine', 'en-US').expected.every(item => item.matched), true);
});

test('weekly, monthly and quarterly boundaries use local calendar dates', () => {
    assert.deepEqual(reviewPeriod('week', new Date(2026, 10, 5)), { start: '2026-10-26', end: '2026-11-01' });
    assert.deepEqual(reviewPeriod('week', new Date(2026, 10, 7)), { start: '2026-11-02', end: '2026-11-08' });
    assert.deepEqual(reviewPeriod('month', new Date(2026, 10, 30)), { start: '2026-11-01', end: '2026-11-30' });
    assert.deepEqual(reviewPeriod('quarter', new Date(2027, 0, 1)), { start: '2026-10-01', end: '2026-12-31' });
    const items = [{ text: 'hello', kind: 'word' }, { text: 'Hello', kind: 'word' }];
    const history = {
        previous: { language: 'en-US', date: '2026-10-31', items },
        another: { language: 'fr-FR', date: '2026-10-31', items: [{ text: 'Bonjour', kind: 'word' }] },
        current: { language: 'en-US', date: '2026-11-05', items: [{ text: 'Today', kind: 'word' }] },
    };
    assert.deepEqual(reviewTasks(history, reviewPeriod('month', new Date(2026, 10, 5)), 'en-US', 'Ôn'), [
        { text: 'hello', kind: 'word', hidden: true, phase: 'Ôn' },
    ]);
});

class Element {
    children = [];
    events = {};
    hidden = false;
    value = '';
    textContent = '';
    dataset = {};
    addEventListener(event, action) { this.events[event] = action; }
    click() { this.events.click?.(); }
    setAttribute() {}
    querySelectorAll() { return []; }
    replaceChildren() { this.children = []; this.textContent = ''; }
    append(child) { this.children.push(child); }
    add(child) { this.append(child); }
}

test('resumes progress, flips word cards, reveals after two misses and retries wrong items once', async t => {
    const data = {
        material: 1, day: 1, slot: { mode: 'daily', first: 1, last: 1 }, language: 'en-US',
        sentences: Array.from({ length: 10 }, (_, index) => ({ id: index, text: 'We practice conversation today.' })),
    };
    const storage = new Map();
    let recognizer;
    const spoken = [];
    class Recognition {
        start() { recognizer = this; }
        abort() {}
    }
    const browser = {
        addEventListener() {},
        SpeechRecognition: Recognition,
        speechSynthesis: {
            getVoices: () => [{ lang: 'en-US', name: 'Test voice', voiceURI: 'test', localService: true }],
            addEventListener() {}, cancel() {},
            speak: item => { spoken.push(item.text); queueMicrotask(() => item.onend?.()); },
        },
    };
    const globals = {
        window: browser,
        SpeechSynthesisUtterance: class { constructor(text) { this.text = text; } },
        fetch: async () => ({ ok: true, json: async () => ({ we: 'chúng tôi', conversation: 'cuộc trò chuyện' }) }),
        Option: Element,
        localStorage: { getItem: key => storage.get(key) ?? null, setItem: (key, value) => storage.set(key, value) },
    };
    for (const [name, value] of Object.entries(globals)) {
        const previous = globalThis[name];
        globalThis[name] = value;
        t.after(() => { globalThis[name] = previous; });
    }
    function page() {
        const elements = new Map();
        const get = id => {
            if (!elements.has(id)) elements.set(id, new Element());
            return elements.get(id);
        };
        get('study-data').textContent = JSON.stringify(data);
        get('daily').dataset.round = 'daily';
        globalThis.document = {
            getElementById: get,
            querySelector: () => get('daily'),
            querySelectorAll: selector => selector === '[data-round]' ? [get('daily')] : [],
            createElement: () => new Element(),
            createTextNode: text => ({ textContent: text }),
        };
        return id => get('study-' + id);
    }
    t.after(() => { delete globalThis.document; });
    let el = page();
    await import('../../public/js/study-game.js?first');
    assert.match(el('step').textContent, /Luyện câu · 1\/10/);
    assert.equal(spoken[0], data.sentences[0].text);
    assert.equal(el('next').hidden, false);
    const originalFetch = globalThis.fetch;
    globalThis.fetch = async () => ({ ok: true, json: async () => ({ we: 'chúng tôi', conversation: 'cuộc trò chuyện' }) });
    t.after(() => { globalThis.fetch = originalFetch; });
    el('answer').children.find(child => child.textContent === 'We').click();
    await new Promise(resolve => setImmediate(resolve));
    assert.equal(el('word-title').textContent, 'We');
    assert.equal(el('word-meaning').textContent, 'chúng tôi');
    assert.equal(spoken.at(-1), 'We');
    function say(text) {
        el('mic').click();
        recognizer.onresult({ resultIndex: 0, results: [[{ transcript: text }]] });
        recognizer.onend();
    }
    for (let index = 0; index < 3; index++) {
        say(data.sentences[index].text);
        el('next').click();
    }
    el = page();
    await import('../../public/js/study-game.js?resume');
    assert.match(el('step').textContent, /Luyện câu · 4\/10/);
    const saved = () => JSON.parse(storage.get('bb_study_session_v1_1_1'));
    let flashed = false;
    while (!saved().tasks[saved().index].hidden) {
        if (saved().tasks[saved().index].kind === 'word') {
            flashed = true;
            assert.equal(el('flashcard').hidden, false);
            assert.equal(el('flashcard-front').textContent, 'cuộc trò chuyện');
            assert.equal(el('flashcard-back').textContent, '');
            assert.equal(el('answer').hidden, true);
            assert.equal(el('replay').hidden, true);
            say('wrong answer');
            assert.equal(el('flashcard-inner').dataset.flipped, 'false');
            const index = saved().index;
            say(saved().tasks[index].text);
            assert.equal(el('flashcard-inner').dataset.flipped, 'true');
            assert.equal(el('flashcard-back').textContent, saved().tasks[index].text);
            await new Promise(resolve => setTimeout(resolve, 2300));
            assert.equal(saved().index, index + 1, 'Correct flashcard must advance automatically');
            continue;
        }
        say(saved().tasks[saved().index].text);
        el('next').click();
    }
    assert.equal(el('answer').hidden, true);
    assert.equal(el('answer').textContent, '');
    const wrongIndex = saved().index;
    say('something else');
    assert.equal(el('flashcard-back').textContent, '');
    say('something else');
    assert.equal(saved().failed, true);
    assert.equal(el('flashcard-back').textContent, saved().tasks[saved().index].text);
    assert.equal(el('flashcard-inner').dataset.flipped, 'true');
    await new Promise(resolve => setTimeout(resolve, 2300));
    assert.equal(saved().index, wrongIndex + 1);
    const previous = saved().index;
    const nextSpeech = spoken.length;
    el('next').click();
    assert.equal(saved().index, previous + 1);
    assert.equal(saved().marks[previous], 0);
    assert.ok(spoken.length > nextSpeech, 'Next item must read automatically');
    while (!saved().retryStarted) el('next').click();
    const length = saved().tasks.length;
    assert.equal(saved().tasks[saved().index].retryOf, wrongIndex);
    say(saved().tasks[saved().index].text);
    assert.equal(saved().marks[wrongIndex], 100, 'Successful retry must update original score');
    el('next').click();
    const retryIndex = saved().index;
    say('wrong answer');
    say('wrong answer');
    assert.equal(saved().failed, true);
    assert.equal(el('answer').hidden, false);
    await new Promise(resolve => setTimeout(resolve, 2300));
    assert.equal(saved().index, retryIndex + 1);
    while (saved().index < saved().tasks.length) el('next').click();
    assert.equal(saved().tasks.length, length, 'Failed retries must not create another round');
    assert.equal(el('result').hidden, false);
    storage.delete('bb_study_session_v1_1_1');
    storage.set('bb_grade_mode', 'semantic');
    el = page();
    el('ai-config').textContent = JSON.stringify({ ready: true, endpoint: '/speech-grade' });
    globalThis.fetch = async url => url === '/speech-grade'
        ? { ok: false, json: async () => ({ message: 'AI unavailable' }) }
        : { ok: true, json: async () => ({ conversation: 'cuộc trò chuyện' }) };
    await import('../../public/js/study-game.js?online');
    say('We chat every day');
    await new Promise(resolve => setImmediate(resolve));
    assert.equal(saved().attempts, 0, 'Network failure must not consume a speaking attempt');
    globalThis.fetch = async () => ({ ok: true, json: async () => ({ correct: true, score: 70,
        transcript: 'We chat every day', feedback: 'Đúng ý.' }) });
    say('We chat every day');
    await new Promise(resolve => setImmediate(resolve));
    assert.equal(saved().passed, true, 'AI semantic decision must override literal word overlap');
    assert.equal(saved().marks[0], 70);
    el('next').click();
    let release;
    globalThis.fetch = () => new Promise(resolve => { release = resolve; });
    say('Delayed AI result');
    el('next').click();
    release({ ok: true, json: async () => ({ correct: true, score: 99,
        transcript: 'Delayed AI result', feedback: 'Đúng ý.' }) });
    await new Promise(resolve => setImmediate(resolve));
    assert.equal(saved().index, 2);
    assert.equal(saved().attempts, 0, 'Stale grade must not modify the next item');
});
