package com.soleilxstudio.warmlight
import com.soleilxstudio.warmlight.game.*
import org.junit.Assert.*
import org.junit.Test
class GameTest{ val empty=GameState(board=List(12){null})
 fun make(s0:GameState,id:String):GameState{var s=s0;var guard=0
  while(id !in s.board && guard++<200){val g=guide(s)
   s=when(g.kind){"spawn"->spawn(s,g.chain).s;"merge"->clickSlot(clickSlot(s,g.a).s,g.b).s;
    "full"->recycle(s.copy(selected=s.board.indexOfFirst{it!=null&&it[0]!=id[0]}.takeIf{it>=0}?:0)).s;else->s}}
  return s}
 @Test fun spawnAndFull(){var s=empty;repeat(12){s=spawn(s,'e').s};assertEquals(12,s.spawns)
  val o=spawn(s,'e');assertEquals(Ev.DENIED,o.ev);assertTrue(o.s.message.contains("满"))}
 @Test fun mergeAndChain(){var s=empty;repeat(4){s=spawn(s,'e').s}
  s=clickSlot(clickSlot(s,0).s,1).s;assertEquals("e2",s.board[1])
  s=clickSlot(clickSlot(s,2).s,3).s;assertEquals(2,s.chain);assertEquals(2,s.merges)}
 @Test fun mismatchReselects(){var s=empty;s=spawn(s,'e').s;s=spawn(s,'t').s
  s=clickSlot(clickSlot(s,0).s,1).s;assertEquals(1,s.selected)}
 @Test fun pickupDeliverLights(){var s=make(GameState(),"e3");val i=s.board.indexOf("e3")
  s=clickSlot(s,i).s;assertEquals(i,s.carried);val o=deliver(s)
  assertEquals(Ev.DELIVER,o.ev);assertEquals(setOf(0),o.s.lit);assertEquals(1,o.s.order)}
 @Test fun deliverDeniedExplains(){val o=deliver(empty);assertEquals(Ev.DENIED,o.ev);assertTrue(o.s.message.contains("街灯"))}
 @Test fun swapFree(){val o=swap(GameState());assertEquals("t2",o.s.target());assertEquals(1,o.s.swaps)}
 @Test fun recycleFrees(){var s=spawn(empty,'e').s;s=clickSlot(s,0).s;val o=recycle(s)
  assertNull(o.s.board[0]);assertEquals(1,o.s.recycles)}
 @Test fun fullGameThreeOrders(){var s=GameState();repeat(3){val t=s.target()!!;s=make(s,t)
   s=clickSlot(s,s.board.indexOf(t)).s;s=deliver(s).s}
  assertTrue(s.done());assertEquals(setOf(0,1,2),s.lit);assertEquals(3,s.deliveries)}
 @Test fun saveRoundTrip(){val s=make(empty,"e2");val r=deserialize(serialize(s))!!
  assertEquals(s.board,r.board);assertEquals(s.order,r.order);assertNull(r.carried)}
 @Test fun badSaveFallsBack(){assertNull(deserialize("garbage"));assertNull(deserialize("WL1|x|0|false|-|0|0|0|0|0"))
  assertNull(deserialize(serialize(GameState()).replace("WL1","WL9")))}
 @Test fun carriedNotPersisted(){var s=make(GameState(),"e3");s=clickSlot(s,s.board.indexOf("e3")).s
  val r=deserialize(serialize(s))!!;assertTrue("e3" in r.board);assertNull(r.carried)}
 @Test fun neverDead(){ // any full board: recycle always available; guide always speaks
  val boards=listOf(List(12){"e1"},List(12){"e5"},listOf("e5","t3","e4","t2","e3","t1","e2","e1","e5","t3","e4","t2"))
  for(b in boards){val s=GameState(board=b);assertTrue(guide(s).text.isNotEmpty())
   assertEquals(Ev.RECYCLE,recycle(s.copy(selected=0)).ev);assertEquals(Ev.SWAP,swap(s).ev)}}
 @Test fun guideFirstStep(){assertEquals("spawn",guide(empty).kind)}
 @Test fun resetWorks(){assertEquals(0,reset(GameState(order=3,lit=setOf(0,1,2))).s.order)}
}
