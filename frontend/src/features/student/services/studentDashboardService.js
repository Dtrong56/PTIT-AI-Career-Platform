// const API_BASE_URL =
//     import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL || ''

export async function getStudentDashboard(accessToken) {
    if (!accessToken) {
        throw new Error(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        )
    }

    const response = await fetch('/api/dashboard/student', {
        method: 'GET',
        headers: {
            Authorization: `Bearer ${accessToken}`,
        },
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const error = new Error(
            data?.message || 'Không thể tải dữ liệu tổng quan sinh viên.'
        )
        error.status = response.status
        throw error
    }

    return data
}