# Essai : chat de famille (rien dans l'application)

Cloudflare Workers + Durable Objects (SQLite), offre gratuite. Page web d'essai, faux messages seulement.

- `npm install`, puis `npm run essai` (serveur réel de Cloudflare sur la machine, aucun compte) et `node essai-ecran.cjs` (deux téléphones Chromium).
- En local : mettre `CLE_ADMIN=<48 caractères au hasard>` dans `.dev.vars` (jamais dans le dépôt), puis `npm run local`.
- Inviter : `POST /api/admin/inviter {"nom":"…"}` avec `Authorization: Bearer <CLE_ADMIN>` rend le lien personnel. Le refaire coupe l'ancien.
- Sauvegarde : `GET /api/admin/export` (messages ; les fichiers se relisent un à un).
- En ligne : `npx wrangler deploy` puis `npx wrangler secret put CLE_ADMIN`. Demande un compte Cloudflare (son oui, ses conditions).

Pas fait : envoi d’un fichier sans internet (il faut réessayer), notifications, chiffrement de bout en bout (l'hébergeur peut lire), intégration dans l'application Android, copie automatique hors de Cloudflare.
