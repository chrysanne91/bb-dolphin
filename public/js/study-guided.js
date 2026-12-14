import { matchWords, words } from './study-model.mjs';
import { studyAudio } from './study-audio.js';

const guidance = {
    'first-hello': 'Dùng “Good morning” để chào vào buổi sáng. Khi giới thiệu, dùng “My name is” rồi nói tên mình.',
    'check-in': 'Dùng “How is your day going?” để hỏi thăm. Dùng “I am” với tính từ, hoặc “I feel” để nói mình cảm thấy thế nào.',
    'count-and-pay': 'Dùng “How much are” để hỏi giá nhiều món. Khi mua vé, đặt số đếm ngay trước “tickets”.',
    'about-me': 'Dùng “I am from” để nói quê quán và “I live near” để nói nơi mình ở. Sau “enjoy”, dùng động từ thêm -ing.',
    family: 'Dùng “my” trước danh từ chỉ người thân. Với “my sister”, động từ ở hiện tại đơn thường thêm -s.',
    cafe: 'Mở đầu lời gọi món hoặc xin hóa đơn bằng “Could I have” hoặc “Could we have”. Dùng “Does … contain” để hỏi về thành phần.',
    'daily-routine': 'Dùng hiện tại đơn với “usually” cho thói quen, “am” + động từ -ing với việc đang làm và quá khứ đơn với “yesterday”.',
    'find-the-way': 'Dùng “Is … far from here?” để hỏi khoảng cách. Khi chỉ đường, mở đầu trực tiếp bằng “Go” hoặc “Turn”.',
    'make-plans': 'Hỏi người kia có rảnh bằng “Are you free …?”. Dùng “going to” cho kế hoạch đã định và “Could we” để đề nghị đổi lịch.',
    'shop-and-compare': 'Dùng “larger” hoặc “smaller” để nói về cỡ. Khi so sánh hai món, đặt “than” trước món thứ hai.',
    'weather-and-health': 'Dùng “might” + động từ để nói điều có thể xảy ra. Dùng “since” trước mốc bắt đầu một tình trạng còn tiếp diễn.',
    'home-and-rules': 'Dùng “take turns” + động từ -ing khi thay phiên làm việc. Dùng “must” để nêu quy định bắt buộc.',
    'past-memories': 'Dùng “used to” kể thói quen cũ. Dùng “were …-ing when” khi một việc khác xen vào, và “had” + phân từ cho việc xảy ra trước.',
    'trip-changes': 'Nêu sự cố rồi nối kết quả bằng “so”. Dùng “Could you” để nhờ đổi lịch và “If …, we will …” để nêu phương án dự phòng.',
    'polite-request': 'Sau “Would you mind”, dùng động từ -ing. Khi từ chối lời mời, cảm ơn trước rồi giải thích ngắn bằng “but”.',
    'report-a-story': 'Dùng “said” hoặc “told us” để kể lại lời người khác. “Already” nhấn mạnh việc đã làm, còn “not … yet” nói việc chưa làm.',
    'own-a-mistake': 'Dùng “should have” + phân từ để nói điều lẽ ra nên làm. Dùng “What I meant was” để giải thích lại ý mình.',
    'recommend-a-film': 'Nối hai nhận xét trái chiều bằng “but”. Dùng “worth watching” để nói phim đáng xem và “recommend it to” để nói bạn giới thiệu cho ai.',
    'first-shift': 'Dùng “Could you show me” để nhờ hướng dẫn. Trong câu hỏi gián tiếp, nói “where the team keeps” theo thứ tự chủ ngữ rồi động từ.',
    'team-deadline': 'Nối hai phần việc bằng “if” để đề xuất phân công. Dùng “need to be checked” khi muốn nhấn mạnh việc cần làm.',
    'support-request': 'Mô tả sự cố lặp lại bằng “keeps” + động từ -ing, rồi dùng “Could you” để đề nghị hỗ trợ.',
    'job-interview': 'Khi phỏng vấn, dùng “In my previous role” để dẫn vào ví dụ cụ thể. Dùng “Could you tell me how…” để hỏi thêm về công việc.',
    'present-a-proposal': 'Nói trước trình tự trình bày bằng “I will start with”. Dùng “Although” để cân nhắc hai mặt rồi chốt bằng “My recommendation is to”.',
    'reach-agreement': 'Dùng “Would you consider” để đưa ra phương án. Dùng “To recap” để nhắc lại những gì hai bên đã thống nhất.',
    'tradition-and-change': 'Dùng “even when” để thừa nhận hoàn cảnh thay đổi. Dùng “What matters to me is” để nêu điều mình coi trọng.',
    'tech-and-media': 'Dùng “without” + động từ -ing để chỉ điều chưa đạt. Khi phân biệt hai cách giải thích, dùng “rather than”.',
    'work-life': 'Dùng “but” để nêu mặt còn lại. Mẫu “would rather … than …” cho thấy bạn ưu tiên lựa chọn nào.',
    'city-choices': 'Dùng “If … had …, … might … now” để liên hệ một quyết định trong quá khứ với kết quả có thể khác ở hiện tại.',
};

// Mỗi chỗ trống được chọn để kiểm tra đúng cấu trúc của bài.
const grammar = {
    'first-hello': ['Giới thiệu với “My name is”', 'is'],
    'check-in': ['“Be” + tính từ', 'am'],
    'count-and-pay': ['Số đếm + danh từ số nhiều', 'three'],
    'about-me': ['Giới từ chỉ vị trí “near”', 'near'],
    family: ['Hiện tại đơn và ngày trong tuần', 'on'],
    cafe: ['Câu hỏi với “Does”', 'Does'],
    'daily-routine': ['Hiện tại tiếp diễn', 'am'],
    'find-the-way': ['Câu mệnh lệnh chỉ đường', 'turn'],
    'make-plans': ['Kế hoạch với “be going to”', 'are'],
    'shop-and-compare': ['So sánh hơn với “than”', 'than'],
    'weather-and-health': ['Hiện tại hoàn thành với “since”', 'since'],
    'home-and-rules': ['“Take turns” + động từ -ing', 'cleaning'],
    'past-memories': ['Quá khứ tiếp diễn với “when”', 'were'],
    'trip-changes': ['Đề nghị lịch sự với “Could you”', 'Could'],
    'polite-request': ['“Thanks for” + động từ -ing', 'inviting'],
    'report-a-story': ['“Would” trong câu tường thuật', 'would'],
    'own-a-mistake': ['Giải thích lại với “What I meant was”', 'meant'],
    'recommend-a-film': ['“Worth” + động từ -ing', 'watching'],
    'first-shift': ['Tương lai tiếp diễn', 'meeting'],
    'team-deadline': ['“Need to be” + phân từ', 'checked'],
    'support-request': ['Nhờ hỗ trợ với “Could you”', 'Could'],
    'job-interview': ['Nêu điểm nổi bật với “What … was”', 'was'],
    'present-a-proposal': ['Nối hai ý trái chiều bằng “Although”', 'Although'],
    'reach-agreement': ['Bất đồng lịch sự với “but”', 'but'],
    'tradition-and-change': ['Nhấn trọng tâm với “What matters”', 'whether'],
    'tech-and-media': ['“Before” + động từ -ing', 'sharing'],
    'work-life': ['Chọn ưu tiên với “would rather … than”', 'rather'],
    'city-choices': ['Nêu khả năng bằng “could” và “might”', 'might'],
};

const guidedLesson = JSON.parse(document.getElementById('study-data').textContent);
const guidedEl = id => document.getElementById('guided-' + id);
const guidedStatus = message => { guidedEl('status').textContent = message; };
const guidedAudio = studyAudio(guidedLesson.language, guidedEl('voice'), guidedEl('speed'), guidedStatus, { wholeSample: true });
const [model, cloze, response] = guidedLesson.sentences;
const slug = guidedLesson.material.replace(/^roadmap-en-/, '');
const note = guidance[slug];
const [grammarTitle, grammarAnswer] = grammar[slug];
const blankTokens = words(cloze.text, guidedLesson.language);
const blank = blankTokens.find(item => item.text === grammarAnswer);
const exercises = [
    {
        label: 'Ngữ pháp · Điền từ',
        prompt: cloze.text.slice(0, blank.index) + '____' + cloze.text.slice(blank.index + blank.text.length),
        target: cloze.text,
        short: blank.text,
    },
    { label: 'Luyện nói · Vận dụng', prompt: 'Diễn đạt bằng tiếng Anh: ' + response.translation, target: response.text },
];
const progressId = 'bb_guided_progress_v1_' + guidedLesson.material;
const resultPanel = document.getElementById('study-result');
let position = 0;
let awaitingNext = false;
try { position = Math.max(0, Math.min(exercises.length + 1, Number(localStorage.getItem(progressId)) || 0)); }
catch { /* Vẫn học được khi không có bộ nhớ cục bộ. */ }

function saveGuidedProgress() {
    try { localStorage.setItem(progressId, String(position)); } catch { /* Tiến độ giữ trong trang. */ }
}

function renderGuided() {
    const practicing = position > 0 && position <= exercises.length;
    guidedEl('teaching').hidden = position !== 0;
    guidedEl('practice').hidden = !practicing;
    resultPanel.hidden = position <= exercises.length;
    guidedEl('teaching-stage').setAttribute('aria-current', position === 0 ? 'step' : 'false');
    guidedEl('practice-stage').setAttribute('aria-current', practicing ? 'step' : 'false');
    window.BBDolphin?.showLessonResult?.(!resultPanel.hidden);
    guidedStatus('');
    if (!practicing) return;
    const exercise = exercises[position - 1];
    guidedEl('step').textContent = position + '/' + exercises.length + ' · ' + exercise.label;
    guidedEl('question').textContent = exercise.prompt;
    guidedEl('answer').hidden = guidedEl('correction').hidden = guidedEl('next').hidden = true;
    guidedEl('input').value = '';
    awaitingNext = false;
}

function checkGuided(candidates) {
    if (awaitingNext || position < 1 || position > exercises.length) return;
    const exercise = exercises[position - 1];
    const checked = candidates.filter(text => typeof text === 'string' && text.trim()).map(text => {
        const match = matchWords(exercise.target, text, guidedLesson.language);
        const shortMatch = exercise.short && matchWords(exercise.short, text, guidedLesson.language).correct;
        // Bài điền từ phải có đúng từ bị khuyết, kể cả khi người học nói cả câu.
        const correct = exercise.short ? shortMatch || (match.score === 100 && match.correct) : match.correct;
        return { ...match, correct, text };
    });
    const best = checked.sort((a, b) => Number(b.correct) - Number(a.correct) || b.score - a.score)[0];
    if (!best) return;
    const missing = best.expected.find(word => !word.matched)?.text;
    guidedEl('answer').textContent = best.text;
    guidedEl('answer').hidden = false;
    guidedEl('feedback').textContent = best.correct ? 'Đúng rồi. Nghe lại câu hoàn chỉnh nếu bạn muốn.'
        : exercise.short ? 'Chỗ trống cần từ “' + exercise.short + '”. Nghe cả câu rồi thử lại.'
            : missing ? 'Máy chưa nhận ra “' + missing + '”. Nghe câu mẫu rồi thử nói hoặc gõ lại.'
                : 'Một số từ máy nghe được khác câu mẫu. Nghe lại rồi thử lần nữa.';
    guidedEl('correct-model').textContent = exercise.target;
    guidedEl('correction').hidden = false;
    guidedEl('next').hidden = !best.correct;
    awaitingNext = best.correct;
    guidedStatus('');
    if (!best.correct) guidedAudio.play(exercise.target);
}

guidedEl('title').textContent = guidedLesson.title;
guidedEl('grammar').textContent = grammarTitle;
guidedEl('note').textContent = note;
guidedEl('example').textContent = model.text;
guidedEl('meaning').textContent = model.translation;
guidedEl('listen').onclick = () => guidedAudio.play(model.text);
guidedEl('start').onclick = () => { guidedAudio.stop(); position = 1; saveGuidedProgress(); renderGuided(); };
guidedEl('mic').onclick = () => {
    if (awaitingNext || guidedAudio.isListening()) return;
    guidedEl('mic').disabled = true;
    guidedStatus('Đang nghe câu trả lời…');
    guidedAudio.listen(checkGuided, () => { guidedEl('mic').disabled = false; });
};
guidedEl('type').onclick = () => {
    const form = guidedEl('form');
    form.hidden = !form.hidden;
    guidedEl('type').setAttribute('aria-expanded', String(!form.hidden));
    if (!form.hidden) guidedEl('input').focus();
};
guidedEl('form').onsubmit = event => {
    event.preventDefault();
    guidedAudio.stop();
    guidedEl('mic').disabled = false;
    checkGuided([guidedEl('input').value]);
};
guidedEl('replay').onclick = () => guidedAudio.play(exercises[position - 1].target);
guidedEl('next').onclick = () => {
    if (!awaitingNext) return;
    guidedAudio.stop();
    position++;
    saveGuidedProgress();
    if (position > exercises.length) {
        try { localStorage.setItem('bb_study_completed_' + guidedLesson.material + '_1', '1'); } catch { /* Có thể lưu qua Android. */ }
        window.BBDolphin?.completeDay?.(1);
    }
    renderGuided();
};
guidedEl('reset').onclick = () => { position = 0; saveGuidedProgress(); renderGuided(); };
window.addEventListener('pagehide', () => guidedAudio.stop());
renderGuided();
