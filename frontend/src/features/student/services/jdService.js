
// const API_BASE_URL =
//     import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL || ''

export async function getJDs(accessToken) {
    if (!accessToken) {
        throw new Error(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        )
    }

    const response = await fetch(`${API_BASE_URL}/api/core/jds`, {
        method: 'GET',
        headers: {
            Authorization: `Bearer ${accessToken}`,
        },
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const error = new Error(
            data?.message || 'Không thể tải danh sách JD.'
        )
        error.status = response.status
        throw error
    }

    return data
}

export async function createJD(accessToken, jdData) {
    if (!accessToken) {
        throw new Error(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        )
    }

    const response = await fetch(`${API_BASE_URL}/api/core/jds`, {
        method: 'POST',
        headers: {
            Authorization: `Bearer ${accessToken}`,
            'Content-Type': 'application/json',
        },
        body: JSON.stringify({
            title: jdData.title,
            rawContent: jdData.rawContent,
        }),
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const error = new Error(
            data?.message || 'Không thể tạo JD mới.'
        )
        error.status = response.status
        throw error
    }

    return data
}
