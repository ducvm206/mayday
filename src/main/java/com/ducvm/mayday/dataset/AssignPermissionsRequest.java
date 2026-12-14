package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.List;

public record AssignPermissionsRequest(
		@JsonProperty("role_id") @JsonDeserialize(using = StrictLongDeserializer.class) Long roleId,
		@JsonDeserialize(contentUsing = StrictLongDeserializer.class)
		List<Long> permissions
) {}
