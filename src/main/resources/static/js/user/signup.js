const signupForm = document.getElementById('signup-form');
const signupStatus = document.getElementById('signup-status');
const signupButton = document.getElementById('signup-button');

signupForm.addEventListener('submit', async event => {
    event.preventDefault();
    signupStatus.textContent = '';
    const data = new FormData(signupForm);
    const request = {
        universityId: data.get('studentId').trim(),
        name: data.get('name').trim(),
        majority: data.get('majority').trim(),
        memberType: data.get('memberType')
    };
    if (!request.universityId || !request.name || !request.majority) {
        signupStatus.textContent = '학번, 이름, 전공을 모두 입력해 주세요.';
        return;
    }

    signupButton.disabled = true;
    try {
        const response = await fetch('/v2/api/student', {
            method: 'PATCH',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify(request),
            redirect: 'manual'
        });
        const result = response.headers.get('content-type')?.includes('application/json') ? await response.json() : null;
        if (!response.ok) {
            throw new Error(result?.errorList?.[0] || '정보를 저장하지 못했어요. 로그인 상태를 확인해 주세요.');
        }
        window.location.assign('/');
    } catch (error) {
        signupStatus.textContent = error.message;
        signupButton.disabled = false;
    }
});
