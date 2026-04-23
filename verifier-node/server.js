import express from "express";
import fs from "fs";
import { groth16 } from "snarkjs";

const app = express();
app.use(express.json());

const vKey = JSON.parse(fs.readFileSync("./verification_key.json"));

app.post("/verify", async (req, res) => {
  try {
    console.log("Received proof");

    const { proof, publicSignals } = req.body;

    const valid = await groth16.verify(vKey, publicSignals, proof);

    console.log("Verification result:", valid);

    res.json({ valid });
  } catch (e) {
    console.error(e);
    res.status(500).json({ error: "verification failed" });
  }
});

app.listen(5000, "0.0.0.0", () => {
  console.log("ZK Verifier running on http://localhost:5000");
});
