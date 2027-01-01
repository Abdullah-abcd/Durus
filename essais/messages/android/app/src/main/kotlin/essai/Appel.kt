package fr.durus.essai.messages

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import org.webrtc.*
import org.webrtc.audio.JavaAudioDeviceModule

/**
 * Un appel à deux, directement de téléphone à téléphone (WebRTC : son et image chiffrés DTLS-SRTP).
 * L'offre et la réponse voyagent dans nos messages chiffrés et signés : l'empreinte des clés de l'appel
 * est donc celle de la bonne personne, le serveur ne peut pas se glisser au milieu.
 */
class Appel(context: Context, private val video: Boolean, private val surEtat: (PeerConnection.PeerConnectionState) -> Unit) {
    private val ui = Handler(Looper.getMainLooper())
    private val son = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val egl = EglBase.create()
    private val usine: PeerConnectionFactory
    private val pc: PeerConnection
    private val micro: AudioSource
    private var camera: CameraVideoCapturer? = null
    private var image: VideoSource? = null
    private var aide: SurfaceTextureHelper? = null
    private var pretLocal: ((String) -> Unit)? = null
    private var ferme = false

    val distant: SurfaceViewRenderer? = if (video) SurfaceViewRenderer(context).apply { init(egl.eglBaseContext, null) } else null
    val local: SurfaceViewRenderer? = if (video) SurfaceViewRenderer(context).apply {
        init(egl.eglBaseContext, null); setMirror(true); setZOrderMediaOverlay(true)
    } else null

    init {
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(context.applicationContext).createInitializationOptions())
        val module = JavaAudioDeviceModule.builder(context.applicationContext).createAudioDeviceModule()
        usine = PeerConnectionFactory.builder().setAudioDeviceModule(module)
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(egl.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(egl.eglBaseContext))
            .createPeerConnectionFactory()
        module.release()
        // Serveur d'adresses gratuit et sans compte. Le relais n'existe que dans les essais sur téléphones virtuels.
        val serveurs = mutableListOf(PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer())
        if (BuildConfig.RELAIS.isNotEmpty()) serveurs += PeerConnection.IceServer.builder(BuildConfig.RELAIS)
            .setUsername("essai").setPassword("essai").createIceServer()
        pc = usine.createPeerConnection(PeerConnection.RTCConfiguration(serveurs).apply { sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN },
            object : PeerConnection.Observer {
                override fun onConnectionChange(s: PeerConnection.PeerConnectionState) { ui.post { if (!ferme) surEtat(s) } }
                override fun onIceGatheringChange(s: PeerConnection.IceGatheringState) {
                    if (s == PeerConnection.IceGatheringState.COMPLETE) ui.post(::livrer)
                }
                override fun onTrack(t: RtpTransceiver) {
                    (t.receiver.track() as? VideoTrack)?.let { piste -> ui.post { if (!ferme) distant?.let(piste::addSink) } }
                }
                override fun onSignalingChange(s: PeerConnection.SignalingState) {}
                override fun onIceConnectionChange(s: PeerConnection.IceConnectionState) {}
                override fun onIceConnectionReceivingChange(b: Boolean) {}
                override fun onIceCandidate(c: IceCandidate) {}
                override fun onIceCandidatesRemoved(c: Array<out IceCandidate>) {}
                override fun onAddStream(s: MediaStream) {}
                override fun onRemoveStream(s: MediaStream) {}
                override fun onDataChannel(d: DataChannel) {}
                override fun onRenegotiationNeeded() {}
            })!!
        micro = usine.createAudioSource(MediaConstraints())
        son.mode = AudioManager.MODE_IN_COMMUNICATION
        @Suppress("DEPRECATION")
        son.isSpeakerphoneOn = video
    }

    private fun brancher(context: Context) {
        pc.addTrack(usine.createAudioTrack("son", micro), listOf("appel"))
        if (!video) return
        val liste = Camera2Enumerator(context)
        val nom = liste.deviceNames.firstOrNull(liste::isFrontFacing) ?: liste.deviceNames.firstOrNull() ?: return
        val appareil = liste.createCapturer(nom, null) ?: return
        val source = usine.createVideoSource(false)
        aide = SurfaceTextureHelper.create("camera", egl.eglBaseContext)
        appareil.initialize(aide, context.applicationContext, source.capturerObserver)
        appareil.startCapture(640, 480, 24)
        camera = appareil; image = source
        val piste = usine.createVideoTrack("image", source)
        local?.let(piste::addSink)
        pc.addTrack(piste, listOf("appel"))
    }

    private open class Suite(val erreur: () -> Unit) : SdpObserver {
        override fun onCreateSuccess(d: SessionDescription) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(m: String) = erreur()
        override fun onSetFailure(m: String) = erreur()
    }

    private fun rate() { ui.post { if (!ferme) surEtat(PeerConnection.PeerConnectionState.FAILED) } }

    private fun livrer() {
        val pret = pretLocal ?: return
        if (ferme) return
        pretLocal = null
        pret(pc.localDescription.description)
    }

    /** Crée notre moitié, puis attend les adresses (3 s au plus) pour tout envoyer en un seul message. */
    private fun creer(offre: Boolean, pret: (String) -> Unit) {
        val suite = object : Suite(::rate) {
            override fun onCreateSuccess(d: SessionDescription) {
                ui.post {
                    if (ferme) return@post
                    pretLocal = pret
                    pc.setLocalDescription(Suite(::rate), d)
                    ui.postDelayed(::livrer, 3000)
                }
            }
        }
        if (offre) pc.createOffer(suite, MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", video.toString()))
        }) else pc.createAnswer(suite, MediaConstraints())
    }

    fun appeler(context: Context, pret: (String) -> Unit) { brancher(context); creer(true, pret) }

    fun repondre(context: Context, offre: String, pret: (String) -> Unit) {
        pc.setRemoteDescription(object : Suite(::rate) {
            override fun onSetSuccess() { ui.post { if (!ferme) { brancher(context); creer(false, pret) } } }
        }, SessionDescription(SessionDescription.Type.OFFER, offre))
    }

    fun reponse(sdp: String) = pc.setRemoteDescription(Suite(::rate), SessionDescription(SessionDescription.Type.ANSWER, sdp))

    fun fermer() {
        if (ferme) return
        ferme = true
        runCatching { camera?.stopCapture() }
        camera?.dispose()
        pc.dispose()
        image?.dispose(); micro.dispose(); aide?.dispose()
        distant?.release(); local?.release()
        usine.dispose(); egl.release()
        son.mode = AudioManager.MODE_NORMAL
    }
}
