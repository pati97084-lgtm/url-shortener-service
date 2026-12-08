package io.github.pati97084.shortener.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Runs the nightly click retention job; disable on all but one instance if scaled out. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "shortener.retention", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
