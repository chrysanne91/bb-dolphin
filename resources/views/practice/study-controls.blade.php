<section class="study-game" aria-label="Bài luyện phản xạ">
    <p id="study-status" role="status"></p>
    <div id="study-card" hidden>
        <div class="study-lesson-top">
            <progress id="study-progress" value="0" max="1" aria-label="Tiến độ bài luyện"></progress>
            <p id="study-live-score" class="study-points" aria-live="polite"></p>
        </div>
        <p id="study-step"></p>
        <p id="study-prompt"></p>
        <div id="study-flashcard" class="study-flashcard" hidden>
            <div class="study-flashcard-inner" id="study-flashcard-inner">
                <div class="study-flashcard-front" id="study-flashcard-front"></div>
                <div class="study-flashcard-back" id="study-flashcard-back" aria-hidden="true"></div>
            </div>
        </div>
        <div id="study-bubble" class="study-speech-bubble" hidden>
            <button id="study-bubble-replay" type="button" aria-label="Nghe câu trong bong bóng" title="Nghe câu mẫu">🔊</button>
            <p id="study-answer" aria-label="Câu luyện" hidden></p>
        </div>
        <aside id="study-word-panel" class="study-word-panel" hidden aria-live="polite">
            <strong id="study-word-title"></strong>
            <p id="study-word-meaning"></p>
            <button type="button" id="study-word-replay" aria-label="Nghe lại từ">🔊 Nghe từ</button>
            <button type="button" id="study-word-close" aria-label="Đóng nghĩa từ">Đóng ×</button>
            <small>Từ điển Skypedia / MinhQND · CC BY-SA 4.0</small>
        </aside>
        <p id="study-translation" hidden></p>
        <details id="study-heard-details" class="study-heard" hidden>
            <summary>Máy nghe được gì?</summary>
            <p id="study-heard"></p>
        </details>
        <div id="study-mascot" class="study-mascot" aria-hidden="true" hidden></div>
        <div class="study-actions" id="study-actions">
            <button type="button" id="study-replay" aria-label="Phát lại câu mẫu" title="Phát lại câu mẫu">
                <svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path stroke-linecap="round" stroke-linejoin="round" d="M11 5 6 9H3v6h3l5 4V5zM15 9a4 4 0 0 1 0 6m3-9a8 8 0 0 1 0 12"/></svg>
            </button>
            <button type="button" id="study-mic" aria-label="Bắt đầu nói" title="Bắt đầu nói" data-listening="false">
                <svg class="study-mic-symbol" aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="9" y="2" width="6" height="12" rx="3"/><path d="M5 10v2a7 7 0 0 0 14 0v-2M12 19v3m-4 0h8"/></svg>
                <svg class="study-stop-symbol" aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><rect x="5" y="5" width="14" height="14" rx="2"/></svg>
            </button>
            <button type="button" id="study-next" aria-label="Chuyển sang câu tiếp theo" title="Chuyển sang câu tiếp theo">
                <svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 12h16m-7-7 7 7-7 7"/></svg>
            </button>
        </div>
    </div>
    <div id="study-result" hidden>
        <div class="study-result-mascot" aria-hidden="true"></div>
        <p id="study-score"></p>
        <p id="study-history"></p>
        <button type="button" id="study-restart">Làm lại bài</button>
        <div id="study-cambridge" hidden>
            <h3>Tự đánh giá phần nói · tham khảo Cambridge English</h3>
            <p>Nghe đề, nói về một chủ đề đã học trong một phút, rồi tự đánh giá. Điểm phản xạ ở trên chỉ dựa trên câu nghe và nhắc lại.</p>
            <button type="button" id="study-open-prompt" aria-label="Nghe đề nói tự do">🔊 Đề nói tự do</button>
            <button type="button" id="study-self-record">🎙 Ghi bài nói tự do</button>
            <button type="button" id="study-self-replay" hidden>Nghe lại bài nói</button>
            <div id="study-rubric">
                <label><input type="checkbox" value="grammar"> Dùng từ và cấu trúc phù hợp</label>
                <label><input type="checkbox" value="coherence"> Nói mạch lạc và có ví dụ</label>
                <label><input type="checkbox" value="clarity"> Phát âm dễ hiểu</label>
            </div>
            <button type="button" id="study-self-save">Lưu tự đánh giá</button>
            <p><a href="https://www.cambridgeenglish.org/exams-and-tests/what-to-expect-on-exam-day/speaking-tests/">Định dạng bài thi Cambridge English</a></p>
        </div>
    </div>
    <details class="study-voice-settings">
        <summary>Giọng đọc và chấm nói</summary>
        <div class="study-settings">
            <label>Chế độ chấm
                <select id="study-grade-mode">
                    <option value="local">Chấm cơ bản</option>
                    <option value="semantic">AI hiểu ý · online</option>
                </select>
            </label>
            <button type="button" id="study-ai-connect" hidden>Kết nối AI</button>
        </div>
        <p id="study-ai-status" role="status"></p>
        <button type="button" id="study-install-voice" hidden>Cài giọng offline</button>
    <div class="study-settings">
        <label>Giọng đọc <select id="study-voice"></select></label>
        <label>Nhịp đọc
            <select id="study-speed">
                <option value="paced">Chậm theo cụm</option>
                <option value="steady">Chậm vừa</option>
                <option value="normal">Tự nhiên</option>
            </select>
        </label>
    </div>
    </details>
</section>
