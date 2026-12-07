
// Chuyển file ghi âm của trình duyệt (thường là webm/ogg) sang WAV mono.
// Gemini không liệt kê audio/webm trong định dạng hỗ trợ,
// nên gửi WAV để chắc chắn nhận dạng được.
// 16kHz mono 16-bit: khoảng 1,9MB mỗi phút (giới hạn upload 10MB).

const TARGET_SAMPLE_RATE = 16000

export async function convertToWav(blob, sampleRate = TARGET_SAMPLE_RATE) {
    const arrayBuffer = await blob.arrayBuffer()

    const AudioContextClass = window.AudioContext || window.webkitAudioContext
    const audioContext = new AudioContextClass()

    try {
        const decoded = await audioContext.decodeAudioData(arrayBuffer)

        // OfflineAudioContext 1 kênh: tự trộn về mono và đổi tần số lấy mẫu
        const length = Math.max(1, Math.ceil(decoded.duration * sampleRate))
        const offlineContext = new OfflineAudioContext(1, length, sampleRate)

        const source = offlineContext.createBufferSource()
        source.buffer = decoded
        source.connect(offlineContext.destination)
        source.start()

        const rendered = await offlineContext.startRendering()

        return encodeWav(rendered.getChannelData(0), sampleRate)
    } finally {
        audioContext.close()
    }
}

// Ghi PCM 16-bit kèm header WAV 44 byte
function encodeWav(samples, sampleRate) {
    const bytesPerSample = 2
    const dataSize = samples.length * bytesPerSample
    const buffer = new ArrayBuffer(44 + dataSize)
    const view = new DataView(buffer)

    writeString(view, 0, 'RIFF')
    view.setUint32(4, 36 + dataSize, true)
    writeString(view, 8, 'WAVE')
    writeString(view, 12, 'fmt ')
    view.setUint32(16, 16, true)
    view.setUint16(20, 1, true)
    view.setUint16(22, 1, true)
    view.setUint32(24, sampleRate, true)
    view.setUint32(28, sampleRate * bytesPerSample, true)
    view.setUint16(32, bytesPerSample, true)
    view.setUint16(34, 16, true)
    writeString(view, 36, 'data')
    view.setUint32(40, dataSize, true)

    let offset = 44
    for (let i = 0; i < samples.length; i++) {
        const sample = Math.max(-1, Math.min(1, samples[i]))
        view.setInt16(
            offset,
            sample < 0 ? sample * 0x8000 : sample * 0x7fff,
            true
        )
        offset += bytesPerSample
    }

    return new Blob([view], { type: 'audio/wav' })
}

function writeString(view, offset, text) {
    for (let i = 0; i < text.length; i++) {
        view.setUint8(offset + i, text.charCodeAt(i))
    }
}
