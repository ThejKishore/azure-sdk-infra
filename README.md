# Azure Data Lake Storage Gen2 SDK - Java Application

This is a Java application that provisions **Azure Data Lake Storage Gen2 (ADLS Gen2)** resources programmatically using the Azure Resource Manager SDK.

## Overview

ADLS Gen2 is a standard Azure Storage account with:
- **Kind** = StorageV2
- **Hierarchical Namespace (HNS)** enabled
- Optional VNet/subnet network restrictions

This application automates the provisioning of:
1. Resource Group
2. ADLS Gen2 Storage Account (with Hierarchical Namespace)
3. Blob Container (File-system)

---

## Prerequisites

- **Java 21+**
- **Gradle 9.2+** (included via wrapper)
- **Azure CLI** installed (for credential setup)
- **Azure Subscription** with appropriate permissions

---

## Getting Started with Azure Service Principal

### Step 1: Get Your Current Subscription & Tenant ID

```bash
az account show
```

**Output:**
```json
{
  "id": "12345678-1234-1234-1234-123456789012",        # ← Copy this (SUBSCRIPTION_ID)
  "tenantId": "1c4a7aa0-986f-4a06-97fc-7ed0b290ca60",  # ← Copy this (TENANT_ID)
  "user": "user@example.com",
  "name": "My Subscription"
}
```

---

### Step 2: Get or Create a Service Principal

#### Option A: List Existing Service Principals

If you already have a service principal created:

```bash
az ad sp list --filter "displayName eq 'azure-infra-sp'"
```

This will show existing service principals with their `appId` and `displayName`.

#### Option B: Create a New Service Principal

To create a new service principal with `Contributor` role:

```bash
az ad sp create-for-rbac \
  --name "azure-infra-sp" \
  --role Contributor \
  --scopes /subscriptions/{subscription-id}
```

**Replace `{subscription-id}` with your actual subscription ID from Step 1.**

**Example command:**
```bash
az ad sp create-for-rbac \
  --name "azure-infra-sp" \
  --role Contributor \
  --scopes /subscriptions/12345678-1234-1234-1234-123456789012
```

### Step 3: Extract Credentials from Service Principal Output

**Output from `az ad sp create-for-rbac`:**
```json
{
  "appId": "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx",      # ← CLIENT_ID (AZURE_CLIENT_ID)
  "displayName": "azure-infra-sp",
  "password": "your-secret-here-very-long-string",      # ← CLIENT_SECRET (AZURE_CLIENT_SECRET)
  "tenant": "1c4a7aa0-986f-4a06-97fc-7ed0b290ca60"      # ← TENANT_ID (AZURE_TENANT_ID)
}
```

> ⚠️ **IMPORTANT:** The `password` is only shown once. Save it securely in a secret manager like Azure Key Vault, 1Password, or LastPass. Do NOT commit it to version control!

---

## Configuration

### Step 1: Export Environment Variables

Copy the values from the Azure CLI output above and set them as environment variables:

```bash
# Required credentials (from az ad sp create-for-rbac output)
export AZURE_TENANT_ID="1c4a7aa0-986f-4a06-97fc-7ed0b290ca60"
export AZURE_SUBSCRIPTION_ID="12345678-1234-1234-1234-123456789012"
export AZURE_CLIENT_ID="xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
export AZURE_CLIENT_SECRET="your-secret-here"

# Optional storage settings (defaults shown)
export AZURE_RESOURCE_GROUP_NAME="rg-datalake-demo"
export AZURE_REGION="eastus"
export AZURE_STORAGE_ACCOUNT_NAME="adlsdemo$(date +%s)"
export AZURE_FILE_SYSTEM_NAME="raw"

# Optional: restrict to a specific VNet subnet
# export AZURE_ALLOWED_SUBNET_ID="/subscriptions/12345678-1234-1234-1234-123456789012/resourceGroups/myRG/providers/Microsoft.Network/virtualNetworks/myVNet/subnets/mySubnet"
```

### Step 2: Verify Environment Variables

```bash
echo "Tenant ID: $AZURE_TENANT_ID"
echo "Subscription ID: $AZURE_SUBSCRIPTION_ID"
echo "Client ID: $AZURE_CLIENT_ID"
echo "Client Secret: [REDACTED]"
```

### Step 3: Update application.yml (Optional)

If you prefer to use configuration files instead of environment variables:

```yaml
azure:
    tenantId: ${AZURE_TENANT_ID}
    subscriptionId: ${AZURE_SUBSCRIPTION_ID}
    clientId: ${AZURE_CLIENT_ID}
    clientSecret: ${AZURE_CLIENT_SECRET}
    resourceGroupName: ${AZURE_RESOURCE_GROUP_NAME:rg-datalake-demo}
    region: ${AZURE_REGION:eastus}
    storageAccountName: ${AZURE_STORAGE_ACCOUNT_NAME}
    fileSystemName: ${AZURE_FILE_SYSTEM_NAME:raw}
    allowedSubnetId: ${AZURE_ALLOWED_SUBNET_ID}
```

---

## Build & Run

### Build the Project

```bash
./gradlew build
```

### Run the Application

With environment variables set:

```bash
./gradlew run
```

### Run Tests

```bash
./gradlew test
```

### Sample Output

```
=== Azure Data Lake Storage Gen2 Provisioner ===
Subscription : 12345678-1234-1234-1234-123456789012
Region       : eastus
Account      : adlsdemo1715177200
================================================

[RG] Creating 'rg-datalake-demo' in eastus …
[RG] Created.
[Storage] Creating ADLS Gen2 account 'adlsdemo1715177200' …
[Storage] Account created.
  Resource-group : rg-datalake-demo
  Name           : adlsdemo1715177200
  Kind           : StorageV2
  SKU            : Standard_LRS
  Region         : eastus
  DFS endpoint   : https://adlsdemo1715177200.dfs.core.windows.net/
  Blob endpoint  : https://adlsdemo1715177200.blob.core.windows.net/
[FileSystem] Creating file-system 'raw' …
[FileSystem] 'raw' created.

✅  Provisioning complete.
```

---

## Azure SDK Documentation

### Key References

| Resource | Link |
|----------|------|
| **Azure Management Libraries** | https://aka.ms/azsdk/java/mgmt |
| **Azure SDK for Java** | https://github.com/Azure/azure-sdk-for-java |
| **Storage Management** | https://github.com/Azure/azure-sdk-for-java/tree/main/sdk/resourcemanager/azure-resourcemanager-storage |
| **Authentication & Identity** | https://github.com/Azure/azure-sdk-for-java/blob/main/docs/identity-examples.md |
| **Configuration** | https://github.com/Azure/azure-sdk-for-java/blob/main/docs/configuration.md |
| **TypeSpec Quickstart** | https://github.com/Azure/azure-sdk-for-java/blob/main/docs/contributor/typespec-quickstart.md |

### Core Dependencies

```gradle
dependencies {
    implementation("com.azure.resourcemanager:azure-resourcemanager:2.44.0")
    implementation("com.azure:azure-identity:1.15.4")
    implementation("io.avaje:avaje-config:13.9")
    implementation("org.slf4j:slf4j-simple:2.0.17")
}
```

### Common SDK Code Examples

#### Authenticate with Service Principal

```java
AzureProfile profile = new AzureProfile(tenantId, subscriptionId, AzureEnvironment.AZURE);
TokenCredential credential = new ClientSecretCredentialBuilder()
    .authorityHost(profile.getEnvironment().getActiveDirectoryEndpoint())
    .tenantId(tenantId)
    .clientId(clientId)
    .clientSecret(clientSecret)
    .build();

AzureResourceManager azure = AzureResourceManager
    .authenticate(credential, profile)
    .withSubscription(subscriptionId);
```

#### Create Resource Group

```java
azure.resourceGroups()
    .define("myResourceGroup")
    .withRegion(Region.US_EAST)
    .create();
```

#### Create ADLS Gen2 Storage Account

```java
azure.storageAccounts()
    .define("myAccount")
    .withRegion(Region.US_EAST)
    .withExistingResourceGroup("myRG")
    .withGeneralPurposeAccountKindV2()              // Required for ADLS Gen2
    .withSku(StorageAccountSkuType.STANDARD_LRS)
    .withHnsEnabled(true)                           // ← Enables Hierarchical Namespace
    .withOnlyHttpsTraffic()
    .create();
```

#### Create Blob Container (File-system)

```java
azure.storageBlobContainers()
    .defineContainer("myContainer")
    .withExistingStorageAccount("myRG", "myAccount")
    .withPublicAccess(PublicAccess.NONE)            // Private container
    .create();
```

#### Restrict to VNet Subnet

```java
azure.storageAccounts()
    .define("myAccount")
    .withRegion(Region.US_EAST)
    .withExistingResourceGroup("myRG")
    .withGeneralPurposeAccountKindV2()
    .withSku(StorageAccountSkuType.STANDARD_LRS)
    .withHnsEnabled(true)
    .withAccessFromSelectedNetworks()               // Deny all by default
    .withAccessFromNetworkSubnet("/subscriptions/.../subnets/mySubnet")
    .create();
```

---

## Security Best Practices

1. **Never commit secrets** to version control
   - Use `.gitignore` for `application.yml` with secrets
   - Store passwords in secure vaults (Azure Key Vault, 1Password, HashiCorp Vault)

2. **Use Azure Key Vault** for production
   - Store service principal secrets in Key Vault
   - Use Managed Identities for Azure-hosted applications

3. **Rotate credentials regularly**
   ```bash
   az ad sp credential reset --id {appId}
   ```

4. **Restrict Service Principal Scope**
   - Use minimal required permissions (not `Contributor` for prod)
   - Scope to specific resource groups or subscriptions

5. **Enable HTTPS-only traffic**
   - Always use `.withOnlyHttpsTraffic()` when creating storage accounts

6. **Restrict Network Access**
   - Use VNet Service Endpoints or Private Endpoints
   - Lock storage accounts to specific subnets

7. **Enable Diagnostic Logging**
   - Monitor API calls and audit trails
   - Set up Azure Monitor alerts

---

## Project Structure

```
azure-infra-java-sdk/
├── src/
│   ├── main/
│   │   ├── java/com/tk/learn/datalake/
│   │   │   ├── DataLakeProvisioner.java
│   │   │   └── Main.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/
│       └── java/com/tk/learn/datalake/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── gradlew
└── README.md
```

---

## Troubleshooting

### Error: `AZURE_TENANT_ID not set`
Set the environment variable:
```bash
export AZURE_TENANT_ID="your-tenant-id"
```

### Error: `Invalid client secret`
Regenerate service principal credentials:
```bash
az ad sp credential reset --id {appId}
```

### Error: `User does not have permission`
Verify the service principal has the required role assignment:
```bash
az role assignment create \
  --assignee {appId} \
  --role Contributor \
  --scope /subscriptions/{subscriptionId}
```

### Error: `Storage account name already exists`
Azure storage account names must be globally unique. Use a timestamp or random suffix:
```bash
export AZURE_STORAGE_ACCOUNT_NAME="adlsdemo$(date +%s)"
```

### Error: `Region not found`
Verify the region name is valid. List available regions:
```bash
az account list-locations --query "[].name" -o table
```

### Error: `Subnet not found`
Verify the subnet resource ID is correct:
```bash
az network vnet subnet list --resource-group {rg} --vnet-name {vnet} --query "[].id" -o table
```

---

## Running in Docker

```dockerfile
FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app
COPY . .
RUN chmod +x gradlew
CMD ["./gradlew", "run"]
```

Build and run:
```bash
docker build -t azure-infra-java-sdk .
docker run -e AZURE_TENANT_ID=$AZURE_TENANT_ID \
           -e AZURE_SUBSCRIPTION_ID=$AZURE_SUBSCRIPTION_ID \
           -e AZURE_CLIENT_ID=$AZURE_CLIENT_ID \
           -e AZURE_CLIENT_SECRET=$AZURE_CLIENT_SECRET \
           azure-infra-java-sdk
```

---

## CI/CD Integration

### GitHub Actions Example

```yaml
name: Provision ADLS Gen2

on:
  push:
    branches: [main]

jobs:
  provision:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-java@v3
        with:
          java-version: 21
      - run: ./gradlew build
      - run: ./gradlew run
        env:
          AZURE_TENANT_ID: ${{ secrets.AZURE_TENANT_ID }}
          AZURE_SUBSCRIPTION_ID: ${{ secrets.AZURE_SUBSCRIPTION_ID }}
          AZURE_CLIENT_ID: ${{ secrets.AZURE_CLIENT_ID }}
          AZURE_CLIENT_SECRET: ${{ secrets.AZURE_CLIENT_SECRET }}
```

---

## License

MIT

## Support

- [Azure SDK for Java GitHub](https://github.com/Azure/azure-sdk-for-java)
- [Azure Documentation](https://docs.microsoft.com/en-us/azure/)
- [Azure CLI Reference](https://learn.microsoft.com/en-us/cli/azure/)

---

## Contributing

Contributions are welcome! Please submit issues and pull requests to improve this SDK.

