package com.backroomsmod.entity;

/** An entity whose presence wears down nearby players' sanity (per second, within a radius). */
public interface SanityDrainer {
    float sanityDrain();

    double drainRadius();
}
