package com.taivs.socialmedia.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Async thread pool configuration.
 *
 * Replaces Spring's default SimpleAsyncTaskExecutor (which spawns a new OS thread
 * on every @Async call) with a bounded, queued thread pool so the application can
 * absorb bursty async work (email sends, notification dispatches, feed caching)
 * without exhausting OS threads or causing OOM under load.
 *
 * Pool sizing rationale for a social-media workload (CPU-bound mix ~30%, I/O-bound ~70%):
 *   core  =  (CPU cores) * 2          → keeps threads warm, handles steady-state
 *   max   =  core * 5                 → absorbs short spikes
 *   queue = 500                       → buffer between acceptance and execution;
 *                                        CallerRunsPolicy kicks in beyond this
 *
 * Graceful shutdown: waits up to 30 s for in-flight tasks before forcing stop,
 * avoiding notification loss on rolling restart / SIGTERM.
 */
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    @Bean(name = "taskExecutor")
    public ThreadPoolTaskExecutor taskExecutor() {
        int cpuCores = Runtime.getRuntime().availableProcessors();

        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(cpuCores * 2);
        executor.setMaxPoolSize(cpuCores * 10);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("async-exec-");

        // CallerRunsPolicy: when queue is full, the calling thread executes the task
        // instead of throwing RejectedExecutionException — provides natural back-pressure.
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());

        executor.setKeepAliveSeconds(60);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }

    /** Default executor used by @Async methods that don't specify a qualifier. */
    @Override
    public Executor getAsyncExecutor() {
        return taskExecutor();
    }
}
