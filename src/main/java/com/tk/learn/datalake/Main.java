package com.tk.learn.datalake;

import io.avaje.config.Config;

/**
 * Entry point.
 *
 * Required environment variables:
 *   AZURE_TENANT_ID          – AAD tenant
 *   AZURE_SUBSCRIPTION_ID    – Subscription to deploy into
 *   AZURE_CLIENT_ID          – Service-principal app-id
 *   AZURE_CLIENT_SECRET      – Service-principal secret
 *
 * Optional environment variables (defaults shown):
 *   AZURE_RESOURCE_GROUP     – rg-datalake-demo
 *   AZURE_REGION             – eastus
 *   ADLS_ACCOUNT_NAME        – adlsdemo<timestamp>
 *   ADLS_FILESYSTEM_NAME     – raw
 *   ADLS_ALLOWED_SUBNET_ID   – (not set, public access)
 *
 * Run:
 *   AZURE_TENANT_ID=xxx AZURE_SUBSCRIPTION_ID=yyy \
 *   AZURE_CLIENT_ID=zzz AZURE_CLIENT_SECRET=sss  \
 *   ./gradlew run
 */
public class Main {
    public static void main(String[] args) {
        System.out.println("=== Azure Data Lake Storage Gen2 Provisioner ===");
        System.out.println("Subscription : " + Config.get("azure.subscriptionId"));
        System.out.println("Region       : " + Config.get("azure.region"));
        System.out.println("Account      : " + Config.get("azure.storageAccountName"));
        System.out.println("================================================\n");

        new DataLakeProvisioner().provisionAll();
    }
}

