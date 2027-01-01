# Essai : messages chiffrés de la famille (application à part)

Demandé par la carte QG `durus--D-messages-prives` (« Oui, essaie », 30/12) : faux messages, 2 téléphones,
Cloudflare gratuit, Tink, clé d'accès Google. Rien dans l'application de la famille, rien publié.

- `android/core` : le coffre et les messages (Tink : HPKE, Ed25519, AES-GCM). `android/app` : l'application d'essai.
- `server` : Worker Cloudflare et Durable Object. Il ne reçoit que du chiffré et les clés publiques.
- Changer de téléphone : la clé d'accès (extension PRF) redonne le même secret, qui ouvre le coffre rangé sur le serveur.
- Clé d'accès perdue : un proche compare le code affiché, puis rechiffre pour le nouveau téléphone ce qu'il partage déjà.

## Sans code
La première personne d'un serveur neuf crée la famille. Ensuite un membre invite : lien ou QR, une seule fois, 7 jours.
Les progrès partent aussi, chiffrés, vers les proches (jamais affichés) pour pouvoir être rendus au secours.

## Essayer ici
    cd server && npm install && npm run dev
    cd android && SERVEUR=http://127.0.0.1:8797 gradle :core:test
    cd android && gradle :app:assembleDebug -Pserveur=https://<nom>.workers.dev     # vraie clé d'accès
Le serveur en ligne demande la variable `ANDROID_CERT` (empreinte SHA-256 de l'APK).

## Limites connues
- Pas de secret parfait passé (« forward secrecy ») : qui obtient la clé d'une personne lit tout son historique.
- Le serveur voit qui écrit à qui, quand, et la taille. Code non audité.
- La première clé publique vue d'un proche est crue : comparer le « code de sécurité » de vive voix.
- Un proche qui rend l'historique pourrait l'inventer : ces messages sont marqués « rendu par … ».
- Tout membre peut se porter garant d'un autre : les autres voient un avis « nouveau compte … confirmé par … ».
- Le serveur pourrait ajouter un faux membre : il apparaît dans la liste, et recevrait les messages « à toute la famille » suivants.
- Les téléphones des proches détiennent une copie chiffrée pour eux des progrès : techniquement ils pourraient la lire.
- Qui a le lien d'invitation avant la personne invitée peut entrer à sa place (on le voit dans la liste).
- Sans réseau, rien ne se lit (aucune copie sur le téléphone).
- Pas encore : photos, fichiers, notifications, appels.
