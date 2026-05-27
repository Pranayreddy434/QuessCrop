# QuessCorp Inventory Desk

Internal warehouse movement register built with Spring Boot, H2, and React. Movement data is imported from the browser; no sample JSON or reference document is bundled with the application.

## Run Locally

Start the backend:

```powershell
cd backend
mvn spring-boot:run
```

Start the frontend in a second terminal:

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

Open `http://localhost:5173`.

Local demo credentials:

```text
admin / admin123
```

After signing in, use **Upload movement JSON** to import the movement file from your machine.

## Checks

```powershell
cd backend
mvn test
```

```powershell
cd frontend
npm.cmd run build
```
