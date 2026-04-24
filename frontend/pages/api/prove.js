import { groth16 } from "snarkjs";
import path from "path";
import * as circomlib from "circomlibjs";

function strToBigInt(s) {
  let res = BigInt(0);
  for (let i = 0; i < s.length; i++) {
    res = res * BigInt(257) + BigInt(s.charCodeAt(i));
  }
  return res;
}

export default async function handler(req, res) {
  if (req.method !== "POST") return res.status(405).end();

  const { identity = "demo-identity", nullifier = "demo-nullifier" } =
    req.body || {};

  try {
    const poseidon = circomlib.poseidon;

    const secret = strToBigInt(String(identity));
    const salt = strToBigInt("0"); // fixed salt for demo; change as needed

    const identityHash = poseidon([secret, salt]);
    const commitment = poseidon([identityHash, BigInt(0)]);
    const externalNullifier = strToBigInt(String(nullifier));

    const input = {
      secret: secret.toString(),
      salt: salt.toString(),
      pathElements: new Array(20).fill("0"),
      pathIndices: new Array(20).fill("0"),
      root: commitment.toString(),
      externalNullifier: externalNullifier.toString(),
    };

    const wasmPath = path.join(
      process.cwd(),
      "..",
      "circuit",
      "zklogin_js",
      "zklogin.wasm",
    );
    const zkeyPath = path.join(
      process.cwd(),
      "..",
      "circuit",
      "zklogin_final.zkey",
    );

    const { proof, publicSignals } = await groth16.fullProve(
      input,
      wasmPath,
      zkeyPath,
    );

    res.status(200).json({ proof, publicSignals });
  } catch (err) {
    console.error("prove error", err);
    res.status(500).json({ error: String(err) });
  }
}
