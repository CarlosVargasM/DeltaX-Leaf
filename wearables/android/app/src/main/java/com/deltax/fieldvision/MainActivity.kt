package com.deltax.fieldvision
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.widget.*
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.meta.wearable.dat.core.Wearables
import com.meta.wearable.dat.core.selectors.AutoDeviceSelector
import com.meta.wearable.dat.core.session.DeviceSession
import com.meta.wearable.dat.core.session.DeviceSessionState
import com.meta.wearable.dat.core.types.Permission
import com.meta.wearable.dat.core.types.PermissionStatus
import com.meta.wearable.dat.camera.Camera
import com.meta.wearable.dat.camera.addCamera
import com.meta.wearable.dat.camera.types.PhotoData
import com.meta.wearable.dat.camera.types.StreamConfiguration
import com.meta.wearable.dat.camera.types.StreamState
import com.meta.wearable.dat.camera.types.VideoQuality
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.util.Locale

class MainActivity: ComponentActivity() {
 private lateinit var status: TextView
 private lateinit var answer: TextView
 private lateinit var question: EditText
 private lateinit var endpoint: EditText
 private lateinit var token: EditText
 private lateinit var territory: EditText
 private lateinit var country: Spinner
 private lateinit var preview: ImageView
 private var tts: TextToSpeech?=null
 private var voiceReady=false
 private var session: DeviceSession?=null
 private var camera: Camera?=null
 private var ready=false
 private var initialized=false
 private var task: Job?=null
 private var sessionWatch: Job?=null
 private var errorWatch: Job?=null
 private var streamWatch: Job?=null
 private val countries=arrayOf("PAN","SLV","PER","DOM")
 private val perms=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){ p ->
   if(p.values.all{it}) { Wearables.initialize(this).onSuccess { initialized=true; status.text="SDK inicializado. Conecta tus lentes." }.onFailure { e,_ -> status.text=e.description } }
   else status.text="Se requiere permiso Bluetooth."
 }
 private val camPerm=registerForActivityResult(Wearables.RequestPermissionContract()){ r ->
   if(r.getOrDefault(PermissionStatus.Denied)==PermissionStatus.Granted) startCamera() else status.text="Permiso de cámara denegado."
 }
 private val speech=registerForActivityResult(ActivityResultContracts.StartActivityForResult()){ r ->
   if(r.resultCode==Activity.RESULT_OK){val q=r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull();if(!q.isNullOrBlank()){question.setText(q);status.text="Pregunta recibida. Pulsa Capturar y responder."}}
 }
 private fun field(label:String, value:String="", secret:Boolean=false): EditText {
   val v=EditText(this);v.hint=label;v.setText(value);v.isSingleLine=true
   if(secret)v.inputType=129
   return v
 }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
   val sc=ScrollView(this);val col=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(22,22,22,22)}
   sc.addView(col);setContentView(sc)
   fun text(s:String):TextView=TextView(this).apply{text=s;textSize=16f;col.addView(this)}
   fun btn(s:String,fn:()->Unit){col.addView(Button(this).apply{text=s;setOnClickListener{fn()}})}
   text("DeltaX Field Vision · Panamá")
   status=text("Conecta tus lentes Meta. No se activa la cámara sin tu acción.")
   country=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,arrayOf("Panamá","El Salvador","Perú","República Dominicana"))};col.addView(country)
   territory=field("Territorio / cantón (opcional)");col.addView(territory)
   endpoint=field("URL HTTPS del servidor DeltaX /analyze");col.addView(endpoint)
   token=field("Token privado de prueba","",true);col.addView(token)
   btn("1 · Registrar lentes"){if(initialized) Wearables.startRegistration(this) else perms.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))}
   btn("2 · Habilitar cámara"){if(initialized)camPerm.launch(Permission.CAMERA)else status.text="Primero registra los lentes."}
   question=field("Pregunta","¿Qué árbol, cultivo o animal estoy mirando?");col.addView(question)
   btn("Preguntar por voz (reconocedor del teléfono)"){try{speech.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);putExtra(RecognizerIntent.EXTRA_LANGUAGE,"es-PA")})}catch(e:Exception){status.text="Reconocedor no disponible; escribe la pregunta."}}
   for(q in listOf("¿Qué tipo de árbol o cultivo es?","¿Qué estado presentan las hojas?","¿Qué ave o animal estoy mirando?"))btn(q){question.setText(q)}
   btn("3 · Capturar y responder"){capture()}
   btn("Detener cámara"){stopCamera();status.text="Cámara detenida."}
   preview=ImageView(this).apply{adjustViewBounds=true};col.addView(preview)
   answer=text("Sin análisis. Una respuesta visual no confirma especie ni enfermedad.")
   btn("Escuchar respuesta"){if(voiceReady)tts?.speak(answer.text.toString(),TextToSpeech.QUEUE_FLUSH,null,"repeat")}
   tts=TextToSpeech(this){s->if(s==TextToSpeech.SUCCESS){voiceReady=tts?.setLanguage(Locale("es","PA"))?.let{it>=0}==true}}
   perms.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
 }
 private fun startCamera(){
   if(session!=null)return
   Wearables.createSession(AutoDeviceSelector()).onSuccess { s ->
     session=s
     sessionWatch=lifecycleScope.launch { s.state.collect{state ->
       if(state==DeviceSessionState.STARTED && camera==null && session===s) attach(s)
       if(state==DeviceSessionState.STOPPED && session===s){stopCamera();status.text="Sesión terminada."}
     } }
     errorWatch=lifecycleScope.launch{s.errors.collect{e->ready=false;status.text=e.description}}
     s.start();status.text="Iniciando sesión."
   }.onFailure{e,_->status.text=e.description}
 }
 private fun attach(s:DeviceSession){
   s.addCamera(StreamConfiguration(videoQuality=VideoQuality.MEDIUM,frameRate=24)).onSuccess{c ->
     camera=c
     streamWatch=lifecycleScope.launch{c.stream.state.collect{state->ready=state==StreamState.STREAMING;status.text="Cámara: "+state.name}}
     c.stream.start().onFailure{e,_->status.text=e.description}
   }.onFailure{e,_->status.text=e.description}
 }
 private fun stopCamera(){
   ready=false;task?.cancel();task=null;streamWatch?.cancel();sessionWatch?.cancel();errorWatch?.cancel()
   val c=camera;camera=null;val s=session;session=null
   runCatching{c?.close()};runCatching{s?.stop()}
 }
 private fun capture(){
   val c=camera ?: run{status.text="No hay cámara conectada.";return}
   if(!ready||task?.isActive==true)return
   val u=endpoint.text.toString().trim();val k=token.text.toString();val q=question.text.toString().trim();val region=territory.text.toString();val iso=countries[country.selectedItemPosition]
   if(!u.startsWith("https://")||k.isBlank()||q.isBlank()){status.text="Configura servidor HTTPS, token y pregunta.";return}
   android.app.AlertDialog.Builder(this).setTitle("Analizar fotografía").setMessage("Se capturará una imagen de los lentes y se enviará al servidor configurado y al motor visual. Evita fotografiar personas sin autorización.").setNegativeButton("Cancelar",null).setPositiveButton("Analizar"){_,_->
     task=lifecycleScope.launch{try{
       status.text="Capturando imagen…"
       c.stream.capturePhoto().onSuccess{ photo ->
         val bitmap=withContext(Dispatchers.Default){when(photo){is PhotoData.Bitmap->photo.bitmap;is PhotoData.HEIC->{val b=photo.data.duplicate().apply{rewind()};val bytes=ByteArray(b.remaining());b.get(bytes);BitmapFactory.decodeByteArray(bytes,0,bytes.size)}}}?:error("No se pudo decodificar la imagen")
         preview.setImageBitmap(bitmap)
         status.text="Analizando…"
         val result=withContext(Dispatchers.IO){request(u,k,q,iso,region,bitmap)}
         answer.text=result;status.text="Interpretación visual recibida."
         if(voiceReady)tts?.speak(result,TextToSpeech.QUEUE_FLUSH,null,"field-answer")
       }.onFailure{e,_->status.text=e.description}
     }catch(e:CancellationException){throw e}catch(e:Exception){status.text="No analizado: "+(e.message?:"error")}}
   }.show()
 }
 private fun request(u:String,k:String,q:String,iso:String,region:String,b:Bitmap):String {
   val url=URL(u);require(url.protocol=="https"&&url.userInfo==null)
   val factor=minOf(1.0,1600.0/maxOf(b.width,b.height));val im=if(factor<1)Bitmap.createScaledBitmap(b,(b.width*factor).toInt().coerceAtLeast(1),(b.height*factor).toInt().coerceAtLeast(1),true)else b
   val bytes=ByteArrayOutputStream().apply{im.compress(Bitmap.CompressFormat.JPEG,85,this)}.toByteArray()
   if(im!==b)im.recycle()
   val body=JSONObject().put("country",iso).put("territory",region).put("question",q).put("jpeg",Base64.encodeToString(bytes,Base64.NO_WRAP)).toString()
   val con=url.openConnection() as HttpsURLConnection
   try{con.instanceFollowRedirects=false;con.requestMethod="POST";con.connectTimeout=15000;con.readTimeout=60000;con.doOutput=true;con.setRequestProperty("Authorization","Bearer "+k);con.setRequestProperty("Content-Type","application/json");con.outputStream.use{it.write(body.toByteArray(Charsets.UTF_8))};if(con.responseCode!=200)error("Servidor HTTP "+con.responseCode);return JSONObject(con.inputStream.bufferedReader().use{it.readText()}).getString("answer")}finally{con.disconnect()}
 }
 override fun onStop(){super.onStop();stopCamera()}
 override fun onDestroy(){stopCamera();tts?.shutdown();super.onDestroy()}
}
