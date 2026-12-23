package com.qing.localai.companion

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.qing.localai.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicReference

@Serializable
data class CompanionReaction(
    val emotion: String = "neutral",
    val motion: String = "idle",
    val intensity: Float = 0.8f,
    val subtitle: String = "",
    val character: String = "Keqing",
    val dere: String = "",
    val speaking: Boolean = false,
    val showSubtitles: Boolean = true,
    val hasModel: Boolean = false,
    val modelExt: String = "",
    val ts: Long = System.currentTimeMillis(),
)

/**
 * Extracts AI JSON tool calls (`<companion_tool>{"emotion":"blush","motion":"shy"}</companion_tool>`)
 * so the Companion 3D VTuber stage reacts live while keeping chat text & subtitles clean.
 */
object CompanionToolParser {
    private val json = Json { ignoreUnknownKeys = true }
    private val tagRegex = Regex("""<companion_tool>\s*(\{.*?\})\s*</companion_tool>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val fenceRegex = Regex("""```companion_tool\s*(\{.*?\})\s*```""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    val toolSystemPrompt: String =
        "\n\n[Companion Avatar Tool] You are connected to a live 3D/VTuber avatar server. " +
            "At the very start of each reply, emit ONE JSON tool call inside <companion_tool>...</companion_tool> to express your emotion: " +
            """<companion_tool>{"emotion":"happy|blush|angry|sad|surprised|smug|thinking|neutral","motion":"idle|bounce|wave|shy|nod|sparkle","intensity":0.8}</companion_tool>""" +
            " Then write your natural reply right after it."

    fun extract(rawText: String): Pair<String, CompanionReaction?> {
        val match = tagRegex.find(rawText) ?: fenceRegex.find(rawText) ?: return rawText to null
        val jsonPayload = match.groupValues[1]
        val parsed = runCatching {
            val obj = json.parseToJsonElement(jsonPayload).jsonObject
            CompanionReaction(
                emotion = obj["emotion"]?.jsonPrimitive?.contentOrNull?.lowercase()?.ifBlank { "neutral" } ?: "neutral",
                motion = obj["motion"]?.jsonPrimitive?.contentOrNull?.lowercase()?.ifBlank { "idle" } ?: "idle",
                intensity = (obj["intensity"]?.jsonPrimitive?.floatOrNull ?: 0.8f).coerceIn(0f, 1f),
                ts = System.currentTimeMillis(),
            )
        }.getOrNull()
        val cleaned = rawText
            .replace(tagRegex, "")
            .replace(fenceRegex, "")
            .trim()
        return cleaned to parsed
    }
}

/**
 * Embedded VTuber / 3D Companion HTTP Server for OBS Browser Source & in-app WebView.
 * Supports VRM, GLB/GLTF, and PMX 3D models + JSON POST /api/react tool calling + live subtitles.
 */
class CompanionServer(
    private val appContext: Context,
    private val scope: CoroutineScope,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val currentState = AtomicReference(CompanionReaction())
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    var port: Int = 8765
        private set

    @Volatile
    var modelFile: File? = null

    private val fallbackSpriteBytes: ByteArray by lazy {
        runCatching {
            val bmp = BitmapFactory.decodeResource(appContext.resources, R.drawable.qinai_sprite)
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }.getOrDefault(ByteArray(0))
    }

    fun getReaction(): CompanionReaction = currentState.get()

    fun updateReaction(
        emotion: String? = null,
        motion: String? = null,
        intensity: Float? = null,
        subtitle: String? = null,
        character: String? = null,
        dere: String? = null,
        speaking: Boolean? = null,
        showSubtitles: Boolean? = null,
    ) {
        val prev = currentState.get()
        val file = modelFile?.takeIf { it.exists() }
        currentState.set(
            prev.copy(
                emotion = emotion ?: prev.emotion,
                motion = motion ?: prev.motion,
                intensity = intensity ?: prev.intensity,
                subtitle = subtitle ?: prev.subtitle,
                character = character ?: prev.character,
                dere = dere ?: prev.dere,
                speaking = speaking ?: prev.speaking,
                showSubtitles = showSubtitles ?: prev.showSubtitles,
                hasModel = file != null,
                modelExt = file?.extension?.lowercase().orEmpty(),
                ts = System.currentTimeMillis(),
            ),
        )
    }

    fun start(listenPort: Int = 8765): Result<Int> {
        if (isRunning && port == listenPort) return Result.success(port)
        stop()
        return runCatching {
            val ss = ServerSocket(listenPort)
            serverSocket = ss
            port = ss.localPort
            isRunning = true
            acceptJob = scope.launch(Dispatchers.IO) {
                while (isActive && !ss.isClosed) {
                    val client = runCatching { ss.accept() }.getOrNull() ?: break
                    launch(Dispatchers.IO) { handleClient(client) }
                }
            }
            port
        }
    }

    fun stop() {
        isRunning = false
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    fun getLocalIpAddress(): String {
        return runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                ?.hostAddress
        }.getOrNull() ?: "127.0.0.1"
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 10000
            val input = BufferedInputStream(sock.getInputStream())
            val output = sock.getOutputStream()

            val headerText = readHeaders(input) ?: return
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull()?.split(" ") ?: return
            if (requestLine.size < 2) return
            val method = requestLine[0].uppercase()
            val fullPath = requestLine[1]
            val path = fullPath.substringBefore('?')

            val contentLength = lines.drop(1)
                .firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
                ?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0

            if (method == "OPTIONS") {
                writeResponse(output, 204, "text/plain", ByteArray(0))
                return
            }

            when {
                method == "GET" && (path == "/" || path == "/obs") -> {
                    val html = buildStageHtml().toByteArray(Charsets.UTF_8)
                    writeResponse(output, 200, "text/html; charset=utf-8", html)
                }
                method == "GET" && path == "/api/state" -> {
                    val payload = json.encodeToString(currentState.get()).toByteArray(Charsets.UTF_8)
                    writeResponse(output, 200, "application/json; charset=utf-8", payload)
                }
                method == "POST" && path == "/api/react" -> {
                    val bodyBytes = if (contentLength in 1..65536) {
                        ByteArray(contentLength).also { buf ->
                            var read = 0
                            while (read < contentLength) {
                                val n = input.read(buf, read, contentLength - read)
                                if (n <= 0) break
                                read += n
                            }
                        }
                    } else {
                        ByteArray(0)
                    }
                    val bodyStr = bodyBytes.toString(Charsets.UTF_8)
                    val ok = runCatching {
                        val obj = json.parseToJsonElement(bodyStr).jsonObject
                        updateReaction(
                            emotion = obj["emotion"]?.jsonPrimitive?.contentOrNull,
                            motion = obj["motion"]?.jsonPrimitive?.contentOrNull,
                            intensity = obj["intensity"]?.jsonPrimitive?.floatOrNull,
                            subtitle = obj["subtitle"]?.jsonPrimitive?.contentOrNull,
                            character = obj["character"]?.jsonPrimitive?.contentOrNull,
                            speaking = obj["speaking"]?.jsonPrimitive?.booleanOrNull,
                            showSubtitles = obj["showSubtitles"]?.jsonPrimitive?.booleanOrNull,
                        )
                        true
                    }.getOrDefault(false)
                    val resp = json.encodeToString(currentState.get()).toByteArray(Charsets.UTF_8)
                    writeResponse(output, if (ok) 200 else 400, "application/json; charset=utf-8", resp)
                }
                method == "GET" && path == "/sprite.png" -> {
                    writeResponse(output, 200, "image/png", fallbackSpriteBytes)
                }
                method == "GET" && path == "/model" -> {
                    val file = modelFile?.takeIf { it.exists() }
                    if (file == null) {
                        writeResponse(output, 404, "text/plain", "No 3D model loaded".toByteArray())
                    } else {
                        val mime = when (file.extension.lowercase()) {
                            "vrm", "glb" -> "model/gltf-binary"
                            "gltf" -> "model/gltf+json"
                            else -> "application/octet-stream"
                        }
                        writeFileResponse(output, 200, mime, file)
                    }
                }
                else -> {
                    writeResponse(output, 404, "text/plain", "Not Found".toByteArray())
                }
            }
        }
    }

    private fun readHeaders(input: BufferedInputStream): String? {
        val baos = ByteArrayOutputStream()
        var matched = 0
        while (baos.size() < 16384) {
            val b = input.read()
            if (b < 0) return null
            baos.write(b)
            matched = when {
                matched == 0 && b == '\r'.code -> 1
                matched == 1 && b == '\n'.code -> 2
                matched == 2 && b == '\r'.code -> 3
                matched == 3 && b == '\n'.code -> 4
                else -> 0
            }
            if (matched == 4) break
        }
        return baos.toString("UTF-8")
    }

    private fun writeResponse(out: OutputStream, code: Int, contentType: String, body: ByteArray) {
        val status = when (code) {
            200 -> "200 OK"
            204 -> "204 No Content"
            400 -> "400 Bad Request"
            else -> "404 Not Found"
        }
        val headers = buildString {
            append("HTTP/1.1 ").append(status).append("\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(body.size).append("\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type\r\n")
            append("Cache-Control: no-cache\r\n")
            append("Connection: close\r\n\r\n")
        }
        out.write(headers.toByteArray(Charsets.UTF_8))
        if (body.isNotEmpty()) out.write(body)
        out.flush()
    }

    private fun writeFileResponse(out: OutputStream, code: Int, contentType: String, file: File) {
        val headers = buildString {
            append("HTTP/1.1 ").append(code).append(" OK\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(file.length()).append("\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Cache-Control: no-cache\r\n")
            append("Connection: close\r\n\r\n")
        }
        out.write(headers.toByteArray(Charsets.UTF_8))
        file.inputStream().use { it.copyTo(out, 64 * 1024) }
        out.flush()
    }

    private fun buildStageHtml(): String = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>QinAi Companion Stage (OBS Ready)</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  html, body { width: 100%; height: 100%; overflow: hidden; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; }
  body { background: radial-gradient(circle at 50% 30%, #261e45 0%, #0d0b17 75%); color: #f4f1ff; }
  body.transparent { background: transparent !important; }
  #stage { position: relative; width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; }
  #canvas3d { position: absolute; inset: 0; width: 100%; height: 100%; display: none; }
  #fallbackWrap { display: flex; flex-direction: column; align-items: center; justify-content: center; transition: transform 0.25s ease; }
  #sprite { width: 220px; height: 220px; image-rendering: pixelated; filter: drop-shadow(0 12px 24px rgba(185,166,247,0.35)); animation: idleBob 2.2s ease-in-out infinite; }
  #badge { position: absolute; top: 14px; left: 14px; background: rgba(20,17,34,0.72); border: 1px solid rgba(185,166,247,0.4); backdrop-filter: blur(12px); padding: 6px 12px; border-radius: 999px; font-size: 12px; color: #e2dbff; display: flex; gap: 8px; align-items: center; }
  body.obs #badge { display: none; }
  #emoBubble { margin-bottom: 10px; font-size: 28px; min-height: 36px; transition: transform 0.2s ease; }
  #subtitleWrap { position: absolute; bottom: 20px; left: 50%; transform: translateX(-50%); max-width: 90%; width: 680px; text-align: center; pointer-events: none; transition: opacity 0.25s ease; }
  #subtitleBox { display: inline-block; background: rgba(14,12,24,0.82); border: 1px solid rgba(185,166,247,0.45); backdrop-filter: blur(14px); border-radius: 18px; padding: 12px 20px; box-shadow: 0 8px 30px rgba(0,0,0,0.4); }
  #charName { font-size: 12px; font-weight: 700; letter-spacing: 0.06em; text-transform: uppercase; color: #b9a6f7; margin-bottom: 4px; }
  #subtitleText { font-size: 18px; line-height: 1.45; color: #ffffff; text-shadow: 0 1px 4px rgba(0,0,0,0.6); }
  .motion-bounce #sprite { animation: bounceAnim 0.45s ease-in-out infinite; }
  .motion-shy #sprite { animation: shyAnim 0.6s ease-in-out infinite; }
  .motion-wave #sprite { animation: waveAnim 0.55s ease-in-out infinite; }
  @keyframes idleBob { 0%,100% { transform: translateY(0px); } 50% { transform: translateY(-9px); } }
  @keyframes bounceAnim { 0%,100% { transform: translateY(0px) scale(1); } 50% { transform: translateY(-18px) scale(1.06); } }
  @keyframes shyAnim { 0%,100% { transform: rotate(-3deg) translateY(0); } 50% { transform: rotate(3deg) translateY(-4px); } }
  @keyframes waveAnim { 0%,100% { transform: rotate(-6deg) scale(1.03); } 50% { transform: rotate(6deg) scale(1.03); } }
</style>
</head>
<body>
<div id="stage">
  <canvas id="canvas3d"></canvas>
  <div id="badge"><span id="dot" style="width:8px;height:8px;border-radius:50%;background:#5cb885;display:inline-block;"></span><span id="statusText">Companion Live · Neutral</span></div>
  <div id="fallbackWrap">
    <div id="emoBubble">✨</div>
    <img id="sprite" src="/sprite.png" alt="Companion" />
  </div>
  <div id="subtitleWrap" style="opacity:0;">
    <div id="subtitleBox">
      <div id="charName">Keqing</div>
      <div id="subtitleText"></div>
    </div>
  </div>
</div>

<script type="module">
const params = new URLSearchParams(location.search);
if (params.get('bg') === 'transparent') document.body.classList.add('transparent');
if (params.get('obs') === '1') document.body.classList.add('obs');

const EMO_MAP = {
  happy: '😊 ✨', blush: '😳 💗', angry: '💢 😤', sad: '💧 🥺',
  surprised: '❗ 😮', smug: '😏 ✨', thinking: '💭 🤔', neutral: '✨'
};

let currentVrm = null;
let loadedModelKey = '';
let currentEmotion = 'neutral';
let currentMotion = 'idle';
let renderer, scene, camera, mixer, clock;

async function tryLoad3DModel(ext) {
  const key = ext + ':' + Date.now();
  if (loadedModelKey.startsWith(ext + ':')) return;
  loadedModelKey = key;
  try {
    const THREE = await import('https://esm.sh/three@0.170.0');
    const { GLTFLoader } = await import('https://esm.sh/three@0.170.0/examples/jsm/loaders/GLTFLoader.js');
    const canvas = document.getElementById('canvas3d');
    canvas.style.display = 'block';
    document.getElementById('fallbackWrap').style.display = 'none';

    renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    renderer.setSize(window.innerWidth, window.innerHeight);

    scene = new THREE.Scene();
    camera = new THREE.PerspectiveCamera(32, window.innerWidth / window.innerHeight, 0.1, 100);
    camera.position.set(0, 1.35, 2.6);

    const light = new THREE.DirectionalLight(0xffffff, 1.6);
    light.position.set(1, 2, 2);
    scene.add(light);
    scene.add(new THREE.AmbientLight(0xd8d0ff, 1.0));
    clock = new THREE.Clock();

    const loader = new GLTFLoader();
    if (ext === 'vrm') {
      const { VRMLoaderPlugin } = await import('https://esm.sh/@pixiv/three-vrm@3.3.3');
      loader.register((parser) => new VRMLoaderPlugin(parser));
      const gltf = await loader.loadAsync('/model');
      currentVrm = gltf.userData.vrm;
      scene.add(currentVrm.scene);
      currentVrm.scene.rotation.y = Math.PI;
    } else if (ext === 'pmx') {
      const { MMDLoader } = await import('https://esm.sh/three@0.170.0/examples/jsm/loaders/MMDLoader.js');
      const mmdLoader = new MMDLoader();
      const mesh = await mmdLoader.loadAsync('/model');
      mesh.scale.setScalar(0.085);
      scene.add(mesh);
    } else {
      const gltf = await loader.loadAsync('/model');
      scene.add(gltf.scene);
      if (gltf.animations && gltf.animations.length) {
        mixer = new THREE.AnimationMixer(gltf.scene);
        mixer.clipAction(gltf.animations[0]).play();
      }
    }

    window.addEventListener('resize', () => {
      camera.aspect = window.innerWidth / window.innerHeight;
      camera.updateProjectionMatrix();
      renderer.setSize(window.innerWidth, window.innerHeight);
    });

    function animate() {
      requestAnimationFrame(animate);
      const dt = clock.getDelta();
      if (mixer) mixer.update(dt);
      if (currentVrm) {
        currentVrm.update(dt);
        const t = clock.elapsedTime;
        const bob = currentMotion === 'bounce' ? Math.abs(Math.sin(t * 7)) * 0.08 : Math.sin(t * 2) * 0.015;
        currentVrm.scene.position.y = bob;
        if (currentVrm.expressionManager) {
          ['happy','angry','sad','relaxed','surprised'].forEach(e => currentVrm.expressionManager.setValue(e, 0));
          const map = { happy:'happy', blush:'relaxed', angry:'angry', sad:'sad', surprised:'surprised', smug:'happy' };
          if (map[currentEmotion]) currentVrm.expressionManager.setValue(map[currentEmotion], 0.85);
        }
      }
      renderer.render(scene, camera);
    }
    animate();
  } catch (e) {
    // Graceful offline fallback to expressive sprite stage
    document.getElementById('canvas3d').style.display = 'none';
    document.getElementById('fallbackWrap').style.display = 'flex';
  }
}

async function poll() {
  try {
    const res = await fetch('/api/state');
    const st = await res.json();
    currentEmotion = st.emotion || 'neutral';
    currentMotion = st.motion || 'idle';
    document.getElementById('statusText').textContent = (st.character || 'QinAi') + ' · ' + currentEmotion;
    document.getElementById('emoBubble').textContent = EMO_MAP[currentEmotion] || '✨';
    const stage = document.getElementById('stage');
    stage.className = 'motion-' + currentMotion;

    const subWrap = document.getElementById('subtitleWrap');
    if (st.showSubtitles && st.subtitle && st.subtitle.trim().length > 0) {
      document.getElementById('charName').textContent = st.character + (st.dere ? ' · ' + st.dere : '');
      document.getElementById('subtitleText').textContent = st.subtitle;
      subWrap.style.opacity = '1';
    } else {
      subWrap.style.opacity = '0';
    }
    if (st.hasModel && st.modelExt) {
      tryLoad3DModel(st.modelExt);
    }
  } catch (_) {}
}
setInterval(poll, 280);
poll();
</script>
</body>
</html>
""".trimIndent()
}
