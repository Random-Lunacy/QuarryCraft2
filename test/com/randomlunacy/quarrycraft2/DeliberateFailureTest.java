package com.randomlunacy.quarrycraft2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Temporary: checks how CI reports a failing test. Not to be merged. */
class DeliberateFailureTest
{
    @Test
    void thisTestFailsOnPurpose()
    {
        assertEquals(1, 2, "deliberate failure to check the CI test report");
    }
}
