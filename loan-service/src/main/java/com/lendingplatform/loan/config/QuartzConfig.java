package com.lendingplatform.loan.config;

import com.lendingplatform.loan.scheduler.DueDateReminderJob;
import com.lendingplatform.loan.scheduler.OverdueSweepJob;
import com.lendingplatform.loan.scheduler.PostDisbursementFeeSweepJob;
import com.lendingplatform.loan.scheduler.SweepHealthCheckJob;
import com.lendingplatform.loan.scheduler.WriteOffSweepJob;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.springframework.boot.autoconfigure.quartz.SchedulerFactoryBeanCustomizer;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.CronTriggerFactoryBean;
import org.springframework.scheduling.quartz.JobDetailFactoryBean;

@Configuration
public class QuartzConfig {

    @Bean
    public SchedulerFactoryBeanCustomizer schedulerFactoryBeanCustomizer(ApplicationContext applicationContext) {
        return factory -> {
            AutowiringSpringBeanJobFactory jobFactory = new AutowiringSpringBeanJobFactory();
            jobFactory.setApplicationContext(applicationContext);
            factory.setJobFactory(jobFactory);
        };
    }

    @Bean
    public JobDetailFactoryBean overdueSweepJobDetail() {
        return jobDetail(OverdueSweepJob.class, "overdueSweepJob");
    }

    @Bean
    public Trigger overdueSweepTrigger(JobDetail overdueSweepJobDetail) throws Exception {
        return cronTrigger(overdueSweepJobDetail, "0 0 1 * * ?", "overdueSweepTrigger");
    }

    @Bean
    public JobDetailFactoryBean writeOffSweepJobDetail() {
        return jobDetail(WriteOffSweepJob.class, "writeOffSweepJob");
    }

    @Bean
    public Trigger writeOffSweepTrigger(JobDetail writeOffSweepJobDetail) throws Exception {
        return cronTrigger(writeOffSweepJobDetail, "0 0 2 * * ?", "writeOffSweepTrigger");
    }

    @Bean
    public JobDetailFactoryBean dueDateReminderJobDetail() {
        return jobDetail(DueDateReminderJob.class, "dueDateReminderJob");
    }

    @Bean
    public Trigger dueDateReminderTrigger(JobDetail dueDateReminderJobDetail) throws Exception {
        return cronTrigger(dueDateReminderJobDetail, "0 0 8 * * ?", "dueDateReminderTrigger");
    }

    @Bean
    public JobDetailFactoryBean postDisbursementFeeSweepJobDetail() {
        return jobDetail(PostDisbursementFeeSweepJob.class, "postDisbursementFeeSweepJob");
    }

    @Bean
    public Trigger postDisbursementFeeSweepTrigger(JobDetail postDisbursementFeeSweepJobDetail) throws Exception {
        return cronTrigger(postDisbursementFeeSweepJobDetail, "0 0 3 * * ?", "postDisbursementFeeSweepTrigger");
    }

    @Bean
    public JobDetailFactoryBean sweepHealthCheckJobDetail() {
        return jobDetail(SweepHealthCheckJob.class, "sweepHealthCheckJob");
    }

    @Bean
    public Trigger sweepHealthCheckTrigger(JobDetail sweepHealthCheckJobDetail) throws Exception {
        return cronTrigger(sweepHealthCheckJobDetail, "0 0 * * * ?", "sweepHealthCheckTrigger");
    }

    private JobDetailFactoryBean jobDetail(Class<? extends org.quartz.Job> jobClass, String name) {
        JobDetailFactoryBean factoryBean = new JobDetailFactoryBean();
        factoryBean.setJobClass(jobClass);
        factoryBean.setName(name);
        factoryBean.setDurability(true);
        return factoryBean;
    }

    private Trigger cronTrigger(JobDetail jobDetail, String cronExpression, String name) throws Exception {
        CronTriggerFactoryBean factoryBean = new CronTriggerFactoryBean();
        factoryBean.setJobDetail(jobDetail);
        factoryBean.setCronExpression(cronExpression);
        factoryBean.setName(name);
        factoryBean.afterPropertiesSet();
        return factoryBean.getObject();
    }
}
