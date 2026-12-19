
// Mặc định đường dẫn tương đối như các service khác của team:
// Docker: nginx (frontend) chuyển /api/ tới api-gateway; dev: Vite proxy.
const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL || ''

// Gửi request tới Core Platform qua API Gateway
async function sendInterviewRequest(
    path,
    accessToken,
    { method = 'GET', body = null, formData = null, defaultError } = {}
) {
    if (!accessToken) {
        throw new Error(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        )
    }

    const headers = {
        Authorization: `Bearer ${accessToken}`,
    }

    if (body !== null) {
        headers['Content-Type'] = 'application/json'
    }

    const response = await fetch(`${API_BASE_URL}${path}`, {
        method,
        headers,
        ...(body !== null ? { body: JSON.stringify(body) } : {}),
        ...(formData !== null ? { body: formData } : {}),
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        // 413 do proxy (nginx) chặn: body là HTML, không có message
        const sizeError = response.status === 413
            ? 'File ghi âm quá lớn. Hãy ghi âm ngắn hơn hoặc trả lời bằng văn bản.'
            : null

        const error = new Error(
            data?.message || sizeError || defaultError || 'Yêu cầu không thành công.'
        )
        error.status = response.status
        throw error
    }

    return data
}

// Danh sách kết quả phân tích CV-JD đã hoàn thành để chọn phỏng vấn
export async function getCompletedAnalyses(accessToken) {
    return sendInterviewRequest(
        '/api/core/analyses?status=COMPLETED',
        accessToken,
        { defaultError: 'Không thể tải danh sách kết quả phân tích.' }
    )
}

// Khởi tạo phiên phỏng vấn từ một kết quả phân tích
export async function createInterview(accessToken, analysisId) {
    return sendInterviewRequest(
        '/api/core/interviews',
        accessToken,
        {
            method: 'POST',
            body: { analysisId },
            defaultError: 'Không thể bắt đầu phỏng vấn.',
        }
    )
}

// Lịch sử phỏng vấn
export async function getInterviews(accessToken) {
    return sendInterviewRequest(
        '/api/core/interviews',
        accessToken,
        { defaultError: 'Không thể tải lịch sử phỏng vấn.' }
    )
}

// Trạng thái phiên + danh sách câu hỏi
export async function getInterview(accessToken, sessionId) {
    return sendInterviewRequest(
        `/api/core/interviews/${sessionId}`,
        accessToken,
        { defaultError: 'Không thể tải phiên phỏng vấn.' }
    )
}

// Trả lời bằng văn bản
export async function submitTextAnswer(
    accessToken,
    sessionId,
    questionId,
    answerText
) {
    return sendInterviewRequest(
        `/api/core/interviews/${sessionId}/answers`,
        accessToken,
        {
            method: 'POST',
            body: { questionId, answerText },
            defaultError: 'Không thể gửi câu trả lời.',
        }
    )
}

// Trả lời bằng giọng nói
export async function submitAudioAnswer(
    accessToken,
    sessionId,
    questionId,
    audioFile
) {
    const formData = new FormData()
    formData.append('questionId', questionId)
    formData.append('file', audioFile)

    return sendInterviewRequest(
        `/api/core/interviews/${sessionId}/answers`,
        accessToken,
        {
            method: 'POST',
            formData,
            defaultError: 'Không thể gửi file ghi âm.',
        }
    )
}

// Bỏ qua câu hỏi (tính 0 điểm)
export async function skipQuestion(accessToken, sessionId, questionId) {
    return sendInterviewRequest(
        `/api/core/interviews/${sessionId}/questions/${questionId}/skip`,
        accessToken,
        {
            method: 'POST',
            defaultError: 'Không thể bỏ qua câu hỏi.',
        }
    )
}

// Trạng thái câu trả lời + văn bản nhận dạng
export async function getAnswer(accessToken, answerId) {
    return sendInterviewRequest(
        `/api/core/answers/${answerId}`,
        accessToken,
        { defaultError: 'Không thể tải câu trả lời.' }
    )
}

// Xác nhận văn bản nhận dạng giọng nói
export async function confirmAnswer(accessToken, answerId, answerText) {
    return sendInterviewRequest(
        `/api/core/answers/${answerId}/confirm`,
        accessToken,
        {
            method: 'PUT',
            body: { answerText },
            defaultError: 'Không thể xác nhận câu trả lời.',
        }
    )
}

// Kết thúc phiên (409 nếu còn câu trả lời chưa xác nhận)
export async function finishInterview(accessToken, sessionId) {
    return sendInterviewRequest(
        `/api/core/interviews/${sessionId}/finish`,
        accessToken,
        {
            method: 'POST',
            defaultError: 'Không thể kết thúc phỏng vấn.',
        }
    )
}

// Interview Report (404 khi báo cáo chưa sẵn sàng)
export async function getInterviewReport(accessToken, sessionId) {
    return sendInterviewRequest(
        `/api/core/interviews/${sessionId}/report`,
        accessToken,
        { defaultError: 'Không thể tải báo cáo phỏng vấn.' }
    )
}
