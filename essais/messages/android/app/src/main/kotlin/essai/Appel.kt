package fr.durus.essai.messages

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule

/**
 * Appels à deux ou en petit groupe, directement de téléphone à téléphone (WebRTC : son et image chiffrés DTLS-SRTP).
 * Un lien par personne. Les offres et réponses voyagent dans nos messages chiffrés et signés : l'empreinte des clés
 * de chaque lien est donc celle de la bonne personne, le serveur ne peut pas se glisser au milieu.
 * En groupe, le micro ne part pas : la piste du son n'est branchée que pendant qu'on appuie.
 */
class Appel(private val context: Context, val video: Boolean, private val groupe: Boolean,
    private val surEtat: (String, PeerConnection.PeerConnectionState) -> Unit) {
    private val ui = Handler(Looper.getMainLooper())
    private val son = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val egl = EglBase.create()
    private val module = JavaAudioDeviceModule.builder(context.applicationContext)
    private val materiel: JavaAudioDeviceModule
    private val usine: PeerConnectionFactory
    private val micro: AudioSource
    private val voix: AudioTrack
    private var camera: CameraVideoCapturer? = null
    private var source: VideoSource? = null
    private var aide: SurfaceTextureHelper? = null
    private var piste: VideoTrack? = null
    private var parle = !groupe
    private var ferme = false

    inner class Lien(val qui: String) {
        lateinit var pc: PeerConnection
        var voix: RtpSender? = null
        var relie = false
        var attendReponse = false
        var pret: ((String) -> Unit)? = null
        // En groupe, quelqu'un peut entrer avec la caméra dans un appel audio : l'image est créée quand elle arrive.
        var image: SurfaceViewRenderer? = if (video && !groupe) vue() else null
    }

    val liens = LinkedHashMap<String, Lien>()
    var local: SurfaceViewRenderer? = null; private set

    private fun vue() = SurfaceViewRenderer(context).apply { init(egl.eglBaseContext, null) }

    init {
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(context.applicationContext).createInitializationOptions())
        materiel = module.createAudioDeviceModule()
        usine = PeerConnectionFactory.builder().setAudioDeviceModule(materiel)
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(egl.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl.eglBaseContext))
            .createPeerConnectionFactory()
        micro = usine.createAudioSource(MediaConstraints())
        voix = usine.createAudioTrack("son", micro)
        materiel.setMicrophoneMute(!parle)
        if (video) ouvrirCamera()
        son.mode = AudioManager.MODE_IN_COMMUNICATION
        @Suppress("DEPRECATION")
        son.isSpeakerphoneOn = video || groupe
        if (BuildConfig.CLE_ESSAI) ui.postDelayed(::compter, 1000)
    }

    private fun ouvrirCamera() {
        val liste = Camera2Enumerator(context)
        val nom = liste.deviceNames.firstOrNull(liste::isFrontFacing) ?: liste.deviceNames.firstOrNull() ?: return
        val appareil = liste.createCapturer(nom, null) ?: return
        val s = usine.createVideoSource(false)
        aide = SurfaceTextureHelper.create("camera", egl.eglBaseContext)
        appareil.initialize(aide, context.applicationContext, s.capturerObserver)
        // En groupe chaque image part vers chacun : plus petite.
        if (groupe) appareil.startCapture(320, 240, 15) else appareil.startCapture(640, 480, 24)
        camera = appareil; source = s
        piste = usine.createVideoTrack("image", s)
        local = vue().apply { setMirror(true); setZOrderMediaOverlay(true); piste!!.addSink(this) }
    }

    /** Parler (ou se taire) : sans la piste, aucun paquet de son ne quitte le téléphone. */
    fun parler(actif: Boolean) {
        if (ferme) return
        parle = actif
        materiel.setMicrophoneMute(!actif)
        liens.values.forEach(::regler)
    }

    // Retirer la piste ne suffit pas (mesuré : des paquets de silence partaient encore). L'envoi est arrêté lui-même.
    private fun regler(lien: Lien) {
        val envoi = lien.voix ?: return
        envoi.setTrack(if (parle) voix else null, false)
        val reglages = envoi.parameters
        reglages.encodings.forEach { it.active = parle }
        envoi.parameters = reglages
    }

    private fun nouveau(qui: String): Lien {
        enlever(qui)
        val lien = Lien(qui)
        // Serveur d'adresses gratuit et sans compte. Le relais n'existe que dans les essais sur téléphones virtuels.
        val serveurs = mutableListOf(PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer())
        if (BuildConfig.RELAIS.isNotEmpty()) serveurs += PeerConnection.IceServer.builder(BuildConfig.RELAIS)
            .setUsername("essai").setPassword("essai").createIceServer()
        fun actuel() = !ferme && liens[qui] === lien
        lien.pc = usine.createPeerConnection(PeerConnection.RTCConfiguration(serveurs).apply { sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN },
            object : PeerConnection.Observer {
                override fun onConnectionChange(s: PeerConnection.PeerConnectionState) {
                    trace("lien $s")
                    ui.post { if (actuel()) { if (s == PeerConnection.PeerConnectionState.CONNECTED) { lien.relie = true; regler(lien) }; surEtat(qui, s) } }
                }
                override fun onIceGatheringChange(s: PeerConnection.IceGatheringState) {
                    trace("collecte $s")
                }
                override fun onTrack(t: RtpTransceiver) {
                    (t.receiver.track() as? VideoTrack)?.let { v -> ui.post {
                        if (!actuel()) return@post
                        val image = lien.image ?: if (groupe) vue().also { lien.image = it } else return@post
                        v.addSink(image); surEtat(qui, lien.pc.connectionState())
                    } }
                }
                override fun onSignalingChange(s: PeerConnection.SignalingState) {}
                override fun onIceConnectionChange(s: PeerConnection.IceConnectionState) { trace("glace $s") }
                override fun onIceCandidateError(e: IceCandidateErrorEvent) { trace("adresse refusée ${e.url} ${e.errorCode} ${e.errorText}") }
                override fun onIceConnectionReceivingChange(b: Boolean) {}
                override fun onIceCandidate(c: IceCandidate) { trace("trouvée ${c.sdp}") }
                override fun onIceCandidatesRemoved(c: Array<out IceCandidate>) {}
                override fun onAddStream(s: MediaStream) {}
                override fun onRemoveStream(s: MediaStream) {}
                override fun onDataChannel(d: DataChannel) {}
                override fun onRenegotiationNeeded() {}
            })!!
        liens[qui] = lien
        return lien
    }

    private fun brancher(lien: Lien) {
        lien.voix = lien.pc.addTrack(voix, listOf("appel"))
        regler(lien)
        piste?.let { lien.pc.addTrack(it, listOf("appel")) }
    }

    private open class Suite(val erreur: (String) -> Unit) : SdpObserver {
        override fun onCreateSuccess(d: SessionDescription) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(m: String) = erreur(m)
        override fun onSetFailure(m: String) = erreur(m)
    }

    private fun rate(lien: Lien, pourquoi: String = "") { if (BuildConfig.CLE_ESSAI) android.util.Log.i("essai-appel", "raté $pourquoi"); ui.post { if (!ferme && liens[lien.qui] === lien) surEtat(lien.qui, PeerConnection.PeerConnectionState.FAILED) } }

    /**
     * On envoie une seule fois, avec les adresses dedans. Partir trop tôt envoie un message sans aucune adresse, et
     * l'appel ne passe jamais (vu le 1er janvier). On attend donc une adresse joignable de l'extérieur, puis 2 s pour
     * les autres ; 12 s au plus.
     */
    private fun attendre(lien: Lien, tour: Int, fin: Int) {
        if (ferme || liens[lien.qui] !== lien || lien.pret == null) return
        val moitie = lien.pc.localDescription?.description.orEmpty()
        val complet = lien.pc.iceGatheringState() == PeerConnection.IceGatheringState.COMPLETE && "a=candidate" in moitie
        if (complet || tour >= fin) return livrer(lien)
        val dehors = "typ relay" in moitie || "typ srflx" in moitie
        ui.postDelayed({ attendre(lien, tour + 1, if (dehors) minOf(fin, tour + 4) else fin) }, 500)
    }

    private fun livrer(lien: Lien) {
        val pret = lien.pret ?: return
        lien.pret = null
        val moitie = lien.pc.localDescription.description
        trace("adresses " + Regex("typ (\\w+)").findAll(moitie).map { it.groupValues[1] }.groupingBy { it }.eachCount())
        moitie.lineSequence().filter { it.startsWith("a=candidate") || it.startsWith("a=setup") || it.startsWith("m=") }.forEach { trace(it) }
        pret(moitie)
    }

    /** Crée notre moitié, puis attend les adresses pour tout envoyer en un seul message. */
    private fun creer(lien: Lien, offre: Boolean, pret: (String) -> Unit) {
        val suite = object : Suite({ rate(lien, it) }) {
            override fun onCreateSuccess(d: SessionDescription) {
                ui.post {
                    if (ferme || liens[lien.qui] !== lien) return@post
                    lien.pret = pret
                    lien.pc.setLocalDescription(Suite { rate(lien, it) }, d)
                    attendre(lien, 0, 24)
                }
            }
        }
        if (offre) lien.pc.createOffer(suite, MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", (video || groupe).toString()))
        }) else lien.pc.createAnswer(suite, MediaConstraints())
    }

    fun appeler(qui: String, pret: (String) -> Unit) {
        val lien = nouveau(qui); lien.attendReponse = true
        brancher(lien); creer(lien, true, pret)
    }

    fun repondre(qui: String, offre: String, pret: (String) -> Unit) {
        val lien = nouveau(qui)
        lien.pc.setRemoteDescription(object : Suite({ rate(lien, it) }) {
            override fun onSetSuccess() { ui.post { if (!ferme && liens[qui] === lien) { brancher(lien); creer(lien, false, pret) } } }
        }, SessionDescription(SessionDescription.Type.OFFER, offre))
    }

    fun reponse(qui: String, sdp: String) {
        val lien = liens[qui]?.takeIf { it.attendReponse } ?: return
        lien.attendReponse = false
        lien.pc.setRemoteDescription(Suite { rate(lien, it) }, SessionDescription(SessionDescription.Type.ANSWER, sdp))
    }

    fun enlever(qui: String) {
        val lien = liens.remove(qui) ?: return
        lien.pc.dispose()
        lien.image?.release()
    }

    private fun trace(m: String) { if (BuildConfig.CLE_ESSAI) android.util.Log.i("essai-appel", m) }

    // Essais sur téléphones virtuels : nombre de paquets de son réellement partis.
    private fun compter() {
        if (ferme) return
        liens.values.forEach { lien ->
            lien.pc.getStats { r ->
                r.statsMap.values.filter { it.type == "outbound-rtp" && it.members["kind"] == "audio" }
                    .forEach { android.util.Log.i("essai-appel", "paquets-son=${it.members["packetsSent"]}") }
            }
        }
        ui.postDelayed(::compter, 1000)
    }

    fun fermer() {
        if (ferme) return
        ferme = true
        runCatching { camera?.stopCapture() }
        camera?.dispose()
        liens.keys.toList().forEach(::enlever)
        piste?.dispose(); source?.dispose(); voix.dispose(); micro.dispose(); aide?.dispose()
        local?.release()
        usine.dispose(); materiel.release(); egl.release()
        son.mode = AudioManager.MODE_NORMAL
    }
}
