package com.tk.learn.datalake;

import com.azure.core.management.AzureEnvironment;
import com.azure.core.management.Region;
import com.azure.core.management.profile.AzureProfile;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.azure.resourcemanager.AzureResourceManager;
import com.azure.resourcemanager.storage.models.PublicAccess;
import com.azure.resourcemanager.storage.models.StorageAccount;
import com.azure.resourcemanager.storage.models.StorageAccountSkuType;
import com.azure.resourcemanager.storage.models.BlobContainer;
import com.azure.core.credential.TokenCredential;
import io.avaje.config.Config;

/**
 * Provisions Azure Data Lake Storage Gen2.
 *
 * ADLS Gen2 is a standard Azure Storage account with:
 *   - Kind  = StorageV2
 *   - Hierarchical Namespace (HNS) enabled
 *
 * Operations performed:
 *  1. Authenticate via Service Principal
 *  2. Create (or reuse) a Resource Group
 *  3. Create the ADLS Gen2 Storage Account  (StorageV2 + HNS)
 *  4. Create a file-system (blob container) inside it
 *  5. Print connection info
 */
public class DataLakeProvisioner {
    private final AzureResourceManager azure;

    private final String TENANT_ID ;
    private final String SUBSCRIPTION_ID ;
    private final String CLIENT_ID ;
    private final String CLIENT_SECRET ;
    private final String RESOURCE_GROUP_NAME ;

    private final String REGION_NAME ;
    private final String STORAGE_ACCOUNT_NAME ;
    private final String FILE_SYSTEM_NAME ;
    private final String ALLOWED_SUBNET_ID ;

    public DataLakeProvisioner() {
        TENANT_ID = Config.get("azure.tenantId");
        SUBSCRIPTION_ID = Config.get("azure.subscriptionId");
        CLIENT_ID = Config.get("azure.clientId");
        CLIENT_SECRET = Config.get("azure.clientSecret");
        REGION_NAME = Config.get("azure.region");
        RESOURCE_GROUP_NAME = Config.get("azure.resourceGroupName");
        STORAGE_ACCOUNT_NAME = Config.get("azure.storageAccountName");
        FILE_SYSTEM_NAME = Config.get("azure.fileSystemName");
        ALLOWED_SUBNET_ID = Config.get("azure.allowedSubnetId");
        this.azure = buildAzureClient();

    }

    // -------------------------------------------------------------------------
    // 1.  Authenticated AzureResourceManager client
    // -------------------------------------------------------------------------
    private AzureResourceManager buildAzureClient() {
        AzureProfile profile = new AzureProfile(TENANT_ID, SUBSCRIPTION_ID, AzureEnvironment.AZURE);
        TokenCredential credential = new ClientSecretCredentialBuilder()
            .authorityHost(profile.getEnvironment().getActiveDirectoryEndpoint())
            .tenantId(TENANT_ID)
            .clientId(CLIENT_ID)
            .clientSecret(CLIENT_SECRET)
            .build();

        return AzureResourceManager
            .authenticate(credential, profile)
            .withSubscription(SUBSCRIPTION_ID);
    }

    // -------------------------------------------------------------------------
    // 2.  Resource Group
    // -------------------------------------------------------------------------
    public void ensureResourceGroup() {
        if (azure.resourceGroups().contain(RESOURCE_GROUP_NAME)) {
            System.out.println("[RG] '" + RESOURCE_GROUP_NAME + "' already exists – reusing.");
        } else {
            System.out.println("[RG] Creating '" + RESOURCE_GROUP_NAME + "' in " + REGION_NAME + " …");
            azure.resourceGroups()
                .define(RESOURCE_GROUP_NAME)
                .withRegion(REGION_NAME)
                .create();
            System.out.println("[RG] Created.");
        }
    }

    // -------------------------------------------------------------------------
    // 3.  ADLS Gen2 Storage Account
    //     define() → withRegion() → withExistingResourceGroup() → WithCreate
    //     All remaining calls (.withGeneralPurposeAccountKindV2, .withSku, …)
    //     are optional stubs on WithCreate, so order does not matter.
    // -------------------------------------------------------------------------
    public void createStorageAccount() {
        System.out.println("[Storage] Creating ADLS Gen2 account '" + STORAGE_ACCOUNT_NAME + "' …");

        var builder = azure.storageAccounts()
            .define(STORAGE_ACCOUNT_NAME)
            .withRegion(Region.fromName(REGION_NAME))
            .withExistingResourceGroup(RESOURCE_GROUP_NAME)
            // StorageV2 kind is required for Hierarchical Namespace
            .withGeneralPurposeAccountKindV2()
            // LRS is fine for dev; use STANDARD_ZRS / STANDARD_GRS in production
            .withSku(StorageAccountSkuType.STANDARD_LRS)
            // ✅ Enable Azure Data Lake Storage Gen2 (Hierarchical Namespace)
            .withHnsEnabled(true)
            // Enforce HTTPS-only traffic
            .withOnlyHttpsTraffic();

        // ── Network access ───────────────────────────────────────────────────
        // If a subnet resource-id is provided, lock the account down so that
        // only traffic originating from that VNet subnet is allowed.
        // Otherwise the account is reachable from all public networks (dev default).
        StorageAccount account;
        System.out.println("ALLOWED_SUBNET_ID = " + ALLOWED_SUBNET_ID);
        if (ALLOWED_SUBNET_ID != null && !ALLOWED_SUBNET_ID.isEmpty()) {
            System.out.println("[Storage] Restricting network access to subnet: " + ALLOWED_SUBNET_ID);
            account = builder
                .withAccessFromSelectedNetworks()           // deny all by default
                .withAccessFromNetworkSubnet(ALLOWED_SUBNET_ID)  // allow this subnet
                .create();
        } else {
            System.out.println("[Storage] ⚠️  No subnet configured – storage account is publicly accessible.");
            account = builder.withAccessFromAllNetworks().create();
        }

        System.out.println("[Storage] Account created.");
        System.out.println("  Resource-group : " + account.resourceGroupName());
        System.out.println("  Name           : " + account.name());
        System.out.println("  Kind           : " + account.kind());
        System.out.println("  SKU            : " + account.skuType());
        System.out.println("  Region         : " + account.regionName());
        System.out.println("  DFS endpoint   : https://" + account.name() + ".dfs.core.windows.net/");
        System.out.println("  Blob endpoint  : https://" + account.name() + ".blob.core.windows.net/");
    }

    // -------------------------------------------------------------------------
    // 4.  File-system (container)
    //     Fluent chain: defineContainer → withExistingStorageAccount
    //                   → withPublicAccess → create
    // -------------------------------------------------------------------------
    public void createFileSystem() {
        System.out.println("[FileSystem] Creating file-system '" + FILE_SYSTEM_NAME + "' …");

        BlobContainer container = azure.storageBlobContainers()
            .defineContainer(FILE_SYSTEM_NAME)
            .withExistingStorageAccount(RESOURCE_GROUP_NAME, STORAGE_ACCOUNT_NAME)
            .withPublicAccess(PublicAccess.NONE)   // private container
            .create();

        System.out.println("[FileSystem] '" + container.name() + "' created.");
    }

    // -------------------------------------------------------------------------
    // 5.  Provision everything in order
    // -------------------------------------------------------------------------
    public void provisionAll() {
        ensureResourceGroup();
        createStorageAccount();
        createFileSystem();
        System.out.println("\n✅  Provisioning complete.");
    }
}

