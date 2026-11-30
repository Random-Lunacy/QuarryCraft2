package com.randomlunacy.quarrycraft2;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class PluginLoadTest
{
    private ServerMock server;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void pluginLoads()
    {
        QuarryCraft2 plugin = MockBukkit.load(QuarryCraft2.class);
        assertNotNull(plugin);
        assertNotNull(QuarryCraft2.getInstance());
    }
}
