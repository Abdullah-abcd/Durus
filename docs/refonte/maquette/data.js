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
 khudayr:{fr:"’Abd al-Karîm al-Khoudayr",ar:"عبد الكريم الخضير"}
};
/* d : la matière expliquée en français simple */
const MAT={
 aqida:{fr:"Croyance",ic:"star",d:"Ce que croit le musulman"},fiqh:{fr:"Fiqh",ic:"scale",d:"Règles de vie et d’adoration"},arabe:{fr:"Langue arabe",ic:"lang",d:"Lire et comprendre"},
 comportement:{fr:"Comportement",ic:"heart",d:"Bien agir avec les autres"},rappels:{fr:"Rappels",ic:"leaf",d:"Conseils pour le cœur"},preches:{fr:"Prêches",ic:"mic",d:"Discours du vendredi"},
 hadith:{fr:"Hadith",ic:"book",d:"Paroles et actes du Prophète"},coran:{fr:"Coran",ic:"wave",d:"Récitations"}
};
/* c : V savant filmé · F images · P photo fixe · T texte fixe. st : sous-titres (2 = arabe + français, 1 = arabe seul, 0 = aucun), valeurs de démonstration. */
const VID=[
 {id:"v5",s:"qasim",m:"aqida",d:168,c:"V",st:2,fr:"La vision d’Allah par les croyants",ar:"رؤية المؤمنين لله"},
 {id:"v7",s:"mutlaq",m:"rappels",d:621,c:"V",st:2,fr:"Le mérite de l’aumône",ar:"فضل الصدقة"},
 {id:"v6",s:"mutlaq",m:"fiqh",d:552,c:"V",st:2,fr:"La prière pour demander la pluie : définition, statut et lieu",ar:"صلاة الاستسقاء تعريفها وحكمها ومكانها"},
 {id:"v8",s:"mutlaq",m:"comportement",d:173,c:"V",st:1,fr:"Le danger de répandre des rumeurs sur les réseaux sociaux",ar:"خطورة نشر الإشاعات في وسائل التواصل الاجتماعي"},
 {id:"v9",s:"azfawzan",m:"comportement",d:187,c:"V",st:2,fr:"Passer ses vacances devant la télévision",ar:"قضاء أوقات الإجازة أمام التلفاز"},
 {id:"v10",s:"azfawzan",m:"comportement",d:246,c:"V",st:1,fr:"Message aux parents et aux enfants pour la période des examens",ar:"رسالة للآباء والأبناء في التعامل في الاختبارات"},
 {id:"v11",s:"azfawzan",m:"fiqh",d:47,c:"V",st:0,sh:1,fr:"Jeûne : le statut des piqûres antidouleur et de l’antibiotique en intraveineuse",ar:"حكم استخدام الإبر المسكنة والمضاد الحيوي في الوريد للصائم"},
 {id:"v13",s:"ghunayman",m:"rappels",d:444,c:"V",st:1,fr:"Ce qui nous incombe",ar:"ما يجب علينا"},
 {id:"v4",s:"afawzan",m:"arabe",d:5466,c:"V",st:0,b:"qawaid",n:5,fr:"Leçon 5 · Explication de « Moukhtasar Qawâ’id al-I’râb »",ar:"الدرس الخامس من شرح مختصر قواعد الإعراب"},
 {id:"v12",s:"qasim",m:"preches",d:1972,c:"V",st:0,fr:"Prêche du vendredi · Mosquée du Prophète, Médine · 23 Mouharram 1439",ar:"خطبة الجمعة · المسجد النبوي · ٢٣ محرم ١٤٣٩"},
 {id:"v14",s:"thubayti",m:"preches",d:855,c:"V",st:0,fr:"Prêche du vendredi · 19 Joumâdâ al-Oûlâ 1448",ar:"خطبة الجمعة ١٩ جمادى الأولى ١٤٤٨"},
 {id:"v1",vt:1,s:"badr",m:"aqida",d:60,c:"V",st:2,sh:1,tr:1,fr:"La sécurité et la foi",ar:"الأمن والإيمان"},
 {id:"v2",vt:1,s:"badr",m:"rappels",d:60,c:"V",st:2,sh:1,tr:1,fr:"Fais de ce Ramadan comme s’il était le dernier de ta vie",ar:"اجعل هذا الرمضان كأنه آخر رمضان في حياتك"},
 {id:"v30",s:"qasim",m:"fiqh",d:531,c:"F",st:0,fr:"Révision · Héritage : un héritier meurt avant le partage (mounâsakha), deuxième cas",ar:"مراجعة: باب المناسخة؛ الحالة الثانية"},
 {id:"v26",s:"mutlaq",m:"comportement",d:525,c:"P",st:0,fr:"Aimer le bien pour autrui",ar:"محبة الخير للغير"},
 {id:"v27",s:"mutlaq",m:"rappels",d:399,c:"P",st:0,fr:"Pleurer par crainte d’Allah",ar:"البكاء من خشية الله"},
 {id:"v28",s:"afawzan",m:"arabe",d:4411,c:"P",st:0,b:"yatima",n:3,fr:"Leçon 3 · Explication du poème « al-Yatîma » (grammaire)",ar:"الدرس الثالث من شرح منظومة اليتيمة في النحو"},
 {id:"v29",s:"afawzan",m:"arabe",d:5254,c:"P",st:0,b:"yatima",n:4,fr:"Leçon 4 · Explication du poème « al-Yatîma » (grammaire)",ar:"الدرس الرابع من شرح منظومة اليتيمة في النحو"},
 {id:"v18",s:"uthaymin",m:"aqida",d:186,c:"T",st:0,fr:"La différence entre l’islam et la foi",ar:"الفرق بين الإسلام والإيمان"},
 {id:"v19",s:"uthaymin",m:"aqida",d:166,c:"T",st:0,fr:"La foi est-elle le tawhîd (l’unicité d’Allah) ?",ar:"هل الإيمان هو التوحيد ؟"},
 {id:"v20",s:"sfawzan",m:"rappels",d:15,c:"T",st:0,sh:1,fr:"Le remède contre les pensées qui reviennent sans cesse (waswâs)",ar:"علاج الوسواس"},
 {id:"v21",s:"sfawzan",m:"aqida",d:16,c:"T",st:0,sh:1,fr:"L’interdiction de croire aux mauvais présages",ar:"النهي عن التشاؤم"},
 {id:"v22",s:"sfawzan",m:"comportement",d:22,c:"T",st:0,sh:1,fr:"Le statut de l’invocation contre ses enfants",ar:"حكم الدعاء على الأولاد"},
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
 {id:"v15",s:"dawsari",m:"coran",d:157,c:"V",st:0,k:"r",fr:"Sourate al-Hadîd · Prière du vendredi, 7 Safar 1447",ar:"تلاوة من سورة الحديد · صلاة الجمعة ٧ صفر ١٤٤٧"},
 {id:"v16",s:"balila",m:"coran",d:320,c:"V",st:0,k:"r",fr:"Prière du Fajr · Mosquée sacrée de La Mecque, 13 Joumâdâ al-Oûlâ 1448",ar:"صلاة الفجر من الحرم المكي ١٣ جمادى الأولى ١٤٤٨"},
 {id:"v17",s:"qasim",m:"coran",d:177,c:"V",st:0,k:"r",fr:"Sourates ad-Douhâ et ach-Charh · Prière du vendredi, 1er Chawwâl 1447",ar:"سورتي الضحى والشرح · صلاة الجمعة ١ شوال ١٤٤٧"}
];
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
/* Sous-titres de démonstration : phrases de classe, neutres. [forme affichée, sens de cette forme, forme de base, sens de la forme de base] */
const SUB=[
 {fr:"Aujourd’hui, nous lisons un nouveau chapitre.",w:[["اليوم","aujourd’hui","يوم","jour"],["نقرأ","nous lisons","قرأ","lire (il a lu)"],["بابًا","un chapitre","باب","porte, chapitre"],["جديدًا","nouveau","جديد","nouveau"]]},
 {fr:"C’est une question importante.",w:[["هذا","ceci, c’est","هذا","ceci, c’est"],["سؤال","une question","سؤال","question"],["مهم","important","مهم","important"]]},
 {fr:"La réponse est dans le livre.",w:[["الجواب","la réponse","جواب","réponse"],["في","dans","في","dans"],["الكتاب","le livre","كتاب","livre"]]},
 {fr:"Nous écrivons la leçon dans le cahier.",w:[["نكتب","nous écrivons","كتب","écrire (il a écrit)"],["الدرس","la leçon","درس","leçon"],["في","dans","في","dans"],["الدفتر","le cahier","دفتر","cahier"]]},
 {fr:"Le maître explique et l’élève écoute.",w:[["المعلم","le maître, l’enseignant","معلم","maître, enseignant"],["يشرح","il explique","شرح","expliquer (il a expliqué)"],["والطالب","et l’élève","طالب","élève, étudiant"],["يسمع","il entend, il écoute","سمع","entendre (il a entendu)"]]}
];
const VOISIN={aqida:["rappels","hadith"],fiqh:["hadith","aqida"],arabe:["hadith","aqida"],comportement:["rappels","aqida"],rappels:["comportement","aqida"],preches:["rappels","comportement"],hadith:["fiqh","aqida"],coran:["rappels","preches"]};

/* vraies adresses YouTube, pour « Copier le lien » */
const YT={"v1":"n2wU6kvE808","v2":"SyonkKaU4SU","v4":"XFjXJomagI0","v5":"qnqdMoTF5YM","v6":"eVIjTqfXr2k","v7":"F3LFWyEw84A","v8":"aILKYwwtvFo","v9":"Sjui-BE-V7U","v10":"v745M9AoRJQ","v11":"rTIxmqEVdXg","v12":"gLAdKaAYfPU","v13":"aYx2eEXV6PQ","v14":"wwjs23iSvHY","v15":"6PPHvxOrQSY","v16":"3Fg9hHdkeKc","v17":"jFvj3sWLnJw","v18":"_GinXc0bxtc","v19":"DtrwFJAD_Fk","v20":"QU_YkpsfPjQ","v21":"1QEd9llZ2Hs","v22":"qykYxN9aDzU","v23":"qh7MJJoZpJ8","v24":"eFCnJZp4uVQ","v26":"yd9VmpHAG4o","v27":"lePRtS-D-Tc","v28":"skKa3pd0UDw","v29":"g_BpeWVF8b4","v30":"1CwDjeL5sVo","t1":"_HekLZ9wcT0","t2":"Yy2kzSRdcwk","t35":"pI0IBYzRUyU","t47":"-hJaNe-uMYs","r17":"p5VAreTAldU","r43":"NCsRgeEjmqA","u32":"nXWrLWJFp2A","u36":"XV4zUF5M_9E","a70":"V5nWUxuZ3cI"};
for(const g of SEG)IMG[g.id]=IMG[g.y];
CMP.find(c=>c.id==='arabe3').im=2; /* image différente des deux autres */
