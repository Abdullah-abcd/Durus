const $ = (id) => document.getElementById(id);
// Le lien personnel porte la clé après le #. On la garde puis on l'enlève de l'adresse.
const neuve = location.hash.slice(1);
if (/^[0-9a-f]{48}$/.test(neuve)) {
  localStorage.cle = neuve;
  history.replaceState(null, "", location.pathname);
}
const cle = localStorage.cle;
const lire = (k, d) => { try { return JSON.parse(localStorage[k]) ?? d; } catch { return d; } };
const garder = (k, v) => { try { localStorage[k] = JSON.stringify(v); } catch { /* téléphone plein : le serveur garde tout */ } };

// Tout est rangé par personne : un autre lien ouvert sur le même téléphone ne mélange rien,
// et un nouveau lien pour la même personne retrouve ses messages pas encore partis.
let { moi, membres } = lire(`etat:${cle}`, { moi: null, membres: [] });
let messages = moi ? lire(`messages:${moi.id}`, []) : [];
// Un rangement par message en attente : deux onglets ne s'écrasent pas.
const attente = () => !moi ? [] : Object.keys(localStorage).filter((k) => k.startsWith(`attente:${moi.id}:`))
  .map((k) => lire(k, null)).filter(Boolean).sort((x, y) => x.quand - y.quand);
const cleAttente = (m) => `attente:${moi.id}:${m.cid}`;
function mettreEnAttente(a, texte, fichier) {
  const m = { cid: crypto.randomUUID(), a, texte, fichier, quand: Date.now() };
  try { localStorage[cleAttente(m)] = JSON.stringify(m); return true; }
  catch { alert("Téléphone plein : le message n'est pas gardé."); return false; }
}
const brouillons = new Map(); // ce qu'on tape reste dans sa conversation
let ouvert; // undefined = liste, null = groupe Famille, nombre = personne

// Les fichiers ont 10 minutes (réseau lent), le reste 20 secondes.
const api = (chemin, opt = {}, delai = 20000) =>
  fetch(chemin, { ...opt, headers: { authorization: `Bearer ${cle}`, ...opt.headers }, signal: AbortSignal.timeout(delai) });

function el(balise, texte, classe) {
  const e = document.createElement(balise);
  if (texte !== undefined) e.textContent = texte;
  if (classe) e.className = classe;
  return e;
}
const nomDe = (id) => membres.find((m) => m.id === id)?.nom ?? "?";
const dans = (m, conv) => conv === null ? m.a === null : m.a !== null && ((m.de === conv && m.a === moi.id) || (m.a === conv && m.de === moi.id));

function texteAvecLiens(parent, texte) {
  for (const bout of texte.split(/(https?:\/\/[^\s]+)/)) {
    if (/^https?:\/\//.test(bout)) {
      const a = el("a", bout);
      a.href = bout; a.target = "_blank"; a.rel = "noopener noreferrer";
      parent.append(a);
    } else parent.append(bout);
  }
}

async function telecharger(m) {
  let contenu;
  $("reseau").textContent = "réception du fichier…";
  try {
    const r = await api(`/api/fichiers/${m.fichier}`, {}, 600000);
    if (!r.ok) throw new Error();
    contenu = await r.blob();
  } catch {
    return alert("Fichier pas disponible. Réessaie.");
  } finally {
    $("reseau").textContent = "";
  }
  const a = el("a");
  a.href = URL.createObjectURL(contenu);
  a.download = m.fnom;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 60000);
}

function dessiner() {
  if (!cle || !moi) return;
  const liste = $("liste"), fil = $("fil");
  liste.hidden = ouvert !== undefined;
  fil.hidden = $("saisie").hidden = $("retour").hidden = ouvert === undefined;
  if (ouvert === undefined) {
    $("titre").textContent = `Chat · ${moi.nom}`;
    liste.replaceChildren(...[null, ...membres.map((m) => m.id).filter((i) => i !== moi.id)].map((conv) => {
      const dernier = messages.filter((m) => dans(m, conv)).at(-1);
      const b = el("button");
      b.append(el("b", conv === null ? "👨‍👩‍👧 Famille" : nomDe(conv)), el("small", dernier ? dernier.texte || dernier.fnom : "Aucun message"));
      b.onclick = () => { history.pushState({}, ""); ouvrir(conv); };
      const li = el("li"); li.append(b); return li;
    }));
    return;
  }
  $("titre").textContent = ouvert === null ? "Famille" : nomDe(ouvert);
  const vue = fil.parentElement;
  // On ne redescend que si on était déjà en bas (ou à l'ouverture) : la lecture n'est pas interrompue.
  const suivre = fil.dataset.conv !== String(ouvert) || vue.scrollHeight - vue.scrollTop - vue.clientHeight < 80;
  fil.dataset.conv = String(ouvert);
  const lignes = [...messages.filter((m) => dans(m, ouvert)), ...attente().filter((m) => m.a === ouvert).map((m) => ({ ...m, de: moi.id, enAttente: true }))];
  fil.replaceChildren(...lignes.map((m) => {
    const li = el("li", undefined, m.de === moi.id ? "moi" : "");
    if (ouvert === null && m.de !== moi.id) li.append(el("b", nomDe(m.de)));
    texteAvecLiens(li, m.texte);
    if (m.fichier && !m.enAttente) {
      const b = el("button", `📎 ${m.fnom} (${Math.max(1, Math.round(m.ftaille / 1024))} Ko)`);
      b.onclick = () => telecharger(m);
      li.append(b);
    }
    li.append(el("time", m.enAttente ? "⏳ pas encore parti" : new Date(m.quand).toLocaleString("fr-FR", { dateStyle: "short", timeStyle: "short" })));
    return li;
  }));
  if (suivre) vue.scrollTop = vue.scrollHeight;
}

let enCours = false, encore = false;
async function synchroniser() {
  if (!cle) return;
  if (enCours) { encore = true; return; }
  enCours = true;
  try {
    const e = await api("/api/etat");
    if (e.status === 401) return fermer("Ce lien ne marche plus. Demande un nouveau lien.");
    if (!e.ok) throw new Error();
    const avant = moi?.id;
    ({ moi, membres } = await e.json());
    garder(`etat:${cle}`, { moi, membres });
    if (avant !== moi.id) messages = lire(`messages:${moi.id}`, []);
    // D'abord envoyer ce qui attend, dans l'ordre ; le même cid ne crée jamais de doublon.
    for (const m of attente()) {
      const r = await api("/api/messages", { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify(m) });
      if (r.status >= 500 || r.status === 429 || r.status === 401) throw new Error();
      if (!r.ok) alert("Un message a été refusé : " + m.texte);
      localStorage.removeItem(cleAttente(m));
    }
    for (;;) {
      const r = await api(`/api/messages?apres=${messages.at(-1)?.id ?? 0}`);
      if (!r.ok) throw new Error();
      const neufs = await r.json();
      messages.push(...neufs);
      if (neufs.length < 500) break;
    }
    garder(`messages:${moi.id}`, messages);
    $("reseau").textContent = "";
  } catch {
    $("reseau").textContent = "hors ligne";
  } finally {
    enCours = false;
    dessiner();
    if (encore) { encore = false; synchroniser(); }
  }
}

let ws, dernierPong = 0;
function brancher() {
  if (ws && ws.readyState <= 1) return;
  const w = ws = new WebSocket(`${location.protocol === "https:" ? "wss" : "ws"}://${location.host}/api/direct`, ["durus", cle]);
  dernierPong = Date.now();
  w.onopen = () => synchroniser();
  w.onmessage = (e) => { dernierPong = Date.now(); if (e.data !== "pong") synchroniser(); };
  w.onclose = (e) => { if (w === ws && e.code !== 4001) $("reseau").textContent = "hors ligne"; };
}
// Une connexion peut mourir sans le dire : sans réponse, on la jette et on relit par le réseau normal.
function veiller() {
  if (ws && Date.now() - dernierPong > 25000) { ws.close(); ws = null; brancher(); synchroniser(); return; }
  if (ws?.readyState === 1) ws.send("ping"); else brancher();
  if (attente().length) synchroniser();
}
function fermer(message) {
  $("liste").replaceChildren(el("li", message));
  $("liste").hidden = false;
  $("fil").hidden = $("saisie").hidden = $("retour").hidden = true;
}

function ouvrir(conv) {
  if (ouvert !== undefined) brouillons.set(ouvert, $("texte").value);
  ouvert = conv;
  $("texte").value = conv === undefined ? "" : brouillons.get(conv) ?? "";
  delete $("fil").dataset.conv;
  dessiner();
}
$("retour").onclick = () => history.back();
onpopstate = () => ouvrir(undefined);

$("saisie").onsubmit = (e) => {
  e.preventDefault();
  const texte = $("texte").value.trim();
  if (!texte || !mettreEnAttente(ouvert, texte, null)) return;
  $("texte").value = "";
  dessiner();
  $("fil").parentElement.scrollTop = $("fil").parentElement.scrollHeight;
  synchroniser();
};

$("fichier").onchange = async () => {
  const f = $("fichier").files[0];
  $("fichier").value = "";
  if (!f) return;
  if (f.size > 10 * 1024 * 1024) return alert("Fichier trop gros : 10 Mo au maximum.");
  const id = crypto.randomUUID(), a = ouvert;
  $("reseau").textContent = "envoi du fichier…";
  try {
    const r = await api(`/api/fichiers/${id}?nom=${encodeURIComponent(f.name)}&type=${encodeURIComponent(f.type)}`, { method: "PUT", body: f }, 600000);
    if (!r.ok) throw new Error();
  } catch {
    $("reseau").textContent = "";
    return alert("Le fichier n'est pas parti. Réessaie.");
  }
  if (!mettreEnAttente(a, "", id)) return;
  synchroniser();
};

// Fausse leçon : montre qu'on écoute en un appui et que le son continue pendant qu'on écrit.
let son;
$("ecouter").onclick = () => {
  if (!son) {
    const hz = 8000, n = hz * 8, v = new DataView(new ArrayBuffer(44 + n * 2));
    const mot = (o, s) => [...s].forEach((c, i) => v.setUint8(o + i, c.charCodeAt(0)));
    mot(0, "RIFF"); v.setUint32(4, 36 + n * 2, true); mot(8, "WAVEfmt "); v.setUint32(16, 16, true);
    v.setUint16(20, 1, true); v.setUint16(22, 1, true); v.setUint32(24, hz, true); v.setUint32(28, hz * 2, true);
    v.setUint16(32, 2, true); v.setUint16(34, 16, true); mot(36, "data"); v.setUint32(40, n * 2, true);
    for (let i = 0; i < n; i++) {
      const t = i / hz, note = [262, 330, 392, 330][Math.floor(t / 2)];
      v.setInt16(44 + i * 2, 2500 * Math.sin(2 * Math.PI * note * t) * Math.sin(Math.PI * (t % 2) / 2), true);
    }
    son = new Audio(URL.createObjectURL(new Blob([v], { type: "audio/wav" })));
    son.loop = true;
  }
  if (son.paused) son.play(); else son.pause();
  $("ecouter").textContent = son.paused ? "▶ Écouter une leçon (son d'essai)" : "⏸ Pause (son d'essai)";
};

if (!cle) fermer("Ouvre ton lien personnel pour entrer.");
else {
  dessiner();
  brancher();
  synchroniser();
  addEventListener("online", () => { brancher(); synchroniser(); });
  addEventListener("visibilitychange", () => { if (!document.hidden) { brancher(); synchroniser(); } });
  setInterval(veiller, 10000);
  // Garde la page sur le téléphone : elle s'ouvre aussi sans internet.
  navigator.serviceWorker?.register("sw.js");
}
