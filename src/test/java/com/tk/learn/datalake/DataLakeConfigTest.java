package com.tk.learn.datalake;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DataLakeConfig.
 * These tests do NOT require real Azure credentials – they validate
 * configuration defaults and overrides.
 */
public class DataLakeConfigTest {

    @Test
    public void testDefaultFileSystemName() {
        DataLakeConfig cfg = new DataLakeConfig(
            "fake-tenant",
            "fake-sub",
            "fake-client",
            "fake-secret",
            "rg-test",
            "eastus",
            "adlstest",
            "raw",
            null
        );
        assertEquals("raw", cfg.getFileSystemName());
    }

    @Test
    public void testStorageAccountNameLength() {
        String accountName = "adlstest12345";
        DataLakeConfig cfg = new DataLakeConfig(
            "t",
            "s",
            "c",
            "x",
            "rg",
            "eastus",
            accountName,
            "test",
            null
        );
        String name = cfg.getStorageAccountName();
        assertTrue(name.length() >= 3 && name.length() <= 24,
            "Account name '" + name + "' must be 3–24 characters");
        assertTrue(name.matches("[a-z0-9]+"),
            "Account name '" + name + "' must be lowercase alphanumeric");
    }

    @Test
    public void testResourceGroupNameOverride() {
        DataLakeConfig cfg = new DataLakeConfig(
            "t",
            "s",
            "c",
            "x",
            "rg-custom",
            "eastus",
            "adls",
            "test",
            null
        );
        assertEquals("rg-custom", cfg.getResourceGroupName());
    }

    @Test
    public void testSubnetIdOptional() {
        // Test without subnet
        DataLakeConfig cfg1 = new DataLakeConfig(
            "t", "s", "c", "x", "rg", "eastus", "adls", "test", null
        );
        assertNull(cfg1.getAllowedSubnetId());

        // Test with subnet
        String subnetId = "/subscriptions/sub/resourceGroups/rg/providers/Microsoft.Network/virtualNetworks/vnet/subnets/sub1";
        DataLakeConfig cfg2 = new DataLakeConfig(
            "t", "s", "c", "x", "rg", "eastus", "adls", "test", subnetId
        );
        assertEquals(subnetId, cfg2.getAllowedSubnetId());
    }
}

