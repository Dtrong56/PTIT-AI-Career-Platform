package com.ptit.ai_engine_service.service.interview;

import com.ptit.ai_engine_service.dto.enums.AnswerStatus;
import com.ptit.ai_engine_service.dto.request.InterviewEvaluationItem;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Tính điểm phỏng vấn (BC 3.4.4, 3.4.6).
 *
 * Báo cáo gọi là ScoreCalculator; đặt tên InterviewScoreCalculator
 * để không lẫn với MatchScoreCalculator (checklist 6.3).
 */
@Service
public class InterviewScoreCalculator {

    /**
     * Điểm một câu: S = S_technical + S_structure + S_clarity (tối đa 10).
     */
    public double calculateAnswerScore(
            double technicalScore,
            double structureScore,
            double clarityScore) {

        validateScore(technicalScore, RubricProvider.MAX_TECHNICAL, "technicalScore");
        validateScore(structureScore, RubricProvider.MAX_STRUCTURE, "structureScore");
        validateScore(clarityScore, RubricProvider.MAX_CLARITY, "clarityScore");

        return round(technicalScore + structureScore + clarityScore);
    }

    /**
     * Điểm phiên: Interview Score = (S1 + ... + Sn) / n.
     *
     * n là tổng số câu hỏi của phiên; câu không được chấm
     * (SKIPPED, STT_FAILED, EVALUATION_FAILED) tính 0 điểm (checklist 6.1 #11, #15).
     */
    public ReportScores calculateReportScores(List<InterviewEvaluationItem> evaluations) {

        if (evaluations == null || evaluations.isEmpty()) {
            throw new IllegalArgumentException("Interview has no questions.");
        }

        double total = 0;
        double technical = 0;
        double structure = 0;
        double clarity = 0;

        for (InterviewEvaluationItem item : evaluations) {
            if (item.answerStatus() != AnswerStatus.EVALUATED) {
                continue;
            }

            total += valueOrZero(item.totalScore());
            technical += valueOrZero(item.technicalScore());
            structure += valueOrZero(item.structureScore());
            clarity += valueOrZero(item.clarityScore());
        }

        int n = evaluations.size();

        return new ReportScores(
                round(total / n),
                round(technical / n),
                round(structure / n),
                round(clarity / n));
    }

    private void validateScore(double score, double max, String fieldName) {
        if (Double.isNaN(score)
                || Double.isInfinite(score)
                || score < 0.0
                || score > max) {

            throw new IllegalArgumentException(
                    fieldName + " must be between 0 and " + max);
        }
    }

    private double valueOrZero(Double value) {
        return value == null ? 0.0 : value;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public record ReportScores(
            double interviewScore,
            double avgTechnicalScore,
            double avgStructureScore,
            double avgClarityScore) {
    }
}
