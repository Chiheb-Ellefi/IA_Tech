package com.iatechnology.platform.security;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores the CIN encrypted (AES-GCM) in the database and decrypts it when the entity is loaded. */
@Converter
public class CinAttributeConverter implements AttributeConverter<String, String> {

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return CinCrypto.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        return CinCrypto.decrypt(dbData);
    }
}
