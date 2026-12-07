
package com.ptit.core_platform_service.config;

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



    public static final String CORE_CV_DIAGNOSIS_RESULT_QUEUE = "core.cv.diagnosis.result.queue";

    public static final String CORE_AI_TASK_FAILED_QUEUE = "core.ai.task.failed.queue";

    // ROUTING KEYS
    public static final String CV_DIAGNOSIS_REQUEST = "ai.cv_diagnosis";

    public static final String CV_DIAGNOSIS_COMPLETED = "core.cv_diagnosis.completed";

    public static final String AI_TASK_FAILED = "core.ai_task.failed";



    @Bean
    public Queue coreCvDiagnosisResultQueue() {
        return QueueBuilder
                .durable(CORE_CV_DIAGNOSIS_RESULT_QUEUE)
                .build();
    }

    @Bean
    public Queue coreAiTaskFailedQueue() {
        return QueueBuilder
                .durable(CORE_AI_TASK_FAILED_QUEUE)
                .build();
    }



    // AI ENGINE -> CORE: SUCCESS
    @Bean
    public Binding cvDiagnosisCompletedBinding(
            @Qualifier("coreCvDiagnosisResultQueue") Queue queue,
            @Qualifier("careerExchange") DirectExchange exchange) {

        return BindingBuilder
                .bind(queue)
                .to(exchange)
                .with(CV_DIAGNOSIS_COMPLETED);
    }

    // AI ENGINE -> CORE: FAILURE
    @Bean
    public Binding aiTaskFailedBinding(
            @Qualifier("coreAiTaskFailedQueue") Queue queue,
            @Qualifier("careerExchange") DirectExchange exchange) {

        return BindingBuilder
                .bind(queue)
                .to(exchange)
                .with(AI_TASK_FAILED);
    }
}
