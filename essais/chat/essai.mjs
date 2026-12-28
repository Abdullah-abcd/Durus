// Essai complet sur le vrai moteur de Cloudflare, lancé sur cette machine (aucun compte).
// node essai.mjs
import { spawn } from "node:child_process";
import { mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { randomBytes, randomUUID } from "node:crypto";
import assert from "node:assert/strict";

const PORT = 8799, U = `http://127.0.0.1:${PORT}`, ADMIN = randomBytes(24).toString("hex");
const donnees = mkdtempSync(`${tmpdir()}/chat-`);
let serveur;
async function demarrer() {
  serveur = spawn("node_modules/.bin/wrangler", ["dev", "--port", String(PORT), "--persist-to", donnees, "--var", `CLE_ADMIN:${ADMIN}`],
    { stdio: "ignore", detached: true });
  for (let i = 0; i < 100; i++) {
    try { await fetch(U); return; } catch { await new Promise((r) => setTimeout(r, 300)); }
  }
  throw new Error("le serveur ne démarre pas");
}
async function arreter() {
  process.kill(-serveur.pid, "SIGKILL"); // coupure brutale, comme une panne
  await new Promise((r) => setTimeout(r, 1500));
}
const api = (cle, chemin, opt = {}) => fetch(U + chemin, { ...opt, headers: { authorization: `Bearer ${cle}`, ...opt.headers } });
const envoyer = (cle, corps) => api(cle, "/api/messages", { method: "POST", body: JSON.stringify({ cid: randomUUID(), ...corps }) });
const lire = async (cle, apres = 0) => (await api(cle, `/api/messages?apres=${apres}`)).json();
let n = 0;
const ok = (nom) => console.log(`ok ${++n} ${nom}`);

try {
  await demarrer();
  const inviter = async (nom) => {
    const r = await (await api(ADMIN, "/api/admin/inviter", { method: "POST", body: JSON.stringify({ nom }) })).json();
    return { id: r.id, cle: r.lien.split("#")[1] };
  };
  const [a, b, c] = [await inviter("Essai-A"), await inviter("Essai-B"), await inviter("Essai-C")];
  assert.equal((await api("x".repeat(48), "/api/etat")).status, 401);
  assert.equal((await api(a.cle, "/api/admin/export")).status, 403);
  ok("sans lien valable : rien ; un membre n'est pas administrateur");

  const recu = new Promise((res) => {
    const ws = new WebSocket(`ws://127.0.0.1:${PORT}/api/direct`, ["durus", b.cle]);
    ws.onopen = () => envoyer(a.cle, { texte: "bonjour la famille (faux) https://example.org" });
    ws.onmessage = (e) => { ws.close(); res(JSON.parse(e.data)); };
  });
  assert.equal((await Promise.race([recu, new Promise((_, j) => setTimeout(j, 5000, new Error("rien en direct")))])).type, "nouveau");
  ok("message de groupe reçu en direct");

  await envoyer(a.cle, { a: b.id, texte: "secret d'essai entre A et B" });
  assert.equal((await lire(b.cle)).length, 2);
  assert.equal((await lire(c.cle)).length, 1);
  ok("un message à une personne reste entre les deux");

  const cid = randomUUID();
  await envoyer(a.cle, { cid, texte: "renvoyé deux fois" });
  await envoyer(a.cle, { cid, texte: "renvoyé deux fois" });
  assert.equal((await lire(a.cle)).filter((m) => m.cid === cid).length, 1);
  ok("renvoi après coupure : pas de doublon");

  const fid = randomUUID(), gros = randomBytes(10 * 1024 * 1024);
  const put = (cle, id, corps) => api(cle, `/api/fichiers/${id}?nom=essai.pdf&type=application/pdf`, { method: "PUT", body: corps });
  assert.equal((await put(a.cle, fid, gros)).status, 200);
  assert.equal((await api(c.cle, `/api/fichiers/${fid}`)).status, 404);
  await envoyer(a.cle, { a: b.id, texte: "", fichier: fid });
  const relu = Buffer.from(await (await api(b.cle, `/api/fichiers/${fid}`)).arrayBuffer());
  assert.ok(relu.equals(gros));
  assert.equal((await api(c.cle, `/api/fichiers/${fid}`)).status, 404);
  assert.equal((await put(a.cle, randomUUID(), randomBytes(10 * 1024 * 1024 + 1))).status, 413);
  assert.equal((await put(b.cle, fid, gros)).status, 409);
  ok("fichier de 10 Mo identique à l'arrivée, privé ; plus gros refusé ; impossible à écraser");

  for (let i = 0; i < 600; i++) assert.equal((await envoyer(b.cle, { texte: `faux message ${i}` })).status, 200);
  const page1 = await lire(a.cle), page2 = await lire(a.cle, page1.at(-1).id);
  const total = page1.length + page2.length;
  assert.equal(page1.length, 500);
  ok(`${total} messages relus en deux pages`);

  await arreter();
  await demarrer();
  const apres1 = await lire(a.cle), apres2 = await lire(a.cle, apres1.at(-1).id);
  assert.deepEqual([...apres1, ...apres2], [...page1, ...page2]);
  assert.ok(Buffer.from(await (await api(a.cle, `/api/fichiers/${fid}`)).arrayBuffer()).equals(gros));
  ok("serveur tué puis relancé : messages et fichier intacts");

  const a2 = await inviter("Essai-A");
  assert.equal(a2.id, a.id);
  assert.equal((await api(a.cle, "/api/etat")).status, 401);
  assert.equal((await lire(a2.cle)).length, 500);
  ok("téléphone perdu : nouveau lien, ancien coupé, historique gardé");

  const copie = await (await api(ADMIN, "/api/admin/export")).json();
  assert.equal(copie.messages.length, total);
  assert.ok(!JSON.stringify(copie).includes('"cle"'));
  ok("copie de sauvegarde complète, sans les clés");
} finally {
  await arreter();
  rmSync(donnees, { recursive: true, force: true });
}
