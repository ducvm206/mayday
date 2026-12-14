package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GetRolesResult(
		Long id,
		String name,
		String description,
		@JsonProperty("parent_role_id") Long parentRoleId
) {}
