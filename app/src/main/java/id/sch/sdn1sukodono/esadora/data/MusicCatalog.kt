package id.sch.sdn1sukodono.esadora.data

enum class MusicSourceType { YOUTUBE_VIDEO, YOUTUBE_PLAYLIST, OFFLINE_AMBIENT, LOCAL_FILE }

data class MusicTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val category: String,
    val sourceType: MusicSourceType,
    val uriOrId: String = "",
    val ambientProfile: Int = 0
)

object MusicCatalog {
    val youtubeTracks: List<MusicTrack> = listOf(
        MusicTrack("4wWJNFWl99Q", "Top Hits Spotify 2026 Lagu Indonesia Terpopuler", "ARCHFVNKY", "2:06:42", "pop", MusicSourceType.YOUTUBE_VIDEO, "4wWJNFWl99Q"),
        MusicTrack("34PUV5pAvHM", "Lagu Santai Viral 2026 Pop Indonesia Terbaru", "Valovadinata", "2:08:12", "pop", MusicSourceType.YOUTUBE_VIDEO, "34PUV5pAvHM"),
        MusicTrack("bZEwYquV6Kg", "Pop Indonesia Akustik Santai Viral 2026", "Akustik Cantik", "1:18:33", "pop", MusicSourceType.YOUTUBE_VIDEO, "bZEwYquV6Kg"),
        MusicTrack("d-QRlNGVR_0", "Pop Indonesia Viral Hits Spotify TikTok 2026", "StarHits Music", "3:13:24", "pop", MusicSourceType.YOUTUBE_VIDEO, "d-QRlNGVR_0"),
        MusicTrack("gQlk_ghXK0U", "Kumpulan Pop Indonesia Terbaik 2026", "StarHits Music", "3:28:04", "pop", MusicSourceType.YOUTUBE_VIDEO, "gQlk_ghXK0U"),
        MusicTrack("mmkuC9IgfkE", "Best Hits Spotify Pop Indo Tanpa Iklan", "qsya cherissa", "1:12:11", "pop", MusicSourceType.YOUTUBE_VIDEO, "mmkuC9IgfkE"),
        MusicTrack("PL5lKZIPG4y2jL0HKYZfuxnzCLG-rxnMKq", "Lagu Indonesia Terbaru 2026 Semangat", "hagamusik", "LIVE PLAYLIST", "pop", MusicSourceType.YOUTUBE_PLAYLIST, "PL5lKZIPG4y2jL0HKYZfuxnzCLG-rxnMKq"),
        MusicTrack("PLFcGX84jKOu7DYhWdfpOfgDcEyRzTXFE9", "Spotify Top Hits Indonesia 2026", "#MusicCharts", "LIVE PLAYLIST", "pop", MusicSourceType.YOUTUBE_PLAYLIST, "PLFcGX84jKOu7DYhWdfpOfgDcEyRzTXFE9"),
        MusicTrack("kBvq5Pi73Qw", "Denny Caknan Full Album Terbaru 2026 2 Jam", "Melody Arila", "2:08:34", "denny", MusicSourceType.YOUTUBE_VIDEO, "kBvq5Pi73Qw"),
        MusicTrack("Udg6jEtA2Uo", "Denny Caknan — Pundhutna Rembulan, Pulung, Dahlia", "SAHABAT MUSIC PRO", "1:31:37", "denny", MusicSourceType.YOUTUBE_VIDEO, "Udg6jEtA2Uo"),
        MusicTrack("679ZdL5NdDE", "Denny Caknan — Negoro Angin Full Album 2026", "PlaylistQu", "1:00:40", "denny", MusicSourceType.YOUTUBE_VIDEO, "679ZdL5NdDE"),
        MusicTrack("VXC4Wkitgsk", "Full Album Denny Caknan Paling Populer 2026", "kicau terapi", "1:05:39", "denny", MusicSourceType.YOUTUBE_VIDEO, "VXC4Wkitgsk"),
        MusicTrack("j1jMmzVxXn4", "Denny Caknan Terbaru Viral Full Album", "Gerbang Impian", "1:12:02", "denny", MusicSourceType.YOUTUBE_VIDEO, "j1jMmzVxXn4"),
        MusicTrack("PLPZNgkDcsPLJmUbPehaAQeN3mHc0jHxND", "Lagu Denny Caknan Terbaru Updates", "DENNY CAKNAN Official", "LIVE PLAYLIST", "denny", MusicSourceType.YOUTUBE_PLAYLIST, "PLPZNgkDcsPLJmUbPehaAQeN3mHc0jHxND"),
        MusicTrack("PLcX5MYu-dQSxhh-wp0APpm8tNGDrHoX9E", "Negoro Angin — Denny Caknan Full Album", "Arry Harmoko", "LIVE PLAYLIST", "denny", MusicSourceType.YOUTUBE_PLAYLIST, "PLcX5MYu-dQSxhh-wp0APpm8tNGDrHoX9E"),
        MusicTrack("VRW928rEkSk", "Lagu Jawa Terbaru 2026 — 23 Lagu Pilihan", "NADAKARSA JAWA", "2:00:10", "koplo", MusicSourceType.YOUTUBE_VIDEO, "VRW928rEkSk"),
        MusicTrack("QJd4lR-gG3U", "20 Lagu Jawa Terpopuler 2026", "Mendoan Music", "1:37:50", "koplo", MusicSourceType.YOUTUBE_VIDEO, "QJd4lR-gG3U"),
        MusicTrack("WT9cykrkofE", "Cover Lagu Jawa Viral 2026 Full Album", "Harmoni Wengi", "1:52:57", "koplo", MusicSourceType.YOUTUBE_VIDEO, "WT9cykrkofE"),
        MusicTrack("P-kn5S0POIM", "Ajeng Febria Full Album Terbaru 2026", "Imajinasi Music", "1:59:26", "koplo", MusicSourceType.YOUTUBE_VIDEO, "P-kn5S0POIM"),
        MusicTrack("nsVcyJgLOuA", "Silvy Kumalasari Full Album Terbaru", "Raungan Musik", "1:58:46", "koplo", MusicSourceType.YOUTUBE_VIDEO, "nsVcyJgLOuA"),
        MusicTrack("Ip2TsRk9ZBk", "Niken Salindry Full Album Terbaru 2026", "ANEKA MUSIC", "1:18:55", "koplo", MusicSourceType.YOUTUBE_VIDEO, "Ip2TsRk9ZBk"),
        MusicTrack("5gj3BuTtUUg", "OM Adella Terbaru 2026 Full Album Koplo", "Sahabat Dangdut", "3:04:13", "koplo", MusicSourceType.YOUTUBE_VIDEO, "5gj3BuTtUUg"),
        MusicTrack("oo4G20VojGo", "Dangdut Koplo Viral Full Album", "Prigel FM", "1:25:28", "koplo", MusicSourceType.YOUTUBE_VIDEO, "oo4G20VojGo"),
        MusicTrack("lsSLQDCCh3k", "Ndarboy Genk Full Album Nonstop", "Dunia Difta", "1:44:25", "koplo", MusicSourceType.YOUTUBE_VIDEO, "lsSLQDCCh3k"),
        MusicTrack("FzGXsqGu1Bc", "Aftershine Full Album Nonstop", "Ceko Clip", "1:37:51", "koplo", MusicSourceType.YOUTUBE_VIDEO, "FzGXsqGu1Bc"),
        MusicTrack("PLogcvynW7LoW9Np0fUnLIhwX70TSxRS0e", "OM Adella Dangdut Koplo Terbaru", "MAMAS PLOGGER", "LIVE PLAYLIST", "koplo", MusicSourceType.YOUTUBE_PLAYLIST, "PLogcvynW7LoW9Np0fUnLIhwX70TSxRS0e"),
        MusicTrack("PckdaZogcu0", "Sheila On 7 Top Request Full Album Stream", "Sony Music ID", "3:24:11", "nostalgia", MusicSourceType.YOUTUBE_VIDEO, "PckdaZogcu0"),
        MusicTrack("b5Gmzmf6FLc", "Dewa 19, Sheila On 7, Padi — Pop 2000an", "Noctilyra", "2:37:43", "nostalgia", MusicSourceType.YOUTUBE_VIDEO, "b5Gmzmf6FLc"),
        MusicTrack("YAtJrkMltYs", "Dewa 19 Terpopuler Era 2000an", "Gemini", "1:12:16", "nostalgia", MusicSourceType.YOUTUBE_VIDEO, "YAtJrkMltYs"),
        MusicTrack("mGLqqER1pVQ", "Ungu Full Album Terbaik Pop 2000an", "KOTA MUSIK", "1:09:40", "nostalgia", MusicSourceType.YOUTUBE_VIDEO, "mGLqqER1pVQ"),
        MusicTrack("ij90flW_5xE", "Ungu Pilihan Terbaik 2000an", "Aphelios Muzik", "54:39", "nostalgia", MusicSourceType.YOUTUBE_VIDEO, "ij90flW_5xE"),
        MusicTrack("c18WZZa4KIA", "Coffee Shop Bookstore Jazz & Rain Ambience", "Calmed By Nature", "8:02:02", "jazz", MusicSourceType.YOUTUBE_VIDEO, "c18WZZa4KIA"),
        MusicTrack("JdtUUe7ZgGI", "Happy Jazz 24 Hours Work & Relax", "Coffee Jazz BGM", "24:00:08", "jazz", MusicSourceType.YOUTUBE_VIDEO, "JdtUUe7ZgGI"),
        MusicTrack("CBSlu_VMS9U", "Lofi Girl Jazz Cafe Mix [3 Hours]", "Lofi Girl", "3:01:05", "jazz", MusicSourceType.YOUTUBE_VIDEO, "CBSlu_VMS9U"),
        MusicTrack("72kUZ1LaI7U", "Cafe Music 4K Instrumental Piano Jazz", "Space Jazz", "3:39:24", "jazz", MusicSourceType.YOUTUBE_VIDEO, "72kUZ1LaI7U"),
        MusicTrack("mLMplkN_a-4", "Vintage Bossa Nova Covers Relaxing Jazz", "Bossa Nova Covers", "3:51:25", "jazz", MusicSourceType.YOUTUBE_VIDEO, "mLMplkN_a-4"),
        MusicTrack("qSk38oym3U4", "Calm Spring Jazz Coffee Shop", "Chill Jazz Station", "3:23:11", "jazz", MusicSourceType.YOUTUBE_VIDEO, "qSk38oym3U4"),
        MusicTrack("oZ2CxALP45w", "Smooth Jazz Saxophone for Work", "Dr.SaxLove", "3:04:25", "jazz", MusicSourceType.YOUTUBE_VIDEO, "oZ2CxALP45w"),
        MusicTrack("fBVtXuA-xB8", "Starbucks Smooth Jazz Collection", "Jazz & Bossa", "2:08:22", "jazz", MusicSourceType.YOUTUBE_VIDEO, "fBVtXuA-xB8"),
        MusicTrack("PmiQYhMXsBQ", "Lo-Fi Jazz Smooth Covers for Work", "Revibe", "1:55:51", "jazz", MusicSourceType.YOUTUBE_VIDEO, "PmiQYhMXsBQ"),
        MusicTrack("PLf2DDCqas4MYgCBkMykp8F0SHM5E7wvG1", "Starbucks Coffee Shop Jazz Playlist", "Coffee and Sunshine", "LIVE PLAYLIST", "jazz", MusicSourceType.YOUTUBE_PLAYLIST, "PLf2DDCqas4MYgCBkMykp8F0SHM5E7wvG1"),
        MusicTrack("PLebWsjyBkMP7zt7H8SnPrm14PgP6QpD4f", "Relaxing Piano Jazz & Cozy Cafe", "Relax Jazz Cafe", "LIVE PLAYLIST", "jazz", MusicSourceType.YOUTUBE_PLAYLIST, "PLebWsjyBkMP7zt7H8SnPrm14PgP6QpD4f")
    )
}
