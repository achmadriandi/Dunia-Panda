package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PandaAccessory(
    val id: String,
    val title: String,
    val costStars: Long,
    val description: String
) {
    NONE("none", "Polos Lucu", 0L, "Poko tampil alami dan menggemaskan."),
    CHEF_HAT("chef_hat", "Topi Koki", 2L, "Siap memanggang kue manis di dapur!"),
    STAR_GLASSES("star_glasses", "Kacamata Bintang", 3L, "Gaya keren untuk petualang cilik!"),
    RAINBOW_BOW("rainbow_bow", "Pita Pelangi", 3L, "Pita warna-warni yang ceria."),
    EXPLORER_HAT("explorer_hat", "Topi Penjelajah", 4L, "Cocok untuk berbelanja dan bertualang!"),
    CROWN("crown", "Mahkota Emas", 6L, "Mahkota berkilau untuk juara Dunia Panda!"),
    ASTRONAUT("astronaut", "Helm Angkasa", 8L, "Siap meluncur ke bintang!");

    companion object {
        fun fromId(raw: String?): PandaAccessory =
            entries.firstOrNull { it.id == raw } ?: NONE
    }
}

enum class PandaSticker(
    val id: String,
    val title: String,
    val subtitle: String,
    val zoneId: String
) {
    CHEF_STAR("sticker_chef", "Koki Cilik Hebat", "Selesaikan kreasi di Dapur Kue", "kitchen"),
    KIND_DOCTOR("sticker_doctor", "Dokter Penyayang", "Sembuhkan teman di Klinik Hewan", "clinic"),
    SMART_SHOPPER("sticker_shopper", "Pembelanja Cerdas", "Selesaikan daftar belanja di Pasar", "market"),
    LITTLE_ARTIST("sticker_artist", "Seniman Pelangi", "Warnai karya indah di Studio Gambar", "coloring"),
    SUPER_EXPLORER("sticker_explorer", "Penjelajah Bintang", "Kumpulkan 10 bintang petualangan", "all");

    companion object {
        fun fromId(raw: String?): PandaSticker? =
            entries.firstOrNull { it.id == raw }
    }
}

enum class GameZone(
    val id: String,
    val title: String,
    val subtitle: String
) {
    KITCHEN("kitchen", "Dapur Kue Poko", "Aduk adonan & hias kue stroberi"),
    CLINIC("clinic", "Klinik Hewan", "Rawat kelinci & teman lucu"),
    MARKET("market", "Pasar Buah", "Belanja buah segar & hitung jumlahnya"),
    COLORING("coloring", "Studio Warna", "Gambar & warnai roket serta kastil");

    companion object {
        fun fromId(raw: String?): GameZone =
            entries.firstOrNull { it.id == raw } ?: KITCHEN
    }
}

@Keep
@IgnoreExtraProperties
data class PlayerProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pandaName: String = "Poko",
    val stars: Long = 0L,
    val equippedAccessory: String = PandaAccessory.NONE.id,
    val unlockedAccessories: List<String> = listOf(PandaAccessory.NONE.id),
    val unlockedStickers: List<String> = emptyList(),
    val completedGamesCount: Long = 0L,
    val hapticsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val zoneId: String = GameZone.KITCHEN.id,
    val title: String = "",
    val starsEarned: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null
)
