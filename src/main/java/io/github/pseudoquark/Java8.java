package io.github.pseudoquark;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/** What the game's Java 8 has no short way for. Collections made here cannot be changed; except for {@link #toList} they take no null. */
public final class Java8 {
	private Java8() {}

	@SafeVarargs
	public static <T> List<T> list(T... of) {
		List<T> out = new ArrayList<>(of.length);
		for (T t : of) out.add(Objects.requireNonNull(t));
		return Collections.unmodifiableList(out);
	}

	public static <T> List<T> copy(Collection<? extends T> of) {
		List<T> out = new ArrayList<>(of);
		out.forEach(Objects::requireNonNull);
		return Collections.unmodifiableList(out);
	}

	public static <T> Collector<T, ?, List<T>> toList() {
		return Collectors.collectingAndThen(Collectors.toCollection(ArrayList::new), Collections::unmodifiableList);
	}

	/** Keeps the order; every key may be there once. */
	@SafeVarargs
	public static <K, V> Map<K, V> map(Map.Entry<? extends K, ? extends V>... of) {
		Map<K, V> out = new LinkedHashMap<>();
		for (Map.Entry<? extends K, ? extends V> e : of) if (out.put(e.getKey(), e.getValue()) != null) throw new IllegalArgumentException("twice: " + e.getKey());
		return Collections.unmodifiableMap(out);
	}

	public static <K, V> Map.Entry<K, V> entry(K key, V value) {
		return new AbstractMap.SimpleImmutableEntry<>(Objects.requireNonNull(key), Objects.requireNonNull(value));
	}

	public static boolean blank(String s) {
		return s.codePoints().allMatch(Character::isWhitespace);
	}

	public static String read(Path file) throws IOException {
		return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
	}

	public static void write(Path file, String text) throws IOException {
		Files.write(file, text.getBytes(StandardCharsets.UTF_8));
	}
}
