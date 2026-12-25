/* ===== Maquette 3 : langue de l'interface. Le français est écrit dans les écrans ; ici, tout texte affiché est remplacé. ===== */
const DICO=`
Aujourd’hui|Today|اليوم
aujourd’hui|today|اليوم
Demain|Tomorrow|غدًا
demain|tomorrow|غدًا
Hier|Yesterday|أمس
demain environ|tomorrow approx.|غدًا تقريبًا
Explorer|Explore|استكشف
Mots|Words|الكلمات
Mon fil|My plan|برنامجي
Quelle langue ?|Which language?|أي لغة تريد؟
Passer|Skip|تخطَّ
De vrais savants.|Real scholars.|علماء حقًّا.
Sans publicité.|No ads.|بلا إعلانات.
Regarder la première leçon|Watch the first lesson|شاهد أول درس
On voit le savant|You see the scholar|يظهر الشيخ
Regarder|Watch|شاهد
Je choisis moi-même|I’ll choose myself|أختار بنفسي
Gratuit. Sans compte.|Free. No account.|مجاني. بلا حساب.
Bienvenue|Welcome|مرحبًا
Navigation|Navigation|التنقل
Réglages|Settings|الإعدادات
Réglages, nouvelle version prête|Settings, new version ready|الإعدادات، نسخة جديدة جاهزة
Le fil d’aujourd’hui|Today’s plan|برنامج اليوم
Ta semaine|Your week|أسبوعك
Fermer|Close|إغلاق
Rappels|Reminders|مواعظ
Et c’est fini pour aujourd’hui.|And that’s it for today.|وبهذا يكتمل برنامج اليوم.
Petit jour|Short day|يوم خفيف
Commencer|Start|ابدأ
Combien de temps par jour ?|How much time per day?|كم من الوقت في اليوم؟
Une courte et 5 mots|A short one and 5 words|مقطع قصير و5 كلمات
Une courte, un morceau de leçon, tes mots|A short one, part of a lesson, your words|مقطع قصير، وجزء من درس، وكلماتك
Pour suivre un livre|To follow a book|لمتابعة كتاب
1 heure|1 hour|ساعة
Une grande leçon par jour|One long lesson a day|درس طويل في اليوم
Qu’est-ce qui t’intéresse ?|What interests you?|ما الذي يهمك؟
Croyance|Creed|العقيدة
Prière|Prayer|الصلاة
Fiqh|Fiqh|الفقه
Hadith|Hadith|الحديث
Tafsir|Tafsir|التفسير
Comportement|Conduct|الآداب
Langue arabe|Arabic language|اللغة العربية
Sira et biographies|Seerah and biographies|السيرة والتراجم
Famille|Family|الأسرة
Au-delà|Hereafter|الآخرة
Quitter la Jahiliyya|Leaving Jahiliyyah|ترك الجاهلية
Date hégirienne|Hijri date|التاريخ الهجري
− 1 jour|− 1 day|− يوم
Calcul|Computed|الحساب
+ 1 jour|+ 1 day|+ يوم
Le calcul peut différer d’un jour de l’annonce de ton pays. Ce choix vaut pour ce mois.|The computed date may differ by a day from your country’s announcement. This choice is for this month.|قد يختلف الحساب يومًا عن إعلان بلدك. هذا الاختيار لهذا الشهر.
La date dépend de l’annonce officielle.|The date depends on the official announcement.|التاريخ يتبع الإعلان الرسمي.
Jours blancs|White days|الأيام البيض
Aïd al-Fitr|Eid al-Fitr|عيد الفطر
Aïd al-Adha|Eid al-Adha|عيد الأضحى
Jour de ’Arafat|Day of Arafah|يوم عرفة
Achoura|Ashura|عاشوراء
Jours de Tachriq|Days of Tashreeq|أيام التشريق
Dix dernières nuits|Last ten nights|العشر الأواخر
Dix jours de Dhoul-Hijja|Ten days of Dhul-Hijjah|عشر ذي الحجة
Six jours de Chawwâl|Six days of Shawwal|ست من شوال
Me le rappeler la veille|Remind me the day before|ذكّرني قبلها بيوم
Garder pour plus tard|Keep for later|احفظه لوقت لاحق
On fait comme si c’était le 29 janvier 2027.|Pretending it is 29 January 2027.|نفترض أننا في 29 يناير 2027.
Retour à la vraie date.|Back to the real date.|عدنا إلى التاريخ الحقيقي.
Le fil d’aujourd’hui est fini.|Today’s plan is done.|اكتمل برنامج اليوم.
Terminer|Finish|إنهاء
Encore une leçon|One more lesson|درس آخر
Fini pour aujourd’hui|Done for today|أتممت برنامج اليوم
À demain.|See you tomorrow.|نلتقي غدًا.
C’est fini.|All done.|اكتمل.
20 min de ta leçon, si tu as le temps|20 min of your lesson, if you have time|20 دقيقة من درسك إن كان لديك وقت
Le fil complet|The full plan|البرنامج الكامل
En plus|Extra|إضافي
Changer le jour|Change the day|غيّر اليوم
Bon retour.|Welcome back.|مرحبًا بعودتك.
On reprend doucement|Let’s ease back in|نعود على مهل
Une nouvelle version est prête|A new version is ready|نسخة جديدة جاهزة
Un seul bouton.|Just one button.|زر واحد فقط.
Tes cartes et ton fil restent.|Your cards and plan stay.|تبقى بطاقاتك وبرنامجك كما هي.
Durus se ferme un instant et se rouvre seul.|Durus closes briefly and reopens by itself.|يُغلق «دروس» لحظة ثم يُفتح تلقائيًّا.
Nouveau :|New:|الجديد:
un fil par jour, facile à finir.|one short plan a day, easy to finish.|برنامج واحد في اليوم، يسهل إتمامه.
Android demande une autorisation, une seule fois.|Android asks for permission, just once.|يطلب أندرويد إذنًا مرة واحدة فقط.
Mettre à jour|Update|تحديث
Plus tard|Later|لاحقًا
Essai : rien ne s’installe|Demo: nothing is installed|تجربة: لا يُثبَّت شيء
Sans Internet. Ce qui est dans le téléphone marche.|No Internet. What’s on the phone works.|لا إنترنت. ما في الهاتف يعمل.
Mode hors ligne.|Offline mode.|وضع عدم الاتصال.
Le réseau est revenu.|You’re back online.|عاد الاتصال.
Le fil a besoin d’Internet une fois.|The plan needs Internet once.|يحتاج برنامج اليوم إلى الإنترنت مرة واحدة.
Revenir en ligne|Go back online|عُد إلى الاتصال
Mes téléchargements|My downloads|تنزيلاتي
Combien de mots nouveaux par jour ?|How many new words a day?|كم كلمة جديدة في اليوم؟
Un autre nombre|Another number|عدد آخر
Continuer|Continue|واصل
Un rappel par jour ?|One reminder a day?|تذكير واحد في اليوم؟
Un seul, et jamais si le fil est fini.|Only one, and never if the plan is done.|تذكير واحد فقط، ولا يأتي إن أتممت برنامجك.
Autre|Other|وقت آخر
Pas de rappel|No reminder|بلا تذكير
C’est bon|All set|تم
Quitter|Quit|خروج
Annuler la dernière réponse|Undo the last answer|تراجع عن آخر إجابة
Ce que montre la carte|What the card shows|ما تعرضه البطاقة
vient de|from|من
Exemple, sans son|Example, no sound|مثال بلا صوت
Exemple|Example|مثال
Image de la leçon|Lesson picture|صورة الدرس
Réécouter|Listen again|أعد السماع
En boucle|Loop|تكرار
Voir le sens|Show meaning|أظهر المعنى
À revoir|Again|أراجعها
Je sais|I know it|أعرفها
La phrase est fausse|Sentence is wrong|الجملة خاطئة
Voir dans la leçon|See in the lesson|شاهدها في الدرس
L’arabe écrit ne correspond pas au son|The Arabic text doesn’t match the sound|النص لا يطابق الصوت
La traduction est fausse|The translation is wrong|الترجمة خاطئة
Le son est coupé|The sound is cut|الصوت مقطوع
Image|Picture|الصورة
Son|Sound|الصوت
Phrase écrite|Written sentence|الجملة مكتوبة
Son au départ|Sound at start|الصوت في البداية
Vitesse du son|Sound speed|سرعة الصوت
Normale|Normal|عادية
Lente|Slow|بطيئة
Essai de la maquette|Mock-up tests|تجارب النموذج
Son prêt|Ready|جاهز
Son en route|On its way|قيد التنزيل
Pas de son|No sound|بلا صوت
Écoute|Listen|استمع
Répète|Repeat|كرِّر
Écoute lente|Slow|استماع بطيء
Le son arrive au prochain|Sound comes with the next|يصل الصوت عند أول اتصال بشبكة
Wi-Fi.|Wi-Fi.|واي فاي.
Phrase mise de côté|Sentence set aside|وُضعت الجملة جانبًا
Merci. Cette phrase est mise de côté.|Thank you. This sentence is set aside.|شكرًا. وُضعت هذه الجملة جانبًا.
Annuler|Undo|تراجع
Reste appuyé pour écouter lentement.|Press and hold to listen slowly.|اضغط مطوّلًا للاستماع ببطء.
Encore une fois|One more time|مرة أخرى
relecture|re-reading|مراجعة حرة
Il faut le son ou la phrase.|Sound or sentence is needed.|لا بد من الصوت أو الجملة.
C’est fait.|Done.|تم.
C’est fait. Si tu veux :|Done. If you like:|تم. إن شئت:
Rien à revoir. Si tu veux :|Nothing to review. If you like:|لا شيء للمراجعة. إن شئت:
Réviser|Review|راجع
À apprendre|To learn|للتعلّم
Glisse à droite : je le connais|Swipe right: I know it|اسحب يمينًا: أعرفها
Connus|Known|معروفة
Les derniers|The latest|الأخيرة
Touche un mot dans une leçon pour le garder.|Tap a word in a lesson to keep it.|المس كلمة في درس لحفظها.
Voir une leçon|See a lesson|شاهد درسًا
Commencer avec 5 mots courants|Start with 5 common words|ابدأ بخمس كلمات شائعة
Le revoir|Review it again|راجعها من جديد
Je le connais|I know it|أعرفها
Noté : tu le connais.|Noted: you know it.|سُجّل: أنت تعرفها.
Il revient dans tes cartes.|It’s back in your cards.|عادت إلى بطاقاتك.
À venir|Coming up|القادم
Déjà fait|Done|المنجَز
Tout|All|الكل
Livres suivis|Followed books|كتب أتابعها
Téléchargés|Downloaded|المنزَّلة
Mois précédent|Previous month|الشهر السابق
Mois suivant|Next month|الشهر التالي
Fil fini|Plan done|برنامج مكتمل
écoutées|listened|استماع
Livres|Books|الكتب
Ligne du temps|Timeline|الخط الزمني
Visible par toi seul.|Only you can see this.|لا يراه غيرك.
Gardé, changer|Kept, change|محفوظ، للتغيير
Gardé|Kept|محفوظ
Garder|Keep|احفظ
Rien de prévu.|Nothing planned.|لا شيء مقرَّر.
Rien de prévu aujourd’hui.|Nothing planned today.|لا شيء مقرَّر اليوم.
Garde une leçon : elle arrive ici.|Keep a lesson: it shows up here.|احفظ درسًا فيظهر هنا.
Trouver une leçon|Find a lesson|ابحث عن درس
Rien sur le téléphone.|Nothing on the phone.|لا شيء في الهاتف.
Télécharge une leçon pour l’écouter sans réseau.|Download a lesson to listen offline.|نزّل درسًا لتسمعه بلا اتصال.
Réduire|Minimise|تصغير
Petite fenêtre|Small window|نافذة صغيرة
Lecture ou pause|Play or pause|تشغيل أو إيقاف
Avancer dans la leçon|Skip through the lesson|تقدّم في الدرس
Rouvrir la leçon|Reopen the lesson|افتح الدرس
Sous-titres|Subtitles|النص المصاحب
Facile pour toi|Easy for you|سهل عليك
Avec les sous-titres|With subtitles|مع النص المصاحب
Avec la traduction|With the translation|مع الترجمة
Au fil|To my plan|إلى برنامجي
Télécharger|Download|نزّل
Téléchargé|Downloaded|منزَّل
En attente|Waiting|في الانتظار
Partager|Share|شارك
À partir de cette leçon|From this lesson|انطلاقًا من هذا الدرس
La suite|Up next|التالي
Un autre savant|Another scholar|شيخ آخر
Un autre savant, même sujet|Another scholar, same subject|شيخ آخر في الموضوع نفسه
Pour compléter|To go with it|للاستزادة
Plus loin|Further|للتوسّع
Revenir à mon plan|Back to my plan|عُد إلى خطتي
Revenir aux idées|Back to the ideas|عُد إلى المقترحات
Mon plan|My plan|خطتي
Vert : déjà dans tes mots. Touche un autre mot pour l’ajouter.|Green: already in your words. Tap another word to add it.|الأخضر: كلمة محفوظة لديك. المس كلمة أخرى لإضافتها.
Traduction automatique|Automatic translation|ترجمة آلية
Ajouter à mes mots|Add to my words|أضف إلى كلماتي
Dans tes mots|In your words|في كلماتك
Retirer|Remove|أزل
Pas encore de sens vérifié pour ce mot.|No verified meaning for this word yet.|لم يُوثَّق معنى هذه الكلمة بعد.
Arabe|Arabic|العربية
Anglais|English|الإنجليزية
Partager cette leçon|Share this lesson|شارك هذا الدرس
Partager l’image|Share the picture|شارك الصورة
Image prête. Choisis à qui l’envoyer.|Picture ready. Choose who to send it to.|الصورة جاهزة. اختر لمن ترسلها.
Copier le lien|Copy link|انسخ الرابط
Lien copié.|Link copied.|نُسخ الرابط.
Quand ?|When?|متى؟
Le texte arrive dès qu’il est prêt.|The text will appear as soon as it is ready.|سيظهر النص فور جاهزيته.
Retirer de mon fil|Remove from my plan|أزل من برنامجي
Retiré de ton fil.|Removed from your plan.|أُزيل من برنامجك.
Gardé pour plus tard.|Kept for later.|حُفظ لوقت لاحق.
Choisir un jour|Choose a day|اختر يومًا
Prévu aujourd’hui.|Planned for today.|مقرَّر اليوم.
Prévu demain.|Planned for tomorrow.|مقرَّر غدًا.
Prévu pour demain.|Planned for tomorrow.|مقرَّر غدًا.
Téléchargé. Disponible sans réseau.|Downloaded. Available offline.|نُزّل. متاح بلا اتصال.
Retiré du téléphone.|Removed from the phone.|أُزيل من الهاتف.
Pas de réseau.|No connection.|لا اتصال.
La leçon reprendra toute seule.|The lesson will resume by itself.|سيُستأنف الدرس تلقائيًّا.
Le réseau revient|Connection returns|يعود الاتصال
Leçon terminée|Lesson finished|انتهى الدرس
Compilation terminée|Compilation finished|انتهت المجموعة
Revoir|Watch again|أعد المشاهدة
Les voir|See them|شاهدها
YouTube ne répond pas pour l’instant.|YouTube isn’t responding right now.|يوتيوب لا يستجيب الآن.
Réessayer|Try again|أعد المحاولة
Prévoir pour demain|Plan for tomorrow|أجّله إلى الغد
Maintenant|Now|الآن
Finir le fil|Finish the plan|أكمل البرنامج
Pour demain ?|For tomorrow?|للغد؟
Les mots|The words|الكلمات
Dans cette compilation|In this compilation|في هذه المجموعة
Retour|Back|رجوع
Version 2.1 prête|Version 2.1 ready|النسخة 2.1 جاهزة
Version 2.1|Version 2.1|النسخة 2.1
Installer|Install|ثبّت
Langue|Language|اللغة
Temps par jour|Time per day|الوقت اليومي
Apparence|Appearance|المظهر
Auto|Auto|تلقائي
Clair|Light|فاتح
Sombre|Dark|داكن
Taille du texte|Text size|حجم النص
Normal|Normal|عادي
Grand|Large|كبير
Très grand|Very large|كبير جدًّا
Mots nouveaux par jour|New words per day|الكلمات الجديدة في اليوم
Rappel|Reminder|التذكير
Dans 3 jours|In 3 days|بعد 3 أيام
Ramadan|Ramadan|رمضان
Internet|Internet|الإنترنت
Son des cartes|Card sounds|صوت البطاقات
Il se range ici tout seul|It gets stored here by itself|يُحفظ هنا تلقائيًّا
Télécharger en Wi-Fi seulement|Download on Wi-Fi only|التنزيل عبر واي فاي فقط
Mode hors ligne|Offline mode|وضع عدم الاتصال
Seulement les leçons téléchargées|Downloaded lessons only|الدروس المنزَّلة فقط
Application|App|التطبيق
Ta progression reste sur ton téléphone|Your progress stays on your phone|تقدّمك يبقى في هاتفك
Sans compte, sans publicité|No account, no ads|بلا حساب ولا إعلانات
Carte : phrase longue|Card: long sentence|بطاقة: جملة طويلة
Carte : sans image|Card: no picture|بطاقة: بلا صورة
Carte : mot seul|Card: word only|بطاقة: كلمة فقط
Carte : son seul|Card: sound only|بطاقة: صوت فقط
50 mots par jour|50 words a day|50 كلمة في اليوم
Débutant (40 mots connus)|Beginner (40 known words)|مبتدئ (40 كلمة)
Retour après 10 jours|Back after 10 days|العودة بعد 10 أيام
Jours blancs dans 3 jours|White days in 3 days|الأيام البيض بعد 3 أيام
Mise à jour prête|Update ready|تحديث جاهز
Vidéo sans texte|Video without text|مقطع بلا نص
Première ouverture de la journée|First opening of the day|أول فتح في اليوم
Ramadan dans 10 jours|Ramadan in 10 days|رمضان بعد 10 أيام
Texte à 200 %|Text at 200%|النص بحجم 200٪
Une séance de cartes|A card session|جلسة بطاقات
Voir après 3 semaines|See after 3 weeks|شاهد بعد 3 أسابيع
Voici Durus après 3 semaines.|Here is Durus after 3 weeks.|هكذا يبدو «دروس» بعد 3 أسابيع.
Voir une panne de YouTube|See a YouTube outage|شاهد تعطّل يوتيوب
Revenir au premier jour|Back to day one|عُد إلى اليوم الأول
Durus est à jour|Durus is up to date|«دروس» محدَّث
Durus est à jour.|Durus is up to date.|«دروس» محدَّث.
Moins|Less|أقل
Plus|More|أكثر
Bientôt|Soon|قريبًا
Dans un an|In a year|بعد سنة
Tu peux revenir à 15 quand tu veux. Rien n’est perdu.|You can go back to 15 any time. Nothing is lost.|يمكنك العودة إلى 15 متى شئت. لا يضيع شيء.
À quelle heure ?|What time?|في أي ساعة؟
Choisir|Choose|اختر
Chercher|Search|بحث
Sujet, livre, savant|Subject, book, scholar|موضوع، كتاب، شيخ
Affiner|Refine|تصفية
Toutes les matières|All subjects|كل المواد
À découvrir|To discover|للاكتشاف
Pas pour moi|Not for me|لا يناسبني
Compris.|Got it.|فهمت.
Pour compléter ta dernière leçon|Goes with your last lesson|تكملة لدرسك الأخير
Au hasard|At random|عشوائي
Un savant que tu n’as pas encore écouté|A scholar you haven’t heard yet|شيخ لم تسمعه بعد
Tu as tout vu ici.|You’ve seen these ideas.|شاهدت كل هذه المقترحات.
D’autres idées|More ideas|اقتراحات أخرى
Encore d’autres idées|Even more ideas|المزيد من الاقتراحات
Rayons|Sections|الأقسام
Courts|Shorts|مقاطع قصيرة
Coran|Quran|القرآن
Savants|Scholars|العلماء
Savant|Scholar|الشيخ
Compilations|Compilations|مجموعات
Prêches|Sermons|الخطب
Facile pour moi|Easy for me|سهل عليّ
Durée|Length|المدة
Moins de 5 min|Under 5 min|أقل من 5 دقائق
5 à 15 min|5 to 15 min|من 5 إلى 15 دقيقة
15 à 30 min|15 to 30 min|من 15 إلى 30 دقيقة
30 à 60 min|30 to 60 min|من 30 إلى 60 دقيقة
Plus d’une heure|Over an hour|أكثر من ساعة
Matières|Subjects|المواد
Matière|Subject|المادة
Ce que croit le musulman|What a Muslim believes|ما يعتقده المسلم
Comment prier|How to pray|كيفية الصلاة
Règles de vie et d’adoration|Rules of life and worship|أحكام العبادات والمعاملات
Paroles et actes du Prophète ﷺ|Words and deeds of the Prophet ﷺ|أقوال النبي ﷺ وأفعاله
Le sens du Coran|The meaning of the Quran|معاني القرآن
Bien agir avec les autres|Good conduct with others|حسن التعامل مع الناس
Lire et comprendre|Read and understand|القراءة والفهم
La vie du Prophète ﷺ|The life of the Prophet ﷺ|حياة النبي ﷺ
Mariage, parents, enfants|Marriage, parents, children|الزواج والوالدان والأولاد
Ce qui vient après la mort|What comes after death|ما بعد الموت
Les usages d’avant l’islam|Customs from before Islam|عادات ما قبل الإسلام
Tout effacer|Clear all|امسح الكل
Tout voir|See all|عرض الكل
Un livre, un savant, du début à la fin|One book, one scholar, start to finish|كتاب واحد، شيخ واحد، من البداية إلى النهاية
Livres expliqués|Books explained|شروح الكتب
Chercher un livre|Search for a book|ابحث عن كتاب
Débutant|Beginner|مبتدئ
Intermédiaire|Intermediate|متوسط
Avancé|Advanced|متقدّم
Niveau non précisé|Level not given|المستوى غير محدد
Le Livre de l’Unicité|The Book of Monotheism|كتاب التوحيد
Reprendre|Resume|استأنف
J’ai le livre|I have the book|عندي الكتاب
Trouver le livre|Find the book|ابحث عن الكتاب
Suivre ce livre|Follow this book|تابع هذا الكتاب
Leçons|Lessons|الدروس
téléchargée|downloaded|منزَّل
en cours|in progress|جارٍ
…|…|…
Des extraits courts, à la suite, par sujet|Short clips, back to back, by subject|مقاطع قصيرة متتابعة حسب الموضوع
Récitations|Recitations|التلاوات
Chercher une sourate|Search for a surah|ابحث عن سورة
Une sourate, un récitateur|A surah, a reciter|سورة، قارئ
Nouveau|New|جديد
Pas encore vu|Not seen yet|لم يُشاهد بعد
Déjà vu|Already seen|شوهد
Suivant|Next|التالي
Suivi|Following|أتابعه
Suivre|Follow|تابع
Preuves en cours de vérification.|Evidence being checked.|الأدلة قيد التحقق.
Commencer par une leçon|Start with a lesson|ابدأ بدرس
Ses livres|Their books|كتبه
Ses leçons|Their lessons|دروسه
Extraits|Clips|مقاطع
C’est noté.|Noted.|سُجّل.
Aujourd’hui, nous lisons un nouveau chapitre.|Today we are reading a new chapter.|–
C’est une question importante.|This is an important question.|–
La réponse est dans le livre.|The answer is in the book.|–
Nous écrivons la leçon dans le cahier.|We write the lesson in the notebook.|–
Le maître explique et l’élève écoute.|The teacher explains and the student listens.|–
Je bois de l’eau le matin.|I drink water in the morning.|–
La maison est grande et la porte est petite.|The house is big and the door is small.|–
Je vais au marché demain.|I am going to the market tomorrow.|–
J’ai peu de temps.|I have little time.|–
J’aime la lecture, la nuit.|I like reading at night.|–
Mon frère travaille au bureau.|My brother works at the office.|–
Ce repas est délicieux.|This food is delicious.|–
Nous marchons jusqu’à l’école chaque jour.|We walk to school every day.|–
J’écris mon nom en arabe.|I write my name in Arabic.|–
Il fait froid en hiver.|The weather is cold in winter.|–
Aujourd’hui, nous lisons un nouveau chapitre et nous écrivons la leçon dans le cahier ; le maître explique et l’élève écoute.|Today we read a new chapter and write the lesson in the notebook; the teacher explains and the student listens.|–
nous lisons|we read|–
lire (il a lu)|to read (he read)|–
un chapitre|a chapter|–
porte, chapitre|door, chapter|–
nouveau|new|–
ce, ceci, c’est|this, this is|–
une question|a question|–
question|question|–
important|important|–
la réponse|the answer|–
réponse|answer|–
dans|in|–
le livre|the book|–
livre|book|–
nous écrivons|we write|–
écrire (il a écrit)|to write (he wrote)|–
la leçon|the lesson|–
leçon|lesson|–
le cahier|the notebook|–
cahier|notebook|–
le maître, l’enseignant|the teacher|–
maître, enseignant|teacher|–
il explique|he explains|–
expliquer (il a expliqué)|to explain (he explained)|–
et l’élève|and the student|–
élève, étudiant|student|–
il entend, il écoute|he hears, he listens|–
entendre (il a entendu)|to hear (he heard)|–
je bois|I drink|–
boire (il a bu)|to drink (he drank)|–
l’eau|the water|–
eau|water|–
le matin|the morning|–
matin|morning|–
la maison|the house|–
maison|house|–
grand|big|–
et la porte|and the door|–
petit|small|–
je vais|I go|–
aller (il est allé)|to go (he went)|–
vers, à|to|–
le marché|the market|–
marché|market|–
le lendemain|the next day|–
j’ai (chez moi)|I have (with me)|–
chez, auprès de|at, with|–
du temps|some time|–
temps, moment|time, moment|–
peu, en petite quantité|little, a small amount|–
peu|little|–
j’aime|I like|–
aimer (il a aimé)|to love (he loved)|–
la lecture|reading|–
lecture|reading|–
la nuit|the night|–
nuit|night|–
mon frère|my brother|–
frère|brother|–
il travaille|he works|–
travailler (il a travaillé)|to work (he worked)|–
le bureau|the office|–
bureau|office|–
le repas, la nourriture|the food, the meal|–
nourriture, repas|food, meal|–
délicieux|delicious|–
nous marchons|we walk|–
marcher (il a marché)|to walk (he walked)|–
l’école|the school|–
école|school|–
chaque|every|–
tout, chaque|all, every|–
jour|day|يوم
jours|days|أيام
mot|word|كلمة
mots|words|كلمة
j’écris|I write|–
mon nom|my name|–
nom|name|–
en arabe|in Arabic|–
l’arabe (la langue)|Arabic (the language)|–
le temps qu’il fait|the weather|–
air, temps qu’il fait|air, weather|–
froid|cold|–
l’hiver|the winter|–
hiver|winter|–
s|s|ث
Leçon|Lesson|الدرس
`,REGLES=`
# min|$1 {1:min}|$1 {1:min}
# h|$1:00|الساعة $1
environ # min|about $1 min|نحو $1 {1:ming}
environ # min par jour|about $1 min a day|نحو $1 {1:ming} في اليوم
encore # min|$1 min left|بقي $1 {1:min}
# pas|$1 {1:step}|$1 {1:step}
# pas à finir|$1 {1:step} to finish|بقي اليوم: $1 {1:step}
# pas faits sur #|$1 steps done out of $2|$1 من $2
# sur # cartes|$1 of $2 cards|$1 من $2
# sur # leçons|$1 of $2 lessons|الدروس: $1 من $2
# sur #|$1 of $2|$1 من $2
Question # sur #|Question $1 of $2|السؤال $1 من $2
Pas # sur #|Step $1 of $2|الخطوة $1 من $2
Pas # fait|Step $1 done|تمت الخطوة $1
extrait # sur #|clip $1 of $2|المقطع $1 من $2
# min de la leçon #|$1 min of lesson $2|$1 {1:min} من الدرس $2
# min de « @ »|$1 min of “$2”|$1 {1:min} من «$2»
Leçon # de @|Lesson $1 of $2|الدرس $1 من $2
leçon #|lesson $1|الدرس $1
Leçon #|Lesson $1|الدرس $1
Leçons # à #|Lessons $1 to $2|الدروس $1 إلى $2
Leçon # dans|Lesson $1 in|الدرس $1 بعد
Leçon # prévue aujourd’hui.|Lesson $1 planned for today.|الدرس $1 مقرَّر اليوم.
Leçon # prévue demain.|Lesson $1 planned for tomorrow.|الدرس $1 مقرَّر غدًا.
Explication de « @ »|Commentary on “$1”|شرح $1
# mot(s) à voir|$1 {1:word} to review|$1 {1:word} للمراجعة
# mot(s) courant(s)|$1 common {1:word}|$1 {1:wordc}
# mot(s) nouveau(x)|$1 new {1:word}|$1 {1:wordn}
# mot(s) de cette leçon|$1 {1:word} from this lesson|$1 {1:word} من هذا الدرس
# carte(s)|$1 {1:card}|$1 {1:card}
# carte(s) relue(s)|$1 {1:card} re-read|راجعت $1 {1:cardg}
Encore # carte(s)|$1 more {1:card}|$1 {1:cardm}
Aujourd’hui : # sur # cartes|Today: $1 of $2 cards|بطاقات اليوم: $1 من $2
Encore #|$1 more|$1 أخرى
# leçon(s)|$1 {1:lesson}|$1 {1:lesson}
# jour(s)|$1 {1:day}|$1 {1:day}
# jour(s) cette semaine|$1 {1:day} this week|$1 {1:day} هذا الأسبوع
Dans # jours|In $1 days|بعد $1 {1:dayg}
dans # jours|in $1 days|بعد $1 {1:dayg}
Dans environ # jours|In about $1 days|بعد نحو $1 {1:dayg}
dans environ # jours|in about $1 days|بعد نحو $1 {1:dayg}
minutes écoutées|minutes listened|دقيقة استماع
minute écoutée|minute listened|دقيقة استماع
« @ · demain », à # h|“$1 · tomorrow”, at $2:00|«$1 · غدًا»، الساعة $2
# % de mots connus|$1% known words|$1٪ من الكلمات معروفة
# % des mots de cette leçon sont dans tes mots connus.|$1% of the words in this lesson are words you know.|$1٪ من كلمات هذا الدرس في كلماتك المعروفة.
Compté sur # mots. # % n’ont pas été reconnus et ne comptent pas.|Counted on $1 words. $2% were not recognised and don’t count.|حُسبت النسبة على $1 كلمة، و$2٪ منها لم يُتعرَّف عليها فلم تُحسب.
# h #|$1 h $2|$1 س $2 د
# s|$1 s|$1 ث
@, petit jour|$1, short day|$1، يوم خفيف
@, fil fini|$1, plan done|$1، برنامج مكتمل
Livre commencé : @|Book started: $1|بدأت كتاب: $1
Prévu @.|Planned $1.|مقرَّر $1.
# dans le téléphone|$1 on the phone|$1 في الهاتف
# en attente|$1 waiting|$1 في الانتظار
# Mo|$1 MB|$1 ميغابايت
Ton fil : # min|Your plan: $1 min|برنامجك: $1 {1:min}
Choisir #|Choose $1|اختر $1
# vue(s)|$1 seen|شوهد $1
# nouvelle(s) cette semaine|$1 new this week|$1 جديد هذا الأسبوع
Rien pour « @ ».|Nothing for “$1”.|لا شيء عن «$1».
Enlever : @|Remove: $1|أزل: $1
Tu suis la @|You follow $1|تتابع $1
Tu suis le @|You follow $1|تتابع $1
Tu as regardé la @|You watched $1|شاهدت $1
Tu as regardé le @|You watched $1|شاهدت $1
Tu suis l’@|You follow $1|تتابع $1
Tu as regardé l’@|You watched $1|شاهدت $1
# extraits à la suite|$1 clips back to back|$1 {1:clip}
# sources|$1 sources|$1 {1:src}
Voir # leçon(s)|See $1 {1:lesson}|عرض $1 {1:lessong}
`,NOMS={badr:'Abd ar-Razzaq al-Badr',mutlaq:'Abdullah al-Mutlaq',qasim:'Abd al-Muhsin al-Qasim',afawzan:'Abdullah al-Fawzan',azfawzan:'Abd al-Aziz al-Fawzan',ghunayman:'Abdullah al-Ghunayman',ruhayli:'Sulayman ar-Ruhayli',uthaymin:'Ibn Uthaymin',sfawzan:'Salih al-Fawzan',thubayti:'Abd al-Bari ath-Thubayti',dawsari:'Yasir ad-Dawsari',balila:'Bandar Balila',suqayr:'Sami as-Suqayr',shinqiti:'Muhammad al-Mukhtar ash-Shinqiti',humayd:'Salih ibn Humayd',ibnbaz:'Ibn Baz',luhaydan:'Salih al-Luhaydan',alshaykh:'Salih Al ash-Shaykh',shuwayir:'Abd as-Salam ash-Shuwayir',usaymi:'Salih al-Usaymi',khudayr:'Abd al-Karim al-Khudayr',abbad:'Abd al-Muhsin al-Abbad'},TITRES=`
v5|The believers’ seeing Allah
v7|The virtue of charity
v6|The prayer for rain: definition, ruling and place
v8|The danger of spreading rumours on social media
v9|Spending the holidays in front of the television
v10|A message to parents and children for exam time
v11|Fasting: the ruling on painkiller injections and intravenous antibiotics
v13|What is required of us
v4|Lesson 5 · Commentary on “Mukhtasar Qawaid al-Irab”
v12|Friday sermon · Prophet’s Mosque, Madinah · 23 Muharram 1439
v14|Friday sermon · 19 Jumada al-Ula 1448
v1|Security and faith
v2|Live this Ramadan as if it were your last
v30|Review · Inheritance: an heir dies before the division (munasakhah), second case
v26|Loving good for others
v27|Weeping out of fear of Allah
v28|Lesson 3 · Commentary on the poem “al-Yatimah” (grammar)
v29|Lesson 4 · Commentary on the poem “al-Yatimah” (grammar)
v18|The difference between Islam and faith
v19|Is faith the same as tawhid (the oneness of Allah)?
v20|The remedy for intrusive thoughts (waswas)
v21|The prohibition of believing in bad omens
v22|The ruling on supplicating against one’s children
v23|How do I regain the blessing I lost because of my sin?
v24|The complete Hajj · Description of the Prophet’s Hajj ﷺ
t1|Lesson 1 · Commentary on “Kitab at-Tawhid”
t2|Lesson 2 · Commentary on “Kitab at-Tawhid”
t35|Lesson 35 · Commentary on “Kitab at-Tawhid”
t47|Lesson 47 · Commentary on “Kitab at-Tawhid”
r17|Lesson 17 · “ar-Rawd al-Murbi” · Cleaning oneself after the toilet (istinja)
r43|Lesson 43 · “ar-Rawd al-Murbi” · What breaks wudu
u32|Lesson 32 · “Umdat al-Ahkam” · Book of purification
u36|Lesson 36 · “Umdat al-Ahkam” · Book of prayer
a70|Lesson 70 · An-Nawawi’s Forty Hadith and Ibn Rajab’s additions
v15|Passage from Surah al-Hadid · Friday prayer, 7 Safar 1447
v16|Fajr prayer · Sacred Mosque of Makkah, 13 Jumada al-Ula 1448
v17|Surahs ad-Duha and ash-Sharh · Friday prayer, 1 Shawwal 1447
e7|Some terrors of the Day of Resurrection
e6|The believer needs to supplicate to Allah
e216|Explanation of Surah al-Ikhlas
e204|The meanings of the word “ummah” in the Quran
e178|The stories of the prophets in the Quran: no repetition
e56|Did Heraclius care about what Abu Sufyan told him about the Prophet ﷺ?
e174|Some harms of divorce
e184|Istikharah: how to do it, and where to place the supplication
e183|Illness: when may prostration be left out in prayer?
e187|Praying Isha behind an imam who is praying Tarawih?
e200|The nullification of deeds: two kinds
e203|Lesson 4 · The Book of Faith, Sahih al-Bukhari
e98|Why supplication is worship, reserved for Allah
e95|It is not allowed to fulfil a vow in a place where there was an idol or a festival of Jahiliyyah
e65|The Muwatta of Imam Malik · lesson 132
e147|The evil eye is real
e177|Calling to Islam, enjoining good and forbidding evil: what is the difference?
e154|Advice about backbiting
e153|The Prophet’s most frequent supplication ﷺ on the day of Arafah
e138|Travelling 70 km a day: is the prayer shortened?
arabe1x1|Non-Arabs can master Arabic too
arabe1x2|Speaking Arabic every day
arabe1x3|Grammar first, morphology next
arabe1x4|Dictionaries: read them, don’t memorise them
arabe1x5|Reading literature to keep your energy
arabe1x6|The story of “the camel of al-Furu”: learning without understanding
arabe2x1|Listen a lot and speak a lot
arabe2x2|Read aloud and be corrected
arabe2x3|Learn words in context
arabe2x4|Three books for the vocabulary of the Quran
arabe2x5|Note your finds, read Arabic literature
arabe2x6|One vowel can change the meaning
arabe2x7|Rhetoric: what words imply
arabe3x1|Raising children in Arabic, to understand the Quran and Sunnah
arabe3x2|“Learn Arabic”: Umar’s recommendation
arabe3x3|Grammar is a means, not the goal
arabe5x1|Three tips for grammar: rules, practice, analysis
arabe5x2|Choose a teacher who gives exercises
arabe5x3|Pronounce the Quran well before memorising it
arabe5x4|Read to a sheikh who corrects, without losing heart
priere1x1|Forgetting or sleep: pray as soon as you remember
priere1x2|Make them up all together, without waiting
priere1x3|In order, day after day, and if they are many
priere1x4|When you don’t know how many
priere1x5|With or without an excuse: the scholars’ two views
priere1x6|Aloud or quietly, and prayer left on purpose
jeune1x1|What breaks the fast, in brief
jeune1x2|The eight things that break the fast
jeune1x3|The three conditions: remembering, knowing, intending
arabe1|Learning Arabic
arabe2|Learning Arabic: practising
arabe3|Learning Arabic: why
arabe5|Learning Arabic: exercises and correction
priere1|How to make up missed prayers?
jeune1|What breaks the fast?
L-tawhid|Kitab at-Tawhid
L-arbain|An-Nawawi’s Forty Hadith
L-umda|Umdat al-Ahkam
L-rawd|ar-Rawd al-Murbi
L-yatima|al-Yatimah
`;
/* pluriels : singulier, duel, 3 à 10, 11 et plus */
const NBR={en:{min:['min','min'],step:['step','steps'],word:['word','words'],card:['card','cards'],lesson:['lesson','lessons'],day:['day','days'],clip:['clip','clips'],src:['source','sources']},
 ar:{min:['دقيقة','دقيقتان','دقائق','دقيقة'],step:['خطوة','خطوتان','خطوات','خطوة'],word:['كلمة','كلمتان','كلمات','كلمة'],card:['بطاقة','بطاقتان','بطاقات','بطاقة'],lesson:['درس','درسان','دروس','درسًا'],day:['يوم','يومان','أيام','يومًا'],clip:['مقطع','مقطعان متتابعان','مقاطع متتابعة','مقطعًا متتابعًا'],src:['مصدر واحد','مصدران','مصادر','مصدرًا'],
  /* après « بعد », « نحو » ou un verbe : autre forme du duel ; et l’adjectif accordé */
  ming:['دقيقة','دقيقتين','دقائق','دقيقة'],dayg:['يوم','يومين','أيام','يومًا'],lessong:['درس','درسين','دروس','درسًا'],cardg:['بطاقة','بطاقتين','بطاقات','بطاقة'],
  wordc:['كلمة شائعة','كلمتان شائعتان','كلمات شائعة','كلمة شائعة'],wordn:['كلمة جديدة','كلمتان جديدتان','كلمات جديدة','كلمة جديدة'],cardm:['بطاقة أخرى','بطاقتان أخريان','بطاقات أخرى','بطاقة أخرى']}};
const nbr=(L,k,n)=>{const f=NBR[L][k];return L==='en'?f[n===1?0:1]:f[n===1?0:n===2?1:n>=3&&n<=10?2:3]};

const D3={en:{},ar:{}},MANQUE=new Set();
const cle=s=>s.replace(/[\u00a0\u202f]/g,' ').replace(/['’]/g,'’').replace(/\s+/g,' ').trim();
const mets=t=>{for(const l of t.trim().split('\n')){const [f,e,a]=l.split('|');if(!a)continue;D3.en[cle(f)]=e;if(a!=='–')D3.ar[cle(f)]=a}};mets(DICO);
const TIT={};for(const l of TITRES.trim().split('\n')){const i=l.indexOf('|');TIT[l.slice(0,i)]=l.slice(i+1)}
for(const v of[...VID,...SEG,...CMP]){D3.ar[cle(v.fr)]=v.ar;if(TIT[v.id])D3.en[cle(v.fr)]=TIT[v.id]}
for(const s in SAV){D3.ar[cle(SAV[s].fr)]=SAV[s].ar;D3.en[cle(SAV[s].fr)]=NOMS[s]||SAV[s].fr}
for(const b in LIV){D3.ar[cle(LIV[b].fr)]=LIV[b].ar;D3.en[cle(LIV[b].fr)]=(TIT['L-'+b]||LIV[b].fr)}
const MOI={en:{},ar:{}},JRS={en:{},ar:{}},HIJ={en:{},ar:{}},app=(o,k,e,a)=>k.forEach((x,i)=>{o.en[x.toLowerCase()]=e[i];o.ar[x.toLowerCase()]=a[i]});
app(MOI,MO,['January','February','March','April','May','June','July','August','September','October','November','December'],['يناير','فبراير','مارس','أبريل','مايو','يونيو','يوليو','أغسطس','سبتمبر','أكتوبر','نوفمبر','ديسمبر']);
MOA.forEach((x,i)=>{MOI.en[x]=MOI.en[MO[i]].slice(0,3);MOI.ar[x]=MOI.ar[MO[i]]});
app(JRS,JR,['Sunday','Monday','Tuesday','Wednesday','Thursday','Friday','Saturday'],['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس','الجمعة','السبت']);
JR.forEach((x,i)=>{JRS.en[x.slice(0,3)+'.']=JRS.en[x].slice(0,3);JRS.ar[x.slice(0,3)+'.']=JRS.ar[x]});
app(HIJ,HM,['Muharram','Safar','Rabi al-Awwal','Rabi al-Thani','Jumada al-Ula','Jumada al-Akhira','Rajab','Shaban','Ramadan','Shawwal','Dhul-Qadah','Dhul-Hijjah'],['محرم','صفر','ربيع الأول','ربيع الآخر','جمادى الأولى','جمادى الآخرة','رجب','شعبان','رمضان','شوال','ذو القعدة','ذو الحجة']);
/* phrases avec un nombre */
const regles=t=>t.trim().split('\n').map(l=>{const [f,e,a]=l.split('|');return[new RegExp('^'+cle(f).replace(/[.?*+()[\]]/g,'\\$&').replace(/\\\((\w)\\\)/g,'$1?').replace(/#/g,'(\\d[\\d ]*)').replace(/@@/g,'([^·]+?)').replace(/@/g,'(.+?)')+'$'),e,a,(f.replace(/@@/g,'@').match(/[#@]/g)||[])]}),REG=regles(REGLES);
function un(s,L){if(!s||s.length===1||/^[\d\s.,:/×%+−-]+$/.test(s)||/[\u0600-\u06ff]/.test(s)&&!/[a-zà-ÿ]{2}/i.test(s))return s;const d=D3[L][s];if(d!=null)return d;let m;
 if(LANGS.some(l=>l[1]===s)||/^(Durus|OK)$/.test(s))return s;
 if((m=s.match(/^([\wûé]+\.?) (\d+)(?:er)? (\S+)$/i))&&JRS[L][m[1].toLowerCase()]&&MOI[L][m[3].toLowerCase()])return L==='en'?`${JRS.en[m[1].toLowerCase()]} ${m[2]} ${MOI.en[m[3].toLowerCase()]}`:`${JRS.ar[m[1].toLowerCase()]} ${m[2]} ${MOI.ar[m[3].toLowerCase()]}`;
 if(JRS[L][s.toLowerCase()])return JRS[L][s.toLowerCase()];
 if((m=s.match(/^(?:(\d+)(?:er)? )?(\S+?)(?: (\d{4}))?$/))&&MOI[L][m[2].toLowerCase()])return[m[1],MOI[L][m[2].toLowerCase()],m[3]].filter(Boolean).join(' ');
 if((m=s.match(/^(\d+)(?:er)? (.+) (\d{4})$/))&&HIJ[L][m[2].toLowerCase()])return `${m[1]} ${HIJ[L][m[2].toLowerCase()]} ${m[3]}`;
 for(const [re,e,a,k] of REG)if((m=s.match(re))){let i=0;const g=m.slice(1).map((x,n)=>k[n]==='@'?un(cle(x),L)??x:x);return(L==='en'?e:a).replace(L==='ar'?/\$(\d) \{\1:(\w+)\}/g:/$^/g,(m,n,c)=>+g[n-1]<3&&+g[n-1]>0?nbr(L,c,+g[n-1]):m).replace(/\{(\d):(\w+)\}/g,(_,n,c)=>nbr(L,c,parseInt(g[n-1].replace(/ /g,'')))).replace(/\$(\d)/g,(_,n)=>g[n-1])}
 MANQUE.add(s);return null}
/* un texte : entier, puis morceau par morceau autour de « · » */
function tx(s){const L=J().lg;if(L==='fr'||!s)return s;const k=cle(s);if(!k)return s;const av=s.match(/^\s*/)[0],ap=s.match(/\s*$/)[0],n=MANQUE.size,e=un(k,L);if(e!=null)return av+e+ap;
 if(k.includes('·')){const p=k.split(/\s*·\s*/).map(x=>x?un(x,L):'');if(p.every(x=>x!=null)){MANQUE.delete(k);return av+p.join(' · ').trim()+ap}
  return av+p.map((x,i)=>x??k.split(/\s*·\s*/)[i]).join(' · ')+ap}
 return s}
const FAITS=new WeakMap();
function trad(r){if(J().lg==='fr'||!r)return;if(r.nodeType===3){noeud(r);return}if(r.nodeType!==1||r.closest('svg,script,style'))return;
 const w=document.createTreeWalker(r,5);let n=r;do{if(n.nodeType===3)noeud(n);else for(const a of['aria-label','placeholder']){const v=n.getAttribute(a);if(v&&FAITS.get(n)!==v){const t=tx(v);FAITS.set(n,t);if(t!==v)n.setAttribute(a,t)}}}while(n=w.nextNode())}
function noeud(n){const v=n.nodeValue;if(!v.trim()||FAITS.get(n)===v||n.parentElement&&n.parentElement.closest('svg,[lang]:not(html)'))return;const t=tx(v);FAITS.set(n,t);if(t!==v)n.nodeValue=t}
new MutationObserver(l=>{if(J().lg!=='fr')for(const m of l)for(const n of m.addedNodes)trad(n)}).observe($('#phone'),{childList:true,subtree:true});
let lgVu='fr';
/* la langue change aussi le sens de lecture et les onglets */
function langue(){const L=J().lg,r=document.documentElement;r.lang=L;$('#phone').dir=L==='ar'?'rtl':'ltr';r.dataset.lg=L;
 $$('#tabs a').forEach((a,i)=>{const s=$('span',a);s.dataset.fr=s.dataset.fr||s.textContent;s.textContent=s.dataset.fr});lgVu=L}
const render1=render;render=function(a){if(lgVu!==J().lg)langue();render1(a)};
ACT.langue=d=>{J().lg=d.v;if(d.q)J().q=1;closeSheet();$('#toast').hidden=true;render(true)};
