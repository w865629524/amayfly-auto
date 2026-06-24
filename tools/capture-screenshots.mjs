import fs from "node:fs/promises";
import http from "node:http";

const baseUrl = "http://127.0.0.1:8080";
const devtoolsUrl = "http://127.0.0.1:9222";
const outputDir = "docs/screenshots";

function requestJson(url, method = "GET") {
  return new Promise((resolve, reject) => {
    const req = http.request(url, { method }, (res) => {
      let body = "";
      res.setEncoding("utf8");
      res.on("data", (chunk) => {
        body += chunk;
      });
      res.on("end", () => {
        if (res.statusCode < 200 || res.statusCode >= 300) {
          reject(new Error(`${method} ${url} failed with ${res.statusCode}: ${body}`));
          return;
        }
        resolve(JSON.parse(body));
      });
    });
    req.on("error", reject);
    req.end();
  });
}

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

async function connectToPage() {
  const target = await requestJson(`${devtoolsUrl}/json/new?about:blank`, "PUT");
  const ws = new WebSocket(target.webSocketDebuggerUrl);
  await new Promise((resolve, reject) => {
    ws.addEventListener("open", resolve, { once: true });
    ws.addEventListener("error", reject, { once: true });
  });

  let id = 0;
  const pending = new Map();
  const events = [];
  ws.addEventListener("message", (event) => {
    const message = JSON.parse(event.data);
    if (message.id && pending.has(message.id)) {
      const { resolve, reject } = pending.get(message.id);
      pending.delete(message.id);
      if (message.error) {
        reject(new Error(`${message.error.message}: ${message.error.data ?? ""}`));
      } else {
        resolve(message.result ?? {});
      }
      return;
    }
    if (message.method === "Runtime.consoleAPICalled" || message.method === "Log.entryAdded") {
      events.push(message);
    }
  });

  function command(method, params = {}) {
    const commandId = ++id;
    ws.send(JSON.stringify({ id: commandId, method, params }));
    return new Promise((resolve, reject) => {
      pending.set(commandId, { resolve, reject });
    });
  }

  await command("Page.enable");
  await command("Runtime.enable");
  await command("Log.enable");
  return { command, events, close: () => ws.close() };
}

async function main() {
  await fs.mkdir(outputDir, { recursive: true });
  const page = await connectToPage();
  const report = [];

  async function evaluate(expression) {
    const result = await page.command("Runtime.evaluate", {
      expression,
      awaitPromise: true,
      returnByValue: true,
    });
    return result.result?.value;
  }

  async function navigate(path, name, options = {}) {
    const width = options.width ?? 1440;
    const height = options.height ?? 1000;
    await page.command("Emulation.setDeviceMetricsOverride", {
      width,
      height,
      deviceScaleFactor: 1,
      mobile: Boolean(options.mobile),
    });
    await page.command("Page.navigate", { url: `${baseUrl}${path}` });
    await sleep(900);
    const title = await evaluate("document.title");
    const url = await evaluate("location.href");
    const bodyText = await evaluate("document.body ? document.body.innerText.slice(0, 500) : \"\"");
    const shot = await page.command("Page.captureScreenshot", {
      format: "png",
      fromSurface: true,
      captureBeyondViewport: true,
    });
    const file = `${outputDir}/${name}.png`;
    await fs.writeFile(file, Buffer.from(shot.data, "base64"));
    report.push({ name, file, title, url, width, height, bodyText });
  }

  await navigate("/", "home-desktop");
  await navigate("/login", "login-desktop");
  await navigate("/posts/welcome", "post-detail-desktop");

  await page.command("Page.navigate", { url: `${baseUrl}/login` });
  await sleep(600);
  await evaluate(`
    (() => {
      document.querySelector("input[name=username]").value = "admin";
      document.querySelector("input[name=password]").value = "admin123456";
      document.querySelector("form").requestSubmit();
      return true;
    })()
  `);
  await sleep(1200);
  await navigate("/admin", "admin-dashboard-desktop");
  await navigate("/admin/profile", "admin-profile-desktop");
  await navigate("/admin/users/new", "admin-create-user-desktop");
  await navigate("/", "home-mobile", { width: 390, height: 844, mobile: true });

  const logs = page.events
    .map((event) => {
      if (event.method === "Runtime.consoleAPICalled") {
        return {
          type: event.params.type,
          args: event.params.args?.map((arg) => arg.value ?? arg.description).join(" "),
        };
      }
      return {
        type: event.params.entry?.level,
        args: event.params.entry?.text,
      };
    })
    .filter((entry) => entry.type === "error" || entry.type === "warning" || entry.type === "warn");

  page.close();
  console.log(JSON.stringify({ report, logs }, null, 2));
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
