
package com.ducvm.mayday.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;


import lombok.Getter;
import lombok.AllArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

@Getter
@AllArgsConstructor
public enum Sex {
	MALE("male", "Nam"),
	FEMALE("female", "Nu"),
	OTHER("other", null);

	private final String apiValue;
	private final String databaseValue;

	public static Optional<Sex> fromValue(String value) {
		if (value == null) {
			return Optional.empty();
		}

		return Arrays.stream(values())
				.filter(sex ->
						sex.apiValue.equalsIgnoreCase(value.trim())
								|| (sex.databaseValue != null
								&& sex.databaseValue.equalsIgnoreCase(value.trim()))
				)
				.findFirst();
	}
}



