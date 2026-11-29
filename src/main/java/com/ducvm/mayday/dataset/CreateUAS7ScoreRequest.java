package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record CreateUAS7ScoreRequest(
		@JsonProperty("score_date")
		LocalDate scoreDate,

		@JsonProperty("iss7")
		String iss7,

		@JsonProperty("hss7")
		String hss7
) {}
