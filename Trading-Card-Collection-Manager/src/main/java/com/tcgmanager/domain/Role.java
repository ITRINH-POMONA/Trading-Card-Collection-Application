package com.tcgmanager.domain;

/** Account role. The catalog proxy checks it before every catalog write (FR-1, FR-15). */
public enum Role {
    COLLECTOR,
    MAINTAINER
}
