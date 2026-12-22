
import { useEffect, useId, useRef } from 'react'

import '../../../../styles/cv-diagnosis.css'
import '../../../../styles/cv-diagnosis-ux.css'

const SECTION_LABELS = {
    Summary: 'Giới thiệu',
    Skills: 'Kỹ năng',
    Experience: 'Kinh nghiệm',
    Projects: 'Dự án',
    Education: 'Học vấn',
}

const STAR_COMPONENTS = [
    { key: 'situation', label: 'S – Situation', description: 'Bối cảnh' },
    { key: 'task', label: 'T – Task', description: 'Nhiệm vụ' },
    { key: 'action', label: 'A – Action', description: 'Hành động' },
    { key: 'result', label: 'R – Result', description: 'Kết quả' },
]

const STAR_STATUS = {
    present: { label: 'Đã thể hiện', tone: 'success' },
    partial: { label: 'Chưa đầy đủ', tone: 'warning' },
    missing: { label: 'Còn thiếu', tone: 'danger' },
}

const RECOMMENDATION_LABELS = {
    KEYWORD_ANALYSIS: 'Dữ liệu từ khóa',
    KEYWORD_GAP: 'Từ khóa còn thiếu',
    KEYWORD_UNCLEAR: 'Từ khóa chưa rõ',
    LAYOUT: 'Cấu trúc CV',
    STAR: 'Nội dung theo STAR',
}

function isObject(value) {
    return value !== null &&
        typeof value === 'object' &&
        !Array.isArray(value)
}

function asArray(value) {
    return Array.isArray(value) ? value : []
}

function getFoundKeywordCount(data) {
    const matched = asArray(data?.matchedKeywords)
        .filter((item) => typeof item === 'string')

    const unclear = asArray(data?.unclearKeywords)
        .filter((item) => typeof item === 'string')

    return new Set(
        [...matched, ...unclear]
            .map((keyword) => keyword.trim().toLowerCase())
            .filter(Boolean)
    ).size
}

function asText(value, fallback = '') {
    return typeof value === 'string' && value.trim()
        ? value
        : fallback
}

function isValidPercent(value) {
    return typeof value === 'number' &&
        Number.isFinite(value) &&
        value >= 0 &&
        value <= 100
}

function formatPercent(value) {
    if (!isValidPercent(value)) return 'N/A'

    return `${value.toLocaleString('vi-VN', {
        maximumFractionDigits: 2,
    })}%`
}

function formatDateTime(value) {
    if (!value) return '--'

    const date = new Date(value)

    return Number.isNaN(date.getTime())
        ? '--'
        : date.toLocaleString('vi-VN')
}

function isValidReport(report) {
    return isObject(report) &&
        isObject(report.summary) &&
        isObject(report.keywordAnalysis) &&
        isObject(report.layoutAnalysis) &&
        isObject(report.starAnalysis) &&
        Array.isArray(report.recommendations) &&
        Array.isArray(report.keywordAnalysis.matchedKeywords) &&
        Array.isArray(report.keywordAnalysis.missingKeywords) &&
        Array.isArray(report.layoutAnalysis.sections) &&
        Array.isArray(report.layoutAnalysis.missingSections) &&
        Array.isArray(report.starAnalysis.entries) &&
        ['COMPLETED', 'INSUFFICIENT_DATA'].includes(
            report.starAnalysis.status
        )
}

function StatusLabel({ tone = 'neutral', children }) {
    return (
        <span className={`cvdiag-status cvdiag-${tone}`}>
            {children}
        </span>
    )
}

function ScoreCard({ title, value, description }) {
    return (
        <div className="cvdiag-score-card">
            <h3>{title}</h3>

            <strong className="cvdiag-score-value">
                {formatPercent(value)}
            </strong>

            {isValidPercent(value) && (
                <progress
                    className="cvdiag-progress"
                    value={value}
                    max={100}
                    aria-label={title}
                />
            )}

            <p>{description}</p>
        </div>
    )
}

function KeywordGroup({ title, keywords, tone }) {
    return (
        <div className="cvdiag-keyword-group">
            <h4>
                {title} ({keywords.length})
            </h4>

            {keywords.length > 0 ? (
                <div className="cvdiag-tags">
                    {keywords.map((keyword, index) => (
                        <StatusLabel
                            key={`${keyword}-${index}`}
                            tone={tone}
                        >
                            {keyword}
                        </StatusLabel>
                    ))}
                </div>
            ) : (
                <p className="cvdiag-muted">
                    Không có từ khóa thuộc nhóm này.
                </p>
            )}
        </div>
    )
}

function KeywordAnalysis({ data }) {
    const matched = asArray(data.matchedKeywords)
        .filter((item) => typeof item === 'string')

    const missing = asArray(data.missingKeywords)
        .filter((item) => typeof item === 'string')

    // Báo cáo cũ có thể chưa có trường unclearKeywords.
    const hasUnclearData = Array.isArray(data.unclearKeywords)

    const unclear = asArray(data.unclearKeywords)
        .filter((item) => typeof item === 'string')
    const foundKeywordCount = getFoundKeywordCount(data)

    // Hỗ trợ báo cáo cũ và mới:
    // Unclear có thể là tập con của Matched
    // hoặc là nhóm riêng biệt.
    const unclearSet = new Set(
        unclear.map((keyword) => keyword.trim().toLowerCase())
    )

    const clearlyMatched = matched.filter(
        (keyword) => !unclearSet.has(keyword.trim().toLowerCase())
    )

    return (
        <section className="cvdiag-section">
            <h3>01. Phân tích từ khóa ATS</h3>

            <p className="cvdiag-muted">
                Đối chiếu các từ khóa quan trọng trong JD
                với nội dung CV.
            </p>

            {data.hasJdKeywords === false ? (
                <div className="cvdiag-notice cvdiag-warning">
                    JD chưa có danh sách kỹ năng hợp lệ.
                    Không đủ dữ liệu để tính Keyword Coverage.
                </div>
            ) : (
                <>
                    <div className="cvdiag-keyword-summary">
                        <div>
                            <span>Tổng từ khóa JD</span>
                            <strong>{data.totalKeywords ?? '--'}</strong>
                        </div>

                        <div>
                            <span>Đã xuất hiện trong CV</span>
                            <strong>{foundKeywordCount}</strong>
                        </div>

                        <div>
                            <span>Còn thiếu</span>
                            <strong>{missing.length}</strong>
                        </div>
                    </div>

                    {hasUnclearData ? (
                        <>
                            <KeywordGroup
                                title="Đã xuất hiện, có ngữ cảnh sử dụng"
                                keywords={clearlyMatched}
                                tone="success"
                            />

                            <KeywordGroup
                                title="Đã xuất hiện nhưng chưa rõ minh chứng"
                                keywords={unclear}
                                tone="warning"
                            />
                        </>
                    ) : (
                        <>
                            <KeywordGroup
                                title="Từ khóa đã xuất hiện"
                                keywords={matched}
                                tone="neutral"
                            />

                            <div className="cvdiag-notice">
                                Báo cáo này chưa có dữ liệu phân loại
                                từ khóa chưa rõ minh chứng.
                            </div>
                        </>
                    )}

                    <KeywordGroup
                        title="Từ khóa còn thiếu"
                        keywords={missing}
                        tone="danger"
                    />

                    <div className="cvdiag-notice">
                        Keyword Coverage phản ánh tỷ lệ từ khóa
                        xuất hiện trong CV, không phải Match Score
                        hoặc xác nhận năng lực thực tế của sinh viên.
                        Chỉ bổ sung kỹ năng nếu bạn thực sự có
                        kiến thức hoặc kinh nghiệm tương ứng.
                    </div>
                </>
            )}
        </section>
    )
}

function LayoutAnalysis({ data }) {
    return (
        <section className="cvdiag-section">
            <h3>02. Readability &amp; Layout Analysis</h3>

            <p className="cvdiag-muted">
                Đánh giá mức độ đầy đủ của năm mục chuẩn
                trong dữ liệu CV đã cấu trúc hóa.
            </p>

            <div className="cvdiag-layout-summary">
                <strong>
                    {data.presentSections ?? '--'}/
                    {data.totalSections ?? '--'} mục
                </strong>

                <span>{formatPercent(data.scorePercent)}</span>
            </div>

            <div className="cvdiag-layout-list">
                {asArray(data.sections).map((section, index) => {
                    const name = asText(
                        section?.sectionName,
                        'Không xác định'
                    )

                    const present = section?.present

                    return (
                        <div
                            className="cvdiag-layout-item"
                            key={`${name}-${index}`}
                        >
                            <div>
                                <strong>{name}</strong>

                                {SECTION_LABELS[name] && (
                                    <span className="cvdiag-muted">
                                        {' – '}
                                        {SECTION_LABELS[name]}
                                    </span>
                                )}
                            </div>

                            <StatusLabel
                                tone={
                                    present === true
                                        ? 'success'
                                        : present === false
                                            ? 'danger'
                                            : 'neutral'
                                }
                            >
                                {present === true
                                    ? 'Có nội dung'
                                    : present === false
                                        ? 'Còn thiếu'
                                        : 'Không xác định'}
                            </StatusLabel>
                        </div>
                    )
                })}
            </div>

            {asArray(data.missingSections).length > 0 && (
                <div className="cvdiag-notice cvdiag-warning">
                    Các mục cần xem xét bổ sung:{' '}
                    {data.missingSections.join(', ')}.
                </div>
            )}

            <p className="cvdiag-muted">
                Điểm này đánh giá sự hiện diện của các mục chuẩn,
                không đánh giá chuyên sâu font chữ, màu sắc
                hoặc thiết kế đồ họa của file CV.
            </p>
        </section>
    )
}

function STARAnalysis({ data }) {
    const entries = asArray(data.entries)

    const insufficientData =
        data.status === 'INSUFFICIENT_DATA'

    return (
        <section className="cvdiag-section">
            <h3>03. Phân tích nội dung theo STAR</h3>

            <StatusLabel
                tone={insufficientData ? 'warning' : 'success'}
            >
                {insufficientData
                    ? 'Chưa đủ dữ liệu STAR'
                    : 'Đã hoàn thành phân tích STAR'}
            </StatusLabel>

            <p className="cvdiag-muted">
                {asText(data.message)}
            </p>

            <div className="cvdiag-keyword-summary">
                <div>
                    <span>Mô tả đã phân tích</span>
                    <strong>{data.totalEntriesAnalyzed ?? '--'}</strong>
                </div>

                <div>
                    <span>Mô tả được xác định là dự án</span>
                    <strong>{data.projectRelatedEntries ?? '--'}</strong>
                </div>

                <div>
                    <span>Mô tả không thuộc phạm vi phân tích STAR</span>
                    <strong>{data.nonProjectEntries ?? '--'}</strong>
                </div>
            </div>

            {insufficientData && (
                <div className="cvdiag-notice cvdiag-warning">
                    Chưa có đủ nội dung phù hợp để đánh giá STAR.
                    Kết quả Keyword và Layout vẫn có giá trị
                    sử dụng độc lập.
                </div>
            )}

            {entries.map((entry, index) => {
                const analysis = entry?.analysis
                const isProject =
                    analysis?.isProjectDescription === true

                return (
                    <article
                        className="cvdiag-star-entry"
                        key={`${entry?.section}-${entry?.index}-${index}`}
                    >
                        <span className="cvdiag-muted">
                            {asText(entry?.section, 'Mô tả CV')}
                        </span>

                        <h4>
                            {asText(
                                entry?.entryName,
                                `Mô tả ${index + 1}`
                            )}
                        </h4>

                        {asText(analysis?.scopeComment) && (
                            <p>{analysis.scopeComment}</p>
                        )}

                        {isProject ? (
                            <>
                                <div className="cvdiag-star-grid">
                                    {STAR_COMPONENTS.map((component) => {
                                        const result =
                                            analysis?.[component.key]

                                        const status = STAR_STATUS[
                                            asText(result?.status)
                                                .toLowerCase()
                                        ] || {
                                            label: 'Không xác định',
                                            tone: 'neutral',
                                        }

                                        return (
                                            <div
                                                className="cvdiag-star-card"
                                                key={component.key}
                                            >
                                                <h5>{component.label}</h5>

                                                <span className="cvdiag-muted">
                                                    {component.description}
                                                </span>

                                                <div>
                                                    <StatusLabel
                                                        tone={status.tone}
                                                    >
                                                        {status.label}
                                                    </StatusLabel>
                                                </div>

                                                <p>
                                                    {asText(
                                                        result?.comment,
                                                        'Chưa có nhận xét.'
                                                    )}
                                                </p>
                                            </div>
                                        )
                                    })}
                                </div>

                                {asText(analysis?.suggestion) && (
                                    <div className="cvdiag-suggestion">
                                        <strong>
                                            Gợi ý cải thiện theo STAR
                                        </strong>

                                        <p>{analysis.suggestion}</p>
                                    </div>
                                )}
                            </>
                        ) : (
                            <div className="cvdiag-notice">
                                {analysis?.isProjectDescription === false
                                    ? 'Nội dung này không được xác định là mô tả dự án phù hợp để đánh giá STAR.'
                                    : 'Chưa xác định được phạm vi đánh giá STAR.'}
                            </div>
                        )}
                    </article>
                )
            })}
        </section>
    )
}

function Recommendations({ data }) {
    return (
        <section className="cvdiag-section">
            <h3>04. Đề xuất cải thiện CV</h3>

            <p className="cvdiag-muted">
                {data.length} đề xuất từ báo cáo chẩn đoán.
            </p>

            {data.length === 0 ? (
                <div className="cvdiag-notice">
                    Không có đề xuất bổ sung trong lần chẩn đoán này.
                </div>
            ) : (
                <ol className="cvdiag-recommendations">
                    {data.map((item, index) => (
                        <li key={index}>
                            <StatusLabel>
                                {RECOMMENDATION_LABELS[item?.category] ||
                                    asText(item?.category, 'Đề xuất')}
                            </StatusLabel>

                            {asText(item?.item) && (
                                <h4>{item.item}</h4>
                            )}

                            <p>
                                {asText(
                                    item?.message,
                                    'Chưa có nội dung đề xuất.'
                                )}
                            </p>
                        </li>
                    ))}
                </ol>
            )}

            <div className="cvdiag-notice">
                Sinh viên tự xem xét và chỉnh sửa CV dựa trên
                những đề xuất phù hợp. Hệ thống không tự tạo
                kinh nghiệm, thành tích hoặc viết lại toàn bộ CV.
            </div>
        </section>
    )
}

function AuditReport({ report }) {
    const {
        keywordAnalysis,
        layoutAnalysis,
        starAnalysis,
        recommendations,
    } = report
    const foundKeywordCount = getFoundKeywordCount(keywordAnalysis)

    const coverage = keywordAnalysis.hasJdKeywords === false
        ? null
        : keywordAnalysis.coveragePercent

    return (
        <>
            <div className="cvdiag-score-grid">
                <ScoreCard
                    title="Keyword Coverage"
                    value={coverage}
                    description={
                        `${foundKeywordCount}/` +
                        `${keywordAnalysis.totalKeywords ?? '--'} từ khóa JD`
                    }
                />

                <ScoreCard
                    title="Readability & Layout"
                    value={layoutAnalysis.scorePercent}
                    description={
                        `${layoutAnalysis.presentSections ?? '--'}/` +
                        `${layoutAnalysis.totalSections ?? '--'} mục chuẩn`
                    }
                />
            </div>

            <KeywordAnalysis data={keywordAnalysis} />
            <LayoutAnalysis data={layoutAnalysis} />
            <STARAnalysis data={starAnalysis} />
            <Recommendations data={recommendations} />
        </>
    )
}

function CVDiagnosisResultModal({
    diagnosis,
    jdTitle,
    cvTitle,
    onClose,
}) {
    const dialogRef = useRef(null)
    const titleId = useId()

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

    const completed = diagnosis?.status === 'COMPLETED'
    const failed = diagnosis?.status === 'FAILED'

    const pending = ['PENDING', 'PROCESSING'].includes(
        diagnosis?.status
    )

    const validReport =
        completed && isValidReport(diagnosis?.auditReport)

    return (
        <dialog
            ref={dialogRef}
            className="cvdiag-result-dialog"
            aria-labelledby={titleId}
            onCancel={(event) => {
                event.preventDefault()
                onClose()
            }}
        >
            <header className="cvdiag-result-header">
                <div>
                    <span className="cvdiag-eyebrow">
                        CV DIAGNOSIS
                    </span>

                    <h2 id={titleId}>
                        Báo cáo chẩn đoán CV
                    </h2>

                    <p>
                        Kết quả phân tích và gợi ý hoàn thiện hồ sơ
                    </p>
                </div>

                <button
                    type="button"
                    className="cvdiag-close-button"
                    onClick={onClose}
                    aria-label="Đóng báo cáo"
                >
                    ×
                </button>
            </header>

            <div className="cvdiag-result-body">
                {diagnosis && (

                    <div className="cvdiag-report-meta cvdiag-ux-report-meta">
                        <div className="cvdiag-ux-report-pair">
                            <div>
                                <span>Hồ sơ CV</span>

                                <strong>
                                    {asText(
                                        cvTitle,
                                        'Hồ sơ CV'
                                    )}
                                </strong>
                            </div>

                            <div>
                                <span>JD mục tiêu</span>

                                <strong>
                                    {asText(
                                        jdTitle,
                                        'Mô tả công việc'
                                    )}
                                </strong>
                            </div>
                        </div>

                        <details className="cvdiag-ux-report-ids">
                            <summary>
                                Thông tin định danh
                            </summary>

                            <p>
                                Mã chẩn đoán:{' '}
                                {diagnosis.diagnosisId || '--'}
                            </p>

                            <p>
                                Mã CV: {diagnosis.cvId || '--'}
                            </p>

                            <p>
                                Mã JD: {diagnosis.jdId || '--'}
                            </p>
                        </details>

                        <span>
                            Ngày tạo: {formatDateTime(diagnosis.createdAt)}
                        </span>

                        <span>
                            Hoàn thành: {formatDateTime(diagnosis.completedAt)}
                        </span>

                        <div>
                            <StatusLabel
                                tone={
                                    validReport
                                        ? 'success'
                                        : failed || completed
                                            ? 'danger'
                                            : 'warning'
                                }
                            >
                                {validReport
                                    ? 'Hoàn thành'
                                    : failed
                                        ? 'Thất bại'
                                        : pending
                                            ? 'Đang xử lý'
                                            : completed
                                                ? 'Báo cáo không hợp lệ'
                                                : 'Không xác định'}
                            </StatusLabel>
                        </div>
                    </div>
                )}

                {validReport ? (
                    <AuditReport report={diagnosis.auditReport} />
                ) : failed ? (
                    <div
                        className="cvdiag-notice cvdiag-danger"
                        role="alert"
                    >
                        {asText(
                            diagnosis.errorMessage,
                            'Quá trình chẩn đoán CV thất bại.'
                        )}
                    </div>
                ) : pending ? (
                    <div className="cvdiag-notice" role="status">
                        Yêu cầu chẩn đoán chưa hoàn thành.
                        Vui lòng xem lại kết quả sau khi hệ thống
                        xử lý xong.
                    </div>
                ) : (
                    <div
                        className="cvdiag-notice cvdiag-danger"
                        role="alert"
                    >
                        Không có dữ liệu báo cáo hợp lệ để hiển thị.
                    </div>
                )}
            </div>

            <footer className="cvdiag-result-footer">
                <span>
                    Báo cáo hỗ trợ sinh viên tự hoàn thiện CV.
                </span>

                <button
                    type="button"
                    className="cvdiag-primary-button"
                    onClick={onClose}
                >
                    Đóng báo cáo
                </button>
            </footer>
        </dialog>
    )
}

export default CVDiagnosisResultModal
