# LetsGo Android app

The debug build targets the configured LAN backend at `http://192.168.22.247:5001/api/` for local development. The backend must be running on the development computer. Cleartext networking is enabled only in the debug manifest.

The Home screen's **Layanan Cepat → Daftar TUG** opens the TUG 3/4, TUG 8, TUG 9, and TUG 10 document lists. Those forms first save a `DRAFT` with no official number. The detail screen collects TTD Pemeriksa and Penerima before submission, then TTD Verifikasi and Approval in order. Only after Approval does publication allocate the official number and create the private PDF; the form and QR are available after publication. Inspection photos remain optional. Draft/submitted records can be edited or cancelled with an audit trail.

Release builds disable cleartext traffic. Set the HTTPS API URL when building a release:

```powershell
.\gradlew.bat assembleRelease -PletsgoApiBaseUrl=https://your-api-host/api/
```

The app sends the login JWT as a bearer token for subsequent API calls and keeps it in memory only; signing out clears it. Apply the documented database changes in the backend project before deploying the matching API.

Read-only transaction and inventory lists load in pages and keep a short-lived in-memory snapshot so revisiting a screen can show its last result while refreshing. The material catalog also caches its first page in Room for fast startup; it stores only material fields, is scoped by warehouse and search, expires after 24 hours, and is cleared on sign-out or after a material is created. Transaction and inventory snapshots are memory-only.

Debug builds also emit request duration and HTTP status to Logcat under `LetsGoApiTiming`, without logging request URLs or payloads. Use this to compare API latency on a representative device and backend dataset.
