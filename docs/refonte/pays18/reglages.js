/* La seule part faite à la main pour chaque image : la lune, les fenêtres à allumer, les lueurs. */
(() => {
  const S = window.SCENE;
  Object.assign(S.mostar, { astre: [560, 150], fenetres: [[35,362,14,31],[117,360,16,33],[149,368,14,31],[175,375,13,31],[117,433,13,24],[122,539,21,37],[222,532,13,25],[83,609,17,44],[104,615,16,43],[124,619,15,42],[143,624,14,41],[782,475,12,21],[816,467,12,21],[876,469,11,20],[782,569,11,22],[728,596,17,35],[868,584,12,23],[897,581,13,22],[877,650,15,33],[901,661,12,27],[921,657,13,27],[541,769,11,25],[556,767,11,26],[570,765,11,26],[584,762,11,27],[497,815,24,15],[435,836,16,13],[396,836,26,10],[276,852,28,9]] });
  Object.assign(S['ibn-tulun'], { astre: [500, 140], fenetres: [[498,772,15,40],[567,763,29,47],[665,759,25,48],[742,770,22,52],[271,585,9,33],[284,584,13,34],[300,586,9,32]], lueurs: [] });
  Object.assign(S['wadi-rum'], { astre: [250, 190] });
  for (const n of ['ruelle1']) Object.assign(S[n], { astre: [470, 130], fenetres: [[276,869,30,126]], lueurs: [[168,855,120,150],[792,850,120,150],[421,930,75,95]] });
})();
/* les nuages (hauteur, largeur), le soleil bas, et le ciel des ruelles */
(() => {
  const S = window.SCENE;
  Object.assign(S.mostar, { cumulus: [[190, 430], [330, 300], [95, 240], [455, 190]] });
  Object.assign(S['ibn-tulun'], { cumulus: [[240, 470], [430, 320], [120, 260], [620, 220]] });
  Object.assign(S['wadi-rum'], { cumulus: [[180, 480], [360, 330], [80, 250], [520, 200]] });
  for (const n of ['ruelle1']) Object.assign(S[n], {
    balance: false, cumulus: [[260, 620], [120, 340], [430, 500], [40, 260]],
    ciel: [[0, 92, 201, 208], [420, 150, 219, 219], [900, 226, 242, 232]],
    lueurs: [],
  });
})();
/* les quatre images au ciel nu : leurs nuages */
(() => {
  const S = window.SCENE;
  Object.assign(S.djeddah, { cumulus: [[220, 430], [400, 260], [90, 280], [560, 180]] });
  Object.assign(S.iskanderkul, { cumulus: [[200, 480], [420, 300], [90, 260], [600, 210]] });
  Object.assign(S.kashan, { cumulus: [[180, 450], [400, 280], [80, 250], [580, 200]] });
  Object.assign(S.maldives, { cumulus: [[230, 500], [480, 330], [90, 260], [700, 230]] });
})();
/* pour toucher et apprendre : la montagne et les palmiers, une fois par image (le reste est trouvé tout seul) */
(() => {
  const S = window.SCENE;
  S.iskanderkul.montagne = [0, 600, 941, 1015]; S['wadi-rum'].montagne = [0, 540, 941, 1140]; S.mostar.montagne = [240, 790, 620, 950];
  S.maldives.palmier = [0, 590, 390, 925]; S.maldives.mer = true;
})();
