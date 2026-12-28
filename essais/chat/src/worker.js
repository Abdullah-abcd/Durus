// Chat de famille, ESSAI. Un Durable Object pour les messages, un par fichier.
// Rien ne s'efface : aucune route ne supprime un message ou un fichier.
import { DurableObject } from "cloudflare:workers";

const MAX_FICHIER = 10 * 1024 * 1024;
const MAX_TOTAL = 4 * 1024 * 1024 * 1024; // l'offre gratuite donne 5 Go : on s'arrête avant
const MORCEAU = 1024 * 1024;
const UUID = /^[0-9a-f-]{36}$/;

const json = (o, status = 200) => Response.json(o, { status, headers: { "cache-control": "no-store" } });
const refus = (erreur, status) => json({ erreur }, status);

async function empreinte(texte) {
  const h = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(texte));
  return [...new Uint8Array(h)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

export class Famille extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.sql = ctx.storage.sql;
    this.sql.exec(`
      CREATE TABLE IF NOT EXISTS membres(id INTEGER PRIMARY KEY, nom TEXT UNIQUE NOT NULL, cle TEXT UNIQUE NOT NULL);
      CREATE TABLE IF NOT EXISTS messages(id INTEGER PRIMARY KEY, cid TEXT NOT NULL, de INTEGER NOT NULL, a INTEGER,
        texte TEXT NOT NULL, fichier TEXT, quand INTEGER NOT NULL, UNIQUE(de, cid));
      CREATE TABLE IF NOT EXISTS fichiers(id TEXT PRIMARY KEY, de INTEGER NOT NULL, nom TEXT NOT NULL,
        type TEXT NOT NULL, taille INTEGER NOT NULL);
    `);
  }

  un(q, ...p) { return this.sql.exec(q, ...p).toArray()[0] ?? null; }
  tout(q, ...p) { return this.sql.exec(q, ...p).toArray(); }

  // Crée la personne, ou refait son lien (l'ancien ne marche plus, l'historique reste).
  async inviter(nom) {
    const cle = [...crypto.getRandomValues(new Uint8Array(24))].map((b) => b.toString(16).padStart(2, "0")).join("");
    const h = await empreinte(cle);
    this.sql.exec("INSERT INTO membres(nom, cle) VALUES(?, ?) ON CONFLICT(nom) DO UPDATE SET cle = excluded.cle", nom, h);
    const { id } = this.un("SELECT id FROM membres WHERE nom = ?", nom);
    for (const ws of this.ctx.getWebSockets(String(id))) ws.close(4001, "lien refait");
    this.diffuser(null, { type: "membres" });
    return { id, cle };
  }

  async qui(cle) {
    return this.un("SELECT id, nom FROM membres WHERE cle = ?", await empreinte(cle));
  }

  membres() { return this.tout("SELECT id, nom FROM membres ORDER BY id"); }

  messages(moi, apres) {
    return this.tout(
      `SELECT m.id, m.cid, m.de, m.a, m.texte, m.quand, m.fichier, f.nom AS fnom, f.taille AS ftaille, f.type AS ftype
       FROM messages m LEFT JOIN fichiers f ON f.id = m.fichier
       WHERE m.id > ? AND (m.a IS NULL OR m.a = ? OR m.de = ?) ORDER BY m.id LIMIT 500`, apres, moi, moi);
  }

  // Le même cid renvoyé (réseau coupé) ne crée pas de doublon.
  envoyer(moi, { cid, a, texte, fichier }) {
    if (typeof cid !== "string" || !cid || cid.length > 64) return { erreur: "cid" };
    if (typeof texte !== "string" || texte.length > 4000) return { erreur: "texte trop long" };
    if (a !== null && !this.un("SELECT 1 AS x FROM membres WHERE id = ?", a)) return { erreur: "destinataire inconnu" };
    if (fichier !== null && !this.un("SELECT 1 AS x FROM fichiers WHERE id = ? AND de = ?", fichier, moi)) return { erreur: "fichier inconnu" };
    if (!texte.trim() && fichier === null) return { erreur: "vide" };
    const deja = this.un("SELECT id FROM messages WHERE de = ? AND cid = ?", moi, cid);
    if (deja) return { id: deja.id, deja: true };
    this.sql.exec("INSERT INTO messages(cid, de, a, texte, fichier, quand) VALUES(?,?,?,?,?,?)",
      cid, moi, a, texte, fichier, Date.now());
    const { id } = this.un("SELECT id FROM messages WHERE de = ? AND cid = ?", moi, cid);
    this.diffuser(a === null ? null : [a, moi], { type: "nouveau" });
    return { id };
  }

  ficheFichier(moi, id) {
    return this.un(
      `SELECT nom, type, taille FROM fichiers f WHERE id = ? AND (de = ? OR EXISTS(
         SELECT 1 FROM messages m WHERE m.fichier = f.id AND (m.a IS NULL OR m.a = ? OR m.de = ?)))`, id, moi, moi, moi);
  }

  // Réserve la place avant d'écrire le fichier ; jamais deux fois le même identifiant.
  reserver(moi, id, nom, type, taille) {
    const f = this.un("SELECT de, taille FROM fichiers WHERE id = ?", id);
    if (f) return f.de === moi && f.taille === taille ? { ok: true } : { erreur: "identifiant pris" };
    if (this.un("SELECT COALESCE(SUM(taille),0) AS t FROM fichiers").t + taille > MAX_TOTAL) return { erreur: "plus de place" };
    this.sql.exec("INSERT INTO fichiers(id, de, nom, type, taille) VALUES(?,?,?,?,?)", id, moi, nom, type, taille);
    return { ok: true };
  }

  // Copie complète, pour une sauvegarde hors de Cloudflare (sans les clés).
  exporter() {
    return { membres: this.membres(), messages: this.tout("SELECT * FROM messages ORDER BY id"), fichiers: this.tout("SELECT * FROM fichiers") };
  }

  async fetch(request) {
    const [client, serveur] = Object.values(new WebSocketPair());
    this.ctx.acceptWebSocket(serveur, [request.headers.get("x-membre")]);
    this.ctx.setWebSocketAutoResponse(new WebSocketRequestResponsePair("ping", "pong"));
    return new Response(null, { status: 101, webSocket: client, headers: { "sec-websocket-protocol": "durus" } });
  }

  diffuser(ids, evenement) {
    const cibles = ids === null ? this.ctx.getWebSockets() : [...new Set(ids)].flatMap((i) => this.ctx.getWebSockets(String(i)));
    for (const ws of cibles) { try { ws.send(JSON.stringify(evenement)); } catch { /* fermé */ } }
  }

  webSocketMessage() {}
  webSocketClose(ws) { try { ws.close(); } catch { /* déjà fermé */ } }
}

export class Fichier extends DurableObject {
  ecrire(tampon) {
    const sql = this.ctx.storage.sql;
    sql.exec("CREATE TABLE IF NOT EXISTS morceaux(n INTEGER PRIMARY KEY, d BLOB NOT NULL)");
    this.ctx.storage.transactionSync(() => {
      for (let n = 0; n * MORCEAU < tampon.byteLength; n++)
        sql.exec("INSERT OR IGNORE INTO morceaux(n, d) VALUES(?, ?)", n, tampon.slice(n * MORCEAU, (n + 1) * MORCEAU));
    });
  }

  lire() {
    const morceaux = this.ctx.storage.sql.exec("SELECT d FROM morceaux ORDER BY n").toArray();
    return new Response(new Blob(morceaux.map((m) => m.d))).body;
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const chemin = url.pathname;
    const famille = env.FAMILLE.get(env.FAMILLE.idFromName("famille"));
    const porteur = (request.headers.get("authorization") ?? "").replace(/^Bearer /, "");

    if (chemin.startsWith("/api/admin/")) {
      if (!env.CLE_ADMIN || env.CLE_ADMIN.length < 24 || (await empreinte(porteur)) !== (await empreinte(env.CLE_ADMIN)))
        return refus("interdit", 403);
      if (chemin === "/api/admin/inviter" && request.method === "POST") {
        const nom = String((await request.json()).nom ?? "").trim();
        if (!nom || nom.length > 40) return refus("nom", 400);
        const { id, cle } = await famille.inviter(nom);
        return json({ id, nom, lien: `${url.origin}/#${cle}` });
      }
      if (chemin === "/api/admin/export") return json(await famille.exporter());
      return refus("inconnu", 404);
    }

    // Le WebSocket ne permet pas d'en-tête Authorization : la clé passe par le sous-protocole, pas par l'adresse.
    const direct = chemin === "/api/direct";
    const cle = direct ? (request.headers.get("sec-websocket-protocol") ?? "").split(",")[1]?.trim() : porteur;
    const moi = cle ? await famille.qui(cle) : null;
    if (!moi) return refus("lien non valable", 401);

    if (direct) {
      if (request.headers.get("upgrade") !== "websocket") return refus("websocket attendu", 426);
      const r = new Request(request);
      r.headers.set("x-membre", String(moi.id));
      return famille.fetch(r);
    }
    if (chemin === "/api/etat") return json({ moi, membres: await famille.membres() });
    if (chemin === "/api/messages" && request.method === "GET")
      return json(await famille.messages(moi.id, Number(url.searchParams.get("apres")) || 0));
    if (chemin === "/api/messages" && request.method === "POST") {
      const c = await request.json().catch(() => ({}));
      const r = await famille.envoyer(moi.id, { cid: c.cid, a: c.a ?? null, texte: c.texte ?? "", fichier: c.fichier ?? null });
      return r.erreur ? refus(r.erreur, 400) : json(r);
    }
    const id = chemin.match(/^\/api\/fichiers\/([^/]+)$/)?.[1];
    if (id && UUID.test(id)) {
      const depot = env.FICHIER.get(env.FICHIER.idFromName(id));
      if (request.method === "PUT") {
        if (Number(request.headers.get("content-length")) > MAX_FICHIER) return refus("plus de 10 Mo", 413);
        const tampon = await request.arrayBuffer();
        if (!tampon.byteLength) return refus("vide", 400);
        if (tampon.byteLength > MAX_FICHIER) return refus("plus de 10 Mo", 413);
        const nom = (url.searchParams.get("nom") || "fichier").slice(0, 120);
        const type = (url.searchParams.get("type") || "application/octet-stream").slice(0, 100);
        const r = await famille.reserver(moi.id, id, nom, type, tampon.byteLength);
        if (r.erreur) return refus(r.erreur, 409);
        await depot.ecrire(tampon);
        return json({ ok: true });
      }
      const fiche = await famille.ficheFichier(moi.id, id);
      if (!fiche) return refus("introuvable", 404);
      // Toujours en téléchargement : un fichier envoyé ne s'exécute jamais dans la page.
      return new Response(await depot.lire(), { headers: {
        "content-type": "application/octet-stream",
        "content-disposition": `attachment; filename*=UTF-8''${encodeURIComponent(fiche.nom)}`,
        "x-content-type-options": "nosniff",
      } });
    }
    return refus("inconnu", 404);
  },
};
