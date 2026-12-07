
import { useState } from 'react'

import AnswerRecorder from './AnswerRecorder'

import {
    confirmAnswer,
    finishInterview,
    skipQuestion,
    submitAudioAnswer,
    submitTextAnswer,
} from '../../services/interviewService'

import {
    QUESTION_TYPE_LABELS,
    formatScore,
    getAnswerBadgeClass,
    getAnswerStatusLabel,
} from './interviewLabels'

// Câu cần sinh viên thao tác: chưa trả lời, chờ xác nhận, hoặc lỗi được gửi lại
const ACTIONABLE_STATUSES = ['WAITING_CONFIRM', 'STT_FAILED', 'EVALUATION_FAILED']

// Câu chặn việc kết thúc phiên (409)
const UNCONFIRMED_STATUSES = ['TRANSCRIBING', 'WAITING_CONFIRM']

function isActionable(question) {
    return !question.answer || ACTIONABLE_STATUSES.includes(question.answer.status)
}

// Ô trả lời văn bản; key theo câu hỏi để reset khi đổi câu
function TextAnswerForm({ disabled, onSubmit }) {
    const [answerText, setAnswerText] = useState('')

    return (
        <div className="interview-text-answer">
            <textarea
                className="interview-textarea"
                rows={7}
                placeholder="Nhập câu trả lời của bạn..."
                value={answerText}
                onChange={(event) => setAnswerText(event.target.value)}
                disabled={disabled}
            />

            <div className="interview-answer-actions">
                <span className="interview-hint">
                    {answerText.trim().length} ký tự
                </span>

                <button
                    type="button"
                    className="cvjd-analysis-button"
                    disabled={disabled || !answerText.trim()}
                    onClick={() => onSubmit(answerText.trim())}
                >
                    Gửi câu trả lời
                    <span>→</span>
                </button>
            </div>
        </div>
    )
}

// Xác nhận văn bản nhận dạng (SD 4.4.4.4a); key theo answerId
function TranscriptConfirm({ answer, disabled, onConfirm }) {
    const [text, setText] = useState(answer.transcript || '')

    return (
        <div className="interview-text-answer">
            <p className="interview-notice">
                Hệ thống đã chuyển giọng nói thành văn bản. Hãy kiểm tra,
                chỉnh sửa nếu cần rồi xác nhận. Câu trả lời sẽ được chấm
                trên văn bản bạn xác nhận.
            </p>

            <textarea
                className="interview-textarea"
                rows={7}
                value={text}
                onChange={(event) => setText(event.target.value)}
                disabled={disabled}
            />

            <div className="interview-answer-actions">
                <span />
                <button
                    type="button"
                    className="cvjd-analysis-button"
                    disabled={disabled || !text.trim()}
                    onClick={() => onConfirm(text.trim())}
                >
                    Xác nhận câu trả lời
                    <span>→</span>
                </button>
            </div>
        </div>
    )
}

function InterviewSession({ session, accessToken, onRefresh, onBack }) {
    const questions = session.questions || []

    const [currentQuestionId, setCurrentQuestionId] = useState(null)
    const [answerMode, setAnswerMode] = useState('text')
    const [submitting, setSubmitting] = useState(false)
    const [error, setError] = useState('')

    const defaultQuestion = questions.find(isActionable) || questions[0]

    const currentQuestion =
        questions.find((question) => question.questionId === currentQuestionId)
        || defaultQuestion

    const currentIndex = questions.indexOf(currentQuestion)
    const answer = currentQuestion?.answer

    const answeredCount = questions.filter((question) => question.answer).length
    const progressPercent = questions.length
        ? Math.round((answeredCount / questions.length) * 100)
        : 0

    // Chuyển sang câu tiếp theo chưa trả lời, sau câu hiện tại
    const goToNextQuestion = () => {
        const after = questions.slice(currentIndex + 1).find((question) => !question.answer)
        const before = questions.slice(0, currentIndex).find((question) => !question.answer)
        const next = after || before

        if (next) {
            setCurrentQuestionId(next.questionId)
        }
    }

    const runAction = async (action, moveNext) => {
        if (submitting) return

        try {
            setSubmitting(true)
            setError('')

            await action()

            if (moveNext) {
                goToNextQuestion()
            }

            await onRefresh()
        } catch (err) {
            setError(err.message || 'Có lỗi xảy ra. Vui lòng thử lại.')
        } finally {
            setSubmitting(false)
        }
    }

    const handleSubmitText = (answerText) => runAction(
        () => submitTextAnswer(
            accessToken,
            session.sessionId,
            currentQuestion.questionId,
            answerText
        ),
        true
    )

    // Giọng nói: chờ nhận dạng rồi xác nhận, nên chưa chuyển câu
    const handleSubmitAudio = (audioFile) => runAction(
        () => submitAudioAnswer(
            accessToken,
            session.sessionId,
            currentQuestion.questionId,
            audioFile
        ),
        false
    )

    const handleConfirm = (text) => runAction(
        () => confirmAnswer(accessToken, answer.answerId, text),
        true
    )

    const handleSkip = () => {
        if (!window.confirm('Bỏ qua câu hỏi này? Câu bỏ qua sẽ tính 0 điểm.')) {
            return
        }

        runAction(
            () => skipQuestion(accessToken, session.sessionId, currentQuestion.questionId),
            true
        )
    }

    const handleFinish = async () => {
        const unanswered = questions.filter((question) => !question.answer).length

        const message = unanswered > 0
            ? `Còn ${unanswered} câu chưa trả lời và sẽ tính 0 điểm. Kết thúc phỏng vấn?`
            : 'Kết thúc phỏng vấn và tổng hợp báo cáo?'

        if (!window.confirm(message)) {
            return
        }

        try {
            setSubmitting(true)
            setError('')

            await finishInterview(accessToken, session.sessionId)
            await onRefresh()
        } catch (err) {
            setError(err.message || 'Không thể kết thúc phỏng vấn.')

            // 409: đưa sinh viên về câu chưa xác nhận
            if (err.status === 409) {
                const unconfirmed = questions.find(
                    (question) => UNCONFIRMED_STATUSES.includes(question.answer?.status)
                )

                if (unconfirmed) {
                    setCurrentQuestionId(unconfirmed.questionId)
                }
            }
        } finally {
            setSubmitting(false)
        }
    }

    // Khu vực trả lời theo trạng thái câu trả lời
    const renderAnswerArea = () => {
        if (!answer || answer.status === 'STT_FAILED' || answer.status === 'EVALUATION_FAILED') {
            return (
                <>
                    {answer?.status === 'STT_FAILED' && (
                        <p className="interview-notice failed">
                            Không nhận dạng được giọng nói (âm thanh quá nhỏ hoặc nhiễu).
                            Hãy ghi âm lại hoặc chuyển sang trả lời bằng văn bản.
                        </p>
                    )}

                    {answer?.status === 'EVALUATION_FAILED' && (
                        <p className="interview-notice failed">
                            Hệ thống chưa chấm được câu trả lời này. Bạn có thể gửi lại.
                            Nếu kết thúc phỏng vấn mà chưa gửi lại, câu này tính 0 điểm.
                        </p>
                    )}

                    <div className="interview-mode-switch">
                        <button
                            type="button"
                            className={answerMode === 'text' ? 'active' : ''}
                            onClick={() => setAnswerMode('text')}
                            disabled={submitting}
                        >
                            Văn bản
                        </button>
                        <button
                            type="button"
                            className={answerMode === 'audio' ? 'active' : ''}
                            onClick={() => setAnswerMode('audio')}
                            disabled={submitting}
                        >
                            Giọng nói
                        </button>
                    </div>

                    {answerMode === 'text' ? (
                        <TextAnswerForm
                            key={currentQuestion.questionId}
                            disabled={submitting}
                            onSubmit={handleSubmitText}
                        />
                    ) : (
                        <AnswerRecorder
                            key={currentQuestion.questionId}
                            disabled={submitting}
                            onSubmit={handleSubmitAudio}
                        />
                    )}

                    <div className="interview-skip">
                        <button
                            type="button"
                            className="interview-link-button"
                            onClick={handleSkip}
                            disabled={submitting}
                        >
                            Bỏ qua câu này
                        </button>
                    </div>
                </>
            )
        }

        if (answer.status === 'TRANSCRIBING') {
            return (
                <p className="interview-notice">
                    Đang chuyển giọng nói thành văn bản. Vui lòng chờ trong giây lát...
                </p>
            )
        }

        if (answer.status === 'WAITING_CONFIRM') {
            return (
                <TranscriptConfirm
                    key={answer.answerId}
                    answer={answer}
                    disabled={submitting}
                    onConfirm={handleConfirm}
                />
            )
        }

        return (
            <div className="interview-submitted">
                {answer.answerText && (
                    <>
                        <span className="interview-label">Câu trả lời của bạn</span>
                        <p className="interview-answer-text">{answer.answerText}</p>
                    </>
                )}

                {answer.status === 'SUBMITTED' && (
                    <p className="interview-notice">
                        Đã gửi, hệ thống đang chấm điểm. Bạn có thể chuyển sang câu tiếp theo.
                    </p>
                )}

                {answer.status === 'EVALUATED' && (
                    <p className="interview-notice success">
                        Đã chấm: {formatScore(answer.totalScore)}. Xem nhận xét chi tiết
                        trong báo cáo sau khi kết thúc phỏng vấn.
                    </p>
                )}

                {answer.status === 'SKIPPED' && (
                    <p className="interview-notice">Bạn đã bỏ qua câu này (0 điểm).</p>
                )}
            </div>
        )
    }

    if (!currentQuestion) {
        return (
            <section className="dashboard-placeholder">
                <p>Phiên phỏng vấn chưa có câu hỏi.</p>
            </section>
        )
    }

    return (
        <>
            {/* Tiến độ (BC 4.1.5.4: câu hiện tại trên tổng số câu) */}
            <section className="interview-progress">
                <div>
                    <strong>
                        Câu {currentIndex + 1}/{questions.length}
                    </strong>
                    <span>
                        Đã trả lời {answeredCount}/{questions.length} ·
                        {' '}{session.jdPosition || 'Vị trí đã chọn'}
                    </span>
                </div>

                <div className="interview-progress-bar">
                    <div style={{ width: `${progressPercent}%` }} />
                </div>
            </section>

            <div className="interview-layout">
                {/* Danh sách câu hỏi */}
                <aside className="interview-question-nav">
                    {questions.map((question, index) => (
                        <button
                            type="button"
                            key={question.questionId}
                            className={`interview-question-nav-item ${
                                question.questionId === currentQuestion.questionId ? 'active' : ''
                            }`}
                            onClick={() => setCurrentQuestionId(question.questionId)}
                        >
                            <span className="interview-question-number">{index + 1}</span>

                            <div>
                                <strong>
                                    {QUESTION_TYPE_LABELS[question.questionType] || question.questionType}
                                </strong>
                                <span
                                    className={`cvjd-status-badge ${getAnswerBadgeClass(question.answer?.status)}`}
                                >
                                    {getAnswerStatusLabel(question.answer)}
                                </span>
                            </div>
                        </button>
                    ))}
                </aside>

                {/* Câu hỏi hiện tại */}
                <article className="interview-question-card">
                    <div className="interview-question-meta">
                        <span className="interview-type-badge">
                            {QUESTION_TYPE_LABELS[currentQuestion.questionType] || currentQuestion.questionType}
                        </span>

                        {currentQuestion.targetSkill && (
                            <span className="interview-skill-badge">
                                {currentQuestion.targetSkill}
                            </span>
                        )}
                    </div>

                    <h2 className="interview-question-content">
                        {currentQuestion.content}
                    </h2>

                    {renderAnswerArea()}
                </article>
            </div>

            {error && <p className="dashboard-error">{error}</p>}

            {/* Kết thúc phiên */}
            <section className="cvjd-analysis-action">
                <div className="cvjd-action-info">
                    <div className="cvjd-action-icon">
                        <span>✓</span>
                    </div>

                    <div>
                        <h3>Hoàn thành phỏng vấn</h3>
                        <p>
                            Có thể kết thúc bất cứ lúc nào. Câu chưa trả lời tính 0 điểm.
                            Các câu đang chờ xác nhận cần được xác nhận trước.
                        </p>
                    </div>
                </div>

                <div className="interview-answer-actions">
                    <button
                        type="button"
                        className="cvjd-change-button"
                        onClick={onBack}
                        disabled={submitting}
                    >
                        Làm tiếp sau
                    </button>

                    <button
                        type="button"
                        className="cvjd-analysis-button"
                        onClick={handleFinish}
                        disabled={submitting}
                    >
                        Kết thúc phỏng vấn
                        <span>→</span>
                    </button>
                </div>
            </section>
        </>
    )
}

export default InterviewSession
