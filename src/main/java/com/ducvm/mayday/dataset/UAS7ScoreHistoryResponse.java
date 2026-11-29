package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record UAS7ScoreHistoryResponse(
		@JsonProperty("scores")
		List<UAS7ScoreResponse> scores
) {}
