package com.proyecto.dto;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import org.springframework.data.domain.Page;
import java.io.IOException;
import java.util.LinkedHashMap;


public class DatosRespuestaSerializer extends JsonSerializer<Object> {
    @Override
    public void serialize(Object value, JsonGenerator generator, SerializerProvider provider) throws IOException {
        if (value instanceof Page<?> page) {
            var dto = new LinkedHashMap<String,Object>();
            dto.put("content", page.getContent());
            dto.put("number", page.getNumber());
            dto.put("size", page.getSize());
            dto.put("totalElements", page.getTotalElements());
            dto.put("totalPages", page.getTotalPages());
            dto.put("numberOfElements", page.getNumberOfElements());
            dto.put("first", page.isFirst());
            dto.put("last", page.isLast());
            dto.put("empty", page.isEmpty());
            provider.defaultSerializeValue(dto, generator);
        } else {
            provider.defaultSerializeValue(value, generator);
        }
    }
}
