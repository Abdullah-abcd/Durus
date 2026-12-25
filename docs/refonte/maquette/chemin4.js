/* ===== Maquette 4, partie A : thèmes, réglages, 4 onglets, Chemin Science, Aujourd'hui tiré du Chemin, progrès.
   Inséré par build.py avant le démarrage. État : S.a4. Contenu religieux : PROGRAMME-FAITS.md, mot pour mot. ===== */

/* ---------- contrat window.D4 ----------
 D4.etapes            [{n, but:{fr,en,ar}, court:{fr,en,ar}, avant:[n], texte:{fr,en,ar}, liens:[[nom,url]], videos:[id]}]
 D4.etape(n) · D4.etapeEnCours() → n ou null · D4.etapeUtile() → étape ouverte qui a encore une leçon
 D4.etat(n) → 'faite' | 'connue' | 'cours' | 'ouverte' | 'non' · D4.lecons(n) · D4.lecon(id) · D4.leconsChemin (toutes) · D4.vue(v)
 D4.regles            les 10 règles de PF §3
 D4.nouveautes.push({id, titre, groupe:'vrai'|'travail'|'maquette', note, ouvrir})   ouvrir : '#adresse' ou fonction
 D4.essais.push({g:'Groupe', id, i:'icône', titre, jouer})   lignes du panneau d'essai ; les groupes sont dans savoir3.js (GESS)
 D4.pageLue()         B l'appelle à chaque page du livre lue (pas « 3 pages du livre »)
 Attendus s'ils existent : D4.cheminArabe(el), D4.cartesEtape(n) → {su,tot}, D4.cartesHtml(n), D4.sciJour(), D4.sciSues(), D4.ouvrirLivre(),
 D4.sansRegarder(file), D4.ouvrirCoran(sourate), D4.ouvrirEmporter(etape), D4.audioSeul(oui) */
window.D4=window.D4||{};
D4.nouveautes=D4.nouveautes||[];D4.essais=D4.essais||[];
function A4(){return S.a4||(S.a4={cote:'science',veut:'deux',ou:null,liste:0,connu:{},fait:{},sr:{},rat:null,fete:null,pg:null,sem:null,ecoute:null,rl:{}})}
const T4=o=>o==null||typeof o==='string'?o:o[J().lg]||o.fr;

/* ---------- les 12 étapes : PF §2, dans l'ordre. Vidéos : PF §6 ; titres et durées relus sur YouTube le 24/12/2026. ---------- */
const DM='https://shamela.ws/book/293',DMF='https://islamhouse.com/fr/books/1429/',QS=n=>'https://shamela.ws/book/'+n;
const lec4=(f,e,a)=>({fr:'Ibn Bâz, Leçons importantes, '+f,en:'Ibn Baz, Important Lessons, '+e,ar:'ابن باز، الدروس المهمة، '+a});
const qas4=(f,e,a)=>({fr:'al-Qâsim, '+f,en:'al-Qasim, '+e,ar:'القاسم، '+a});
D4.etapes=[
 {n:1,m:'tafsir',avant:[],but:{fr:'Réciter et comprendre al-Fâtiha et les sourates 99 à 114',en:'Recite and understand al-Fatiha and surahs 99 to 114',ar:'قراءة وفهم الفاتحة والسور من 99 إلى 114'},court:{fr:'al-Fâtiha et les petites sourates',en:'al-Fatiha and the short surahs',ar:'الفاتحة وقصار السور'},texte:lec4('leçon 1','lesson 1','الدرس 1'),liens:[DM,DMF]},
 {n:2,m:'aqida',avant:[],but:{fr:'Les 5 piliers de l’islam, sens des deux attestations',en:'The 5 pillars of Islam, meaning of the two testimonies',ar:'أركان الإسلام الخمسة ومعنى الشهادتين'},court:{fr:'Les 5 piliers de l’islam',en:'The 5 pillars of Islam',ar:'أركان الإسلام الخمسة'},texte:lec4('leçon 2','lesson 2','الدرس 2'),liens:[DM,DMF]},
 {n:3,m:'aqida',avant:[2],but:{fr:'Les 6 piliers de la foi ; l’excellence (ihsân)',en:'The 6 pillars of faith; excellence (ihsan)',ar:'أركان الإيمان الستة، والإحسان'},court:{fr:'Les 6 piliers de la foi',en:'The 6 pillars of faith',ar:'أركان الإيمان الستة'},texte:lec4('leçons 3 et 5','lessons 3 and 5','الدرسان 3 و5'),liens:[DM,DMF]},
 {n:4,m:'aqida',avant:[2,3],but:{fr:'Les catégories du tawhîd et du polythéisme',en:'The categories of tawhid and of polytheism',ar:'أقسام التوحيد وأقسام الشرك'},court:{fr:'Les catégories du tawhîd',en:'The categories of tawhid',ar:'أقسام التوحيد'},texte:lec4('leçon 4','lesson 4','الدرس 4'),liens:[DM,DMF]},
 {n:5,m:'priere',avant:[1,2],but:{fr:'La prière : 9 conditions, 14 piliers, 8 obligations',en:'Prayer: 9 conditions, 14 pillars, 8 obligations',ar:'الصلاة: 9 شروط و14 ركنًا و8 واجبات'},court:{fr:'La prière, 1re partie',en:'Prayer, part 1',ar:'الصلاة، القسم الأول'},texte:lec4('leçons 6 à 8','lessons 6 to 8','الدروس 6 إلى 8'),liens:[DM,DMF]},
 {n:6,m:'priere',avant:[5],but:{fr:'La prière : tachahhoud, actes recommandés, annulatifs',en:'Prayer: tashahhud, recommended acts, what breaks it',ar:'الصلاة: التشهد والسنن والمبطلات'},court:{fr:'La prière, 2e partie',en:'Prayer, part 2',ar:'الصلاة، القسم الثاني'},texte:lec4('leçons 9 à 11','lessons 9 to 11','الدروس 9 إلى 11'),liens:[DM,DMF]},
 {n:7,m:'fiqh',avant:[5],but:{fr:'Les ablutions : conditions, obligations, annulatifs',en:'Ablution: conditions, obligations, what breaks it',ar:'الوضوء: شروطه وفروضه ونواقضه'},court:{fr:'Les ablutions',en:'Ablution',ar:'الوضوء'},texte:lec4('leçons 12 à 14','lessons 12 to 14','الدروس 12 إلى 14'),liens:[DM,DMF]},
 {n:8,m:'comportement',avant:[],but:{fr:'Bon comportement, politesse, invocations',en:'Good conduct, manners, invocations',ar:'حسن الخلق والآداب والأذكار'},court:{fr:'Le bon comportement',en:'Good conduct',ar:'حسن الخلق'},texte:{fr:'Ibn Bâz, leçons 15-16 ; al-Qâsim, niveau préliminaire',en:'Ibn Baz, lessons 15-16; al-Qasim, preliminary level',ar:'ابن باز، الدرسان 15 و16؛ القاسم، المستوى التمهيدي'},liens:[DM,DMF,QS(568)]},
 {n:9,m:'aqida',avant:[4,5],but:{fr:'Éviter le polythéisme et les péchés ; toilette et prière du mort',en:'Avoiding polytheism and sins; washing and praying over the dead',ar:'الحذر من الشرك والمعاصي؛ تجهيز الميت والصلاة عليه'},court:{fr:'Éviter le polythéisme et les péchés',en:'Avoiding polytheism and sins',ar:'الحذر من الشرك والمعاصي'},texte:lec4('leçons 17 et 18','lessons 17 and 18','الدرسان 17 و18'),liens:[DM,DMF]},
 {n:10,m:'aqida',avant:[2,3,4],but:{fr:'La croyance avec ses preuves (Trois fondements, Quatre règles, Annulatifs de l’islam)',en:'Creed with its evidence (Three Principles, Four Rules, Nullifiers of Islam)',ar:'العقيدة بأدلتها (الأصول الثلاثة، القواعد الأربع، نواقض الإسلام)'},court:{fr:'La croyance avec ses preuves',en:'Creed with its evidence',ar:'العقيدة بأدلتها'},texte:qas4('niveau 1','level 1','المستوى الأول'),liens:[QS(570)]},
 {n:11,m:'hadith',avant:[2,3],but:{fr:'Les hadiths qui portent la religion : 40 Nawawi (42 hadiths)',en:'The hadiths the religion rests on: 40 Nawawi (42 hadiths)',ar:'الأحاديث التي عليها مدار الدين: الأربعون النووية (42 حديثًا)'},court:{fr:'Les 40 hadiths de Nawawi',en:'The 40 hadiths of Nawawi',ar:'الأربعون النووية'},texte:qas4('niveau 1','level 1','المستوى الأول'),liens:[QS(570)]},
 {n:12,m:'aqida',avant:[10,5,6,7],but:{fr:'Porte vers la suite : tajwîd, Livre du Tawhîd',en:'Door to what follows: tajwid, the Book of Tawhid',ar:'باب إلى ما بعدها: التجويد وكتاب التوحيد'},court:{fr:'Tajwîd et Livre du Tawhîd',en:'Tajwid and the Book of Tawhid',ar:'التجويد وكتاب التوحيد'},texte:qas4('niveau 2','level 2','المستوى الثاني'),liens:[QS(571)]}];
/* 114 sourates : ayas ; nom ; translittération. Tanzil.info, métadonnées 1.0, Creative Commons BY 3.0. Ne pas retaper. */
D4.sourates=`7;الفاتحة;Al-Faatiha|286;البقرة;Al-Baqara|200;آل عمران;Aal-i-Imraan|176;النساء;An-Nisaa|120;المائدة;Al-Maaida|165;الأنعام;Al-An'aam|206;الأعراف;Al-A'raaf|75;الأنفال;Al-Anfaal|129;التوبة;At-Tawba|109;يونس;Yunus|123;هود;Hud|111;يوسف;Yusuf|43;الرعد;Ar-Ra'd|52;ابراهيم;Ibrahim|99;الحجر;Al-Hijr|128;النحل;An-Nahl|111;الإسراء;Al-Israa|110;الكهف;Al-Kahf|98;مريم;Maryam|135;طه;Taa-Haa|112;الأنبياء;Al-Anbiyaa|78;الحج;Al-Hajj|118;المؤمنون;Al-Muminoon|64;النور;An-Noor|77;الفرقان;Al-Furqaan|227;الشعراء;Ash-Shu'araa|93;النمل;An-Naml|88;القصص;Al-Qasas|69;العنكبوت;Al-Ankaboot|60;الروم;Ar-Room|34;لقمان;Luqman|30;السجدة;As-Sajda|73;الأحزاب;Al-Ahzaab|54;سبإ;Saba|45;فاطر;Faatir|83;يس;Yaseen|182;الصافات;As-Saaffaat|88;ص;Saad|75;الزمر;Az-Zumar|85;غافر;Al-Ghaafir|54;فصلت;Fussilat|53;الشورى;Ash-Shura|89;الزخرف;Az-Zukhruf|59;الدخان;Ad-Dukhaan|37;الجاثية;Al-Jaathiya|35;الأحقاف;Al-Ahqaf|38;محمد;Muhammad|29;الفتح;Al-Fath|18;الحجرات;Al-Hujuraat|45;ق;Qaaf|60;الذاريات;Adh-Dhaariyat|49;الطور;At-Tur|62;النجم;An-Najm|55;القمر;Al-Qamar|78;الرحمن;Ar-Rahmaan|96;الواقعة;Al-Waaqia|29;الحديد;Al-Hadid|22;المجادلة;Al-Mujaadila|24;الحشر;Al-Hashr|13;الممتحنة;Al-Mumtahana|14;الصف;As-Saff|11;الجمعة;Al-Jumu'a|11;المنافقون;Al-Munaafiqoon|18;التغابن;At-Taghaabun|12;الطلاق;At-Talaaq|12;التحريم;At-Tahrim|30;الملك;Al-Mulk|52;القلم;Al-Qalam|52;الحاقة;Al-Haaqqa|44;المعارج;Al-Ma'aarij|28;نوح;Nooh|28;الجن;Al-Jinn|20;المزمل;Al-Muzzammil|56;المدثر;Al-Muddaththir|40;القيامة;Al-Qiyaama|31;الانسان;Al-Insaan|50;المرسلات;Al-Mursalaat|40;النبإ;An-Naba|46;النازعات;An-Naazi'aat|42;عبس;Abasa|29;التكوير;At-Takwir|19;الإنفطار;Al-Infitaar|36;المطففين;Al-Mutaffifin|25;الإنشقاق;Al-Inshiqaaq|22;البروج;Al-Burooj|17;الطارق;At-Taariq|19;الأعلى;Al-A'laa|26;الغاشية;Al-Ghaashiya|30;الفجر;Al-Fajr|20;البلد;Al-Balad|15;الشمس;Ash-Shams|21;الليل;Al-Lail|11;الضحى;Ad-Dhuhaa|8;الشرح;Ash-Sharh|8;التين;At-Tin|19;العلق;Al-Alaq|5;القدر;Al-Qadr|8;البينة;Al-Bayyina|8;الزلزلة;Az-Zalzala|11;العاديات;Al-Aadiyaat|11;القارعة;Al-Qaari'a|8;التكاثر;At-Takaathur|3;العصر;Al-Asr|9;الهمزة;Al-Humaza|5;الفيل;Al-Fil|4;قريش;Quraish|7;الماعون;Al-Maa'un|3;الكوثر;Al-Kawthar|6;الكافرون;Al-Kaafiroon|3;النصر;An-Nasr|5;المسد;Al-Masad|4;الإخلاص;Al-Ikhlaas|5;الفلق;Al-Falaq|6;الناس;An-Naas`.split('|').map((x,i)=>{const[a,ar,t]=x.split(';');return{n:i+1,a:+a,ar,t}});
/* étape 1 : n°, vidéo d'al-Badr, secondes (relues sur YouTube). Les noms viennent de la table. */
const SOUR=[[1,"w9pJ0ebGRJw",791],[99,"3Hh-Fzgjt2c",428],[100,"Ki85M0sxfhc",536],[101,"3Xk7cfmXKUI",447],[102,"COmyIX05xJo",431],[103,"XdeZ8JpGpxw",169],[104,"IiV8_ih0A4I",268],[105,"xiABnAN2_UU",270],[106,"W5Uivs_F0qI",183],[107,"xmTp26unhek",280],[108,"nLug80abMOo",97],[109,"RlQgkxykPGk",200],[110,"ds6W9LXvcJc",125],[111,"WlasubNhK-8",174],[112,"2Z6WWz8xKRQ",190],[113,"Xe_oTqkwsO4",153],[114,"03JibPIJDlk",147]].map(([n,y,d])=>[n,D4.sourates[n-1].ar,D4.sourates[n-1].t,y,d]);
/* id, adresse, savant, secondes, langue des sous-titres, titre fr, en, ar. av : chaîne « à valider » dans la liste des chaînes. */
const F3T=['Les 4 questions obligatoires|The 4 questions one must know|المسائل الأربع','Al-’Asr et les trois questions|Al-’Asr and the three questions|سورة العصر والمسائل الثلاث','Religion d’Ibrâhîm et Tawhîd|The religion of Ibrahim and Tawhid|ملة إبراهيم والتوحيد','Votre Seigneur, c’est Allah|Your Lord is Allah|ربكم الله','Les types d’adoration|The types of worship|أنواع العبادة','Preuves des types d’adoration|Evidence for the types of worship|أدلة أنواع العبادة','Piliers de l’islam et de la foi|Pillars of Islam and of faith|أركان الإسلام والإيمان','La foi et l’excellence (ihsân)|Faith and excellence (ihsan)|الإيمان والإحسان','Le hadith de Jibrîl|The hadith of Jibril|حديث جبريل','Le Prophète ﷺ et l’émigration|The Prophet ﷺ and the emigration|النبي ﷺ والهجرة'];
const F3Y=[['9QD0zyVMboU',526],['RyZxoWN1qKw',1113],['_MzJs6prV94',726],['Oy3UZg9D3EY',605],['WBM14S0FuHw',582],['NEXOzYBuoHw',539],['_cDN5dGmi_w',757],['zzHyXUTrZSg',676],['AR5Qlw0kU9o',588],['Sd4aW5egW-U',824]];
const Q4T=['Les trois signes du bonheur|The three signs of happiness|علامات السعادة الثلاث','Pas d’adoration sans Tawhîd|No worship without Tawhid|لا عبادة بلا توحيد','Les deux premières règles|The first two rules|القاعدتان الأولى والثانية','L’intercession et la 3e règle|Intercession and the 3rd rule|الشفاعة والقاعدة الثالثة','La 3e règle et Dhât Anwât|The 3rd rule and Dhat Anwat|القاعدة الثالثة وذات أنواط','La 4e règle et des questions|The 4th rule and questions|القاعدة الرابعة وأسئلة'];
const Q4Y=[['fQivbbak0ZU',670],['IpQmwm4dGP0',720],['Wniben_aJUU',756],['HXNS9fmwFuw',939],['tWnxHdXbaKo',750],['Lv44zpYRpUs',640]];
const FMT=['Fath al-Majîd, 1 : insulter le temps|Fath al-Majid, 1: insulting time|فتح المجيد، 1: سب الدهر','Fath al-Majîd, 2 : insulter le temps, suite|Fath al-Majid, 2: insulting time, continued|فتح المجيد، 2: سب الدهر، تتمة','Fath al-Majîd, 3 : « juge des juges »|Fath al-Majid, 3: “judge of judges”|فتح المجيد، 3: «قاضي القضاة»'];
/* noms sans fiche dans la maquette : lisibles partout, absents de la liste des savants */
for(const [k,fr,ar] of[['rajihi4','ar-Râjihî','الراجحي'],['anazi4','’Azîz al-’Anazî','العنزي'],['nn4','Orateur non nommé','الأربعون النووية']])Object.defineProperty(SAV,k,{value:{fr,ar},enumerable:false});
const LC4=[];
{const mk4=(e,id,y,s,d,lg,t,o)=>{const p=Array.isArray(t)?t:t.split('|');LC4.push({id,s,m:D4.etapes[e-1]?D4.etapes[e-1].m:'fiqh',d,c:'F',st:2,fr:p[0],en:p[1],ar:p[2],lg,y,e:[e],ni:1,...o})};
 for(const [k,ar,nm,y,d] of SOUR)mk4(1,'s'+k,y,'badr',d,'fr',[`Comprendre la sourate ${k} · ${nm}`,`Understand surah ${k} · ${nm}`,'تفسير سورة '+ar],{cal:ar,sr:k});
 mk4(1,'s114e','rzdYgo45_Cs','uthaymin',232,'en','Tafsîr de la sourate an-Nâs|Tafsir of surah An-Nas|تفسير سورة الناس');mk4(1,'s113e','wyjiAFI7nG4','uthaymin',512,'en','Tafsîr de la sourate al-Falaq|Tafsir of surah Al-Falaq|تفسير سورة الفلق');
 mk4(2,'e2a','0Vs6wp6gDT4','sfawzan',1407,'fr','Les deux attestations, leur sens et leurs implications|The two testimonies, their meaning and what they entail|الشهادتان: معناهما ومقتضاهما');mk4(2,'e2b','HfUnTAzCvEo','sfawzan',1045,'fr','Les piliers de l’islam|The pillars of Islam|أركان الإسلام');mk4(2,'e2c','BJNkmr073VY','sfawzan',137,'fr','Le sens de « Lâ ilâha illa Allah »|The meaning of “La ilaha illa Allah”|معنى لا إله إلا الله');mk4(2,'e2d','cDSfVWEB49Q','uthaymin',614,'en','« L’islam est bâti sur cinq »|“Islam is built upon five”|بني الإسلام على خمس');
 F3T.forEach((t,i)=>{const p=t.split('|');mk4(10,'f3n'+(i+1),F3Y[i][0],'sfawzan',F3Y[i][1],'fr',[p[0],p[1],p[2]],{serie:'f3',sn:i+1,st10:10,ser:{fr:'Trois fondements',en:'Three Principles',ar:'الأصول الثلاثة'}})});
 Q4T.forEach((t,i)=>mk4(10,'q4n'+(i+1),Q4Y[i][0],'sfawzan',Q4Y[i][1],'fr',t,{serie:'q4',sn:i+1,st10:6,ser:{fr:'Quatre règles',en:'Four Rules',ar:'القواعد الأربع'}}));
 mk4(10,'e10n','3TK0336gW5k','rajihi4',3931,'fr','Ce qui annule l’islam|What nullifies Islam|نواقض الإسلام');
 mk4(4,'e4a','eOJ-6JN67gA','badr',5968,'fr','Les jalons du Tawhîd : ses dix mérites|Landmarks of Tawhid: its ten merits|معالم التوحيد: فضائل التوحيد العشر',{sn:1,st10:6,ser:{fr:'Jalons du Tawhîd',en:'Landmarks of Tawhid',ar:'معالم التوحيد'}});
 mk4(7,'e7a','yeUg5aWEm4M','uthaymin',193,'fr','Les grandes ablutions|The full bath (ghusl)|الغسل');mk4(7,'e7b','TKEx0l06yLo','anazi4',2636,'fr','Comment faire les ablutions|How to make ablution|صفة الوضوء',{av:1});
 mk4(8,'e8a','Kt2hvGuaFt0','badr',118,'fr','Comment adopter un bon comportement|How to take on good conduct|كيف يكتسب حسن الخلق');mk4(8,'e8b','S8-jbY9apSY','badr',3090,'fr','Le comportement du Prophète ﷺ|The conduct of the Prophet ﷺ|خلق النبي ﷺ');mk4(8,'e8c','zqR4rEoBR6Q','ruhayli',80,'fr','Le temps des invocations du matin et du soir|The time for the morning and evening remembrances|وقت أذكار الصباح والمساء');
 mk4(9,'e9a','bztsAY62PKE','ibnbaz',2189,'fr','Leçons importantes, le livre en entier|Important Lessons, the whole book|الدروس المهمة، الكتاب كاملًا');
 mk4(11,'n1','-9AHuVyd6lk','nn4',84,'fr','Hadith n° 1 des 40 Nawawi|Hadith no. 1 of the 40 Nawawi|الحديث 1 من الأربعين النووية');mk4(11,'n2','1Hj0oETwwh4','nn4',273,'fr','Hadith n° 2 des 40 Nawawi|Hadith no. 2 of the 40 Nawawi|الحديث 2 من الأربعين النووية');mk4(11,'n0','XRszZMOZKQ8','usaymi',969,'en','Explication des 40 Nawawi, 1|Explanation of the 40 Nawawi, 1|شرح الأربعين النووية، 1');mk4(11,'n1e','E1cGLkKosuk','uthaymin',3324,'en','« Les actes ne valent que par les intentions »|“Actions are by intention”|إنما الأعمال بالنيات');
 mk4(12,'e12a','R6BRXOY0p3E','badr',3746,'fr','Explication du Livre du Tawhîd|Explanation of the Book of Tawhid|شرح كتاب التوحيد');
 [['0tct7rFYvzg',1251],['Z3GhqcJ1Fd4',957],['wdL3xDMiPKk',1586]].forEach((x,i)=>mk4(12,'fm'+(i+1),x[0],'sfawzan',x[1],'fr',FMT[i]));
 mk4(13,'r1','jDIO20JNrWo','nn4',364,'en','Le poème des règles, d’as-Sa’dî|The poem of the principles, by as-Sa’di|منظومة القواعد الفقهية للسعدي',{cal:'القواعد'});
 for(const v of LC4){IMG[v.id]=[APLAT];YT[v.id]=v.y;if(v.sn)v.fr=`${v.ser.fr} ${v.sn}/${v.st10} : ${v.fr}`,v.en=`${v.ser.en} ${v.sn}/${v.st10}: ${v.en}`,v.ar=`${v.ser.ar} ${v.sn}/${v.st10}: ${v.ar}`;D3.en[cle(v.fr)]=v.en;D3.ar[cle(v.fr)]=v.ar}}
D3.ar[cle('Orateur non nommé')]='المتحدث غير مذكور';D3.en[cle('Orateur non nommé')]='Speaker not named';D3.en[cle('ar-Râjihî')]='ar-Rajihi';D3.ar[cle('ar-Râjihî')]='الراجحي';D3.en[cle('’Azîz al-’Anazî')]='Aziz al-Anazi';D3.ar[cle('’Azîz al-’Anazî')]='العنزي';
const IDS4={1:[...SOUR.map(s=>'s'+s[0]),'s113e','s114e'],2:['e2a','e2b','e2c','e2d'],3:['f3n7','f3n8'],4:['e4a','q4n1'],5:[],6:[],7:['e7a','e7b'],8:['e8a','e8b','e8c'],9:['e9a'],10:[...F3T.map((_,i)=>'f3n'+(i+1)),...Q4T.map((_,i)=>'q4n'+(i+1)),'e10n'],11:['n1','n2','n0','n1e'],12:['e12a','fm1','fm2','fm3']};
for(const e of D4.etapes)e.videos=IDS4[e.n];
D4.leconsChemin=LC4;D4.lecon=id=>LC4.find(v=>v.id===id);D4.etape=n=>D4.etapes[n-1];
/* règles : PF §3, dix exemples, règle mot pour mot */
const RG=n=>'https://shamela.ws/book/16820/'+n,HE=n=>'https://hadeethenc.com/fr/browse/hadith/'+n;
D4.regles=[['إنما الأعمال بالنيات','Les actes selon l’intention',HE(66511),'Nawawi 1'],['من أحدث في أمرنا هذا ما ليس منه فهو رد','Ajout à la religion : rejeté',HE(66514),'Nawawi 5'],['الأصل بقاء ما كان على ما كان، واليقين لا يزول بالشك','Le doute n’enlève pas la certitude',RG(115),'règle 11'],['المشقة تجلب التيسير','La difficulté amène la facilité',RG(42),'règle 3'],['الوجوب يتعلق بالاستطاعة، فلا واجب مع العجز، ولا حرام مع الضرورة','Obligation selon la capacité',RG(48),'règle 4'],['الأصل في العبادات الحظر … والأصل في العادات الإباحة','Adoration : il faut un texte ; usages : permis',RG(63),'règle 6'],['الوسائل لها أحكام المقاصد','Le moyen suit le but',RG(37),'règle 2'],['لا ضرر ولا ضرار','Pas de tort',RG(143),'règle 15 · Nawawi 32'],['البينة على المدعي، واليمين على من أنكر','La preuve à celui qui réclame',RG(108),'règle 10 · Nawawi 33'],['إذا تزاحمت المصالح قدم الأعلى منها','Entre deux biens, le plus grand',RG(202),'règle 33']].map((r,i)=>({n:i+1,ar:r[0],aide:r[1],url:r[2],src:r[3]}));

/* deux cartes ratées en 7 jours dans une étape connue : « Revoir l'étape ? » (§2.3) */
D4.ratee=n=>{const a=A4();if(!a.connu[n])return;const l=[...((a.rl=a.rl||{})[n]||[]).filter(j=>jourNum()-j<7),jourNum()];a.rl[n]=l;if(l.length>1){a.rat=n;a.rl[n]=[]}};
/* pour les essais : tout ce qui vient avant l'étape n est su */
D4.mettreEtape=n=>{const a=A4();a.fait={};a.connu={};for(let i=2;i<n;i++)a.connu[i]=1};
/* ---------- où en est chaque étape ---------- */
D4.vue=v=>vu(v)||(S.pos[v.id]||0)>=.9||!!(v.sr&&A4().sr[v.sr]);
/* les leçons qui comptent : celles dans la langue de l'appli s'il y en a ; les autres sont montrées à part, sans bloquer */
D4.lecons=n=>{const l=IDS4[n].map(D4.lecon),L=J().lg==='en'?'en':'fr',k=l.filter(v=>v.lg===L);return n===1?l.filter(v=>v.sr):k.length?k:l};
D4.autres=n=>{const k=D4.lecons(n);return IDS4[n].map(D4.lecon).filter(v=>!k.includes(v))};
const cartes4=n=>D4.cartesEtape(n); /* {su,tot} : memoire4.js */
const vues4=n=>D4.lecons(n).filter(D4.vue).length;
const acquis=n=>A4().fait[n]!=null||!!A4().connu[n];
/* l'étape 1 accompagne toutes les autres : elle ne bloque rien (EXPERIENCE-4 §2.2) */
const manque4=n=>D4.etape(n).avant.filter(a=>a!==1&&!acquis(a));
D4.etapeEnCours=()=>{for(let n=2;n<13;n++)if(!acquis(n)&&!manque4(n).length)return n;return acquis(1)?null:1};
const reste4=n=>D4.lecons(n).filter(v=>!D4.vue(v)&&!S.nope[v.id]);
D4.etapeUtile=()=>{const c=D4.etapeEnCours();if(c&&reste4(c).length)return c;for(let n=2;n<13;n++)if(!acquis(n)&&!manque4(n).length&&reste4(n).length)return n;return reste4(1).length?1:null};
D4.etat=n=>A4().fait[n]!=null?'faite':A4().connu[n]?'connue':n===D4.etapeEnCours()?'cours':manque4(n).length?'non':'ouverte';
const complete4=n=>{const l=D4.lecons(n),c=cartes4(n);return l.length>0&&l.every(D4.vue)&&c.su>=c.tot};
function majEtapes(){const a=A4();for(const e of D4.etapes)if(a.fait[e.n]==null&&!a.connu[e.n]&&complete4(e.n)){a.fait[e.n]=0;a.fete=e.n}}
D4.pageLue=()=>{const a=A4(),k=jourCle();a.pg=a.pg&&a.pg.k===k?{k,n:a.pg.n+1}:{k,n:1};if(a.pg.n===3&&!S.jr.some(e=>e.o===0&&e.t==='p'))addJr('p',3);save()};
const pages4=()=>{const p=A4().pg;return p&&p.k===jourCle()?p.n:0};

/* ---------- thèmes : six, §10. S.theme garde les anciens noms (auto, light, dark). ---------- */
const TH4=[['vert','Vert','#F2F7F4','#17694C'],['creme','Blanc cassé','#F6F0E2','#8A4B14'],['clair','Clair','#FFFFFF','#0E6A6E'],['rose','Rose','#FDF3F5','#A8325A'],['nuit','Bleu nuit','#0F1B2D','#F2C14E'],['sombre','Sombre','#101211','#6FCF9E']];
const sombre4=t=>t==='nuit'||t==='sombre',choisi4=()=>({auto:'vert',light:'vert',dark:'sombre'}[S.theme]||S.theme),nuit4=()=>J().nuit==null?S.theme==='auto':!!J().nuit;
const vuTh=()=>{const t=choisi4();return nuit4()&&!sombre4(t)&&matchMedia('(prefers-color-scheme:dark)').matches?'sombre':t};
{const av=applyLook;applyLook=function(){av();const t=vuTh(),r=document.documentElement;r.dataset.theme=sombre4(t)?'dark':'light';r.dataset.th=t}}
D4.theme=vuTh;
ACT.theme4=d=>{const nu=nuit4();S.theme=d.v;/* le carré choisi se voit tout de suite, même si le téléphone est en sombre */J().nuit=nu&&!(!sombre4(d.v)&&matchMedia('(prefers-color-scheme:dark)').matches)?1:0;applyLook();render()};
ACT.nuit4=()=>{const n=nuit4();if(S.theme==='auto')S.theme='vert';J().nuit=n?0:1;applyLook();render()};

/* ---------- petits morceaux ---------- */
Object.assign(ICONS,{alerte4:'<circle cx="12" cy="12" r="9"/><path d="M12 7.500v5.500M12 16.300v.1"/>',palette:'<path d="M12 3.500a8.500 8.500 0 1 0 0 17c1.500 0 2-1 1.500-2.200-.6-1.500.4-2.800 2-2.800h2a3 3 0 0 0 3-3c0-5-4-9-8.500-9z"/><path d="M7.500 12h.01M9.500 8h.01M14.500 8h.01"/>'});
const NBL=(n,a,b)=>`${n} ${n>1?b:a}`;
const nomSite=u=>/islamhouse/.test(u)?'En français · islamhouse.com':/hadeethenc/.test(u)?'hadeethenc.com':/binbaz/.test(u)?'binbaz.org.sa':/islamqa/.test(u)?'islamqa.info':/archive\.org/.test(u)?'archive.org':'shamela.ws';
const lien4=(u,t)=>S.off?`<span class="src4 gris">${ic('nuageoff')}${t||'Source'}</span>`:`<a class="src4" href="${brut(u)}" target="_blank" rel="noopener noreferrer">${t||'Source'}${ic('right')}</a>`;
const mn4=v=>{const m=min4(v);return m<60?m+'\u00a0min':dur(m*60)};
const min4=v=>Math.max(1,Math.round(v.d*(1-(S.pos[v.id]||0))/60));
const long4=v=>min4(v)>(estPetit()?5:J().T)?`${entame(v)?'encore':'leçon\u00a0entière'}\u00a0:\u00a0${mn4(v)}`:mn4(v);
const prochaine4=n=>{const l=reste4(n);return l.find(entame)||l[0]||null};
ACT.emp4=d=>D4.ouvrirEmporter(d.n?+d.n:null);
const compte4=n=>{const l=D4.lecons(n),k=vues4(n),c=cartes4(n),o=[];
 if(!l.length)o.push('Leçons en cours de choix');else o.push(k?`${k} leçon${k>1?'s':''} sur ${l.length}`:NBL(l.length,'leçon','leçons'));
 if(c.tot)o.push(k||c.su?`${c.su} carte${c.su>1?'s':''} sur ${c.tot}`:NBL(c.tot,'carte','cartes'));return o.join(' · ')};
const part4=n=>{const l=D4.lecons(n),c=cartes4(n),t=l.length+c.tot;return t?Math.round((vues4(n)+c.su)/t*100):0};
const rond4=n=>{const e=D4.etat(n);return `<i class="rd4 ${e}" style="--p:${part4(n)}"><b>${e==='faite'||e==='connue'?ic('check'):n}</b></i>`};
const trait4=()=>`<span class="br4" aria-hidden="true">${D4.etapes.map(e=>`<i class="${D4.etat(e.n)}"></i>`).join('')}</span>`;

/* ---------- le Chemin ---------- */
const SUITE4=[['Intermédiaire',[['Wâsitiyya','Wasitiyyah','العقيدة الواسطية'],['Âjourroûmiyya','Ajurrumiyyah','الآجرومية'],['Bayqoûniyya','Bayquniyyah','البيقونية'],['’Oumdat al-ahkâm','Umdat al-Ahkam','عمدة الأحكام'],['Un abrégé de fiqh','A short book of fiqh','مختصر في الفقه']]],['Avancé',[['Waraqât','Waraqat','الورقات'],['Rahbiyya','Rahbiyyah','الرحبية'],['Tahâwiyya','Tahawiyyah','العقيدة الطحاوية'],['Bouloûgh al-marâm','Bulugh al-Maram','بلوغ المرام']]]];
const marche4=e=>{const n=e.n,s=D4.etat(n),av=manque4(n)[0];return `<li class="${s}"><a href="#etape-${n}">${rond4(n)}<span class="mid"><b>${esc(T4(e.but))}</b><span class="s">${s==='non'?`D’abord : étape ${av}`:s==='connue'?'Tu connais déjà':compte4(n)}</span></span>${ic('right')}</a></li>`};
const boutonChemin=()=>{const u=D4.etapeUtile(),v=u&&prochaine4(u),c=D4.etapeEnCours();
 if(!v)return c?`<a class="btn" href="#etape-${c}">Voir l’étape ${c}</a>`:`<a class="btn" href="#mots">${ic('cards')}Réviser mes cartes</a>`;
 return `<a class="btn play" href="${lk(v)}">${ic('play')}${vues4(u)||entame(v)?'Continuer':'Commencer'} l’étape\u00a0${u}\u00a0· ${long4(v)}</a>`};
const tete4=()=>{const c=D4.etapeEnCours(),f=D4.etapes.filter(e=>acquis(e.n)).length;return `<a class="pro4" href="#progres"><span class="mid"><b class="t2">${c?`Étape ${c} sur 12`:'12 étapes faites'}</b>${trait4()}</span><span class="sem4" aria-hidden="true">${weekOffs().map(o=>`<i class="${dayDone(o)?'on':''}${o===0?' td':''}"></i>`).join('')}</span>${ic('right')}</a>`};
SCR.chemin=c=>{const a=A4();if(c==='arabe'||c==='science')a.cote=c;const ar=a.cote==='arabe';
 let h=`<div class="top"><h1>Le Chemin</h1><button class="ib" data-act="emp4" aria-label="Emporter">${ic('dl')}</button></div><div class="seg sg4">${[['science','Science'],['arabe','Arabe']].map(o=>`<button class="${a.cote===o[0]?'on':''}" data-act="cote4" data-v="${o[0]}" aria-pressed="${a.cote===o[0]}">${o[1]}</button>`).join('')}</div>`;
 if(ar)return{tab:'chemin',titre:'Le Chemin',cls:'che4',html:h+`<div id="chemin-arabe"></div>`};
 h+=tete4();
 h+=`<button class="ban4" data-act="src4">${ic('ouvert')}<span>Assemblé à partir de sources. À valider par un étudiant en science.</span>${ic('right')}</button>`;
 if(a.rat&&a.connu[a.rat])h+=`<div class="rev4"><b class="t2">Revoir l’étape ${a.rat} ?</b><button class="chip" data-act="rev4" data-v="1">Oui</button><button class="chip" data-act="rev4" data-v="0">Non</button></div>`;
 h+=`<h2 class="dg4">Fondements<span class="s">12 étapes</span></h2><ol class="mar4">${D4.etapes.map(e=>marche4(e)+(e.n===7?`<li class="regle"><a href="#regles"><i class="rd4 car"><b>${ic('scale')}</b></i><span class="mid"><b>Les règles · 10</b><span class="s">Une règle sert pour beaucoup de cas</span><span class="tag">Place à valider</span></span>${ic('right')}</a></li>`:'')).join('')}</ol>`;
 for(const [t,l] of SUITE4)h+=`<h2 class="dg4">${t}</h2><p class="s">S’ouvre après les fondements</p><ul class="plus4">${l.map(x=>`<li>${esc(T4({fr:x[0],en:x[1],ar:x[2]}))}</li>`).join('')}</ul>`;
 return{tab:'chemin',titre:'Le Chemin',cls:'che4',html:h+`<div class="ba3">${boutonChemin()}</div>`}};
ACT.cote4=d=>{A4().cote=d.v;if(route().a)go('#chemin');else render();$('#view').scrollTop=0};
ACT.rev4=d=>{const a=A4();if(+d.v){delete a.connu[a.rat];if(a.fait[a.rat]!=null)delete a.fait[a.rat];const n=a.rat;a.rat=null;save();location.hash='#etape-'+n}else{a.rat=null;render()}};

/* ---------- d'où vient ce chemin ---------- */
const CIT4=[['Ibn ’Outhaymîn','وليبدأ الطالب بالأهم فالأهم، وبمختصرات العلوم قبل مطولاتها حتى يكون مترقيا من درجة إلى درجة أخرى فلا يصعد إلى درجة حتى يتمكن من التي قبلها','https://shamela.ws/book/11332/41','p. 53'],['Ibn ’Outhaymîn','لأن المختصرات سلم إلى المطولات، لكن لا بد من معرفة الأصول والقواعد','https://shamela.ws/book/11332/110','p. 125'],['al-Fawzân','فهذه المختصرات طريق المطولات. لا يمكن أن تفهم المطولات إلا بعد فهم المختصرات والتدرج منها شيئا فشيئا','https://shamela.ws/book/8600/2','p. 8'],['as-Souhaymî','« il commence par les livres concis en fonction de ces capacités » ; « ne pas laisser un livre avant de l’avoir maîtrisé »','https://archive.org/download/CheikhSouhaymiParQuoiCommenceLtudiantEnScience/Par%20quoi%20commence%20l%E2%80%99%C3%A9tudiant%20en%20science%20_%20_%20Dar%20Al%20Hadith%20Shihr.pdf','']];
const LST4=[['Ibn Bâz','18 leçons pour tout musulman',DM],['al-Qâsim','Des niveaux, du plus simple au plus long',QS(570)+'/2'],['Ibn ’Outhaymîn','Une liste par matière','https://islamqa.info/ar/answers/14082'],['as-Souhaymî','Par quoi commencer',CIT4[3][2]]];
ACT.src4=()=>sheet(`<h2>D’où vient ce chemin</h2><h3 class="ks4"><i>1</i>Les bases avant l’avancé</h3>${CIT4.map(c=>`<div class="cit4">${/[\u0600-\u06ff]/.test(c[1])?`<p class="ar" lang="ar">« ${c[1]} »</p>`:`<p lang="fr">${esc(c[1])}</p>`}<div class="q4"><b>${esc(c[0])}</b>${lien4(c[2],c[3]?'Source, '+c[3]:'Source')}</div></div>`).join('')}
 <h3 class="ks4"><i>2</i>Les listes</h3><div class="list">${LST4.map(l=>`<div class="set"><span class="mid"><b class="t2">${esc(l[0])}</b><br><span class="s">${l[1]}</span></span>${lien4(l[2])}</div>`).join('')}</div>
 <h3 class="ks4"><i>3</i>Ce que Durus a fait</h3><p class="par4">Nous avons rangé ces listes en 12 étapes. Aucun savant n’a donné ces 12 étapes telles quelles.</p>
 <h3 class="ks4"><i>4</i>Pas encore validé par un étudiant en science.</h3><button class="btn t" data-act="err4">${ic('drapeau')}Signaler une erreur</button><div class="colle"><button class="btn" data-act="closeSheet">Fermer</button></div>`);
ACT.err4=()=>{closeSheet();toast('Dans l’application, tu écris ici ce qui ne va pas.')};

/* ---------- une étape ---------- */
const lecLi4=(v,autre)=>{const ok=D4.vue(v);return `<div class="row l4${ok?' ok':''}"><a class="row" href="${lk(v)}">${th(v)}<span class="mid"><b class="t2">${esc(T4(v))}</b><span class="s">${esc(SAV[v.s].fr)}</span><span class="s">${[autre?v.lg==='en'?'En anglais':'En français':'',v.av?'Chaîne à valider':''].filter(Boolean).join(' · ')}</span></span></a><i class="ck4${ok?' on':''}" aria-label="${ok?'Vue':'Pas encore vue'}">${ok?ic('check'):''}</i></div>`};
const sourLi4=v=>{const [n,ar,nm]=SOUR.find(s=>s[0]===v.sr),ok=D4.vue(v);return `<li class="so4${ok?' ok':''}"><div class="h4"><span class="n4">${n}</span><b class="t2">${J().lg==='ar'?'':esc(nm)}</b><span class="ar">${ar}</span><button class="ck4${ok?' on':''}" data-act="sr4" data-n="${n}" aria-pressed="${ok}" aria-label="Je la connais">${ok?ic('check'):''}</button></div><div class="bt4"><button data-act="cor4" data-n="${n}">${ic('son')}Écouter</button><a href="${lk(v)}">${ic('play')}Comprendre · ${dur(v.d)}</a></div></li>`};
/* 40 Nawawi : ordre et citations de PF §3 ; numéros HadeethEnc de PF §4 lus sur la page */
const NAWH={1:66511,3:66512,4:66513,5:66514,6:66515,7:66516,9:66517,10:66518,11:66519,13:66520,17:66521,18:4302,19:66522,20:66523,21:66524,22:66525,23:66526,26:66527,27:66540,28:66529,29:66530,30:66510,32:66531,33:66532,37:66533,38:66534,39:4216,41:66535};
const NAWT={1:['إنما الأعمال بالنيات','« Les actes ne valent que par les intentions, et chacun n’aura que ce qu’il a eu l’intention de faire. »','Authentique'],5:['من أحدث في أمرنا هذا ما ليس منه فهو رد','« Quiconque introduit dans notre affaire (cette religion) ce qui n’en fait pas partie, cela est rejeté. »','Authentique'],4:['إن خلق أحدكم يجمع في بطن أمه'],6:['الحلال بين والحرام بين'],10:['إن الله طيب'],32:['لا ضرر ولا ضرار']};
const NAWG=[['Selon Ahmad, rapporté par Ibn Rajab',[1,5,6]],['Selon Ishâq ibn Râhawayh, rapporté par Ibn Rajab',[4]],['Selon Abou Dâwoûd, rapporté par Ibn Rajab',[12,13,10]]];
const nawLi4=n=>{const t=NAWT[n],plein=t&&t[1];return `<li class="na4"><span class="n4">${n}</span><div class="mid">${t?`<p class="ar" lang="ar">${t[0]}${plein?'':' …'}</p>`:''}${plein&&J().lg==='fr'?`<p>${esc(t[1])}</p>`:''}<div class="q4">${plein?`<span class="tag">${t[2]}</span>`:'<span class="s">Texte à venir</span><span class="tag ex">Exemple</span>'}${NAWH[n]?lien4(HE(NAWH[n])):''}</div></div></li>`};
const naw4=()=>{const d=NAWG.flatMap(g=>g[1]),r=Array.from({length:42},(_,i)=>i+1).filter(n=>!d.includes(n));return NAWG.map(g=>`<h3 class="gn4"><span>${g[0]}</span>${lien4('https://shamela.ws/book/949/26')}</h3><ul class="ul4">${g[1].map(nawLi4).join('')}</ul>`).join('')+`<details class="pli3"><summary><b class="t2">Les autres, dans l’ordre du livre</b><span class="s">${r.length}</span>${ic('down')}</summary><ul class="ul4">${r.map(nawLi4).join('')}</ul></details>`};
SCR.etape=a=>{const n=+a,e=D4.etape(n);if(!e)return SCR.chemin();const l=D4.lecons(n),o=D4.autres(n),c=cartes4(n),s=D4.etat(n),v=prochaine4(n),av=e.avant;
 let h=head(esc(T4(e.but)),{kick:`Étape ${n}`,right:`<span class="et4 ${s}">${s==='faite'?'Faite':s==='connue'?'Tu connais déjà':s==='cours'?'En cours':s==='non'?`D’abord : étape ${manque4(n)[0]}`:'Ouverte'}</span>`});
 h=h.replace('<h1>','<h1 class="hb4">')+`<div class="tx4"><span class="s">Texte : ${esc(T4(e.texte))}</span><button class="src4" data-act="srcE4" data-n="${n}">Source${ic('right')}</button></div>`;
 if(av.length)h+=`<div class="av4l"><span class="s">Avant :</span>${av.map(x=>`<a class="chip" href="#etape-${x}">${acquis(x)?ic('check'):''}${x}</a>`).join('')}</div>`;
 h+=`<div class="plis p4"><details class="pli3" open><summary><b class="t2">Leçons</b><span class="s">${l.length?`${vues4(n)} sur ${l.length}`:''}</span>${ic('down')}</summary>${!l.length?`<p class="vide4">Leçons en cours de choix</p>`:n===1?`<ul class="ul4">${l.map(sourLi4).join('')}</ul>`:`<div class="list">${l.map(x=>lecLi4(x)).join('')}</div>`}${o.length?`<p class="kick k4">En plus</p><div class="list">${o.map(x=>lecLi4(x,1)).join('')}</div>`:''}</details>`;
 if(n===11)h+=`<details class="pli3"><summary><b class="t2">Les 42 hadiths</b><span class="s"></span>${ic('down')}</summary>${naw4()}</details>`;
 if(c.tot)h+=`<details class="pli3"><summary><b class="t2">Cartes</b><span class="s">${c.su} sur ${c.tot} sue${c.su>1?'s':''}</span>${ic('down')}</summary>${D4.cartesHtml(n)}</details>`;
 h+=`</div><div class="ac4">${l.length?`<button class="btn t" data-act="emp4" data-n="${n}">${ic('dl')}Emporter cette étape · ${D4.poidsEtape(n)}</button>`:''}${s==='faite'?'':`<button class="btn t" data-act="sais4" data-n="${n}">${ic('check')}${s==='connue'?'Je veux la revoir':'Je connais déjà'}</button>`}</div>`;
 h+=`<div class="ba3">${v?`<a class="btn play" href="${lk(v)}">${ic('play')}${vues4(n)||entame(v)?'Continuer':'Commencer'}\u00a0· ${long4(v)}</a>`:`<a class="btn" href="#chemin">Retour au Chemin</a>`}</div>`;
 return{tab:'chemin',titre:'Étape '+n,cls:'eta4',html:h}};
ACT.srcE4=d=>{const e=D4.etape(+d.n);sheet(`<h2>Source</h2><p class="t2" style="margin-bottom:.5rem">${esc(T4(e.texte))}</p><div class="list">${e.liens.map(u=>`<div class="set">${ic('book')}<span class="mid"><b class="t2">${nomSite(u)}</b></span>${lien4(u,'Ouvrir')}</div>`).join('')}</div><p class="s">L’ordre des 12 étapes est à valider.</p><button class="btn t" data-act="src4">D’où vient ce chemin</button><button class="btn q" data-act="closeSheet">Fermer</button>`)};
ACT.sr4=d=>{const a=A4(),n=+d.n,v=D4.lecon('s'+n);if(D4.vue(v)){delete a.sr[n];if(S.done[v.id])delete S.done[v.id];if(S.pos[v.id])S.pos[v.id]=0}else a.sr[n]=1;render()};
ACT.cor4=d=>D4.ouvrirCoran(+d.n);
ACT.sais4=d=>{const a=A4(),n=+d.n;if(a.connu[n]){delete a.connu[n];render();return}a.connu[n]=1;if(filJr()&&!filJr().pas.some(pasFait))J().fil=null;go('#chemin');toast(`Étape ${n} : tu connais déjà.`,'Annuler','pas4',{n})};
ACT.pas4=d=>{delete A4().connu[+d.n];$('#toast').hidden=true;render()};

/* ---------- les règles ---------- */
SCR.regles=()=>({tab:'chemin',titre:'Les règles',cls:'reg4',html:head('Les règles')+`<p class="st3">Une règle sert pour beaucoup de cas.</p><p style="margin:.5rem 0"><span class="tag">Place à valider</span></p><ol class="rg4">${D4.regles.map(r=>`<li><span class="n4">${r.n}</span><div class="mid"><p class="ar" lang="ar">${r.ar}</p>${J().lg==='ar'?'':`<p class="s">${r.aide}</p>`}<div class="q4"><span class="s">${r.src}</span>${lien4(r.url)}</div><p class="ex4">${ic('alerte4')}Une règle a des exceptions. Elle ne donne pas une fatwa.</p></div></li>`).join('')}</ol><div class="list">${lecLi4(D4.lecon('r1'),1)}</div>`});

/* ---------- mon progrès ---------- */
function histo4(){const days=[...new Set(S.jr.map(e=>e.o))].sort((a,b)=>b-a);return `<div class="fil">${days.map(o=>`<div class="day ${o===0?'td':'dn'}"><h3>${dayName(o)}<small>${dayDate(o)}</small></h3>${S.jr.filter(e=>e.o===o).map(e=>e.t==='v'&&V(e.id)?`<a class="ev" href="#lecteur-${e.id}">${ic('play')}<span class="clip3">${esc(V(e.id).fr)}</span></a>`:e.t==='w'?`<div class="ev">${ic('cards')}${e.id} carte${e.id>1?'s':''}</div>`:e.t==='c'?`<div class="ev">${ic('layers')}<span class="clip1">${esc(C(e.id).fr)}</span></div>`:e.t==='b'?`<div class="ev">${ic('book')}Livre commencé : ${esc(LIV[e.id].fr)}</div>`:e.t==='p'?`<div class="ev">${ic('ouvert')}3 pages du livre</div>`:'').join('')}</div>`).join('')}</div>`}
SCR.progres=()=>{const f=D4.etapes.filter(e=>acquis(e.n)),bs=Object.keys(LIV).filter(b=>bookProg(b).d);
 return{tab:'chemin',titre:'Mon progrès',cls:'prg4',html:head('Mon progrès')+(S.jr.length?calHtml().replace(/<div><b style[\s\S]*$/,`<div><b>${D4.sciSues()}</b><span>${D4.sciSues()>1?'cartes de science':'carte de science'}</span></div></div>`):empty('fil','Ta ligne commence aujourd’hui.','Chaque leçon finie s’ajoute ici.',`<a class="btn" href="#aujourdhui">Le fil d’aujourd’hui</a>`))+(f.length?`<h2>Étapes faites</h2><ul class="fa4">${f.map(e=>`<li>${rond4(e.n)}<span class="mid"><b class="t2">${esc(T4(e.court))}</b><span class="s">${A4().fait[e.n]!=null?dayDate(A4().fait[e.n]):'Tu connais déjà'}</span></span></li>`).join('')}</ul>`:'')+(bs.length?`<h2>Livres</h2><div class="list">${bs.map(bookRow).join('')}</div>`:'')+(S.jr.length?`<div class="plis"><details class="pli3"><summary><b class="t2">Jour par jour</b>${ic('down')}</summary>${histo4()}</details></div><p class="priv" style="margin-top:.75rem">${ic('lock')}Visible par toi seul.</p>`:'')}};
ACT.calJour=()=>{J().mois=0;location.hash='#progres'};

/* ---------- étape faite ---------- */
SCR.etapefaite=a=>{const n=+a||A4().fete||2,e=D4.etape(n),c=cartes4(n),s=D4.etapeEnCours();if(A4().fete===n)A4().fete=null;if(!e)return SCR.chemin();
 return{tabs:false,cls:'fin3 fe4',titre:`Étape ${n} faite`,html:`<div class="cf3"><svg class="co3" viewBox="0 0 96 96" aria-hidden="true"><circle cx="48" cy="48" r="44"/><path d="M29 49.500l13 13 26-28"/></svg><h1>Étape ${n} faite.</h1><p class="t1">${esc(T4(e.but))}</p>${c.su?`<p class="s">${NBL(c.su,'carte sue','cartes sues')}</p>`:''}${s?`<div class="nx4">${rond4(s)}<span class="mid"><span class="s">Étape ${s}</span><b class="t2">${esc(T4(D4.etape(s).court))}</b></span></div>`:''}</div><div class="bas"><button class="btn" data-act="etOk4">Continuer</button><button class="btn t" data-act="montre4" data-n="${n}">${ic('share')}Montrer ce que j’ai appris</button></div>`}};
ACT.etOk4=()=>go('#chemin');
ACT.montre4=d=>{const n=+d.n,e=D4.etape(n),c=cartes4(n);sheet(`<h2>Montrer ce que j’ai appris</h2><div class="im4"><span class="rq">دروس</span><p class="s">Étape ${n}</p><p class="t1">${esc(T4(e.but))}</p><p class="s">${esc(T4(e.texte))}</p>${c.su?`<p class="s">${NBL(c.su,'carte sue','cartes sues')}</p>`:''}<b>Durus</b></div><button class="btn" data-act="shareImg" style="margin-top:1rem">${ic('share')}Partager l’image</button><button class="btn t" data-act="closeSheet">Fermer</button>`)};

/* ---------- Aujourd'hui, tiré du Chemin (EXPERIENCE-4 §2.7) ---------- */
const jours4=()=>new Set(S.jr.filter(e=>e.o<0).map(e=>e.o)).size; /* jours déjà faits : « un jour sur deux », « un sur trois » se comptent en jours d'appli */
const libre4=v=>!D4.vue(v)&&!S.nope[v.id]&&dispo(v)&&!(S.plan[v.id]&&S.plan[v.id].d!==0);
const ordre4=()=>{const u=D4.etapeUtile(),l=[];if(u)l.push(u);for(let n=2;n<13;n++)if(n!==u&&!acquis(n)&&!manque4(n).length)l.push(n);if(!l.includes(1))l.push(1);return l};
{const av=choixCourte;choixCourte=function(max,mL,non){if(A4().veut==='arabe')return av(max,mL,non);const ok=v=>libre4(v)&&v.d<=max&&v.id!==non,T=J().T;
 const g=Object.keys(S.plan).filter(i=>S.plan[i].d===0&&kept(i)).map(V).find(v=>v&&!vu(v)&&v.k!=='r'&&aTexte(v)&&dispo(v)&&v.d<=T*20&&v.d<=max&&v.id!==non);if(g)return g;
 const s=D4.lecons(1).find(ok);if(s&&jours4()%3===2)return s;
 const o=ordre4(),un=o[0]!==1&&D4.lecons(o[0]).find(ok);return un||s||o.slice(1).flatMap(D4.lecons).find(ok)||av(max,mL,non)}}
/* une longue gardée « pour demain » : c'est elle, le lendemain, avant tout le reste */
const prevue4=()=>Object.keys(S.plan).filter(i=>S.plan[i].d===0&&kept(i)).map(V).find(v=>v&&!vu(v)&&v.k!=='r'&&v.d>600&&dispo(v)&&aTexte(v))||null;
{const av=choixLong;choixLong=function(T){if(A4().veut==='arabe')return av(T);const ok=v=>libre4(v)&&v.d>600,l=ordre4().flatMap(D4.lecons).filter(ok);const g=prevue4();if(g&&ok(g))return g;return l.find(entame)||l[0]||av(T)}}
{const av=pasEnPlus;pasEnPlus=function(T,pas){if(A4().veut==='arabe')return av(T,pas);const pris=pas.map(p=>p.id),lib=Math.max(10,Math.round((T-pas.reduce((a,p)=>a+(p.t==='m'?minutes(p.n):p.min),0))/5)*5),v=ordre4().flatMap(D4.lecons).filter(v=>libre4(v)&&!pris.includes(v.id)&&(T>5||v.d<=300))[0];if(!v)return av(T,pas);const r=min4(v);if(r<=lib)return{t:v.d<=600?'c':'l',id:v.id,min:r};const de=S.pos[v.id]||0;return{t:'l',id:v.id,min:lib,de,cible:de+lib*60/v.d}}}
/* le pas « livre » : toujours si l'arabe seul, un jour sur deux avec les deux */
function livre4(T,petit,prem){const w=A4().veut;return w==='arabe'||w==='deux'&&T>5&&!petit&&!prem&&jours4()%2===0&&!prevue4()?{t:'z',id:'zayd',n:3,min:5}:null}
{const av=compose;compose=function(){const o=filJr(),f=av();f.et=o&&o.et||Object.fromEntries(D4.etapes.map(e=>[e.n,vues4(e.n)]));return f}}
/* « La science » : pas de mots d'arabe nouveaux. La file et le nombre du jour sont dans memoire4.js. */
D4.veutArabe=()=>A4().veut!=='science';
D4.ordreEtapes=()=>ordre4();D4.livrePas=livre4;D4.ligneChemin=()=>ligneChemin();D4.carteSemaine=()=>carteSemaine();D4.ligneGardees=()=>ligneGardees();
const ligneChemin=()=>{const c=D4.etapeEnCours();if(!c||A4().veut==='arabe')return '';return `<a class="lc4" href="#etape-${c}"><span>Étape ${c} sur 12 · ${esc(T4(D4.etape(c).court))}</span>${ic('right')}</a>`};
const gardees4=()=>{const f=filJr();return Object.keys(S.plan).filter(i=>(kept(i)||S.plan[i].d===0)&&V(i)&&!S.done[i]&&!(f&&f.pas.some(p=>p.id===i)))};
/* une leçon choisie pour aujourd'hui se voit d'ici */
const auj4=()=>{const i=gardees4().find(i=>S.plan[i].d===0),v=i&&V(i);return v?`<br><span class="s">${v.b?`Leçon ${v.n} · ${LIV[v.b].fr}`:esc(v.fr)}</span>`:''};
const ligneGardees=()=>{const n=gardees4().length;return n?`<a class="set ga4" href="#fil">${ic('keep')}<span class="mid"><b class="t2">Gardées · ${n}</b>${auj4()}</span>${ic('right')}</a>`:''};
/* petit jour : regarder, ou juste écouter */
ACT.petitF=()=>{if(estPetit()){A4().ecoute=null;ACT.petit();return}sheet(`<h2>Petit jour · 5 min</h2><div class="tu4"><button data-act="pj4" data-v="0">${ic('play')}<b>Regarder</b></button><button data-act="pj4" data-v="1">${ic('casque')}<b>Juste écouter</b></button></div>`)};
ACT.pj4=d=>{closeSheet();A4().ecoute=+d.v?jourCle():null;if(!+d.v)S.aud=false;if(!estPetit())ACT.petit();if(+d.v){S.aud=true;D4.audioSeul(true);const s=suivant();if(s)setTimeout(()=>{location.hash=s.href},0)}};
/* une fois par semaine */
const semDue=()=>A4().sem==null?false:jourNum()-A4().sem>=7;
const carteSemaine=()=>{if(!semDue())return '';const e=S.jr.filter(e=>e.o<0&&e.o>=-7),j=new Set(e.map(x=>x.o)).size,l=e.filter(x=>x.t==='v').length,c=e.filter(x=>x.t==='w').reduce((a,x)=>a+x.id,0),v=V('v8');if(!j)return '';
 return `<div class="card se4"><div class="q4"><b class="t1">Ta semaine</b><button class="ib" data-act="sem4" aria-label="Fermer">${ic('x')}</button></div><p class="t2">${[NBL(j,'jour','jours'),l&&NBL(l,'leçon','leçons'),c&&NBL(c,'carte sue','cartes sues')].filter(Boolean).join(' · ')}</p><div class="am4"><span><b>41 %</b><i style="--h:41"></i><small>${dayDate(-21)}</small></span><span class="on"><b>58 %</b><i style="--h:58"></i><small>Aujourd’hui</small></span><p class="s">Les mots que tu comprends dans la même leçon.<span class="tag ex">Exemple</span></p></div><a class="lien" href="#lecteur-${v.id}">${ic('play')}La réécouter</a></div>`};
ACT.sem4=()=>{A4().sem=jourNum();render()};

/* ---------- premier jour : 4 écrans, une question chacun ---------- */
const tuile4=(act,v,t,s,on,i)=>`<button data-act="${act}" data-v="${v}" class="${on?'on':''}">${i?ic(i):''}<span class="tt4"><b>${t}</b>${s?`<span>${s}</span>`:''}</span></button>`;
debutQ=function(){const q=J().q||0,a=A4();let h=q===2&&a.liste?'':pas3q(q,4);
 if(q===0)h+=`<h1>Quelle langue&nbsp;?</h1><div class="ch3">${LANGS.map(l=>`<button data-act="langue" data-v="${l[0]}" data-q="1" class="${J().lg===l[0]?'on':''}"><b lang="${l[0]}">${l[1]}</b></button>`).join('')}</div>`;
 else if(q===1)h+=`<h1>Tu veux apprendre</h1><div class="ch3 ic4">${tuile4('veut4','science','La science','','','ouvert')}${tuile4('veut4','arabe','L’arabe','','','lang')}${tuile4('veut4','deux','Les deux','Un peu de chaque, chaque semaine','on','chemin')}</div>`;
 else if(q===2&&a.liste)h+=`<div class="top"><button class="ib" data-act="list4" data-v="0" aria-label="Retour">${ic('back')}</button></div><h1>Coche ce que tu sais déjà.</h1><p class="st3">Tu coches toi-même. Durus ne te note pas.</p><div class="co4">${D4.etapes.map(e=>`<button class="set${a.connu[e.n]?' on':''}" data-act="coche4" data-n="${e.n}" aria-pressed="${!!a.connu[e.n]}"><i class="ck4${a.connu[e.n]?' on':''}">${a.connu[e.n]?ic('check'):''}</i><span class="mid"><b class="t2">${esc(T4(e.but))}</b></span></button>`).join('')}</div><div class="ba3"><button class="btn" data-act="listOk4">C’est bon</button></div>`;
 else if(q===2&&a.veut==='arabe')h+=`<h1>Ton arabe&nbsp;?</h1><div class="ch3">${D4.arabeChoix.map(c=>tuile4('ar4',c[0],c[1],c[2])).join('')}</div>`;
 else if(q===2)h+=`<h1>Où en es-tu&nbsp;?</h1><div class="ch3">${tuile4('ou4','debut','Je commence','')}${tuile4('ou4','bases','Je connais des bases','')}${tuile4('ou4','etudie','J’ai déjà étudié','')}</div><p class="s">Tu coches toi-même. Durus ne te note pas.</p>`;
 else h+=`<h1>Combien de temps par jour&nbsp;?</h1><div class="ch3">${TPS.map(t=>`<button data-act="tempsQ" data-v="${t[0]}"><b>${t[1]}</b><span>${t[2]}</span></button>`).join('')}</div>`;
 if(!(q===2&&a.liste))h+=`<button class="btn t" data-act="passeQ">Passer</button>`;
 return{html:h,tab:'aujourdhui',titre:'Aujourd’hui',cls:'deb3',tabs:q===2&&a.liste?false:undefined}};
TPS[1][2]='Une courte, un morceau de leçon, tes cartes';TPS[2][2]='Pour avancer tranquillement';
/* chaque question ajoute un pas en arrière (même adresse) : « Retour » du téléphone revient à la question d'avant */
const etatQ4=(q,liste,d)=>({q4:q,l4:liste,d4:d});
const avance4=(q,liste)=>{const d=history.state&&history.state.d4||0;history.replaceState(etatQ4(J().q||0,A4().liste,d),'');history.pushState(etatQ4(q,liste,d+1),'')};
addEventListener('popstate',e=>{const s=e.state;if(!s||s.q4==null||S.asked||route().n!=='aujourdhui')return;J().q=s.q4;A4().liste=s.l4;render(true);$('#view').scrollTop=0});
const qq4=n=>{if(n<=3)avance4(n,0);J().q=n;if(n>3){S.asked=true;J().fil=null;S.askq=0;S.plusTard=0;const d=history.state&&history.state.d4;if(d)history.go(-d)}render(true);$('#view').scrollTop=0};
ACT.passeQ=()=>qq4((J().q||0)+1);
ACT.veut4=d=>{A4().veut=d.v;A4().cote=d.v==='arabe'?'arabe':'science';qq4(2)};
ACT.ou4=d=>{const a=A4();a.ou=d.v;if(d.v==='debut'){a.connu={};qq4(3)}else{avance4(2,1);a.liste=1;render(true);$('#view').scrollTop=0}};
ACT.ar4=d=>{D4.niveauArabe(d.v);qq4(3)};
ACT.list4=()=>{if(history.state&&history.state.l4){history.back();return}A4().liste=0;render(true)};
{const l0=ACT.langue;ACT.langue=d=>{if(d.q)avance4(1,0);l0(d)}}
/* venu de l'écran de bienvenue (« Regarder » ou « Je choisis moi-même ») : rien ne bloque, les questions attendent ici */
document.addEventListener('click',e=>{if(e.target.closest('.wel a,.wel [data-act]'))S.plusTard=1},true);
ACT.repondre4=()=>{S.askq=1;J().q=0;A4().liste=0;render(true);$('#view').scrollTop=0};
{const av=SCR.aujourdhui;SCR.aujourdhui=(...x)=>{if(S.asked||S.first||!S.plusTard||S.askq)return av(...x);S.asked=true;let o;try{o=av(...x)}finally{S.asked=false}
 o.html=o.html.replace('<div class="ti3">',`<button class="set reg44" data-act="repondre4">${ic('gear')}<span class="mid"><b class="t2">Régler à ton goût</b><br><span class="s">4 questions, 1 minute. Quand tu veux.</span></span>${ic('right')}</button><div class="ti3">`);return o}}
ACT.coche4=d=>{const c=A4().connu;if(c[d.n])delete c[d.n];else c[d.n]=1;render()};
ACT.listOk4=()=>{A4().liste=0;qq4(3)};
ACT.tempsQ=d=>{temps3(+d.v);qq4(4)};

/* ---------- la fin du jour : seulement ce qui a monté (§3.1) ---------- */
const aVoir4=()=>{const f=filJr(),et=(f&&f.et)||{};for(const e of D4.etapes){const n=e.n,a=et[n],b=vues4(n);if(a!=null&&b>a&&D4.lecons(n).length)return{n,a,b,t:D4.lecons(n).length}}return null};
/* mots verts entendus : compté sur les phrases d'exemple de la maquette */
const entendus4=()=>{const l=(filJr()||{pas:[]}).pas.filter(p=>p.t==='c'||p.t==='l').map(p=>V(p.id)).filter(aTexte);return l.length?new Set(SUB.slice(0,NSUB).flatMap(x=>x.w.map(w=>w[0])).filter(w=>S.words[w])).size:0};
SCR.fini=()=>{const f=filJr();if(!f||!filFini())return SCR.aujourdhui();J().fete=jourCle();
 const m=aVoir4(),w=cartesFaites(),sc=D4.sciJour(),h=entendus4(),l=f.pas.filter(p=>p.t==='c'||p.t==='l'),z=f.pas.some(p=>p.t==='z');
 const L=[m?`<li class="mt4"><span>${m.n===1?`Étape 1 : ${m.a} → ${m.b} sur ${m.t}`:`Étape ${m.n} : ${m.a} → ${m.b} sur ${m.t}`}</span><i style="--a:${m.a/m.t*100}%;--b:${m.b/m.t*100}%"><b></b></i></li>`:l.length?`<li>${ic('play')}${NBL(l.length,'leçon','leçons')}</li>`:'',
  sc||w||z?`<li>${ic(w||sc?'cards':'ouvert')}${[w&&(D4.autresCartes()?NBL(w,'carte','cartes'):NBL(w,'mot','mots')),sc&&`dont ${sc} de science`,z&&'3 pages du livre'].filter(Boolean).join(' · ')}</li>`:'',
  h?`<li class="en4">${ic('oreille')}<span>Tu as entendu ${h} de tes mots <span class="tag ex">Exemple</span></span></li>`:''].filter(Boolean);
 return{tabs:false,cls:'fin3',titre:'Le fil d’aujourd’hui est fini',html:`<div class="cf3"><svg class="co3" viewBox="0 0 96 96" aria-hidden="true"><circle cx="48" cy="48" r="44"/><path d="M29 49.500l13 13 26-28"/></svg><h1>Le fil d’aujourd’hui est fini.</h1><ul class="up4">${L.join('')}</ul>${semaine('grand',1)}</div><div class="bas"><button class="btn" data-act="finFil">Terminer</button>${f.petit?'':`<a class="btn t" href="#explorer">Encore une leçon</a>`}</div>`}};

/* ---------- « Mon fil » n'est plus un onglet : il reste la page des gardées ---------- */
{const av=SCR.fil;SCR.fil=()=>{S.filTab='venir';const o=av(),f=filVu();let h=o.html.replace(/<h1[^>]*>Mon fil<\/h1><div class="seg"[\s\S]*?<\/div>/,'');
 if(f){h=h.replace(filOl(f),'');h=h.replace(/<div class="day td"><h3>[^<]*<small>[^<]*<\/small><\/h3><\/div>/,'').replace('<h3 class="ep3">En plus</h3>','')}
 h=h.replace(/<div class="fil"[^>]*><\/div>/,empty('keep','Rien de gardé.','Garde une leçon : elle arrive ici.',`<a class="btn" href="#explorer">Trouver une leçon</a>`));
 return{...o,html:head('Gardées')+h,tab:'aujourdhui',titre:'Gardées'}}}

/* ---------- réglages : 5 lignes (§10) ---------- */
const reg4=SCR.reglages;
const carre4=(t,act)=>{const x=TH4.find(k=>k[0]===t);return `<${act?`button data-act="theme4" data-v="${t}" aria-pressed="${vuTh()===t}"`:'span'} class="ca4${act&&vuTh()===t?' on':''}"><i style="background:linear-gradient(135deg,${x[2]} 62%,${x[3]} 62.500%)"></i>${act?`<b>${x[1]}</b>`:''}</${act?'button':'span'}>`};
const seg4=seg3;
const inter4=(act,on,icn,t,s)=>`<button class="set${on?' on':''}" data-act="${act}" aria-pressed="${!!on}">${ic(icn)}<span class="mid"><b class="t2">${t}</b>${s?`<br><span class="s">${s}</span>`:''}</span><span class="sw"></span></button>`;
const SOUS4={
 langue:()=>['Langue',`<div class="ch3">${LANGS.map(l=>`<button data-act="langue" data-v="${l[0]}" ${J().lg===l[0]?'class="on" disabled':''}><b lang="${l[0]}">${l[1]}</b></button>`).join('')}</div>`],
 apparence:()=>['Apparence',`<h2>Thème</h2><div class="th4">${TH4.map(t=>carre4(t[0],1)).join('')}</div>${inter4('nuit4',nuit4(),'croissant','Sombre la nuit',sombre4(choisi4())?'Ce thème est déjà sombre':'Suit ton téléphone')}<h2>Taille du texte</h2>${seg4('scale',String(S.k),[['1','Normal'],['1.15','Grand'],['1.3','Très grand']])}`],
 temps:()=>['Temps et mots par jour',`<h2>Temps par jour</h2>${seg4('temps',J().T,[['5','5 min'],['15','15'],['30','30'],['60','60']])}<p class="s dj3">Les vidéos et les cartes, ensemble.</p><h2 id="motsj">Mots nouveaux par jour</h2>${tuilesMots()}`],
 son:()=>['Son et données',`${D4.donneesHtml()}<div class="list" style="margin-top:.75rem">${inter4('wifi',S.wifi,'dl','Télécharger en Wi-Fi seulement')}${inter4('offline',S.off,'off','Mode hors ligne','Seulement ce qui est dans le téléphone')}<div class="set">${ic('son')}<span class="mid"><b class="t2">Son des cartes</b><br><span class="s">${nbMots()?`${nbMots()} dans le téléphone · ${Math.max(1,Math.round(nbMots()*.13))} Mo`:'Il se range ici tout seul'}</span></span></div></div>`],
 rappel:()=>['Rappel',`<p class="st3">Un seul par jour, et jamais si le fil est fini.</p>${rappelHtml()}`],
 apropos:()=>['À propos',`<div class="list"><div class="set">${ic('ok')}<span class="mid"><b class="t2">Durus</b><br><span class="s">${S.upd?'Version 2.1':'Version 2.0'}</span></span></div><div class="set">${ic('lock')}<span class="mid"><b class="t2">Ta progression reste sur ton téléphone</b><br><span class="s">Sans compte, sans publicité</span></span></div></div>`]};
const ligne4=(h,i,t,s,x)=>`<${h[0]==='#'?`a href="${h}"`:`button data-act="${h}"`} class="set">${ic(i)}<span class="mid"><b class="t2">${t}</b></span>${s?`<span class="s va4">${s}</span>`:''}${x||''}${ic('right')}</${h[0]==='#'?'a':'button'}>`;
ACT.ess4=d=>{const e=D4.essais[+d.i];if(e)e.jouer()};
SCR.reglages=p=>{if(SOUS4[p]){const [t,h]=SOUS4[p]();return{tab:'aujourdhui',titre:t,cls:'rgl4',html:head(t)+h}}
 const o=reg4(),i=o.html.indexOf('<h2>Essai de la maquette</h2>'),ess=i<0?'':o.html.slice(i),r=J().rap;
 const h=head('Réglages')+`<a class="card vm4" href="#vrai">${ic('ok')}<span class="mid"><b class="t2">Vrai ou maquette</b><br><span class="s">Ce qui arrive, et quand</span></span>${ic('right')}</a>`+(S.upd?'':`<div class="card maj4" id="upd">${ic('up')}<b class="t2">Version 2.1 prête</b><button class="chip on" data-act="update">Installer</button></div>`)+
 `<div class="list cinq4">${ligne4('#reglages-langue','globe','Langue',`<span lang="${J().lg}">${LANGS.find(l=>l[0]===J().lg)[1]}</span>`)}${ligne4('#reglages-apparence','palette','Apparence','',carre4(vuTh()))}${ligne4('#reglages-temps','clock','Temps et mots par jour',J().T+' min')}${ligne4('#reglages-son','son','Son et données','')}${ligne4('emp4','dl','Emporter','')}</div>
 <div class="list gris4">${ligne4('#reglages-rappel','bell','Rappel',r?r+' h':'Éteint')}${ligne4('#liens','link','Liens YouTube',S.lienRegle?'Réglé':'')}${ligne4('#widget','grid','Sur l’écran d’accueil','')}${ligne4('#reglages-apropos','lock','À propos','')}</div>`+
 ess;
 return{tab:'aujourdhui',titre:'Réglages',cls:'rgl4',html:h}};
ACT.versMots=()=>{location.hash='#reglages-temps'};

/* ---------- vrai ou maquette ---------- */
const GN4=[['vrai','À la prochaine version','ok'],['travail','Après un travail','clock'],['maquette','Maquette seulement','eye'],['non','Impossible','x'],['tard','Plus tard','cal']];
/* §12.1 et §11.3 : chaque ligne s'ouvre sur sa raison */
const pourquoi=(t,l)=>()=>sheet(`<h2>${t}</h2>${l.map(x=>`<p class="t2" style="margin-bottom:.625rem">${x}</p>`).join('')}<button class="btn q" data-act="closeSheet">Fermer</button>`);
for(const [id,g,t,note,l] of[
 ['ia-seule','non','La réponse de l’IA qui revient seule','',['Deux applis ne se parlent pas toutes seules. Il faut copier, puis coller.']],
 ['tout','non','Tout emporter d’un coup','',['C’est trop lourd et trop long pour un téléphone. On emporte par paquets.']],
 ['longue','non','Trouver à coup sûr la version longue d’un court','',['Sans lien sûr, Durus ne devine pas.']],
 ['voix','non','Une voix de qualité, gratuite et hors ligne','',['Aucune voix comme celle de Claude n’est gratuite et sans Internet.']],
 ['nelitpas','tard','Pour la personne qui ne lit pas','Après la prochaine version',['Une case au premier lancement : « Cette personne ne lit pas ».','Chaque écran dit son titre, les boutons grossissent, un seul gros bouton lance le fil, la recherche se fait à la voix.','Il faut une voix sûre dans les trois langues, et relire chaque icône avec une vraie personne.']]])
 D4.nouveautes.push({id,titre:t,groupe:g,note,ouvrir:pourquoi(t,l)});
SCR.vrai=()=>({tab:'aujourdhui',titre:'Vrai ou maquette',cls:'rgl4 vr4',html:head('Vrai ou maquette')+GN4.map(([g,t,i])=>{const l=D4.nouveautes.map((n,k)=>[n,k]).filter(x=>x[0].groupe===g);return l.length?`<h2 class="gv4 ${g}"><span>${ic(i)}${t}</span><span class="s">${l.length}</span></h2><div class="list card">${l.map(([n,k])=>`<button class="set" data-act="nv4" data-i="${k}"><span class="mid"><b class="t2">${n.titre}</b>${n.note?`<br><span class="s">${n.note}</span>`:''}</span>${ic('right')}</button>`).join('')}</div>`:''}).join('')});
ACT.nv4=d=>{const n=D4.nouveautes[+d.i];if(!n)return;if(typeof n.ouvrir==='function')n.ouvrir();else if(n.ouvrir)location.hash=n.ouvrir};
D4.nouveautes.push(
 {id:'themes',titre:'6 thèmes',groupe:'vrai',ouvrir:'#reglages-apparence'},
 {id:'reglages',titre:'Réglages en 5 lignes',groupe:'vrai',ouvrir:'#reglages'},
 {id:'chemin',titre:'Le Chemin, 12 étapes',groupe:'vrai',note:'Avec « À valider » écrit dessus',ouvrir:()=>vers('#chemin-science')},
 {id:'connais',titre:'Je connais déjà',groupe:'vrai',ouvrir:'#etape-3'},
 {id:'ecouter',titre:'Juste écouter',groupe:'vrai',ouvrir:()=>{location.hash='#aujourdhui';setTimeout(()=>ACT.petitF(),80)}},
 {id:'montrer',titre:'Montrer ce que j’ai appris',groupe:'vrai',ouvrir:()=>ESS4.faite()},
 {id:'progres',titre:'Mon progrès',groupe:'vrai',ouvrir:'#progres'},
 {id:'fil4',titre:'Le fil tiré du Chemin',groupe:'travail',note:'Vidéos de chaque étape à relire',ouvrir:'#aujourdhui'},
 {id:'sansbandeau',titre:'Le Chemin validé',groupe:'travail',note:'Par un étudiant en science',ouvrir:()=>{vers('#chemin-science');setTimeout(ACT.src4,80)}},
 {id:'priere',titre:'Leçons sur la prière',groupe:'travail',note:'Étapes 5 et 6 : série à trouver',ouvrir:'#etape-5'},
 {id:'regles',titre:'Les 10 règles',groupe:'travail',note:'Place et usage à valider',ouvrir:'#regles'},
 {id:'nawawi',titre:'Les 40 hadiths de Nawawi',groupe:'travail',note:'Textes à charger et à contrôler',ouvrir:'#etape-11'},
 {id:'semaine',titre:'Avant et maintenant',groupe:'travail',note:'Seulement si le texte est dans le téléphone',ouvrir:()=>ESS4.semaine()});

/* ---------- options d'essai ---------- */
const met4=f=>{essaiBase();f(A4());J().fil=null;J().fete=null;save()};
const finit4=(...ns)=>{const a=A4();for(const n of ns){for(const v of D4.lecons(n))S.done[v.id]=1;a.fait[n]=-ns.length*2+ns.indexOf(n)*2-1;D4.sues(n)}};
const ESS4={
 debut:()=>{met4(a=>{Object.assign(a,{connu:{},fait:{},sr:{}});for(const v of LC4){delete S.done[v.id];delete S.pos[v.id]}});vers('#chemin-science')},
 trois:()=>{met4(a=>{finit4(2);for(const v of D4.lecons(3).slice(0,1))S.done[v.id]=1});vers('#chemin-science')},
 fond:()=>{met4(a=>{finit4(1,2,3,4,5,6,7,8,9,10,11,12)});vers('#chemin-science')},
 rate:()=>{met4(a=>{finit4(2);delete S.done.f3n7;a.connu={3:1};a.rat=3});vers('#chemin-science')},
 faite:()=>{met4(a=>{finit4(2);a.fait[2]=0;a.fete=null});vers('#etapefaite-2')},
 semaine:()=>{met4(a=>{a.sem=jourNum()-7;S.evO=false});vers('#aujourdhui')},
 livre:()=>{met4(a=>{S.jr=S.jr.filter(e=>e.o!==-1)});vers('#aujourdhui')},
 theme:t=>{ACT.theme4({v:t});vers('#aujourdhui')}};
for(const [id,g,ico,titre] of [['debut','Chemin','leaf','Débutant'],['trois','Chemin','chemin','Étape 3 en cours'],['fond','Chemin','ok','Fondements faits'],['rate','Chemin','retry','Étape connue, 2 cartes ratées'],['faite','Chemin','check','Étape 2 faite'],['livre','Aujourd’hui','book','Jour du livre d’arabe'],['semaine','Aujourd’hui','cal','Ta semaine']])D4.essais.push({g,id,i:ico,titre,jouer:ESS4[id]});
for(const t of TH4)D4.essais.push({g:'Thèmes',id:'th-'+t[0],h:carre4(t[0]),titre:t[1],jouer:()=>ESS4.theme(t[0])});

/* ---------- après 3 semaines : étape 2 en cours ---------- */
{const av=seed;seed=function(){av();const a=A4();for(const i of['s1','s114','s113','s112','e2b'])S.done[i]=1;a.sem=jourNum()-3;S.plan.t2.auto=1;/* posée par le livre suivi, pas gardée à la main */save()}}
/* ---------- après chaque rendu ---------- */
{const av=render;render=function(x){majEtapes();const r=route().n,a=A4();if(a.fete&&!S.first&&S.asked&&(r==='chemin'||r==='aujourdhui'))return go('#etapefaite-'+a.fete);if(a.sem==null&&S.asked)a.sem=jourNum();av(x);const e=$('#chemin-arabe');if(e){D4.cheminArabe(e)}
 if(r==='zayd'&&route().a==='fin'&&!S.jr.some(e=>e.o===0&&e.t==='p')){addJr('p',3);save()}
 if(r==='cartes'&&a.ecoute===jourCle()&&CS&&!CS.or4&&CS.q[CS.i]){CS.or4=1;D4.sansRegarder(CS.q.map(q=>q.k?q:q.a))}}}

/* premier écran : choisir sa langue d'un appui, ou tout régler */
{const w0=SCR.bienvenue;SCR.bienvenue=a=>{const o=w0(a);
 o.html=o.html.replace('<h1>',`<div class="seg lg4">${LANGS.map(l=>`<button class="${J().lg===l[0]?'on':''}" data-act="langue" data-v="${l[0]}" aria-pressed="${J().lg===l[0]}"><span lang="${l[0]}">${l[1]}</span></button>`).join('')}</div><h1>`)
  .replace('<button class="btn t" data-act="skipWelcome">',`<button class="btn q wr4" data-act="regler4">${ic('gear')}Régler à ton goût</button><button class="btn t" data-act="skipWelcome">`);return o}}
ACT.regler4=()=>{S.first=false;S.src=null;S.askq=1;J().q=0;A4().liste=0;location.hash='#aujourdhui'};
/* le micro de retour ne couvre aucun bouton : au-dessus du petit lecteur, et du côté où les lignes finissent */
{let att=0;const place=()=>{att=0;const h=document.querySelector('retour-micro'),sh=h&&h.shadowRoot,t=sh&&sh.querySelector('.tout');if(!t)return;
  if(!sh.querySelector('#m4'))sh.append(Object.assign(document.createElement('style'),{id:'m4',textContent:'.tout[data-g]{right:auto;left:max(10px,env(safe-area-inset-left));align-items:flex-start}.tout[data-bas]{bottom:10px}'}));
  const r=route(),m=$('#mini');t.toggleAttribute('data-g',J().lg==='ar'||r.n==='zayd'&&r.a==='1');t.toggleAttribute('data-bas',r.n==='bienvenue');
  let haut=0;for(const e of [m,$('#toast'),$('#sheet')]){if(!e||e.hidden)continue;const q=e.getBoundingClientRect();if(q.height)haut=Math.max(haut,Math.round(innerHeight-q.top+8-72))}
  haut=Math.min(haut,Math.max(0,innerHeight-72-64));
  h.style.setProperty('bottom',haut+'px','important')};
 const demande=()=>{att=att||requestAnimationFrame(place)};
 new MutationObserver(demande).observe($('#phone'),{childList:true,subtree:true,attributes:true,attributeFilter:['hidden','dir','class']});
 addEventListener('resize',demande);addEventListener('load',demande);addEventListener('hashchange',demande)}
