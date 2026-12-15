
import { useEffect, useState } from 'react'

import CVDiagnosisResultModal from '../components/cv-diagnosis/CVDiagnosisResultModal'
import { getCVDisplayInfo } from '../components/cv-diagnosis/cvDisplay'
import { getCVs } from '../services/cvService'

import {
    getCVDiagnoses,
    getCVDiagnosis,
} from '../services/cvDiagnosisService'

import '../../../styles/cv-diagnosis-pages.css'
import '../../../styles/cv-diagnosis-ux.css'

const EMPTY_CV_LOOKUP = new Map()

const STATUS_CONFIG = {
    PENDING: {
        label: 'Chờ xử lý',
        tone: 'warning',
    },
    PROCESSING: {
        label: 'Đang xử lý',
        tone: 'warning',
    },
    COMPLETED: {
        label: 'Hoàn thành',
        tone: 'success',
    },
    FAILED: {
        label: 'Thất bại',
        tone: 'danger',
    },
}

function formatDate(value) {
    if (!value) return '--'

    const date = new Date(value)

    return Number.isNaN(date.getTime())
        ? '--'
        : date.toLocaleString('vi-VN')
}

function formatShortId(value) {
    return typeof value === 'string'
        ? value.slice(0, 8)
        : '--'
}

function CVDiagnosisHistoryPage({ accessToken }) {
    const [records, setRecords] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [refreshKey, setRefreshKey] = useState(0)

    const [cvLookup, setCVLookup] = useState(null)

    // Chỉ sử dụng metadata tương ứng với phiên hiện tại.
    // Không lưu rawText hoặc toàn bộ CV trong state lịch sử.
    const currentLookup =
        cvLookup?.token === accessToken &&
            cvLookup?.refreshKey === refreshKey
            ? cvLookup
            : null

    const cvInfoById =
        currentLookup?.items || EMPTY_CV_LOOKUP

    const [searchTerm, setSearchTerm] = useState('')
    const [statusFilter, setStatusFilter] = useState('ALL')

    const [detailRequest, setDetailRequest] = useState(null)
    const [detail, setDetail] = useState(null)
    const [detailError, setDetailError] = useState('')

    const loadingDetail = Boolean(
        detailRequest && !detail && !detailError
    )

    // Tải danh sách lịch sử từ Core Platform.
    useEffect(() => {
        const controller = new AbortController()
        let cancelled = false

        async function loadHistory() {
            try {
                const response = await getCVDiagnoses(
                    accessToken,
                    { signal: controller.signal }
                )

                if (cancelled) return

                setRecords(response)
                setError('')
            } catch (err) {
                if (cancelled) return

                setRecords([])
                setError(
                    err.message ||
                    'Không thể tải lịch sử chẩn đoán.'
                )
            } finally {
                if (!cancelled) {
                    setLoading(false)
                }
            }
        }

        loadHistory()

        return () => {
            cancelled = true
            controller.abort()
        }

    }, [accessToken, refreshKey])

    // Lấy thông tin nhận diện từ danh sách CV của sinh viên.
    // Nếu tải metadata thất bại, lịch sử vẫn hoạt động.
    useEffect(() => {
        let cancelled = false

        async function loadCVLabels() {
            try {
                const cvs = await getCVs(accessToken)

                if (cancelled) return

                if (!Array.isArray(cvs)) {
                    throw new Error(
                        'Danh sách CV không hợp lệ.'
                    )
                }

                const items = new Map()

                for (const cv of cvs) {
                    if (!cv?.cvId) continue

                    const info = getCVDisplayInfo(cv)

                    items.set(cv.cvId, {
                        title: info.title,
                        skills: info.skills,
                    })
                }

                setCVLookup({
                    token: accessToken,
                    refreshKey,
                    items,
                    failed: false,
                })
            } catch {
                if (!cancelled) {
                    setCVLookup({
                        token: accessToken,
                        refreshKey,
                        items: new Map(),
                        failed: true,
                    })
                }
            }
        }

        loadCVLabels()

        return () => {
            cancelled = true
        }
    }, [accessToken, refreshKey])

    // Lấy báo cáo chi tiết khi sinh viên chọn một bản ghi.

    useEffect(() => {
        if (!detailRequest) return

        const controller = new AbortController()
        let cancelled = false

        async function loadDetail() {
            try {
                const response = await getCVDiagnosis(
                    accessToken,
                    detailRequest.diagnosisId,
                    { signal: controller.signal }
                )

                if (cancelled) return

                if (
                    response.diagnosisId !==
                    detailRequest.diagnosisId
                ) {
                    throw new Error(
                        'Mã chẩn đoán trả về không khớp.'
                    )
                }

                setDetail(response)

                // Cập nhật trạng thái mới nhất của bản ghi.
                setRecords((previous) =>
                    previous.map((item) =>
                        item.diagnosisId === response.diagnosisId
                            ? {
                                ...item,
                                status: response.status,
                                completedAt: response.completedAt,
                            }
                            : item
                    )
                )
            } catch (err) {
                if (cancelled) return

                setDetailError(
                    err.message ||
                    'Không thể lấy chi tiết chẩn đoán.'
                )
            }
        }

        loadDetail()

        return () => {
            cancelled = true
            controller.abort()
        }
    }, [accessToken, detailRequest])

    function handleRefresh() {
        setLoading(true)
        setError('')
        setRefreshKey((previous) => previous + 1)
    }

    function handleOpenDetail(record) {
        if (!record.diagnosisId || loadingDetail) return

        setDetail(null)
        setDetailError('')

        setDetailRequest({
            diagnosisId: record.diagnosisId,
            jdTitle: record.jdTitle,
        })
    }

    function handleCloseDetail() {
        setDetailRequest(null)
        setDetail(null)
        setDetailError('')
    }

    const keyword = searchTerm.trim().toLowerCase()

    const filteredRecords = records.filter((item) => {
        if (
            statusFilter !== 'ALL' &&
            item.status !== statusFilter
        ) {
            return false
        }

        return [
            item.diagnosisId,
            item.cvId,
            item.jdId,
            item.jdTitle,
            cvInfoById.get(item.cvId)?.title,
            ...(cvInfoById.get(item.cvId)?.skills || []),
        ].some((value) =>
            String(value ?? '')
                .toLowerCase()
                .includes(keyword)
        )
    })

    const completedCount = records.filter(
        (item) => item.status === 'COMPLETED'
    ).length

    const processingCount = records.filter(
        (item) =>
            item.status === 'PENDING' ||
            item.status === 'PROCESSING'
    ).length

    const failedCount = records.filter(
        (item) => item.status === 'FAILED'
    ).length

    return (
        <section className="cvdiag-page">
            <header className="cvdiag-page-heading">
                <span className="cvdiag-eyebrow">
                    CV DIAGNOSIS HISTORY
                </span>

                <h1>Lịch sử chẩn đoán CV</h1>

                <p>
                    Xem lại trạng thái và báo cáo chẩn đoán CV
                    đã được lưu trong hệ thống.
                </p>
            </header>

            <div className="cvdiag-history-summary">
                <article className="cvdiag-page-card">
                    <span>Tổng lượt chẩn đoán</span>
                    <strong>{loading || error ? '--' : records.length}</strong>
                </article>

                <article className="cvdiag-page-card">
                    <span>Hoàn thành</span>
                    <strong>{loading || error ? '--' : completedCount}</strong>
                </article>

                <article className="cvdiag-page-card">
                    <span>Đang xử lý</span>
                    <strong>{loading || error ? '--' : processingCount}</strong>
                </article>

                <article className="cvdiag-page-card">
                    <span>Thất bại</span>
                    <strong>{loading || error ? '--' : failedCount}</strong>
                </article>
            </div>

            <section className="cvdiag-page-panel">
                <div className="cvdiag-history-heading">
                    <div>
                        <h2>Danh sách chẩn đoán</h2>

                        <p className="cvdiag-muted">
                            Các yêu cầu đã được tạo của bạn.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="cvdiag-secondary-button"
                        onClick={handleRefresh}
                        disabled={loading || loadingDetail}
                    >
                        Làm mới
                    </button>
                </div>

                <div className="cvdiag-history-filters">
                    <input
                        type="search"
                        aria-label="Tìm kiếm lịch sử chẩn đoán"
                        placeholder="Tìm theo hồ sơ CV, kỹ năng, JD hoặc mã..."
                        value={searchTerm}
                        onChange={(event) =>
                            setSearchTerm(event.target.value)
                        }
                    />

                    <select
                        aria-label="Lọc theo trạng thái"
                        value={statusFilter}
                        onChange={(event) =>
                            setStatusFilter(event.target.value)
                        }
                    >
                        <option value="ALL">Tất cả trạng thái</option>
                        <option value="COMPLETED">Hoàn thành</option>
                        <option value="PENDING">Chờ xử lý</option>
                        <option value="PROCESSING">Đang xử lý</option>
                        <option value="FAILED">Thất bại</option>
                    </select>
                </div>

                {error && (
                    <div
                        className="cvdiag-notice cvdiag-danger"
                        role="alert"
                    >
                        {error}
                    </div>
                )}

                {currentLookup?.failed && (
                    <p
                        className="cvdiag-muted"
                        role="status"
                    >
                        Chưa tải được thông tin nhận diện CV.
                        Bạn vẫn có thể xem báo cáo theo mã hồ sơ.
                    </p>
                )}

                {detailError && (
                    <div
                        className="cvdiag-notice cvdiag-danger"
                        role="alert"
                    >
                        {detailError}
                    </div>
                )}

                {loadingDetail && (
                    <div className="cvdiag-notice" role="status">
                        Đang tải chi tiết chẩn đoán...
                    </div>
                )}

                <div className="cvdiag-history-table-wrapper">
                    <table className="cvdiag-history-table cvdiag-ux-history-table">
                        <thead>
                            <tr>
                                <th>Mã chẩn đoán</th>
                                <th>Hồ sơ CV</th>
                                <th>JD mục tiêu</th>
                                <th>Ngày tạo</th>
                                <th>Hoàn thành</th>
                                <th>Trạng thái</th>
                                <th>Thao tác</th>
                            </tr>
                        </thead>

                        <tbody>
                            {loading ? (
                                <tr>
                                    <td
                                        colSpan={7}
                                        className="cvdiag-table-empty"
                                    >
                                        Đang tải lịch sử...
                                    </td>
                                </tr>
                            ) : filteredRecords.length === 0 ? (
                                <tr>
                                    <td
                                        colSpan={7}
                                        className="cvdiag-table-empty"
                                    >
                                        {error
                                            ? 'Không thể tải dữ liệu.'
                                            : records.length === 0
                                                ? 'Bạn chưa có lịch sử chẩn đoán CV.'
                                                : 'Không tìm thấy kết quả phù hợp.'}
                                    </td>
                                </tr>
                            ) : (
                                filteredRecords.map((record) => {
                                    const cvInfo =
                                        cvInfoById.get(record.cvId)

                                    const status =
                                        STATUS_CONFIG[record.status] || {
                                            label: 'Không xác định',
                                            tone: 'neutral',
                                        }

                                    return (
                                        <tr key={record.diagnosisId}>
                                            <td title={record.diagnosisId}>
                                                <strong>
                                                    DG-{formatShortId(
                                                        record.diagnosisId
                                                    )}
                                                </strong>
                                            </td>

                                            <td className="cvdiag-ux-history-cv">
                                                <strong>
                                                    {cvInfo?.title ||
                                                        'Hồ sơ CV'}
                                                </strong>

                                                <span
                                                    className="cvdiag-ux-id"
                                                    title={record.cvId}
                                                >
                                                    CV-{formatShortId(record.cvId)}
                                                </span>
                                            </td>

                                            <td title={record.jdId}>
                                                {record.jdTitle ||
                                                    `JD-${formatShortId(record.jdId)}`}
                                            </td>

                                            <td>
                                                {formatDate(record.createdAt)}
                                            </td>

                                            <td>
                                                {formatDate(record.completedAt)}
                                            </td>

                                            <td>
                                                <span
                                                    className={`cvdiag-status cvdiag-${status.tone}`}
                                                >
                                                    {status.label}
                                                </span>
                                            </td>

                                            <td>
                                                <button
                                                    type="button"
                                                    className="cvdiag-secondary-button"
                                                    disabled={loadingDetail}
                                                    onClick={() =>
                                                        handleOpenDetail(record)
                                                    }
                                                >
                                                    {record.status === 'COMPLETED'
                                                        ? 'Xem báo cáo'
                                                        : record.status === 'FAILED'
                                                            ? 'Xem lỗi'
                                                            : 'Kiểm tra'}
                                                </button>
                                            </td>
                                        </tr>
                                    )
                                })
                            )}
                        </tbody>
                    </table>
                </div>

                <div className="cvdiag-history-footer">
                    <span>
                        Hiển thị {filteredRecords.length} / {records.length} bản ghi
                    </span>

                    <span>
                        Nhấn Làm mới để cập nhật trạng thái.
                    </span>
                </div>
            </section>

            {detail && (
                <CVDiagnosisResultModal
                    diagnosis={detail}
                    jdTitle={detailRequest?.jdTitle}
                    cvTitle={
                        cvInfoById.get(detail.cvId)?.title
                    }
                    onClose={handleCloseDetail}
                />
            )}
        </section>
    )
}

export default CVDiagnosisHistoryPage
