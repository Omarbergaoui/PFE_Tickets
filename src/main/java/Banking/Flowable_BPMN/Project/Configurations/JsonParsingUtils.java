package Banking.Flowable_BPMN.Project.Configurations;


import Banking.Flowable_BPMN.Project.Exception.DataParsingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class JsonParsingUtils {

    private final ObjectMapper objectMapper;

    public Map<String, Object> toMap(Object value, String fieldName) {
        return parse(value, fieldName, new TypeReference<Map<String, Object>>() {}, new HashMap<>());
    }

    public List<Map<String, Object>> toListOfMaps(Object value, String fieldName) {
        return parse(value, fieldName, new TypeReference<List<Map<String, Object>>>() {}, new ArrayList<>());
    }


    public String toStringSafe(Object value) {
        return value != null ? value.toString() : "";
    }

    @SuppressWarnings("unchecked")
    public <T> T parse(Object value, String fieldName, TypeReference<T> typeRef, T fallback) {
        try {
            if (value == null)             return fallback;
            if (value instanceof String s) return s.isBlank()
                    ? fallback
                    : objectMapper.readValue(s, typeRef);
            if (typeRef.getType().getTypeName().startsWith("java.util.Map")
                    && value instanceof Map<?, ?>) return (T) value;
            if (typeRef.getType().getTypeName().startsWith("java.util.List")
                    && value instanceof List<?>) return (T) value;
            return fallback;
        } catch (Exception e) {
            throw new DataParsingException(fieldName, e);
        }
    }
}