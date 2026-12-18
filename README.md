# LetsGo Android app

The debug build targets the configured LAN backend at `http://192.168.22.247:5001/api/` for local development. The backend must be running on the development computer. Cleartext networking is enabled only in the debug manifest.

The Home screen's **Layanan Cepat → Daftar TUG** opens the TUG 3/4, TUG 8, TUG 9, and TUG 10 document lists. Those forms first save a `DRAFT` with no official number. The detail screen collects TTD Pemeriksa and Penerima before submission, then TTD Verifikasi and Approval in order. Only after Approval does publication allocate the official number and create the private PDF; the form and QR are available after publication. Inspection photos remain optional. Draft/submitted records can be edited or cancelled with an audit trail.

Release builds disable cleartext traffic. Set the HTTPS API URL when building a release:

```powershell
.\gradlew.bat assembleRelease -PletsgoApiBaseUrl=https://your-api-host/api/
```

The app sends the login JWT as a bearer token for subsequent API calls and keeps the session in app-private storage. Signing out clears the session and the authenticated HTTP response cache.

Read-only lists remain paginated. The Android HTTP client keeps up to 32 MiB of authenticated GET responses in its private disk cache. The backend attaches content ETags and `private, no-cache, must-revalidate` directives to JSON API responses, so unchanged responses are revalidated with a small `304 Not Modified` response; changed responses replace only the requested page or endpoint. The app also keeps short-lived in-memory list snapshots to render while revalidating. The material catalog's first page has an additional Room cache scoped by warehouse and search, expiring after 24 hours. Authenticated HTTP cache data is evicted on sign-out or account change.

Debug builds also emit request duration and HTTP status to Logcat under `LetsGoApiTiming`, without logging request URLs or payloads. Use this to compare API latency on a representative device and backend dataset.
