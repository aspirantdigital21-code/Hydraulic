package com.hydraulic.press.objects

enum class CrushState { PRE_CRUSH, ELASTIC, BUCKLED, CRUMPLING, FRACTURED, POST_CRUSH }
data class Debris(val x:Float,val y:Float,val z:Float,val vx:Float,val vy:Float,val vz:Float,val angle:Float=0f,val scale:Float=1f,val dust:Boolean=false)

/** CPU object mechanics. Distances mm; forces kN. No Filament dependency. */
interface Crushable {
    val id:String
    val heightMm:Float
    val maxCompressionMm:Float
    val compressionMm:Float
    val state:CrushState
    val debris:List<Debris>
    fun spawn()
    fun forceAt(displacementMm:Float):Float
    fun loadTo(displacementMm:Float)
    fun update(force:Float,dt:Float)
    fun clearDebris() {}
    fun cleanup()
}

enum class ObjectKind(val label:String) { CAN("Soda can"), GLASS("Glass bottle"), WATERMELON("Watermelon"), ORANGE("Orange"), BLOCK("Test block"), EMPTY("Empty") }

object ObjectCatalog {
    fun create(kind:ObjectKind):Crushable?=when(kind) {
        ObjectKind.CAN -> SodaCan()
        ObjectKind.GLASS -> GlassBottle()
        ObjectKind.WATERMELON -> Fruit(FruitSpec.MELON)
        ObjectKind.ORANGE -> Fruit(FruitSpec.ORANGE)
        ObjectKind.BLOCK -> CalibrationBlock()
        ObjectKind.EMPTY -> null
    }
}

class CalibrationBlock:Crushable {
    override val id="block"
    override val heightMm=320f
    override val maxCompressionMm=120f
    override var compressionMm=0f
        private set
    override val state get()=if(compressionMm>0f) CrushState.ELASTIC else CrushState.PRE_CRUSH
    override val debris=emptyList<Debris>()
    override fun spawn() { compressionMm=0f }
    override fun forceAt(displacementMm:Float)=displacementMm.coerceIn(0f,maxCompressionMm)*2f
    override fun loadTo(displacementMm:Float) { compressionMm=displacementMm.coerceIn(0f,maxCompressionMm) }
    override fun update(force:Float,dt:Float) {}
    override fun cleanup() { spawn() }
}
