package ch.no1hardy.service.user.domain;

import ch.no1hardy.service.shared.helper.StringHelper;
import ch.no1hardy.service.shared.error.NotFoundException;

public class UserNotFoundException extends NotFoundException {
    public UserNotFoundException(String id) {
        super(
                "User ('" + id + "') not found.",
                "Benutzer ('" + StringHelper.getFormattedId(id) + "') nicht gefunden."
        );
    }
}
