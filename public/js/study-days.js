(() => {
    const key = (material, day) => `bb_study_completed_${material}_${day}`;
    const refresh = () => {
        document.querySelectorAll('[data-study-day]').forEach(link => {
            link.querySelector('[data-completed]').hidden =
                localStorage.getItem(key(link.dataset.material, link.dataset.slot)) !== '1';
        });
    };
    // Trình duyệt chặn storage vẫn phải cho phép chọn ngày và học bình thường.
    try { refresh(); } catch (_) {}
    document.getElementById('complete-study-day')?.addEventListener('click', event => {
        const button = event.currentTarget;
        const status = document.getElementById('completion-status');
        try {
            localStorage.setItem(key(button.dataset.material, button.dataset.day), '1');
            refresh();
            status.textContent = 'Đã lưu ngày hoàn thành trên trình duyệt này.';
        } catch (_) {
            status.textContent = 'Trình duyệt không cho phép lưu tiến độ.';
        }
    });
})();
