/* langue4c.js : anglais et arabe des écrans de voir4.js */
/* une traduction qui existe déjà gagne toujours */
const mets4=t=>mets(t.trim().split('\n').filter(l=>D3.ar[cle(l.split('|')[0])]==null).join('\n'));
mets4(`
Les idées ont besoin d’Internet.|Ideas need the Internet.|الأفكار تحتاج إلى الإنترنت.
Audio seul|Audio only|الصوت فقط
moins de données|less data|بيانات أقل
Sous-titres|Subtitles|الترجمة
Demain|Tomorrow|غدًا
Gardé|Saved|محفوظ
Emporter|Take offline|تنزيل
Emporté|Downloaded|تم التنزيل
En attente|Waiting|في الانتظار
Partager|Share|مشاركة
Garder pour demain|Save for tomorrow|احفظ للغد
Gardé, changer le jour|Saved, change the day|محفوظ، غيّر اليوم
Après cette leçon|After this lesson|بعد هذا الدرس
La suite|Next|التالي
La suite de ton chemin|Next on your path|التالي في طريقك
Fait avancer ton chemin|Moves you along your path|يقدّمك في طريقك
Même sujet|Same topic|الموضوع نفسه
Même matière|Same subject|المادة نفسها
Le même sujet, par le même savant|Same topic, by the same scholar|الموضوع نفسه، للعالم نفسه
Même savant|Same scholar|العالم نفسه
Facile pour toi|Easy for you|سهل عليك
À découvrir|To discover|للاكتشاف
De saison|In season|في وقته
D’autres idées|Other ideas|أفكار أخرى
Rien d’autre dans le téléphone pour l’instant.|Nothing else on the phone for now.|لا شيء آخر في الهاتف الآن.
Les voir|See them|اعرضها
Reprendre mon plan|Back to my plan|أعود إلى خطتي
Que veut dire l’attestation de foi ?|What does the testimony of faith mean?|ما معنى الشهادة؟
Sur quoi l’islam est-il bâti ?|What is Islam built upon?|علام بُني الإسلام؟
Même sourate, même récitateur|Same surah, same reciter|السورة نفسها والقارئ نفسه
Sourate suivante|Next surah|السورة التالية
part toute seule|starts by itself|تبدأ وحدها
Les 114 sourates|All 114 surahs|السور كلها
On s’arrête là ?|Stop here?|هل نتوقف هنا؟
Continuer la leçon|Continue the lesson|أكمل الدرس
Garder la suite pour demain|Save the rest for tomorrow|احفظ الباقي للغد
Prévu pour demain.|Planned for tomorrow.|مؤجل إلى الغد.
M’arrêter ici|Stop here|أتوقف هنا
Compilations|Compilations|مختارات
Tout voir|See all|عرض الكل
Choisis un récitateur|Choose a reciter|اختر قارئًا
Hafs|Hafs|حفص
Coran|Quran|القرآن
Numéro ou nom|Number or name|الرقم أو الاسم
Chercher une sourate|Search for a surah|ابحث عن سورة
En cours|In progress|جارية
Aucune sourate à ce nom.|No surah by that name.|لا توجد سورة بهذا الاسم.
Essaie son numéro, de 1 à 114.|Try its number, from 1 to 114.|جرّب رقمها، من 1 إلى 114.
Titre officiel|Official title|منصب رسمي
Vérifié|Verified|موثّق
Vérifié par le projet Savants|Verified by the Scholars project|وثّقه مشروع العلماء
Voir les preuves|See the evidence|اعرض الأدلة
Preuves|Evidence|الأدلة
Biographie|Biography|السيرة
Preuves en cours de vérification.|Evidence being checked.|الأدلة قيد التحقق.
Séries complètes|Full series|سلاسل كاملة
Moins de 10 min|Under 10 min|أقل من 10 دقائق
Sous-titres français|French subtitles|ترجمة فرنسية
Sous-titres anglais|English subtitles|ترجمة إنجليزية
Sous-titres arabes|Arabic subtitles|نص عربي
Facile pour moi|Easy for me|سهل عليّ
Dans le téléphone|On the phone|في الهاتف
Récentes|Recent|الأخيرة
Toutes|All|الكل
Recherche IA|AI search|بحث بالذكاء الاصطناعي
Gardées|Saved|المحفوظة
Rien ici pour l’instant.|Nothing here yet.|لا شيء هنا بعد.
Enlever cette question|Remove this question|احذف هذا السؤال
Enlever de la liste|Remove from the list|احذف من القائمة
Chercher à la voix|Search by voice|ابحث بالصوت
J’ai fini de parler|I’m done speaking|انتهيت من الكلام
Parle maintenant|Speak now|تكلم الآن
Exemple : la fenêtre vocale d’Android|Example: Android’s voice window|مثال: نافذة الصوت في أندرويد
Demander à mon IA|Ask my AI|اسأل ذكائي الاصطناعي
sur 3|of 3|من 3
Colle|Paste|ألصق
Envoie|Send|أرسل
Copie la réponse|Copy the answer|انسخ الجواب
Coller|Paste|لصق
Exemple : ton IA s’ouvre ici|Example: your AI opens here|مثال: يُفتح ذكاؤك الاصطناعي هنا
J’ai copié la réponse|I copied the answer|نسخت الجواب
Colle la réponse ici.|Paste the answer here.|ألصق الجواب هنا.
Je n’ai pas trouvé de mots dans cette réponse.|I found no keywords in this answer.|لم أجد كلمات في هذا الجواب.
Réessayer|Try again|حاول مجددًا
Chercher moi-même|Search myself|أبحث بنفسي
Durus y prend seulement des mots à chercher. Les réponses viennent des savants.|Durus only takes search words from it. The answers come from the scholars.|يأخذ دروس منه كلمات للبحث فقط. أما الأجوبة فمن العلماء.
Durus prépare ta question.|Durus prepares your question.|دروس يجهّز سؤالك.
Mon IA :|My AI:|ذكائي الاصطناعي:
Quelle IA as-tu ?|Which AI do you have?|أي ذكاء اصطناعي لديك؟
ChatGPT|ChatGPT|ChatGPT
Claude|Claude|Claude
Gemini|Gemini|Gemini
Une autre|Another one|غير ذلك
Dans mon IA|In my AI|في ذكائي الاصطناعي
Dans ChatGPT|In ChatGPT|في ChatGPT
Dans Claude|In Claude|في Claude
Dans Gemini|In Gemini|في Gemini
Ensuite, trois gestes|Then, three steps|ثم ثلاث خطوات
Copier la question|Copy the question|انسخ السؤال
La suite de mon chemin|The rest of my path|تتمة طريقي
Les fondements|The foundations|الأصول
Un an tranquille|A year sorted|سنة كاملة
Une matière|A subject|مادة
Un sujet|A topic|موضوع
Un événement|An event|مناسبة
Coran et livres|Quran and books|القرآن والكتب
Mariage|Marriage|الزواج
Parents et enfants|Parents and children|الآباء والأبناء
Voyage|Travel|السفر
Héritage|Inheritance|الميراث
Dix jours de Dhoul-Hijja|Ten days of Dhul-Hijjah|عشر ذي الحجة
Jour de ’Arafat|Day of Arafah|يوم عرفة
Achoura|Ashura|عاشوراء
Jours blancs|White days|الأيام البيض
Un livre pour Zayd|A Book for Zayd|كتاب لزيد
Tout est dans le téléphone|Everything is on the phone|كل شيء في الهاتف
Moins de 1 Mo par chapitre|Under 1 MB per chapter|أقل من 1 م.ب للفصل
moins de 1 Mo par chapitre|under 1 MB per chapter|أقل من 1 م.ب للفصل
Entier|Full|كامل
Une sourate|One surah|سورة
Une partie|One part|جزء
Pause|Pause|إيقاف مؤقت
Reprendre|Resume|استئناف
Exemple : heures pas encore comptées|Example: hours not counted yet|مثال: لم تُحسب الساعات بعد
En Wi-Fi et en charge.|On Wi-Fi and charging.|مع الواي فاي والشحن.
Son léger|Light audio|صوت خفيف
Son normal|Normal audio|صوت عادي
Enlever du téléphone|Remove from phone|احذف من الهاتف
Fermer|Close|إغلاق
C’est lancé. Durus attend le Wi-Fi et la charge.|Started. Durus waits for Wi-Fi and charging.|بدأ التنزيل. ينتظر دروس الواي فاي والشحن.
Avec les données mobiles|On mobile data|مع بيانات الهاتف
Comme d’habitude|As usual|كالمعتاد
Regarder et chercher, maquette 4|Watch and search, mockup 4|المشاهدة والبحث، النموذج 4
Regarder et chercher|Watch and search|المشاهدة والبحث
Audio seul, vieille vidéo|Audio only, old video|الصوت فقط، مقطع قديم
En données mobiles|On mobile data|على بيانات الهاتف
Court → leçon entière|Short → full lesson|قصير ← الدرس كاملًا
Court, lien pas sûr|Short, link not sure|قصير، رابط غير مؤكد
Compilation|Compilation|مختارات
Coran : jamais écouté|Quran: never played|القرآن: لم يُستمع إليه
Coran : à reprendre|Quran: to resume|القرآن: للمتابعة
Savant : titre officiel|Scholar: official title|عالم: منصب رسمي
Savant : vérifié|Scholar: verified|عالم: موثّق
Savant : sans données|Scholar: no data|عالم: دون بيانات
Paquet : en cours, nuit 2|Pack: in progress, night 2|حزمة: جارية، الليلة 2
Paquet : place manquante|Pack: not enough space|حزمة: مساحة غير كافية
Première fois|First time|أول مرة
Séance|Session|الجلسة
Son coupé|Sound off|الصوت مغلق
Voix absente|No voice|لا يوجد صوت
Livre d’arabe|Arabic book|كتاب العربية
Sans son|Without sound|بدون صوت
Avec son|With sound|مع الصوت
Je comprends déjà|I already understand|أفهم من قبل
Vidéos|Videos|المقاطع
Coran et savants|Quran and scholars|القرآن والعلماء
Recherche et liens|Search and links|البحث والروابط
En cours, nuit 2|In progress, night 2|قيد التنزيل، الليلة 2
Place manquante|Not enough space|مساحة غير كافية
Mon IA : étape 3|My AI: step 3|ذكائي: الخطوة 3
Mon IA : réponse illisible|My AI: unreadable answer|ذكائي: جواب غير مقروء
Pas de service vocal|No voice service|لا توجد خدمة صوتية
Environ 5 à 8 fois moins de données.|About 5 to 8 times less data.|بيانات أقل بنحو 5 إلى 8 مرات.
Petit lecteur sombre|Dark mini player|مشغّل صغير داكن
+ Demain et D’autres idées|+ Tomorrow and Other ideas|+ غدًا وأفكار أخرى
Coran : récitateur, puis sourate|Quran: reciter, then surah|القرآن: القارئ ثم السورة
Par YouTube.|Through YouTube.|عبر يوتيوب.
Recherche à la voix|Voice search|البحث بالصوت
Arabe : justesse à essayer.|Arabic: accuracy to be tried.|العربية: الدقة تحتاج إلى تجربة.
Copier, puis coller.|Copy, then paste.|انسخ ثم ألصق.
Recherches récentes|Recent searches|عمليات البحث الأخيرة
Du court à la leçon entière|From the short to the full lesson|من القصير إلى الدرس الكامل
Il faut une table relue.|Needs a checked table.|يحتاج إلى جدول مراجَع.
Une idée du Chemin après chaque leçon|A Path idea after every lesson|فكرة من الطريق بعد كل درس
Il faut relire les vidéos des étapes.|The step videos must be checked.|يجب مراجعة مقاطع المراحل.
Il faut fixer le format.|The format must be settled.|يجب تحديد الصيغة.
Savant : badge et preuves|Scholar: badge and evidence|العالم: الشارة والأدلة
Viennent du projet Savants.|From the Scholars project.|من مشروع العلماء.
Attend ta décision sur YouTube.|Waiting for your decision on YouTube.|بانتظار قرارك بشأن يوتيوب.
Coran sans Internet|Quran without Internet|القرآن دون إنترنت
Il faut écrire à mp3quran.|Must write to mp3quran.|يجب مراسلة mp3quran.
Contenu et taille des paquets|Pack contents and sizes|محتوى الحزم وأحجامها
Les heures sont des exemples.|The hours are examples.|الساعات مجرد أمثلة.
Série|Series|سلسلة
`);
REG.push(...regles(`
Tu es dans la leçon entière|You are in the full lesson|أنت في الدرس الكامل
# mot(s) de cette leçon|$1 {1:word} from this lesson|$1 {1:word} من هذا الدرس
# sur #|$1 of $2|$1 من $2
# extraits à la suite|$1 clips in a row|$1 مقاطع متتالية
sourate #|surah $1|السورة $1
Sourate #|Surah $1|السورة $1
Recommandé par # savant(s)|Recommended by $1 scholars|أوصى به $1 من العلماء
Copier et ouvrir @|Copy and open $1|انسخ وافتح $1
Étape #|Step $1|المرحلة $1
# leçons|$1 {1:lesson}|$1 {1:lesson}
# leçons prêtes sur #|$1 of $2 lessons ready|$1 من $2 درسًا جاهزة
# sourates prêtes sur #|$1 of $2 surahs ready|$1 من $2 سورة جاهزة
# chapitres écrits|$1 chapters written|كُتب $1 فصل
# heures|$1 hours|$1 ساعة
# min|$1 min|$1 د
# Mo|$1 MB|$1 م.ب
@@ Go libres dans ce téléphone|$1 GB free on this phone|$1 غ.ب متاحة في هذا الهاتف
Il manque @@ Go|$1 GB short|ينقص $1 غ.ب
Il manque @@ Mo|$1 MB short|ينقص $1 م.ب
Les # prochaines leçons et leurs cartes|The next $1 lessons and their cards|الدروس القادمة وبطاقاتها ($1)
Environ # nuit(s), en Wi-Fi et en charge. Les prochaines leçons d’abord : utile dès ce soir.|About $1 nights, on Wi-Fi and charging. The next lessons come first: useful from tonight.|نحو $1 ليالٍ، مع الواي فاي والشحن. الدروس القادمة أولًا: مفيد من الليلة.
@@ Go|$1 GB|$1 غ.ب
Enlever : @|Remove: $1|إزالة: $1
`));
D3.en[cle('Environ 1 nuit, en Wi-Fi et en charge. Les prochaines leçons d’abord : utile dès ce soir.')]='About 1 night, on Wi-Fi and charging. The next lessons come first: useful from tonight.';
D3.ar[cle('Environ 1 nuit, en Wi-Fi et en charge. Les prochaines leçons d’abord : utile dès ce soir.')]='نحو ليلة واحدة، مع الواي فاي والشحن. الدروس القادمة أولًا: مفيد من الليلة.';
/* textes clés de EXPERIENCE-4 §13 : ceux-là gagnent */
mets(`
Audio seul|Audio only|صوت فقط
moins de données|less data|بيانات أقل
Tu es dans la leçon entière|You are in the full lesson|أنت في الدرس الكامل
Après cette leçon|After this lesson|بعد هذا الدرس
D’autres idées|More ideas|اقتراحات أخرى
Fait avancer ton chemin|Moves your path forward|يقدّمك في الطريق
Choisis un récitateur|Choose a reciter|اختر قارئًا
Titre officiel|Official title|منصب رسمي
Vérifié par le projet Savants|Verified by the Scholars project|موثّق من مشروع العلماء
Preuves|Evidence|الأدلة
Biographie|Biography|السيرة
Emporter|Take along|للحمل معك
Demander à mon IA|Ask my AI|اسأل مساعدي الذكي
Colle la réponse ici.|Paste the answer here.|الصق الجواب هنا.
`);
