package br.com.meudieta

import android.os.Bundle
import android.content.SharedPreferences
import android.net.Uri
import android.os.SystemClock
import android.widget.VideoView
import android.widget.MediaController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.horizontalScroll
import kotlinx.coroutines.delay
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  val prefs = getSharedPreferences("diario", MODE_PRIVATE)
  setContent {
   MaterialTheme(colorScheme = lightColorScheme(primary=Color(0xFF92536D), secondary=Color(0xFF9D4770), background=Color(0xFFFFEAF3), surface=Color(0xFFFFEAF3), surfaceVariant=Color(0xFFF9D5E5), primaryContainer=Color(0xFFF8C6DD), secondaryContainer=Color(0xFFF6D4E4), onSurface=Color(0xFF65344C), onSurfaceVariant=Color(0xFF75405A), outline=Color(0xFFB87998))) {
    var day by remember { mutableStateOf(LocalDate.now()) }
    var entries by remember { mutableStateOf(prefs.getString("food", "[]") ?: "[]") }
    var water by remember { mutableIntStateOf(prefs.getInt("water-"+day,0)) }
    var meal by remember { mutableStateOf("Café da manhã") }
    var food by remember { mutableStateOf("") }
    var grams by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var imported by remember { mutableStateOf("") }
    var importMessage by remember { mutableStateOf("") }
    val instruction = "Analise a foto da refeição. Estime alimentos, porções em gramas e calorias por porção. Retorne somente um array JSON com objetos contendo food (nome em português), grams (número) e kcal (número). Não invente precisão; são estimativas."
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
     if(uri != null) {
      val send = Intent(Intent.ACTION_SEND).apply {
       type = "image/*"
       putExtra(Intent.EXTRA_STREAM, uri)
       putExtra(Intent.EXTRA_TEXT, instruction)
       clipData = ClipData.newUri(contentResolver, "Refeição", uri)
       addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      startActivity(Intent.createChooser(send, "Compartilhar com ChatGPT"))
     }
    }
    var tab by remember { mutableIntStateOf(0) }
    var plan by remember { mutableStateOf(prefs.getString("plan-"+day,"") ?: "") }
    var mealTimes by remember(day) { mutableStateOf(prefs.getString("meal-times-"+day,"") ?: "") }
    var confirmTemplate by remember { mutableStateOf(false) }
    val shakeTemplate = "Café da manhã: café com leite, pão com ovo e fruta.\nAlmoço: arroz, feijão, legumes, salada e uma fonte de proteína.\nLanche: iogurte grego e fruta, ou outra opção nutritiva.\nJantar: refeição completa e variada.\nShake Herbalife: opcional, conforme o rótulo e orientação nutricional, sem substituir automaticamente refeições. Registre a preparação e a porção no diário."
    var weight by remember { mutableStateOf("") }
    var weights by remember { mutableStateOf(prefs.getString("weights","") ?: "") }
    val catalog = mapOf("arroz cozido" to 128, "feijão carioca cozido" to 76, "ovo cozido" to 146, "banana prata" to 98, "frango grelhado" to 159, "pão francês" to 300, "maçã" to 56)
    val array = JSONArray(entries)
    val daily = (0 until array.length()).map { array.getJSONObject(it) }.filter { it.optString("day")==day.toString() }
    val total = daily.sumOf { it.optDouble("kcal",0.0) }
    Surface(Modifier.fillMaxSize()) {
     Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
      Text("Meu Dieta", style=MaterialTheme.typography.headlineMedium, color=MaterialTheme.colorScheme.primary)
      Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) {
       TextButton(onClick={day=day.minusDays(1); water=prefs.getInt("water-"+day,0); plan=prefs.getString("plan-"+day,"") ?: ""}) { Text("‹") }
       Text(day.toString(), modifier=Modifier.padding(top=12.dp))
       TextButton(onClick={day=day.plusDays(1); water=prefs.getInt("water-"+day,0); plan=prefs.getString("plan-"+day,"") ?: ""}) { Text("›") }
      }
      Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("Diário","Plano","Evolução","Treinos","Saúde").forEachIndexed { i,t -> TextButton(onClick={tab=i}) { Text(t, color=if(tab==i) MaterialTheme.colorScheme.primary else Color(0xFF9D4770)) } } }
      Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(10.dp)) {
       if(tab==0) {
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("Energia registrada"); Text("%.0f kcal".format(total),style=MaterialTheme.typography.headlineLarge); Text("Estimativas, não metas de consumo.") } }
        Text("Água: ${water} ml")
        Row { Button(onClick={water+=250;prefs.edit().putInt("water-"+day,water).apply()}) { Text("+ 250 ml") }; TextButton(onClick={water=(water-250).coerceAtLeast(0);prefs.edit().putInt("water-"+day,water).apply()}) { Text("Desfazer 250 ml") } }
        Text("Registrar refeição",style=MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
         Column(Modifier.padding(12.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
          Text("♡ Analisar foto com ChatGPT",style=MaterialTheme.typography.titleMedium)
          Text("Fotografe com a câmera do celular e selecione a foto abaixo. Compartilhe com ChatGPT e envie a instrução.")
          Button(onClick={picker.launch("image/*")}) { Text("Selecionar e compartilhar foto") }
          TextButton(onClick={
           (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Instrução",instruction))
           importMessage="Instrução copiada. Cole no ChatGPT junto com a foto."
          }) { Text("Copiar instrução para ChatGPT") }
          OutlinedTextField(imported,{imported=it;importMessage=""},label={Text("Cole aqui o JSON da análise")},modifier=Modifier.fillMaxWidth(),minLines=3)
          val parsed = remember(imported) {
           runCatching {
            val raw=imported.trim()
            val start=raw.indexOf('['); val end=raw.lastIndexOf(']')
            require(start>=0 && end>=start)
            val arr=JSONArray(raw.substring(start,end+1))
            require(arr.length() in 1..50)
            (0 until arr.length()).map { i ->
             val obj=arr.getJSONObject(i)
             val name=obj.getString("food").trim()
             val g=obj.getDouble("grams");val k=obj.getDouble("kcal")
             require(name.isNotBlank() && g.isFinite() && g>0 && k.isFinite() && k>=0)
             Triple(name,g,k)
            }
           }.getOrNull()
          }
          parsed?.forEach { (n,g,k) -> Text("$n • $g g • $k kcal") }
          if(parsed!=null) Text("Total estimado: %.0f kcal".format(parsed.sumOf { it.third }))
          Text("Revise os valores no JSON antes de confirmar. A refeição será registrada na categoria selecionada abaixo.")
          Button(enabled=parsed!=null,onClick={
           val updated=JSONArray(entries)
           parsed?.forEach { (n,g,k) -> updated.put(JSONObject().put("id",java.util.UUID.randomUUID().toString()).put("day",day.toString()).put("meal",meal).put("food",n).put("grams",g.toString()).put("kcal",k)) }
           entries=updated.toString();prefs.edit().putString("food",entries).apply()
           imported="";importMessage="Refeição importada."
          }) { Text("Confirmar e importar em "+meal) }
          if(importMessage.isNotBlank()) Text(importMessage)
         }
        }
        listOf("Café da manhã","Almoço","Lanche","Jantar").forEach { m -> Row { RadioButton(selected=meal==m,onClick={meal=m}); Text(m,Modifier.padding(top=12.dp)) } }
        OutlinedTextField(food,{food=it},label={Text("Alimento")},modifier=Modifier.fillMaxWidth())
        catalog.keys.filter { food.isNotBlank() && it.contains(food,ignoreCase=true) }.take(4).forEach { name -> TextButton(onClick={food=name}) { Text(name) } }
        OutlinedTextField(grams,{grams=it},label={Text("Quantidade em gramas")},modifier=Modifier.fillMaxWidth())
        val estimate = catalog[food.trim().lowercase()]?.let { n -> grams.replace(',','.').toDoubleOrNull()?.takeIf { it.isFinite() && it>0 }?.let { it*n/100 } }
        if(estimate!=null) TextButton(onClick={kcal="%.1f".format(java.util.Locale.US,estimate)}) { Text("Usar estimativa: %.0f kcal".format(estimate)) }
        OutlinedTextField(kcal,{kcal=it},label={Text("Calorias da porção (kcal)")},modifier=Modifier.fillMaxWidth())
        val value=kcal.replace(',','.').toDoubleOrNull()
        Button(enabled=food.isNotBlank() && value!=null && value.isFinite() && value>=0,onClick={
         val updated=JSONArray(entries).put(JSONObject().put("id",java.util.UUID.randomUUID().toString()).put("day",day.toString()).put("meal",meal).put("food",food).put("grams",grams).put("kcal",value!!))
         entries=updated.toString();prefs.edit().putString("food",entries).apply();food="";grams="";kcal=""
        }) { Text("Salvar refeição") }
        daily.forEach { item -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text(item.getString("meal")); Text(item.getString("food")+" • "+item.optDouble("kcal")+" kcal"); TextButton(onClick={val next=JSONArray(); for(i in 0 until array.length()) { val obj=array.getJSONObject(i);if(obj.optString("id")!=item.optString("id")) next.put(obj) };entries=next.toString();prefs.edit().putString("food",entries).apply()}) { Text("Excluir") } } } }
       } else if(tab==1) {
        Text("Meu planejamento alimentar",style=MaterialTheme.typography.titleLarge)
        Text("Cadastre refeições equilibradas ou o cardápio orientado pelo nutricionista.")
        Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
         Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
          Text("Rotina com shake ♡",style=MaterialTheme.typography.titleMedium)
          Text("Modelo editável com refeições completas e shake opcional.")
          Button(onClick={ if(plan.isBlank()){plan=shakeTemplate;prefs.edit().putString("plan-"+day,plan).apply()} else confirmTemplate=true }) { Text("Usar modelo neste dia") }
         }
        }
        if(confirmTemplate) {
         AlertDialog(onDismissRequest={confirmTemplate=false}, title={Text("Substituir cardápio?")}, text={Text("O planejamento existente deste dia será substituído.")}, confirmButton={TextButton(onClick={plan=shakeTemplate;prefs.edit().putString("plan-"+day,plan).apply();confirmTemplate=false}) { Text("Substituir") }}, dismissButton={TextButton(onClick={confirmTemplate=false}){Text("Cancelar")}})
        }
        OutlinedTextField(plan,{plan=it;prefs.edit().putString("plan-"+day,it).apply()},label={Text("Cardápio do dia")},minLines=6,modifier=Modifier.fillMaxWidth())
        Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant)) {
         Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
          Text("Horários das refeições",style=MaterialTheme.typography.titleMedium)
          Text("Anote os horários reais, inclusive se comer fora do planejamento. Não é necessário esperar um horário para comer se tiver fome.")
          OutlinedTextField(mealTimes,{mealTimes=it;prefs.edit().putString("meal-times-"+day,it).apply()},label={Text("Horários e observações")},placeholder={Text("Ex.: café da manhã 08:00")},minLines=3,modifier=Modifier.fillMaxWidth())
          Button(onClick={
           val time=java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
           mealTimes=if(mealTimes.isBlank()) time else mealTimes+"\n"+time
           prefs.edit().putString("meal-times-"+day,mealTimes).apply()
          }) { Text("Anotar horário atual") }
         }
        }
       } else if(tab==2) {
        Text("Histórico de peso (opcional)")
        OutlinedTextField(weight,{weight=it},label={Text("Peso em kg")})
        val w=weight.replace(',','.').toDoubleOrNull()
        Button(enabled=w!=null && w.isFinite() && w>0,onClick={weights=weights+day.toString()+" • "+w+" kg\n";prefs.edit().putString("weights",weights).apply();weight=""}) { Text("Registrar") }
        Text(weights)
       } else if(tab==3) {
        key(day) { ExerciseDiary(prefs, day) }
       } else {
        key(day) { NutritionHealthPanel(day,daily) }
       }
      }
     }
    }
   }
  }
 }
}

private fun formatWorkoutTime(seconds: Long): String =
    "%02d:%02d:%02d".format(java.util.Locale.ROOT, seconds / 3600, (seconds % 3600) / 60, seconds % 60)

@Composable
private fun ExerciseDiary(prefs: SharedPreferences, day: LocalDate) {
    val context = LocalContext.current
    val types = listOf("Treino Solange Frazão", "Bicicleta ergométrica", "Outro exercício")
    val timerDate = LocalDate.now()
    val today = day == timerDate
    val timerKey = "exercise-timer-"+day
    val entriesKey = "exercise-history"
    var records by remember { mutableStateOf(prefs.getString(entriesKey,"[]") ?: "[]") }
    var activity by remember { mutableStateOf(prefs.getString(timerKey+"-type",types.first()) ?: types.first()) }
    var intensity by rememberSaveable { mutableStateOf("Confortável") }
    var minutes by rememberSaveable { mutableStateOf("") }
    var accumulated by remember { mutableLongStateOf(prefs.getLong(timerKey+"-seconds",0)) }
    var started by remember { mutableLongStateOf(prefs.getLong(timerKey+"-start",0)) }
    var currentTime by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var feedback by remember { mutableStateOf("") }
    var videoUri by remember { mutableStateOf(prefs.getString("exercise-video",null)) }
    var showVideo by rememberSaveable { mutableStateOf(false) }
    val openVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri != null) {
            val permission = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if(permission.isSuccess) {
                videoUri=uri.toString()
                prefs.edit().putString("exercise-video",videoUri).apply()
                showVideo=true
                feedback=""
            } else feedback="Não foi possível manter acesso ao vídeo. Escolha um arquivo local compatível."
        }
    }
    LaunchedEffect(started) {
        if(started>0 && SystemClock.elapsedRealtime()<started) {
            started=0
            prefs.edit().putLong(timerKey+"-start",0).apply()
            feedback="Cronômetro interrompido após reinício do aparelho."
        }
        while(started>0) {
            currentTime=SystemClock.elapsedRealtime()
            delay(500)
        }
    }
    val elapsed = accumulated + if(started>0) ((currentTime-started)/1000).coerceAtLeast(0) else 0
    val saveRecord: (Long) -> Unit = { seconds ->
        val updated=JSONArray(records).put(JSONObject()
            .put("id",java.util.UUID.randomUUID().toString()).put("day",day.toString())
            .put("activity",activity).put("seconds",seconds).put("intensity",intensity))
        records=updated.toString()
        prefs.edit().putString(entriesKey,records).apply()
        feedback="Atividade registrada."
    }
    val all = remember(records) {
        val array=JSONArray(records)
        (0 until array.length()).map { array.getJSONObject(it) }
    }
    val daily=all.filter { it.optString("day")==day.toString() }
    Text("Meus treinos ♡",style=MaterialTheme.typography.titleLarge)
    Card(Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Meu vídeo de treino",style=MaterialTheme.typography.titleMedium)
            Text("Selecione seu vídeo pessoal para assistir no próprio aplicativo.")
            OutlinedButton(onClick={openVideo.launch(arrayOf("video/*"))}) { Text(if(videoUri==null) "Escolher vídeo" else "Trocar vídeo") }
            if(videoUri!=null) {
                TextButton(onClick={showVideo=!showVideo}) { Text(if(showVideo) "Fechar vídeo" else "Abrir vídeo") }
                if(showVideo) key(videoUri) { LocalWorkoutVideo(Uri.parse(videoUri!!)) }
            }
        }
    }
    Text("Atividade",style=MaterialTheme.typography.titleMedium)
    types.forEach { type ->
        Row(Modifier.fillMaxWidth()) {
            RadioButton(selected=activity==type,enabled=started==0L && accumulated==0L,onClick={
                activity=type
                prefs.edit().putString(timerKey+"-type",type).apply()
            })
            Text(type,Modifier.padding(top=12.dp))
        }
    }
    Text("Como foi o esforço?")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf("Leve","Confortável","Intenso").forEach { level ->
            FilterChip(selected=intensity==level,onClick={intensity=level},label={Text(level)})
        }
    }
    if(today || started>0L || accumulated>0L) {
        Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("Cronômetro",style=MaterialTheme.typography.titleMedium)
                Text(formatWorkoutTime(elapsed),style=MaterialTheme.typography.displaySmall,color=MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Button(onClick={
                        if(started==0L) {
                            currentTime=SystemClock.elapsedRealtime()
                            started=currentTime
                            prefs.edit().putLong(timerKey+"-start",started).apply()
                        } else {
                            accumulated+=((SystemClock.elapsedRealtime()-started)/1000).coerceAtLeast(0)
                            started=0
                            prefs.edit().putLong(timerKey+"-seconds",accumulated).putLong(timerKey+"-start",0).apply()
                        }
                    }) { Text(if(started==0L) "Iniciar / retomar" else "Pausar") }
                    TextButton(onClick={
                        accumulated=0;started=0
                        prefs.edit().remove(timerKey+"-seconds").remove(timerKey+"-start").apply()
                    }) { Text("Zerar") }
                }
                Button(enabled=started==0L && elapsed>0,onClick={
                    saveRecord(elapsed)
                    accumulated=0
                    prefs.edit().remove(timerKey+"-seconds").remove(timerKey+"-start").apply()
                }) { Text("Salvar tempo do treino") }
                Text("Pause sempre que precisar. Não há meta de duração obrigatória.")
            }
        }
    }
    OutlinedTextField(minutes,{minutes=it},label={Text("Duração realizada (minutos)")},modifier=Modifier.fillMaxWidth(),singleLine=true)
    val manual=minutes.replace(',','.').toDoubleOrNull()?.takeIf { it.isFinite() && it>0 && it<=1440 && it*60>=1 }?.let { (it*60).toLong() }
    Button(enabled=manual!=null && started==0L && accumulated==0L,onClick={saveRecord(manual!!);minutes=""}) { Text("Registrar duração manual") }
    if(feedback.isNotBlank()) Text(feedback)
    Text("Histórico do dia",style=MaterialTheme.typography.titleMedium)
    if(daily.isEmpty()) Text("Nenhuma atividade registrada nesta data.")
    daily.forEach { item ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(item.optString("activity"),style=MaterialTheme.typography.titleMedium)
                Text(formatWorkoutTime(item.optLong("seconds"))+" • Esforço: "+item.optString("intensity"))
                TextButton(onClick={
                    val next=JSONArray()
                    all.filter { it.optString("id")!=item.optString("id") }.forEach { next.put(it) }
                    records=next.toString()
                    prefs.edit().putString(entriesKey,records).apply()
                }) { Text("Excluir") }
            }
        }
    }
    Text("Últimos 7 dias",style=MaterialTheme.typography.titleMedium)
    (6 downTo 0).forEach { offset ->
        val date=day.minusDays(offset.toLong())
        val sum=all.filter { it.optString("day")==date.toString() }.sumOf { it.optLong("seconds") }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text(date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM")))
            Text(if(sum>0) formatWorkoutTime(sum) else "Sem registro")
        }
    }
}

@Composable
private fun LocalWorkoutVideo(uri: Uri) {
    var view by remember { mutableStateOf<VideoView?>(null) }
    var error by remember { mutableStateOf(false) }
    DisposableEffect(uri) {
        onDispose { view?.stopPlayback() }
    }
    AndroidView(
        modifier=Modifier.fillMaxWidth().height(240.dp),
        factory={ ctx ->
            VideoView(ctx).apply {
                val controls=MediaController(ctx)
                controls.setAnchorView(this)
                setMediaController(controls)
                setOnErrorListener { _,_,_ -> error=true; true }
                setVideoURI(uri)
                view=this
            }
        }
    )
    TextButton(onClick={view?.let { if(it.isPlaying) it.pause() else it.start() }}) { Text("Reproduzir / pausar") }
    if(error) Text("Não foi possível reproduzir este vídeo. Tente outro arquivo compatível.")
}

class PermissionsRationaleActivity : android.app.Activity() {
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  setContentView(android.widget.TextView(this).apply {
   text = "Privacidade • Meu Dieta\n\nO diário é armazenado no celular. A permissão de nutrição permite enviar ao Health Connect apenas os registros de alimentos que você escolher e confirmar. Não lemos seus dados de saúde nem os enviamos a um servidor para essa integração. Você pode revogar a permissão e excluir os registros enviados nas configurações do Health Connect. Excluir um alimento do diário local não apaga sua cópia já exportada."
   textSize = 18f
   setPadding(32,64,32,32)
   setTextColor(android.graphics.Color.rgb(101,52,76))
   setBackgroundColor(android.graphics.Color.rgb(255,234,243))
  })
 }
}

@Composable
private fun NutritionHealthPanel(day: LocalDate, daily: List<JSONObject>) {
 val context=LocalContext.current
 Text("Samsung Health ♡",style=MaterialTheme.typography.titleLarge)
 if(android.os.Build.VERSION.SDK_INT>=34) {
  NativeNutritionExport(day,daily)
 } else {
  Text("Esta versão da integração requer Android 14 ou superior. Seu diário local continua disponível.")
 }
}

@android.annotation.TargetApi(34)
@Composable
private fun NativeNutritionExport(day: LocalDate, daily: List<JSONObject>) {
 val context=LocalContext.current
 val permission="android.permission.health.WRITE_NUTRITION"
 var granted by remember { mutableStateOf(context.checkSelfPermission(permission)==android.content.pm.PackageManager.PERMISSION_GRANTED) }
 var status by remember { mutableStateOf("") }
 var busy by remember { mutableStateOf(false) }
 var selected by rememberSaveable { mutableStateOf("Café da manhã") }
 var clock by rememberSaveable { mutableStateOf("") }
 var pick by remember { mutableStateOf(setOf<String>()) }
 val manager=remember { runCatching { context.getSystemService(android.health.connect.HealthConnectManager::class.java) }.getOrNull() }
 val grant=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
  granted=allowed
  status=if(allowed) "Permissão concedida. Selecione os alimentos e confirme o horário para exportar." else "Permissão não concedida. Nenhum registro foi enviado."
 }
 Text("Exporte alimentos e calorias já registrados para o Health Connect. O Samsung Health poderá ler os dados se permitir acesso à nutrição.")
 if(manager==null) { Text("Health Connect indisponível neste aparelho."); return }
 OutlinedButton(onClick={
  granted=context.checkSelfPermission(permission)==android.content.pm.PackageManager.PERMISSION_GRANTED
  if(!granted) grant.launch(permission) else status="Permissão de nutrição já concedida."
 }) { Text("Autorizar exportação de nutrição") }
 Text("Selecione a refeição")
 listOf("Café da manhã","Almoço","Lanche","Jantar").forEach { meal ->
  Row { RadioButton(selected=selected==meal,enabled=!busy,onClick={selected=meal;pick=emptySet()});Text(meal,Modifier.padding(top=12.dp)) }
 }
 val foods=daily.filter { it.optString("meal")==selected }
 if(foods.isEmpty()) Text("Não há alimentos registrados nessa refeição.")
 foods.forEach { item ->
  val id=item.optString("id")
  Row { Checkbox(checked=id in pick,enabled=!busy,onCheckedChange={ checked -> pick=if(checked) pick+id else pick-id });Text(item.optString("food"),Modifier.padding(top=12.dp)) }
 }
 OutlinedTextField(clock,{clock=it},label={Text("Horário real da refeição (HH:mm)")},singleLine=true,enabled=!busy,modifier=Modifier.fillMaxWidth())
 val at=runCatching {
  val fmt=java.time.format.DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(java.time.format.ResolverStyle.STRICT)
  day.atTime(java.time.LocalTime.parse(clock,fmt)).atZone(java.time.ZoneId.systemDefault())
 }.getOrNull()
 val chosen=foods.filter { it.optString("id") in pick }
 val valid=at!=null && at.toInstant().plusSeconds(1).isBefore(java.time.Instant.now()) && chosen.isNotEmpty()
 Button(enabled=valid && !busy,onClick={
  granted=context.checkSelfPermission(permission)==android.content.pm.PackageManager.PERMISSION_GRANTED
  if(!granted) { grant.launch(permission) }
  else {
   busy=true
   status="Enviando registros selecionados..."
   try {
    val time=at!!
    val mealType=when(selected) {
     "Café da manhã"->android.health.connect.datatypes.MealType.MEAL_TYPE_BREAKFAST
     "Almoço"->android.health.connect.datatypes.MealType.MEAL_TYPE_LUNCH
     "Jantar"->android.health.connect.datatypes.MealType.MEAL_TYPE_DINNER
     else->android.health.connect.datatypes.MealType.MEAL_TYPE_SNACK
    }
    val records: List<android.health.connect.datatypes.Record> = chosen.map { item ->
     val kcal=item.getDouble("kcal")
     require(kcal.isFinite() && kcal>=0)
     val metadata=android.health.connect.datatypes.Metadata.Builder()
      .setClientRecordId("meudieta-food-"+item.getString("id"))
      .setClientRecordVersion(System.currentTimeMillis())
      .setRecordingMethod(android.health.connect.datatypes.Metadata.RECORDING_METHOD_MANUAL_ENTRY).build()
     android.health.connect.datatypes.NutritionRecord.Builder(metadata,time.toInstant(),time.toInstant().plusSeconds(1))
      .setStartZoneOffset(time.offset).setEndZoneOffset(time.offset)
      .setMealType(mealType).setMealName(item.getString("food"))
      .setEnergy(android.health.connect.datatypes.units.Energy.fromCalories(kcal*1000.0)).build()
    }
    manager.insertRecords(records,context.mainExecutor,object: android.os.OutcomeReceiver<android.health.connect.InsertRecordsResponse,android.health.connect.HealthConnectException> {
     override fun onResult(result: android.health.connect.InsertRecordsResponse) {
      busy=false;pick=emptySet();status="Registros enviados ao Health Connect. Confira a leitura de nutrição no Samsung Health."
     }
     override fun onError(error: android.health.connect.HealthConnectException) {
      busy=false;status="Não foi possível enviar. Verifique as permissões e os valores registrados."
     }
    })
   } catch(e: Exception) { busy=false;status="Falha na exportação. Verifique o horário, os registros e a permissão." }
  }
 }) { Text("Enviar alimentos selecionados") }
 if(status.isNotBlank()) Text(status)
 Text("A exportação é manual. Reenviar o mesmo alimento atualiza seu registro sem duplicá-lo. Para remover uma cópia exportada, use o Health Connect. Treinos e outros dados ainda não são sincronizados.")
 TextButton(onClick={
  runCatching { context.startActivity(Intent("android.health.connect.action.HEALTH_CONNECT_SETTINGS")) }.onFailure { status="Abra as configurações do celular e procure Conexão Saúde." }
 }) { Text("Abrir configurações do Health Connect") }
}
