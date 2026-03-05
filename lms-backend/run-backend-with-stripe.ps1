$ErrorActionPreference = "Stop"

# Set before running:
# $env:STRIPE_SECRET_KEY="sk_test_xxx"
# $env:STRIPE_PUBLISHABLE_KEY="pk_test_xxx"
# $env:STRIPE_WEBHOOK_SECRET="whsec_xxx"
# $env:STRIPE_FRONTEND_BASE_URL="http://localhost:3000"

if (-not $env:STRIPE_SECRET_KEY) { Write-Host "Missing STRIPE_SECRET_KEY" -ForegroundColor Red; exit 1 }
if (-not $env:STRIPE_PUBLISHABLE_KEY) { Write-Host "Missing STRIPE_PUBLISHABLE_KEY" -ForegroundColor Red; exit 1 }
if (-not $env:STRIPE_WEBHOOK_SECRET) { Write-Host "Missing STRIPE_WEBHOOK_SECRET" -ForegroundColor Red; exit 1 }
if (-not $env:STRIPE_FRONTEND_BASE_URL) { $env:STRIPE_FRONTEND_BASE_URL = "http://localhost:3000" }

Write-Host "Starting backend with Stripe env..." -ForegroundColor Cyan
mvn spring-boot:run
