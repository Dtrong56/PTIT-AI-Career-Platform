
import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import '../../../styles/dashboard.css'

import FacultyOverviewPage from './FacultyOverviewPage'
import { getFacultyDashboard } from '../services/facultyDashboardService'


const menuItems = [
    { id: 'overview', label: 'Tổng quan' },
    { id: 'students', label: 'Quản lý tài khoản sinh viên' },
]

function FacultyDashboardPage({ onLogout, accessToken  }) {
    const [activeMenu, setActiveMenu] = useState('overview')

    const [dashboardData, setDashboardData] = useState(null)
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState('')
    const [refreshKey, setRefreshKey] = useState(0)

    const activeItem = menuItems.find(
        (item) => item.id === activeMenu
    )

    useEffect(() => {
        if (activeMenu !== 'overview') {
            return
        }

        let isMounted = true

        const fetchDashboard = async () => {
            try {
                setLoading(true)
                setError('')

                const data = await getFacultyDashboard(accessToken)

                if (isMounted) {
                    setDashboardData(data)
                }
            } catch (err) {
                if (isMounted) {
                    setError(err.message || 'Đã xảy ra lỗi khi tải dữ liệu')
                }
            } finally {
                if (isMounted) {
                    setLoading(false)
                }
            }
        }

        fetchDashboard()

        return () => {
            isMounted = false
        }
    }, [activeMenu, accessToken, refreshKey])

    const renderContent = () => {
        if (activeMenu === 'overview') {
            if (loading && !dashboardData) {
                return (
                    <div className="dashboard-loading">
                        Đang tải dữ liệu tổng quan...
                    </div>
                )
            }

            if (error && !dashboardData) {
                return (
                    <div className="dashboard-error">
                        <p>{error}</p>

                        <button
                            type="button"
                            onClick={() => setRefreshKey((prev) => prev + 1)}
                        >
                            Tải lại
                        </button>
                    </div>
                )
            }

            return (
                <FacultyOverviewPage
                    dashboardData={dashboardData}
                />
            )
        }

        if (activeMenu === 'students') {
            return (
                <section className="dashboard-placeholder">
                    <h1>Quản lý tài khoản sinh viên</h1>

                    <p>
                        Truy cập chức năng quản lý tài khoản
                        sinh viên của hệ thống.
                    </p>

                    <Link
                        to="/faculty/students"
                        className="faculty-student-link"
                    >
                        Quản lý tài khoản sinh viên
                    </Link>
                </section>
            )
        }

        return null
    }

    return (
        <div className="dashboard-shell">
            <aside className="dashboard-sidebar">
                <div className="dashboard-brand">
                    <div className="dashboard-brand-logo">
                        PTIT
                    </div>

                    <div>
                        <h2>PTIT</h2>
                        <span>Cổng thông tin Khoa</span>
                    </div>
                </div>

                <div className="dashboard-menu-heading">
                    MENU
                </div>

                <nav className="dashboard-nav">
                    {menuItems.map((item) => (
                        <button
                            key={item.id}
                            type="button"
                            className={`dashboard-nav-item ${
                                activeMenu === item.id ? 'active' : ''
                            }`}
                            onClick={() => setActiveMenu(item.id)}
                        >
                            {item.label}
                        </button>
                    ))}
                </nav>

                <button
                    type="button"
                    className="dashboard-logout"
                    onClick={onLogout}
                >
                    Đăng xuất
                </button>
            </aside>

            <main className="dashboard-main">
                <header className="dashboard-topbar">
                    <span>{activeItem?.label}</span>

                    <span className="dashboard-user-role">
                        Khoa
                    </span>
                </header>

                <div className="dashboard-content">
                    {renderContent()}
                </div>
            </main>
        </div>
    )
}

export default FacultyDashboardPage
