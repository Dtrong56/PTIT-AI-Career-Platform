
import { useEffect, useState } from 'react'

import {
    getCompletedAnalyses,
    getInterviews,
} from '../../services/interviewService'

import {
    INTERVIEW_STATUS_LABELS,
    formatDateTime,
    getInterviewBadgeClass,
} from './interviewLabels'

function InterviewSetup({ accessToken, starting, onStart, onOpenSession }) {
    const [analyses, setAnalyses] = useState([])
    const [interviews, setInterviews] = useState([])
    const [selectedAnalysisId, setSelectedAnalysisId] = useState(null)

    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [refreshKey, setRefreshKey] = useState(0)

    useEffect(() => {
        let isMounted = true

        async function fetchData() {
            try {
                setLoading(true)
                setError('')

                const [analysisData, interviewData] = await Promise.all([
                    getCompletedAnalyses(accessToken),
                    getInterviews(accessToken),
                ])

                if (isMounted) {
                    setAnalyses(analysisData || [])
                    setInterviews(interviewData || [])
                }
            } catch (err) {
                if (isMounted) {
                    setError(err.message || 'Không thể tải dữ liệu phỏng vấn.')
                }
            } finally {
                if (isMounted) {
                    setLoading(false)
                }
            }
        }

        fetchData()

        return () => {
            isMounted = false
        }
    }, [accessToken, refreshKey])

    const selectedAnalysis = analyses.find(
        (item) => item.analysisId === selectedAnalysisId
    )

    return (
        <>
            {/* Chọn JD đã phân tích (SD 4.4.4.1a) */}
            <section className="cvjd-selection-section">
                <div className="cvjd-section-heading interview-section-heading">
                    <div>
                        <h2>Chọn vị trí muốn luyện phỏng vấn</h2>
                        <p>
                            Chỉ hiển thị các JD đã phân tích CV-JD xong.
                            Câu hỏi sẽ ưu tiên các kỹ năng bạn còn thiếu.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="cvjd-refresh-button"
                        onClick={() => setRefreshKey((prev) => prev + 1)}
                        disabled={loading}
                    >
                        Tải lại
                    </button>
                </div>

                {loading ? (
                    <div className="interview-panel">
                        <p className="interview-hint">Đang tải dữ liệu...</p>
                    </div>
                ) : analyses.length === 0 ? (
                    <div className="interview-panel cvjd-empty-selection">
                        <div className="cvjd-empty-icon">
                            <span>AI</span>
                        </div>
                        <strong>Chưa có kết quả phân tích CV-JD</strong>
                        <p>
                            Hãy vào mục "Phân tích CV-JD" và phân tích ít nhất
                            một cặp CV - JD trước khi bắt đầu phỏng vấn.
                        </p>
                    </div>
                ) : (
                    <div className="cvjd-table-wrapper interview-panel">
                        <table className="cvjd-table">
                            <thead>
                                <tr>
                                    <th>Vị trí</th>
                                    <th>JD</th>
                                    <th>Match Score</th>
                                    <th>Ngày phân tích</th>
                                    <th />
                                </tr>
                            </thead>

                            <tbody>
                                {analyses.map((item) => (
                                    <tr
                                        key={item.analysisId}
                                        className={
                                            item.analysisId === selectedAnalysisId
                                                ? 'interview-row-selected'
                                                : ''
                                        }
                                    >
                                        <td>
                                            <div className="cvjd-table-name">
                                                <span className="cvjd-table-file-icon jd">
                                                    JD
                                                </span>
                                                <strong>
                                                    {item.jdPosition || 'Chưa xác định'}
                                                </strong>
                                            </div>
                                        </td>
                                        <td>{item.jdTitle || '--'}</td>
                                        <td>
                                            {item.matchScore !== null &&
                                            item.matchScore !== undefined
                                                ? `${Number(item.matchScore).toFixed(1)}%`
                                                : '--'}
                                        </td>
                                        <td>{formatDateTime(item.completedAt || item.createdAt)}</td>
                                        <td>
                                            <button
                                                type="button"
                                                className="cvjd-row-select-button"
                                                onClick={() => setSelectedAnalysisId(item.analysisId)}
                                                disabled={starting}
                                            >
                                                {item.analysisId === selectedAnalysisId
                                                    ? 'Đã chọn'
                                                    : 'Chọn'}
                                            </button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>

            {/* Bắt đầu phỏng vấn */}
            <section className="cvjd-analysis-action">
                <div className="cvjd-action-info">
                    <div className="cvjd-action-icon">
                        <span>AI</span>
                    </div>

                    <div>
                        <h3>
                            {selectedAnalysis
                                ? `Phỏng vấn vị trí ${selectedAnalysis.jdPosition || selectedAnalysis.jdTitle || ''}`
                                : 'Sẵn sàng phỏng vấn?'}
                        </h3>
                        <p>
                            Bạn có thể trả lời bằng văn bản hoặc giọng nói.
                            Câu bỏ qua hoặc chưa trả lời sẽ tính 0 điểm.
                        </p>
                    </div>
                </div>

                <button
                    type="button"
                    className="cvjd-analysis-button"
                    disabled={!selectedAnalysisId || starting}
                    onClick={() => onStart(selectedAnalysisId)}
                >
                    {starting ? 'Đang khởi tạo...' : 'Bắt đầu phỏng vấn'}
                    <span>→</span>
                </button>
            </section>

            {error && <p className="dashboard-error">{error}</p>}

            {/* Lịch sử phỏng vấn */}
            <section className="cvjd-selection-section">
                <div className="cvjd-section-heading">
                    <h2>Lịch sử phỏng vấn</h2>
                    <p>Tiếp tục phiên đang dở hoặc xem lại báo cáo.</p>
                </div>

                {!loading && interviews.length === 0 ? (
                    <div className="interview-panel">
                        <p className="interview-hint">Bạn chưa có phiên phỏng vấn nào.</p>
                    </div>
                ) : (
                    <div className="cvjd-table-wrapper interview-panel">
                        <table className="cvjd-table">
                            <thead>
                                <tr>
                                    <th>Vị trí</th>
                                    <th>Số câu</th>
                                    <th>Trạng thái</th>
                                    <th>Bắt đầu</th>
                                    <th />
                                </tr>
                            </thead>

                            <tbody>
                                {interviews.map((item) => (
                                    <tr key={item.sessionId}>
                                        <td>
                                            <strong>{item.jdPosition || 'Chưa xác định'}</strong>
                                        </td>
                                        <td>{item.totalQuestions ?? '--'}</td>
                                        <td>
                                            <span
                                                className={`cvjd-status-badge ${getInterviewBadgeClass(item.status)}`}
                                            >
                                                {INTERVIEW_STATUS_LABELS[item.status] || item.status}
                                            </span>
                                        </td>
                                        <td>{formatDateTime(item.createdAt)}</td>
                                        <td>
                                            {item.status !== 'FAILED' && (
                                                <button
                                                    type="button"
                                                    className="cvjd-row-select-button"
                                                    onClick={() => onOpenSession(item.sessionId)}
                                                >
                                                    {item.status === 'COMPLETED'
                                                        ? 'Xem báo cáo'
                                                        : 'Tiếp tục'}
                                                </button>
                                            )}
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
        </>
    )
}

export default InterviewSetup
