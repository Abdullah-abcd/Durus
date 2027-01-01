// Deux téléphones dans Chromium : liens personnels, direct, hors ligne, fichier, son. node essai-ecran.cjs <dossier-captures>
const { spawn } = require("node:child_process");
const fs = require("node:fs"), os = require("node:os"), assert = require("node:assert/strict");
const { chromium, devices } = require("playwright");
const PORT = 8798, U = `http://127.0.0.1:${PORT}`, ADMIN = require("node:crypto").randomBytes(24).toString("hex");
const sortie = process.argv[2] || os.tmpdir();
(async () => {
  const donnees = fs.mkdtempSync(`${os.tmpdir()}/chat-`);
  const s = spawn("node_modules/.bin/wrangler", ["dev", "--port", String(PORT), "--persist-to", donnees, "--var", `CLE_ADMIN:${ADMIN}`], { stdio: "ignore", detached: true });
  let nav;
  try {
    for (let i = 0; i < 100; i++) { try { await fetch(U); break; } catch { await new Promise((r) => setTimeout(r, 300)); } }
    const inviter = async (nom) => (await (await fetch(`${U}/api/admin/inviter`, { method: "POST", headers: { authorization: `Bearer ${ADMIN}` }, body: JSON.stringify({ nom }) })).json()).lien;
    const la = await inviter("Essai-Papa"), lb = await inviter("Essai-Sœur");
    nav = await chromium.launch();
    const erreurs = [];
    const tel = async (lien) => {
      const ctx = await nav.newContext({ ...devices["Pixel 7"], acceptDownloads: true });
      const p = await ctx.newPage();
      p.on("pageerror", (e) => erreurs.push(e.message));
      p.on("console", (m) => { if (m.type() === "error" && !/Failed to load|WebSocket|ERR_INTERNET/.test(m.text())) erreurs.push(m.text()); });
      p.on("dialog", (d) => { erreurs.push("alerte " + d.message()); d.dismiss(); });
      await p.goto(lien);
      return { ctx, p };
    };
    const a = await tel(la), b = await tel(lb);
    const famille = (p) => p.locator("#liste button", { hasText: "Famille" }).click();
    const dire = async (p, t) => { await p.fill("#texte", t); await p.keyboard.press("Enter"); };
    await famille(a.p); await famille(b.p);
    assert.ok(!a.p.url().includes("#"), "la clé doit disparaître de l'adresse");
    await a.p.click("#ecouter");
    await dire(a.p, "As-salam ! Message d'essai.");
    await b.p.getByText("As-salam ! Message d'essai.").waitFor();
    await dire(b.p, "Bien reçu <img src=x onerror=alert(1)> https://example.org/lien");
    await a.p.getByText("Bien reçu").waitFor();
    assert.equal(await a.p.locator("#fil img").count(), 0);
    assert.equal(await a.p.locator("#fil a").getAttribute("href"), "https://example.org/lien");
    assert.match(await a.p.locator("#ecouter").textContent(), /Pause/);
    console.log("ok direct dans les deux sens, lien cliquable, code non exécuté, son lancé en un appui");

    await a.ctx.setOffline(true);
    await dire(a.p, "écrit sans internet");
    await a.p.getByText("pas encore parti").waitFor();
    await a.p.screenshot({ path: `${sortie}/chat-hors-ligne.png` });
    await a.ctx.setOffline(false);
    await b.p.getByText("écrit sans internet").waitFor({ timeout: 40000 });
    await a.p.getByText("pas encore parti").waitFor({ state: "detached", timeout: 40000 });
    assert.equal(await b.p.getByText("écrit sans internet").count(), 1);
    console.log("ok écrit sans internet : parti tout seul au retour, une seule fois");

    await a.p.setInputFiles("#fichier", { name: "cours-essai.pdf", mimeType: "application/pdf", buffer: Buffer.from("%PDF faux") });
    const bouton = b.p.getByRole("button", { name: /cours-essai\.pdf/ });
    await bouton.waitFor();
    const [dl] = await Promise.all([b.p.waitForEvent("download"), bouton.click()]);
    assert.equal(fs.readFileSync(await dl.path(), "utf8"), "%PDF faux");
    console.log("ok fichier envoyé et ouvert sur l'autre téléphone");
    await b.p.screenshot({ path: `${sortie}/chat-famille.png` });

    await b.p.reload();
    await b.p.locator("#liste").getByText("Essai-Papa").waitFor();
    await b.p.screenshot({ path: `${sortie}/chat-liste.png` });
    await b.p.locator("#liste button", { hasText: "Essai-Papa" }).click();
    await dire(b.p, "rien que pour toi");
    await a.p.goBack();
    await a.p.locator("#liste").getByText("rien que pour toi").waitFor();
    console.log("ok réouverture et message à une seule personne");
    // Cas trouvés par le testeur (28/12).
    await a.p.locator("#liste button", { hasText: "Essai-Sœur" }).click();
    await a.p.fill("#texte", "brouillon privé");
    await a.p.goBack();
    await famille(a.p);
    assert.equal(await a.p.inputValue("#texte"), "");
    await a.p.goBack();
    console.log("ok un brouillon privé ne passe pas dans le groupe");

    await b.p.goBack(); await famille(b.p); await famille(a.p);
    // Même téléphone : Papa écrit hors ligne dans deux onglets, puis le lien de Sœur est ouvert.
    const a2 = await a.ctx.newPage(); await a2.goto(U); await famille(a2);
    await a.p.evaluate(() => navigator.serviceWorker.ready);
    await a.ctx.setOffline(true);
    await dire(a.p, "onglet un"); await dire(a2, "onglet deux");
    await a2.close();
    await a.p.reload(); await famille(a.p);
    await a.p.getByText("onglet un").waitFor(); await a.p.getByText("onglet deux").waitFor();
    console.log("ok hors ligne : la page se rouvre, deux onglets ne perdent rien");
    await a.p.close();
    await a.ctx.setOffline(false);
    const soeurSurLeMeme = await a.ctx.newPage(); await soeurSurLeMeme.goto(lb); await famille(soeurSurLeMeme);
    await soeurSurLeMeme.waitForTimeout(2000);
    assert.equal(await b.p.getByText("onglet un").count(), 0, "rien ne doit partir sous un autre nom");
    const la2 = await inviter("Essai-Papa");
    const neuf = await a.ctx.newPage(); await neuf.goto(la2);
    await b.p.getByText("onglet un").waitFor({ timeout: 30000 }); await b.p.getByText("onglet deux").waitFor();
    assert.match(await b.p.locator("#fil li", { hasText: "onglet un" }).textContent(), /Essai-Papa/);
    console.log("ok jamais envoyé sous un autre nom ; un nouveau lien ne perd pas les messages en attente");

    for (let i = 0; i < 30; i++) await dire(b.p, `ligne ${i}`);
    await famille(neuf); await neuf.getByText("ligne 29").waitFor();
    await neuf.evaluate(() => { document.querySelector("main").scrollTop = 0; });
    await dire(b.p, "arrive pendant la lecture"); await neuf.getByText("arrive pendant la lecture").waitFor({ state: "attached" });
    assert.equal(await neuf.evaluate(() => document.querySelector("main").scrollTop), 0);
    console.log("ok un message qui arrive n'interrompt pas la lecture");
    assert.deepEqual(erreurs, []);
    console.log("ok aucune erreur dans la page");
  } finally {
    await nav?.close();
    process.kill(-s.pid, "SIGKILL");
    fs.rmSync(donnees, { recursive: true, force: true });
  }
})().catch((e) => { console.error(e); process.exit(1); });
