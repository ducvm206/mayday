package com.ducvm.mayday.config;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

public class MutableClock extends Clock {

	private Instant currentInstant;
	private final ZoneId zone;

	public MutableClock(Instant initialInstant, ZoneId zone) {
		this.currentInstant = initialInstant;
		this.zone = zone;
	}

	@Override
	public synchronized Instant instant() {
		return currentInstant;
	}

	public synchronized void advance(Duration duration) {
		currentInstant = currentInstant.plus(duration);
	}

	public synchronized void reset() {
		currentInstant = Instant.now();
	}

	@Override
	public ZoneId getZone() {
		return zone;
	}

	@Override
	public Clock withZone(ZoneId zone) {
		return new MutableClock(instant(), zone);
	}
}
