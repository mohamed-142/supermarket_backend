package com.supermarket.common.util;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;

import java.io.IOException;

/**
 * Reads a text field without surrounding spaces, and a blank one as absent, so an optional name
 * left empty is stored as "no name" and " Dairy" and "Dairy" count as the same name.
 */
public class TrimToNullDeserializer extends StdScalarDeserializer<String> {

    public TrimToNullDeserializer() {
        super(String.class);
    }

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = StringDeserializer.instance.deserialize(parser, context);
        return value == null || value.isBlank() ? null : value.strip();
    }
}
