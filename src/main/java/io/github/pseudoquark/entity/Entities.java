package io.github.pseudoquark.entity;

import net.minecraft.world.entity.Entity;

/** Small questions this version has no method for. */
public final class Entities {
	private Entities() {}

	public static Entity first(Entity vehicle) {
		return vehicle.getPassengers().isEmpty() ? null : vehicle.getPassengers().get(0);
	}
}
