
import { useState } from 'react'

function JDCreateForm({ onSubmit, onCancel, submitting = false }) {
    const [formData, setFormData] = useState({
        title: '',
        company: '',
        description: '',
        requirements: '',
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

        if (
            !formData.title.trim() ||
            !formData.company.trim() ||
            !formData.description.trim()
        ) {
            setError('Vui lòng nhập đầy đủ các trường bắt buộc.')
            return
        }

        setError('')

        try {
            await onSubmit({
                ...formData,
                title: formData.title.trim(),
                company: formData.company.trim(),
                description: formData.description.trim(),
                requirements: formData.requirements.trim(),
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
                    Nhập thông tin mô tả công việc để bổ sung vào
                    danh sách JD.
                </p>
            </div>

            <div className="cvjd-form-grid">
                <div className="cvjd-form-group">
                    <label htmlFor="jd-title">
                        Vị trí tuyển dụng <span>*</span>
                    </label>

                    <input
                        id="jd-title"
                        name="title"
                        type="text"
                        placeholder="Ví dụ: Frontend Developer"
                        value={formData.title}
                        onChange={handleChange}
                        disabled={submitting}
                    />
                </div>

                <div className="cvjd-form-group">
                    <label htmlFor="jd-company">
                        Công ty <span>*</span>
                    </label>

                    <input
                        id="jd-company"
                        name="company"
                        type="text"
                        placeholder="Nhập tên công ty"
                        value={formData.company}
                        onChange={handleChange}
                        disabled={submitting}
                    />
                </div>
            </div>

            <div className="cvjd-form-group">
                <label htmlFor="jd-description">
                    Mô tả công việc <span>*</span>
                </label>

                <textarea
                    id="jd-description"
                    name="description"
                    rows="5"
                    placeholder="Nhập nội dung mô tả công việc..."
                    value={formData.description}
                    onChange={handleChange}
                    disabled={submitting}
                />
            </div>

            <div className="cvjd-form-group">
                <label htmlFor="jd-requirements">
                    Yêu cầu ứng viên
                </label>

                <textarea
                    id="jd-requirements"
                    name="requirements"
                    rows="4"
                    placeholder="Nhập các yêu cầu về kỹ năng, kinh nghiệm, kiến thức..."
                    value={formData.requirements}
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
                    quy trình preprocessing trước khi có thể sử dụng.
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
