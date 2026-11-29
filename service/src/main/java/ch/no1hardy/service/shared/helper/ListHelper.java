package ch.no1hardy.service.shared.helper;

import java.util.ArrayList;
import java.util.List;

public abstract class ListHelper {
    public static <T> List<T> remove(List<T> list, T item) {
        List<T> items = new ArrayList<>(list);
        items.remove(item);
        return items;
    }

    public static <T> List<T> add(List<T> list, T item) {
        List<T> items = new ArrayList<>(list);
        items.add(item);
        return items;
    }
}
