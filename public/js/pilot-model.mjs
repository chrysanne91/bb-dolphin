import { matchWords } from './study-model.mjs';

export function pilotAnswers(step, state) {
    if (step.kind === 'intro' || step.kind === 'recall') return [`I'm ${state.name}.`, `I am ${state.name}.`, `My name is ${state.name}.`];
    if (step.kind === 'apply') return [`My card is ${state.colour}.`, `It's ${state.colour}.`, `It is ${state.colour}.`];
    return step.answers || [];
}
export function pilotCheck(step, state, candidates) {
    const answers = pilotAnswers(step, state);
    const results = candidates.filter(value => typeof value === 'string' && value.trim()).flatMap(transcript =>
        answers.map(answer => ({ transcript, ...matchWords(answer, transcript, 'en-US', { strict: true }) })));
    // Câu ngắn có tên/màu: giữ toàn bộ thông tin thay vì cho qua khi thiếu từ chính.
    return results.sort((a,b) => Number(b.correct) - Number(a.correct) || b.score - a.score)[0] || null;
}
export function restorePilot(raw, total) {
    let value = {}; try { value = JSON.parse(raw || '{}') || {}; } catch {}
    const name = typeof value.name === 'string' && /^[\p{L}\p{M}][\p{L}\p{M} '-]{0,29}$/u.test(value.name) ? value.name : 'Mai';
    const stage = Number.isInteger(value.stage) ? Math.max(-1,Math.min(total,value.stage)) : -1;
    return { name, colour: value.colour === 'green' ? 'green' : 'orange', stage };
}
