package io.github.pseudoquark.client;

import java.util.*;

/** Extra data on render states. The states implement Holder through a mixin. */
public final class StateKey<T> {
	public interface Holder {
		Map<StateKey<?>, Object> pseudoquark$data();
	}

	@SuppressWarnings("unchecked")
	public T get(Object state) {
		return (T) ((Holder) state).pseudoquark$data().get(this);
	}

	public void set(Object state, T value) {
		if (value == null) ((Holder) state).pseudoquark$data().remove(this);
		else ((Holder) state).pseudoquark$data().put(this, value);
	}
}
