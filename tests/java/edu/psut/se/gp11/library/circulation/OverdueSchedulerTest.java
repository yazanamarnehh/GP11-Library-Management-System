package edu.psut.se.gp11.library.circulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;
import org.springframework.scheduling.config.CronTask;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/** Component test: when the overdue check runs (FR-18). The check itself is in ReturnIntegrationTest. */
@SpringJUnitConfig(OverdueSchedulerTest.Config.class)
class OverdueSchedulerTest {

    @EnableScheduling
    @Import(OverdueScheduler.class)
    static class Config {
    }

    @MockitoBean
    private LoanService loanService;
    @Autowired
    private ScheduledAnnotationBeanPostProcessor scheduledTasks;
    @Autowired
    private ConfigurableApplicationContext context;

    @Test
    void runsEveryDayAtFivePastMidnight() {
        assertThat(scheduledTasks.getScheduledTasks()).singleElement()
                .satisfies(task -> assertThat(((CronTask) task.getTask()).getExpression()).isEqualTo("0 5 0 * * *"));
    }

    @Test
    void runsWhenTheApplicationHasStarted() {
        context.publishEvent(new ApplicationReadyEvent(new SpringApplication(), new String[0], context, null));

        verify(loanService).markOverdueLoans();
    }
}
