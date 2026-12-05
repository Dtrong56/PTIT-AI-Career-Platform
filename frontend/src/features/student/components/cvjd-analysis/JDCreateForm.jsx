
import { useState } from 'react'

function JDCreateForm({ onSubmit, onCancel, submitting = false }) {
    const [formData, setFormData] = useState({
        title: '',
        rawContent: '',
    })

    const [error, setError] = useState('')

    const handleChange = (event) => {
        const { name, value } = event.target

        setFormData((previous) => ({
            ...previous,
            [name]: value,
        }))

        setError('')
    }

    const handleSubmit = async (event) => {
        event.preventDefault()

        if (submitting) return

        if (!formData.title.trim() || !formData.rawContent.trim()) {
            setError('Vui lòng nhập đầy đủ tiêu đề và nội dung JD.')
            return
        }

        setError('')

        try {
            await onSubmit({
                title: formData.title.trim(),
                rawContent: formData.rawContent.trim(),
            })
        } catch (err) {
            setError(err.message || 'Không thể tạo JD.')
        }
    }

    return (
        <form className="cvjd-form" onSubmit={handleSubmit}>
            <div className="cvjd-form-heading">
                <h3>Tạo JD mới</h3>
                <p>
                    Nhập tiêu đề và nội dung mô tả công việc
                    để bổ sung vào danh sách JD.
                </p>
            </div>

            <div className="cvjd-form-group">
                <label htmlFor="jd-title">
                    Tiêu đề JD <span>*</span>
                </label>

                <input
                    id="jd-title"
                    name="title"
                    type="text"
                    placeholder="Ví dụ: Backend Developer"
                    value={formData.title}
                    onChange={handleChange}
                    disabled={submitting}
                />
            </div>

            <div className="cvjd-form-group">
                <label htmlFor="jd-raw-content">
                    Nội dung JD <span>*</span>
                </label>

                <textarea
                    id="jd-raw-content"
                    name="rawContent"
                    rows="12"
                    placeholder="Nhập toàn bộ nội dung JD, bao gồm thông tin công ty, mô tả công việc, yêu cầu ứng viên, quyền lợi..."
                    value={formData.rawContent}
                    onChange={handleChange}
                    disabled={submitting}
                />
            </div>

            {error && (
                <p className="cvjd-form-error">{error}</p>
            )}

            <div className="cvjd-form-note">
                <strong>Lưu ý</strong>
                <p>
                    JD sẽ được lưu vào hệ thống và chuyển qua
                    quy trình preprocessing trước khi có thể sử dụng
                    để phân tích với CV.
                </p>
            </div>

            <div className="cvjd-form-actions">
                <button
                    type="button"
                    className="cvjd-form-cancel"
                    onClick={onCancel}
                    disabled={submitting}
                >
                    Quay lại
                </button>

                <button
                    type="submit"
                    className="cvjd-form-submit"
                    disabled={submitting}
                >
                    {submitting ? 'Đang tạo JD...' : 'Tạo JD'}
                </button>
            </div>
        </form>
    )
}

export default JDCreateForm
