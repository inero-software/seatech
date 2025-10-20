# SeaTech Frontend

## 📋 Prerequisites

Before you begin, ensure you have the following installed:

- **Node.js** (v18 or higher)
- **npm** (v9 or higher)
- **Angular CLI** v18.2.10 or higher

```bash
npm install -g @angular/cli
```

## 🛠️ Installation

1. **Install dependencies**
```bash
npm install
```

2. **Configure environment**

Copy and configure the environment file for your setup:
```bash
# Edit the appropriate environment file based on your needs
# src/environments/environment.local-neverland-port.ts
```

Update the following configuration values:
- `keycloakUrl` - Your Keycloak server URL
- `keycloakRealm` - Your Keycloak realm name
- `portName` - Your port identifier

## 🚦 Development

### Start Development Server

**Default development server:**
```bash
npm start
# or
ng serve
```
Navigate to `http://localhost:4200/`

**With specific environment configuration:**
```bash
npm run start-neverland-port
```

The application will automatically reload when you make changes to the source files.

### Environment-Specific Builds

Build for specific environments:

```bash
# Production build for neverland-port
ng build --configuration=production-neverland-port

# Development build for neverland-port
ng build --configuration=devel-neverland-port

# Local build for neverland-port
ng build --configuration=local-neverland-port
```

## 🧪 Testing

### End-to-End Tests

Run E2E tests via Cypress:
```bash
npx cypress open
```

## 📁 Project Structure

```
seatech-frontend/
├── src/
│   ├── app/
│   │   ├── components/          # Feature components
│   │   │   ├── admin-panel/     # Admin dashboard
│   │   │   ├── arrivals/        # Vessel arrivals
│   │   │   ├── calendar/        # Scheduling calendar
│   │   │   ├── noa/             # Notice of Arrival
│   │   │   ├── noa-details/     # NOA details view
│   │   │   ├── pricing/         # Pricing management
│   │   │   └── ...
│   │   ├── services/            # Application services
│   │   ├── store/               # NgRx state management
│   │   ├── guards/              # Route guards
│   │   ├── models/              # TypeScript interfaces
│   │   ├── pipes/               # Custom pipes
│   │   ├── directives/          # Custom directives
│   │   └── validators/          # Form validators
│   ├── assets/                  # Static assets
│   │   ├── i18n/                # Translation files
│   │   ├── icons/               # Icon assets
│   │   └── manual/              # Documentation
│   └── environments/            # Environment configurations
├── cypress/                     # E2E tests
│   ├── e2e/                     # Test scenarios
│   ├── fixtures/                # Test data
│   └── support/                 # Test utilities
└── dist/                        # Build output (generated)
```

## 🔧 Configuration

### Angular Configuration

The project uses multiple build configurations defined in `angular.json`:

- **development** - Local development with source maps
- **production** - Optimized production build
- **production-neverland-port** - Production build for specific port
- **devel-neverland-port** - Development build for specific port
- **local-neverland-port** - Local development for specific port

### Proxy Configuration

Backend API proxy is configured in `proxy.conf.json` for local development.

### Environment Files

Environment-specific configurations are stored in `src/environments/`:
- `environment.ts` - Base configuration (placeholder)
- `environment.local-neverland-port.ts` - Local development
- `environment.devel-neverland-port.ts` - Development environment
- `environment.prod-neverland-port.ts` - Production environment







