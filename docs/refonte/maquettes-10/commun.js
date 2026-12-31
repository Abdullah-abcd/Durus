/* coeurs : window.Coeur.bouton(id) -> element ; memorise sur l'appareil et dans la base de l'artefact */
(function(){
  var K='coeurs:';
  function lire(id){try{return localStorage.getItem(K+id)==='1'}catch(e){return false}}
  var db=null;
  function bouton(id,nom){
    var b=document.createElement('button');b.className='coeur';b.type='button';
    function peint(v){b.textContent=v?'♥':'♡';b.setAttribute('aria-pressed',v);b.setAttribute('aria-label',(v?'Retirer le cœur : ':'J’aime : ')+(nom||id))}
    var on=lire(id);peint(on);
    b.onclick=function(){on=!on;peint(on);try{localStorage.setItem(K+id,on?'1':'0')}catch(e){}ecrire(id,on,nom)};
    return b;
  }
  function base(){if(!db)db=Promise.resolve().then(function(){return window.claude&&claude.use?claude.use('db'):null}).catch(function(){return null});return db}
  function ecrire(id,v,nom){base().then(function(d){if(d)d.doc('coeurs/'+id).set({v:v,nom:nom||id,at:Date.now()}).catch(function(){})})}
  window.Coeur={bouton:bouton,ecrire:ecrire};
})();
