package com.example.ui.components

/**
 * What the Haho boy wears, holds and does. Every part is free to pick in "Ganti Seragam".
 * Hard rule: his face stays fully blank (no eyes, nose, mouth or glasses) and his hands have no fingers.
 * The ids are saved on tablets: never rename one, only add.
 */
enum class KidOutfit(val id: String, val label: String) {
    SCHOOL("sekolah", "Sekolah"),
    SKY("langit", "Langit"),
    GARDEN("taman", "Taman"),
    EID("lebaran", "Lebaran"),
    BATIK("batik", "Batik"),
    REEF("karang", "Karang")
}

/** [MATCH] follows the koko, a step darker or lighter (red with the school koko, white with the batik). */
enum class KidScarfColor(val id: String, val label: String) {
    MATCH("cocok", "Cocok Baju"),
    RED("merah", "Merah"),
    CREAM("krem", "Krem"),
    BLUE("biru", "Biru"),
    GREEN("hijau", "Hijau"),
    WHITE("putih", "Putih"),
    CORAL("koral", "Koral")
}

enum class KidScarfPattern(val id: String, val label: String) {
    RIB("tegak", "Garis Tegak"),
    PLAIN("polos", "Polos"),
    KNIT("rajut", "Rajut"),
    LINES("datar", "Garis Datar"),
    DIAMOND("wajik", "Wajik"),
    ZIGZAG("zigzag", "Zigzag")
}

enum class KidItem(val id: String, val label: String) {
    PENCIL_RED("pensil_merah", "Pensil Merah"),
    PENCIL_TEAL("pensil_toska", "Pensil Toska"),
    PENCIL_BLUE("pensil_biru", "Pensil Biru"),
    PENCIL_WHITE("pensil_putih", "Pensil Putih"),
    FLAG("bendera", "Bendera")
}

/** Feelings are shown by the body only, so the label always stands next to the picture. */
enum class KidPose(val id: String, val label: String, val holdsItem: Boolean = false, val cheerful: Boolean = true) {
    RAISE("angkat", "Angkat Tangan", holdsItem = true),
    PROUD("syukur", "Alhamdulillah", holdsItem = true),
    MARCH("jalan", "Berjalan"),
    HAPPY("senang", "Senang"),
    WOW("kaget", "Kaget"),
    THINK("pikir", "Berpikir"),
    SAD("sedih", "Sedih", cheerful = false),
    ANGRY("marah", "Marah", cheerful = false),
    REST("berdiri", "Berdiri")
}

enum class KidStage(val id: String, val label: String) {
    YELLOW("kuning", "Kuning"),
    SAND("pasir", "Pasir"),
    TEAL("toska", "Toska"),
    BLUE("biru", "Biru"),
    PURPLE("ungu", "Ungu"),
    NIGHT("malam", "Malam")
}

data class HahoKidLook(
    val outfit: KidOutfit = KidOutfit.SCHOOL,
    val scarfColor: KidScarfColor = KidScarfColor.MATCH,
    val scarfPattern: KidScarfPattern = KidScarfPattern.RIB,
    val item: KidItem = KidItem.PENCIL_RED,
    val pose: KidPose = KidPose.RAISE,
    val stage: KidStage = KidStage.YELLOW
) {
    /** Picking something to hold must show it, so a pose with empty hands turns into [KidPose.RAISE]. */
    fun holding(next: KidItem): HahoKidLook =
        copy(item = next, pose = if (pose.holdsItem) pose else KidPose.RAISE)

    fun encode(): String =
        listOf(outfit.id, scarfColor.id, scarfPattern.id, item.id, pose.id, stage.id).joinToString(",")

    companion object {
        /** Reads a saved look. Anything missing or unknown falls back to the default part. */
        fun decode(raw: String?): HahoKidLook {
            val parts = raw.orEmpty().split(",")
            fun part(i: Int): String = parts.getOrElse(i) { "" }.trim()
            val base = HahoKidLook()
            return HahoKidLook(
                outfit = KidOutfit.entries.firstOrNull { it.id == part(0) } ?: base.outfit,
                scarfColor = KidScarfColor.entries.firstOrNull { it.id == part(1) } ?: base.scarfColor,
                scarfPattern = KidScarfPattern.entries.firstOrNull { it.id == part(2) } ?: base.scarfPattern,
                item = KidItem.entries.firstOrNull { it.id == part(3) } ?: base.item,
                pose = KidPose.entries.firstOrNull { it.id == part(4) } ?: base.pose,
                stage = KidStage.entries.firstOrNull { it.id == part(5) } ?: base.stage
            )
        }

        /** "Acak": a surprise look. Never a sad or angry one, and never the same look twice in a row. */
        fun shuffled(current: HahoKidLook, random: kotlin.random.Random = kotlin.random.Random.Default): HahoKidLook {
            var next: HahoKidLook
            do {
                next = HahoKidLook(
                    outfit = KidOutfit.entries.random(random),
                    scarfColor = KidScarfColor.entries.random(random),
                    scarfPattern = KidScarfPattern.entries.random(random),
                    item = KidItem.entries.random(random),
                    pose = KidPose.entries.filter { it.cheerful }.random(random),
                    stage = KidStage.entries.random(random)
                )
            } while (next == current)
            return next
        }
    }
}
