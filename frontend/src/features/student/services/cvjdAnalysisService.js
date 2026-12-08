
// const API_BASE_URL =
//     import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL || ''

export async function createAnalysis(accessToken, cvId, jdId) {
    if (!accessToken) {
        throw new Error(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        )
    }

    const response = await fetch(
        `${API_BASE_URL}/api/core/analyses`,
        {
            method: 'POST',
            headers: {
                Authorization: `Bearer ${accessToken}`,
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({
                cvId,
                jdId,
            }),
        }
    )

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const error = new Error(
            data?.message || 'Không thể bắt đầu phân tích CV-JD.'
        )
        error.status = response.status
        throw error
    }

    return data
}

export async function getAnalysis(accessToken, analysisId) {
    if (!accessToken) {
        throw new Error(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        )
    }

    const response = await fetch(
        `${API_BASE_URL}/api/core/analyses/${analysisId}`,
        {
            method: 'GET',
            headers: {
                Authorization: `Bearer ${accessToken}`,
            },
        }
    )

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const error = new Error(
            data?.message || 'Không thể lấy kết quả phân tích.'
        )
        error.status = response.status
        throw error
    }

    return data
}
export async function getAnalyses(accessToken) {
    if (!accessToken) {
        throw new Error(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        )
    }

    const response = await fetch(
        `${API_BASE_URL}/api/core/analyses`,
        {
            method: 'GET',
            headers: {
                Authorization: `Bearer ${accessToken}`,
            },
        }
    )

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const error = new Error(
            data?.message || 'Không thể tải lịch sử phân tích.'
        )
        error.status = response.status
        throw error
    }

    return Array.isArray(data) ? data : []
}