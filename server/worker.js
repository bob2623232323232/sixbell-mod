// Sixbell Studios badge server (Cloudflare Worker + D1). Bind a D1 database to the variable name DB.
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export default {
  async fetch(request, env) {
    if (request.method !== "POST" || new URL(request.url).pathname !== "/presence")
      return new Response(env.DB ? "Sixbell badge server: ready" : "Sixbell badge server: add a D1 binding called DB");
    if (!env.DB) return new Response("no database", { status: 500 });
    let b;
    try { b = await request.json(); } catch { return new Response("bad json", { status: 400 }); }
    if (!b || (b.uuid !== undefined && !UUID.test(b.uuid)) || !/^[0-9a-f]{64}$/.test(b.server))
      return new Response("bad request", { status: 400 });
    const small = (n) => (Number.isInteger(n) && n >= 0 && n < 16 ? n : 0);
    const now = Math.floor(Date.now() / 1000);
    await env.DB.prepare("CREATE TABLE IF NOT EXISTS p (uuid TEXT PRIMARY KEY, server TEXT, symbol INT, color INT, seen INT)").run();
    if (b.uuid) await env.DB.prepare("INSERT OR REPLACE INTO p VALUES (?, ?, ?, ?, ?)")
      .bind(b.uuid.toLowerCase(), b.server, small(b.symbol), small(b.color), now).run();
    const { results } = await env.DB.prepare("SELECT uuid, symbol, color FROM p WHERE server = ? AND seen > ? LIMIT 500")
      .bind(b.server, now - 150).all();
    return Response.json(results);
  },
};
