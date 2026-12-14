
package com.ducvm.mayday.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;

import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.type.LogicalType;

@Configuration
public class JacksonConfig {

	@Bean
	public JsonMapperBuilderCustomizer strictStringDeserialization() {
		return builder -> builder.withCoercionConfig(
				LogicalType.Textual,
				config -> {
					config.setCoercion(
							CoercionInputShape.Integer,
							CoercionAction.Fail
					);

					config.setCoercion(
							CoercionInputShape.Float,
							CoercionAction.Fail
					);

					config.setCoercion(
							CoercionInputShape.Boolean,
							CoercionAction.Fail
					);

					config.setCoercion(
							CoercionInputShape.Array,
							CoercionAction.Fail
					);

					config.setCoercion(
							CoercionInputShape.Object,
							CoercionAction.Fail
					);

					config.setCoercion(
							CoercionInputShape.EmptyArray,
							CoercionAction.Fail
					);

					config.setCoercion(
							CoercionInputShape.EmptyObject,
							CoercionAction.Fail
					);
				}
		);
	}
}

