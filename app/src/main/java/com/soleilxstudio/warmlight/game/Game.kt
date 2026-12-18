package com.soleilxstudio.warmlight.game

// Pure Kotlin logic, no SDK/Android imports. One state, three spatial views.
data class Order(val neighbor:String,val building:String,val line:String,val want:String,val alt:String,val thanks:String)
object Rules {
    const val SLOTS=12
    val names=mapOf("e1" to "点着的火柴","e2" to "蜡烛","e3" to "街灯","e4" to "油灯","e5" to "火盆",
        "t1" to "暖余烬","t2" to "篝火","t3" to "热可可摊")
    val max=mapOf('e' to 5,'t' to 3)
    val orders=listOf(
        Order("点灯人芬恩","灯笼铺","手里两盏灯，还有四十盏黑着。先帮我合一盏街灯，好吗？","e3","t2","灯笼铺亮了。雪知道咱们在家了。"),
        Order("梅贝尔奶奶","奶奶的茶馆","我茶馆的门廊，整个冬天都是黑的，孩子。想要一处热乎的地方。","t3","e3","茶馆窗户蒙起水汽，蒙得正好。"),
        Order("面包师皮帕","面包师巷","冷天早上，烤炉得哄着来。给我一盏稳稳的油灯吧。","e4","t3","烤炉重新旺起来，肉桂卷的香味飘过巷子。"))
    fun level(id:String)=id[1].digitToInt()
    fun next(id:String):String?=if(level(id)>=(max[id[0]]?:0))null else "${id[0]}${level(id)+1}"
}
enum class Ev{SPAWN,SELECT,MERGE,PICKUP,DELIVER,SWAP,RECYCLE,DENIED,RESET,NONE}
data class GameState(val board:List<String?> =listOf("e2","e1")+List(Rules.SLOTS-2){null},val order:Int=0,val alt:Boolean=false,
    val lit:Set<Int> =emptySet(),val selected:Int?=null,val carried:Int?=null,val message:String="在桌上合灯，送到墙上，点亮小镇。",
    val spawns:Int=0,val merges:Int=0,val deliveries:Int=0,val swaps:Int=0,val recycles:Int=0,val chain:Int=0)
data class Outcome(val s:GameState,val ev:Ev,val index:Int=-1,val other:Int=-1)
fun GameState.done()=order>=Rules.orders.size
fun GameState.eff()=if(order<3)order else (order-3)%3
fun GameState.target():String?=Rules.orders[eff()].let{if(alt)it.alt else it.want}

fun spawn(s:GameState,c:Char):Outcome{
    val i=s.board.indexOf(null)
    if(i<0)return Outcome(s.copy(message="桌面满了：先合成，或选中一件收回。"),Ev.DENIED)
    val b=s.board.toMutableList();b[i]="${c}1"
    return Outcome(s.copy(board=b,spawns=s.spawns+1,chain=0,message="取到了${Rules.names["${c}1"]}。两个同类，点一下就能合。"),Ev.SPAWN,i)
}
fun clickSlot(s:GameState,i:Int):Outcome{
    val id=s.board.getOrNull(i)?:return Outcome(s.copy(selected=null,carried=null,message="这是空格。点篮子取件。"),Ev.DENIED,i)
    if(s.carried==i)return Outcome(s.copy(carried=null,message="先放回桌面了。"),Ev.SELECT,i)
    if(id==s.target())return Outcome(s.copy(carried=i,selected=null,message="${Rules.names[id]}拿起来了——看墙上，点邻居的窗口。"),Ev.PICKUP,i)
    val sel=s.selected
    if(sel==null||sel==i){
        val hint=if(Rules.next(id)==null)"已经是最亮的了。" else "再点一件${Rules.names[id]}，就能合成。"
        return Outcome(s.copy(selected=if(sel==i)null else i,message=hint),Ev.SELECT,i)
    }
    val other=s.board[sel]
    if(other==id&&Rules.next(id)!=null){
        val b=s.board.toMutableList();b[sel]=null;b[i]=Rules.next(id)
        val c=s.chain+1
        return Outcome(s.copy(board=b,selected=null,merges=s.merges+1,chain=c,
            message=if(c>=2)"连着合，火更旺了——${Rules.names[b[i]]}！" else "合成了${Rules.names[b[i]]}。"),Ev.MERGE,i,sel)
    }
    return Outcome(s.copy(selected=i,message="这两件不一样。已改选${Rules.names[id]}，不罚你。"),Ev.SELECT,i)
}
fun recycle(s:GameState):Outcome{
    val i=s.selected?:return Outcome(s.copy(message="先点一件用不上的物件，再收回。"),Ev.DENIED)
    val b=s.board.toMutableList();val id=b[i];b[i]=null
    return Outcome(s.copy(board=b,selected=null,carried=null,recycles=s.recycles+1,chain=0,message="${Rules.names[id]}收回篮子了，桌面空出一格。"),Ev.RECYCLE,i)
}
fun swap(s:GameState):Outcome{
    val n=s.copy(alt=!s.alt,carried=null,swaps=s.swaps+1,chain=0)
    return Outcome(n.copy(message="换好了，免费。这一单要${Rules.names[n.target()]}。"),Ev.SWAP)
}
fun deliver(s:GameState):Outcome{
    val t=s.target();val i=s.carried
    if(i==null||s.board.getOrNull(i)!=t){
        val ready=s.board.indexOf(t)
        return Outcome(s.copy(message=if(ready>=0)"${Rules.names[t]}在桌面上，先点它拿起来。" else "还没做好：这一单要${Rules.names[t]}。桌面上合，合不出就免费换单。"),Ev.DENIED,ready)
    }
    val b=s.board.toMutableList();b[i]=null;val o=Rules.orders[s.eff()]
    // semi-finished drop for the next order, so nobody sits through a long grind
    val nxt=GameState(order=s.order+1).target()!!; val gift="${nxt[0]}${maxOf(1,Rules.level(nxt)-1)}"
    val gi=b.indexOf(null); if(gi>=0&&Rules.level(nxt)>1) b[gi]=gift
    return Outcome(s.copy(board=b,order=s.order+1,alt=false,lit=s.lit+s.eff(),selected=null,carried=null,
        deliveries=s.deliveries+1,chain=0,message=o.thanks),Ev.DELIVER,s.eff())
}
fun reset(s:GameState)=Outcome(GameState(message="新的一夜。在桌上合灯，送到墙上，点亮小镇。"),Ev.RESET)

data class Guide(val kind:String,val text:String,val a:Int=-1,val b:Int=-1,val chain:Char=' ')
fun guide(s:GameState):Guide{
    val t=s.target()!!;val ti=s.board.indexOf(t)
    if(s.carried!=null)return Guide("deliver","看墙上：点邻居的窗口，把${Rules.names[t]}送过去。",s.carried!!)
    if(ti>=0)return Guide("pickup","${Rules.names[t]}做好了：点它拿起来。",ti)
    // highest useful pair on target chain
    var best:Guide?=null;val seen=mutableMapOf<String,Int>()
    s.board.forEachIndexed{i,id-> if(id!=null&&id[0]==t[0]&&Rules.level(id)<Rules.level(t)){
        val p=seen[id]; if(p!=null){ if(best==null||Rules.level(id)>Rules.level(s.board[best!!.a]!!))
            best=Guide("merge","点两件${Rules.names[id]}，合成${Rules.names[Rules.next(id)]}。",p,i) } else seen[id]=i }}
    best?.let{return it}
    if(s.board.none{it==null})return Guide("full","桌面满了：选中用不上的物件，再点收回。")
    return Guide("spawn","点桌面${if(t[0]=='e')"灯笼篮" else "余烬篮"}取件。",chain=t[0])
}
// Versioned flat save; transient selection/carry never persisted (item stays on board).
fun serialize(s:GameState):String=listOf("WL1",s.board.joinToString(","){it?:"-"},s.order,s.alt,
    s.lit.sorted().joinToString(",").ifEmpty{"-"},s.spawns,s.merges,s.deliveries,s.swaps,s.recycles).joinToString("|")
fun deserialize(raw:String):GameState? = try{
    val p=raw.trim().split("|"); if(p.size!=10||p[0]!="WL1")null else {
    val board=p[1].split(",").map{if(it=="-")null else it}
    if(board.size!=Rules.SLOTS||board.any{it!=null&&it !in Rules.names})null else {
    val order=p[2].toInt(); if(order !in 0..9999)null else GameState(board,order,p[3].toBooleanStrict(),
        if(p[4]=="-")emptySet() else p[4].split(",").map{it.toInt()}.filter{it in 0..2}.toSet(),
        spawns=p[5].toInt(),merges=p[6].toInt(),deliveries=p[7].toInt(),swaps=p[8].toInt(),recycles=p[9].toInt(),
        message="欢迎回来。房间记得亮到哪儿了。")}}
}catch(e:Exception){null}
