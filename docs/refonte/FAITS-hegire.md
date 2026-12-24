# FAITS — date hégirienne et occasions (T-021, vérifié le 24/12/2026)

## 1. Android et calcul
- minSdk 26, compileSdk 36, targetSdk 35 (`app/build.gradle.kts`).
- `java.time.chrono.HijrahDate` / `HijrahChronology` : API 26, calendrier Umm al-Qura saoudien (`islamic-umalqura`). Donc utilisable sans rien ajouter. [1](https://developer.android.com/reference/java/time/chrono/HijrahChronology)
- `android.icu.util.IslamicCalendar` (`ISLAMIC_UMALQURA`) : API 24. [2](https://developer.android.com/reference/android/icu/util/IslamicCalendar.CalculationType)
- Années : 1300–1600 AH mesuré sur JDK 21 local ; la plage sur chaque version d'Android : **non confirmé** (absente de la doc lue).
- Écart trouvé : JDK 21 et ICU 78 (Node) sont d'accord entre eux, mais diffèrent d'un jour des tables Umm al-Qura de R.H. van Gent (Utrecht) sur 42 mois des 1446–1460, à partir du mois 4 de 1451 (août 2029). Aucun écart de 1446 à 1450. Qui a raison après 1450 : **non confirmé**. [3](https://webspace.science.uu.nl/~gent0113/islam/ummalqura_converter.htm)
- Site officiel Umm al-Qura (ummulqura.org.sa → umq.kacst.gov.sa) : **injoignable**. Comparaison faite avec van Gent (pas officiel) + les dates affichées par l'agence officielle SPA : articles du 23/12/2026 datés 1448-07-14, cohérent avec 24/12 = 15. [4](https://www.spa.gov.sa/)

| 1er du mois (HijrahDate = van Gent) | 1448 | 1449 |
|---|---|---|
| Mouharram | 16/06/2026 | 06/06/2027 |
| Ramadan | 08/02/2027 (29 j) | 28/01/2028 (29 j) |
| Chawwal (Aïd al-Fitr) | 09/03/2027 | 26/02/2028 |
| Dhoul-Hijja | 07/05/2027 | 26/04/2028 |

- **24/12/2026 (jeudi) = 15 Rajab 1448** (3e jour blanc). Au coucher du soleil commence la nuit du 16.
- Arafat 1448 : 15/05/2027 ; Aïd al-Adha : 16/05 ; Tachriq : 17–19/05. Achoura 1449 : 14 et 15/06/2027.
- Jours blancs (13-14-15), 6 prochains mois après le 24/12 (dates calculées, à ±1 jour selon le pays) :
  - Cha'ban : 21, 22, 23/01/2027 (jeu-sam)
  - Ramadan : 20–22/02 : ne pas les annoncer (jeûne obligatoire)
  - Chawwal : 21, 22, 23/03 · Dhoul-Qi'da : 20, 21, 22/04
  - Dhoul-Hijja : 19/05 = 13e = Tachriq, **interdit** ; annoncer 20 et 21/05 (+ un autre jour au choix)
  - Mouharram 1449 : 18, 19, 20/06

## 2. Différences selon le pays, et changement de jour
- Oui, le début du mois peut différer : la règle est la vision du croissant, pas le calcul ; les savants divergent sur l'unité des lieux de lever (matali'). [fatwa Ibn Baz](https://binbaz.org.sa/fatwas/17754/%D8%AD%D9%83%D9%85-%D8%B5%D9%8A%D8%A7%D9%85-%D9%83%D9%84-%D8%A8%D9%84%D8%AF-%D8%AD%D8%B3%D8%A8-%D8%B1%D8%A4%D9%8A%D8%AA%D9%87-%D9%84%D9%84%D9%87%D9%84%D8%A7%D9%84) (titre vu, texte non relu) · [non-obligation d'un même jour](https://binbaz.org.sa/fatwas/7193/%D8%B9%D8%AF%D9%85-%D8%A7%D8%B4%D8%AA%D8%B1%D8%A7%D8%B7-%D8%A7%D8%AA%D9%81%D8%A7%D9%82-%D8%A7%D9%84%D9%85%D8%B3%D9%84%D9%85%D9%8A%D9%86-%D9%81%D9%8A-%D8%A8%D8%AF%D8%A1-%D8%A7%D9%84%D8%B5%D9%88%D9%85)
- Arabie saoudite : la Cour suprême (appel à l'observation, puis annonce) diffusée par SPA. [exemple](https://www.spa.gov.sa/N2513476)
- France : pas d'autorité unique. Grande Mosquée de Paris, « Nuit du doute » [communiqué Ramadan 1447](https://www.grandemosqueedeparis.fr/post/communique-debut-du-mois-de-ramadan-2026-1447-h-18-fevrier-2026) ; d'autres instances (CFCM) peuvent annoncer une autre date (**non confirmé** à la source).
- Royaume-Uni : pas d'autorité unique ; chaque mosquée annonce. Ex. [East London Mosque](https://www.eastlondonmosque.org.uk/news/start-of-ramadan-2026) (1er Ramadan 1447 = 18/02/2026) ; [ICC Regent's Park](https://www.iccuk.org/).
- Le jour islamique commence au coucher du soleil (la nuit précède le jour). [islamqa 164215](https://islamqa.info/en/answers/164215)
- Conséquences pour l'app : `HijrahDate` change à minuit, heure du téléphone ; après le Maghrib, la « nuit de » est déjà le jour suivant. Sans horaire de prière, écrire « ce soir : nuit du X ». Prévoir un réglage « décalage −2…+2 jours » et la mention « selon Umm al-Qura, à confirmer par l'annonce locale ».

## 3. Occasions à afficher (hadiths lus sur sunnah.com ; « sunnah.com/x:n » = lien)
| Occasion | Base (référence exacte) | Jeûne |
|---|---|---|
| Jours blancs | [Tirmidhi 761](https://sunnah.com/tirmidhi:761) (hasan, Darussalam) ; [Nasa'i 2424](https://sunnah.com/nasai:2424) ; [Ibn Baz 8114](https://binbaz.org.sa/fatwas/8114/%D9%85%D8%A7-%D8%A7%D9%84%D9%85%D9%82%D8%B5%D9%88%D8%AF-%D8%A8%D8%B5%D9%8A%D8%A7%D9%85-%D8%A7%D9%84%D8%A7%D9%8A%D8%A7%D9%85-%D8%A7%D9%84%D8%A8%D9%8A%D8%B6-%D9%88%D9%85%D8%A7-%D8%A7%D9%84%D8%A7%D9%8A%D8%A7%D9%85-%D8%A7%D9%84%D8%AA%D9%8A-%D9%8A%D8%B3%D8%AA%D8%AD%D8%A8-%D8%B5%D9%8A%D8%A7%D9%85%D9%87%D8%A7) | recommandé ; pas le 13 Dhoul-Hijja |
| Ramadan | Coran [2:185](https://quran.com/2/185) ; [Bukhari 1901](https://sunnah.com/bukhari:1901), [Muslim 760](https://sunnah.com/muslim:760a) | obligatoire |
| Dix dernières nuits | [Bukhari 2024](https://sunnah.com/bukhari:2024) ; nuits impaires [Bukhari 2017](https://sunnah.com/bukhari:2017) | — |
| Six de Chawwal | [Muslim 1164](https://sunnah.com/muslim:1164a) | à partir du 2 Chawwal |
| Dix de Dhoul-Hijja | [Bukhari 969](https://sunnah.com/bukhari:969), [Abu Dawud 2438](https://sunnah.com/abudawud:2438) (bonnes œuvres) | jours 1 à 9 seulement ; voir [Muslim 1176](https://sunnah.com/muslim:1176) (Aïcha : ne l'a pas vu jeûner) : dire « bonnes œuvres », pas « jeûne obligatoire/prescrit chaque jour » |
| Arafat (9) | [Muslim 1162](https://sunnah.com/muslim:1162a) | recommandé hors pèlerins ([Bukhari 1988](https://sunnah.com/bukhari:1988)) |
| Aïd al-Fitr (1 Chawwal) / al-Adha (10) | [Bukhari 1991](https://sunnah.com/bukhari:1991) | **interdit** |
| Tachriq (11-13) | [Muslim 1141](https://sunnah.com/muslim:1141a) ; [Bukhari 1997-1998](https://sunnah.com/bukhari:1997) | **interdit**, sauf pèlerin sans sacrifice |
| Achoura (10) + le 9 | [Muslim 1162](https://sunnah.com/muslim:1162a) ; 9e : [Muslim 1134](https://sunnah.com/muslim:1134a) | recommandé |
| Lundi, jeudi | [Tirmidhi 747](https://sunnah.com/tirmidhi:747) (hasan) | recommandé (sauf Aïd / Tachriq ; Ramadan = obligatoire) |
| Vendredi | [Muslim 854](https://sunnah.com/muslim:854a) ; Coran [62:9](https://quran.com/62/9) | ne pas l'isoler : [Bukhari 1985](https://sunnah.com/bukhari:1985), [Muslim 1144](https://sunnah.com/muslim:1144a) |

13 Dhoul-Hijja et jours blancs : [Ibn Baz 12547](https://binbaz.org.sa/fatwas/12547/%D8%AD%D9%83%D9%85-%D8%B5%D9%8A%D8%A7%D9%85-%D8%A7%D9%84%D8%AB%D8%A7%D9%84%D8%AB-%D8%B9%D8%B4%D8%B1-%D9%85%D9%86-%D8%B0%D9%8A-%D8%A7%D9%84%D8%AD%D8%AC%D8%A9-%D8%A8%D9%86%D9%8A%D8%A9-%D8%A7%D9%84%D8%A7%D9%8A%D8%A7%D9%85-%D8%A7%D9%84%D8%A8%D9%8A%D8%B6) : on ne le jeûne pas ; jeûner 14, 15 et éventuellement 16 ou un autre jour.

## 3 bis. À écarter
- Mawlid : [Ibn Baz 20](https://binbaz.org.sa/fatwas/20/%D9%81%D9%8A-%D8%AD%D9%83%D9%85-%D8%A7%D9%84%D8%A7%D8%AD%D8%AA%D9%81%D8%A7%D9%84-%D8%A8%D8%A7%D9%84%D9%85%D9%88%D8%A7%D9%84%D8%AF-%D8%A7%D9%84%D9%86%D8%A8%D9%88%D9%8A%D8%A9-%D9%88%D8%BA%D9%8A%D8%B1%D9%87%D8%A7) (innovation).
- 27 Rajab (Isra) : [Ibn Baz 4484](https://binbaz.org.sa/fatwas/4484/%D9%85%D9%86-%D8%A7%D9%84%D8%A8%D8%AF%D8%B9-%D8%A7%D9%84%D8%AA%D9%8A-%D8%AA%D8%AD%D8%AF%D8%AB-%D9%81%D9%8A-%D8%B4%D9%87%D8%B1-%D8%B1%D8%AC%D8%A8) et [3542](https://binbaz.org.sa/fatwas/3542/%D8%AD%D9%83%D9%85-%D8%B5%D9%8A%D8%A7%D9%85-%D8%A7%D9%84%D8%B3%D8%A7%D8%A8%D8%B9-%D9%88%D8%A7%D9%84%D8%B9%D8%B4%D8%B1%D9%8A%D9%86-%D9%85%D9%86-%D8%B1%D8%AC%D8%A8-%D9%88%D8%A7%D9%84%D9%86%D8%B5%D9%81-%D9%85%D9%86-%D8%B4%D8%B9%D8%A8%D8%A7%D9%86) (date inconnue, pas de jeûne spécifique).
- Mi-Cha'ban : [Ibn Baz 3103](https://binbaz.org.sa/fatwas/3103/%D8%AD%D9%83%D9%85-%D8%AA%D8%AE%D8%B5%D9%8A%D8%B5-%D9%84%D9%8A%D9%84%D8%A9-%D8%A7%D9%84%D9%86%D8%B5%D9%81-%D9%85%D9%86-%D8%B4%D8%B9%D8%A8%D8%A7%D9%86-%D9%88%D9%8A%D9%88%D9%85%D9%87%D8%A7-%D8%A8%D8%A7%D9%84%D8%B5%D9%8A%D8%A7%D9%85-%D9%88%D8%A7%D9%84%D9%82%D9%8A%D8%A7%D9%85) (hadiths faibles). Des savants anciens ont un autre avis : ne pas en débattre dans l'app.
- Aussi : prière des Ragha'ib (même fatwa 4484). Nouvel an hégirien : aucune base cherchée ici, donc ne rien mettre.

## 4. Mots à chercher dans les titres (300 titres de `echantillon.csv` ; alef/ya/ta marbuta normalisés)
| Occasion | Mots | Vrais titres utiles |
|---|---|---|
| Jours blancs | أيام البيض، الأيام البيض | 0 |
| Ramadan | رمضان، الصيام، الصوم | 4 (dont 3 récitations/prières) |
| Dix dernières nuits | العشر الأواخر، ليلة القدر، الاعتكاف | 1 |
| Six de Chawwal | ست من شوال، صيام ست | 0 (« شوال » seul : 2, ce sont des dates) |
| Dix Dhoul-Hijja | عشر ذي الحجة، الأيام العشر | 0 (« ذو الحجة » : 3, dates) |
| Arafat | يوم عرفة | 1 |
| Aïd al-Fitr | عيد الفطر، زكاة الفطر | 0 |
| Aïd al-Adha / Tachriq | عيد الأضحى، الأضحية، الأضاحي، التشريق | 1 (takbirs) |
| Achoura | عاشوراء، شهر الله المحرم | 1 |
| Lundi / jeudi | صيام الاثنين، صيام الخميس | 0 (الاثنين/الخميس seuls : 2, dates) |
| Vendredi | الجمعة (mieux : يوم الجمعة، فضل الجمعة) | 15 (surtout des khoutbas) |
| Hajj (en plus) | الحج | 3 |

Pièges : « العيد » (10) = le cheikh سلطان العيد ; « عرفات » (5) = le cheikh عرفات المحمدي ; les noms de jours et de mois sont souvent des dates d'enregistrement. Chercher des expressions, pas un mot seul. Le catalogue complet contient sûrement plus que cet échantillon.
