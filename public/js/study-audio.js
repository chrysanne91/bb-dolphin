import { words } from './study-model.mjs';

export function studyAudio(language, voiceSelect, speedSelect, notice, { wholeSample = false } = {}) {
    const native = window.BBDolphin;
    const synthesis = window.speechSynthesis;
    const Recognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    let voices = [], generation = 0, micSequence = 0, timer, mic, utterance, queuedSpeech;
    let recorder, recordGeneration = 0, recordTimer, recordingUrl, player;
    let blockedSpeech;
    const voiceKey = 'bb_study_voice_' + language;
    const speedKey = 'bb_study_speed';
    const read = key => { try { return localStorage.getItem(key); } catch { return null; } };
    const write = (key, value) => { try { localStorage.setItem(key, value); } catch { /* tùy chọn vẫn dùng trong phiên */ } };
    function populate() {
        const selected = native?.preferredVoice ? native.preferredVoice() : voiceSelect.value || read(voiceKey);
        const base = language.split('-')[0].toLowerCase();
        voices = (native ? JSON.parse(native.voices()) : synthesis?.getVoices() || []).filter(voice => voice.lang.replace('_', '-').toLowerCase().split('-')[0] === base)
            .sort((a, b) => Number(b.lang === language) - Number(a.lang === language) || Number(b.localService) - Number(a.localService));
        voiceSelect.replaceChildren();
        voiceSelect.add(new Option(voices.length ? 'Tự chọn giọng theo ngôn ngữ' : 'Giọng hệ thống · ' + language, ''));
        for (const voice of voices) voiceSelect.add(new Option(voice.name + ' · ' + voice.lang, voice.voiceURI));
        voiceSelect.value = voices.some(voice => voice.voiceURI === selected) ? selected : '';
    }
    populate();
    synthesis?.addEventListener('voiceschanged', () => { populate(); queuedSpeech?.(); });
    // Trình duyệt yêu cầu tương tác đầu tiên trước khi cho phép tự đọc.
    const unlock = () => { const retry = blockedSpeech; blockedSpeech = null; retry?.(); };
    window.addEventListener('pointerdown', unlock);
    window.addEventListener('keydown', unlock);
    if (native) window.bbStudyVoicesChanged = () => { populate(); queuedSpeech?.(); };
    speedSelect.value = ['paced', 'steady', 'normal'].includes(read(speedKey)) ? read(speedKey) : 'paced';
    voiceSelect.addEventListener('change', () => {
        write(voiceKey, voiceSelect.value);
        native?.selectVoice?.(voiceSelect.value);
    });
    speedSelect.addEventListener('change', () => write(speedKey, speedSelect.value));

    function stopAudio() {
        generation++;
        clearTimeout(timer);
        queuedSpeech = null;
        blockedSpeech = null;
        if (native) native.stopPlayback();
        else synthesis?.cancel();
        utterance = null;
        player?.pause();
    }
    function stop() {
        stopAudio();
        recordGeneration++;
        if (recorder?.state === 'recording') recorder.stop();
        if (mic) {
            const old = mic;
            mic = null;
            old.abort();
        }
    }
    function play(text, onDone = () => {}, waitForVoices = true) {
        stopAudio();
        if (native && waitForVoices && !native.voicesReady()) {
            // Đợi Android nạp giọng đã lưu trước khi tự đọc câu đầu tiên.
            queuedSpeech = () => play(text, onDone, false);
            timer = setTimeout(() => queuedSpeech?.(), 1800);
            return;
        }
        if (!native && synthesis && waitForVoices && !voices.length) {
            queuedSpeech = () => play(text, onDone, false);
            timer = setTimeout(() => queuedSpeech?.(), 700);
            return;
        }
        if (!native && !synthesis) {
            notice('Trình duyệt chưa hỗ trợ đọc mẫu.');
            onDone('Không có giọng đọc khả dụng.');
            return;
        }
        const token = generation;
        const selected = voices.find(voice => voice.voiceURI === voiceSelect.value) || voices[0];
        const rate = speedSelect.value === 'normal' ? 1 : speedSelect.value === 'steady' ? 0.88 : 0.94;
        const parts = [];
        if (speedSelect.value === 'paced' && (!native || (voices.length && !wholeSample))) {
            // Giữ tốc độ phát âm gần tự nhiên và cho thời gian nghe bằng khoảng nghỉ.
            const tokens = words(text, language);
            let start = 0;
            for (let i = 5; i < tokens.length; i += 5) {
                const end = tokens[i].index;
                parts.push(text.slice(start, end).trim());
                start = end;
            }
            parts.push(text.slice(start).trim());
        } else parts.push(text);
        function next() {
            if (token !== generation) return;
            if (!parts.length) {
                utterance = null;
                onDone();
                return;
            }
            const part = parts.shift();
            if (native) {
                window.bbStudyAudio = (id, error) => {
                    if (token !== generation || id !== token) return;
                    if (error) {
                        notice(error);
                        onDone(error);
                    } else timer = setTimeout(next, parts.length ? 320 : 0);
                };
                native.speak(part, rate, voiceSelect.value, token);
                return;
            }
            utterance = new SpeechSynthesisUtterance(part);
            utterance.lang = selected?.lang || language;
            if (selected) utterance.voice = selected;
            utterance.rate = rate;
            utterance.onend = () => {
                if (token === generation) timer = setTimeout(next, parts.length ? 320 : 0);
            };
            utterance.onerror = event => {
                if (token !== generation) return;
                if (event.error === 'not-allowed') {
                    blockedSpeech = () => play(text, onDone);
                    notice('Chạm vào bài học để bật đọc mẫu tự động.');
                } else notice('Không phát được giọng mẫu. Bấm biểu tượng loa hoặc chọn giọng khác.');
                onDone(event.error || 'Không phát được giọng mẫu.');
            };
            synthesis.speak(utterance);
        }
        next();
    }
    function listen(onResult, onEnd) {
        if (mic) {
            mic.stop();
            return;
        }
        stopAudio();
        if (native) {
            nativeCapture(onResult, onEnd, false);
            return;
        }
        if (!Recognition) {
            notice('Trình duyệt chưa hỗ trợ nhận dạng giọng nói. Hãy mở bằng Chrome hoặc Edge có hỗ trợ micro.');
            onEnd();
            return;
        }
        const active = new Recognition();
        mic = active;
        active.lang = language;
        active.maxAlternatives = 3;
        active.onresult = event => {
            if (mic !== active) return;
            const candidates = Array.from(event.results[event.resultIndex], item => item.transcript).filter(text => text.trim());
            if (candidates.length) onResult(candidates);
        };
        active.onerror = event => {
            if (mic !== active) return;
            notice(event.error === 'not-allowed' ? 'Hãy cho phép trang dùng micro rồi thử lại.'
                : event.error === 'no-speech' ? 'Chưa nghe thấy lời nói. Bạn thử lại nhé.'
                    : 'Nhận dạng giọng nói bị gián đoạn. Kiểm tra micro, kết nối hoặc ngôn ngữ rồi thử lại.');
        };
        active.onend = () => {
            if (mic !== active) return;
            mic = null;
            onEnd();
        };
        try { active.start(); } catch {
            mic = null;
            notice('Chưa mở được micro. Bạn thử lại nhé.');
            onEnd();
        }
    }
    function nativeCapture(onResult, onEnd, solo) {
        const id = ++micSequence;
        const active = {
            stop: () => native.finishListen(id),
            abort: () => native.cancelListen(id),
        };
        mic = active;
        window.bbStudyMic = (resultId, candidates, message, finished) => {
            if (mic !== active || id !== resultId) return;
            if (message) notice(message);
            if (!finished) return;
            mic = null;
            if (candidates.length) onResult(candidates);
            onEnd(solo && message === 'Đã ghi bài nói.');
        };
        if (solo) native.recordSolo(id);
        else native.listen(id);
    }

    async function record(onEnd) {
        if (mic) { mic.stop(); return; }
        if (recorder?.state === 'recording') { recorder.stop(); return; }
        stopAudio();
        if (native) {
            nativeCapture(() => {}, onEnd, true);
            return;
        }
        if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder !== 'function') {
            notice('Trình duyệt chưa hỗ trợ ghi âm.');
            onEnd(false);
            return;
        }
        const token = ++recordGeneration;
        let stream;
        try {
            stream = await navigator.mediaDevices.getUserMedia({ audio: true });
            if (token !== recordGeneration) {
                stream.getTracks().forEach(track => track.stop());
                return;
            }
            const active = new MediaRecorder(stream);
            const chunks = [];
            recorder = active;
            active.ondataavailable = event => { if (event.data.size) chunks.push(event.data); };
            active.onstop = () => {
                clearTimeout(recordTimer);
                stream.getTracks().forEach(track => track.stop());
                if (recorder === active) recorder = null;
                if (token !== recordGeneration) return;
                if (recordingUrl) URL.revokeObjectURL(recordingUrl);
                recordingUrl = chunks.length ? URL.createObjectURL(new Blob(chunks, { type: active.mimeType })) : null;
                notice(recordingUrl ? 'Đã ghi bài nói.' : 'Chưa thu được bản ghi.');
                onEnd(!!recordingUrl);
            };
            active.start();
            notice('Đang ghi âm, tối đa một phút.');
            recordTimer = setTimeout(() => { if (active.state === 'recording') active.stop(); }, 60000);
        } catch {
            stream?.getTracks().forEach(track => track.stop());
            if (token !== recordGeneration) return;
            recorder = null;
            notice('Chưa ghi âm được. Hãy kiểm tra quyền micro.');
            onEnd(false);
        }
    }

    function replayRecording() {
        stopAudio();
        if (native) {
            native.replayRecording();
        } else if (recordingUrl) {
            player = new Audio(recordingUrl);
            player.play().catch(() => notice('Chưa phát được bản ghi.'));
        }
    }
    return { play, stop, listen, record, replayRecording, isListening: () => !!mic || recorder?.state === 'recording' };
}
