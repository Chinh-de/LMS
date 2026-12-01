package com.lms.assessment;

import com.lms.assessment.application.port.QuestionRepository;
import com.lms.assessment.application.usecase.QuestionBankUseCases;
import com.lms.course.contracts.CourseMembershipQuery;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class AssessmentConfig {

    @Bean
    QuestionBankUseCases questionBankUseCases(QuestionRepository questions,
                                              CourseMembershipQuery memberships) {
        return new QuestionBankUseCases(questions, memberships);
    }
}
