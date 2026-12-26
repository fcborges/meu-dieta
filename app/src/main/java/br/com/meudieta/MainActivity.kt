package br.com.meudieta

import android.os.Bundle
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
      Row { listOf("Diário","Plano","Evolução").forEachIndexed { i,t -> TextButton(onClick={tab=i}) { Text(t, color=if(tab==i) MaterialTheme.colorScheme.primary else Color(0xFF9D4770)) } } }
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
       } else {
        Text("Histórico de peso (opcional)")
        OutlinedTextField(weight,{weight=it},label={Text("Peso em kg")})
        val w=weight.replace(',','.').toDoubleOrNull()
        Button(enabled=w!=null && w.isFinite() && w>0,onClick={weights=weights+day.toString()+" • "+w+" kg\n";prefs.edit().putString("weights",weights).apply();weight=""}) { Text("Registrar") }
        Text(weights)
       }
      }
     }
    }
   }
  }
 }
}
