
import { useState } from 'react'
import { Link } from 'react-router-dom'
import {
    createStudentAccount,
    resetStudentPassword,
} from '../services/studentAccountService'
import '../../../styles/dashboard.css'
import '../../../styles/faculty-student-accounts.css'

function FacultyStudentAccountsPage({ accessToken, onLogout }) {
    const [studentId, setStudentId] = useState('')
    const [fullName, setFullName] = useState('')
    const [email, setEmail] = useState('')

    const [resetStudentId, setResetStudentId] = useState('')

    const [creating, setCreating] = useState(false)
    const [resetting, setResetting] = useState(false)

    const [createMessage, setCreateMessage] = useState('')
    const [createError, setCreateError] = useState('')

    const [resetMessage, setResetMessage] = useState('')
    const [resetError, setResetError] = useState('')

    // Khoa tạo tài khoản sinh viên
    async function handleCreateStudent(event) {
        event.preventDefault()

        setCreateMessage('')
        setCreateError('')

        const id = studentId.trim()
        const name = fullName.trim()
        const studentEmail = email.trim()

        if (!id || !name || !studentEmail) {
            setCreateError('Vui lòng nhập đầy đủ thông tin sinh viên.')
            return
        }

        setCreating(true)

        try {
            await createStudentAccount(
                accessToken,
                id,
                name,
                studentEmail
            )

            setCreateMessage(
                `Đã tạo tài khoản cho sinh viên ${id} thành công.`
            )

            setStudentId('')
            setFullName('')
            setEmail('')
        } catch (error) {
            if (error.status === 401) {
                setCreateError('Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.')
            } else if (error.status === 403) {
                setCreateError('Tài khoản không có quyền tạo sinh viên.')
            } else {
                setCreateError(
                    error.message || 'Không thể tạo tài khoản sinh viên.'
                )
            }
        } finally {
            setCreating(false)
        }
    }

    // Khoa đặt lại mật khẩu sinh viên
    async function handleResetPassword(event) {
        event.preventDefault()

        setResetMessage('')
        setResetError('')

        const id = resetStudentId.trim()

        if (!id) {
            setResetError('Vui lòng nhập mã số sinh viên.')
            return
        }

        const confirmed = window.confirm(
            `Bạn có chắc muốn đặt lại mật khẩu cho sinh viên ${id}?`
        )

        if (!confirmed) return

        setResetting(true)

        try {
            await resetStudentPassword(accessToken, id)

            setResetMessage(
                `Đã đặt lại mật khẩu cho sinh viên ${id} thành công.`
            )

            setResetStudentId('')
        } catch (error) {
            if (error.status === 401) {
                setResetError('Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.')
            } else if (error.status === 403) {
                setResetError('Tài khoản không có quyền đặt lại mật khẩu.')
            } else {
                setResetError(
                    error.message || 'Không thể đặt lại mật khẩu.'
                )
            }
        } finally {
            setResetting(false)
        }
    }


    return (
        <div className="dashboard-shell">

            {/* SIDEBAR */}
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

                    <Link
                        to="/faculty/dashboard"
                        className="dashboard-nav-item"
                    >
                        Tổng quan
                    </Link>

                    <Link
                        to="/faculty/students"
                        className="dashboard-nav-item active"
                        aria-current="page"
                    >
                        Quản lý tài khoản sinh viên
                    </Link>

                </nav>

                <button
                    type="button"
                    className="dashboard-logout"
                    onClick={onLogout}
                >
                    Đăng xuất
                </button>

            </aside>

            {/* MAIN CONTENT */}
            <main className="dashboard-main">

                {/* TOPBAR */}
                <header className="dashboard-topbar">

                    <span>
                        Quản lý tài khoản sinh viên
                    </span>

                    <span className="dashboard-user-role">
                        Khoa
                    </span>

                </header>

                {/* PAGE CONTENT */}
                <section className="dashboard-content faculty-accounts-page">

                    {/* PAGE HEADING */}
                    <div className="faculty-accounts-heading">

                        <span className="faculty-accounts-eyebrow">
                            QUẢN LÝ SINH VIÊN
                        </span>

                        <h1 className="faculty-accounts-title">
                            Quản lý tài khoản sinh viên
                        </h1>

                        <p className="faculty-accounts-intro">
                            Khoa thực hiện tạo tài khoản mới và hỗ trợ
                            đặt lại mật khẩu cho sinh viên.
                        </p>

                    </div>

                    {/* TWO FUNCTION CARDS */}
                    <div className="faculty-accounts-grid">

                        {/* CREATE STUDENT ACCOUNT */}
                        <article className="dashboard-card faculty-account-card">

                            <h2>
                                Tạo tài khoản sinh viên
                            </h2>

                            <p className="faculty-account-card-description">
                                Nhập thông tin cơ bản để cấp tài khoản
                                đăng nhập cho sinh viên.
                            </p>

                            <form onSubmit={handleCreateStudent}>

                                <div className="form-group">

                                    <label htmlFor="create-student-id">
                                        Mã số sinh viên
                                    </label>

                                    <input
                                        id="create-student-id"
                                        type="text"
                                        placeholder="Nhập MSSV"
                                        value={studentId}
                                        onChange={(e) => {
                                            setStudentId(e.target.value)
                                            setCreateMessage('')
                                            setCreateError('')
                                        }}
                                        required
                                    />

                                </div>

                                <div className="form-group">

                                    <label htmlFor="create-full-name">
                                        Họ và tên sinh viên
                                    </label>

                                    <input
                                        id="create-full-name"
                                        type="text"
                                        placeholder="Nhập họ và tên"
                                        value={fullName}
                                        onChange={(e) => {
                                            setFullName(e.target.value)
                                            setCreateMessage('')
                                            setCreateError('')
                                        }}
                                        required
                                    />

                                </div>

                                <div className="form-group">

                                    <label htmlFor="create-email">
                                        Email
                                    </label>

                                    <input
                                        id="create-email"
                                        type="email"
                                        placeholder="Nhập email sinh viên"
                                        value={email}
                                        onChange={(e) => {
                                            setEmail(e.target.value)
                                            setCreateMessage('')
                                            setCreateError('')
                                        }}
                                        required
                                    />

                                </div>

                                {createError && (
                                    <p className="error-message" role="alert">
                                        {createError}
                                    </p>
                                )}

                                {createMessage && (
                                    <p className="notice" role="status">
                                        {createMessage}
                                    </p>
                                )}

                                <button
                                    type="submit"
                                    className="login-button"
                                    disabled={creating}
                                >
                                    {creating
                                        ? 'Đang tạo tài khoản...'
                                        : 'Tạo tài khoản'}
                                </button>

                            </form>

                        </article>

                        {/* RESET STUDENT PASSWORD */}
                        <article className="dashboard-card faculty-account-card">

                            <h2>
                                Đặt lại mật khẩu sinh viên
                            </h2>

                            <p className="faculty-account-card-description">
                                Nhập mã số sinh viên cần đặt lại mật khẩu.
                                Sinh viên phải đổi mật khẩu khi đăng nhập lại.
                            </p>

                            <form onSubmit={handleResetPassword}>

                                <div className="form-group">

                                    <label htmlFor="reset-student-id">
                                        Mã số sinh viên
                                    </label>

                                    <input
                                        id="reset-student-id"
                                        type="text"
                                        placeholder="Nhập MSSV cần đặt lại"
                                        value={resetStudentId}
                                        onChange={(e) => {
                                            setResetStudentId(e.target.value)
                                            setResetMessage('')
                                            setResetError('')
                                        }}
                                        required
                                    />

                                </div>

                                {resetError && (
                                    <p className="error-message" role="alert">
                                        {resetError}
                                    </p>
                                )}

                                {resetMessage && (
                                    <p className="notice" role="status">
                                        {resetMessage}
                                    </p>
                                )}

                                <button
                                    type="submit"
                                    className="login-button"
                                    disabled={resetting}
                                >
                                    {resetting
                                        ? 'Đang đặt lại mật khẩu...'
                                        : 'Đặt lại mật khẩu'}
                                </button>

                            </form>

                        </article>

                    </div>

                </section>

            </main>

        </div>
    )
}

export default FacultyStudentAccountsPage
