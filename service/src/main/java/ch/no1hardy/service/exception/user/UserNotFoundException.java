package ch.no1hardy.service.exception.user;

import ch.no1hardy.service.shared.helper.StringHelper;
import ch.no1hardy.service.shared.error.NotFoundException;
import jakarta.validation.constraints.NotNull;

public class UserNotFoundException extends NotFoundException {
    public UserNotFoundException(@NotNull String id) {
        super(
                "User ('" + id + "') not found.",
                "Benutzer ('" + StringHelper.getFormattedId(id) + "') nicht gefunden."
        );
    }
}
