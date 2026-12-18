package id.lexxystore.app.engine

import id.lexxystore.app.data.MatchConfig
import id.lexxystore.app.data.Tpl

sealed class StepSpec(val title: String) {
    class Find(val tpl: Tpl, title: String) : StepSpec(title)
    class MyPlus(val count: Int, title: String) : StepSpec(title)
    class Manual(title: String) : StepSpec(title)
}

object Steps {
    /**
     * Setiap putaran = 5 STEP (Persiapan, Mulai, MY+, klik manual, Next).
     * Ditambah 2 STEP akhir (Menantang Kembali, Konfirmasi).
     * Default 3 putaran => 3 x 5 + 2 = 17 STEP.
     */
    fun build(c: MatchConfig): List<StepSpec> {
        val l = mutableListOf<StepSpec>()
        repeat(c.rounds) {
            l.add(StepSpec.Find(Tpl.PERSIAPAN, "PERSIAPAN PERTANDINGAN"))
            l.add(StepSpec.Find(Tpl.MULAI, "MULAI PERTANDINGAN"))
            l.add(StepSpec.MyPlus(c.myPlusClicks, "KLIK MY+ (${c.myPlusClicks} KALI)"))
            l.add(StepSpec.Manual("KLIK LOKASI MANUAL"))
            l.add(StepSpec.Find(Tpl.NEXT, "NEXT / CONTINUE"))
        }
        l.add(StepSpec.Find(Tpl.TANTANG, "MENANTANG KEMBALI"))
        l.add(StepSpec.Find(Tpl.KONFIRMASI, "KONFIRMASI"))
        return l
    }
}
