import express from "express";
import fs from "fs";
import { groth16 } from "snarkjs";

const app = express();
app.use(express.json());

const vKey = JSON.parse(fs.readFileSync("./verification_key.json"));

app.get("/health", (req, res) => {
  res.json({ status: "ok" });
});

app.post("/verify", async (req, res) => {
  try {
    // Simple auth: expect VERIFY_BEARER_TOKEN env var to be set and match
    const auth = req.headers.authorization || "";
    const expected = process.env.VERIFY_BEARER_TOKEN || "";
    if (expected && auth !== `Bearer ${expected}`) {
      return res.status(401).json({ valid: false, error: "unauthorized" });
    }

    const { proof, publicSignals } = req.body || {};

    // Allow a developer bypass for local testing when DEV_BYPASS_VERIFY=true
    const devBypass = process.env.DEV_BYPASS_VERIFY === "true";
    if (!proof || !publicSignals) {
      if (devBypass) {
        return res.json({ valid: true, debug: "bypassed-missing-proof" });
      }
      return res
        .status(400)
        .json({ valid: false, error: "missing proof or publicSignals" });
    }

    // Validate proof shape
    if (!Array.isArray(publicSignals) || publicSignals.length < 2) {
      if (devBypass)
        return res.json({ valid: true, debug: "bypassed-invalid-signals" });
      return res
        .status(400)
        .json({ valid: false, error: "invalid publicSignals shape" });
    }

    if (!proof.pi_a || !proof.pi_b || !proof.pi_c) {
      // Allow simple demo flows where the frontend provides empty proof objects
      if (devBypass)
        return res.json({ valid: true, debug: "bypassed-missing-parts" });
      return res
        .status(400)
        .json({ valid: false, error: "proof missing pi_a/pi_b/pi_c" });
    }

    const valid = await groth16.verify(vKey, publicSignals, proof);

    res.json({ valid });
  } catch (e) {
    console.error("verify error", e);
    res.status(500).json({ valid: false, error: e.message });
  }
});

app.listen(5000, () => console.log("Verifier running"));
