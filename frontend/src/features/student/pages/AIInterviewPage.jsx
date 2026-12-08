
import { useCallback, useEffect, useState } from 'react'
import '../../../styles/cvjd-analysis.css'
import '../../../styles/ai-interview.css'

import InterviewSetup from '../components/ai-interview/InterviewSetup'
import InterviewSession from '../components/ai-interview/InterviewSession'
import InterviewReport from '../components/ai-interview/InterviewReport'

import {
    createInterview,
    getInterview,
    getInterviewReport,
} from '../services/interviewService'

const POLL_INTERVAL = 3000
const MAX_POLLS = 100

// Đang chờ AI xử lý: sinh câu hỏi, STT, chấm điểm hoặc tổng hợp báo cáo
function needsPolling(session) {
    if (!session) return false

    if (session.status === 'PREPARING' || session.status === 'FINISHING') {
        return true
    }

    if (session.status !== 'READY' && session.status !== 'IN_PROGRESS') {
        return false
    }

    return (session.questions || []).some((question) =>
        ['TRANSCRIBING', 'SUBMITTED'].includes(question.answer?.status)
    )
}

function WaitingPanel({ title, description }) {
    return (
        <section className="cvjd-analysis-action">
            <div className="cvjd-action-info">
                <div className="cvjd-action-icon interview-spinner-icon">
                    <span>AI</span>
                </div>

                <div>
                    <h3>{title}</h3>
                    <p>{description}</p>
                </div>
            </div>
        </section>
    )
}

function AIInterviewPage({ accessToken }) {
    const [sessionId, setSessionId] = useState(null)
    const [session, setSession] = useState(null)
    const [report, setReport] = useState(null)

    const [starting, setStarting] = useState(false)
    const [error, setError] = useState('')

    const shouldPoll = needsPolling(session)

    const refreshSession = useCallback(async () => {
        if (!sessionId) return

        const data = await getInterview(accessToken, sessionId)
        setSession(data)
    }, [accessToken, sessionId])

    // Khởi tạo phiên (SD 4.4.4.1)
    const handleStart = async (analysisId) => {
        try {
            setStarting(true)
            setError('')
            setReport(null)

            const data = await createInterview(accessToken, analysisId)

            setSessionId(data.sessionId)
            setSession(data)
        } catch (err) {
            setError(err.message || 'Không thể bắt đầu phỏng vấn.')
        } finally {
            setStarting(false)
        }
    }

    // Mở phiên từ lịch sử
    const handleOpenSession = async (id) => {
        try {
            setError('')
            setReport(null)

            const data = await getInterview(accessToken, id)

            setSessionId(id)
            setSession(data)
        } catch (err) {
            setError(err.message || 'Không thể mở phiên phỏng vấn.')
        }
    }

    const handleBack = () => {
        setSessionId(null)
        setSession(null)
        setReport(null)
        setError('')
    }

    // Polling trạng thái phiên khi đang chờ AI
    useEffect(() => {
        if (!sessionId || !shouldPoll) return

        let isMounted = true
        let timeoutId = null
        let pollCount = 0

        const poll = async () => {
            try {
                const data = await getInterview(accessToken, sessionId)

                if (!isMounted) return

                setSession(data)

                if (!needsPolling(data)) return

                pollCount += 1

                if (pollCount >= MAX_POLLS) {
                    setError('Hệ thống phản hồi chậm hơn dự kiến. Vui lòng tải lại sau.')
                    return
                }

                timeoutId = setTimeout(poll, POLL_INTERVAL)
            } catch (err) {
                if (isMounted) {
                    setError(err.message || 'Không thể cập nhật trạng thái phỏng vấn.')
                }
            }
        }

        timeoutId = setTimeout(poll, POLL_INTERVAL)

        return () => {
            isMounted = false

            if (timeoutId) {
                clearTimeout(timeoutId)
            }
        }
    }, [sessionId, shouldPoll, accessToken])

    // Phiên hoàn thành: lấy Interview Report
    const sessionStatus = session?.status

    useEffect(() => {
        if (!sessionId || sessionStatus !== 'COMPLETED') return

        let isMounted = true

        async function fetchReport() {
            try {
                const data = await getInterviewReport(accessToken, sessionId)

                if (isMounted) {
                    setReport(data)
                }
            } catch (err) {
                if (isMounted) {
                    setError(err.message || 'Không thể tải báo cáo phỏng vấn.')
                }
            }
        }

        fetchReport()

        return () => {
            isMounted = false
        }
    }, [sessionId, sessionStatus, accessToken])

    const renderContent = () => {
        if (!session) {
            return (
                <InterviewSetup
                    accessToken={accessToken}
                    starting={starting}
                    onStart={handleStart}
                    onOpenSession={handleOpenSession}
                />
            )
        }

        if (session.status === 'PREPARING') {
            return (
                <WaitingPanel
                    title="Đang chuẩn bị câu hỏi phỏng vấn..."
                    description="AI đang sinh câu hỏi dựa trên CV, JD và các kỹ năng bạn còn thiếu. Vui lòng chờ."
                />
            )
        }

        if (session.status === 'READY' || session.status === 'IN_PROGRESS') {
            return (
                <InterviewSession
                    session={session}
                    accessToken={accessToken}
                    onRefresh={refreshSession}
                    onBack={handleBack}
                />
            )
        }

        if (session.status === 'FINISHING') {
            return (
                <WaitingPanel
                    title="Đang tổng hợp báo cáo phỏng vấn..."
                    description="Hệ thống đang chấm các câu còn lại và tổng hợp điểm mạnh, điểm cần cải thiện."
                />
            )
        }

        if (session.status === 'COMPLETED') {
            return report ? (
                <InterviewReport report={report} onBack={handleBack} />
            ) : (
                <WaitingPanel
                    title="Đang tải báo cáo..."
                    description="Vui lòng chờ trong giây lát."
                />
            )
        }

        return (
            <section className="dashboard-placeholder">
                <h2>Phiên phỏng vấn gặp lỗi</h2>
                <p>
                    Hệ thống chưa tạo được câu hỏi hoặc báo cáo cho phiên này.
                    Vui lòng bắt đầu một phiên mới.
                </p>
                <button type="button" onClick={handleBack}>
                    Quay lại
                </button>
            </section>
        )
    }

    return (
        <div className="cvjd-page">
            <div className="cvjd-page-heading">
                <div>
                    <span className="cvjd-eyebrow">AI MOCK INTERVIEW</span>

                    <h1>Phỏng vấn thử với AI</h1>

                    <p>
                        Luyện phỏng vấn theo vị trí bạn đã phân tích CV-JD. Câu hỏi
                        được sinh từ CV, JD và kỹ năng còn thiếu; câu trả lời được
                        chấm theo rubric kỹ thuật, cấu trúc và mức độ rõ ràng.
                    </p>
                </div>

                {session && (
                    <button
                        type="button"
                        className="cvjd-change-button"
                        onClick={handleBack}
                    >
                        ← Danh sách phỏng vấn
                    </button>
                )}
            </div>

            {renderContent()}

            {error && <p className="dashboard-error">{error}</p>}
        </div>
    )
}

export default AIInterviewPage
