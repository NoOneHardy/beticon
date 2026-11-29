package ch.no1hardy.service.shared.helper;

import jakarta.validation.constraints.NotNull;

public abstract class StringHelper {
    public static String getFormattedId(@NotNull String id) {
        return id.length() > 7 ? id.substring(id.length() - 7) : id;
    }
}
