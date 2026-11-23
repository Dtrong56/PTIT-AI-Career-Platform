
import {
    BarChart,
    Bar,
    XAxis,
    YAxis,
    CartesianGrid,
    Tooltip,
    ResponsiveContainer,
} from 'recharts'

// Dữ liệu mẫu - sẽ thay bằng API sau
const missingSkillsData = [
    { skill: 'English', count: 85 },
    { skill: 'Docker', count: 68 },
    { skill: 'AWS', count: 54 },
    { skill: 'Unit Testing', count: 43 },
    { skill: 'System Design', count: 36 },
]

const interviewScoreData = [
    { position: 'Backend', score: 8.2 },
    { position: 'Frontend', score: 7.8 },
    { position: 'AI Engineer', score: 8.6 },
    { position: 'Data Analyst', score: 7.5 },
    { position: 'DevOps', score: 7.9 },
]

// Biểu đồ Top 5 kỹ năng còn thiếu
function MissingSkillsChart() {
    return (
        <div className="faculty-chart">
            <ResponsiveContainer width="100%" height={300}>
                <BarChart
                    data={missingSkillsData}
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
                        width={110}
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

// Biểu đồ điểm phỏng vấn trung bình
function InterviewScoreChart() {
    return (
        <div className="faculty-chart">
            <ResponsiveContainer width="100%" height={300}>
                <BarChart
                    data={interviewScoreData}
                    margin={{
                        top: 10,
                        right: 15,
                        left: 0,
                        bottom: 10,
                    }}
                >
                    <CartesianGrid
                        strokeDasharray="3 3"
                        vertical={false}
                    />

                    <XAxis
                        dataKey="position"
                        tick={{ fontSize: 12 }}
                    />

                    <YAxis
                        domain={[0, 10]}
                        tick={{ fontSize: 12 }}
                    />

                    <Tooltip
                        formatter={(value) => [
                            `${value}/10`,
                            'Điểm trung bình',
                        ]}
                    />

                    <Bar
                        dataKey="score"
                        fill="#2563eb"
                        radius={[6, 6, 0, 0]}
                        barSize={42}
                    />
                </BarChart>
            </ResponsiveContainer>
        </div>
    )
}

function FacultyOverviewPage() {
    return (
        <section className="dashboard-overview">

            {/* TIÊU ĐỀ */}
            <div className="dashboard-page-heading">
                <h1>Tổng quan hoạt động</h1>
                <p>
                    Theo dõi tình hình phân tích CV,
                    kỹ năng sinh viên và kết quả phỏng vấn
                    theo từng nhóm vị trí tuyển dụng.
                </p>
            </div>

            {/* KPI */}
            <section className="dashboard-stat-section">
                <h2>Thống kê tổng quan</h2>

                <div className="dashboard-grid">
                    <article className="dashboard-card">
                        <h3>Số lượng CV đã phân tích</h3>

                        <p className="dashboard-stat-value">
                            --
                        </p>

                        <span className="dashboard-status">
                            Dữ liệu minh họa
                        </span>
                    </article>
                </div>
            </section>

            {/* BIỂU ĐỒ */}
            <section className="dashboard-stat-section">
                <h2>Phân tích và đánh giá</h2>

                <div className="faculty-chart-grid">

                    {/* TOP 5 KỸ NĂNG */}
                    <article className="dashboard-card faculty-chart-card">
                        <h3>Top 5 kỹ năng còn thiếu</h3>

                        <p>
                            Những kỹ năng sinh viên còn thiếu
                            nhiều nhất dựa trên kết quả phân tích CV.
                        </p>

                        <MissingSkillsChart />

                        <span className="dashboard-status">
                            Dữ liệu minh họa
                        </span>
                    </article>

                    {/* ĐIỂM PHỎNG VẤN */}
                    <article className="dashboard-card faculty-chart-card">
                        <h3>Điểm phỏng vấn trung bình</h3>

                        <p>
                            So sánh điểm phỏng vấn trung bình
                            giữa các nhóm vị trí tuyển dụng.
                        </p>

                        <InterviewScoreChart />

                        <span className="dashboard-status">
                            Dữ liệu minh họa
                        </span>
                    </article>

                </div>
            </section>

        </section>
    )
}

export default FacultyOverviewPage
