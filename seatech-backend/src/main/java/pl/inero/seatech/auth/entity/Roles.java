package pl.inero.seatech.auth.entity;

public class Roles {
    public static final String ROLE_PREFIX = "ROLE_";
    public static final String ADMIN = "ADMIN";
    public static final String SHIPPING_AGENT = "SHIPPING_AGENT";
    public static final String SHIP_ADMIN = "SHIP_ADMIN";
    public static final String PORT_COORDINATOR = "PORT_COORDINATOR";
    public static final String PORT_CONTROLLER = "PORT_CONTROLLER";
    public static final String VIEWER = "VIEW_ONLY";
    public static final String ROLE_ADMIN = ROLE_PREFIX + ADMIN;
    public static final String ROLE_SHIPPING_AGENT = ROLE_PREFIX + SHIPPING_AGENT;
    public static final String ROLE_SHIP_ADMIN = ROLE_PREFIX + SHIP_ADMIN;
    public static final String ROLE_PORT_COORDINATOR = ROLE_PREFIX + PORT_COORDINATOR;
    public static final String ROLE_PORT_CONTROLLER = ROLE_PREFIX + PORT_CONTROLLER;
    public static final String ROLE_VIEWER = ROLE_PREFIX + VIEWER;
}
