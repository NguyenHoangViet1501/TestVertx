package com.backend.ecommerce.dto.response;

import io.vertx.core.json.JsonObject;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ApiResponse<T> {

    @Builder.Default
    int code = 1000;

    @Builder.Default
    Boolean success = Boolean.TRUE;

    String message;
    T result;
    List<String> errors;

    /**
     * Convert to Vert.x JsonObject for HTTP response
     */
    public JsonObject toJson() {
        JsonObject json = new JsonObject()
                .put("code", code)
                .put("success", success);

        if (message != null)
            json.put("message", message);
        if (result != null)
            json.put("result", JsonObject.mapFrom(result));
        if (errors != null)
            json.put("errors", errors);

        return json;
    }
}
