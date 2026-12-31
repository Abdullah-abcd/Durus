/* Données de la maquette. Titres arabes et savants : tirés de docs/refonte/echantillon.csv. Titres français : traduits à la main. */
const SAV={
 badr:{fr:"’Abd ar-Razzâq al-Badr",ar:"عبد الرزاق البدر"},
 mutlaq:{fr:"’Abdallâh al-Moutlaq",ar:"عبد الله المطلق"},
 qasim:{fr:"’Abd al-Mouhsin al-Qâsim",ar:"عبد المحسن القاسم"},
 afawzan:{fr:"’Abdallâh al-Fawzân",ar:"عبد الله الفوزان"},
 azfawzan:{fr:"’Abd al-’Azîz al-Fawzân",ar:"عبد العزيز الفوزان"},
 ghunayman:{fr:"’Abdallâh al-Ghounaymân",ar:"عبد الله الغنيمان"},
 ruhayli:{fr:"Soulaymân ar-Rouhaylî",ar:"سليمان الرحيلي"},
 uthaymin:{fr:"Ibn ’Outheymine",ar:"ابن عثيمين"},
 sfawzan:{fr:"Sâlih al-Fawzân",ar:"صالح الفوزان"},
 thubayti:{fr:"’Abd al-Bârî ath-Thoubaytî",ar:"عبد الباري الثبيتي"},
 dawsari:{fr:"Yâsir ad-Dawsarî",ar:"ياسر الدوسري"},
 balila:{fr:"Bandar Balîla",ar:"بندر بليلة"},
 suqayr:{fr:"Sâmî as-Souqayr",ar:"سامي الصقير"},
 shinqiti:{fr:"Mouhammad al-Moukhtâr ach-Chinqîtî",ar:"محمد المختار الشنقيطي"},
 humayd:{fr:"Sâlih ibn Houmayd",ar:"صالح بن حميد"},
 ibnbaz:{fr:"Ibn Bâz",ar:"ابن باز"},
 luhaydan:{fr:"Sâlih al-Louhaydân",ar:"صالح اللحيدان"},
 alshaykh:{fr:"Sâlih Âl ach-Chaykh",ar:"صالح آل الشيخ"},
 shuwayir:{fr:"’Abd as-Salâm ach-Chouway’ir",ar:"عبد السلام الشويعر"},
 usaymi:{fr:"Sâlih al-’Ousaymî",ar:"صالح العصيمي"},
 khudayr:{fr:"’Abd al-Karîm al-Khoudayr",ar:"عبد الكريم الخضير"},
 abbad:{fr:"’Abd al-Mouhsin al-’Abbâd",ar:"عبد المحسن العباد"}
};
/* Les 11 matières de l'application (Courses.kt, « subjects »). d : expliquée en français simple. le : pour la ligne « pourquoi ».
   r : 1 = rayon (forme de contenu), pas une matière : ces leçons n'ont pas de matière connue. */
const MAT={
 aqida:{fr:"Croyance",le:"la Croyance",ic:"star",d:"Ce que croit le musulman"},priere:{fr:"Prière",le:"la Prière",ic:"tapis",d:"Comment prier"},
 fiqh:{fr:"Fiqh",le:"le Fiqh",ic:"scale",d:"Règles de vie et d’adoration"},hadith:{fr:"Hadith",le:"le Hadith",ic:"book",d:"Paroles et actes du Prophète ﷺ"},
 tafsir:{fr:"Tafsir",le:"le Tafsir",ic:"ouvert",d:"Le sens du Coran"},comportement:{fr:"Comportement",le:"le Comportement",ic:"heart",d:"Bien agir avec les autres"},
 arabe:{fr:"Langue arabe",le:"la Langue arabe",ic:"lang",d:"Lire et comprendre"},sira:{fr:"Sira et biographies",le:"la Sira",ic:"route",d:"La vie du Prophète ﷺ"},
 famille:{fr:"Famille",le:"la Famille",ic:"maison",d:"Mariage, parents, enfants"},audela:{fr:"Au-delà",le:"l’Au-delà",ic:"horizon",d:"Ce qui vient après la mort"},
 jahiliyya:{fr:"Quitter la Jahiliyya",le:"ce sujet",ic:"sortie",d:"Les usages d’avant l’islam"},
 rappels:{fr:"Rappels",ic:"leaf",d:"Conseils pour le cœur",r:1},preches:{fr:"Prêches",ic:"mic",d:"Discours du vendredi",r:1},coran:{fr:"Coran",ic:"wave",d:"Récitations",r:1}
};
const MATS=Object.keys(MAT).filter(m=>!MAT[m].r);
/* c : V savant filmé · F images · P photo fixe · T texte fixe. st : sous-titres (2 = arabe + français, 1 = arabe seul, 0 = aucun), valeurs de démonstration. */
const VID=[
 {id:"v5",s:"qasim",m:"aqida",d:168,c:"V",st:2,fr:"La vision d’Allah par les croyants",ar:"رؤية المؤمنين لله"},
 {id:"v7",s:"mutlaq",m:"rappels",d:621,c:"V",st:2,fr:"Le mérite de l’aumône",ar:"فضل الصدقة"},
 {id:"v6",s:"mutlaq",m:"priere",d:552,c:"V",st:2,fr:"La prière pour demander la pluie : définition, statut et lieu",ar:"صلاة الاستسقاء تعريفها وحكمها ومكانها"},
 {id:"v8",s:"mutlaq",m:"comportement",d:173,c:"V",st:1,fr:"Le danger de répandre des rumeurs sur les réseaux sociaux",ar:"خطورة نشر الإشاعات في وسائل التواصل الاجتماعي"},
 {id:"v9",s:"azfawzan",m:"comportement",d:187,c:"V",st:2,fr:"Passer ses vacances devant la télévision",ar:"قضاء أوقات الإجازة أمام التلفاز"},
 {id:"v10",s:"azfawzan",m:"famille",d:246,c:"V",st:1,fr:"Message aux parents et aux enfants pour la période des examens",ar:"رسالة للآباء والأبناء في التعامل في الاختبارات"},
 {id:"v11",s:"azfawzan",m:"fiqh",d:47,c:"V",st:0,sh:1,fr:"Jeûne : le statut des piqûres antidouleur et de l’antibiotique en intraveineuse",ar:"حكم استخدام الإبر المسكنة والمضاد الحيوي في الوريد للصائم"},
 {id:"v13",s:"ghunayman",m:"rappels",d:444,c:"V",st:1,fr:"Ce qui nous incombe",ar:"ما يجب علينا"},
 {id:"v4",s:"afawzan",m:"arabe",d:5466,c:"V",st:0,b:"qawaid",n:5,fr:"Leçon 5 · Explication de « Moukhtasar Qawâ’id al-I’râb »",ar:"الدرس الخامس من شرح مختصر قواعد الإعراب"},
 {id:"v12",s:"qasim",m:"preches",d:1972,c:"V",st:0,fr:"Prêche du vendredi · Mosquée du Prophète, Médine · 23 Mouharram 1439",ar:"خطبة الجمعة · المسجد النبوي · ٢٣ محرم ١٤٣٩"},
 {id:"v14",s:"thubayti",m:"preches",d:855,c:"V",st:0,fr:"Prêche du vendredi · 19 Joumâdâ al-Oûlâ 1448",ar:"خطبة الجمعة ١٩ جمادى الأولى ١٤٤٨"},
 {id:"v1",vt:1,s:"badr",m:"aqida",d:60,c:"V",st:2,sh:1,tr:1,fr:"La sécurité et la foi",ar:"الأمن والإيمان"},
 {id:"v2",vt:1,s:"badr",m:"rappels",d:60,c:"V",st:2,sh:1,tr:1,fr:"Vis ce Ramadan comme s’il était le dernier de ta vie",ar:"اجعل هذا الرمضان كأنه آخر رمضان في حياتك"},
 {id:"v30",s:"qasim",m:"fiqh",d:531,c:"F",st:0,fr:"Révision · Héritage : un héritier meurt avant le partage (mounâsakha), deuxième cas",ar:"مراجعة: باب المناسخة؛ الحالة الثانية"},
 {id:"v26",s:"mutlaq",m:"comportement",d:525,c:"P",st:0,fr:"Aimer le bien pour autrui",ar:"محبة الخير للغير"},
 {id:"v27",s:"mutlaq",m:"rappels",d:399,c:"P",st:0,fr:"Pleurer par crainte d’Allah",ar:"البكاء من خشية الله"},
 {id:"v28",s:"afawzan",m:"arabe",d:4411,c:"P",st:0,b:"yatima",n:3,fr:"Leçon 3 · Explication du poème « al-Yatîma » (grammaire)",ar:"الدرس الثالث من شرح منظومة اليتيمة في النحو"},
 {id:"v29",s:"afawzan",m:"arabe",d:5254,c:"P",st:0,b:"yatima",n:4,fr:"Leçon 4 · Explication du poème « al-Yatîma » (grammaire)",ar:"الدرس الرابع من شرح منظومة اليتيمة في النحو"},
 {id:"v18",s:"uthaymin",m:"aqida",d:186,c:"T",st:0,fr:"La différence entre l’islam et la foi",ar:"الفرق بين الإسلام والإيمان"},
 {id:"v19",s:"uthaymin",m:"aqida",d:166,c:"T",st:0,fr:"La foi est-elle le tawhîd (l’unicité d’Allah) ?",ar:"هل الإيمان هو التوحيد ؟"},
 {id:"v20",s:"sfawzan",m:"rappels",d:15,c:"T",st:0,sh:1,fr:"Le remède contre les pensées qui reviennent sans cesse (waswâs)",ar:"علاج الوسواس"},
 {id:"v21",s:"sfawzan",m:"aqida",d:16,c:"T",st:0,sh:1,fr:"L’interdiction de croire aux mauvais présages",ar:"النهي عن التشاؤم"},
 {id:"v22",s:"sfawzan",m:"famille",d:22,c:"T",st:0,sh:1,fr:"Le statut de l’invocation contre ses enfants",ar:"حكم الدعاء على الأولاد"},
 {id:"v23",s:"ruhayli",m:"rappels",d:312,c:"T",st:0,fr:"Comment retrouver le bienfait perdu à cause de mon péché ?",ar:"كيف أسترجع النعمة التي ذهبت بسبب معصيتي؟"},
 {id:"v24",s:"ruhayli",m:"fiqh",d:4255,c:"T",st:0,fr:"Le Hajj complet · Description du pèlerinage du Prophète ﷺ",ar:"الحج الكامل - صفة حج النبي صلى الله عليه وسلم"},
 {id:"t1",s:"uthaymin",m:"aqida",d:5496,c:"T",st:0,b:"tawhid",n:1,fr:"Leçon 1 · Explication de « Kitâb at-Tawhîd »",ar:"الدرس الأول ــ شرح كتاب التوحيد"},
 {id:"t2",s:"uthaymin",m:"aqida",d:5597,c:"T",st:0,b:"tawhid",n:2,fr:"Leçon 2 · Explication de « Kitâb at-Tawhîd »",ar:"الدرس الثاني ــ شرح كتاب التوحيد"},
 {id:"t35",s:"uthaymin",m:"aqida",d:4338,c:"T",st:0,b:"tawhid",n:35,fr:"Leçon 35 · Explication de « Kitâb at-Tawhîd »",ar:"الدرس الخامس والثلاثون ــ شرح كتاب التوحيد"},
 {id:"t47",s:"uthaymin",m:"aqida",d:5793,c:"T",st:0,b:"tawhid",n:47,fr:"Leçon 47 · Explication de « Kitâb at-Tawhîd »",ar:"الدرس السابع والأربعون ــ شرح كتاب التوحيد"},
 {id:"r17",s:"suqayr",m:"fiqh",d:765,c:"T",st:0,b:"rawd",n:17,fr:"Leçon 17 · « ar-Rawd al-Mourbi’ » · Se purifier après les toilettes (istinjâ’)",ar:"شرح الروض المربع | كتاب الطهارة | باب الاستنجاء | 017"},
 {id:"r43",s:"suqayr",m:"fiqh",d:1271,c:"T",st:0,b:"rawd",n:43,fr:"Leçon 43 · « ar-Rawd al-Mourbi’ » · Ce qui annule les ablutions",ar:"شرح الروض المربع | كتاب الطهارة | باب نواقض الوضوء | 043"},
 {id:"u32",s:"shinqiti",m:"hadith",d:4111,c:"T",st:0,b:"umda",n:32,fr:"Leçon 32 · « ’Oumdat al-Ahkâm » · Livre de la purification",ar:"٣٢. شرح كتاب عمدة الأحكام (درس ٣٢) من كتاب الطهارة"},
 {id:"u36",s:"shinqiti",m:"hadith",d:3649,c:"T",st:0,b:"umda",n:36,fr:"Leçon 36 · « ’Oumdat al-Ahkâm » · Livre de la prière",ar:"٣٦. شرح كتاب عمدة الأحكام (درس ٣٦) من كتاب الصلاة"},
 {id:"a70",s:"humayd",m:"hadith",d:3437,c:"T",st:0,b:"arbain",n:70,fr:"Leçon 70 · Les Quarante Hadiths d’an-Nawawî et les ajouts d’Ibn Rajab",ar:"شرح الأربعين النووية وزيادات ابن رجب عليها / 70"},
 {id:"v15",s:"dawsari",m:"coran",d:157,c:"V",st:0,k:"r",fr:"Passage de la sourate al-Hadîd · Prière du vendredi, 7 Safar 1447",ar:"تلاوة من سورة الحديد · صلاة الجمعة ٧ صفر ١٤٤٧"},
 {id:"v16",s:"balila",m:"coran",d:320,c:"V",st:0,k:"r",fr:"Prière du Fajr · Mosquée sacrée de La Mecque, 13 Joumâdâ al-Oûlâ 1448",ar:"صلاة الفجر من الحرم المكي ١٣ جمادى الأولى ١٤٤٨"},
 {id:"v17",s:"qasim",m:"coran",d:177,c:"V",st:0,k:"r",fr:"Sourates ad-Douhâ et ach-Charh · Prière du vendredi, 1er Chawwâl 1447",ar:"سورتي الضحى والشرح · صلاة الجمعة ١ شوال ١٤٤٧"}
];
/* Leçons sans image dans img.js : vrais titres de l'échantillon, français traduit à la main. La vignette est le nom du savant. */
VID.push(
 {id:"e7",y:"Q9Q1oCtkezA",s:"ruhayli",m:"audela",d:60,c:"V",st:0,fr:"Quelques terreurs du Jour de la Résurrection",ar:"من أهوال يوم القيامة"},
 {id:"e6",y:"IVpkj-TOTIs",s:"badr",m:"rappels",d:498,c:"T",st:0,fr:"Le croyant a besoin d’invoquer Allah",ar:"حاجة المؤمن إلى الأدعية"},
 {id:"e216",y:"QEiwtjmh3PI",s:"uthaymin",m:"tafsir",d:473,c:"T",st:0,fr:"Explication de la sourate al-Ikhlâs",ar:"تفسير سورة الإخلاص"},
 {id:"e204",y:"HOoP6nkwF8I",s:"ghunayman",m:"tafsir",d:89,c:"T",st:0,fr:"Les sens du mot « oumma » dans le Coran",ar:"إطلاقات الأمة في القرآن الكريم"},
 {id:"e178",y:"6b8U9dcoVSI",s:"alshaykh",m:"sira",d:54,c:"T",st:0,fr:"Les récits des prophètes dans le Coran : pas de répétition",ar:"قصص الأنبياء في القرآن لا تكرار فيها"},
 {id:"e56",y:"-bsMvT4NEZY",s:"uthaymin",m:"sira",d:136,c:"T",st:0,fr:"Héraclius s’est-il soucié de ce qu’Aboû Soufyân lui a dit du Prophète ﷺ ?",ar:"هل اهتم هرقل بما قال له أبو سفيان عن النبي ﷺ؟"},
 {id:"e174",y:"EVBkGMPiEis",s:"uthaymin",m:"famille",d:60,c:"T",st:0,fr:"Des méfaits du divorce",ar:"من مفاسد الطلاق"},
 {id:"e184",y:"xCcyPkghFoo",s:"khudayr",m:"priere",d:147,c:"T",st:0,fr:"L’istikhâra : comment la faire, et où placer l’invocation",ar:"كيفية الاستخارة وموضع الدعاء منها"},
 {id:"e183",y:"_-xND8Us6Dk",s:"khudayr",m:"priere",d:155,c:"T",st:0,fr:"Malade : quand peut-on laisser la prosternation dans la prière ?",ar:"متى يجوز للإنسان ترك السجود في الصلاة بعذر المرض"},
 {id:"e187",y:"o3wDujInmjQ",s:"azfawzan",m:"priere",d:136,c:"P",st:0,fr:"Prier le ’Ichâ derrière un imam qui prie le Tarâwîh ?",ar:"هل يشرع صلاة العشاء خلف إمام يصلي التراويح؟"},
 {id:"e200",y:"_RHm6c2j6oY",s:"ghunayman",m:"aqida",d:165,c:"P",st:0,fr:"L’annulation des œuvres : deux sortes",ar:"إحباط الأعمال نوعان"},
 {id:"e203",y:"Bi3Jlqfxfis",s:"ghunayman",m:"hadith",d:896,c:"T",st:0,fr:"Leçon 4 · Le Livre de la foi, Sahîh al-Boukhârî",ar:"شرح كتاب الإيمان من صحيح البخاري (الدرس ٤)"},
 {id:"e98",y:"zPpAFvZF2qA",s:"badr",m:"aqida",d:147,c:"T",st:0,fr:"Pourquoi l’invocation est une adoration, réservée à Allah",ar:"وجه كون الدعاء عبادةً لا تُصرَف إلا لله"},
 {id:"e95",y:"EjW6eP4chzQ",s:"badr",m:"jahiliyya",d:41,c:"T",st:0,fr:"Il n’est pas permis d’accomplir un vœu dans un lieu où il y avait une idole ou une fête de la Jâhiliyya",ar:"عدم جواز الوفاء بالنذر في البقعة التي كان فيها وثنٌ أو عيدٌ جاهليٌّ"},
 {id:"e65",y:"d5pnTiecedQ",s:"abbad",m:"hadith",d:3366,c:"T",st:0,fr:"Le Mouwatta’ de l’imam Mâlik · leçon 132",ar:"موطأ الإمام مالك {{132}}"},
 {id:"e147",y:"sIIsE8sQYgI",s:"alshaykh",m:"aqida",d:1354,c:"T",st:0,fr:"Le mauvais œil est une réalité",ar:"العين: حق"},
 {id:"e177",y:"C2ChND20IIU",s:"alshaykh",m:"comportement",d:167,c:"T",st:0,fr:"Appeler à l’islam, ordonner le bien et interdire le mal : quelle différence ?",ar:"الفرق بين الدعوة والأمر بالمعروف والنهي عن المنكر"},
 {id:"e154",y:"vNk-gpVDtKI",s:"shinqiti",m:"comportement",d:75,c:"T",st:0,fr:"Un conseil sur la médisance",ar:"نصيحة تربوية بليغة (الغيبة)"},
 {id:"e153",y:"G-9CZGDwDTc",s:"shinqiti",m:"rappels",d:59,c:"T",st:0,fr:"L’invocation la plus fréquente du Prophète ﷺ le jour de ’Arafat",ar:"أكثر دعاء النبي ﷺ يوم عرفة"},
 {id:"e138",y:"K6OKqzlKmuo",s:"uthaymin",m:"priere",d:50,c:"T",st:0,fr:"Faire 70 km par jour : raccourcit-on la prière ?",ar:"هل يقصر من يسافر 70 كيلو يوميا"}
);
/* arrivées cette semaine : valeurs de démonstration */
for(const i of["v14","v10","v11","e184","e200","e154","e216","v6"])VID.find(v=>v.id===i).nw=1;
/* niv : 1 débutant, 2 intermédiaire, 3 avancé, 0 inconnu (exemples à valider par une table relue). tot : plus grand numéro de leçon vu dans l'échantillon. */
const LIV={
 tawhid:{fr:"Kitâb at-Tawhîd",sub:"Le Livre de l’Unicité",ar:"كتاب التوحيد",s:"uthaymin",m:"aqida",niv:2,tot:47},
 arbain:{fr:"Les Quarante Hadiths d’an-Nawawî",sub:"Avec les ajouts d’Ibn Rajab",ar:"الأربعون النووية",s:"humayd",m:"hadith",niv:1,tot:76},
 umda:{fr:"’Oumdat al-Ahkâm",sub:"Les hadiths des règles",ar:"عمدة الأحكام",s:"shinqiti",m:"hadith",niv:2,tot:36},
 rawd:{fr:"ar-Rawd al-Mourbi’",sub:"Fiqh hanbalite",ar:"الروض المربع",s:"suqayr",m:"fiqh",niv:3,tot:94},
 yatima:{fr:"al-Yatîma",sub:"Poème de grammaire arabe",ar:"منظومة اليتيمة في النحو",s:"afawzan",m:"arabe",niv:0,tot:8},
 qawaid:{fr:"Moukhtasar Qawâ’id al-I’râb",sub:"Les règles de l’analyse grammaticale",ar:"مختصر قواعد الإعراب",s:"afawzan",m:"arabe",niv:0,tot:5}
};
const NIV=["Niveau non précisé","Débutant","Intermédiaire","Avancé"];
/* Phrases « Exemple » : langue de tous les jours, vocalisées, écrites pour la maquette (aucun texte religieux).
   [forme affichée, sens de cette forme, forme de base, sens de la forme de base]. Les 5 premières servent aussi de sous-titres. */
const SUB=[
 {fr:"Aujourd’hui, nous lisons un nouveau chapitre.",w:[["اَلْيَوْمَ","aujourd’hui","يَوْم","jour"],["نَقْرَأُ","nous lisons","قَرَأَ","lire (il a lu)"],["بَابًا","un chapitre","بَاب","porte, chapitre"],["جَدِيدًا","nouveau","جَدِيد","nouveau"]]},
 {fr:"C’est une question importante.",w:[["هٰذَا","ce, ceci, c’est","هٰذَا","ce, ceci, c’est"],["سُؤَالٌ","une question","سُؤَال","question"],["مُهِمٌّ","important","مُهِمّ","important"]]},
 {fr:"La réponse est dans le livre.",w:[["اَلْجَوَابُ","la réponse","جَوَاب","réponse"],["فِي","dans","فِي","dans"],["الْكِتَابِ","le livre","كِتَاب","livre"]]},
 {fr:"Nous écrivons la leçon dans le cahier.",w:[["نَكْتُبُ","nous écrivons","كَتَبَ","écrire (il a écrit)"],["الدَّرْسَ","la leçon","دَرْس","leçon"],["فِي","dans","فِي","dans"],["الدَّفْتَرِ","le cahier","دَفْتَر","cahier"]]},
 {fr:"Le maître explique et l’élève écoute.",w:[["اَلْمُعَلِّمُ","le maître, l’enseignant","مُعَلِّم","maître, enseignant"],["يَشْرَحُ","il explique","شَرَحَ","expliquer (il a expliqué)"],["وَالطَّالِبُ","et l’élève","طَالِب","élève, étudiant"],["يَسْمَعُ","il entend, il écoute","سَمِعَ","entendre (il a entendu)"]]},
 {fr:"Je bois de l’eau le matin.",w:[["أَشْرَبُ","je bois","شَرِبَ","boire (il a bu)"],["الْمَاءَ","l’eau","مَاء","eau"],["فِي","dans","فِي","dans"],["الصَّبَاحِ","le matin","صَبَاح","matin"]]},
 {fr:"La maison est grande et la porte est petite.",w:[["اَلْبَيْتُ","la maison","بَيْت","maison"],["كَبِيرٌ","grand","كَبِير","grand"],["وَالْبَابُ","et la porte","بَاب","porte, chapitre"],["صَغِيرٌ","petit","صَغِير","petit"]]},
 {fr:"Je vais au marché demain.",w:[["أَذْهَبُ","je vais","ذَهَبَ","aller (il est allé)"],["إِلَى","vers, à","إِلَى","vers, à"],["السُّوقِ","le marché","سُوق","marché"],["غَدًا","demain","غَد","le lendemain"]]},
 {fr:"J’ai peu de temps.",w:[["عِنْدِي","j’ai (chez moi)","عِنْدَ","chez, auprès de"],["وَقْتٌ","du temps","وَقْت","temps, moment"],["قَلِيلٌ","peu, en petite quantité","قَلِيل","peu"]]},
 {fr:"J’aime la lecture, la nuit.",w:[["أُحِبُّ","j’aime","أَحَبَّ","aimer (il a aimé)"],["الْقِرَاءَةَ","la lecture","قِرَاءَة","lecture"],["فِي","dans","فِي","dans"],["اللَّيْلِ","la nuit","لَيْل","nuit"]]},
 {fr:"Mon frère travaille au bureau.",w:[["أَخِي","mon frère","أَخ","frère"],["يَعْمَلُ","il travaille","عَمِلَ","travailler (il a travaillé)"],["فِي","dans","فِي","dans"],["الْمَكْتَبِ","le bureau","مَكْتَب","bureau"]]},
 {fr:"Ce repas est délicieux.",w:[["هٰذَا","ce, ceci, c’est","هٰذَا","ce, ceci, c’est"],["الطَّعَامُ","le repas, la nourriture","طَعَام","nourriture, repas"],["لَذِيذٌ","délicieux","لَذِيذ","délicieux"]]},
 {fr:"Nous marchons jusqu’à l’école chaque jour.",w:[["نَمْشِي","nous marchons","مَشَى","marcher (il a marché)"],["إِلَى","vers, à","إِلَى","vers, à"],["الْمَدْرَسَةِ","l’école","مَدْرَسَة","école"],["كُلَّ","chaque","كُلّ","tout, chaque"],["يَوْمٍ","jour","يَوْم","jour"]]},
 {fr:"J’écris mon nom en arabe.",w:[["أَكْتُبُ","j’écris","كَتَبَ","écrire (il a écrit)"],["اسْمِي","mon nom","اِسْم","nom"],["بِالْعَرَبِيَّةِ","en arabe","اَلْعَرَبِيَّة","l’arabe (la langue)"]]},
 {fr:"Il fait froid en hiver.",w:[["اَلْجَوُّ","le temps qu’il fait","جَوّ","air, temps qu’il fait"],["بَارِدٌ","froid","بَارِد","froid"],["فِي","dans","فِي","dans"],["الشِّتَاءِ","l’hiver","شِتَاء","hiver"]]}
];
const NSUB=5; /* phrases utilisées comme sous-titres */
/* leçons (avec image et sous-titres) d'où viennent les mots d'exemple */
const LV=["v7","v6","v9","v5","v8","v10","v13"];
const VOISIN={aqida:["tafsir","jahiliyya","rappels","audela"],priere:["fiqh","hadith"],fiqh:["priere","hadith"],hadith:["fiqh","sira","aqida"],tafsir:["aqida","sira","hadith"],arabe:["tafsir","hadith"],comportement:["famille","rappels"],sira:["tafsir","hadith"],famille:["comportement","rappels"],audela:["aqida","rappels"],jahiliyya:["aqida","fiqh"],rappels:["comportement","audela","aqida"],preches:["rappels","comportement"],coran:["tafsir","rappels"]};
/* Événement → leçons, table relue à la main (FAITS-hegire.md §3 et §4). Vide = la puce seule. */
const EVV={blancs:["jeune1x1","jeune1x2","v11"],ramadan:["v2","jeune1x1","v11","jeune1x2"],arafat:["e153"],vendredi:["v14"]};

/* vraies adresses YouTube, pour « Copier le lien » */
const YT={"v1":"n2wU6kvE808","v2":"SyonkKaU4SU","v4":"XFjXJomagI0","v5":"qnqdMoTF5YM","v6":"eVIjTqfXr2k","v7":"F3LFWyEw84A","v8":"aILKYwwtvFo","v9":"Sjui-BE-V7U","v10":"v745M9AoRJQ","v11":"rTIxmqEVdXg","v12":"gLAdKaAYfPU","v13":"aYx2eEXV6PQ","v14":"wwjs23iSvHY","v15":"6PPHvxOrQSY","v16":"3Fg9hHdkeKc","v17":"jFvj3sWLnJw","v18":"_GinXc0bxtc","v19":"DtrwFJAD_Fk","v20":"QU_YkpsfPjQ","v21":"1QEd9llZ2Hs","v22":"qykYxN9aDzU","v23":"qh7MJJoZpJ8","v24":"eFCnJZp4uVQ","v26":"yd9VmpHAG4o","v27":"lePRtS-D-Tc","v28":"skKa3pd0UDw","v29":"g_BpeWVF8b4","v30":"1CwDjeL5sVo","t1":"_HekLZ9wcT0","t2":"Yy2kzSRdcwk","t35":"pI0IBYzRUyU","t47":"-hJaNe-uMYs","r17":"p5VAreTAldU","r43":"NCsRgeEjmqA","u32":"nXWrLWJFp2A","u36":"XV4zUF5M_9E","a70":"V5nWUxuZ3cI"};
for(const g of SEG)if(IMG[g.y])IMG[g.id]=IMG[g.y];
{const c=CMP.find(c=>c.id==='priere1');c.m='priere';for(const g of SEG)if(g.x==='priere1')g.m='priere'}
/* sans image, ou image avec un visage (retirée d'img.js) : le nom calligraphié sur un aplat, le même partout */
const APLAT='data:image/svg+xml;base64,'+btoa('<svg xmlns="http://www.w3.org/2000/svg"><rect width="100%" height="100%" fill="#0F4B47"/></svg>');
for(const v of [...VID,...SEG])if(!IMG[v.id]){IMG[v.id]=[APLAT];v.ni=1;if(v.y)YT[v.id]=v.y}
CMP.find(c=>c.id==='arabe3').im=2; /* image différente des deux autres */
