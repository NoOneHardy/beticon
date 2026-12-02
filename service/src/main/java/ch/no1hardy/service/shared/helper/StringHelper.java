package ch.no1hardy.service.shared.helper;

public abstract class StringHelper {
    public static String getFormattedId(String id) {
        return id.length() > 7 ? id.substring(id.length() - 7) : id;
    }
}
