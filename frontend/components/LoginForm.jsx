import { useState } from "react";

export default function LoginForm() {
  const [username, setUsername] = useState("");
  const [identityHash, setIdentityHash] = useState("");
  const [nullifierHash, setNullifierHash] = useState("");
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);

  async function handleSubmit(e) {
    e.preventDefault();
    setLoading(true);
    setResult(null);
    // 1) Call server-side prover to build a real proof/witness
    try {
      const proveRes = await fetch("/api/prove", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          // circuit input expects identity and nullifier seeds; adapt to your circuit shape
          identity: identityHash || "demo-identity",
          // use a timestamp-based externalNullifier when none provided to avoid replays
          nullifier: nullifierHash || Date.now().toString(),
        }),
      });

      if (!proveRes.ok) {
        const errText = await proveRes.text();
        setResult({
          status: proveRes.status,
          body: { success: false, error: errText },
        });
        return;
      }

      const { proof, publicSignals } = await proveRes.json();

      // 2) Submit proof + publicSignals to backend verifier
      const r = await fetch("/api/zk-login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ proof, publicSignals }),
      });

      const data = await r.json();
      setResult({
        status: r.status,
        body: { verifier: data, proof: { proof, publicSignals } },
      });
    } catch (err) {
      setResult({ status: 500, body: { success: false, error: err.message } });
    } finally {
      setLoading(false);
    }
  }

  async function handleRegister(e) {
    e.preventDefault();
    setLoading(true);
    setResult(null);
    try {
      // Call prover to compute identityHash from seed
      const proveRes = await fetch("/api/prove", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          identity: identityHash || "demo-identity",
          // use timestamp nonce to compute identity/publicSignals without replaying nullifier
          nullifier: nullifierHash || Date.now().toString(),
        }),
      });

      if (!proveRes.ok) {
        const errText = await proveRes.text();
        setResult({
          status: proveRes.status,
          body: { success: false, error: errText },
        });
        return;
      }

      const { publicSignals } = await proveRes.json();
      const computedIdentity = publicSignals && publicSignals[0];
      if (!computedIdentity) {
        setResult({
          status: 500,
          body: { success: false, error: "Failed to compute identityHash" },
        });
        return;
      }

      // Register with backend
      const regRes = await fetch("/api/register", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          username: username || identityHash || "user",
          identityHash: computedIdentity,
        }),
      });

      const regBody = await regRes.json().catch(() => null);
      setResult({
        status: regRes.status,
        body: regBody || { success: regRes.ok },
      });
    } catch (err) {
      setResult({ status: 500, body: { success: false, error: err.message } });
    } finally {
      setLoading(false);
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <label style={{ display: "block", marginBottom: 8 }}>Username</label>
      <input
        value={username}
        onChange={(e) => setUsername(e.target.value)}
        style={{ width: "100%", marginBottom: 12 }}
        placeholder="username (e.g. alice)"
      />

      <label style={{ display: "block", marginBottom: 8 }}>Identity Seed</label>
      <input
        value={identityHash}
        onChange={(e) => setIdentityHash(e.target.value)}
        style={{ width: "100%", marginBottom: 12 }}
        placeholder="identity seed (e.g. alice)"
      />

      <label style={{ display: "block", marginBottom: 8 }}>
        Nullifier Seed
      </label>
      <input
        value={nullifierHash}
        onChange={(e) => setNullifierHash(e.target.value)}
        style={{ width: "100%", marginBottom: 12 }}
        placeholder="nullifier seed (e.g. alice-nullifier)"
      />

      <div style={{ display: "flex", gap: 8 }}>
        <button
          type="button"
          onClick={handleRegister}
          disabled={loading}
          style={{ flex: 1, padding: 10 }}
        >
          {loading ? "Working..." : "Register"}
        </button>

        <button
          type="submit"
          disabled={loading}
          style={{ flex: 1, padding: 10 }}
        >
          {loading ? "Working..." : "Simulate ZK Login"}
        </button>
      </div>

      {result && (
        <pre style={{ marginTop: 12, background: "#f7f7f7", padding: 8 }}>
          {JSON.stringify(result, null, 2)}
        </pre>
      )}
    </form>
  );
}
