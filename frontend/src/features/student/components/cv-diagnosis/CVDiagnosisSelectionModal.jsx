
import { useEffect, useId, useRef, useState } from 'react'

import { getCVs } from '../../services/cvService'
import { getJDs } from '../../services/jdService'
import { getCVDisplayInfo } from './cvDisplay'

import '../../../../styles/cvjd-analysis.css'
import '../../../../styles/cv-diagnosis-selection.css'
import '../../../../styles/cv-diagnosis-ux.css'

const STATUS_CONFIG = {
    COMPLETED: {
        label: 'Hoàn tất',
        className: 'completed',
    },
    PENDING: {
        label: 'Chờ xử lý',
        className: 'pending',
    },
    PROCESSING: {
        label: 'Đang xử lý',
        className: 'pending',
    },
    FAILED: {
        label: 'Thất bại',
        className: 'failed',
    },
}

const POLL_INTERVAL = 3000

function formatDate(value) {
    if (!value) return '--'

    const date = new Date(value)

    return Number.isNaN(date.getTime())
        ? '--'
        : date.toLocaleString('vi-VN', {
            day: '2-digit',
            month: '2-digit',
            year: 'numeric',
            hour: '2-digit',
            minute: '2-digit',
            hour12: false,
        })
}

function getTimestamp(value) {
    return new Date(value || 0).getTime() || 0
}

function ProcessingStatus({ status }) {
    const config = STATUS_CONFIG[status] || {
        label: 'Không xác định',
        className: 'pending',
    }

    return (
        <span className={`cvjd-status-badge ${config.className}`}>
            {config.label}
        </span>
    )
}

// Thẻ nhận diện hồ sơ CV.
function CVCard({
    item,
    info,
    canSelect,
    onPreview,
    onSelect,
}) {
    return (
        <article className="cvdiag-picker-card">
            <div className="cvdiag-picker-card-main">
                <span
                    className="cvdiag-picker-file-icon"
                    aria-hidden="true"
                >
                    CV
                </span>

                <div className="cvdiag-picker-card-info">
                    <h3>{info.title}</h3>

                    {info.description && (
                        <p>{info.description}</p>
                    )}

                    {info.skills.length > 0 && (
                        <div
                            className="cvdiag-ux-skills"
                            aria-label="Kỹ năng trong CV"
                        >
                            {info.skills.map((skill) => (
                                <span key={skill}>{skill}</span>
                            ))}

                            {info.allSkills.length >
                                info.skills.length && (
                                    <span>
                                        +{info.allSkills.length -
                                            info.skills.length}
                                    </span>
                                )}
                        </div>
                    )}

                    <div className="cvdiag-picker-meta">
                        <span>
                            Cập nhật:{' '}
                            {formatDate(
                                item.updatedAt || item.createdAt
                            )}
                        </span>

                        <span title={item.cvId}>
                            {info.shortId}
                        </span>
                    </div>

                    {!info.previewText && (
                        <p>Chưa có nội dung để xem trước.</p>
                    )}
                </div>
            </div>

            <div className="cvdiag-picker-card-actions">
                <ProcessingStatus status={item.status} />

                <div className="cvdiag-picker-buttons">
                    {info.previewText && (
                        <button
                            type="button"
                            className="cvdiag-picker-secondary"
                            onClick={onPreview}
                        >
                            Xem nội dung CV
                        </button>
                    )}

                    <button
                        type="button"
                        className="cvdiag-picker-primary"
                        disabled={!canSelect}
                        onClick={onSelect}
                    >
                        {canSelect ? 'Chọn CV' : 'Chưa sẵn sàng'}
                    </button>
                </div>
            </div>
        </article>
    )
}

function CVDiagnosisSelectionModal({
    type,
    accessToken,
    onSelect,
    onClose,
}) {
    const isCV = type === 'cv'
    const titleId = useId()

    const dialogRef = useRef(null)
    const searchRef = useRef(null)
    const previewHeadingRef = useRef(null)
    const contentRef = useRef(null)

    const [records, setRecords] = useState([])
    const [searchTerm, setSearchTerm] = useState('')
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [refreshKey, setRefreshKey] = useState(0)
    const [previewId, setPreviewId] = useState(null)

    // Native dialog quản lý focus bên trong Modal.
    useEffect(() => {
        const dialog = dialogRef.current

        if (dialog && !dialog.open) {
            dialog.showModal()
        }

        return () => {
            if (dialog?.open) {
                dialog.close()
            }
        }
    }, [])

    // Điều chỉnh vị trí cuộn và focus khi xem CV.
    useEffect(() => {
        if (contentRef.current) {
            contentRef.current.scrollTop = 0
        }

        if (previewId) {
            previewHeadingRef.current?.focus()
        } else {
            searchRef.current?.focus()
        }
    }, [previewId])

    // Sử dụng API danh sách và polling preprocessing.
    useEffect(() => {
        let cancelled = false
        let timeoutId

        async function loadRecords() {
            try {
                const response = isCV
                    ? await getCVs(accessToken)
                    : await getJDs(accessToken)

                if (cancelled) return

                if (!Array.isArray(response)) {
                    throw new Error(
                        'Danh sách dữ liệu không đúng định dạng.'
                    )
                }

                setRecords(response)
                setError('')

                const hasPendingRecords = response.some(
                    (item) =>
                        ['PENDING', 'PROCESSING'].includes(
                            item.status
                        )
                )

                if (hasPendingRecords) {
                    timeoutId = window.setTimeout(
                        loadRecords,
                        POLL_INTERVAL
                    )
                }
            } catch (err) {
                if (cancelled) return

                setRecords([])

                setError(
                    err.status === 401
                        ? 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.'
                        : err.message ||
                        'Không thể tải danh sách CV/JD.'
                )
            } finally {
                if (!cancelled) {
                    setLoading(false)
                }
            }
        }

        loadRecords()

        return () => {
            cancelled = true
            window.clearTimeout(timeoutId)
        }
    }, [accessToken, isCV, refreshKey])

    function handleRefresh() {
        setLoading(true)
        setError('')
        setRefreshKey((previous) => previous + 1)
    }

    // Chỉ được chọn dữ liệu COMPLETED.
    function canSelectItem(item) {
        return (
            Boolean(isCV ? item?.cvId : item?.jdId) &&
            !loading &&
            !error &&
            item?.status === 'COMPLETED'
        )
    }

    function handleSelect(item) {
        if (canSelectItem(item)) {
            onSelect(item)
        }
    }

    const keyword = searchTerm.trim().toLowerCase()

    const filtered = [...records]
        .sort(
            (a, b) =>
                getTimestamp(b.updatedAt || b.createdAt) -
                getTimestamp(a.updatedAt || a.createdAt) ||
                getTimestamp(b.createdAt) -
                getTimestamp(a.createdAt)
        )
        .map((item) => ({
            item,
            info: isCV ? getCVDisplayInfo(item) : null,
        }))
        .filter(({ item, info }) =>
            !keyword ||
            (
                isCV
                    ? [item.cvId, info.searchText]
                    : [item.jdId, item.title, item.jdPosition]
            ).some((value) =>
                String(value ?? '')
                    .toLowerCase()
                    .includes(keyword)
            )
        )

    const previewItem =
        isCV && previewId
            ? records.find(
                (item) => item.cvId === previewId
            )
            : null

    const previewInfo = previewItem
        ? getCVDisplayInfo(previewItem)
        : null

    const isPreview = Boolean(previewId)

    const emptyText = error
        ? 'Không thể tải dữ liệu.'
        : keyword
            ? 'Không tìm thấy dữ liệu phù hợp.'
            : `Chưa có ${isCV ? 'CV' : 'JD'} đã lưu.`

    return (
        <dialog
            ref={dialogRef}
            className="cvdiag-picker-dialog"
            aria-labelledby={titleId}
            onCancel={(event) => {
                event.preventDefault()

                if (isPreview) {
                    setPreviewId(null)
                } else {
                    onClose()
                }
            }}
        >
            <header className="cvdiag-picker-header">
                <div>
                    <span className="cvdiag-picker-eyebrow">
                        CV DIAGNOSIS
                    </span>

                    <h2 id={titleId}>
                        {isPreview
                            ? 'Xem nội dung CV'
                            : isCV
                                ? 'Lựa chọn CV chẩn đoán'
                                : 'Lựa chọn JD mục tiêu'}
                    </h2>

                    <p>
                        {isPreview
                            ? 'Kiểm tra nội dung trước khi lựa chọn hồ sơ.'
                            : isCV
                                ? 'Chọn hồ sơ đã lưu mà bạn muốn kiểm tra và cải thiện.'
                                : 'Chọn công việc đã lưu để đối chiếu với CV.'}
                    </p>
                </div>

                <button
                    type="button"
                    className="cvdiag-picker-close"
                    onClick={onClose}
                    aria-label="Đóng cửa sổ"
                >
                    ×
                </button>
            </header>

            {!isPreview && (
                <div className="cvdiag-picker-tools">
                    <div className="cvdiag-picker-search">
                        <input
                            ref={searchRef}
                            type="search"
                            aria-label={
                                isCV
                                    ? 'Tìm kiếm CV'
                                    : 'Tìm kiếm JD'
                            }
                            placeholder={
                                isCV
                                    ? 'Tìm theo kỹ năng, dự án, nội dung CV...'
                                    : 'Tìm theo tiêu đề hoặc vị trí công việc...'
                            }
                            value={searchTerm}
                            onChange={(event) =>
                                setSearchTerm(event.target.value)
                            }
                        />

                        {searchTerm && (
                            <button
                                type="button"
                                className="cvdiag-picker-secondary"
                                onClick={() => setSearchTerm('')}
                            >
                                Xóa
                            </button>
                        )}

                        <button
                            type="button"
                            className="cvdiag-picker-secondary"
                            onClick={handleRefresh}
                            disabled={loading}
                        >
                            ↻ Làm mới
                        </button>
                    </div>

                    <div className="cvdiag-picker-legend">
                        <span>
                            <i className="cvjd-status-dot completed" />
                            Hoàn tất
                        </span>

                        <span>
                            <i className="cvjd-status-dot pending" />
                            Đang xử lý
                        </span>

                        <span>
                            <i className="cvjd-status-dot failed" />
                            Thất bại
                        </span>
                    </div>
                </div>
            )}

            <div
                ref={contentRef}
                className="cvdiag-picker-content"
                aria-busy={loading}
            >
                {error && (
                    <div
                        className="cvdiag-picker-error"
                        role="alert"
                    >
                        {error}
                    </div>
                )}

                {isPreview ? (
                    <section className="cvdiag-picker-preview">
                        <h3
                            ref={previewHeadingRef}
                            tabIndex={-1}
                        >
                            {previewInfo?.title ||
                                'Hồ sơ không còn khả dụng'}
                        </h3>

                        {previewInfo && (
                            <p className="cvdiag-picker-preview-meta">
                                {previewInfo.shortId}
                                {' · '}
                                {formatDate(
                                    previewItem.updatedAt ||
                                    previewItem.createdAt
                                )}
                            </p>
                        )}

                        {previewInfo?.previewText ? (
                            <>
                                <div className="cvdiag-picker-notice">
                                    {previewInfo.previewLabel}.
                                    Nội dung này không phải bản PDF
                                    gốc và có thể khác bố cục tài
                                    liệu ban đầu.
                                </div>

                                <div className="cvdiag-picker-preview-text">
                                    {previewInfo.previewText}
                                </div>
                            </>
                        ) : (
                            <p role="status">
                                Không có nội dung để xem trước.
                            </p>
                        )}
                    </section>
                ) : loading ? (
                    <p
                        className="cvdiag-picker-empty"
                        role="status"
                    >
                        Đang tải dữ liệu...
                    </p>
                ) : filtered.length === 0 ? (
                    <p className="cvdiag-picker-empty">
                        {emptyText}
                    </p>
                ) : isCV ? (
                    <div className="cvdiag-picker-cards">
                        {filtered.map(({ item, info }) => (
                            <CVCard
                                key={item.cvId}
                                item={item}
                                info={info}
                                canSelect={canSelectItem(item)}
                                onPreview={() =>
                                    setPreviewId(item.cvId)
                                }
                                onSelect={() =>
                                    handleSelect(item)
                                }
                            />
                        ))}
                    </div>
                ) : (
                    <div className="cvdiag-picker-table-wrap">
                        <table className="cvjd-table cvdiag-picker-jd-table">
                            <thead>
                                <tr>
                                    <th>Công việc mục tiêu</th>
                                    <th>Ngày tạo</th>
                                    <th>Cập nhật lần cuối</th>
                                    <th>Trạng thái</th>
                                    <th>Thao tác</th>
                                </tr>
                            </thead>

                            <tbody>
                                {filtered.map(({ item }) => (
                                    <tr key={item.jdId}>
                                        <td className="cvdiag-picker-jd-name">
                                            <div className="cvdiag-document-info">
                                                <strong>
                                                    {item.title ||
                                                        'Mô tả công việc'}
                                                </strong>

                                                {item.jdPosition && (
                                                    <span className="cvdiag-document-description">
                                                        {item.jdPosition}
                                                    </span>
                                                )}

                                                <span
                                                    className="cvdiag-document-id"
                                                    title={item.jdId}
                                                >
                                                    JD-{item.jdId?.slice(0, 8) || '--'}
                                                </span>
                                            </div>
                                        </td>

                                        <td>
                                            {formatDate(item.createdAt)}
                                        </td>

                                        <td>
                                            {formatDate(item.updatedAt)}
                                        </td>

                                        <td>
                                            <ProcessingStatus
                                                status={item.status}
                                            />
                                        </td>

                                        <td>
                                            <button
                                                type="button"
                                                className="cvdiag-picker-secondary"
                                                disabled={!canSelectItem(item)}
                                                onClick={() =>
                                                    handleSelect(item)
                                                }
                                            >
                                                {canSelectItem(item)
                                                    ? 'Chọn JD'
                                                    : 'Chưa sẵn sàng'}
                                            </button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                )}
            </div>

            <footer className="cvdiag-picker-footer">
                {isPreview ? (
                    <>
                        <button
                            type="button"
                            className="cvdiag-picker-secondary"
                            onClick={() => setPreviewId(null)}
                        >
                            ← Quay lại danh sách
                        </button>

                        <button
                            type="button"
                            className="cvdiag-picker-primary"
                            disabled={!canSelectItem(previewItem)}
                            onClick={() =>
                                handleSelect(previewItem)
                            }
                        >
                            {canSelectItem(previewItem)
                                ? 'Chọn CV này'
                                : 'Chưa sẵn sàng'}
                        </button>
                    </>
                ) : (
                    <>
                        <div>
                            <span className="cvdiag-picker-count">
                                {loading
                                    ? 'Đang tải...'
                                    : `${filtered.length} / ${records.length} bản ghi`}
                            </span>

                            <p>
                                Chỉ chọn CV/JD đã hoàn tất tiền
                                xử lý. Nếu chưa có dữ liệu,
                                hãy dùng chức năng tải CV
                                hoặc tạo JD hiện có.
                            </p>
                        </div>

                        <button
                            type="button"
                            className="cvdiag-picker-secondary"
                            onClick={onClose}
                        >
                            Đóng
                        </button>
                    </>
                )}
            </footer>
        </dialog>
    )
}

export default CVDiagnosisSelectionModal
