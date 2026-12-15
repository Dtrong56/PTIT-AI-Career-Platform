
function getText(value) {
    return typeof value === 'string' ? value.trim() : ''
}

function getArray(value) {
    return Array.isArray(value) ? value : []
}

function parseStructuredContent(value) {
    try {
        const parsed = typeof value === 'string'
            ? JSON.parse(value)
            : value

        return parsed &&
            typeof parsed === 'object' &&
            !Array.isArray(parsed)
            ? parsed
            : null
    } catch {
        return null
    }
}

function uniqueTexts(values) {
    const seen = new Set()

    return values.map(getText).filter((value) => {
        const key = value.toLowerCase()

        if (!key || seen.has(key)) return false

        seen.add(key)
        return true
    })
}

function compactText(value, maxLength = 105) {
    const text = getText(value).replace(/\s+/g, ' ')

    return text.length > maxLength
        ? `${text.slice(0, maxLength - 1).trimEnd()}…`
        : text
}

// Chỉ lấy dòng chức danh ở phần đầu CV
// khi có dấu hiệu nhận diện rõ ràng.
function findExplicitHeading(rawText, fullName) {
    const normalize = (value) =>
        getText(value)
            .normalize('NFC')
            .replace(/\s+/g, ' ')
            .toLowerCase()

    const name = normalize(fullName)

    if (!name) return ''

    const lines = rawText
        .split(/\r?\n/)
        .map(getText)
        .filter(Boolean)
        .slice(0, 8)

    const nameIndex = lines.findIndex(
        (line) => normalize(line) === name
    )

    if (nameIndex < 0) return ''

    const line = lines[nameIndex + 1] || ''

    if (
        line.length > 100 ||
        /[@:;.!?]|\d{5,}|https?:|www\.|\b(?:email|phone|github|linkedin|portfolio|contact)\b/i.test(line)
    ) {
        return ''
    }

    if (
        /^(?:mục tiêu|giới thiệu|tóm tắt|sinh viên|summary|objective|about|student)\b/i.test(line)
    ) {
        return ''
    }

    if (
        !/(?:\b(?:developer|engineer|intern|fresher|designer|analyst|tester|programmer|specialist|architect)\b|lập trình viên|kỹ sư|thực tập sinh|kiểm thử viên|chuyên viên)/iu.test(line)
    ) {
        return ''
    }

    return line
}

// Phương án xem trước khi không có rawText.
function structuredPreview(structured, skills) {
    const sections = []

    function add(label, values) {
        const text = values
            .map(getText)
            .filter(Boolean)
            .join('\n')

        if (text) {
            sections.push(`${label}\n${text}`)
        }
    }

    add('GIỚI THIỆU', [structured?.summary])

    add('KỸ NĂNG', [skills.join(', ')])

    add(
        'HỌC VẤN',
        getArray(structured?.education).map((item) =>
            [item?.school, item?.degree, item?.major]
                .map(getText)
                .filter(Boolean)
                .join(' – ')
        )
    )

    add(
        'KINH NGHIỆM',
        getArray(structured?.experience).map((item) =>
            [
                [item?.position, item?.company]
                    .map(getText)
                    .filter(Boolean)
                    .join(' – '),
                ...getArray(item?.description),
            ]
                .map(getText)
                .filter(Boolean)
                .join('\n')
        )
    )

    add(
        'DỰ ÁN',
        getArray(structured?.projects).map((item) =>
            [
                [item?.name, item?.role]
                    .map(getText)
                    .filter(Boolean)
                    .join(' – '),
                ...getArray(item?.description),
            ]
                .map(getText)
                .filter(Boolean)
                .join('\n')
        )
    )

    return sections.join('\n\n')
}

// Tên nhận diện dùng cho giao diện,
// không phải tên file PDF gốc.
export function getCVDisplayInfo(cv) {
    const structured = parseStructuredContent(
        cv?.structuredContent
    )

    const rawText = getText(cv?.rawText)

    const projects = getArray(structured?.projects)

    const experiences = getArray(
        structured?.experience
    )

    const allSkills = uniqueTexts(
        getArray(structured?.skills).map((item) =>
            typeof item === 'string' ? item : item?.name
        )
    )

    const projectNames = uniqueTexts(
        projects.map((item) => item?.name)
    )

    const roles = uniqueTexts(
        projects.map((item) => item?.role)
    )

    const positions = uniqueTexts(
        experiences.map((item) => item?.position)
    )

    const majors = uniqueTexts(
        getArray(structured?.education).map(
            (item) => item?.major
        )
    )

    const heading = findExplicitHeading(
        rawText,
        structured?.personalInfo?.fullName
    )

    let title = heading || (
        allSkills.length
            ? `CV – ${allSkills.slice(0, 3).join(' · ')}`
            : positions[0]
                ? `Kinh nghiệm: ${positions[0]}`
                : roles[0]
                    ? `Vai trò dự án: ${roles[0]}`
                    : majors[0]
                        ? `CV – ${majors[0]}`
                        : 'Hồ sơ CV'
    )

    if (
        cv?.status === 'FAILED' &&
        !heading &&
        !allSkills.length &&
        !structured
    ) {
        title = 'Hồ sơ CV xử lý thất bại'
    }

    const description = projectNames[0]
        ? `Dự án: ${projectNames[0]}`
        : positions[0] && !title.includes(positions[0])
            ? `Kinh nghiệm: ${positions[0]}`
            : majors[0] && !title.includes(majors[0])
                ? `Chuyên ngành: ${majors[0]}`
                : ''

    const previewText =
        rawText || structuredPreview(structured, allSkills)

    return {
        title: compactText(title),
        description: compactText(description, 145),

        skills: allSkills.slice(0, 5),
        allSkills,

        rawText,
        previewText,

        previewLabel: rawText
            ? 'Văn bản đã trích xuất từ CV'
            : 'Tóm lược từ dữ liệu CV đã cấu trúc hóa',

        searchText: [
            title,
            description,
            ...projectNames,
            ...roles,
            ...positions,
            ...majors,
            ...allSkills,
            structured?.summary,
            rawText,
        ].map(getText).join('\n'),

        shortId:
            typeof cv?.cvId === 'string' && cv.cvId
                ? `CV-${cv.cvId.slice(0, 8)}`
                : 'CV không xác định',
    }
}
