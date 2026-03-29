@echo off
setlocal enabledelayedexpansion

REM Get timestamp
for /f %%a in ('powershell -NoProfile "Get-Date -UFormat %%s"') do set TS=%%a

echo.
echo =====================================
echo DOUBLE BOOKING PREVENTION TEST
echo =====================================
echo.

REM 1. Register users and provider
echo 1. Registering users...
curl -s -X POST http://localhost:8080/auth/register ^
  -H "Content-Type: application/json" ^
  -d {"name":"Alice","email":"alice%TS%@test.com","password":"Pass123","role":"USER"} > nul
echo    - Alice registered

curl -s -X POST http://localhost:8080/auth/register ^
  -H "Content-Type: application/json" ^
  -d {"name":"Bob","email":"bob%TS%@test.com","password":"Pass123","role":"USER"} > nul
echo    - Bob registered

curl -s -X POST http://localhost:8080/auth/register ^
  -H "Content-Type: application/json" ^
  -d {"name":"Provider","email":"provider%TS%@test.com","password":"Pass123","role":"PROVIDER"} > nul
echo    - Provider registered

REM 2. Login and get tokens
echo.
echo 2. Getting login tokens...
for /f %%a in ('curl -s -X POST http://localhost:8080/auth/login ^
  -H "Content-Type: application/json" ^
  -d {"email":"alice%TS%@test.com","password":"Pass123"} ^
  ^| findstr "token"') do set TOKEN1=%%a

for /f %%a in ('curl -s -X POST http://localhost:8080/auth/login ^
  -H "Content-Type: application/json" ^
  -d {"email":"bob%TS%@test.com","password":"Pass123"} ^
  ^| findstr "token"') do set TOKEN2=%%a

for /f %%a in ('curl -s -X POST http://localhost:8080/auth/login ^
  -H "Content-Type: application/json" ^
  -d {"email":"provider%TS%@test.com","password":"Pass123"} ^
  ^| findstr "token"') do set TOKEN_PROV=%%a

echo    Tokens obtained

REM 3. Create service
echo.
echo 3. Creating service...
curl -s -X POST http://localhost:8080/services ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %TOKEN_PROV%" ^
  -d {"title":"Cleaning","description":"Home cleaning","category":"Cleaning","basePrice":500} > svc_response.json

for /f %%a in ('findstr /V "" svc_response.json ^| findstr "id"') do set SVC_ID=%%a
echo    Service created

REM 4. Alice books 10:00-11:00
echo.
echo 4. Alice booking 10:00-11:00...
curl -s -X POST http://localhost:8080/bookings ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %TOKEN1%" ^
  -d {"serviceId":1,"bookingDate":"2026-03-25","startTime":"10:00","endTime":"11:00","address":"Alice Home"} > booking1.json
echo    Booking 1 created

REM 5. Bob tries same slot (should fail)
echo.
echo 5. Bob trying same slot (10:00-11:00)...
curl -s -X POST http://localhost:8080/bookings ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %TOKEN2%" ^
  -d {"serviceId":1,"bookingDate":"2026-03-25","startTime":"10:00","endTime":"11:00","address":"Bob Home"} > booking2.json
findstr "error" booking2.json >nul
if %ERRORLEVEL% equ 0 (
    echo    ^^✓ CORRECT - Booking blocked with error
    type booking2.json
) else (
    echo    ^^✗ ERROR - Booking should have been blocked
    type booking2.json
)

REM 6. Bob books different slot (should succeed)
echo.
echo 6. Bob booking different slot (12:00-13:00)...
curl -s -X POST http://localhost:8080/bookings ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer %TOKEN2%" ^
  -d {"serviceId":1,"bookingDate":"2026-03-25","startTime":"12:00","endTime":"13:00","address":"Bob Home"} > booking3.json
echo    Booking 2 created

REM 7. Display results
echo.
echo =====================================
echo TEST RESULTS
echo =====================================
echo Booking 1 (Alice 10:00-11:00):
type booking1.json
echo.
echo Booking 2 (Bob 10:00-11:00 - should fail):
type booking2.json
echo.
echo Booking 3 (Bob 12:00-13:00 - should succeed):
type booking3.json
echo.
echo =====================================

del booking1.json booking2.json booking3.json svc_response.json 2>nul
