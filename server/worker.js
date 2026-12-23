// Sixbell Studios badge server (Cloudflare Worker + D1). Bind a D1 database to the variable name DB.
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export default {
  async fetch(request, env) {
    if (request.method !== "POST" || new URL(request.url).pathname !== "/presence")
      return new Response("Sixbell badge server");
    if (env.LIMIT) {
      const ip = request.headers.get("CF-Connecting-IP") || "unknown";
      if (!(await env.LIMIT.limit({ key: ip })).success) return new Response("slow down", { status: 429 });
    }
    let b;
    try {
      const text = await request.text();
      if (text.length > 1000) return new Response("too big", { status: 413 });
      b = JSON.parse(text);
    } catch { return new Response("bad json", { status: 400 }); }
    if (!b || !UUID.test(b.uuid) || !/^[0-9a-f]{64}$/.test(b.server))
      return new Response("bad request", { status: 400 });
    const text = typeof b.text === "string" ? Array.from(b.text).slice(0, 2).join("") : "";
    const rgb = Number.isInteger(b.rgb) ? b.rgb & 0xffffff : 0xffaa00;
    const now = Math.floor(Date.now() / 1000);
    await env.DB.prepare("CREATE TABLE IF NOT EXISTS badges (uuid TEXT PRIMARY KEY, server TEXT, text TEXT, rgb INT, seen INT)").run();
    // forget players not seen for a day (only now and then, to save database writes)
    if (Math.random() < 0.01) await env.DB.prepare("DELETE FROM badges WHERE seen < ?").bind(now - 86400).run();
    await env.DB.prepare("INSERT OR REPLACE INTO badges VALUES (?, ?, ?, ?, ?)")
      .bind(b.uuid.toLowerCase(), b.server, text, rgb, now).run();
    const { results } = await env.DB.prepare("SELECT uuid, text, rgb FROM badges WHERE server = ? AND seen > ? LIMIT 500")
      .bind(b.server, now - 150).all();
    return Response.json(results);
  },
};
