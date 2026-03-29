# Test Double Booking Prevention

$apiUrl = "http://localhost:8080"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Testing Double Booking Prevention" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 1. Register User 1 (Customer)
Write-Host "`n1. Registering User 1 (Customer Alice)..." -ForegroundColor Green
$user1Body = @{
    name = "Alice Customer"
    email = "alice@test.com"
    password = "pass123"
    role = "USER"
} | ConvertTo-Json

$user1Response = Invoke-WebRequest -Uri "$apiUrl/auth/register" -Method Post `
  -Headers @{"Content-Type"="application/json"} -Body $user1Body -UseBasicParsing
$user1Data = $user1Response.Content | ConvertFrom-Json
$user1Token = $user1Data.token
$user1Id = $user1Data.id
Write-Host "✓ User 1 created: $($user1Data.email)" -ForegroundColor Green
Write-Host "  ID: $user1Id" -ForegroundColor Green

# 2. Register User 2 (Customer)
Write-Host "`n2. Registering User 2 (Customer Bob)..." -ForegroundColor Green
$user2Body = @{
    name = "Bob Customer"
    email = "bob@test.com"
    password = "pass123"
    role = "USER"
} | ConvertTo-Json

$user2Response = Invoke-WebRequest -Uri "$apiUrl/auth/register" -Method Post `
  -Headers @{"Content-Type"="application/json"} -Body $user2Body -UseBasicParsing
$user2Data = $user2Response.Content | ConvertFrom-Json
$user2Token = $user2Data.token
$user2Id = $user2Data.id
Write-Host "✓ User 2 created: $($user2Data.email)" -ForegroundColor Green
Write-Host "  ID: $user2Id" -ForegroundColor Green

# 3. Register Provider
Write-Host "`n3. Registering Service Provider..." -ForegroundColor Green
$providerBody = @{
    name = "John Provider"
    email = "provider@test.com"
    password = "pass123"
    role = "PROVIDER"
} | ConvertTo-Json

$providerResponse = Invoke-WebRequest -Uri "$apiUrl/auth/register" -Method Post `
  -Headers @{"Content-Type"="application/json"} -Body $providerBody -UseBasicParsing
$providerData = $providerResponse.Content | ConvertFrom-Json
$providerToken = $providerData.token
$providerId = $providerData.id
Write-Host "✓ Provider created: $($providerData.email)" -ForegroundColor Green
Write-Host "  ID: $providerId" -ForegroundColor Green

# 4. Create a Service
Write-Host "`n4. Creating a Service..." -ForegroundColor Green
$serviceBody = @{
    title = "Home Cleaning"
    description = "Professional home cleaning service"
    category = "Cleaning"
    basePrice = 500
} | ConvertTo-Json

$serviceHeaders = @{
    "Content-Type" = "application/json"
    "Authorization" = "Bearer $providerToken"
}

$serviceResponse = Invoke-WebRequest -Uri "$apiUrl/services" -Method Post `
  -Headers $serviceHeaders -Body $serviceBody -UseBasicParsing
$serviceData = $serviceResponse.Content | ConvertFrom-Json
$serviceId = $serviceData.id
Write-Host "✓ Service created: $($serviceData.title)" -ForegroundColor Green
Write-Host "  ID: $serviceId" -ForegroundColor Green

# 5. User 1 Books the Service
Write-Host "`n5. User 1 (Alice) booking the service..." -ForegroundColor Yellow
$booking1Body = @{
    serviceId = $serviceId
    bookingDate = "2026-03-20"
    startTime = "10:00"
    endTime = "11:00"
    address = "Alice's Home, Street 1"
} | ConvertTo-Json

$booking1Headers = @{
    "Content-Type" = "application/json"
    "Authorization" = "Bearer $user1Token"
}

$booking1Response = Invoke-WebRequest -Uri "$apiUrl/bookings" -Method Post `
  -Headers $booking1Headers -Body $booking1Body -UseBasicParsing
$booking1Data = $booking1Response.Content | ConvertFrom-Json
Write-Host "✓ Booking 1 successful:" -ForegroundColor Green
Write-Host "  Message: $($booking1Data.message)" -ForegroundColor Green
Write-Host "  Booking ID: $($booking1Data.bookingId)" -ForegroundColor Green

# 6. User 2 tries to book the SAME time slot (Should fail)
Write-Host "`n6. User 2 (Bob) trying to book SAME time slot (10:00-11:00)..." -ForegroundColor Yellow
$booking2Body = @{
    serviceId = $serviceId
    bookingDate = "2026-03-20"
    startTime = "10:00"
    endTime = "11:00"
    address = "Bob's Home, Street 2"
} | ConvertTo-Json

try {
    $booking2Response = Invoke-WebRequest -Uri "$apiUrl/bookings" -Method Post `
      -Headers @{"Content-Type"="application/json"; "Authorization"="Bearer $user2Token"} `
      -Body $booking2Body -UseBasicParsing -ErrorAction Stop
    $booking2Data = $booking2Response.Content | ConvertFrom-Json
    Write-Host "✗ FAIL - Booking should have been blocked!" -ForegroundColor Red
    Write-Host "  Response: $booking2Data" -ForegroundColor Red
} catch {
    if ($_.Exception.Response.StatusCode -eq 400) {
        $errorResponse = $_.Exception.Response.GetResponseStream() | Get-Content -Raw | ConvertFrom-Json
        Write-Host "✓ CORRECT - Booking blocked with 400 error:" -ForegroundColor Green
        Write-Host "  Error: $($errorResponse.error)" -ForegroundColor Green
    } else {
        Write-Host "✗ Unexpected error:" -ForegroundColor Red
        Write-Host "  $($_)" -ForegroundColor Red
    }
}

# 7. User 2 tries to book DIFFERENT time slot (Should succeed)
Write-Host "`n7. User 2 (Bob) trying to book DIFFERENT time slot (12:00-13:00)..." -ForegroundColor Yellow
$booking3Body = @{
    serviceId = $serviceId
    bookingDate = "2026-03-20"
    startTime = "12:00"
    endTime = "13:00"
    address = "Bob's Home, Street 2"
} | ConvertTo-Json

$booking3Response = Invoke-WebRequest -Uri "$apiUrl/bookings" -Method Post `
  -Headers @{"Content-Type"="application/json"; "Authorization"="Bearer $user2Token"} `
  -Body $booking3Body -UseBasicParsing
$booking3Data = $booking3Response.Content | ConvertFrom-Json
Write-Host "✓ Booking 2 successful (different time slot):" -ForegroundColor Green
Write-Host "  Message: $($booking3Data.message)" -ForegroundColor Green
Write-Host "  Booking ID: $($booking3Data.bookingId)" -ForegroundColor Green

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "Test Complete!" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
