package com.ducvm.mayday.dataset;

public record LoginResult(

		String token,

		String refreshToken,

		Long userId,

		String fullName,

		String phone,

		Long roleId

) {
}
