package com.randomlunacy.quarrycraft2.guide;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AdventureSupportTest
{
    @Test
    void theTestServerIsPaperSoIconsAreAvailable()
    {
        assertTrue(AdventureSupport.available());
    }
}
