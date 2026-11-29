rendering();

function updateVote(voteData, id) {
    fetch(`/v2/api/board/${id}`, {
        method: 'PATCH',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify(voteData)
    })
        .then(response => {
            if (response.ok) {
                return response.json(); // 정상 응답인 경우 JSON 데이터를 반환
            } else {
                return response.json().then(errResponse => {
                    throw new Error(errResponse.errorList?.[0] || errResponse.description || '투표를 수정하지 못했어요.'); // 첫 번째 에러 메시지 반환
                })
            }
        })
        .then(result => {
            alert('투표가 수정되었습니다.');
            window.location.href = "/";
        })
        .catch(error => {
            console.error('Error:', error);
            alert(error.message); // 에러 메시지 alert
        });

}

function rendering() {
    const urlPath = window.location.pathname; // 전체 경로 가져오기
    const id = urlPath.split('/').pop();

    fetch(`/v2/api/board/${id}`, {
        method: 'GET',
        headers: {
            'Content-Type': 'application/json'
        },
    })
        .then(response => {
            if (response.ok) {
                return response.json(); // JSON 데이터 반환
            } else {
                throw new Error('투표 생성에 실패했습니다: ' + response.statusText);
            }
        })
        .then(info => {
            const data =info.data;
            const defaultStartDate = formatDateToLocal(data.startDate);
            const defaultEndDate = formatDateToLocal(data.endDate);

            // 투표 수정 내용을 동적으로 생성
            const pollContainer = document.getElementById('poll-container');

            // 동적 HTML 내용
            const htmlContent = `
                <label for="title">제목</label>
                <input type="text" id="title" name="title" required>

                <label for="content">내용</label>
                <textarea id="content" name="content" required></textarea>

                <label for="category">참여 유형</label>
                <select id="category" name="category" required>
                    <option value="REGULAR">정기 훈련</option>
                    <option value="EVENT">행사</option>
                    <option value="FRIENDLY">교류전</option>
                </select>

                <label for="limitPeople">참여 인원 제한</label>
                <input type="number" id="limitPeople" name="limitPeople" required>

                <label for="startDate">시작 날짜</label>
                <input type="datetime-local" id="startDate" name="startDate" required>

                <label for="endDate">마감 날짜</label>
                <input type="datetime-local" id="endDate" name="endDate" required>

                <button id="update-poll" type="button" class="form-primary">수정</button>
            `;

            // pollContainer에 HTML 내용 추가
            pollContainer.innerHTML = htmlContent;
            pollContainer.querySelector("#title").value = data.title;
            pollContainer.querySelector("#content").value = data.content;
            pollContainer.querySelector("#category").value = data.category || "REGULAR";
            pollContainer.querySelector("#limitPeople").value = data.limitPeople;
            pollContainer.querySelector("#startDate").value = defaultStartDate;
            pollContainer.querySelector("#endDate").value = defaultEndDate;

            // 수정 버튼 클릭 이벤트 리스너 추가
            const button = document.getElementById("update-poll");
            button.addEventListener("click", () => {
                const title = document.getElementById('title').value;
                const content = document.getElementById('content').value;
                const limitPeople = document.getElementById('limitPeople').value;
                const startDateInput = document.getElementById('startDate').value;
                const endDateInput = document.getElementById('endDate').value;

                // 필드가 비어 있는지 확인
                if (!title) {
                    alert('제목을 입력해 주세요.');
                    document.getElementById('title').focus();
                    return;
                }
                if (!content) {
                    alert('내용을 입력해 주세요.');
                    document.getElementById('content').focus();
                    return;
                }
                if (!limitPeople) {
                    alert('참여 인원 제한을 입력해 주세요.');
                    document.getElementById('limitPeople').focus();
                    return;
                }
                if (!startDateInput) {
                    alert('시작 날짜를 입력해 주세요.');
                    document.getElementById('startDate').focus();
                    return;
                }
                if (!endDateInput) {
                    alert('마감 날짜를 입력해 주세요.');
                    document.getElementById('endDate').focus();
                    return;
                }

                const startDate = startDateInput;
                const endDate = endDateInput;

                if (startDate >= endDate) {
                    alert('시작 날짜는 마감 날짜보다 빨라야 합니다.');
                    document.getElementById('startDate').focus();
                    return;
                }

                const voteData = {
                    title: title,
                    content: content,
                    category: document.getElementById('category').value,
                    limitPeople: limitPeople,
                    startDate: startDate,
                    endDate: endDate
                };

                updateVote(voteData, id);
            });
        })
        .catch(error => {
            console.error('Error:', error);
            alert('서버와의 연결에 문제가 발생했습니다.');
        });
}
function formatDateToLocal(dateString) {
    const date = new Date(dateString);
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    const hours = String(date.getHours()).padStart(2, '0');
    const minutes = String(date.getMinutes()).padStart(2, '0');
    return `${year}-${month}-${day}T${hours}:${minutes}`;
}