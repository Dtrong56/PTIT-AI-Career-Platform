
import { useCallback, useEffect, useMemo, useState } from 'react'

import {
    getAnalyses,
    getAnalysis,
} from '../services/cvjdAnalysisService'

import CVJDAnalysisResultModal from '../components/cvjd-analysis/CVJDAnalysisResultModal'

import '../../../styles/dashboard.css'

const statusConfig = {
    PENDING: {
        label: 'Chờ xử lý',
        className: 'pending',
    },
    PROCESSING: {
        label: 'Đang phân tích',
        className: 'pending',
    },
    COMPLETED: {
        label: 'Hoàn thành',
        className: 'completed',
    },
    FAILED: {
        label: 'Thất bại',
        className: 'failed',
    },
}

const formatDateTime = (value) => {
    if (!value) return '--'

    const date = new Date(value)

    if (Number.isNaN(date.getTime())) return '--'

    return date.toLocaleString('vi-VN', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
        hour12: false,
    })
}

const formatScore = (value) => {
    if (value === null || value === undefined) return '--'

    return `${Number(value).toFixed(1)}%`
}

const shortId = (value, prefix) => {
    if (!value) return '--'

    return `${prefix}-${value.slice(0, 8)}`
}

function AnalysisHistoryPage({ accessToken }) {
    const [analyses, setAnalyses] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [searchTerm, setSearchTerm] = useState('')
    const [statusFilter, setStatusFilter] = useState('ALL')

    const [selectedAnalysis, setSelectedAnalysis] = useState(null)
    const [detailLoading, setDetailLoading] = useState(false)
    const [detailError, setDetailError] = useState('')

    const loadHistory = useCallback(async () => {
        setLoading(true)
        setError('')

        try {
            const response = await getAnalyses(accessToken)
            setAnalyses(Array.isArray(response) ? response : [])
        } catch (err) {
            setError(
                err.message || 'Không thể tải lịch sử phân tích.'
            )
        } finally {
            setLoading(false)
        }
    }, [accessToken])

    useEffect(() => {
        loadHistory()
    }, [loadHistory])

    // Sắp xếp mới nhất lên đầu, sau đó lọc tìm kiếm và trạng thái.
    const filteredAnalyses = useMemo(() => {
        const sorted = [...analyses].sort((a, b) => {
            const timeA = new Date(a.createdAt || 0).getTime()
            const timeB = new Date(b.createdAt || 0).getTime()

            return (
                (Number.isNaN(timeB) ? 0 : timeB) -
                (Number.isNaN(timeA) ? 0 : timeA)
            )
        })

        const keyword = searchTerm.trim().toLowerCase()

        return sorted.filter((item) => {
            const matchesStatus =
                statusFilter === 'ALL' ||
                item.status === statusFilter

            const matchesKeyword =
                !keyword ||
                [
                    item.analysisId,
                    item.cvId,
                    item.jdId,
                ].some((value) =>
                    value?.toLowerCase().includes(keyword)
                )

            return matchesStatus && matchesKeyword
        })
    }, [analyses, searchTerm, statusFilter])

    const handleViewResult = async (item) => {
        if (item.status !== 'COMPLETED') return

        setDetailLoading(true)
        setDetailError('')

        try {
            // Lấy dữ liệu chi tiết mới nhất, bao gồm skillGaps.
            const detail = await getAnalysis(
                accessToken,
                item.analysisId
            )

            setSelectedAnalysis(detail)
        } catch (err) {
            setDetailError(
                err.message || 'Không thể tải kết quả phân tích.'
            )
        } finally {
            setDetailLoading(false)
        }
    }

    return (
        <section className="analysis-history-page">
            <div className="dashboard-page-heading">
                <h1>Lịch sử phân tích CV-JD</h1>
                <p>
                    Theo dõi các lần phân tích CV và JD đã thực hiện,
                    xem lại điểm số và kết quả đánh giá.
                </p>
            </div>

            <div className="analysis-history-summary">
                <article className="dashboard-card">
                    <h3>Tổng lượt phân tích</h3>
                    <p>{analyses.length}</p>
                </article>

                <article className="dashboard-card">
                    <h3>Hoàn thành</h3>
                    <p>
                        {analyses.filter(
                            (item) => item.status === 'COMPLETED'
                        ).length}
                    </p>
                </article>

                <article className="dashboard-card">
                    <h3>Đang xử lý</h3>
                    <p>
                        {analyses.filter((item) =>
                            ['PENDING', 'PROCESSING'].includes(item.status)
                        ).length}
                    </p>
                </article>

                <article className="dashboard-card">
                    <h3>Thất bại</h3>
                    <p>
                        {analyses.filter(
                            (item) => item.status === 'FAILED'
                        ).length}
                    </p>
                </article>
            </div>

            <section className="analysis-history-panel">
                <div className="analysis-history-heading">
                    <div>
                        <h2>Danh sách phân tích</h2>
                        <p>
                            Các lần phân tích được sắp xếp theo thời gian
                            tạo mới nhất.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="cvjd-refresh-button"
                        onClick={loadHistory}
                        disabled={loading}
                    >
                        ↻ Làm mới
                    </button>
                </div>

                <div className="analysis-history-toolbar">
                    <input
                        type="text"
                        placeholder="Tìm mã phân tích, CV hoặc JD..."
                        value={searchTerm}
                        onChange={(event) =>
                            setSearchTerm(event.target.value)
                        }
                    />

                    <select
                        value={statusFilter}
                        onChange={(event) =>
                            setStatusFilter(event.target.value)
                        }
                    >
                        <option value="ALL">Tất cả trạng thái</option>
                        <option value="PENDING">Chờ xử lý</option>
                        <option value="PROCESSING">Đang phân tích</option>
                        <option value="COMPLETED">Hoàn thành</option>
                        <option value="FAILED">Thất bại</option>
                    </select>
                </div>

                {error && (
                    <div className="analysis-history-message error">
                        <p>{error}</p>
                        <button type="button" onClick={loadHistory}>
                            Thử lại
                        </button>
                    </div>
                )}

                {detailError && (
                    <p className="cvjd-error-message">
                        {detailError}
                    </p>
                )}

                <div className="cvjd-table-wrapper">
                    <table className="cvjd-table analysis-history-table">
                        <thead>
                            <tr>
                                <th>Mã phân tích</th>
                                <th>CV</th>
                                <th>JD</th>
                                <th>Match Score</th>
                                <th>Skill Score</th>
                                <th>Ngày phân tích</th>
                                <th>Trạng thái</th>
                                <th>Thao tác</th>
                            </tr>
                        </thead>

                        <tbody>
                            {loading ? (
                                <tr>
                                    <td colSpan={8} className="cvjd-no-results">
                                        Đang tải lịch sử phân tích...
                                    </td>
                                </tr>
                            ) : filteredAnalyses.length > 0 ? (
                                filteredAnalyses.map((item) => {
                                    const status =
                                        statusConfig[item.status] || {
                                            label: item.status || 'Không xác định',
                                            className: 'pending',
                                        }

                                    return (
                                        <tr key={item.analysisId}>
                                            <td>
                                                <strong>
                                                    {shortId(
                                                        item.analysisId,
                                                        'ANL'
                                                    )}
                                                </strong>
                                            </td>

                                            <td>
                                                {shortId(item.cvId, 'CV')}
                                            </td>

                                            <td>
                                                {shortId(item.jdId, 'JD')}
                                            </td>

                                            <td>
                                                {formatScore(item.matchScore)}
                                            </td>

                                            <td>
                                                {item.skillScore === null ||
                                                item.skillScore === undefined
                                                    ? '--'
                                                    : `${(
                                                        Number(item.skillScore) * 100
                                                    ).toFixed(1)}%`}
                                            </td>

                                            <td>
                                                {formatDateTime(item.createdAt)}
                                            </td>

                                            <td>
                                                <span
                                                    className={`cvjd-status-badge ${status.className}`}
                                                >
                                                    {status.label}
                                                </span>
                                            </td>

                                            <td>
                                                <button
                                                    type="button"
                                                    className="cvjd-row-select-button"
                                                    disabled={
                                                        item.status !== 'COMPLETED' ||
                                                        detailLoading
                                                    }
                                                    onClick={() =>
                                                        handleViewResult(item)
                                                    }
                                                >
                                                    Xem kết quả
                                                </button>
                                            </td>
                                        </tr>
                                    )
                                })
                            ) : (
                                <tr>
                                    <td colSpan={8} className="cvjd-no-results">
                                        {analyses.length === 0
                                            ? 'Bạn chưa thực hiện phân tích CV-JD nào.'
                                            : 'Không tìm thấy kết quả phù hợp.'}
                                    </td>
                                </tr>
                            )}
                        </tbody>
                    </table>
                </div>

                <div className="analysis-history-footer">
                    Hiển thị {filteredAnalyses.length} / {analyses.length} lượt phân tích
                </div>
            </section>

            {selectedAnalysis && (
                <CVJDAnalysisResultModal
                    cv={{ cvId: selectedAnalysis.cvId }}
                    jd={{
                        jdId: selectedAnalysis.jdId,
                        title: shortId(selectedAnalysis.jdId, 'JD'),
                    }}
                    analysis={selectedAnalysis}
                    onClose={() => setSelectedAnalysis(null)}
                />
            )}

            {detailLoading && (
                <div className="analysis-history-loading">
                    Đang tải kết quả phân tích...
                </div>
            )}
        </section>
    )
}

export default AnalysisHistoryPage
