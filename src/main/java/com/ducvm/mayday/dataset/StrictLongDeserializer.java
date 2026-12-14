package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;

/** Accept only integral JSON number tokens, without string or decimal coercion. */
public class StrictLongDeserializer extends JsonDeserializer<Long> {
	@Override
	public Long deserialize(JsonParser parser, DeserializationContext context) throws IOException {
		JsonNode node = parser.getCodec().readTree(parser);
		if (!node.isIntegralNumber() || !node.canConvertToLong()) {
			throw JsonMappingException.from(parser, "Expected an integer JSON number");
		}
		return node.longValue();
	}
}
