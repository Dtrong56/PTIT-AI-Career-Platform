package com.ptit.ai_engine_service.service.interview;

import com.ptit.ai_engine_service.dto.enums.QuestionType;
import org.springframework.stereotype.Component;

/**
 * Rubric đánh giá câu trả lời phỏng vấn (BC 3.4.4, Bảng 3.1), thang 10.
 *
 * - Technical Accuracy: tối đa 4
 * - STAR Structure: tối đa 3
 * - Clarity & Relevant Keywords: tối đa 3
 *
 * Câu kỹ thuật / kiến thức nền không phù hợp STAR: tiêu chí cấu trúc
 * chấm tính logic và trình tự giải thích.
 */
@Component
public class RubricProvider {

    public static final double MAX_TECHNICAL = 4.0;
    public static final double MAX_STRUCTURE = 3.0;
    public static final double MAX_CLARITY = 3.0;

    public Rubric getRubric(QuestionType questionType) {

        boolean usesStar = questionType == QuestionType.SITUATIONAL
                || questionType == QuestionType.BEHAVIORAL;

        String structureGuideline = usesStar
                ? "Evaluate how well the answer follows STAR: Situation, Task, Action, Result. "
                        + "Missing components reduce the score."
                : "This is a technical question, so do NOT require STAR. Evaluate the logic "
                        + "and the order of the explanation instead.";

        return new Rubric(
                MAX_TECHNICAL,
                MAX_STRUCTURE,
                MAX_CLARITY,
                usesStar,
                structureGuideline);
    }

    public record Rubric(
            double maxTechnical,
            double maxStructure,
            double maxClarity,
            boolean usesStar,
            String structureGuideline) {

        /**
         * Mô tả rubric để đưa vào prompt.
         */
        public String toPromptText() {
            return """
                    - technical_correctness (0 to %s): accuracy of technical knowledge and \
                    soundness of the approach.
                    - star_structure (0 to %s): %s
                    - clarity (0 to %s): clear, coherent answer using terminology and keywords \
                    relevant to the question and the job description.
                    """.formatted(
                    maxTechnical,
                    maxStructure,
                    structureGuideline,
                    maxClarity);
        }
    }
}
