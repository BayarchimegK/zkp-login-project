export default async function handler(req, res) {
  const backend = process.env.BACKEND_URL || "http://localhost:8081";
  const url = `${backend}/api/register`;

  try {
    const method = req.method || "POST";
    const body = method === "POST" ? req.body : undefined;

    const backendRes = await fetch(url, {
      method,
      headers: { "Content-Type": "application/json" },
      body: body ? JSON.stringify(body) : undefined,
    });

    const data = await backendRes.json().catch(() => null);
    res.status(backendRes.status).json(data || { success: backendRes.ok });
  } catch (err) {
    res.status(500).json({ success: false, error: "Proxy error" });
  }
}
