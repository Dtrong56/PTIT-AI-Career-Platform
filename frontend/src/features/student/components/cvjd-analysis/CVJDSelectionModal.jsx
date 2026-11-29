
import { useCallback, useEffect, useMemo, useState } from 'react'
import CVUploadForm from './CVUploadForm'
import JDCreateForm from './JDCreateForm'

import { getCVs, uploadCV } from '../services/cvService'
import { getJDs, createJD } from '../services/jdService'

const statusConfig = {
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

const formatDate = (date) => {
    if (!date) return '--'

    const parsedDate = new Date(date)

    if (Number.isNaN(parsedDate.getTime())) {
        return '--'
    }

    return parsedDate.toLocaleDateString('vi-VN')
}

// CV backend không trả về tên file.
const getCVName = (cv) => {
    return `CV-${cv.cvId?.slice(0, 8) || 'UNKNOWN'}`
}

// Backend JD không có trường company riêng.
// Công ty được lưu trong rawContent.
const getJDCompany = (jd) => {
    const rawContent = jd.rawContent || ''
    const match = rawContent.match(/Công ty:\s*(.+)/i)

    return match?.[1]?.trim() || 'Chưa cập nhật'
}

function CVJDSelectionModal({
    type,
    accessToken,
    onClose,
    onSelect,
}) {
    const isCV = type === 'cv'

    const [cvs, setCvs] = useState([])
    const [jds, setJds] = useState([])

    const [searchTerm, setSearchTerm] = useState('')
    const [activeForm, setActiveForm] = useState(null)

    const [loading, setLoading] = useState(false)
    const [submitting, setSubmitting] = useState(false)
    const [error, setError] = useState('')

    const data = isCV ? cvs : jds

    // =========================================
    // LOAD CV / JD FROM BACKEND
    // =========================================

    const loadData = useCallback(async () => {
        setLoading(true)
        setError('')

        try {
            if (isCV) {
                const response = await getCVs(accessToken)

                setCvs(Array.isArray(response) ? response : [])
            } else {
                const response = await getJDs(accessToken)

                setJds(Array.isArray(response) ? response : [])
            }
        } catch (err) {
            setError(
                err.message || 'Không thể tải danh sách dữ liệu.'
            )
        } finally {
            setLoading(false)
        }
    }, [accessToken, isCV])

    
    useEffect(() => {
        let isMounted = true
        let timeoutId

        const fetchData = async () => {
            try {
                const response = isCV
                    ? await getCVs(accessToken)
                    : await getJDs(accessToken)

                if (!isMounted) return

                const records = Array.isArray(response) ? response : []

                if (isCV) {
                    setCvs(records)
                } else {
                    setJds(records)
                }

                // Chỉ tiếp tục polling khi còn bản ghi đang xử lý.
                const hasProcessingRecords = records.some(
                    (item) =>
                        item.status === 'PENDING' ||
                        item.status === 'PROCESSING'
                )

                if (hasProcessingRecords) {
                    timeoutId = setTimeout(fetchData, 3000)
                }
            } catch (err) {
                if (!isMounted) return

                setError(
                    err.message || 'Không thể tải danh sách dữ liệu.'
                )

                // Thử lại sau 5 giây nếu lỗi tạm thời.
                timeoutId = setTimeout(fetchData, 5000)
            } finally {
                if (isMounted) {
                    setLoading(false)
                }
            }
        }

        setLoading(true)
        setError('')
        fetchData()

        return () => {
            isMounted = false
            clearTimeout(timeoutId)
        }
    }, [accessToken, isCV])


    // =========================================
    // SEARCH
    // =========================================

    const filteredData = useMemo(() => {
        const keyword = searchTerm.trim().toLowerCase()

        if (!keyword) return data

        return data.filter((item) => {
            if (isCV) {
                return getCVName(item)
                    .toLowerCase()
                    .includes(keyword)
            }

            const name = item.jdPosition || item.title || ''
            const company = getJDCompany(item)

            return `${name} ${company}`
                .toLowerCase()
                .includes(keyword)
        })
    }, [data, searchTerm, isCV])

    // =========================================
    // REFRESH
    // =========================================

    const handleRefresh = async () => {
        setSearchTerm('')
        await loadData()
    }

    // =========================================
    // UPLOAD CV
    // =========================================

    const handleAddCV = async (file) => {
        if (!file) return

        setSubmitting(true)
        setError('')

        try {
            await uploadCV(accessToken, file)

            await loadData()

            setActiveForm(null)
            setSearchTerm('')
        } catch (err) {
            setError(
                err.message || 'Không thể tải CV lên.'
            )
        } finally {
            setSubmitting(false)
        }
    }

    // =========================================
    // CREATE JD
    // =========================================

    const handleCreateJD = async (formData) => {
        setSubmitting(true)
        setError('')

        try {
            const rawContent = `
                                Công ty: ${formData.company}

                                Mô tả công việc:
                                ${formData.description}

                                Yêu cầu ứng viên:
                                ${formData.requirements}
                                            `.trim()

            await createJD(accessToken, {
                title: formData.title,
                rawContent,
            })

            await loadData()

            setActiveForm(null)
            setSearchTerm('')
        } catch (err) {
            setError(
                err.message || 'Không thể tạo JD.'
            )
        } finally {
            setSubmitting(false)
        }
    }

    // =========================================
    // ADD NEW
    // =========================================

    const handleAddNew = () => {
        setError('')
        setActiveForm(isCV ? 'cv' : 'jd')
    }

    // =========================================
    // SELECT
    // =========================================

    const handleSelect = (item) => {
        if (item.status !== 'COMPLETED') return

        onSelect(item)
    }

    return (
        <div
            className="cvjd-modal-overlay"
            onMouseDown={(event) => {
                if (event.target === event.currentTarget) {
                    onClose()
                }
            }}
        >
            <div
                className={`cvjd-modal cvjd-selection-modal ${
                    activeForm ? 'cvjd-form-modal' : ''
                }`}
                role="dialog"
                aria-modal="true"
                aria-labelledby="cvjd-modal-title"
            >
                <div className="cvjd-modal-header">
                    <div>
                        <h2 id="cvjd-modal-title">
                            {activeForm
                                ? isCV
                                    ? 'Tải lên CV mới'
                                    : 'Tạo JD mới'
                                : isCV
                                    ? 'Lựa chọn CV'
                                    : 'Lựa chọn JD'}
                        </h2>

                        <p>
                            {activeForm
                                ? 'Bổ sung dữ liệu mới vào danh sách.'
                                : isCV
                                    ? 'Chọn hồ sơ CV bạn muốn sử dụng để phân tích.'
                                    : 'Chọn mô tả công việc bạn muốn sử dụng để phân tích.'}
                        </p>
                    </div>

                    <button
                        type="button"
                        className="cvjd-modal-close"
                        onClick={onClose}
                        aria-label="Đóng"
                    >
                        ×
                    </button>
                </div>

                {activeForm ? (
                    <div className="cvjd-modal-form-body">
                        {isCV ? (
                            <CVUploadForm
                                onSubmit={handleAddCV}
                                onCancel={() => setActiveForm(null)}
                                submitting={submitting}
                            />
                        ) : (
                            <JDCreateForm
                                onSubmit={handleCreateJD}
                                onCancel={() => setActiveForm(null)}
                                submitting={submitting}
                            />
                        )}

                        {submitting && (
                            <p>Đang gửi dữ liệu lên hệ thống...</p>
                        )}

                        {error && (
                            <p className="cvjd-error-message">
                                {error}
                            </p>
                        )}
                    </div>
                ) : (
                    <>
                        <div className="cvjd-modal-toolbar">
                            <div className="cvjd-search-box">
                                <span>⌕</span>

                                <input
                                    type="text"
                                    placeholder={
                                        isCV
                                            ? 'Tìm kiếm mã CV...'
                                            : 'Tìm kiếm tên JD hoặc công ty...'
                                    }
                                    value={searchTerm}
                                    onChange={(event) =>
                                        setSearchTerm(event.target.value)
                                    }
                                />

                                {searchTerm && (
                                    <button
                                        type="button"
                                        onClick={() => setSearchTerm('')}
                                        aria-label="Xóa tìm kiếm"
                                    >
                                        ×
                                    </button>
                                )}
                            </div>

                            <button
                                type="button"
                                className="cvjd-refresh-button"
                                onClick={handleRefresh}
                                disabled={loading}
                            >
                                ↻ Làm mới
                            </button>
                        </div>

                        <div className="cvjd-status-legend">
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

                        {error && (
                            <p className="cvjd-error-message">
                                {error}
                            </p>
                        )}

                        <div className="cvjd-table-wrapper">
                            <table className="cvjd-table">
                                <thead>
                                    <tr>
                                        <th>
                                            {isCV
                                                ? 'Mã CV'
                                                : 'Vị trí tuyển dụng'}
                                        </th>

                                        <th>
                                            {isCV
                                                ? 'Loại hồ sơ'
                                                : 'Công ty'}
                                        </th>

                                        <th>Ngày tạo</th>
                                        <th>Trạng thái</th>
                                        <th>Thao tác</th>
                                    </tr>
                                </thead>

                                <tbody>
                                    {loading ? (
                                        <tr>
                                            <td
                                                colSpan="5"
                                                className="cvjd-no-results"
                                            >
                                                Đang tải dữ liệu...
                                            </td>
                                        </tr>
                                    ) : filteredData.length > 0 ? (
                                        filteredData.map((item) => {
                                            const status =
                                                statusConfig[item.status] || {
                                                    label: item.status || 'Không xác định',
                                                    className: 'pending',
                                                }

                                            const isCompleted =
                                                item.status === 'COMPLETED'

                                            const itemName = isCV
                                                ? getCVName(item)
                                                : item.jdPosition || item.title || 'JD chưa có tiêu đề'

                                            const description = isCV
                                                ? 'CV đã tải lên'
                                                : getJDCompany(item)

                                            const itemId = isCV
                                                ? item.cvId
                                                : item.jdId

                                            return (
                                                <tr key={itemId}>
                                                    <td>
                                                        <div className="cvjd-table-name">
                                                            <span
                                                                className={`cvjd-table-file-icon ${
                                                                    isCV
                                                                        ? 'cv'
                                                                        : 'jd'
                                                                }`}
                                                            >
                                                                {isCV ? 'PDF' : 'JD'}
                                                            </span>

                                                            <strong title={itemName}>
                                                                {itemName}
                                                            </strong>
                                                        </div>
                                                    </td>

                                                    <td>{description}</td>

                                                    <td>
                                                        {formatDate(item.createdAt)}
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
                                                            disabled={!isCompleted}
                                                            onClick={() =>
                                                                handleSelect(item)
                                                            }
                                                        >
                                                            Chọn
                                                        </button>
                                                    </td>
                                                </tr>
                                            )
                                        })
                                    ) : (
                                        <tr>
                                            <td
                                                colSpan="5"
                                                className="cvjd-no-results"
                                            >
                                                {searchTerm
                                                    ? 'Không tìm thấy dữ liệu phù hợp.'
                                                    : 'Chưa có dữ liệu. Hãy thêm mới để bắt đầu.'}
                                            </td>
                                        </tr>
                                    )}
                                </tbody>
                            </table>
                        </div>

                        <div className="cvjd-add-new-section">
                            <div>
                                <strong>
                                    Chưa có {isCV ? 'CV phù hợp' : 'JD phù hợp'}?
                                </strong>

                                <p>
                                    {isCV
                                        ? 'Bạn có thể tải lên một hồ sơ CV mới.'
                                        : 'Bạn có thể tạo JD mới bằng cách nhập mô tả công việc.'}
                                </p>
                            </div>

                            <button
                                type="button"
                                className="cvjd-add-new-button"
                                onClick={handleAddNew}
                            >
                                + {isCV ? 'Tải CV mới' : 'Tạo JD mới'}
                            </button>
                        </div>

                        <div className="cvjd-modal-footer">
                            <span>{filteredData.length} bản ghi</span>

                            <button
                                type="button"
                                className="cvjd-modal-cancel"
                                onClick={onClose}
                            >
                                Đóng
                            </button>
                        </div>
                    </>
                )}
            </div>
        </div>
    )
}

export default CVJDSelectionModal
