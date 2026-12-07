package com.tcgmanager.domain;

import java.util.Objects;

/** Value object for the Pendulum part of a Yu-Gi-Oh! monster. Fields may be null until validated. */
public final class PendulumProperties {
    private final Integer scale;
    private final String pendulumEffect;

    public PendulumProperties(Integer scale, String pendulumEffect) {
        this.scale = scale;
        this.pendulumEffect = pendulumEffect;
    }

    public Integer getScale() { return scale; }
    public String getPendulumEffect() { return pendulumEffect; }

    @Override public boolean equals(Object o) {
        return o instanceof PendulumProperties p && Objects.equals(scale, p.scale)
                && Objects.equals(pendulumEffect, p.pendulumEffect);
    }
    @Override public int hashCode() { return Objects.hash(scale, pendulumEffect); }
}
