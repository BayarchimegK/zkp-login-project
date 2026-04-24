ZK Keycloak SPI — Deployment & Integration

This project includes a Keycloak SPI (`zk-keycloak-spi`) that implements a `ZK-SNARK Login Authenticator`.

Quick tasks and helper scripts

1. Build the SPI JAR

From project root:

```bash
cd zk-keycloak-spi
mvn -DskipTests package
# artifact: target/zk-keycloak-spi-1.0.0.jar
```

2. Deploy the JAR to a Keycloak host

Example (systemd or container):

```bash
# copy JAR and restart keycloak
./scripts/deploy_spi.sh user@192.168.0.14 /opt/keycloak/providers/
```

If Keycloak runs in a container, mount the JAR into `/opt/keycloak/providers/` or use `podman cp` / `docker cp`.

3. Add the authenticator execution to the `zk-login-flow`

Use the provided helper to list providers and add an execution (you will need to select the provider id):

```bash
./scripts/add_auth_execution.sh http://192.168.0.14:8080 admin ADMIN_PASS
```

4. Build circuit WASM and copy to frontend/public

This project expects the circuit wasm and helpers to be served from the frontend `public` folder (so fetch returns binary, not HTML).

Linux/macOS:

```bash
./scripts/build_wasm.sh
```

Windows PowerShell:

```powershell
.
Scripts\build_wasm.ps1
```

5. Verify flows

- Frontend -> Backend -> Verifier: Frontend posts `{ proof, publicSignals }` to backend `/api/zk-login` which verifies then exchanges token with Keycloak.
- Frontend -> Keycloak SPI -> Verifier: Frontend submits login form to Keycloak and the SPI calls the verifier gateway. Ensure user `identityHash` attribute matches the proof's public signal.

Debugging tips

- Check Keycloak logs after deploying the JAR; the SPI logs to stdout with prefix `[ZkSnarkAuthenticator]`.
- When debugging wasm issues, open browser DevTools Network for `.wasm` requests to confirm `Content-Type: application/wasm` and HTTP 200.

If you want, I can patch the SPI to include even more verbose logging (request body, timing), or generate exact curl commands to add the execution non-interactively.
