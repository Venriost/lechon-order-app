package com.lechon.ordering.entity;

import jakarta.persistence.*;

/** One admin-editable number, stored by name. New settings need no new table. */
@Entity
@Table(name = "app_settings")
public class AppSetting extends BaseEntity {
    public static final String MAX_ADVANCE_MONTHS = "MAX_ADVANCE_MONTHS";

    @Column(name = "setting_key", nullable = false, unique = true, length = 60)
    private String name;

    @Column(name = "int_value", nullable = false)
    private int intValue;

    public AppSetting() {}
    public AppSetting(String name, int intValue) { this.name = name; this.intValue = intValue; }

    public String getName() { return name; }
    public int getIntValue() { return intValue; }
    public void setIntValue(int intValue) { this.intValue = intValue; }
}
