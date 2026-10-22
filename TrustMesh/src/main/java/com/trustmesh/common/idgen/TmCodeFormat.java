package com.trustmesh.common.idgen;

public final class TmCodeFormat {
    public static final String PREFIX = "TM";
    public static final int DIGITS = 8;
    public static final String REGEX = "^TM-[0-9]{8}$";
    private TmCodeFormat() {}
}