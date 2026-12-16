const MODEL = "@cf/zai-org/glm-4.7-flash";
const MAX_MESSAGE_CHARS = 4000;
const MAX_REQUEST_BYTES = 64_000;
const MAX_HISTORY_ITEMS = 12;
const WINDOW_MS = 60_000;
const MAX_REQUESTS_PER_WINDOW = 8;
const MAX_TRACKED_IPS = 2000;

// Best-effort per-isolate throttle. This is not a substitute for platform-level
// rate limiting; it only reduces accidental bursts in a small prototype.
const requestBuckets = new Map();

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store",
    },
  });
}

function allowedByLocalThrottle(ip) {
  const now = Date.now();
  for (const [key, bucket] of requestBuckets) {
    if (now - bucket.startedAt >= WINDOW_MS) requestBuckets.delete(key);
  }
  const old = requestBuckets.get(ip);
  if (!old) {
    if (requestBuckets.size >= MAX_TRACKED_IPS) {
      const oldestKey = requestBuckets.keys().next().value;
      if (oldestKey !== undefined) requestBuckets.delete(oldestKey);
    }
    requestBuckets.set(ip, { startedAt: now, count: 1 });
    return true;
  }
  if (old.count >= MAX_REQUESTS_PER_WINDOW) return false;
  old.count += 1;
  return true;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "GET" && url.pathname === "/health") {
      return json({ ok: true, ai_configured: Boolean(env.AI) });
    }
    if (request.method !== "POST" || url.pathname !== "/chat") {
      return json({ error: "Not found" }, 404);
    }
    if (!env.AI) return json({ error: "AI binding is not configured" }, 503);

    const ip = request.headers.get("CF-Connecting-IP") || "unknown";
    if (!allowedByLocalThrottle(ip)) {
      return json({ error: "થોડી વાર પછી ફરી પ્રયાસ કરો." }, 429);
    }

    const declaredLength = Number(request.headers.get("content-length") || "0");
    if (declaredLength > MAX_REQUEST_BYTES) return json({ error: "Request too large" }, 413);

    let body;
    try {
      const rawBody = await request.text();
      if (new TextEncoder().encode(rawBody).byteLength > MAX_REQUEST_BYTES) {
        return json({ error: "Request too large" }, 413);
      }
      body = JSON.parse(rawBody);
    } catch {
      return json({ error: "Invalid JSON" }, 400);
    }

    const message = typeof body.message === "string" ? body.message.trim() : "";
    if (!message || message.length > MAX_MESSAGE_CHARS) {
      return json({ error: "સંદેશ ખાલી છે અથવા ખૂબ લાંબો છે." }, 400);
    }

    const history = Array.isArray(body.messages) ? body.messages : [];
    const safeHistory = history.slice(-MAX_HISTORY_ITEMS).flatMap((item) => {
      if (!item || !["user", "assistant"].includes(item.role) ||
          typeof item.content !== "string") return [];
      const content = item.content.trim().slice(0, MAX_MESSAGE_CHARS);
      return content ? [{ role: item.role, content }] : [];
    });

    // Do not log prompts or conversation content. Conversations are processed
    // for this response only and are not stored by this Worker.
    const messages = [
      {
        role: "system",
        content: "તમારું નામ સાથી છે. તમે ગુજરાતી ભાષામાં સ્વાભાવિક, સ્પષ્ટ અને મદદરૂપ રીતે જવાબ આપો. વપરાશકર્તા ગુજરાતી લખે તો ગુજરાતી જવાબ આપો. અજાણી માહિતી અંગે ખાતરીપૂર્વક ખોટો દાવો ન કરો. જવાબ સંક્ષિપ્ત અને સરળ રાખો.",
      },
      ...safeHistory.filter((item) => item.content !== message),
      { role: "user", content: message },
    ];

    try {
      const result = await env.AI.run(MODEL, {
        messages,
        max_tokens: 512,
      });
      const reply = typeof result?.response === "string"
        ? result.response.trim()
        : typeof result?.output_text === "string"
          ? result.output_text.trim()
          : "";
      if (!reply) return json({ error: "AI returned an empty response" }, 502);
      return json({ reply });
    } catch {
      return json({ error: "AI સેવા અત્યારે જવાબ આપી શકતી નથી. થોડી વાર પછી ફરી પ્રયાસ કરો." }, 502);
    }
  },
};
