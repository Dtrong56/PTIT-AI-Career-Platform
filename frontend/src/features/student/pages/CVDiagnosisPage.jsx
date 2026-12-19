
import { useEffect, useRef, useState } from 'react'

import CVDiagnosisSelectionModal from '../components/cv-diagnosis/CVDiagnosisSelectionModal'
import CVDiagnosisResultModal from '../components/cv-diagnosis/CVDiagnosisResultModal'
import { getCVDisplayInfo } from '../components/cv-diagnosis/cvDisplay'

import {
    createCVDiagnosis,
    getCVDiagnosis,
} from '../services/cvDiagnosisService'

import '../../../styles/cv-diagnosis-pages.css'
import '../../../styles/cv-diagnosis-ux.css'

const POLL_INTERVAL = 3000
const POLL_TIMEOUT = 180000

const STATUS_LABELS = {
    PENDING: 'Chờ xử lý',
    PROCESSING: 'Đang chẩn đoán',
    COMPLETED: 'Hoàn thành',
    FAILED: 'Thất bại',
}

function isPending(status) {
    return status === 'PENDING' || status === 'PROCESSING'
}

function isTerminal(status) {
    return status === 'COMPLETED' || status === 'FAILED'
}

function formatDate(value) {
    if (!value) return '--'

    const date = new Date(value)

    return Number.isNaN(date.getTime())
        ? '--'
        : date.toLocaleString('vi-VN')
}

function SelectionCard({
    type,
    selected,
    disabled,
    onChoose,
}) {
    const isCV = type === 'cv'
    const id = isCV ? selected?.cvId : selected?.jdId

    const cvInfo = isCV && selected
        ? getCVDisplayInfo(selected)
        : null

    return (
        <article className="cvdiag-page-card">
            <div className="cvdiag-selection-heading">
                <span className="cvdiag-document-icon">
                    {isCV ? 'CV' : 'JD'}
                </span>

                <div>
                    <h2>
                        {isCV ? 'Hồ sơ CV' : 'JD mục tiêu'}
                    </h2>

                    <p>
                        {isCV
                            ? 'Hồ sơ sinh viên đã lưu'
                            : 'Mô tả công việc đã lưu'}
                    </p>
                </div>
            </div>

            {selected ? (

                <div className="cvdiag-selected-data">
                    <strong className="cvdiag-ux-selected-title">
                        {isCV
                            ? cvInfo.title
                            : selected.title || 'Mô tả công việc'}
                    </strong>

                    {isCV && cvInfo.description && (
                        <p>{cvInfo.description}</p>
                    )}

                    {isCV && cvInfo.skills.length > 0 && (
                        <div
                            className="cvdiag-ux-skills"
                            aria-label="Kỹ năng trong CV"
                        >
                            {cvInfo.skills.map((skill) => (
                                <span key={skill}>
                                    {skill}
                                </span>
                            ))}
                        </div>
                    )}

                    {!isCV && selected.jdPosition && (
                        <p>Vị trí: {selected.jdPosition}</p>
                    )}

                    <p>
                        Cập nhật:{' '}
                        {formatDate(
                            selected.updatedAt ||
                            selected.createdAt
                        )}
                    </p>

                    <p
                        className="cvdiag-ux-id"
                        title={id}
                    >
                        {isCV
                            ? cvInfo.shortId
                            : `JD-${id?.slice(0, 8) || '--'}`}
                    </p>

                    <span className="cvdiag-status cvdiag-success">
                        Đã hoàn tất tiền xử lý
                    </span>
                </div>

            ) : (
                <div className="cvdiag-selection-empty">
                    <strong>
                        Chưa lựa chọn {isCV ? 'CV' : 'JD'}
                    </strong>

                    <p>Vui lòng chọn dữ liệu có sẵn trong hệ thống.</p>
                </div>
            )}

            <button
                type="button"
                className="cvdiag-secondary-button"
                disabled={disabled}
                onClick={onChoose}
            >
                {selected
                    ? `Thay đổi ${isCV ? 'CV' : 'JD'}`
                    : `Chọn ${isCV ? 'CV' : 'JD'} có sẵn`}
            </button>
        </article>
    )
}

function CVDiagnosisPage({ accessToken }) {
    const [selectedCV, setSelectedCV] = useState(null)
    const [selectedJD, setSelectedJD] = useState(null)
    const [selectionType, setSelectionType] = useState(null)

    const [diagnosis, setDiagnosis] = useState(null)
    const [submitting, setSubmitting] = useState(false)
    const [error, setError] = useState('')
    const [pollError, setPollError] = useState('')
    const [pollAttempt, setPollAttempt] = useState(0)
    const [showReport, setShowReport] = useState(false)

    const submitLock = useRef(false)
    const mountedRef = useRef(false)

    const diagnosisId = diagnosis?.diagnosisId
    const pending = isPending(diagnosis?.status)
    const busy = submitting || pending

    const canStart =
        Boolean(accessToken) &&
        Boolean(selectedCV?.cvId) &&
        Boolean(selectedJD?.jdId) &&
        selectedCV?.status === 'COMPLETED' &&
        selectedJD?.status === 'COMPLETED' &&
        !busy

    // Ngăn cập nhật giao diện sau khi rời trang.
    useEffect(() => {
        mountedRef.current = true

        return () => {
            mountedRef.current = false
        }
    }, [])

    // Chỉ polling khi có tác vụ đang xử lý.
    useEffect(() => {
        if (!diagnosisId || !pending) return

        let stopped = false
        let timerId

        const controller = new AbortController()

        const timeoutId = window.setTimeout(() => {
            stopped = true
            window.clearTimeout(timerId)
            controller.abort()

            setPollError(
                'Hệ thống chưa trả về kết quả trong thời gian theo dõi. ' +
                'Tác vụ có thể vẫn đang chạy. Vui lòng tiếp tục kiểm tra.'
            )
        }, POLL_TIMEOUT)

        function stopPolling() {
            stopped = true
            window.clearTimeout(timerId)
            window.clearTimeout(timeoutId)
            controller.abort()
        }

        async function pollDiagnosis() {
            try {
                const response = await getCVDiagnosis(
                    accessToken,
                    diagnosisId,
                    { signal: controller.signal }
                )

                if (stopped) return

                if (response.diagnosisId !== diagnosisId) {
                    throw new Error(
                        'Mã chẩn đoán trả về không khớp.'
                    )
                }

                if (
                    !isPending(response.status) &&
                    !isTerminal(response.status)
                ) {
                    throw new Error(
                        'Trạng thái chẩn đoán không hợp lệ.'
                    )
                }

                setDiagnosis(response)

                if (isTerminal(response.status)) {
                    stopPolling()
                    setShowReport(true)
                    return
                }

                // Đợi request trước hoàn thành mới gửi request tiếp.
                timerId = window.setTimeout(
                    pollDiagnosis,
                    POLL_INTERVAL
                )
            } catch (err) {
                if (stopped) return

                stopPolling()

                setPollError(
                    err.message ||
                    'Không thể kiểm tra trạng thái chẩn đoán.'
                )
            }
        }

        timerId = window.setTimeout(
            pollDiagnosis,
            POLL_INTERVAL
        )

        return stopPolling
    }, [accessToken, diagnosisId, pending, pollAttempt])

    function handleSelect(item) {
        if (busy || item.status !== 'COMPLETED') return

        if (selectionType === 'cv' && item.cvId) {
            setSelectedCV(item)
        } else if (selectionType === 'jd' && item.jdId) {
            setSelectedJD(item)
        } else {
            return
        }

        setDiagnosis(null)
        setError('')
        setPollError('')
        setShowReport(false)
        setSelectionType(null)
    }

    async function handleStartDiagnosis() {
        if (!canStart || submitLock.current) return

        submitLock.current = true
        setSubmitting(true)
        setError('')
        setPollError('')
        setDiagnosis(null)
        setShowReport(false)

        try {
            const response = await createCVDiagnosis(
                accessToken,
                selectedCV.cvId,
                selectedJD.jdId
            )

            if (!mountedRef.current) return

            if (
                !isPending(response.status) &&
                !isTerminal(response.status)
            ) {
                throw new Error(
                    'Trạng thái chẩn đoán trả về không hợp lệ.'
                )
            }

            setDiagnosis(response)

            if (isTerminal(response.status)) {
                setShowReport(true)
            }
        } catch (err) {
            if (!mountedRef.current) return

            setError(
                err.message ||
                'Không thể gửi yêu cầu chẩn đoán CV.'
            )
        } finally {
            submitLock.current = false

            if (mountedRef.current) {
                setSubmitting(false)
            }
        }
    }

    function handleResumePolling() {
        if (!pending || !pollError) return

        setPollError('')
        setPollAttempt((previous) => previous + 1)
    }

    return (
        <section className="cvdiag-page">
            <header className="cvdiag-page-heading">
                <span className="cvdiag-eyebrow">
                    CV DIAGNOSIS
                </span>

                <h1>Chẩn đoán và tối ưu CV</h1>

                <p>
                    Lựa chọn CV và JD mục tiêu đã lưu để kiểm tra
                    từ khóa ATS, cấu trúc hồ sơ và cách trình bày
                    dự án theo mô hình STAR.
                </p>
            </header>

            <div className="cvdiag-page-section-heading">
                <h2>1. Lựa chọn dữ liệu chẩn đoán</h2>
                <p>
                    Chỉ sử dụng CV và JD đã hoàn tất tiền xử lý.
                    Bạn có thể xem nội dung CV trước khi chọn.
                </p>
            </div>

            <div className="cvdiag-selection-grid">
                <SelectionCard
                    type="cv"
                    selected={selectedCV}
                    disabled={busy}
                    onChoose={() => setSelectionType('cv')}
                />

                <SelectionCard
                    type="jd"
                    selected={selectedJD}
                    disabled={busy}
                    onChoose={() => setSelectionType('jd')}
                />
            </div>

            <section className="cvdiag-page-panel">
                <h2>2. Nội dung chẩn đoán</h2>

                <div className="cvdiag-feature-grid">
                    <article>
                        <strong>Keyword Analysis</strong>
                        <p>
                            Xác định từ khóa đã xuất hiện,
                            còn thiếu hoặc chưa rõ minh chứng.
                        </p>
                    </article>

                    <article>
                        <strong>Readability &amp; Layout</strong>
                        <p>
                            Kiểm tra mức độ đầy đủ của
                            năm mục chuẩn trong CV.
                        </p>
                    </article>

                    <article>
                        <strong>STAR Analysis</strong>
                        <p>
                            Nhận xét nội dung mô tả dự án
                            và đề xuất cải thiện theo STAR.
                        </p>
                    </article>
                </div>
            </section>

            <section className="cvdiag-page-panel">
                <h2>3. Thực hiện chẩn đoán</h2>

                <p className="cvdiag-muted">
                    Hệ thống sẽ tổng hợp CV Audit Report
                    để hỗ trợ bạn tự cải thiện hồ sơ.
                    Không tự động chỉnh sửa hoặc tạo file CV mới.
                </p>

                {error && (
                    <div
                        className="cvdiag-notice cvdiag-danger"
                        role="alert"
                    >
                        <p>{error}</p>

                        <p>
                            Nếu yêu cầu bị gián đoạn, hãy kiểm tra
                            Lịch sử chẩn đoán trước khi gửi lại.
                        </p>
                    </div>
                )}

                {submitting && (
                    <div className="cvdiag-notice" role="status">
                        Đang gửi yêu cầu chẩn đoán...
                    </div>
                )}

                {diagnosis && (
                    <div className="cvdiag-task-panel">
                        <strong>
                            {STATUS_LABELS[diagnosis.status] ||
                                diagnosis.status}
                        </strong>

                        <p>
                            Mã chẩn đoán: {diagnosis.diagnosisId}
                        </p>

                        {pending && !pollError && (
                            <div
                                className="cvdiag-processing"
                                role="status"
                            >
                                <span
                                    className="cvdiag-spinner"
                                    aria-hidden="true"
                                />

                                Hệ thống đang xử lý. Kết quả
                                sẽ tự động hiển thị khi hoàn thành.
                            </div>
                        )}

                        {pollError && (
                            <div
                                className="cvdiag-notice cvdiag-warning"
                                role="alert"
                            >
                                <p>{pollError}</p>

                                <button
                                    type="button"
                                    className="cvdiag-secondary-button"
                                    onClick={handleResumePolling}
                                >
                                    Tiếp tục kiểm tra
                                </button>
                            </div>
                        )}

                        {diagnosis.status === 'COMPLETED' && (
                            <div className="cvdiag-notice cvdiag-success">
                                Báo cáo chẩn đoán đã được lưu.
                            </div>
                        )}

                        {diagnosis.status === 'FAILED' && (
                            <div
                                className="cvdiag-notice cvdiag-danger"
                                role="alert"
                            >
                                {diagnosis.errorMessage ||
                                    'Quá trình chẩn đoán thất bại.'}
                            </div>
                        )}

                        {isTerminal(diagnosis.status) && (
                            <button
                                type="button"
                                className="cvdiag-secondary-button"
                                onClick={() => setShowReport(true)}
                            >
                                {diagnosis.status === 'COMPLETED'
                                    ? 'Xem CV Audit Report'
                                    : 'Xem chi tiết lỗi'}
                            </button>
                        )}
                    </div>
                )}

                <div className="cvdiag-page-actions">
                    <span className="cvdiag-muted">
                        {!selectedCV || !selectedJD
                            ? 'Vui lòng lựa chọn đầy đủ CV và JD.'
                            : busy
                                ? 'Yêu cầu đang được xử lý.'
                                : 'Dữ liệu đã sẵn sàng để chẩn đoán.'}
                    </span>

                    <button
                        type="button"
                        className="cvdiag-primary-button"
                        disabled={!canStart}
                        onClick={handleStartDiagnosis}
                    >
                        {submitting
                            ? 'Đang gửi yêu cầu...'
                            : pending
                                ? 'Đang chẩn đoán...'
                                : isTerminal(diagnosis?.status)
                                    ? 'Chẩn đoán lần mới'
                                    : 'Chẩn đoán CV'}
                    </button>
                </div>

                <p className="cvdiag-muted">
                    Bạn có thể xem lại các yêu cầu đã được hệ thống
                    tiếp nhận trong mục Lịch sử chẩn đoán.
                </p>
            </section>

            {selectionType && (
                <CVDiagnosisSelectionModal
                    key={selectionType}
                    type={selectionType}
                    accessToken={accessToken}
                    onSelect={handleSelect}
                    onClose={() => setSelectionType(null)}
                />
            )}

            {showReport && diagnosis && (
                <CVDiagnosisResultModal
                    diagnosis={diagnosis}
                    jdTitle={
                        selectedJD?.title ||
                        selectedJD?.jdPosition
                    }
                    cvTitle={
                        selectedCV
                            ? getCVDisplayInfo(selectedCV).title
                            : undefined
                    }
                    onClose={() => setShowReport(false)}
                />
            )}
        </section>
    )
}

export default CVDiagnosisPage
