// Experiment server: stands in for graph.oculus.com while we find out what the Home actually asks.
// Logs every request (method, path, selected headers, body) to stdout and replies with an EMPTY, valid
// GraphQL answer, immediately (a dead endpoint would instead make the Home wait for timeouts).
//
//   node local-graph-server.js            plain HTTP  on 127.0.0.1:8765
//   node local-graph-server.js --tls DIR  HTTPS on 127.0.0.1:8765 with DIR/key.pem + DIR/cert.pem (self-signed)
//
// In TLS mode it also logs every TCP connection and every failed handshake (with the OpenSSL error code), because
// "the client connected and rejected our certificate" and "the client never connected" mean very different things.
// Reach it from the headset with:  adb reverse tcp:8765 tcp:8765
// Bodies may contain an access token: the log redacts access_token values.
const fs = require("fs");
const http = require("http");
const https = require("https");
const path = require("path");
const PORT = 8765;
const redact = (s) => String(s).replace(/(access_token=)[^&\s"]+/gi, "$1<redacted>");
const now = () => new Date().toISOString();

function handler(req, res) {
  const chunks = [];
  req.on("data", (c) => chunks.push(c));
  req.on("end", () => {
    const body = Buffer.concat(chunks).toString("utf8");
    const h = req.headers;
    const auth = h["authorization"] ? "present(" + String(h["authorization"]).split(" ")[0] + ")" : "absent";
    console.log(JSON.stringify({
      t: now(), ev: "request", method: req.method, url: redact(req.url), host: h.host, ua: h["user-agent"],
      auth, ctype: h["content-type"], len: body.length, body: redact(body).slice(0, 1500),
    }));
    res.writeHead(200, { "Content-Type": "application/json" });
    res.end(/graphqlbatch/.test(req.url) ? "{}" : JSON.stringify({ data: {} }));
  });
}

const tls = process.argv.indexOf("--tls");
let server;
if (tls > 0) {
  const dir = process.argv[tls + 1];
  server = https.createServer({ key: fs.readFileSync(path.join(dir, "key.pem")), cert: fs.readFileSync(path.join(dir, "cert.pem")) }, handler);
  server.on("connection", (s) => console.log(JSON.stringify({ t: now(), ev: "tcp-connection", from: s.remoteAddress + ":" + s.remotePort })));
  server.on("secureConnection", (s) => console.log(JSON.stringify({ t: now(), ev: "tls-handshake-ok", proto: s.getProtocol(), cipher: (s.getCipher() || {}).name })));
  server.on("tlsClientError", (err) => console.log(JSON.stringify({ t: now(), ev: "tls-client-error", code: err.code, msg: String(err.message).slice(0, 160) })));
} else {
  server = http.createServer(handler);
  server.on("connection", (s) => console.log(JSON.stringify({ t: now(), ev: "tcp-connection", from: s.remoteAddress + ":" + s.remotePort })));
}
server.listen(PORT, "127.0.0.1", () => console.log("listening " + (tls > 0 ? "HTTPS" : "HTTP") + " on 127.0.0.1:" + PORT));
