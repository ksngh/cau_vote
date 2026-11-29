const bannerCsrfToken = document.querySelector('meta[name="csrf-token"]').content;
const bannerCsrfHeader = document.querySelector('meta[name="csrf-header"]').content;

document.querySelectorAll('.banner-editor-card form').forEach(form => {
    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (form.hasAttribute('data-delete') && !window.confirm('이 배너를 삭제할까요?')) return;

        const card = form.closest('.banner-editor-card');
        const status = card.querySelector('[role="status"]');
        const buttons = [...card.querySelectorAll('button')];
        const body = new FormData(form);
        status.textContent = '';
        buttons.forEach(button => { button.disabled = true; });

        try {
            const response = await fetch(form.action, {
                method: 'POST', body, headers: { [bannerCsrfHeader]: bannerCsrfToken }, redirect: 'error'
            });
            if (response.ok) {
                window.location.reload();
                return;
            }
            const contentType = response.headers.get('content-type');
            const error = contentType?.includes('application/json') ? (await response.json()).message : null;
            status.textContent = error || '저장할 수 없습니다. 페이지를 새로고침한 뒤 다시 시도해 주세요.';
        } catch {
            status.textContent = '변경 사항을 저장하는 중 문제가 발생했습니다. 다시 시도해 주세요.';
        }
        buttons.forEach(button => { button.disabled = false; });
    });
});
