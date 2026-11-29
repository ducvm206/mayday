package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record UAS7ScoreResponse(
		@JsonProperty("score_id")
		Long scoreId,

		@JsonProperty("patient_id")
		Long patientId,

		@JsonProperty("score_date")
		LocalDate scoreDate,

		@JsonProperty("iss7")
		Short iss7,

		@JsonProperty("hss7")
		Short hss7,

		@JsonProperty("daily_score")
		Short dailyScore
) {}
