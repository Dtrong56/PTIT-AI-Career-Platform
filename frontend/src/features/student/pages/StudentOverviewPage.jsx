
import '../../../styles/dashboard.css'

// Mock data - sẽ thay bằng dữ liệu API sau
const mockDashboardData = {
    totalCVs: 12,
    totalJDs: 8,
    totalAnalyses: 24,

    averageMatchScoreByPosition: [
        {
            position: 'Backend Developer',
            averageMatchScore: 85,
        },
        {
            position: 'Frontend Developer',
            averageMatchScore: 78,
        },
        {
            position: 'Data Analyst',
            averageMatchScore: 68,
        },
        {
            position: 'AI Engineer',
            averageMatchScore: 92,
        },
        {
            position: 'DevOps Engineer',
            averageMatchScore: 73,
        },
    ],
}

function RadarChart({ data }) {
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
        getPoint(item.averageMatchScore, index)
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
                            key={item.position}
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
                        key={data[index].position}
                        cx={point.x}
                        cy={point.y}
                        r="4"
                        className="radar-point"
                    />
                ))}

                {/* Nhãn vị trí và điểm số */}
                {data.map((item, index) => {
                    const point = getPoint(100, index, labelRadius)

                    return (
                        <text
                            key={item.position}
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

function StudentOverviewPage() {
    const { totalCVs, totalJDs, totalAnalyses, averageMatchScoreByPosition } =
        mockDashboardData

    const statCards = [
        {
            id: 'cv',
            title: 'Số CV đã tải lên',
            value: totalCVs,
            description: 'Tổng số CV đã lưu trên hệ thống',
            icon: '📄',
            color: 'blue',
        },
        {
            id: 'jd',
            title: 'Số JD đã tải lên',
            value: totalJDs,
            description: 'Tổng số JD đã lưu trên hệ thống',
            icon: '💼',
            color: 'purple',
        },
        {
            id: 'analysis',
            title: 'Lượt phân tích CV-JD',
            value: totalAnalyses,
            description: 'Tổng số lượt phân tích thành công',
            icon: '📊',
            color: 'orange',
        },
    ]

    return (
        <section className="dashboard-overview">
            {/* <div className="dashboard-page-heading">
                <h1>Tổng quan</h1>
                <p>
                    Theo dõi hoạt động quản lý CV, JD và
                    mức độ phù hợp với các vị trí công việc.
                </p>
            </div> */}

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

                            {/* <p className="student-stat-description">
                                {card.description}
                            </p> */}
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

                    <RadarChart data={averageMatchScoreByPosition} />

                    <div className="student-chart-legend">
                        <span className="student-legend-dot" />
                        Match Score trung bình
                    </div>
                </div>
            </section>
        </section>
    )
}

export default StudentOverviewPage
