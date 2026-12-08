
package com.ptit.ai_engine_service.configs;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CVDiagnosisRabbitMQConfig {

    public static final String AI_CV_DIAGNOSIS_QUEUE = "ai.cv.diagnosis.queue";

    // Routing Keys riêng cho CV Diagnosis
    public static final String CV_DIAGNOSIS_REQUEST = "ai.cv_diagnosis";

    public static final String CV_DIAGNOSIS_COMPLETED = "core.cv_diagnosis.completed";

    public static final String AI_TASK_FAILED = "core.ai_task.failed";

    @Bean
    public Queue aiCvDiagnosisQueue() {
        return QueueBuilder
                .durable(AI_CV_DIAGNOSIS_QUEUE)
                .build();
    }

    @Bean
    public Binding cvDiagnosisRequestBinding(
            @Qualifier("aiCvDiagnosisQueue") Queue queue,
            @Qualifier("careerExchange") DirectExchange exchange) {

        return BindingBuilder
                .bind(queue)
                .to(exchange)
                .with(CV_DIAGNOSIS_REQUEST);
    }
}
