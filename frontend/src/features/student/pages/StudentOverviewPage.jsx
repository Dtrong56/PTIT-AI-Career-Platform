
import '../../../styles/dashboard.css'

function RadarChart({ data = [] }) {
    if (!data.length) {
        return (
            <div className="student-chart-empty">
                Chưa có dữ liệu phân tích theo vị trí công việc.
            </div>
        )
    }

    // Nếu có ít hơn 3 vị trí, dùng thanh tiến trình
    if (data.length < 3) {
        return (
            <div className="student-match-list">
                {data.map((item, index) => {
                    const score = Number(item.averageMatchScore) || 0
                    const safeScore = Math.min(100, Math.max(0, score))

                    return (
                        <div
                            className="student-match-item"
                            key={`${item.position}-${index}`}
                        >
                            <div className="student-match-info">
                                <strong>{item.position}</strong>
                                <strong>{score.toFixed(2)}%</strong>
                            </div>

                            <div className="student-match-track">
                                <div
                                    className="student-match-progress"
                                    style={{ width: `${safeScore}%` }}
                                />
                            </div>

                            <span>
                                {item.analysisCount} lượt phân tích
                            </span>
                        </div>
                    )
                })}
            </div>
        )
    }

    // Phần code Radar Chart cũ giữ nguyên bên dưới

    const centerX = 250
    const centerY = 175
    const radius = 115
    const labelRadius = 148

    const angleStep = (2 * Math.PI) / data.length
    const startAngle = -Math.PI / 2

    const getPoint = (value, index, maxRadius = radius) => {
        const angle = startAngle + index * angleStep
        const distance = (value / 100) * maxRadius

        return {
            x: centerX + distance * Math.cos(angle),
            y: centerY + distance * Math.sin(angle),
        }
    }

    const getPolygonPoints = (scale) =>
        data.map((_, index) => {
            const point = getPoint(scale, index)
            return `${point.x},${point.y}`
        }).join(' ')

    const scorePoints = data.map((item, index) =>
        getPoint(item.averageMatchScore ?? 0, index)
    )

    const scorePolygon = scorePoints
        .map((point) => `${point.x},${point.y}`)
        .join(' ')

    return (
        <div className="student-radar-wrapper">
            <svg
                viewBox="0 0 500 350"
                className="student-radar-chart"
                role="img"
                aria-label="Biểu đồ radar Match Score trung bình theo vị trí công việc"
            >
                {/* Các vòng radar */}
                {[20, 40, 60, 80, 100].map((scale) => (
                    <polygon
                        key={scale}
                        points={getPolygonPoints(scale)}
                        className="radar-grid"
                    />
                ))}

                {/* Các đường trục */}
                {data.map((item, index) => {
                    const point = getPoint(100, index)

                    return (
                        <line
                            key={`${item.position}-${index}`}
                            x1={centerX}
                            y1={centerY}
                            x2={point.x}
                            y2={point.y}
                            className="radar-axis"
                        />
                    )
                })}

                {/* Vùng dữ liệu */}
                <polygon
                    points={scorePolygon}
                    className="radar-area"
                />

                {/* Các điểm dữ liệu */}
                {scorePoints.map((point, index) => (
                    <circle
                        key={`${data[index].position}-${index}`}
                        cx={point.x}
                        cy={point.y}
                        r="4"
                        className="radar-point"
                    />
                ))}

                {/* Nhãn vị trí */}
                {data.map((item, index) => {
                    const point = getPoint(100, index, labelRadius)

                    return (
                        <text
                            key={`${item.position}-${index}`}
                            x={point.x}
                            y={point.y}
                            className="radar-label"
                            textAnchor="middle"
                            dominantBaseline="middle"
                        >
                            {item.position}
                        </text>
                    )
                })}
            </svg>
        </div>
    )
}

function StudentOverviewPage({ dashboardData }) {
    const totalCVs = dashboardData?.totalCV ?? 0
    const totalJDs = dashboardData?.totalJD ?? 0
    const totalAnalyses = dashboardData?.totalAnalysis ?? 0

    const positionMatches = (dashboardData?.positionMatches ?? []).map(
        (item) => ({
            position: item.jdPosition,
            analysisCount: item.analysisCount,
            averageMatchScore: item.averageMatchScore,
        })
    )

    const statCards = [
        {
            id: 'cv',
            title: 'Số CV đã tải lên',
            value: totalCVs,
            icon: '📄',
            color: 'blue',
        },
        {
            id: 'jd',
            title: 'Số JD đã tải lên',
            value: totalJDs,
            icon: '💼',
            color: 'purple',
        },
        {
            id: 'analysis',
            title: 'Lượt phân tích CV-JD',
            value: totalAnalyses,
            icon: '📊',
            color: 'orange',
        },
    ]

    return (
        <section className="dashboard-overview">
            {/* Các thẻ thống kê */}
            <section className="dashboard-stat-section">
                <h2>Tổng quan hoạt động</h2>

                <div className="student-stat-grid">
                    {statCards.map((card) => (
                        <article
                            key={card.id}
                            className="dashboard-card student-stat-card"
                        >
                            <div className="student-stat-top">
                                <div>
                                    <h3>{card.title}</h3>
                                    <p className="student-stat-value">
                                        {card.value}
                                    </p>
                                </div>

                                <div
                                    className={`student-stat-icon ${card.color}`}
                                >
                                    {card.icon}
                                </div>
                            </div>
                        </article>
                    ))}
                </div>
            </section>

            {/* Biểu đồ Match Score */}
            <section className="dashboard-stat-section">
                <div className="student-chart-card dashboard-card">
                    <div className="student-chart-heading">
                        <div>
                            <h2>Match Score trung bình theo vị trí</h2>
                            <p>
                                Thống kê điểm phù hợp CV-JD trung bình
                                theo từng nhóm vị trí công việc.
                            </p>
                        </div>

                        <span className="student-chart-unit">
                            Đơn vị: %
                        </span>
                    </div>

                    <RadarChart data={positionMatches} />

                    {positionMatches.length > 0 && (
                        <div className="student-chart-legend">
                            <span className="student-legend-dot" />
                            Match Score trung bình
                        </div>
                    )}
                </div>
            </section>
        </section>
    )
}

export default StudentOverviewPage
