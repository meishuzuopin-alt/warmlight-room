package com.soleilxstudio.warmlight.content

import android.content.Context
import android.os.Bundle
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.soleilxstudio.warmlight.R
import com.soleilxstudio.warmlight.game.*
import java.io.File
import kotlin.math.*

// One in-process store shared by the three WindowContainers; every action
// applies logic first (result before decoration), then stamps a visual event.
// Animations are read-only functions of time, so input is never blocked.
object Store {
    var s by mutableStateOf(GameState()); var ev by mutableStateOf(Ev.NONE)
    var evIndex by mutableIntStateOf(-1); var evAt by mutableLongStateOf(0L)
    private var file: File? = null; private var opened = false
    fun init(c: Context) { if (file != null) return
        file = File(c.filesDir, "warmlight-save.txt")
        try { val f = file!!; if (f.exists()) { val r = deserialize(f.readText())
            if (r != null) s = r else f.renameTo(File(c.filesDir, "warmlight-save.bad")) } } catch (e: Exception) {} }
    fun apply(o: Outcome) { s = o.s; ev = o.ev; evIndex = o.index; evAt = System.currentTimeMillis()
        try { file?.let { val t = File(it.parentFile, "warmlight-save.tmp"); t.writeText(serialize(s)); t.renameTo(it) } } catch (e: Exception) {} }
    fun markOpened(): Boolean { if (opened) return false; opened = true; return true }
}
val Ink=Color(0xFF171226); val Wood=Color(0xFF4A3023); val Cream=Color(0xFFFFF1D6)
val Gold=Color(0xFFF2B950); val Warm=Color(0xFFFFB84D); val Muted=Color(0xFFD8C5A5)
fun img(id:String)=when(id){"e1"->R.drawable.e1;"e2"->R.drawable.e2;"e3"->R.drawable.e3;"e4"->R.drawable.e4;
    "e5"->R.drawable.e5;"t1"->R.drawable.t1;"t2"->R.drawable.t2;else->R.drawable.t3}
val portraits=listOf(R.drawable.p_visitor1,R.drawable.p_granny,R.drawable.p_cook)
val houses=listOf(R.drawable.b_lantern,R.drawable.b_teahouse,R.drawable.b_bakery)

@Composable fun clock(): Long { var t by remember{mutableLongStateOf(System.currentTimeMillis())}
    LaunchedEffect(Unit){ while(true) withFrameMillis{ t=System.currentTimeMillis() } }; return t }
fun bounce(age:Long,dur:Long):Float{ if(age<0||age>dur) return 1f; val x=age.toFloat()/dur
    return 1f + 0.22f*sin(x*PI.toFloat())*(1f-x) - if(x<0.25f)0.10f*(1f-x*4f) else 0f } // squash then elastic reveal
@Composable fun Chip(text:String,bg:Color=Wood,fg:Color=Cream,glow:Boolean=false,now:Long=0,onClick:()->Unit){
    val a=if(glow)0.65f+0.35f*sin(now/280.0).toFloat() else 1f
    Box(Modifier.clip(RoundedCornerShape(50)).background(bg)
        .border(if(glow)3.dp else 1.dp, Gold.copy(alpha=a), RoundedCornerShape(50))
        .clickable{onClick()}.padding(horizontal=20.dp,vertical=12.dp)){
        Text(text=text,color=fg,fontSize=19.sp,fontWeight=FontWeight.Bold)}}
@Composable fun Sparks(age:Long,hot:Int){ if(age<0||age>480) return; val x=age/480f
    val n=7+min(1,hot) // chain warms up, still small and readable
    Box(Modifier.fillMaxSize()){ for(k in 0 until n){ val ang=k*2*PI/n; val d=18+58*x
        Box(Modifier.align(Alignment.Center).offset((cos(ang)*d).dp,(sin(ang)*d*0.8-14*x).dp)
            .size((7-4*x).dp).clip(CircleShape).background(Warm.copy(alpha=1f-x))) } } }

@Composable fun DeskSurface(){
    val now=clock(); val s=Store.s; val g=guide(s); val nav=LocalSpatialNavigator.current
    LaunchedEffect(Unit){ if(Store.markOpened()){
        try{ nav.openWindowContainer("WarmlightWall","WarmlightWall",Bundle()) }catch(e:Exception){}
        try{ nav.openWindowContainer("WarmlightTown","WarmlightTown",Bundle()) }catch(e:Exception){} } }
    Column(Modifier.fillMaxSize().background(Ink).padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Text(text="桌面工坊",color=Gold,fontSize=27.sp,fontWeight=FontWeight.Bold)
            Text(text=g.text,color=Cream,fontSize=19.sp,modifier=Modifier.weight(1f))
            Chip("墙面",now=now){try{nav.openWindowContainer("WarmlightWall","WarmlightWall",Bundle())}catch(e:Exception){}}
            Chip("小镇",now=now){try{nav.openWindowContainer("WarmlightTown","WarmlightTown",Bundle())}catch(e:Exception){}} }
        for(row in 0..2) Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(12.dp)){
            for(col in 0..3){ val i=row*4+col; val id=s.board[i]
                val hint=(g.kind=="merge"&&(i==g.a||i==g.b))||(g.kind=="pickup"&&i==g.a)
                val magnet=s.selected!=null&&id!=null&&i!=s.selected&&s.board[s.selected!!]==id&&Rules.next(id)!=null
                val age=now-Store.evAt; val fresh=Store.evIndex==i&&(Store.ev==Ev.SPAWN||Store.ev==Ev.MERGE||Store.ev==Ev.PICKUP)
                val breathe=if(hint||magnet)0.55f+0.45f*sin(now/260.0).toFloat() else 0f
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp))
                    .background(if(s.selected==i||s.carried==i)Color(0xFF4A3418) else Color(0xFF241A33))
                    .border(if(hint||magnet||s.selected==i||s.carried==i)3.dp else 1.dp,
                        if(hint||magnet)Gold.copy(alpha=breathe) else Color(0xFF6D513F),RoundedCornerShape(20.dp))
                    .clickable{Store.apply(clickSlot(Store.s,i))},contentAlignment=Alignment.Center){
                    if(id!=null){ val lift=if(s.carried==i)-12f else if(s.selected==i)-6f else 0f
                        val sway=sin(now/700.0+i).toFloat()*1.6f // flame idle, tiny
                        val sc=(if(fresh)bounce(age,if(Store.ev==Ev.MERGE)520 else 360) else 1f)*
                               (if(s.carried==i)1.14f else if(s.selected==i)1.07f else 1f)*
                               (if(magnet)1f+0.05f*sin(now/180.0).toFloat() else 1f)
                        // contact shadow + warm halo layers under the true image
                        Box(Modifier.align(Alignment.BottomCenter).padding(bottom=14.dp).size(86.dp,14.dp)
                            .clip(CircleShape).background(Color.Black.copy(alpha=if(s.carried==i)0.22f else 0.45f)))
                        if(id==s.target()||s.carried==i) Box(Modifier.size(128.dp).clip(CircleShape)
                            .background(Warm.copy(alpha=0.16f+0.10f*sin(now/300.0).toFloat())))
                        Column(horizontalAlignment=Alignment.CenterHorizontally){
                            Image(painterResource(img(id)),Rules.names[id],Modifier.height(88.dp)
                                .graphicsLayer(scaleX=sc,scaleY=sc,translationY=lift,rotationZ=sway),contentScale=ContentScale.Fit)
                            Text(text=Rules.names[id]?:"",color=Muted,fontSize=15.sp)} }
                    if(Store.ev==Ev.MERGE&&Store.evIndex==i) Sparks(age,s.chain)
                } } }
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
            Chip("灯笼篮 · 取火柴",glow=g.kind=="spawn"&&g.chain=='e',now=now){Store.apply(spawn(Store.s,'e'))}
            Chip("余烬篮 · 取暖余烬",glow=g.kind=="spawn"&&g.chain=='t',now=now){Store.apply(spawn(Store.s,'t'))}
            Chip("收回选中件",bg=Color(0xFF302238),glow=g.kind=="full"&&s.selected!=null,now=now){Store.apply(recycle(Store.s))}
            Text(text=s.message,color=Muted,fontSize=16.sp,modifier=Modifier.weight(1f)) }
    } }

@Composable fun WallSurface(){
    val now=clock(); val s=Store.s; val done=s.done(); val idx=s.eff(); val o=Rules.orders[idx]
    val age=now-Store.evAt; val react=if(Store.ev==Ev.DELIVER)bounce(age,700) else 1f
    val ready=s.carried!=null
    Column(Modifier.fillMaxSize().background(Ink).padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Text(text="墙面邻居窗",color=Gold,fontSize=27.sp,fontWeight=FontWeight.Bold)
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(28.dp))
            .border(if(ready)4.dp else 2.dp,if(ready)Gold.copy(alpha=0.6f+0.4f*sin(now/220.0).toFloat()) else Color(0xFF6D513F),RoundedCornerShape(28.dp))
            .clickable{Store.apply(deliver(Store.s))}){
            Image(painterResource(R.drawable.bg),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Ink.copy(alpha=0.45f)))
            Row(Modifier.fillMaxSize().padding(20.dp),horizontalArrangement=Arrangement.spacedBy(18.dp),verticalAlignment=Alignment.CenterVertically){
                Image(painterResource(portraits[idx]),o.neighbor,Modifier.size(190.dp).clip(RoundedCornerShape(24.dp))
                    .graphicsLayer(scaleX=react,scaleY=react,translationY=sin(now/900.0).toFloat()*3f),contentScale=ContentScale.Crop)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Text(text=if(done)"暖冬巡礼 · "+o.neighbor else o.neighbor,color=Cream,fontSize=26.sp,fontWeight=FontWeight.Bold)
                    Text(text=if(done)"三栋都亮了。巡礼单会一直来，慢慢玩，房间会记得。" else o.line,color=Cream,fontSize=19.sp)
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        Text(text="这一单要",color=Gold,fontSize=17.sp,fontWeight=FontWeight.Bold)
                        Image(painterResource(img(s.target()!!)),null,Modifier.height(74.dp)
                            .graphicsLayer(scaleX=if(ready)1.12f else 1f,scaleY=if(ready)1.12f else 1f),contentScale=ContentScale.Fit)
                        Text(text=Rules.names[s.target()]?:"",color=Cream,fontSize=20.sp,fontWeight=FontWeight.Bold) }
                    Text(text=if(ready)"点这个窗口，亲手送过去。" else s.message,color=if(ready)Gold else Muted,fontSize=17.sp) } } }
        Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Chip("送到窗口",bg=if(ready)Gold else Color(0xFF302238),fg=if(ready)Ink else Muted,glow=ready,now=now){Store.apply(deliver(Store.s))}
            Chip("免费换单",bg=Color(0xFF302238),now=now){Store.apply(swap(Store.s))} }
    } }

@Composable fun TownSurface(){
    val now=clock(); val s=Store.s; val age=now-Store.evAt
    Column(Modifier.fillMaxSize().background(Ink).padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Text(text="地面小镇",color=Gold,fontSize=27.sp,fontWeight=FontWeight.Bold)
            Text(text="  交付不会变成分数，房间本身会变亮。",color=Muted,fontSize=17.sp,modifier=Modifier.weight(1f))
            if(s.lit.size==3) Chip("再过一夜",now=now){Store.apply(reset(Store.s))} }
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(28.dp))){
            Image(painterResource(R.drawable.bg),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            // slow sparse snow, no full-screen burst
            for(k in 0 until 14){ val x=((k*73+ (now/90+k*37)%60)%820); val y=((now/28+k*61)%340)
                Box(Modifier.offset(x.toInt().dp,y.toInt().dp).size(5.dp).clip(CircleShape).background(Color.White.copy(alpha=0.55f))) }
            // light dot arcs in on delivery, then windows light one by one
            if(Store.ev==Ev.DELIVER&&age in 0..900){ val x=age/900f; val tx=120+Store.evIndex*270
                Box(Modifier.offset((400+(tx-400)*x).dp,(10+190*x-90*sin(x*PI)).dp).size(16.dp)
                    .clip(CircleShape).background(Gold)) }
            Row(Modifier.fillMaxSize().padding(16.dp),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.Bottom){
                for(i in 0..2){ val lit=i in s.lit; val just=Store.ev==Ev.DELIVER&&Store.evIndex==i
                    val grow=if(just)min(1f,age/1100f) else 1f
                    Column(horizontalAlignment=Alignment.CenterHorizontally){
                        Box(contentAlignment=Alignment.Center){
                            if(lit) Box(Modifier.size((150+90*grow).dp).clip(CircleShape)
                                .background(Warm.copy(alpha=(0.20f+0.07f*sin(now/500.0+i).toFloat())*grow)))
                            Image(painterResource(houses[i]),Rules.orders[i].building,Modifier.height(230.dp)
                                .graphicsLayer(alpha=if(lit)1f else 0.38f,
                                    scaleX=if(just)bounce(age-500,700) else 1f,scaleY=if(just)bounce(age-500,700) else 1f),
                                contentScale=ContentScale.Fit,
                                colorFilter=if(lit)null else ColorFilter.colorMatrix(ColorMatrix().apply{setToSaturation(0.15f)}))
                            if(lit) for(w in 0..2){ val on=!just||age>550+w*260
                                if(on) Box(Modifier.offset(((w-1)*44).dp,(-18+ (w%2)*34).dp).size(17.dp).clip(CircleShape)
                                    .background(Gold.copy(alpha=0.75f+0.25f*sin(now/420.0+w).toFloat()))) } }
                        Text(text=Rules.orders[i].building+if(lit)" · 已亮" else "",color=if(lit)Gold else Muted,
                            fontSize=18.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center) } } } }
        Text(text=s.message,color=Cream,fontSize=18.sp)
    } }
