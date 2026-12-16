
import {
    BarChart,
    Bar,
    XAxis,
    YAxis,
    CartesianGrid,
    Tooltip,
    ResponsiveContainer,
} from 'recharts'

// Biểu đồ Top 5 kỹ năng còn thiếu
function MissingSkillsChart({ data = [] }) {
    if (!data.length) {
        return (
            <div className="faculty-chart-empty">
                Chưa có dữ liệu kỹ năng còn thiếu
            </div>
        )
    }

    const chartData = data.map((item) => ({
        skill: item.skillName,
        count: item.count,
    }))

    return (
        <div className="faculty-chart">
            <ResponsiveContainer width="100%" height={300}>
                <BarChart
                    data={chartData}
                    layout="vertical"
                    margin={{
                        top: 10,
                        right: 25,
                        left: 15,
                        bottom: 10,
                    }}
                >
                    <CartesianGrid
                        strokeDasharray="3 3"
                        horizontal={false}
                    />

                    <XAxis
                        type="number"
                        allowDecimals={false}
                    />

                    <YAxis
                        type="category"
                        dataKey="skill"
                        width={150}
                        tick={{ fontSize: 12 }}
                    />

                    <Tooltip
                        formatter={(value) => [
                            `${value} lượt`,
                            'Số lần thiếu',
                        ]}
                    />

                    <Bar
                        dataKey="count"
                        fill="#b91c1c"
                        radius={[0, 6, 6, 0]}
                        barSize={24}
                    />
                </BarChart>
            </ResponsiveContainer>
        </div>
    )
}

// Biểu đồ điểm phỏng vấn
function InterviewScoreChart({ data = [] }) {
    if (!data.length) {
        return (
            <div className="faculty-chart-empty">
                Chưa có dữ liệu điểm phỏng vấn
            </div>
        )
    }

    const chartData = data.map((item) => ({
        position: item.jdPosition,
        score: item.averageInterviewScore,
        interviewCount: item.interviewCount,
    }))

    return (
        <div className="faculty-chart">
            <ResponsiveContainer width="100%" height={300}>
                <BarChart data={chartData}>
                    <CartesianGrid
                        strokeDasharray="3 3"
                        vertical={false}
                    />

                    <XAxis dataKey="position" />

                    <YAxis domain={[0, 10]} />

                    <Tooltip
                        formatter={(value, name, props) => {
                            if (name === 'score') {
                                return [
                                    `${value}/10 (${props.payload.interviewCount} lượt)`,
                                    'Điểm trung bình',
                                ]
                            }

                            return value
                        }}
                    />

                    <Bar
                        dataKey="score"
                        fill="#2563eb"
                        radius={[6, 6, 0, 0]}
                    />
                </BarChart>
            </ResponsiveContainer>
        </div>
    )
}

function FacultyOverviewPage({ dashboardData }) {
    const totalCVAnalysis =
        dashboardData?.totalCVAnalysis ?? 0

    const topSkillGaps =
        dashboardData?.topSkillGaps ?? []

    const interviewScores =
        dashboardData?.interviewScores ?? []

    return (
        <section className="dashboard-overview">

            <div className="dashboard-page-heading">
                <h1>Tổng quan hoạt động</h1>
                {/* <p>
                    Theo dõi tình hình phân tích CV,
                    kỹ năng sinh viên và kết quả phỏng vấn
                    theo từng nhóm vị trí tuyển dụng.
                </p> */}
            </div>

            {/* KPI */}
            <section className="dashboard-stat-section">
                <h2>Thống kê tổng quan</h2>

                <div className="dashboard-grid">
                    <article className="dashboard-card">
                        <h3>Số lượng CV đã phân tích</h3>

                        <p className="dashboard-stat-value">
                            {totalCVAnalysis}
                        </p>

                        {/* <span className="dashboard-status">
                            Tổng số lượt phân tích
                        </span> */}
                    </article>
                </div>
            </section>

            {/* BIỂU ĐỒ */}
            <section className="dashboard-stat-section">
                <h2>Phân tích và đánh giá</h2>

                <div className="faculty-chart-grid">

                    <article className="dashboard-card faculty-chart-card">
                        <h3>Top 5 kỹ năng còn thiếu</h3>

                        <p>
                            Những kỹ năng sinh viên còn thiếu
                            nhiều nhất dựa trên kết quả phân tích CV.
                        </p>

                        <MissingSkillsChart
                            data={topSkillGaps}
                        />
                    </article>

                    <article className="dashboard-card faculty-chart-card">
                        <h3>Điểm phỏng vấn trung bình</h3>

                        <p>
                            So sánh điểm phỏng vấn trung bình
                            giữa các nhóm vị trí tuyển dụng.
                        </p>

                        <InterviewScoreChart
                            data={interviewScores}
                        />
                    </article>

                </div>
            </section>

        </section>
    )
}

export default FacultyOverviewPage
