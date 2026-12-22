package com.nyx.spatial

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectConfigurationTest {
    @Test
    fun applicationIdUsesTheNyxSpatialNamespace() {
        assertEquals("com.nyx.spatial", BuildConfig.APPLICATION_ID)
    }
}
