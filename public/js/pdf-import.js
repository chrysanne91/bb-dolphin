(() => {
    const root = document.getElementById('pdf-import');
    const status = document.getElementById('pdf-status');
    const progress = document.getElementById('pdf-progress');
    const result = document.getElementById('pdf-result');
    let failures = 0;
    const poll = async () => {
        try {
            const response = await fetch(root.dataset.statusUrl, { headers: { Accept: 'application/json' } });
            if (!response.ok) throw new Error('Status request failed');
            const data = await response.json();
            failures = 0;
            progress.max = Math.max(1, data.total || 0);
            progress.value = data.completed || 0;
            if (data.status === 'completed') {
                status.textContent = `Đã đọc đủ ${data.total} trang và tạo ${data.sentences} câu luyện tập.`;
                result.href = data.url;
                result.hidden = false;
                return;
            }
            if (data.status === 'failed') {
                status.textContent = data.message;
                return;
            }
            status.textContent = data.total
                ? `Đã đọc ${data.completed}/${data.total} trang. Đang xử lý tài liệu…`
                : 'Đang khởi động bộ đọc tài liệu…';
        } catch (_) {
            if (++failures >= 5) {
                status.textContent = 'Không lấy được tiến độ. Hãy tải lại trang; tác vụ vẫn tiếp tục nếu máy đang chạy.';
                return;
            }
        }
        setTimeout(poll, 2500);
    };
    poll();
})();
