# Angular web client

Primary WattWise TN client. It follows the design of `WattWise_TN_Web_UI.html`.

| Setting | Value |
|---|---|
| Technology | Angular 22 · TypeScript · Node.js 24 |
| Development port | 4200 |
| API | Only through the API Gateway (`/api` is forwarded to it, so no CORS is needed) |

## Run it

```bash
cd Frontend/web
npm install
npm start        # http://localhost:4200
npm test
```

The gateway is expected on http://localhost:8080. For another address, set `GATEWAY_URL` first:

```powershell
$env:GATEWAY_URL="http://localhost:8089"; npm start
```

With Docker: `docker compose up -d --build web`, then http://localhost:4200.

## Screens

| Screen | Service | Folder | State |
|---|---|---|---|
| Household: electricity meters | MS1 | `src/app/features/household` | Done |
| Consumption, bill, forecast, record a reading | MS2 | `src/app/features/consumption` | Done |
| Rest of Household, Dashboard, Solar, Challenges, Assistant, Power cuts, Marketplace | MS1, MS3–MS7 | one folder per service | To do |
| Keycloak login | | `src/app/core` | To do: the household number is typed in the menu until then |

## Add a screen

1. Create `src/app/features/<service>` with a `*.api.ts` (calls to the gateway) and a page component. `features/consumption` is an example.
2. In `src/app/app.routes.ts`, replace `ComingSoon` with your component. The menu entry already exists.
3. Use the shared classes of `src/styles.css` (`card`, `button`, `field`, `notice`...) to keep the same design.
