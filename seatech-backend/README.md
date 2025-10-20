# Seatech Backend

## Prerequisites

- **Java 21** or higher
- **Maven 3.8+** or use the included Maven Wrapper (mvnw)
- **Docker** (for containerized deployment)

## Quick Start

1. **Configure application properties with your port data**

2. **Build and run**
   ```bash
   # Build the project
   ./mvnw clean install
   
   # Run the application
   ./mvnw spring-boot:run
   ```

The application will start on `http://localhost:9090`

## Configuration

### Application Properties

Key configuration properties in `application.properties`:

#### Port Configuration
```properties
# Port name (must match your data directory name)
seatech.port-name=neverland-port

# Port contact information
seatech.port-contact-email=port@example.com
seatech.port-timezone-id=Europe/Paris
```

#### Database
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/seatech
spring.datasource.username=pgsql_user
spring.datasource.password=s3cr3t_p@ssw0rd
```

#### Keycloak (Authentication)
```properties
seatech.keycloak-base-url=http://keycloak.seatech:8080
seatech.keycloak-realm=seatech
spring.security.oauth2.client.registration.keycloak.client-id=seatech-resource-server
spring.security.oauth2.client.registration.keycloak.client-secret=<your-client-secret>
```

#### Email Notifications (Optional)
```properties
# SMTP Configuration
spring.mail.host=localhost
spring.mail.port=1025
spring.mail.username=seatech@example.com
spring.mail.password=<password>

# Or use Microsoft Graph API
graphapi.email.notification.enabled=false
graphapi.email.notification.tenant-id=<tenant-id>
graphapi.email.notification.client-id=<client-id>
graphapi.email.notification.client-secret=<client-secret>
```

#### VesselFinder Integration (Optional)
```properties
vesselfinder.api.key=<your-api-key>
vesselfinder.api.client-port-locode=<port-locode>
vesselfinder.api.ais-polling=false
```

## Setting Up Your Port

The `neverland-port` directory contains placeholder data. **You must replace all files** with your actual port configuration.

### 1. Port Data Files

Location: `src/main/resources/initial-data/<your-port-name>/`

#### quays.csv
Define your port's quays (berths):

```csv
# id ; start ; end ; depth ; name
  1  ; 1     ; 8   ; 5.5   ; North Pier
  2  ; 9     ; 15  ; 8.2   ; Central Berth
```

**Fields:**
- `id`: Unique quay identifier (integer)
- `start`: Starting bollard number
- `end`: Ending bollard number
- `depth`: Water depth in meters
- `name`: Quay display name

#### cost_types.csv
Define pricing for services and dues:

```csv
# name ; description ; price ; currency ; units ; category ; tag ; quays ; step_size ; decimal_places
  Bulk cargo ; General bulk materials ; 4.25 ; EUR ; ton ; COMMODITY_DUE ; ONE_UNIT_EXAMPLE ; 1,2,3,4 ;;3
```

**Fields:**
- `name`: Service/due name
- `description`: Detailed description
- `price`: Base price
- `currency`: Currency code (EUR, USD, DKK, etc.)
- `units`: Measurement units (ton, hour, sqm, etc.) - comma-separated for multiple
- `category`: `COMMODITY_DUE`, `SERVICE`, or `SHIPPING_DUE`
- `tag`: Special tags (optional): `SINGLE_CALL`, `OVER_6_DAYS`, `MONTHLY_CALL`, `ISPS_FEE`, `EXTERNAL_CRANE_USAGE`, `ONE_UNIT_EXAMPLE`, `TWO_UNITS_EXAMPLE`, `NO_UNITS_EXAMPLE`
- `quays`: Comma-separated quay IDs where this applies (empty for shipping dues)
- `step_size`: Minimum increment for quantities (optional)
- `decimal_places`: Number of decimal places for units (semicolon-separated if multiple units)

**Categories:**
- `COMMODITY_DUE`: Charges based on cargo type and tonnage
- `SERVICE`: Port services (cranes, storage, utilities, etc.)
- `SHIPPING_DUE`: Vessel port dues (typically multiplied by gross tonnage)

### 2. Map and Annotations

Location: `src/main/resources/map/<your-port-name>/`

#### map.png
- Aerial view or diagram of your port
- Show all quays/berths clearly
- Recommended size: 1500-2500px wide
- Format: PNG

#### annotations.json
- Defines clickable polygon areas on the map
- Each polygon corresponds to a quay
- **Must be created using an annotation tool** (e.g., Annotorious)
- Match polygon IDs/labels to your quay IDs in quays.csv

**Steps to create:**
1. Open your map.png in an annotation tool
2. Draw polygons over each quay area
3. Label each polygon with the corresponding quay ID
4. Export as annotations.json
5. Replace the example file

⚠️ **The example annotations.json contains placeholder coordinates that will NOT work with your map!**

### 3. Port Logo

Location: `src/main/resources/static/public/<your-port-name>/logo.png`

- Replace the example logo with your port's logo
- Format: PNG
- Recommended size: 200x200px or similar
- Used in the application UI and emails

### 4. Update Configuration

Update `application.properties`:

```properties
seatech.port-name=<your-port-name>
seatech.port-contact-email=<your-email>
seatech.port-timezone-id=<your-timezone>
```

### 5. Directory Structure - Files to Configure

Files that **MUST be replaced/updated** for your port:

```
src/main/resources/
├── application.properties          # UPDATE: Configure your port name and settings
├── initial-data/
│   └── neverland-port/               # RENAME to your port name
│       ├── cost_types.csv          # REPLACE: Your pricing data
│       └── quays.csv               # REPLACE: Your quay definitions
├── map/
│   └── neverland-port/               # RENAME to your port name
│       ├── map.png                 # CREATE: Your port map image (currently MISSING!)
│       └── annotations.json        # REPLACE: Your quay polygons (current data is placeholder!)
└── static/
    └── public/
        └── neverland-port/           # RENAME to your port name
            └── logo.png            # REPLACE: Your port logo
```

**Actions Required:**
1. **RENAME** all `neverland-port` directories to match `seatech.port-name` in application.properties
2. **CREATE** `map.png` - your port map image (currently missing)
3. **REPLACE** `cost_types.csv` with your actual pricing
4. **REPLACE** `quays.csv` with your actual quay data
5. **REPLACE** `annotations.json` with real coordinates (current coordinates are placeholders)
6. **REPLACE** `logo.png` with your port logo
7. **UPDATE** `application.properties` with your configuration

