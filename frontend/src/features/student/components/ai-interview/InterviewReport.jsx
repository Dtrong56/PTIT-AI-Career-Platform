
import {
    QUESTION_TYPE_LABELS,
    formatDateTime,
    formatScore,
    getAnswerBadgeClass,
    getAnswerStatusLabel,
} from './interviewLabels'

function getScoreLevel(score) {
    if (score >= 8) return 'Tốt'
    if (score >= 6.5) return 'Khá'
    if (score >= 5) return 'Trung bình'
    return 'Cần cải thiện'
}

function ResultList({ items, variant, emptyText }) {
    if (!items || items.length === 0) {
        return <p className="interview-hint">{emptyText}</p>
    }

    return (
        <ul className={`cvjd-result-list ${variant}`}>
            {items.map((item, index) => (
                <li key={`${variant}-${index}`}>
                    <span>{variant === 'strengths' ? '✓' : index + 1}</span>
                    {item}
                </li>
            ))}
        </ul>
    )
}

function InterviewReport({ report, onBack }) {
    const score = report?.interviewScore ?? 0
    const percent = Math.max(0, Math.min(100, (score / 10) * 100))

    const criteria = [
        {
            label: 'Technical Accuracy',
            description: 'Độ chính xác kiến thức chuyên môn',
            value: report?.avgTechnicalScore,
            max: 4,
        },
        {
            label: 'STAR Structure',
            description: 'Cấu trúc câu trả lời (STAR hoặc trình tự logic)',
            value: report?.avgStructureScore,
            max: 3,
        },
        {
            label: 'Clarity & Keywords',
            description: 'Mạch lạc và dùng từ khoá phù hợp',
            value: report?.avgClarityScore,
            max: 3,
        },
    ]

    return (
        <>
            {/* Điểm tổng (BC 3.4.6) */}
            <section className="cvjd-result-score-section interview-panel">
                <div
                    className="cvjd-score-circle"
                    style={{
                        background: `conic-gradient(#b91c1c 0% ${percent}%, #e2e8f0 ${percent}% 100%)`,
                    }}
                >
                    <div>
                        <strong className="interview-score-value">
                            {Number(score).toFixed(1)}
                        </strong>
                        <span>Interview Score / 10</span>
                    </div>
                </div>

                <div className="cvjd-score-description">
                    <span className="cvjd-score-label interview-score-label">
                        Mức đánh giá: {getScoreLevel(score)}
                    </span>

                    <h3>
                        Báo cáo phỏng vấn {report?.jdPosition ? `vị trí ${report.jdPosition}` : ''}
                    </h3>

                    <p>
                        Điểm tổng là trung bình điểm các câu trên thang 10.
                        Câu bỏ qua hoặc không chấm được tính 0 điểm.
                        Hoàn thành lúc {formatDateTime(report?.createdAt)}.
                    </p>
                </div>
            </section>

            {/* Điểm trung bình theo tiêu chí (BC 3.4.4) */}
            <section className="cvjd-result-section">
                <div className="cvjd-result-section-heading">
                    <div>
                        <h3>Điểm trung bình theo tiêu chí</h3>
                        <p>Rubric chấm điểm theo 3 tiêu chí, tổng tối đa 10 điểm mỗi câu.</p>
                    </div>
                </div>

                <div className="interview-criteria-grid">
                    {criteria.map((item) => (
                        <div className="cvjd-skill-card" key={item.label}>
                            <div className="cvjd-skill-card-heading">
                                <h4>{item.label}</h4>
                            </div>
                            <div className="cvjd-skill-item">
                                <strong>{formatScore(item.value, item.max)}</strong>
                                <p>{item.description}</p>
                            </div>
                        </div>
                    ))}
                </div>
            </section>

            {/* Điểm mạnh / cần cải thiện */}
            <section className="cvjd-result-section">
                <div className="cvjd-skill-grid">
                    <div className="cvjd-skill-card matched">
                        <div className="cvjd-skill-card-heading">
                            <h4>Điểm mạnh</h4>
                            <span>{report?.strengths?.length || 0}</span>
                        </div>
                        <ResultList
                            items={report?.strengths}
                            variant="strengths"
                            emptyText="Chưa có nhận xét."
                        />
                    </div>

                    <div className="cvjd-skill-card missing">
                        <div className="cvjd-skill-card-heading">
                            <h4>Điểm cần cải thiện</h4>
                            <span>{report?.weaknesses?.length || 0}</span>
                        </div>
                        <ResultList
                            items={report?.weaknesses}
                            variant="improvements"
                            emptyText="Chưa có nhận xét."
                        />
                    </div>
                </div>
            </section>

            {/* Đề xuất cải thiện */}
            <section className="cvjd-result-section">
                <div className="cvjd-result-section-heading">
                    <div>
                        <h3>Đề xuất cải thiện</h3>
                    </div>
                </div>

                <div className="interview-panel">
                    <ResultList
                        items={report?.improvementSuggestions}
                        variant="improvements"
                        emptyText="Không có đề xuất tổng hợp. Xem nhận xét của từng câu bên dưới."
                    />
                </div>
            </section>

            {/* Kết quả từng câu */}
            <section className="cvjd-result-section">
                <div className="cvjd-result-section-heading">
                    <div>
                        <h3>Kết quả từng câu hỏi</h3>
                        <p>Nhấn vào từng câu để xem câu trả lời, nhận xét và câu trả lời tham khảo.</p>
                    </div>
                </div>

                <div className="interview-report-questions">
                    {(report?.questions || []).map((question, index) => {
                        const answer = question.answer

                        return (
                            <details className="interview-report-question" key={question.questionId}>
                                <summary>
                                    <span className="interview-question-number">{index + 1}</span>

                                    <div className="interview-report-question-title">
                                        <strong>{question.content}</strong>
                                        <span>
                                            {QUESTION_TYPE_LABELS[question.questionType] || question.questionType}
                                            {question.targetSkill ? ` · ${question.targetSkill}` : ''}
                                        </span>
                                    </div>

                                    <span className={`cvjd-status-badge ${getAnswerBadgeClass(answer?.status)}`}>
                                        {answer?.status === 'EVALUATED'
                                            ? formatScore(answer.totalScore)
                                            : getAnswerStatusLabel(answer)}
                                    </span>
                                </summary>

                                <div className="interview-report-question-body">
                                    <span className="interview-label">Câu trả lời của bạn</span>
                                    <p className="interview-answer-text">
                                        {answer?.answerText || 'Không có câu trả lời.'}
                                    </p>

                                    {answer?.status === 'EVALUATED' && (
                                        <div className="interview-score-chips">
                                            <span>Kỹ thuật {formatScore(answer.technicalScore, 4)}</span>
                                            <span>Cấu trúc {formatScore(answer.structureScore, 3)}</span>
                                            <span>Mạch lạc {formatScore(answer.clarityScore, 3)}</span>
                                        </div>
                                    )}

                                    {answer?.strengths?.length > 0 && (
                                        <>
                                            <span className="interview-label">Điểm mạnh</span>
                                            <ResultList items={answer.strengths} variant="strengths" />
                                        </>
                                    )}

                                    {answer?.weaknesses?.length > 0 && (
                                        <>
                                            <span className="interview-label">Cần cải thiện</span>
                                            <ResultList items={answer.weaknesses} variant="improvements" />
                                        </>
                                    )}

                                    {answer?.suggestedAnswer && (
                                        <>
                                            <span className="interview-label">Câu trả lời tham khảo</span>
                                            <p className="interview-suggested-answer">
                                                {answer.suggestedAnswer}
                                            </p>
                                        </>
                                    )}
                                </div>
                            </details>
                        )
                    })}
                </div>
            </section>

            <div className="cvjd-result-disclaimer">
                Điểm số và nhận xét phản ánh chất lượng câu trả lời trong phiên phỏng vấn
                giả lập, giúp bạn tự đánh giá và luyện tập; không thay thế đánh giá thực tế
                của nhà tuyển dụng. Hệ thống không đánh giá phát âm hay ngữ điệu.
            </div>

            <div className="cvjd-result-footer interview-report-footer">
                <button type="button" className="cvjd-result-done" onClick={onBack}>
                    Về danh sách phỏng vấn
                </button>
            </div>
        </>
    )
}

export default InterviewReport
