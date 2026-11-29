
function CVJDAnalysisResultModal({ cv, jd, analysis, onClose }) {
    const matchScore = analysis?.matchScore ?? 0
    const semanticScore = analysis?.semanticScore ?? 0
    const skillScore = analysis?.skillScore ?? 0

    const skillGaps = analysis?.skillGaps ?? []

    // Điều chỉnh các giá trị này theo enum MatchStatus thực tế của backend.
    const matchedSkills = skillGaps.filter(
            (skill) => skill.matchStatus === 'MATCHED'
        )

        const improvementSkills = skillGaps.filter(
            (skill) =>
                skill.matchStatus === 'PARTIAL' ||
                skill.matchStatus === 'MISSING'
        )

        const unclearSkills = skillGaps.filter(
            (skill) => skill.matchStatus === 'UNCLEAR'
        )

    const scoreLevel =
        matchScore >= 80
            ? 'Cao'
            : matchScore >= 60
                ? 'Khá'
                : 'Thấp'

    const formatScore = (score) => {
        if (score === null || score === undefined) return '--'
        return `${Number(score).toFixed(1)}%`
    }

    const getStatusLabel = (status) => {
        const labels = {
            MATCHED: 'Đã đáp ứng',
            PARTIAL: 'Đáp ứng một phần',
            MISSING: 'Chưa đáp ứng',
            UNCLEAR: 'Chưa đủ thông tin',
        }

        return labels[status] || 'Chưa xác định'
    }

    const getSkillTypeLabel = (type) => {
        const labels = {
            REQUIRED: 'Bắt buộc',
            PREFERRED: 'Ưu tiên',
        }

        return labels[type] || 'Chưa phân loại'
    }

    return (
        <div
            className="cvjd-result-overlay"
            onMouseDown={(event) => {
                if (event.target === event.currentTarget) {
                    onClose()
                }
            }}
        >
            <div
                className="cvjd-result-modal"
                role="dialog"
                aria-modal="true"
                aria-labelledby="cvjd-result-title"
            >
                {/* Header */}
                <div className="cvjd-result-header">
                    <div>
                        <span className="cvjd-result-eyebrow">
                            CV - JD ANALYSIS
                        </span>

                        <h2 id="cvjd-result-title">
                            Kết quả phân tích CV-JD
                        </h2>

                        <p>
                            Báo cáo mức độ phù hợp giữa hồ sơ ứng viên
                            và vị trí tuyển dụng.
                        </p>
                    </div>

                    <button
                        type="button"
                        className="cvjd-result-close"
                        onClick={onClose}
                        aria-label="Đóng kết quả"
                    >
                        ×
                    </button>
                </div>

                {/* Selected information */}
                <div className="cvjd-result-context">
                    <div>
                        <span>CV được phân tích</span>
                        <strong title={cv?.cvId}>
                            CV - {cv?.cvId?.slice(0, 8) || 'Đã chọn'}
                        </strong>
                    </div>

                    <div>
                        <span>Vị trí tuyển dụng</span>
                        <strong title={jd?.jdPosition || jd?.title}>
                            {jd?.jdPosition || jd?.title || 'JD đã chọn'}
                        </strong>
                    </div>
                </div>

                <div className="cvjd-result-body">
                    {/* Overall score */}
                    <section className="cvjd-result-score-section">
                        <div className="cvjd-score-circle">
                            <div>
                                <strong>
                                    {formatScore(matchScore)}
                                </strong>
                                <span>Match Score</span>
                            </div>
                        </div>

                        <div className="cvjd-score-description">
                            <span className="cvjd-score-label">
                                Mức độ phù hợp: {scoreLevel}
                            </span>

                            <h3>
                                Kết quả đánh giá mức độ tương thích
                            </h3>

                            <p>
                                Điểm số được tính toán từ kết quả
                                phân tích ngữ nghĩa và mức độ đáp ứng
                                kỹ năng giữa CV và JD.
                            </p>
                        </div>
                    </section>

                    {/* Component scores */}
                    <section className="cvjd-result-section">
                        <div className="cvjd-result-section-heading">
                            <div>
                                <h3>Điểm thành phần</h3>
                                <p>
                                    Các chỉ số được trả về từ hệ thống
                                    phân tích.
                                </p>
                            </div>
                        </div>

                        <div className="cvjd-skill-grid">
                            <div className="cvjd-skill-card matched">
                                <div className="cvjd-skill-card-heading">
                                    <h4>Semantic Score</h4>
                                </div>

                                <div className="cvjd-skill-item">
                                    <strong>
                                        {formatScore(semanticScore)}
                                    </strong>
                                    <p>
                                        Mức độ tương đồng về ngữ nghĩa
                                        giữa CV và JD.
                                    </p>
                                </div>
                            </div>

                            <div className="cvjd-skill-card missing">
                                <div className="cvjd-skill-card-heading">
                                    <h4>Skill Score</h4>
                                </div>

                                <div className="cvjd-skill-item">
                                    <strong>
                                        {formatScore(skillScore)}
                                    </strong>
                                    <p>
                                        Mức độ đáp ứng các kỹ năng
                                        được yêu cầu.
                                    </p>
                                </div>
                            </div>
                        </div>
                    </section>

                    {/* Skill analysis */}
                    <section className="cvjd-result-section">
                        <div className="cvjd-result-section-heading">
                            <div>
                                <h3>Phân tích kỹ năng</h3>
                                <p>
                                    Kết quả đối chiếu từng kỹ năng
                                    giữa CV và JD.
                                </p>
                            </div>
                        </div>

                        {skillGaps.length === 0 ? (
                            <p>
                                Không có dữ liệu phân tích kỹ năng.
                            </p>
                        ) : (
                            <div className="cvjd-skill-grid">
                                {/* Matched skills */}
                                <div className="cvjd-skill-card matched">
                                    <div className="cvjd-skill-card-heading">
                                        <h4>Kỹ năng phù hợp</h4>
                                        <span>
                                            {matchedSkills.length}
                                        </span>
                                    </div>

                                    {matchedSkills.length === 0 ? (
                                        <p>
                                            Chưa có kỹ năng được xác định
                                            là phù hợp.
                                        </p>
                                    ) : (
                                        matchedSkills.map((skill) => (
                                            <div
                                                className="cvjd-skill-item"
                                                key={skill.skillGapId}
                                            >
                                                <div>
                                                    <strong>
                                                        {skill.skillName}
                                                    </strong>
                                                    <span>{getSkillTypeLabel(skill.type)}</span>

                                                    <span>
                                                        {getStatusLabel(
                                                            skill.matchStatus
                                                        )}
                                                    </span>
                                                </div>

                                                {skill.score !== null &&
                                                    skill.score !== undefined && (
                                                        <p>
                                                            Điểm: {formatScore(skill.score)}
                                                        </p>
                                                    )}

                                                {skill.evidence && (
                                                    <p>
                                                        Minh chứng: {skill.evidence}
                                                    </p>
                                                )}
                                            </div>
                                        ))
                                    )}
                                </div>

                                {/* Skills needing improvement */}
                                <div className="cvjd-skill-card missing">
                                    <div className="cvjd-skill-card-heading">
                                        <h4>Kỹ năng cần cải thiện</h4>
                                        <span>
                                            {missingSkills.length}
                                        </span>
                                    </div>

                                    {missingSkills.length === 0 ? (
                                        <p>
                                            Không có kỹ năng nào được
                                            đánh dấu chưa đáp ứng.
                                        </p>
                                    ) : (
                                        missingSkills.map((skill) => (
                                            <div
                                                className="cvjd-skill-item"
                                                key={skill.skillGapId}
                                            >
                                                <div>
                                                    <strong>{skill.skillName}</strong>
                                                    <span>
                                                        {getStatusLabel(skill.matchStatus)}
                                                        {' · '}
                                                        {getSkillTypeLabel(skill.type)}
                                                    </span>
                                                </div>

                                                {skill.score !== null &&
                                                    skill.score !== undefined && (
                                                        <p>
                                                            Điểm: {formatScore(skill.score)}
                                                        </p>
                                                    )}

                                                {skill.evidence && (
                                                    <p>
                                                        Minh chứng: {skill.evidence}
                                                    </p>
                                                )}
                                            </div>
                                        ))
                                    )}
                                </div>

                                {unclearSkills.length > 0 && (
                                    <div className="cvjd-skill-card">
                                        <div className="cvjd-skill-card-heading">
                                            <h4>Chưa đủ thông tin đánh giá</h4>
                                            <span>{unclearSkills.length}</span>
                                        </div>

                                        {unclearSkills.map((skill) => (
                                            <div
                                                className="cvjd-skill-item"
                                                key={skill.skillGapId}
                                            >
                                                <div>
                                                    <strong>{skill.skillName}</strong>
                                                    <span>
                                                        {getSkillTypeLabel(skill.type)}
                                                    </span>
                                                </div>

                                                <p>
                                                    {getStatusLabel(skill.matchStatus)}
                                                </p>

                                                {skill.evidence && (
                                                    <p>Minh chứng: {skill.evidence}</p>
                                                )}
                                            </div>
                                        ))}
                                    </div>
                                )}
                            </div>
                        )}
                    </section>

                    {/* Analysis metadata */}
                    <section className="cvjd-result-section">
                        <div className="cvjd-result-section-heading">
                            <div>
                                <h3>Thông tin phân tích</h3>
                            </div>
                        </div>

                        <div className="cvjd-skill-item">
                            <p>
                                Mã phân tích: {analysis.analysisId}
                            </p>
                            <p>
                                Trạng thái: {analysis.status}
                            </p>
                            {analysis.completedAt && (
                                <p>
                                    Hoàn thành: {analysis.completedAt}
                                </p>
                            )}
                        </div>
                    </section>

                    <div className="cvjd-result-disclaimer">
                        Kết quả được hiển thị dựa trên dữ liệu trả về
                        từ hệ thống phân tích CV-JD.
                    </div>
                </div>

                {/* Footer */}
                <div className="cvjd-result-footer">
                    <button
                        type="button"
                        className="cvjd-result-done"
                        onClick={onClose}
                    >
                        Đóng kết quả
                    </button>
                </div>
            </div>
        </div>
    )
}

export default CVJDAnalysisResultModal
