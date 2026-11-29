
import { useEffect, useState } from 'react'
import '../../../styles/cvjd-analysis.css'

import CVJDSelectionModal from '../components/cvjd-analysis/CVJDSelectionModal'
import CVJDAnalysisResultModal from '../components/cvjd-analysis/CVJDAnalysisResultModal'

import {
    createAnalysis,
    getAnalysis,
} from '../services/cvjdAnalysisService'

function CVJDAnalysisPage({ accessToken }) {
    const [selectedCV, setSelectedCV] = useState(null)
    const [selectedJD, setSelectedJD] = useState(null)

    const [activeModal, setActiveModal] = useState(null)
    const [showResultModal, setShowResultModal] = useState(false)

    const [analysisId, setAnalysisId] = useState(null)
    const [analysis, setAnalysis] = useState(null)

    const [analysisLoading, setAnalysisLoading] = useState(false)
    const [analysisError, setAnalysisError] = useState('')

    const openSelectionModal = (type) => {
        setActiveModal(type)
    }

    const closeModal = () => {
        setActiveModal(null)
    }

    // Tạo yêu cầu phân tích
    const handleAnalysis = async () => {
        if (!selectedCV || !selectedJD || analysisLoading) {
            return
        }

        try {
            setAnalysisLoading(true)
            setAnalysisError('')
            setAnalysis(null)
            setShowResultModal(false)

            const data = await createAnalysis(
                accessToken,
                selectedCV.cvId,
                selectedJD.jdId
            )

            setAnalysisId(data.analysisId)
        } catch (err) {
            setAnalysisError(
                err.message || 'Không thể bắt đầu phân tích CV-JD.'
            )
            setAnalysisLoading(false)
        }
    }

    // Polling kết quả phân tích
    useEffect(() => {
        if (!analysisId) return

        let isMounted = true
        let timeoutId = null
        let pollCount = 0

        const MAX_POLLS = 48
        const POLL_INTERVAL = 2500

        const pollAnalysis = async () => {
            try {
                const data = await getAnalysis(accessToken, analysisId)

                if (!isMounted) return

                if (data.status === 'COMPLETED') {
                    setAnalysis(data)
                    setShowResultModal(true)
                    setAnalysisLoading(false)
                    setAnalysisId(null)
                    return
                }

                if (data.status === 'FAILED') {
                    setAnalysisError(
                        'Phân tích CV-JD thất bại. Vui lòng thử lại.'
                    )
                    setAnalysisLoading(false)
                    setAnalysisId(null)
                    return
                }

                pollCount += 1

                if (pollCount >= MAX_POLLS) {
                    setAnalysisError(
                        'Thời gian phân tích vượt quá giới hạn chờ. Vui lòng thử lại sau.'
                    )
                    setAnalysisLoading(false)
                    setAnalysisId(null)
                    return
                }

                timeoutId = setTimeout(
                    pollAnalysis,
                    POLL_INTERVAL
                )
            } catch (err) {
                if (!isMounted) return

                setAnalysisError(
                    err.message || 'Không thể lấy kết quả phân tích.'
                )
                setAnalysisLoading(false)
                setAnalysisId(null)
            }
        }

        pollAnalysis()

        return () => {
            isMounted = false

            if (timeoutId) {
                clearTimeout(timeoutId)
            }
        }
    }, [analysisId, accessToken])

    return (
        <div className="cvjd-page">

            {/* Page heading */}
            <div className="cvjd-page-heading">
                <div>
                    <span className="cvjd-eyebrow">
                        CV - JD ANALYSIS
                    </span>

                    <h1>Phân tích CV-JD</h1>

                    <p>
                        Đánh giá mức độ phù hợp giữa hồ sơ năng lực
                        của bạn và yêu cầu của vị trí công việc.
                    </p>
                </div>
            </div>

            {/* Selection section */}
            <section className="cvjd-selection-section">

                <div className="cvjd-section-heading">
                    <div>
                        <h2>Lựa chọn dữ liệu phân tích</h2>
                        <p>
                            Chọn một CV và một JD để bắt đầu phân tích.
                        </p>
                    </div>
                </div>

                <div className="cvjd-selection-grid">

                    {/* CV selection */}
                    <article className="cvjd-selection-card">
                        <div className="cvjd-card-header">
                            <div className="cvjd-card-icon cvjd-cv-icon">
                                <span>CV</span>
                            </div>

                            <div>
                                <h3>Hồ sơ CV</h3>
                                <p>Curriculum Vitae</p>
                            </div>
                        </div>

                        {selectedCV ? (
                            <div className="cvjd-selected-file">
                                <div className="cvjd-file-icon">
                                    CV
                                </div>

                                <div className="cvjd-file-info">
                                    <strong>
                                        CV - {selectedCV.cvId?.slice(0, 8)}
                                    </strong>
                                    <span>Đã chọn</span>
                                </div>

                                <button
                                    type="button"
                                    className="cvjd-change-button"
                                    onClick={() => openSelectionModal('cv')}
                                >
                                    Thay đổi
                                </button>
                            </div>
                        ) : (
                            <div className="cvjd-empty-selection">
                                <div className="cvjd-empty-icon">
                                    <span>CV</span>
                                </div>

                                <strong>Chưa chọn CV</strong>

                                <p>
                                    Chọn hồ sơ CV đã tải lên để
                                    thực hiện phân tích.
                                </p>
                            </div>
                        )}

                        <button
                            type="button"
                            className="cvjd-select-button"
                            onClick={() => openSelectionModal('cv')}
                            disabled={analysisLoading}
                        >
                            <span>+</span>
                            {selectedCV ? 'Chọn CV khác' : 'Chọn CV'}
                        </button>
                    </article>

                    {/* JD selection */}
                    <article className="cvjd-selection-card">
                        <div className="cvjd-card-header">
                            <div className="cvjd-card-icon cvjd-jd-icon">
                                <span>JD</span>
                            </div>

                            <div>
                                <h3>Mô tả công việc</h3>
                                <p>Job Description</p>
                            </div>
                        </div>

                        {selectedJD ? (
                            <div className="cvjd-selected-file">
                                <div className="cvjd-file-icon cvjd-jd-file-icon">
                                    JD
                                </div>

                                <div className="cvjd-file-info">
                                    <strong>
                                        {selectedJD.jdPosition || selectedJD.title}
                                    </strong>
                                    <span>Đã chọn</span>
                                </div>

                                <button
                                    type="button"
                                    className="cvjd-change-button"
                                    onClick={() => openSelectionModal('jd')}
                                >
                                    Thay đổi
                                </button>
                            </div>
                        ) : (
                            <div className="cvjd-empty-selection">
                                <div className="cvjd-empty-icon cvjd-jd-empty-icon">
                                    <span>JD</span>
                                </div>

                                <strong>Chưa chọn JD</strong>

                                <p>
                                    Chọn mô tả công việc của vị trí
                                    bạn muốn ứng tuyển.
                                </p>
                            </div>
                        )}

                        <button
                            type="button"
                            className="cvjd-select-button"
                            onClick={() => openSelectionModal('jd')}
                            disabled={analysisLoading}
                        >
                            <span>+</span>
                            {selectedJD ? 'Chọn JD khác' : 'Chọn JD'}
                        </button>
                    </article>
                </div>
            </section>

            {/* Analysis action */}
            <section className="cvjd-analysis-action">
                <div className="cvjd-action-info">
                    <div className="cvjd-action-icon">
                        <span>AI</span>
                    </div>

                    <div>
                        <h3>
                            {analysisLoading
                                ? 'Đang phân tích CV-JD...'
                                : 'Sẵn sàng phân tích?'}
                        </h3>

                        <p>
                            {analysisLoading
                                ? 'Hệ thống AI đang đánh giá mức độ tương thích. Vui lòng chờ.'
                                : 'Hệ thống sẽ đánh giá mức độ tương thích giữa CV và yêu cầu công việc.'}
                        </p>
                    </div>
                </div>

                <button
                    type="button"
                    className="cvjd-analysis-button"
                    disabled={
                        !selectedCV ||
                        !selectedJD ||
                        analysisLoading
                    }
                    onClick={handleAnalysis}
                >
                    {analysisLoading
                        ? 'Đang xử lý...'
                        : 'Phân tích CV-JD'}

                    <span>→</span>
                </button>
            </section>

            {/* Error message */}
            {analysisError && (
                <p className="dashboard-error">
                    {analysisError}
                </p>
            )}

            {/* Selection modal */}
            {activeModal && (
                <CVJDSelectionModal
                    type={activeModal}
                    accessToken={accessToken}
                    onClose={closeModal}
                    onSelect={(item) => {
                        if (activeModal === 'cv') {
                            setSelectedCV(item)
                        } else {
                            setSelectedJD(item)
                        }

                        setActiveModal(null)
                    }}
                />
            )}

            {/* Analysis result modal */}
            {showResultModal && analysis && (
                <CVJDAnalysisResultModal
                    cv={selectedCV}
                    jd={selectedJD}
                    analysis={analysis}
                    onClose={() => setShowResultModal(false)}
                />
            )}
        </div>
    )
}

export default CVJDAnalysisPage
