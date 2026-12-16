
function CVJDAnalysisResultModal({ cv, jd, analysis, onClose }) {
    const matchScore = analysis?.matchScore ?? 0
    const semanticScore = analysis?.semanticScore ?? 0
    const skillScore = analysis?.skillScore ?? 0

    const skillGaps = analysis?.skillGaps || []

    // Các skill độc lập và các nhóm OR được xử lý riêng.
    const independentSkills = []
    const orGroupsMap = new Map()

    skillGaps.forEach((skill) => {
        if (
            skill.requirementGroup &&
            skill.requirementOperator === 'OR'
        ) {
            const groupKey = skill.requirementGroup

            if (!orGroupsMap.has(groupKey)) {
                orGroupsMap.set(groupKey, [])
            }

            orGroupsMap.get(groupKey).push(skill)
        } else {
            // requirementGroup == null hoặc không phải OR:
            // tiếp tục đánh giá như skill độc lập.
            independentSkills.push(skill)
        }
    })

    // Chuyển các nhóm OR thành từng yêu cầu duy nhất.
    const orGroups = Array.from(orGroupsMap.entries()).map(
        ([groupName, skills]) => {
            const matchedSkill = skills.find(
                (skill) => skill.matchStatus === 'MATCHED'
            )

            return {
                kind: 'or-group',
                groupName,
                skills,
                matchedSkill,
                isMatched: Boolean(matchedSkill),
            }
        }
    )

    // Mỗi skill độc lập là một mục riêng.
    // Mỗi nhóm OR cũng chỉ là một mục duy nhất.
    const matchedSkills = [
        ...independentSkills
            .filter((skill) => skill.matchStatus === 'MATCHED')
            .map((skill) => ({ kind: 'skill', skill })),
        ...orGroups.filter((group) => group.isMatched),
    ]

    const improvementSkills = [
        ...independentSkills
            .filter((skill) =>
                ['PARTIAL', 'MISSING'].includes(skill.matchStatus)
            )
            .map((skill) => ({ kind: 'skill', skill })),
        ...orGroups.filter((group) => !group.isMatched),
    ]

    // UNCLEAR độc lập được tách riêng.
    // Nhóm OR không có MATCHED vẫn được tính là chưa đáp ứng,
    // kể cả khi một thành viên trong nhóm có trạng thái UNCLEAR.
    const unclearSkills = independentSkills.filter(
        (skill) => skill.matchStatus === 'UNCLEAR'
    )


    const scoreLevel =
        matchScore >= 80 ? 'Cao' :
        matchScore >= 60 ? 'Khá' : 'Thấp'

    // Match Score: Backend trả về thang 0-100
    const formatMatchScore = (score) => {
        if (score === null || score === undefined) return '--'
        return `${Number(score).toFixed(1)}%`
    }

    // Semantic Score, Skill Score, từng skill: Backend trả về thang 0-1
    const formatRatioScore = (score) => {
        if (score === null || score === undefined) return '--'
        return `${(Number(score) * 100).toFixed(1)}%`
    }
    
    const getStatusLabel = (status) => {
        const labels = {
            MATCHED: 'Đã đáp ứng',
            PARTIAL: 'Đáp ứng một phần',
            MISSING: 'Chưa đáp ứng',
            UNCLEAR: 'Cần bổ sung minh chứng',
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
                                    {formatMatchScore(matchScore)}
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
                                        {formatRatioScore(semanticScore)}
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
                                        {formatRatioScore(skillScore)}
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
                                        ) : (matchedSkills.map((item) => {
                                            // Trường hợp nhóm OR đã được đáp ứng.                                            
                                            
                                            // Nhóm OR không có bất kỳ skill MATCHED nào.
                                            if (item.kind === 'or-group') {
                                                const { groupName, skills } = item

                                                return (
                                                    <div
                                                        className="cvjd-or-group is-missing"
                                                        key={`or-${groupName}`}
                                                    >
                                                        {/* Header nhóm */}
                                                        <div className="cvjd-or-group-header">
                                                            <div className="cvjd-or-group-title">
                                                                <strong>Nhóm yêu cầu</strong>
                                                                <span>{groupName}</span>
                                                            </div>

                                                            <span className="cvjd-or-status">
                                                                <span className="cvjd-or-status-dot"></span>
                                                                Chưa đáp ứng
                                                            </span>
                                                        </div>

                                                        {/* Mô tả */}
                                                        <div className="cvjd-or-group-content">
                                                            <p className="cvjd-or-description">
                                                                JD yêu cầu đáp ứng ít nhất một trong các kỹ năng sau:
                                                            </p>

                                                            {/* Danh sách lựa chọn */}
                                                            <div className="cvjd-or-skills">
                                                                {skills.map((skill) => (
                                                                    <div
                                                                        key={skill.skillGapId}
                                                                        className="cvjd-or-skill"
                                                                    >
                                                                        <strong>{skill.skillName}</strong>

                                                                        <span className="cvjd-or-skill-status">
                                                                            {getStatusLabel(skill.matchStatus)}
                                                                        </span>
                                                                    </div>
                                                                ))}
                                                            </div>
                                                        </div>

                                                        {/* Loại yêu cầu */}
                                                        <div className="cvjd-or-group-meta">
                                                            <span>
                                                                {getSkillTypeLabel(skills[0]?.type)}
                                                            </span>
                                                            <span>{skills.length} lựa chọn</span>
                                                            <span>Điều kiện OR</span>
                                                        </div>

                                                        {/* Minh chứng nếu có */}
                                                        {skills.some((skill) => skill.evidence) && (
                                                            <div className="cvjd-or-evidence">
                                                                <span>Thông tin minh chứng:</span>

                                                                {skills
                                                                    .filter((skill) => skill.evidence)
                                                                    .map((skill) => (
                                                                        <p key={skill.skillGapId}>
                                                                            <strong>{skill.skillName}:</strong>{' '}
                                                                            {skill.evidence}
                                                                        </p>
                                                                    ))}
                                                            </div>
                                                        )}
                                                    </div>
                                                )
                                            }

                                            // Trường hợp skill độc lập.
                                            const skill = item.skill

                                            return (
                                                <div
                                                    className="cvjd-skill-item"
                                                    key={skill.skillGapId}
                                                >
                                                    <div>
                                                        <strong>{skill.skillName}</strong>
                                                        <span>{getSkillTypeLabel(skill.type)}</span>
                                                        <span>{getStatusLabel(skill.matchStatus)}</span>
                                                    </div>

                                                    {skill.score !== null && skill.score !== undefined && (
                                                        <p>Điểm: {formatRatioScore(skill.score)}</p>
                                                    )}

                                                    {skill.evidence && (
                                                        <p>Minh chứng: {skill.evidence}</p>
                                                    )}
                                                </div>
                                            )
                                        })
                                    )}
                                </div>

                                {/* Skills needing improvement */}
                                <div className="cvjd-skill-card missing">
                                    <div className="cvjd-skill-card-heading">
                                        <h4>Kỹ năng cần cải thiện</h4>
                                        <span>{improvementSkills.length}</span>
                                    </div>

                                    {improvementSkills.length === 0 ? (
                                        <p>
                                            Không có kỹ năng nào được đánh dấu cần cải thiện.
                                        </p>
                                    ) : (
                                        improvementSkills.map((item) => {
                                            // Nhóm OR không có bất kỳ skill MATCHED nào.
                                            if (item.kind === 'or-group') {
                                                const { groupName, skills } = item

                                                return (
                                                    <div
                                                        className="cvjd-skill-item"
                                                        key={`or-${groupName}`}
                                                    >
                                                        <div>
                                                            <strong>Nhóm yêu cầu: {groupName}</strong>

                                                            <span>Chưa đáp ứng</span>

                                                            <p>
                                                                JD yêu cầu đáp ứng ít nhất một trong
                                                                các kỹ năng sau:
                                                            </p>

                                                            {skills.map((skill) => (
                                                                <div key={skill.skillGapId}>
                                                                    <strong>{skill.skillName}</strong>

                                                                    <span>
                                                                        {' · '}
                                                                        {getStatusLabel(skill.matchStatus)}
                                                                    </span>

                                                                    {skill.evidence && (
                                                                        <p>Minh chứng: {skill.evidence}</p>
                                                                    )}
                                                                </div>
                                                            ))}
                                                        </div>
                                                    </div>
                                                )
                                            }

                                            // Skill độc lập PARTIAL hoặc MISSING.
                                            const skill = item.skill

                                            return (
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

                                                    {skill.score !== null && skill.score !== undefined && (
                                                        <p>Điểm: {formatRatioScore(skill.score)}</p>
                                                    )}

                                                    {skill.evidence && (
                                                        <p>Minh chứng: {skill.evidence}</p>
                                                    )}
                                                </div>
                                            )
                                        })
                                    )}
                                </div>

                                {unclearSkills.length > 0 && (
                                    <div className="cvjd-skill-card">
                                        <div className="cvjd-skill-card-heading">
                                            <h4>Cần bổ sung minh chứng</h4>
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
                                Mã phân tích: {analysis?.analysisId || '--'}
                            </p>
                            <p>
                                Trạng thái: {analysis?.status || '--'}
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
