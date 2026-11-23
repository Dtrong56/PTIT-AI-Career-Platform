
import { useState } from 'react'
import { Link } from 'react-router-dom'
import '../../../styles/dashboard.css'
import FacultyOverviewPage from './FacultyOverviewPage'

const menuItems = [
    { id: 'overview', label: 'Tổng quan' },
    { id: 'students', label: 'Quản lý tài khoản sinh viên' },
]

function FacultyDashboardPage({ onLogout }) {
    const [activeMenu, setActiveMenu] = useState('overview')

    const activeItem = menuItems.find(
        (item) => item.id === activeMenu
    )

    const renderContent = () => {
        if (activeMenu === 'overview') {
            return <FacultyOverviewPage />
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
