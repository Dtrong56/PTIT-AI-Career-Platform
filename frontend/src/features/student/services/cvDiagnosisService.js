
const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL || ''

const DIAGNOSIS_API =
    `${API_BASE_URL.replace(/\/+$/, '')}/api/core/cv-diagnoses`

// Tạo lỗi có kèm HTTP status để giao diện xử lý.
function createApiError(message, status) {
    const error = new Error(message)
    error.status = status
    return error
}

// Hàm gọi API dùng chung cho CV Diagnosis.
async function requestDiagnosis(
    accessToken,
    path = '',
    {
        method = 'GET',
        body,
        signal,
        fallbackMessage = 'Không thể thực hiện yêu cầu chẩn đoán.',
    } = {}
) {
    if (!accessToken) {
        throw createApiError(
            'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.',
            401
        )
    }

    const headers = {
        Authorization: `Bearer ${accessToken}`,
        Accept: 'application/json',
    }

    if (body !== undefined) {
        headers['Content-Type'] = 'application/json'
    }

    const response = await fetch(`${DIAGNOSIS_API}${path}`, {
        method,
        headers,
        signal,
        ...(body !== undefined
            ? { body: JSON.stringify(body) }
            : {}),
    })

    const data = await response.json().catch(() => null)

    if (!response.ok) {
        const statusMessages = {
            400: 'Thông tin CV hoặc JD không hợp lệ.',
            401: 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
            403: 'Bạn không có quyền thực hiện chức năng này.',
            404: 'Không tìm thấy dữ liệu được yêu cầu.',
            409: 'CV hoặc JD chưa hoàn tất tiền xử lý.',
        }

        const message =
            response.status === 401 || response.status === 403
                ? statusMessages[response.status]
                : data?.message ||
                statusMessages[response.status] ||
                fallbackMessage

        throw createApiError(message, response.status)
    }

    if (data === null) {
        throw createApiError(
            'Máy chủ không trả về dữ liệu hợp lệ.',
            response.status
        )
    }

    return data
}

// Kiểm tra dữ liệu chi tiết được trả về.
function validateDiagnosisResponse(data) {
    if (
        !data ||
        typeof data.diagnosisId !== 'string' ||
        typeof data.status !== 'string'
    ) {
        throw new Error(
            'Dữ liệu chẩn đoán trả về không đúng định dạng.'
        )
    }

    return data
}

// POST: Tạo yêu cầu chẩn đoán CV.
export async function createCVDiagnosis(
    accessToken,
    cvId,
    jdId
) {
    if (!cvId || !jdId) {
        throw createApiError(
            'Vui lòng lựa chọn đầy đủ CV và JD.',
            400
        )
    }

    const data = await requestDiagnosis(accessToken, '', {
        method: 'POST',
        body: {
            cvId,
            jdId,
        },
        fallbackMessage: 'Không thể bắt đầu chẩn đoán CV.',
    })

    return validateDiagnosisResponse(data)
}

// GET: Lấy trạng thái và chi tiết một lần chẩn đoán.
export async function getCVDiagnosis(
    accessToken,
    diagnosisId,
    { signal } = {}
) {
    if (!diagnosisId) {
        throw createApiError(
            'Mã chẩn đoán không hợp lệ.',
            400
        )
    }

    const data = await requestDiagnosis(
        accessToken,
        `/${encodeURIComponent(diagnosisId)}`,
        {
            signal,
            fallbackMessage: 'Không thể tải kết quả chẩn đoán CV.',
        }
    )

    return validateDiagnosisResponse(data)
}

// GET: Lấy lịch sử chẩn đoán của sinh viên.
export async function getCVDiagnoses(
    accessToken,
    { signal } = {}
) {
    const data = await requestDiagnosis(accessToken, '', {
        signal,
        fallbackMessage: 'Không thể tải lịch sử chẩn đoán CV.',
    })

    if (!Array.isArray(data)) {
        throw new Error(
            'Dữ liệu lịch sử chẩn đoán không đúng định dạng.'
        )
    }

    return data
}
