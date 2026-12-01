package ch.no1hardy.service.user.domain;

abstract class LengthCheck {
    static void run(int min, int max, String value, String name, String displayName) {
        if (value.length() < min) throw new UserValidationException(
                name + " must be at least " + min + " characters long",
                displayName + " muss mindestens " + min + " Zeichen lang sein."
        );

        if (value.length() > max) throw new UserValidationException(
                name + " can only contain " + max + " characters",
                displayName + " darf maximal " + max + " Zeichen enthalten."
        );
    }
}
