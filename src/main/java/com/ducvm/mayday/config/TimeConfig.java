package com.ducvm.mayday.config;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class TimeConfig {

	@Bean
	@Profile("test")
	public MutableClock mutableClock() {
		return new MutableClock(Instant.now(), ZoneOffset.UTC);
	}

	@Bean
	@Profile("!test")
	public Clock systemClock() {
		return Clock.systemUTC();
	}
}