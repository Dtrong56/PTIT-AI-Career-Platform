package com.ptit.ai_engine_service.service.interview;

import com.ptit.ai_engine_service.dto.enums.AnswerStatus;
import com.ptit.ai_engine_service.dto.enums.QuestionType;
import com.ptit.ai_engine_service.dto.request.InterviewEvaluationItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InterviewScoreCalculatorTest {

    private final InterviewScoreCalculator calculator = new InterviewScoreCalculator();

    @Test
    void answerScoreIsSumOfThreeCriteria() {
        assertEquals(7.5, calculator.calculateAnswerScore(3.5, 2.0, 2.0));
        assertEquals(10.0, calculator.calculateAnswerScore(4.0, 3.0, 3.0));
    }

    @Test
    void answerScoreOutOfRangeThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateAnswerScore(4.5, 2.0, 2.0));
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateAnswerScore(3.0, 3.5, 2.0));
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateAnswerScore(3.0, 2.0, -1.0));
    }

    @Test
    void skippedAndFailedQuestionsCountAsZeroAndStayInDenominator() {
        // 5 câu: 3 câu được chấm (8, 6, 7), 1 câu bỏ qua, 1 câu chấm lỗi -> (8 + 6 + 7) / 5 = 4.2
        List<InterviewEvaluationItem> evaluations = List.of(
                evaluated(3.0, 2.5, 2.5, 8.0),
                evaluated(2.0, 2.0, 2.0, 6.0),
                evaluated(3.0, 2.0, 2.0, 7.0),
                notEvaluated(AnswerStatus.SKIPPED),
                notEvaluated(AnswerStatus.EVALUATION_FAILED));

        InterviewScoreCalculator.ReportScores scores = calculator.calculateReportScores(evaluations);

        assertEquals(4.2, scores.interviewScore());
        assertEquals(1.6, scores.avgTechnicalScore());
        assertEquals(1.3, scores.avgStructureScore());
        assertEquals(1.3, scores.avgClarityScore());
    }

    @Test
    void emptySessionThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateReportScores(List.of()));
    }

    private InterviewEvaluationItem evaluated(double technical, double structure, double clarity, double total) {
        return new InterviewEvaluationItem(
                UUID.randomUUID(), 1, "question", QuestionType.TECHNICAL, "Java",
                AnswerStatus.EVALUATED, "answer",
                technical, structure, clarity, total,
                List.of(), List.of(), "suggested");
    }

    private InterviewEvaluationItem notEvaluated(AnswerStatus status) {
        return new InterviewEvaluationItem(
                UUID.randomUUID(), 1, "question", QuestionType.TECHNICAL, "Java",
                status, null,
                null, null, null, null,
                List.of(), List.of(), null);
    }
}
