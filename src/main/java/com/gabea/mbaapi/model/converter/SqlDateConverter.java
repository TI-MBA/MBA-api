package com.gabea.mbaapi.model.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Date;

/**
 * Maps a {@code java.util.Date} attribute to a SQL {@code date} column while keeping a plain
 * {@code java.util.Date} in Java, so JSON stays "yyyy-MM-ddT00:00:00.000+00:00" as before.
 */
@Converter
public class SqlDateConverter implements AttributeConverter<Date, java.sql.Date> {

    @Override
    public java.sql.Date convertToDatabaseColumn(Date attribute) {
        return attribute == null ? null : new java.sql.Date(attribute.getTime());
    }

    @Override
    public Date convertToEntityAttribute(java.sql.Date dbData) {
        return dbData == null ? null : new Date(dbData.getTime());
    }
}
