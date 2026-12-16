package com.smartintern.student.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class InitialsTest {
    @Test
    public void initials() {
        assertEquals("DS", Ui.initials("Demo Supervisor"));
        assertEquals("AN", Ui.initials("anna"));
        assertEquals("", Ui.initials("  "));
    }
}
