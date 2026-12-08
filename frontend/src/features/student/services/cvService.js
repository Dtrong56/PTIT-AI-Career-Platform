
// const API_BASE_URL =
//     import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

// const API_BASE_URL =
//     import.meta.env.VITE_API_BASE_URL || ''

export async function getCVs(accessToken) {
    if (!accessToken) {
        throw new Error(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        )
    }

    const response = await fetch(`/api/core/cvs`, {
        method: 'GET',
        headers: {
            Authorization: `Bearer ${accessToken}`,
        },
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const error = new Error(
            data?.message || 'Không thể tải danh sách CV.'
        )
        error.status = response.status
        throw error
    }

    return data
}

export async function uploadCV(accessToken, file) {
    if (!accessToken) {
        throw new Error(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        )
    }

    const formData = new FormData()
    formData.append('file', file)

    const response = await fetch(`/api/core/cvs`, {
        method: 'POST',
        headers: {
            Authorization: `Bearer ${accessToken}`,
        },
        body: formData,
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const error = new Error(
            data?.message || 'Không thể tải CV lên hệ thống.'
        )
        error.status = response.status
        throw error
    }

    return data
}
