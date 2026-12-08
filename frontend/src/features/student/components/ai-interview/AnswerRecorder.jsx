
import { useEffect, useRef, useState } from 'react'
import { convertToWav } from './audioUtils'

// Giới hạn thời lượng một câu trả lời
const MAX_RECORDING_SECONDS = 180

function formatDuration(seconds) {
    const minutes = Math.floor(seconds / 60)
    const rest = seconds % 60
    return `${minutes}:${String(rest).padStart(2, '0')}`
}

function AnswerRecorder({ disabled, onSubmit }) {
    const [recordingState, setRecordingState] = useState('idle')
    const [seconds, setSeconds] = useState(0)
    const [audioFile, setAudioFile] = useState(null)
    const [audioUrl, setAudioUrl] = useState('')
    const [error, setError] = useState('')

    const recorderRef = useRef(null)
    const streamRef = useRef(null)
    const timerRef = useRef(null)
    const secondsRef = useRef(0)

    // Dọn micro, timer và URL khi rời component
    useEffect(() => {
        return () => {
            clearInterval(timerRef.current)
            streamRef.current?.getTracks().forEach((track) => track.stop())
        }
    }, [])

    useEffect(() => {
        return () => {
            if (audioUrl) URL.revokeObjectURL(audioUrl)
        }
    }, [audioUrl])

    const stopRecording = () => {
        clearInterval(timerRef.current)

        if (recorderRef.current?.state === 'recording') {
            recorderRef.current.stop()
        }
    }

    const startRecording = async () => {
        setError('')
        setAudioFile(null)
        setAudioUrl('')

        if (!navigator.mediaDevices?.getUserMedia) {
            setError('Trình duyệt không hỗ trợ ghi âm. Vui lòng trả lời bằng văn bản.')
            return
        }

        try {
            const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
            streamRef.current = stream

            const recorder = new MediaRecorder(stream)
            const chunks = []

            recorder.ondataavailable = (event) => {
                if (event.data.size > 0) chunks.push(event.data)
            }

            recorder.onstop = async () => {
                stream.getTracks().forEach((track) => track.stop())
                setRecordingState('converting')

                try {
                    const recorded = new Blob(chunks, { type: recorder.mimeType })
                    const wav = await convertToWav(recorded)
                    const file = new File([wav], `answer-${Date.now()}.wav`, {
                        type: 'audio/wav',
                    })

                    setAudioFile(file)
                    setAudioUrl(URL.createObjectURL(wav))
                    setRecordingState('recorded')
                } catch {
                    setError('Không thể xử lý file ghi âm. Vui lòng ghi âm lại.')
                    setRecordingState('idle')
                }
            }

            recorderRef.current = recorder
            recorder.start()

            secondsRef.current = 0
            setSeconds(0)
            setRecordingState('recording')

            timerRef.current = setInterval(() => {
                secondsRef.current += 1
                setSeconds(secondsRef.current)

                if (secondsRef.current >= MAX_RECORDING_SECONDS) {
                    stopRecording()
                }
            }, 1000)
        } catch {
            setError('Không thể truy cập micro. Vui lòng cấp quyền micro hoặc trả lời bằng văn bản.')
            setRecordingState('idle')
        }
    }

    const handleSubmit = () => {
        if (audioFile && !disabled) {
            onSubmit(audioFile)
        }
    }

    return (
        <div className="interview-recorder">
            {recordingState === 'idle' && (
                <button
                    type="button"
                    className="cvjd-select-button"
                    onClick={startRecording}
                    disabled={disabled}
                >
                    <span>●</span>
                    Bắt đầu ghi âm
                </button>
            )}

            {recordingState === 'recording' && (
                <div className="interview-recording">
                    <span className="interview-recording-dot" />
                    <strong>Đang ghi âm {formatDuration(seconds)}</strong>
                    <span className="interview-recording-limit">
                        / tối đa {formatDuration(MAX_RECORDING_SECONDS)}
                    </span>

                    <button
                        type="button"
                        className="cvjd-change-button"
                        onClick={stopRecording}
                    >
                        Dừng
                    </button>
                </div>
            )}

            {recordingState === 'converting' && (
                <p className="interview-hint">Đang xử lý file ghi âm...</p>
            )}

            {recordingState === 'recorded' && audioUrl && (
                <div className="interview-recorded">
                    <audio controls src={audioUrl} />

                    <div className="interview-answer-actions">
                        <button
                            type="button"
                            className="cvjd-change-button"
                            onClick={startRecording}
                            disabled={disabled}
                        >
                            Ghi âm lại
                        </button>

                        <button
                            type="button"
                            className="cvjd-analysis-button"
                            onClick={handleSubmit}
                            disabled={disabled}
                        >
                            Gửi ghi âm
                            <span>→</span>
                        </button>
                    </div>
                </div>
            )}

            {error && <p className="dashboard-error">{error}</p>}
        </div>
    )
}

export default AnswerRecorder
