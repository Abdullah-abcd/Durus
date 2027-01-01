// Serveur d'essai : il ne garde que des messages, clés privées et progrès déjà chiffrés par le téléphone.
// Aucun code à taper : un membre invite (lien à usage unique, 7 jours). Variable : ANDROID_CERT (empreinte publique de l'appli, pour la clé d'accès).
import { DurableObject } from "cloudflare:workers";

const json = (o, status = 200) => Response.json(o, { status, headers: { "cache-control": "no-store" } });
const sha = async (s) => [...new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s)))]
  .map((b) => b.toString(16).padStart(2, "0")).join("");
const page = (jeton, hote) => new Response(`<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width">
<title>Invitation</title><body style="font:20px system-ui;margin:32px;color:#17221d"><h1 style="color:#1b7f5a">Tu es invité</h1>
<p>1. Installe l'application « Messages essai » (demande-la à la personne qui t'invite).</p><p>2. Puis touche ce bouton.</p>
<p><a style="display:block;text-align:center;background:#1b7f5a;color:#fff;padding:16px;border-radius:14px;text-decoration:none"
href="intent://${hote}/i/${jeton}#Intent;scheme=https;package=fr.durus.essai.messages;end">Ouvrir dans l'application</a></p></body>`,
  { headers: { "content-type": "text/html; charset=utf-8", "cache-control": "no-store", "referrer-policy": "no-referrer" } });
const texte = (v, max) => typeof v === "string" && v.length > 0 && v.length <= max;

export default {
  async fetch(req, env) {
    const url = new URL(req.url);
    if (url.pathname === "/.well-known/assetlinks.json") {
      return json(env.ANDROID_CERT ? [{
        relation: ["delegate_permission/common.get_login_creds", "delegate_permission/common.handle_all_urls"],
        target: { namespace: "android_app", package_name: "fr.durus.essai.messages", sha256_cert_fingerprints: [env.ANDROID_CERT] },
      }] : []);
    }
    const i = url.pathname.match(/^\/i\/([\w-]{10,60})$/);
    if (i) return page(i[1], url.host);
    return env.FAMILLE.get(env.FAMILLE.idFromName("famille")).fetch(req);
  },
};

export class Famille extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.sql = ctx.storage.sql;
    this.sql.exec(`
      CREATE TABLE IF NOT EXISTS membres(compte TEXT PRIMARY KEY, jeton TEXT, nom TEXT, pub TEXT, coffre TEXT,
        progres TEXT, remplace_par TEXT, garant TEXT, preuve TEXT);
      CREATE TABLE IF NOT EXISTS messages(seq INTEGER PRIMARY KEY AUTOINCREMENT, id TEXT, compte TEXT, env TEXT,
        UNIQUE(id, compte));
      CREATE TABLE IF NOT EXISTS invitations(jeton TEXT PRIMARY KEY, par TEXT, cree INTEGER);
      CREATE TABLE IF NOT EXISTS secours(id TEXT PRIMARY KEY, compte TEXT, demande TEXT, etat TEXT, cree INTEGER);
    `);
  }

  un(q, ...a) { return this.sql.exec(q, ...a).toArray()[0]; }

  // Seulement des conversations que la personne qui rend partage déjà avec l'ancien compte.
  copier(messages, moi, ancien, nouveau) {
    for (const x of Array.isArray(messages) ? messages.slice(0, 100) : []) {
      const partage = texte(x.id, 60) && texte(x.env, 60_000) &&
        this.un("SELECT 1 FROM messages a JOIN messages c ON a.id=c.id WHERE a.id=? AND a.compte=? AND c.compte=?", x.id, moi, ancien);
      if (partage) this.sql.exec("INSERT OR IGNORE INTO messages(id,compte,env) VALUES(?,?,?)", x.id, nouveau, x.env);
    }
  }

  async membre(req) {
    const [compte, jeton] = (req.headers.get("authorization") || "").replace("Bearer ", "").split(".");
    if (!compte || !jeton) return null;
    const m = this.un("SELECT * FROM membres WHERE compte=?", compte);
    return m && m.jeton === (await sha(jeton)) && !m.remplace_par ? m : null;
  }

  async fiche(b) {
    if (![b.compte, b.jeton].every((v) => texte(v, 100)) || !texte(b.nom, 40) || !texte(b.pub, 4000) || !texte(b.coffre, 8000)) return null;
    return [b.compte, await sha(b.jeton), b.nom.trim(), b.pub, b.coffre];
  }

  async fetch(req) {
    const url = new URL(req.url), p = url.pathname, m = req.method;
    if (Number(req.headers.get("content-length") || 0) > 1_500_000) return json({ erreur: "trop gros" }, 413);
    let b = {};
    if (m === "POST" || m === "PUT") {
      try { b = await req.json(); } catch { return json({ erreur: "json" }, 400); }
    }
    const vide = () => !this.un("SELECT 1 FROM membres LIMIT 1");
    if (p === "/etat" && m === "GET") return json({ vide: vide() });

    if (p === "/rejoindre" && m === "POST") {
      const f = await this.fiche(b);
      if (!f) return json({ erreur: "demande refusée" }, 409);
      // Réseau coupé juste après la création : la même demande repasse sans rien créer de plus.
      const deja = this.un("SELECT jeton FROM membres WHERE compte=?", f[0]);
      if (deja) return deja.jeton === f[1] ? json({ ok: true }) : json({ erreur: "demande refusée" }, 409);
      const invitation = await sha(String(b.invitation ?? ""));
      const valable = this.un("SELECT 1 FROM invitations WHERE jeton=? AND cree > ?", invitation, Date.now() - 7 * 86400_000);
      if (!vide() && !valable) return json({ erreur: "Cette invitation n'est plus valable. Demandes-en une nouvelle." }, 403);
      if (this.un("SELECT 1 FROM membres WHERE nom=? AND remplace_par IS NULL", f[2])) return json({ erreur: "nom déjà pris" }, 409);
      this.sql.exec("INSERT INTO membres(compte,jeton,nom,pub,coffre) VALUES(?,?,?,?,?)", ...f);
      this.sql.exec("DELETE FROM invitations WHERE jeton=?", invitation); // une seule personne par invitation
      return json({ ok: true });
    }

    // Nouveau téléphone sans son ancienne clé d'accès : il dépose une demande, un proche l'approuve après l'avoir vu.
    if (p === "/secours" && m === "POST") {
      const f = await this.fiche(b);
      if (!f || this.un("SELECT 1 FROM membres WHERE compte=?", f[0])) return json({ erreur: "demande refusée" }, 409);
      this.sql.exec("DELETE FROM secours WHERE cree < ?", Date.now() - 3600_000);
      if (this.un("SELECT COUNT(*) n FROM secours").n >= 20) return json({ erreur: "trop de demandes" }, 429);
      const id = crypto.randomUUID();
      this.sql.exec("INSERT INTO secours VALUES(?,?,?,?,?)", id, b.compte, JSON.stringify(f), "attente", Date.now());
      return json({ id });
    }

    const moi = await this.membre(req);
    if (!moi) {
      // La demande en attente peut seulement savoir si elle est acceptée.
      const s = p.startsWith("/secours/") && m === "GET" && this.un("SELECT etat FROM secours WHERE id=?", p.slice(9));
      return s ? json({ etat: s.etat }) : json({ erreur: "inconnu" }, 401);
    }

    if (p === "/inviter" && m === "POST") {
      this.sql.exec("DELETE FROM invitations WHERE cree < ?", Date.now() - 7 * 86400_000);
      const jeton = crypto.randomUUID().replaceAll("-", "");
      this.sql.exec("INSERT INTO invitations VALUES(?,?,?)", await sha(jeton), moi.compte, Date.now());
      return json({ jeton });
    }
    if (p === "/moi" && m === "GET") return json({ nom: moi.nom, coffre: moi.coffre, progres: moi.progres });
    if (p === "/progres" && m === "PUT") {
      if (!texte(b.progres, 200_000)) return json({ erreur: "progrès" }, 400);
      this.sql.exec("UPDATE membres SET progres=? WHERE compte=?", b.progres, moi.compte);
      return json({ ok: true });
    }
    if (p === "/membres" && m === "GET") {
      return json(this.sql.exec("SELECT compte,nom,pub,remplace_par,garant,preuve FROM membres").toArray());
    }
    if (p === "/messages" && m === "POST") {
      const ok = texte(b.id, 60) && texte(b.env, 60_000) && Array.isArray(b.pour) && b.pour.length > 0 && b.pour.length <= 50 &&
        b.pour.every((c) => this.un("SELECT 1 FROM membres WHERE compte=?", c));
      if (!ok) return json({ erreur: "message" }, 400);
      for (const c of new Set([moi.compte, ...b.pour])) {
        this.sql.exec("INSERT OR IGNORE INTO messages(id,compte,env) VALUES(?,?,?)", b.id, c, b.env);
      }
      return json({ ok: true });
    }
    if (p === "/messages" && m === "GET") {
      const apres = Number(url.searchParams.get("apres")) || 0;
      return json(this.sql.exec("SELECT seq,env FROM messages WHERE compte=? AND seq>? ORDER BY seq LIMIT 200", moi.compte, apres).toArray());
    }
    if (p.startsWith("/secours/") && m === "GET") {
      const s = this.un("SELECT demande,etat FROM secours WHERE id=? AND etat='attente'", p.slice(9));
      if (!s) return json({ erreur: "demande introuvable" }, 404);
      const [compte, , nom, pub] = JSON.parse(s.demande);
      return json({ compte, nom, pub });
    }
    // Un autre proche peut ensuite rendre aussi ce qu'il partageait.
    if (p === "/rendre" && m === "POST") {
      const ancien = this.un("SELECT compte FROM membres WHERE compte=? AND remplace_par=?", b.ancien, b.nouveau);
      if (!ancien) return json({ erreur: "membre" }, 400);
      this.copier(b.messages, moi.compte, b.ancien, b.nouveau);
      return json({ ok: true });
    }
    let r = p.match(/^\/secours\/([\w-]+)\/(messages|approuver)$/);
    if (r && m === "POST") {
      const s = this.un("SELECT * FROM secours WHERE id=? AND etat='attente' AND cree > ?", r[1], Date.now() - 3600_000);
      if (!s) return json({ erreur: "demande introuvable" }, 404);
      const ancien = this.un("SELECT * FROM membres WHERE compte=? AND remplace_par IS NULL", b.ancien);
      if (!ancien || ancien.compte === moi.compte) return json({ erreur: "membre" }, 400);
      const f = JSON.parse(s.demande);
      if (f[2].toLocaleLowerCase() !== ancien.nom.toLocaleLowerCase()) return json({ erreur: "ce code est à un autre nom" }, 400);
      if (r[2] === "messages") {
        this.copier(b.messages, moi.compte, ancien.compte, f[0]);
        return json({ ok: true });
      }
      if (!texte(b.preuve, 200)) return json({ erreur: "preuve" }, 400);
      this.ctx.storage.transactionSync(() => {
        this.sql.exec("INSERT INTO membres(compte,jeton,nom,pub,coffre,garant,preuve) VALUES(?,?,?,?,?,?,?)", f[0], f[1], ancien.nom, f[3], f[4], moi.compte, b.preuve);
        this.sql.exec("UPDATE membres SET remplace_par=? WHERE compte=?", f[0], ancien.compte);
        this.sql.exec("UPDATE secours SET etat='acceptee' WHERE id=?", s.id);
      });
      return json({ ok: true });
    }
    return json({ erreur: "?" }, 404);
  }
}
