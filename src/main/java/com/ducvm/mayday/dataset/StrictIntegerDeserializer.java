package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.JsonMappingException;
import java.io.IOException;

/** Accept only JSON integer tokens; Jackson's normal scalar coercion is too permissive for API validation. */
public class StrictIntegerDeserializer extends JsonDeserializer<Integer> {
	@Override
	public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
		JsonNode node = parser.getCodec().readTree(parser);
		if (!node.isIntegralNumber() || !node.canConvertToInt()) {
			throw JsonMappingException.from(parser, "Expected an integer JSON number");
		}
		return node.intValue();
	}
}
