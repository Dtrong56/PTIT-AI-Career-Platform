package com.ptit.core_platform_service.service.impl;

import com.ptit.core_platform_service.dto.jd.CreateJDRequest;
import com.ptit.core_platform_service.dto.jd.JDDetailResponse;
import com.ptit.core_platform_service.dto.jd.JDResponse;
import com.ptit.core_platform_service.entity.JD;
import com.ptit.core_platform_service.entity.Student;
import com.ptit.core_platform_service.entity.enums.ProcessingStatus;
import com.ptit.core_platform_service.messaging.CoreMessageProducer;
import com.ptit.core_platform_service.messaging.JDAddRequest;
import com.ptit.core_platform_service.messaging.JDPreprocessingRequest;
import com.ptit.core_platform_service.messaging.JDPreprocessingResult;
import com.ptit.core_platform_service.repository.JDRepository;
import com.ptit.core_platform_service.repository.StudentRepository;
import com.ptit.core_platform_service.service.JDService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class JDServiceImpl implements JDService {

        private final JDRepository jdRepository;
        private final StudentRepository studentRepository;
        private final CoreMessageProducer coreMessageProducer;

        /**
         * Tạo Job Description mới.
         *
         * Flow:
         * 1. Kiểm tra student tồn tại.
         * 2. Tạo JD entity với trạng thái PENDING.
         * 3. Lưu JD vào Core Database.
         * 4. Gửi JD_ADD_REQUEST cho Dashboard.
         * 5. Gửi JD_PREPROCESSING_REQUEST cho AI Engine.
         * 6. Trả về JDResponse.
         */
        @Override
        @Transactional
        public JDResponse createJD(String studentId, CreateJDRequest request) {

                // 1. Tìm Student theo userId, nếu chưa tồn tại thì tạo mới
                Student student = studentRepository.findById(studentId)
                                .orElseGet(() -> studentRepository.save(
                                                Student.builder()
                                                                .studentId(studentId)
                                                                .build()));

                // Log thông tin request nhận được
                log.info("Received create JD request: studentId={}, title={}, rawContent={}",
                                studentId,
                                request.title(),
                                request.rawContent());

                // 2. Tạo JD entity
                JD jd = JD.builder()
                                .student(student)
                                .title(request.title())
                                .rawContent(request.rawContent())
                                .status(ProcessingStatus.PENDING)
                                .createdAt(LocalDateTime.now())
                                .updatedAt(LocalDateTime.now())
                                .build();

                // 3. Lưu JD
                JD savedJD = jdRepository.save(jd);

                log.info("Saved JD: jdId={}, rawContent={}",
                                savedJD.getJdId(),
                                savedJD.getRawContent());

                // 4. Thông báo Dashboard
                coreMessageProducer.sendJDAddEvent(
                                new JDAddRequest(
                                                savedJD.getJdId(),
                                                student.getStudentId()));

                // 5. Gửi JD sang AI Engine preprocessing
                JDPreprocessingRequest preprocessingRequest = new JDPreprocessingRequest(
                                savedJD.getJdId(),
                                savedJD.getRawContent());

                log.info("Sending JD preprocessing request: jdId={}, rawContent={}",
                                preprocessingRequest.jdId(),
                                preprocessingRequest.rawContent());

                coreMessageProducer.sendJDPreprocessingRequest(preprocessingRequest);

                // 6. Trả response
                return toResponse(savedJD);
        }

        /**
         * Xử lý kết quả preprocessing JD từ AI Engine.
         *
         * Flow:
         * 1. Tìm JD theo jdId.
         * 2. Kiểm tra kết quả preprocessing.
         * 3. Nếu thất bại:
         * - cập nhật status = FAILED.
         * - có thể xử lý errorMessage.
         * 4. Nếu thành công:
         * - cập nhật structuredContent.
         * - cập nhật status = COMPLETED.
         * 5. Cập nhật updatedAt.
         * 6. Lưu JD.
         */
        @Override
        @Transactional
        public void handlePreprocessingCompleted(JDPreprocessingResult result) {

                // 1. Tìm JD theo jdId
                JD jd = jdRepository.findById(result.jdId())
                                .orElseThrow(() -> new RuntimeException("JD not found: " + result.jdId()));

                // 2. Kiểm tra kết quả preprocessing
                if (!result.success()) {
                        jd.setStatus(ProcessingStatus.FAILED);
                        jd.setUpdatedAt(LocalDateTime.now());

                        jdRepository.save(jd);
                        return;
                }

                // 3. Cập nhật kết quả AI trả về
                jd.setJdPosition(result.jdPosition());
                jd.setStructuredContent(result.structuredContent());
                jd.setStatus(ProcessingStatus.COMPLETED);
                jd.setUpdatedAt(LocalDateTime.now());

                // 4. Lưu JD đã preprocessing
                JD savedJD = jdRepository.save(jd);

                // 5. Thông báo Dashboard cập nhật dữ liệu JD
                coreMessageProducer.sendJDAddEvent(
                                new JDAddRequest(
                                                savedJD.getJdId(),
                                                savedJD.getStudent().getStudentId()));
        }

        /**
         * Lấy danh sách JD của sinh viên.
         */
        @Override
        @Transactional(readOnly = true)
        public List<JDDetailResponse> getJDs(String studentId) {

                // 1. Kiểm tra sinh viên tồn tại
                // if (!studentRepository.existsById(studentId)) {
                // throw new RuntimeException("Student not found: " + studentId);
                // }

                // 2. Query JD theo studentId
                List<JD> jds = jdRepository.findByStudent_StudentId(studentId);

                // 3. Mapping sang JDDetailResponse
                return jds.stream()
                                .map(this::toDetailResponse)
                                .toList();
        }

        /**
         * Lấy thông tin một JD.
         */
        @Override
        @Transactional(readOnly = true)
        public JDDetailResponse getJD(UUID jdId) {

                JD jd = jdRepository.findById(jdId)
                                .orElseThrow(() -> new RuntimeException("JD not found: " + jdId));

                return toDetailResponse(jd);
        }

        /**
         * Mapping JD entity sang JDResponse.
         */
        private JDResponse toResponse(JD jd) {

                return new JDResponse(
                                jd.getJdId(),
                                jd.getStudent().getStudentId(),
                                jd.getTitle(),
                                jd.getStatus(),
                                jd.getCreatedAt(),
                                jd.getUpdatedAt());
        }

        private JDDetailResponse toDetailResponse(JD jd) {

                return new JDDetailResponse(
                                jd.getJdId(),
                                jd.getTitle(),
                                jd.getJdPosition(),
                                jd.getRawContent(),
                                jd.getStructuredContent(),
                                jd.getStatus(),
                                jd.getCreatedAt(),
                                jd.getUpdatedAt());
        }
}