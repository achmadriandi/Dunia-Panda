package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AvatarStyle(val id: String, val label: String) {
    BLOCKY("blocky", "Blok 3D"),
    CLASSIC("classic", "Klasik");

    companion object {
        fun fromId(raw: String?): AvatarStyle =
            entries.firstOrNull { it.id == raw } ?: BLOCKY
    }
}

enum class OutfitColor(
    val id: String,
    val label: String,
    val primaryHex: Long,
    val accentHex: Long,
    val costCoins: Long
) {
    OCEAN("ocean", "Biru Blox", 0xFF2563EB, 0xFF60A5FA, 0L),
    EMERALD("emerald", "Zamrud Bambu", 0xFF10B981, 0xFF6EE7B7, 40L),
    CORAL("coral", "Merah Koral", 0xFFF43F5E, 0xFFFDA4AF, 60L),
    GOLD("gold", "Emas Madu", 0xFFF59E0B, 0xFFFDE68A, 90L),
    VIOLET("violet", "Ungu Siber", 0xFF7C3AED, 0xFFC4B5FD, 120L),
    SAKURA("sakura", "Pink Sakura", 0xFFEC4899, 0xFFFBCFE8, 140L),
    MIDNIGHT("midnight", "Hitam Ninja", 0xFF1E293B, 0xFF94A3B8, 150L),
    CYAN("cyan", "Biru Neon", 0xFF06B6D4, 0xFFA5F3FC, 180L);

    companion object {
        fun fromId(raw: String?): OutfitColor =
            entries.firstOrNull { it.id == raw } ?: OCEAN
    }
}

enum class AccessoryCategory(val label: String) {
    HAT("Topi"),
    ACCESSORY("Aksesori")
}

enum class PandaAccessory(
    val id: String,
    val title: String,
    val category: AccessoryCategory,
    val costCoins: Long,
    val description: String
) {
    NONE("none", "Polos Alami", AccessoryCategory.ACCESSORY, 0L, "Bayi panda Poko tampil manis apa adanya."),
    CHEF_HAT("chef_hat", "Topi Koki", AccessoryCategory.HAT, 50L, "Topi koki putih untuk memasak kue lezat!"),
    PANDA_BEANIE("panda_beanie", "Topi Daun Bambu", AccessoryCategory.HAT, 70L, "Topi rajut imut dengan pucuk bambu segar!"),
    EXPLORER_HAT("explorer_hat", "Topi Petualang", AccessoryCategory.HAT, 95L, "Cocok untuk berburu koin dan harta karun!"),
    CROWN("crown", "Mahkota Emas", AccessoryCategory.HAT, 160L, "Mahkota berkilau untuk pangeran & putri panda!"),
    WIZARD_HAT("wizard_hat", "Topi Penyihir", AccessoryCategory.HAT, 210L, "Topi berbintang penuh keajaiban pet!"),
    ASTRONAUT("astronaut", "Helm Angkasa", AccessoryCategory.HAT, 260L, "Siap meluncur menaklukkan hujan meteor!"),
    RAINBOW_BOW("rainbow_bow", "Pita Pelangi", AccessoryCategory.ACCESSORY, 60L, "Pita warna-warni ceria di telinga bayi panda."),
    STAR_GLASSES("star_glasses", "Kacamata Bintang", AccessoryCategory.ACCESSORY, 80L, "Gaya keren untuk petualang cilik!"),
    BELL_COLLAR("bell_collar", "Kalung Lonceng", AccessoryCategory.ACCESSORY, 100L, "Kalung pita merah dengan lonceng emas lucu!"),
    GAMER_HEADSET("gamer_headset", "Headset Neon", AccessoryCategory.ACCESSORY, 130L, "Perlengkapan wajib juara arcade & balap!"),
    NINJA_BAND("ninja_band", "Ikat Ninja", AccessoryCategory.ACCESSORY, 150L, "Tangkas melompat di setiap rintangan Obby!"),
    CYBER_VISOR("cyber_visor", "Visor Siber", AccessoryCategory.ACCESSORY, 190L, "Kacamata masa depan dengan kilau neon."),
    ANGEL_HALO("angel_halo", "Halo Cahaya", AccessoryCategory.ACCESSORY, 280L, "Halo emas bercahaya untuk kolektor sejati!");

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
    OBBY_CHAMP("sticker_obby", "Juara Obby Pelangi", "Taklukkan garis finis Obby Pelangi Mega", "obby"),
    TYCOON_BOSS("sticker_tycoon", "Bos Pabrik Boba", "Bangun patung raja di Tycoon Pabrik Boba", "tycoon"),
    DISASTER_HERO("sticker_disaster", "Pahlawan Bencana", "Bertahan dari seluruh gelombang bencana", "disaster"),
    PET_MASTER("sticker_pets", "Kolektor Pet Kristal", "Tetaskan pet & hancurkan permata raksasa", "pets"),
    TURBO_RACER("sticker_racing", "Pembalap Turbo", "Selesaikan balapan di Balap Kart Blox", "racing"),
    WORLD_CREATOR("sticker_sandbox", "Arsitek Dunia", "Bangun & mainkan duniamu di Studio Bangun", "sandbox"),
    CHEF_STAR("sticker_chef", "Koki Cilik Hebat", "Selesaikan kreasi di Dapur Kue Poko", "kitchen"),
    KIND_DOCTOR("sticker_doctor", "Dokter Penyayang", "Sembuhkan teman di Klinik Hewan", "clinic"),
    SMART_SHOPPER("sticker_shopper", "Pembelanja Cerdas", "Selesaikan daftar belanja di Pasar Buah", "market"),
    LITTLE_ARTIST("sticker_artist", "Seniman Pelangi", "Warnai karya indah di Studio Warna", "coloring"),
    SUPER_EXPLORER("sticker_explorer", "Penjelajah Bintang", "Kumpulkan 15 bintang petualangan", "all");

    companion object {
        fun fromId(raw: String?): PandaSticker? =
            entries.firstOrNull { it.id == raw }
    }
}

enum class WorldCategory(val label: String) {
    ALL("Semua"),
    OBBY("Obby"),
    TYCOON("Tycoon"),
    ACTION("Aksi"),
    SIMULATOR("Simulator"),
    CREATIVE("Kreatif"),
    ROLEPLAY("Roleplay")
}

enum class GameZone(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val howToPlay: String,
    val category: WorldCategory,
    val ratingPercent: Int,
    val activePlayersLabel: String,
    val rewardPreview: String
) {
    BLOX_THREE(
        id = "blox_three",
        title = "Arena Blox 3D (Three.js)",
        subtitle = "Classic Baseplate • Obby Melayang & Pabrik Tycoon!",
        description = "Dunia WebGL 3D penuh bergaya Roblox Classic Baseplate dengan bayangan real-time! Taklukkan Obby neon melayang (lengkap dengan Kill Bricks & Checkpoint) serta bangun Pabrik Tycoon dengan dropper, conveyor, dan tombol injak hijau!",
        howToPlay = "WASD/Joystick untuk berjalan, Spasi/Lompat untuk melompat, Klik-Kanan + Geser untuk putar kamera, dan Scroll untuk zoom!",
        category = WorldCategory.OBBY,
        ratingPercent = 99,
        activePlayersLabel = "4.2rb",
        rewardPreview = "+5 Bintang"
    ),
    OBBY(
        id = "obby",
        title = "Obby Pelangi Mega",
        subtitle = "Lompati menara blok & rintangan lava!",
        description = "Petualangan parkour 4 tahap di langit pelangi! Lewati platform bergerak, pantulan trampolin, hindari balok lava panas, dan sentuh bendera checkpoint.",
        howToPlay = "Gunakan tombol Kiri/Kanan & Lompat untuk melewati rintangan hingga portal finis!",
        category = WorldCategory.OBBY,
        ratingPercent = 98,
        activePlayersLabel = "2.4rb",
        rewardPreview = "+5 Bintang"
    ),
    TYCOON(
        id = "tycoon",
        title = "Tycoon Pabrik Boba",
        subtitle = "Bangun mesin & jadi miliarder boba!",
        description = "Jalankan pabrik boba & permen otomatis! Beli dropper, mesin pengolah x2, robot barista, hingga patung Raja Boba Emas.",
        howToPlay = "Kumpulkan uang dari konveyor berjalan lalu tekan tombol upgrade pabrik hingga level maksimal!",
        category = WorldCategory.TYCOON,
        ratingPercent = 97,
        activePlayersLabel = "3.1rb",
        rewardPreview = "+5 Bintang"
    ),
    DISASTER(
        id = "disaster",
        title = "Bertahan Bencana",
        subtitle = "Hadapi hujan meteor, banjir & angin topan!",
        description = "Uji ketangkasanmu di menara pulau! Panjat ke lantai atas saat air banjir naik, hindari bayangan meteor jatuh, dan bertahan saat badai datang.",
        howToPlay = "Gerakkan Poko & lompat ke tempat aman sebelum hitungan mundur setiap bencana berakhir!",
        category = WorldCategory.ACTION,
        ratingPercent = 96,
        activePlayersLabel = "1.9rb",
        rewardPreview = "+5 Bintang"
    ),
    PETS(
        id = "pets",
        title = "Simulator Pet Kristal",
        subtitle = "Tetaskan telur misteri & hancurkan permata!",
        description = "Kumpulkan teman hewan lucu dari Telur Padang Rumput dan Telur Kristal! Kirim tim pet-mu untuk menghancurkan peti harta dan permata raksasa.",
        howToPlay = "Ketuk peti atau kristal di arena agar pet menyerang dan kumpulkan permata untuk menetaskan telur baru!",
        category = WorldCategory.SIMULATOR,
        ratingPercent = 97,
        activePlayersLabel = "2.8rb",
        rewardPreview = "+4 Bintang"
    ),
    RACING(
        id = "racing",
        title = "Balap Kart Blox",
        subtitle = "Kebut 3 jalur dengan turbo & hindari rintangan!",
        description = "Pacu gokart Poko di lintasan arcade kecepatan tinggi! Kumpulkan koin emas, isi bar Nitro untuk melaju tak terhentikan, dan raih skor tertinggi.",
        howToPlay = "Pindah jalur Kiri/Kanan untuk menyalip, ambil petir Nitro, dan aktifkan Turbo saat penuh!",
        category = WorldCategory.ACTION,
        ratingPercent = 95,
        activePlayersLabel = "1.5rb",
        rewardPreview = "+5 Bintang"
    ),
    SANDBOX(
        id = "sandbox",
        title = "Studio Bangun Dunia",
        subtitle = "Rakit arena obby-mu sendiri lalu mainkan!",
        description = "Jadilah kreator seperti di studio game! Susun balok rumput, batu, trampolin, lava, dan koin, lalu tekan Mainkan untuk langsung melompat di peta buatanmu.",
        howToPlay = "Pilih kuas blok untuk membangun arena, pasang bendera finis, lalu tekan Mainkan Duniaku!",
        category = WorldCategory.CREATIVE,
        ratingPercent = 98,
        activePlayersLabel = "1.7rb",
        rewardPreview = "+4 Bintang"
    ),
    KITCHEN(
        id = "kitchen",
        title = "Dapur Kue Poko",
        subtitle = "Aduk adonan & hias kue stroberi lezat",
        description = "Masuki dapur ceria bersama Poko! Campur tepung, telur, dan susu, panggang hingga harum, lalu hias dengan stroberi dan krim manis.",
        howToPlay = "Ikuti langkah koki dari mengaduk adonan, memanggang, hingga menghias kue!",
        category = WorldCategory.ROLEPLAY,
        ratingPercent = 94,
        activePlayersLabel = "860",
        rewardPreview = "+3 Bintang"
    ),
    CLINIC(
        id = "clinic",
        title = "Klinik Hewan",
        subtitle = "Rawat kelinci & teman hutan lucu",
        description = "Jadilah dokter hewan penyayang! Periksa detak jantung, ukur suhu, dan berikan perawatan terbaik untuk teman-teman kecil di hutan.",
        howToPlay = "Pilih pasien hewan lalu gunakan alat medis ramah anak sesuai petunjuk!",
        category = WorldCategory.ROLEPLAY,
        ratingPercent = 93,
        activePlayersLabel = "720",
        rewardPreview = "+3 Bintang"
    ),
    MARKET(
        id = "market",
        title = "Pasar Buah Blox",
        subtitle = "Belanja buah segar & hitung pesanan",
        description = "Bantu Poko berbelanja di pasar buah warna-warni! Pilih buah segar sesuai daftar pesanan pelanggan dan hitung jumlahnya dengan tepat.",
        howToPlay = "Ketuk buah sesuai jumlah yang diminta di papan pesanan lalu tekan Selesai!",
        category = WorldCategory.ROLEPLAY,
        ratingPercent = 92,
        activePlayersLabel = "640",
        rewardPreview = "+3 Bintang"
    ),
    COLORING(
        id = "coloring",
        title = "Studio Warna",
        subtitle = "Gambar & warnai roket serta kastil",
        description = "Ekspresikan imajinasi di kanvas warna-warni! Pilih kuas pelangi dan warnai gambar roket angkasa, kastil dongeng, atau kota panda.",
        howToPlay = "Pilih palet warna di bawah lalu sentuh bagian gambar untuk mewarnainya!",
        category = WorldCategory.CREATIVE,
        ratingPercent = 94,
        activePlayersLabel = "910",
        rewardPreview = "+3 Bintang"
    );

    companion object {
        fun fromId(raw: String?): GameZone =
            entries.firstOrNull { it.id == raw } ?: OBBY
    }
}

@Keep
@IgnoreExtraProperties
data class PlayerProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pandaName: String = "Poko",
    val stars: Long = 0L,
    val coins: Long = 150L,
    val equippedAccessory: String = PandaAccessory.NONE.id,
    val unlockedAccessories: List<String> = listOf(PandaAccessory.NONE.id),
    val unlockedOutfitColors: List<String> = listOf(OutfitColor.OCEAN.id),
    val unlockedStickers: List<String> = emptyList(),
    val completedGamesCount: Long = 0L,
    val hapticsEnabled: Boolean = true,
    val avatarStyle: String = AvatarStyle.BLOCKY.id,
    val outfitColor: String = OutfitColor.OCEAN.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val zoneId: String = GameZone.OBBY.id,
    val title: String = "",
    val starsEarned: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null
)
