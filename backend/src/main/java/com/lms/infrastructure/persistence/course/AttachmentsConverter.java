package com.lms.infrastructure.persistence.course;

import com.lms.domain.course.Attachment;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@Converter
class AttachmentsConverter implements AttributeConverter<List<Attachment>, String> {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(List<Attachment> attachments) {
        return JSON.writeValueAsString(attachments);
    }

    @Override
    public List<Attachment> convertToEntityAttribute(String json) {
        return JSON.readValue(json, new TypeReference<>() {
        });
    }
}
