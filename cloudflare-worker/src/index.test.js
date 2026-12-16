import test from "node:test";
import assert from "node:assert/strict";
import worker from "./index.js";

function makeRequest(path, { method = "GET", body, ip = "198.51.100.10" } = {}) {
  return new Request(`https://saathi.test${path}`, {
    method,
    headers: {
      "CF-Connecting-IP": ip,
      ...(body === undefined ? {} : { "Content-Type": "application/json" }),
    },
    ...(body === undefined ? {} : { body }),
  });
}

test("health endpoint reports AI binding availability", async () => {
  const response = await worker.fetch(makeRequest("/health"), { AI: {} });
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { ok: true, ai_configured: true });
});

test("unknown paths return 404", async () => {
  const response = await worker.fetch(makeRequest("/unknown"), { AI: {} });
  assert.equal(response.status, 404);
});

test("chat refuses requests when AI binding is missing", async () => {
  const response = await worker.fetch(makeRequest("/chat", {
    method: "POST",
    body: JSON.stringify({ message: "નમસ્તે" }),
    ip: "198.51.100.11",
  }), {});
  assert.equal(response.status, 503);
});

test("chat rejects malformed JSON and empty messages", async () => {
  const env = { AI: { run: async () => ({ response: "ok" }) } };
  const malformed = await worker.fetch(makeRequest("/chat", {
    method: "POST", body: "{", ip: "198.51.100.12",
  }), env);
  assert.equal(malformed.status, 400);

  const empty = await worker.fetch(makeRequest("/chat", {
    method: "POST", body: JSON.stringify({ message: "   " }), ip: "198.51.100.13",
  }), env);
  assert.equal(empty.status, 400);
});

test("chat calls the configured Gujarati model and returns its reply", async () => {
  let calledModel = "";
  let receivedMessages = [];
  const env = {
    AI: {
      run: async (model, input) => {
        calledModel = model;
        receivedMessages = input.messages;
        return { response: "નમસ્તે! હું સાથી છું." };
      },
    },
  };
  const response = await worker.fetch(makeRequest("/chat", {
    method: "POST",
    body: JSON.stringify({
      message: "નમસ્તે",
      messages: [{ role: "user", content: "મારું નામ ભાર્ગવ છે." }],
    }),
    ip: "198.51.100.14",
  }), env);

  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { reply: "નમસ્તે! હું સાથી છું." });
  assert.equal(calledModel, "@cf/zai-org/glm-4.7-flash");
  assert.equal(receivedMessages.at(-1).content, "નમસ્તે");
  assert.equal(receivedMessages[0].role, "system");
});


test("chat rejects oversized bodies even when content-length is absent", async () => {
  const response = await worker.fetch(makeRequest("/chat", {
    method: "POST",
    body: JSON.stringify({ message: "નમસ્તે", padding: "x".repeat(65_000) }),
    ip: "198.51.100.99",
  }), { AI: { run: async () => ({ response: "should not run" }) } });
  assert.equal(response.status, 413);
  assert.deepEqual(await response.json(), { error: "Request too large" });
});

test("chat converts model failures into a safe Gujarati error", async () => {
  const response = await worker.fetch(makeRequest("/chat", {
    method: "POST",
    body: JSON.stringify({ message: "નમસ્તે" }),
    ip: "198.51.100.98",
  }), { AI: { run: async () => { throw new Error("private provider detail"); } } });
  assert.equal(response.status, 502);
  assert.deepEqual(await response.json(), {
    error: "AI સેવા અત્યારે જવાબ આપી શકતી નથી. થોડી વાર પછી ફરી પ્રયાસ કરો.",
  });
});
