// Experiment server: stands in for graph.oculus.com while we find out what the Home actually asks.
// Logs every request (method, path, selected headers, body) to stdout and replies with an EMPTY, valid
// GraphQL answer, immediately (a dead endpoint would instead make the Home wait for timeouts).
// Reach it from the headset with:  adb reverse tcp:8765 tcp:8765
// Bodies may contain an access token: the log redacts Authorization / access_token values.
const http = require("http");
const PORT = 8765;
const redact = (s) => String(s).replace(/(access_token=)[^&\s"]+/gi, "$1<redacted>");

http.createServer((req, res) => {
  const chunks = [];
  req.on("data", (c) => chunks.push(c));
  req.on("end", () => {
    const body = Buffer.concat(chunks).toString("utf8");
    const h = req.headers;
    const auth = h["authorization"] ? "present(" + String(h["authorization"]).split(" ")[0] + ")" : "absent";
    console.log(JSON.stringify({
      t: new Date().toISOString(), method: req.method, url: redact(req.url),
      host: h.host, ua: h["user-agent"], auth, ctype: h["content-type"], len: body.length,
      body: redact(body).slice(0, 1500),
    }));
    // Same shape for graphql and graphqlbatch; the environments query will be answered properly later.
    const wantsBatch = /graphqlbatch/.test(req.url);
    res.writeHead(200, { "Content-Type": "application/json" });
    res.end(wantsBatch ? "{}" : JSON.stringify({ data: {} }));
  });
}).listen(PORT, "127.0.0.1", () => console.log("listening on 127.0.0.1:" + PORT));
