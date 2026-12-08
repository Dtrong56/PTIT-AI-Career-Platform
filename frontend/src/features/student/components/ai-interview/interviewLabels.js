
// Dạng câu hỏi (UC03, BC 4.1.5.4)
export const QUESTION_TYPE_LABELS = {
    FOUNDATION: 'Kiến thức nền',
    TECHNICAL: 'Kỹ thuật',
    SITUATIONAL: 'Tình huống',
    BEHAVIORAL: 'Hành vi',
}

// Trạng thái câu trả lời
export const ANSWER_STATUS_LABELS = {
    TRANSCRIBING: 'Đang nhận dạng giọng nói',
    STT_FAILED: 'Nhận dạng lỗi',
    WAITING_CONFIRM: 'Chờ xác nhận',
    SUBMITTED: 'Đang chấm điểm',
    EVALUATED: 'Đã chấm',
    EVALUATION_FAILED: 'Chấm lỗi',
    SKIPPED: 'Đã bỏ qua',
}

// Trạng thái phiên phỏng vấn
export const INTERVIEW_STATUS_LABELS = {
    PREPARING: 'Đang chuẩn bị câu hỏi',
    READY: 'Sẵn sàng',
    IN_PROGRESS: 'Đang phỏng vấn',
    FINISHING: 'Đang tổng hợp báo cáo',
    COMPLETED: 'Hoàn thành',
    FAILED: 'Lỗi',
}

// Màu badge dùng lại class cvjd-status-badge
export function getInterviewBadgeClass(status) {
    if (status === 'COMPLETED') return 'completed'
    if (status === 'FAILED') return 'failed'
    return 'pending'
}

export function getAnswerBadgeClass(status) {
    if (status === 'EVALUATED') return 'completed'
    if (status === 'STT_FAILED' || status === 'EVALUATION_FAILED') return 'failed'
    if (!status || status === 'SKIPPED') return ''
    return 'pending'
}

export function getAnswerStatusLabel(answer) {
    if (!answer) return 'Chưa trả lời'
    return ANSWER_STATUS_LABELS[answer.status] || answer.status
}

export function formatDateTime(value) {
    if (!value) return '--'

    const date = new Date(value)
    if (Number.isNaN(date.getTime())) return value

    return date.toLocaleString('vi-VN')
}

export function formatScore(score, max = 10) {
    if (score === null || score === undefined) return '--'
    return `${Number(score).toFixed(1)}/${max}`
}
