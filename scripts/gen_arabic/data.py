# -*- coding: utf-8 -*-
# pool entries: "arab|latin|indonesia"
POOLS = {}
ORDERS = {}   # (tokens list, latin, indonesian)
TRICKS = {}   # (prompt, answer, [3 wrong], latin, hint, expl, d)
TITLES = {}

POOLS["arb-A-kom-01"] = """مَرْحَبًا|marhaban|Halo
صَبَاحُ الْخَيْرِ|shabaahul khair|Selamat pagi
مَسَاءُ الْخَيْرِ|masaa'ul khair|Selamat sore
شُكْرًا|syukran|Terima kasih
عَفْوًا|'afwan|Sama-sama
مَعَ السَّلَامَةِ|ma'as salaamah|Selamat jalan
أَنَا|anaa|Aku
أَنْتَ|anta|Kamu (laki-laki)
أَنْتِ|anti|Kamu (perempuan)
هُوَ|huwa|Dia (laki-laki)
هِيَ|hiya|Dia (perempuan)
اِسْمِيْ|ismii|Namaku
مَا|maa|Apa
مَنْ|man|Siapa
مَا اسْمُكَ؟|maa ismuka|Siapa namamu? (kepada laki-laki)
مَا اسْمُكِ؟|maa ismuki|Siapa namamu? (kepada perempuan)
مَنْ هُوَ؟|man huwa|Siapa dia? (laki-laki)
مَنْ هِيَ؟|man hiya|Siapa dia? (perempuan)"""
ORDERS["arb-A-kom-01"] = [
 (["مَرْحَبًا","اِسْمِيْ","أَحْمَدُ"],"marhaban ismii ahmadu","Halo, namaku Ahmad"),
 (["مَرْحَبًا","اِسْمِيْ","سِيْتِيْ"],"marhaban ismii siitii","Halo, namaku Siti"),
 (["مَرْحَبًا","أَنَا","فَاطِمَةُ"],"marhaban anaa faathimatu","Halo, aku Fatimah"),
]
TRICKS["arb-A-kom-01"] = [
 ("Kamu bertanya nama kepada seorang anak perempuan. Mana kalimat yang tepat?","مَا اسْمُكِ؟",["مَا اسْمُكَ؟","مَنْ هُوَ؟","مَنْ هِيَ؟"],"maa ismuki","Akhiran kasrah (ـكِ) dipakai untuk perempuan.","Untuk perempuan: مَا اسْمُكِ؟ (maa ismuki). Untuk laki-laki: مَا اسْمُكَ؟",2),
 ("Kamu bertanya nama kepada seorang anak laki-laki. Mana kalimat yang tepat?","مَا اسْمُكَ؟",["مَا اسْمُكِ؟","مَنْ هِيَ؟","مَنْ أَنْتِ؟"],"maa ismuka","Akhiran fathah (ـكَ) dipakai untuk laki-laki.","Untuk laki-laki: مَا اسْمُكَ؟ (maa ismuka).",2),
 ("Temanmu bertanya, \"مَا اسْمُكَ؟\" Jawaban yang tepat adalah ...","اِسْمِيْ أَحْمَدُ",["مَعَ السَّلَامَةِ","شُكْرًا","مَنْ هِيَ؟"],"ismii ahmadu","Dia bertanya namamu. Jawab dengan namamu.","اِسْمِيْ أَحْمَدُ berarti Namaku Ahmad.",2),
 ("Pagi hari kamu menyapa gurumu. Mana sapaan yang tepat?","صَبَاحُ الْخَيْرِ",["مَسَاءُ الْخَيْرِ","مَعَ السَّلَامَةِ","عَفْوًا"],"shabaahul khair","Shabaah artinya pagi.","صَبَاحُ الْخَيْرِ artinya Selamat pagi.",1),
 ("Temanmu berkata, \"شُكْرًا\". Kamu menjawab ...","عَفْوًا",["مَرْحَبًا","أَنَا","مَنْ"],"'afwan","Syukran = terima kasih. Jawabannya sama-sama.","عَفْوًا artinya Sama-sama.",2),
 ("Kamu menunjuk seorang anak perempuan. Kata ganti \"dia\" yang tepat adalah ...","هِيَ",["هُوَ","أَنْتَ","أَنَا"],"hiya","Hiya untuk perempuan, huwa untuk laki-laki.","هِيَ artinya dia (perempuan).",1),
 ("Kamu menunjuk Budi. Pertanyaan \"Siapa dia?\" yang tepat adalah ...","مَنْ هُوَ؟",["مَنْ هِيَ؟","مَا اسْمُكِ؟","مَا هٰذَا؟"],"man huwa","Budi laki-laki. Pakai huwa.","مَنْ هُوَ؟ untuk laki-laki, مَنْ هِيَ؟ untuk perempuan.",2),
]

POOLS["arb-A-kom-02"] = """أَبِيْ|abii|Ayahku
أُمِّيْ|ummii|Ibuku
أَخِيْ|akhii|Saudara laki-lakiku
أُخْتِيْ|ukhtii|Saudara perempuanku
جَدِّيْ|jaddii|Kakekku
جَدَّتِيْ|jaddatii|Nenekku
أُسْرَةٌ|usratun|Keluarga
وَلَدٌ|waladun|Anak laki-laki
بِنْتٌ|bintun|Anak perempuan
عَمِّيْ|'ammii|Pamanku (saudara ayah)
عَمَّتِيْ|'ammatii|Bibiku (saudari ayah)
خَالِيْ|khaalii|Pamanku (saudara ibu)
خَالَتِيْ|khaalatii|Bibiku (saudari ibu)
هُوَ أَبِيْ|huwa abii|Dia ayahku
هِيَ أُمِّيْ|hiya ummii|Dia ibuku"""
ORDERS["arb-A-kom-02"] = [
 (["هُوَ","أَخِيْ","أَحْمَدُ"],"huwa akhii ahmadu","Dia saudara laki-lakiku, Ahmad"),
 (["هِيَ","أُخْتِيْ","فَاطِمَةُ"],"hiya ukhtii faathimatu","Dia saudara perempuanku, Fatimah"),
 (["هٰذَا","جَدِّيْ","سَعِيْدٌ"],"haadzaa jaddii sa'iidun","Ini kakekku, Said"),
]
TRICKS["arb-A-kom-02"] = [
 ("Kamu menunjuk ibumu. Mana kalimat yang benar?","هِيَ أُمِّيْ",["هُوَ أُمِّيْ","هُوَ أَبِيْ","هِيَ أَبِيْ"],"hiya ummii","Ibu perempuan, jadi pakai hiya.","هِيَ أُمِّيْ artinya Dia ibuku.",2),
 ("Kamu menunjuk ayahmu. Mana kalimat yang benar?","هُوَ أَبِيْ",["هِيَ أَبِيْ","هِيَ أُمِّيْ","هُوَ أُمِّيْ"],"huwa abii","Ayah laki-laki, jadi pakai huwa.","هُوَ أَبِيْ artinya Dia ayahku.",2),
 ("Seseorang bertanya, \"مَنْ هِيَ؟\" Kamu menunjuk nenekmu. Jawabanmu ...","هِيَ جَدَّتِيْ",["هُوَ جَدَّتِيْ","هُوَ جَدِّيْ","هِيَ جَدِّيْ"],"hiya jaddatii","Nenek perempuan: hiya dan jaddatii.","هِيَ جَدَّتِيْ artinya Dia nenekku.",3),
 ("Pertanyaan \"مَنْ هُوَ؟\" dipakai untuk menanyakan ...","Seorang laki-laki",["Seorang perempuan","Sebuah benda","Sebuah tempat"],"man huwa","Huwa artinya dia laki-laki.","مَنْ هُوَ؟ artinya Siapa dia (laki-laki)?",2),
 ("Pertanyaan \"مَنْ هِيَ؟\" dipakai untuk menanyakan ...","Seorang perempuan",["Seorang laki-laki","Sebuah benda","Sebuah tempat"],"man hiya","Hiya artinya dia perempuan.","مَنْ هِيَ؟ artinya Siapa dia (perempuan)?",2),
 ("Kamu menunjuk kakekmu. Mana kalimat yang benar?","هُوَ جَدِّيْ",["هِيَ جَدِّيْ","هِيَ جَدَّتِيْ","هُوَ جَدَّتِيْ"],"huwa jaddii","Kakek laki-laki: huwa jaddii.","هُوَ جَدِّيْ artinya Dia kakekku.",3),
]

POOLS["arb-A-kom-03"] = """بَيْتٌ|baitun|Rumah
غُرْفَةٌ|ghurfatun|Kamar
بَابٌ|baabun|Pintu
نَافِذَةٌ|naafidzatun|Jendela
مَطْبَخٌ|math-bakhun|Dapur
حَدِيْقَةٌ|hadiiqatun|Kebun
مَدْرَسَةٌ|madrasatun|Madrasah (sekolah)
فَصْلٌ|fashlun|Kelas
كِتَابٌ|kitaabun|Buku
قَلَمٌ|qalamun|Pena
مِسْطَرَةٌ|mistharatun|Penggaris
حَقِيْبَةٌ|haqiibatun|Tas
سَبُّوْرَةٌ|sabbuuratun|Papan tulis
مُدَرِّسٌ|mudarrisun|Guru (laki-laki)
مُدَرِّسَةٌ|mudarrisatun|Guru (perempuan)
هٰذَا بَيْتٌ|haadzaa baitun|Ini sebuah rumah
هٰذِهِ مَدْرَسَةٌ|haadzihi madrasatun|Ini sebuah madrasah"""
ORDERS["arb-A-kom-03"] = [
 (["هٰذَا","كِتَابٌ","جَدِيْدٌ"],"haadzaa kitaabun jadiidun","Ini buku baru"),
 (["هٰذِهِ","حَقِيْبَةٌ","كَبِيْرَةٌ"],"haadzihi haqiibatun kabiiratun","Ini tas besar"),
 (["هٰذَا","بَيْتٌ","كَبِيْرٌ"],"haadzaa baitun kabiirun","Ini rumah besar"),
]
def _g(p, ans, wr, lat, ind, d=2, hint=None):
    return (p, ans, wr, lat, hint or "Lihat jenis kata bendanya: laki-laki pakai هٰذَا, perempuan pakai هٰذِهِ.", ind, d)
TRICKS["arb-A-kom-03"] = [
 _g("Kamu menunjuk sebuah buku. Mana kalimat yang benar?","هٰذَا كِتَابٌ",["هٰذِهِ كِتَابٌ","هٰذَا حَقِيْبَةٌ","هٰذِهِ قَلَمٌ"],"haadzaa kitaabun","هٰذَا كِتَابٌ artinya Ini sebuah buku. Kitaab termasuk kata laki-laki."),
 _g("Kamu menunjuk sebuah tas. Mana kalimat yang benar?","هٰذِهِ حَقِيْبَةٌ",["هٰذَا حَقِيْبَةٌ","هٰذِهِ كِتَابٌ","هٰذَا مِسْطَرَةٌ"],"haadzihi haqiibatun","هٰذِهِ حَقِيْبَةٌ artinya Ini sebuah tas. Haqiibah termasuk kata perempuan (berakhir ة)."),
 _g("Kamu menunjuk sebuah pena. Mana kalimat yang benar?","هٰذَا قَلَمٌ",["هٰذِهِ قَلَمٌ","هٰذَا مِسْطَرَةٌ","هٰذِهِ حَقِيْبَةٌ"],"haadzaa qalamun","هٰذَا قَلَمٌ artinya Ini sebuah pena.",3),
 _g("Kamu menunjuk sebuah madrasah. Mana kalimat yang benar?","هٰذِهِ مَدْرَسَةٌ",["هٰذَا مَدْرَسَةٌ","هٰذَا بَابٌ","هٰذِهِ بَابٌ"],"haadzihi madrasatun","هٰذِهِ مَدْرَسَةٌ artinya Ini sebuah madrasah."),
 _g("Kamu menunjuk sebuah pintu. Mana kalimat yang benar?","هٰذَا بَابٌ",["هٰذِهِ بَابٌ","هٰذَا نَافِذَةٌ","هٰذِهِ غُرْفَةٌ"],"haadzaa baabun","هٰذَا بَابٌ artinya Ini sebuah pintu.",3),
 _g("Kamu menunjuk sebuah jendela. Mana kalimat yang benar?","هٰذِهِ نَافِذَةٌ",["هٰذَا نَافِذَةٌ","هٰذِهِ بَابٌ","هٰذَا مَطْبَخٌ"],"haadzihi naafidzatun","هٰذِهِ نَافِذَةٌ artinya Ini sebuah jendela."),
 ("Kata benda yang berakhiran ة (ta marbuthah) biasanya memakai kata tunjuk ...","هٰذِهِ",["هٰذَا","هُوَ","مَنْ"],"haadzihi","Ta marbuthah (ة) biasanya tanda kata perempuan.","Kata berakhiran ة biasanya perempuan, jadi memakai هٰذِهِ.",3),
]

POOLS["arb-A-kom-04"] = """هِوَايَةٌ|hiwaayatun|Hobi
الْقِرَاءَةُ|al-qiraa'atu|Membaca
الرَّسْمُ|ar-rasmu|Menggambar
السِّبَاحَةُ|as-sibaahatu|Berenang
تُفَّاحَةٌ|tuffaahatun|Apel
مَوْزَةٌ|mawzatun|Pisang
بُرْتُقَالَةٌ|burtuqaalatun|Jeruk
عِنَبٌ|'inabun|Anggur
أَنَانَاسٌ|anaanaasun|Nanas
أَحْمَرُ|ahmaru|Merah
أَزْرَقُ|azraqu|Biru
أَصْفَرُ|ashfaru|Kuning
أَخْضَرُ|akhdharu|Hijau
أَبْيَضُ|abyadhu|Putih
أَسْوَدُ|aswadu|Hitam
مَا هِوَايَتُكَ؟|maa hiwaayatuka|Apa hobimu? (kepada laki-laki)
مَا هِوَايَتُكِ؟|maa hiwaayatuki|Apa hobimu? (kepada perempuan)"""
ORDERS["arb-A-kom-04"] = [
 (["مَا","هِوَايَتُكَ","يَا","أَحْمَدُ"],"maa hiwaayatuka yaa ahmadu","Apa hobimu, Ahmad?"),
 (["هٰذِهِ","تُفَّاحَةٌ","حَمْرَاءُ"],"haadzihi tuffaahatun hamraa'u","Ini apel merah"),
 (["هٰذَا","قَلَمٌ","أَزْرَقُ"],"haadzaa qalamun azraqu","Ini pena biru"),
 (["هٰذِهِ","مَوْزَةٌ","صَفْرَاءُ"],"haadzihi mawzatun shafraa'u","Ini pisang kuning"),
]
TRICKS["arb-A-kom-04"] = [
 ("Apel (تُفَّاحَةٌ) itu merah. Mana tulisan yang benar?","تُفَّاحَةٌ حَمْرَاءُ",["تُفَّاحَةٌ أَحْمَرُ","تُفَّاحَةٌ زَرْقَاءُ","تُفَّاحَةٌ صَفْرَاءُ"],"tuffaahatun hamraa'u","Kata perempuan memakai warna bentuk perempuan (ـاءُ).","Untuk kata perempuan, warna merah: حَمْرَاءُ.",3),
 ("Pena (قَلَمٌ) itu hitam. Mana tulisan yang benar?","قَلَمٌ أَسْوَدُ",["قَلَمٌ سَوْدَاءُ","قَلَمٌ أَبْيَضُ","قَلَمٌ أَصْفَرُ"],"qalamun aswadu","Kata laki-laki memakai warna bentuk laki-laki.","Untuk kata laki-laki, warna hitam: أَسْوَدُ.",3),
 ("Kamu bertanya hobi kepada seorang anak perempuan. Mana yang tepat?","مَا هِوَايَتُكِ؟",["مَا هِوَايَتُكَ؟","مَا اسْمُكِ؟","مَنْ هِيَ؟"],"maa hiwaayatuki","Akhiran kasrah (ـكِ) untuk perempuan.","مَا هِوَايَتُكِ؟ artinya Apa hobimu (perempuan)?",2),
 ("Hobimu menggambar. Mana jawaban yang tepat?","هِوَايَتِيْ الرَّسْمُ",["هِوَايَتِيْ الْقِرَاءَةُ","هِوَايَتِيْ السِّبَاحَةُ","مَا هِوَايَتُكَ؟"],"hiwaayatii ar-rasmu","Rasm artinya menggambar.","هِوَايَتِيْ الرَّسْمُ artinya Hobiku menggambar.",2),
 ("Hobimu berenang. Mana jawaban yang tepat?","هِوَايَتِيْ السِّبَاحَةُ",["هِوَايَتِيْ الرَّسْمُ","هِوَايَتِيْ الْقِرَاءَةُ","مَا هِوَايَتُكِ؟"],"hiwaayatii as-sibaahatu","Sibaahah artinya berenang.","هِوَايَتِيْ السِّبَاحَةُ artinya Hobiku berenang.",2),
 ("Mana tulisan Arab untuk warna putih?","أَبْيَضُ",["أَسْوَدُ","أَصْفَرُ","أَخْضَرُ"],"abyadhu","Putih adalah warna seperti kertas.","أَبْيَضُ artinya putih.",1),
]

POOLS["arb-A-kom-05"] = """سَيَّارَةٌ|sayyaaratun|Mobil
دَرَّاجَةٌ|darraajatun|Sepeda
قِطَارٌ|qithaarun|Kereta api
طَائِرَةٌ|thaa'iratun|Pesawat
سَفِيْنَةٌ|safiinatun|Kapal
حَافِلَةٌ|haafilatun|Bus
بَحْرٌ|bahrun|Laut
جَبَلٌ|jabalun|Gunung
نَهْرٌ|nahrun|Sungai
قَمَرٌ|qamarun|Bulan
سَمَاءٌ|samaa'un|Langit
شَجَرَةٌ|syajaratun|Pohon
زَهْرَةٌ|zahratun|Bunga
مَا ذٰلِكَ؟|maa dzaalika|Itu apa? (benda laki-laki, jauh)
مَا تِلْكَ؟|maa tilka|Itu apa? (benda perempuan, jauh)"""
ORDERS["arb-A-kom-05"] = [
 (["ذٰلِكَ","بَحْرٌ","وَاسِعٌ"],"dzaalika bahrun waasi'un","Itu laut yang luas"),
 (["تِلْكَ","سَيَّارَةٌ","جَمِيْلَةٌ"],"tilka sayyaaratun jamiilatun","Itu mobil yang bagus"),
 (["ذٰلِكَ","قِطَارٌ","كَبِيْرٌ"],"dzaalika qithaarun kabiirun","Itu kereta api yang besar"),
 (["تِلْكَ","حَدِيْقَةٌ","جَمِيْلَةٌ"],"tilka hadiiqatun jamiilatun","Itu kebun yang indah"),
]
def _t(p, ans, wr, lat, ind, d=2):
    return (p, ans, wr, lat, "Kata benda laki-laki pakai ذٰلِكَ. Kata benda perempuan pakai تِلْكَ.", ind, d)
TRICKS["arb-A-kom-05"] = [
 _t("Kamu menunjuk kereta api yang jauh. Mana kalimat yang benar?","ذٰلِكَ قِطَارٌ",["تِلْكَ قِطَارٌ","ذٰلِكَ سَيَّارَةٌ","تِلْكَ بَحْرٌ"],"dzaalika qithaarun","ذٰلِكَ قِطَارٌ artinya Itu kereta api."),
 _t("Kamu menunjuk mobil yang jauh. Mana kalimat yang benar?","تِلْكَ سَيَّارَةٌ",["ذٰلِكَ سَيَّارَةٌ","تِلْكَ قِطَارٌ","ذٰلِكَ نَهْرٌ"],"tilka sayyaaratun","تِلْكَ سَيَّارَةٌ artinya Itu mobil."),
 _t("Kamu menunjuk laut yang jauh. Mana kalimat yang benar?","ذٰلِكَ بَحْرٌ",["تِلْكَ بَحْرٌ","ذٰلِكَ طَائِرَةٌ","تِلْكَ شَجَرَةٌ"],"dzaalika bahrun","ذٰلِكَ بَحْرٌ artinya Itu laut.",3),
 _t("Kamu menunjuk pohon yang jauh. Mana kalimat yang benar?","تِلْكَ شَجَرَةٌ",["ذٰلِكَ شَجَرَةٌ","تِلْكَ جَبَلٌ","ذٰلِكَ زَهْرَةٌ"],"tilka syajaratun","تِلْكَ شَجَرَةٌ artinya Itu pohon.",3),
 _t("Kamu menunjuk gunung yang jauh. Mana kalimat yang benar?","ذٰلِكَ جَبَلٌ",["تِلْكَ جَبَلٌ","ذٰلِكَ دَرَّاجَةٌ","تِلْكَ سَفِيْنَةٌ"],"dzaalika jabalun","ذٰلِكَ جَبَلٌ artinya Itu gunung."),
 _t("Kamu menunjuk pesawat yang jauh. Mana kalimat yang benar?","تِلْكَ طَائِرَةٌ",["ذٰلِكَ طَائِرَةٌ","تِلْكَ نَهْرٌ","ذٰلِكَ قَمَرٌ"],"tilka thaa'iratun","تِلْكَ طَائِرَةٌ artinya Itu pesawat.",3),
 _t("Kamu menunjuk sungai yang jauh. Mana kalimat yang benar?","ذٰلِكَ نَهْرٌ",["تِلْكَ نَهْرٌ","ذٰلِكَ حَافِلَةٌ","تِلْكَ زَهْرَةٌ"],"dzaalika nahrun","ذٰلِكَ نَهْرٌ artinya Itu sungai."),
]

POOLS["arb-A-ket-01"] = """هٰذَا بَيْتٌ|haadzaa baitun|Ini sebuah rumah
هٰذِهِ مَدْرَسَةٌ|haadzihi madrasatun|Ini sebuah madrasah
هُوَ أَبِيْ|huwa abii|Dia ayahku
هِيَ أُمِّيْ|hiya ummii|Dia ibuku
اِسْمِيْ أَحْمَدُ|ismii ahmadu|Namaku Ahmad
اِسْمِيْ فَاطِمَةُ|ismii faathimatu|Namaku Fatimah
تِلْكَ سَيَّارَةٌ|tilka sayyaaratun|Itu sebuah mobil
ذٰلِكَ بَحْرٌ|dzaalika bahrun|Itu sebuah laut
هٰذَا قَلَمٌ أَزْرَقُ|haadzaa qalamun azraqu|Ini pena biru
هٰذِهِ تُفَّاحَةٌ حَمْرَاءُ|haadzihi tuffaahatun hamraa'u|Ini apel merah
هِوَايَتِيْ الْقِرَاءَةُ|hiwaayatii al-qiraa'atu|Hobiku membaca
مَرْحَبًا يَا بُوْدِيْ|marhaban yaa buudii|Halo, Budi
مَنْ هٰذَا؟|man haadzaa|Siapa ini? (laki-laki)
مَنْ هٰذِهِ؟|man haadzihi|Siapa ini? (perempuan)"""
ORDERS["arb-A-ket-01"] = [
 (["هٰذَا","بَيْتِيْ"],"","") ][:0] + [
 (["مَرْحَبًا","يَا","بُوْدِيْ"],"marhaban yaa buudii","Halo, Budi"),
 (["هِيَ","أُمِّيْ","سِيْتِيْ"],"hiya ummii siitii","Dia ibuku, Siti"),
 (["تِلْكَ","سَيَّارَةٌ","حَمْرَاءُ"],"tilka sayyaaratun hamraa'u","Itu mobil merah"),
]
TRICKS["arb-A-ket-01"] = [
 ("Kalimat mana yang cocok untuk menunjuk ayahmu?","هُوَ أَبِيْ",["هِيَ أُمِّيْ","هٰذِهِ مَدْرَسَةٌ","تِلْكَ سَيَّارَةٌ"],"huwa abii","Ayah laki-laki. Pakai huwa.","هُوَ أَبِيْ artinya Dia ayahku.",1),
 ("Kalimat mana yang cocok untuk menunjuk ibumu?","هِيَ أُمِّيْ",["هُوَ أَبِيْ","هٰذَا بَيْتٌ","ذٰلِكَ بَحْرٌ"],"hiya ummii","Ibu perempuan. Pakai hiya.","هِيَ أُمِّيْ artinya Dia ibuku.",1),
 ("Pagi hari kamu bertemu Budi. Kalimat mana yang tepat?","صَبَاحُ الْخَيْرِ يَا بُوْدِيْ",["مَسَاءُ الْخَيْرِ يَا بُوْدِيْ","مَعَ السَّلَامَةِ يَا بُوْدِيْ","عَفْوًا يَا بُوْدِيْ"],"shabaahul khair yaa buudii","Shabaah artinya pagi.","Selamat pagi, Budi.",2),
 ("Kamu bertanya tentang seorang anak perempuan. Mana yang tepat?","مَنْ هٰذِهِ؟",["مَنْ هٰذَا؟","مَا هٰذَا؟","مَا تِلْكَ؟"],"man haadzihi","هٰذِهِ untuk perempuan.","مَنْ هٰذِهِ؟ artinya Siapa ini (perempuan)?",2),
 ("Kamu menunjuk sebuah tempat belajar. Mana kalimat yang cocok?","هٰذِهِ مَدْرَسَةٌ",["هٰذَا بَيْتٌ","ذٰلِكَ بَحْرٌ","تِلْكَ سَيَّارَةٌ"],"haadzihi madrasatun","Madrasah adalah tempat belajar.","هٰذِهِ مَدْرَسَةٌ artinya Ini sebuah madrasah.",1),
 ("Kamu ingin mengatakan \"Itu laut\". Mana yang benar?","ذٰلِكَ بَحْرٌ",["تِلْكَ بَحْرٌ","هٰذِهِ بَحْرٌ","تِلْكَ سَيَّارَةٌ"],"dzaalika bahrun","Bahr kata laki-laki, pakai dzaalika.","ذٰلِكَ بَحْرٌ artinya Itu laut.",3),
]

POOLS["arb-B-kom-01"] = """دَرْسٌ|darsun|Pelajaran
اللُّغَةُ الْعَرَبِيَّةُ|al-lughatul 'arabiyyah|Bahasa Arab
الرِّيَاضِيَّاتُ|ar-riyaadhiyyaat|Matematika
جَامُوْسٌ|jaamuusun|Kerbau
دَجَاجَةٌ|dajaajatun|Ayam betina
بَقَرَةٌ|baqaratun|Sapi
حِصَانٌ|hishaanun|Kuda
قِطَّةٌ|qitthatun|Kucing
كَلْبٌ|kalbun|Anjing
عُصْفُوْرٌ|'ushfuurun|Burung pipit
سَمَكَةٌ|samakatun|Ikan
فِيْلٌ|fiilun|Gajah
أَسَدٌ|asadun|Singa
خَرُوْفٌ|kharuufun|Domba
مَا ذٰلِكَ؟|maa dzaalika|Itu apa? (benda laki-laki)
مَا تِلْكَ؟|maa tilka|Itu apa? (benda perempuan)
مَا دَرْسُنَا الْآنَ؟|maa darsunal aana|Pelajaran kita sekarang apa?
هٰذَا دَرْسُ اللُّغَةِ الْعَرَبِيَّةِ|haadzaa darsul lughatil 'arabiyyah|Ini pelajaran Bahasa Arab"""
ORDERS["arb-B-kom-01"] = [
 (["هٰذَا","دَرْسُ","اللُّغَةِ","الْعَرَبِيَّةِ"],"haadzaa darsul lughatil 'arabiyyah","Ini pelajaran Bahasa Arab"),
 (["مَا","دَرْسُنَا","الْآنَ"],"maa darsunal aana","Pelajaran kita sekarang apa?"),
 (["ذٰلِكَ","أَسَدٌ","كَبِيْرٌ"],"dzaalika asadun kabiirun","Itu singa yang besar"),
 (["تِلْكَ","دَجَاجَةٌ","صَغِيْرَةٌ"],"tilka dajaajatun shaghiiratun","Itu ayam betina yang kecil"),
]
TRICKS["arb-B-kom-01"] = [
 _t("Kamu menunjuk seekor kerbau. Mana kalimat yang benar?","ذٰلِكَ جَامُوْسٌ",["تِلْكَ جَامُوْسٌ","ذٰلِكَ دَجَاجَةٌ","تِلْكَ حِصَانٌ"],"dzaalika jaamuusun","ذٰلِكَ جَامُوْسٌ artinya Itu kerbau."),
 _t("Kamu menunjuk seekor ayam betina. Mana kalimat yang benar?","تِلْكَ دَجَاجَةٌ",["ذٰلِكَ دَجَاجَةٌ","تِلْكَ كَلْبٌ","ذٰلِكَ فِيْلٌ"],"tilka dajaajatun","تِلْكَ دَجَاجَةٌ artinya Itu ayam betina."),
 _t("Kamu menunjuk seekor sapi. Mana kalimat yang benar?","تِلْكَ بَقَرَةٌ",["ذٰلِكَ بَقَرَةٌ","تِلْكَ خَرُوْفٌ","ذٰلِكَ أَسَدٌ"],"tilka baqaratun","تِلْكَ بَقَرَةٌ artinya Itu sapi.",3),
 _t("Kamu menunjuk seekor kuda. Mana kalimat yang benar?","ذٰلِكَ حِصَانٌ",["تِلْكَ حِصَانٌ","ذٰلِكَ سَمَكَةٌ","تِلْكَ قِطَّةٌ"],"dzaalika hishaanun","ذٰلِكَ حِصَانٌ artinya Itu kuda."),
 _t("Kamu menunjuk seekor kucing. Mana kalimat yang benar?","تِلْكَ قِطَّةٌ",["ذٰلِكَ قِطَّةٌ","تِلْكَ كَلْبٌ","ذٰلِكَ عُصْفُوْرٌ"],"tilka qitthatun","تِلْكَ قِطَّةٌ artinya Itu kucing.",3),
 _t("Kamu menunjuk seekor gajah. Mana kalimat yang benar?","ذٰلِكَ فِيْلٌ",["تِلْكَ فِيْلٌ","ذٰلِكَ بَقَرَةٌ","تِلْكَ سَمَكَةٌ"],"dzaalika fiilun","ذٰلِكَ فِيْلٌ artinya Itu gajah."),
 ("Kamu ditanya, \"هَلْ تِلْكَ سَمَكَةٌ؟\" Ternyata memang ikan. Jawaban yang benar adalah ...","نَعَمْ، تِلْكَ سَمَكَةٌ",["لَا، تِلْكَ سَمَكَةٌ","نَعَمْ، ذٰلِكَ سَمَكَةٌ","لَا، ذٰلِكَ سَمَكَةٌ"],"na'am tilka samakatun","Na'am = ya. Samakah perempuan, jadi pakai tilka.","نَعَمْ، تِلْكَ سَمَكَةٌ artinya Ya, itu ikan.",3),
]

POOLS["arb-B-kom-02"] = """صُدَاعٌ|shudaa'un|Sakit kepala
سُعَالٌ|su'aalun|Batuk
حُمَّى|hummaa|Demam
أَلَمُ الْأَسْنَانِ|alamul asnaan|Sakit gigi
أَلَمُ الْبَطْنِ|alamul bathn|Sakit perut
مَرِيْضٌ|mariidhun|Sakit (laki-laki)
مَرِيْضَةٌ|mariidhatun|Sakit (perempuan)
طَبِيْبٌ|thabiibun|Dokter
دَوَاءٌ|dawaa'un|Obat
رِيَاضَةٌ|riyaadhatun|Olahraga
كُرَةُ الْقَدَمِ|kuratul qadam|Sepak bola
كُرَةُ السَّلَّةِ|kuratus sallah|Bola basket
الْجَرْيُ|al-jaryu|Berlari
مَا الَّذِيْ أَصَابَكَ؟|maa alladzii ashaabaka|Kamu kenapa? (laki-laki)
أَصَابَنِي الصُّدَاعُ|ashaabanish shudaa'u|Aku sakit kepala
أُحِبُّ السِّبَاحَةَ|uhibbus sibaahah|Aku suka berenang
يُحِبُّ أَحْمَدُ كُرَةَ الْقَدَمِ|yuhibbu ahmadu kuratal qadam|Ahmad suka sepak bola"""
ORDERS["arb-B-kom-02"] = [
 (["يُحِبُّ","أَحْمَدُ","كُرَةَ","الْقَدَمِ"],"yuhibbu ahmadu kuratal qadam","Ahmad suka sepak bola"),
 (["مَا","الَّذِيْ","أَصَابَكَ"],"maa alladzii ashaabaka","Kamu kenapa?"),
 (["مَاذَا","تُحِبُّ","يَا","أَحْمَدُ"],"maadzaa tuhibbu yaa ahmadu","Kamu suka apa, Ahmad?"),
 (["أَصَابَنِي","أَلَمُ","الْأَسْنَانِ"],"ashaabanii alamul asnaan","Aku sakit gigi"),
]
TRICKS["arb-B-kom-02"] = [
 ("Kamu ditanya, \"مَاذَا تُحِبُّ؟\" Kamu suka berlari. Jawaban yang tepat adalah ...","أُحِبُّ الْجَرْيَ",["أَصَابَنِي الصُّدَاعُ","مَا الَّذِيْ أَصَابَكَ؟","مَنْ هُوَ؟"],"uhibbul jarya","Uhibbu artinya aku suka.","أُحِبُّ الْجَرْيَ artinya Aku suka berlari.",2),
 ("Gigimu sakit. Apa yang kamu katakan kepada dokter?","أَصَابَنِي أَلَمُ الْأَسْنَانِ",["أَصَابَنِي الصُّدَاعُ","أَصَابَنِي السُّعَالُ","أَصَابَنِي أَلَمُ الْبَطْنِ"],"ashaabanii alamul asnaan","Asnaan artinya gigi.","أَصَابَنِي أَلَمُ الْأَسْنَانِ artinya Aku sakit gigi.",2),
 ("Kamu batuk. Apa yang kamu katakan kepada dokter?","أَصَابَنِي السُّعَالُ",["أَصَابَنِي الصُّدَاعُ","أَصَابَنِي أَلَمُ الْبَطْنِ","أَصَابَنِي أَلَمُ الْأَسْنَانِ"],"ashaabanis su'aalu","Su'aal artinya batuk.","أَصَابَنِي السُّعَالُ artinya Aku batuk.",2),
 ("Kamu demam. Apa yang kamu katakan kepada dokter?","أَصَابَتْنِي الْحُمَّى",["أَصَابَنِي الصُّدَاعُ","أَصَابَنِي السُّعَالُ","أَصَابَنِي أَلَمُ الْبَطْنِ"],"ashaabatnil hummaa","Hummaa artinya demam.","أَصَابَتْنِي الْحُمَّى artinya Aku demam.",3),
 ("Kamu bertanya kepada temanmu perempuan yang sakit. Mana yang tepat?","مَا الَّذِيْ أَصَابَكِ؟",["مَا الَّذِيْ أَصَابَكَ؟","مَا اسْمُكِ؟","مَنْ هِيَ؟"],"maa alladzii ashaabaki","Akhiran kasrah (ـكِ) untuk perempuan.","مَا الَّذِيْ أَصَابَكِ؟ artinya Kamu kenapa (perempuan)?",3),
 ("Fatimah sedang sakit. Mana kalimat yang benar?","فَاطِمَةُ مَرِيْضَةٌ",["فَاطِمَةُ مَرِيْضٌ","فَاطِمَةُ طَبِيْبٌ","فَاطِمَةُ دَوَاءٌ"],"faathimatu mariidhatun","Fatimah perempuan. Sifatnya berakhiran ة.","فَاطِمَةُ مَرِيْضَةٌ artinya Fatimah sakit.",2),
 ("Ahmad sedang sakit. Mana kalimat yang benar?","أَحْمَدُ مَرِيْضٌ",["أَحْمَدُ مَرِيْضَةٌ","أَحْمَدُ طَبِيْبَةٌ","أَحْمَدُ دَوَاءٌ"],"ahmadu mariidhun","Ahmad laki-laki. Pakai mariidh tanpa ة.","أَحْمَدُ مَرِيْضٌ artinya Ahmad sakit.",2),
]

POOLS["arb-B-kom-03"] = """عُنْوَانٌ|'unwaanun|Alamat
شَارِعٌ|syaari'un|Jalan
مَدِيْنَةٌ|madiinatun|Kota
قَرْيَةٌ|qaryatun|Desa
مِهْنَةٌ|mihnatun|Pekerjaan
مُهَنْدِسٌ|muhandisun|Insinyur
طَيَّارٌ|thayyaarun|Pilot
شُرْطِيٌّ|syurthiyyun|Polisi
فَلَّاحٌ|fallaahun|Petani
تَاجِرٌ|taajirun|Pedagang
مُوَظَّفٌ|muwazhzhafun|Pegawai
سَائِقٌ|saa'iqun|Sopir
إِنْدُوْنِيْسِيٌّ|induunisiyyun|Orang Indonesia (laki-laki)
مِنْ أَيْنَ أَنْتَ؟|min aina anta|Kamu berasal dari mana? (laki-laki)
أَنَا مِنْ إِنْدُوْنِيْسِيَا|anaa min induunisiyaa|Aku berasal dari Indonesia
مَا مِهْنَتُكَ؟|maa mihnatuka|Apa pekerjaanmu? (laki-laki)
أُرِيْدُ أَنْ أَكُوْنَ طَبِيْبًا|uriidu an akuuna thabiiban|Aku ingin menjadi dokter"""
ORDERS["arb-B-kom-03"] = [
 (["أَنَا","مِنْ","إِنْدُوْنِيْسِيَا"],"anaa min induunisiyaa","Aku berasal dari Indonesia"),
 (["هَلْ","أَنْتَ","مُدَرِّسٌ"],"hal anta mudarrisun","Apakah kamu guru?"),
 (["أُرِيْدُ","أَنْ","أَكُوْنَ","طَبِيْبًا"],"uriidu an akuuna thabiiban","Aku ingin menjadi dokter"),
 (["مِنْ","أَيْنَ","أَنْتَ"],"min aina anta","Kamu berasal dari mana?"),
]
TRICKS["arb-B-kom-03"] = [
 ("Kamu ditanya, \"مَا مِهْنَتُكَ؟\" Kamu seorang petani. Jawaban yang tepat adalah ...","أَنَا فَلَّاحٌ",["أَنَا طَيَّارٌ","أَنَا تَاجِرٌ","أَنَا سَائِقٌ"],"anaa fallaahun","Fallaah artinya petani.","أَنَا فَلَّاحٌ artinya Aku seorang petani.",2),
 ("Kamu ditanya, \"هَلْ أَنْتَ مُدَرِّسٌ؟\" Kamu bukan guru, kamu pegawai. Jawabanmu ...","لَا، أَنَا مُوَظَّفٌ",["نَعَمْ، أَنَا مُوَظَّفٌ","لَا، أَنَا مُدَرِّسٌ","نَعَمْ، أَنَا مُدَرِّسٌ"],"laa, anaa muwazhzhafun","Laa artinya tidak.","لَا، أَنَا مُوَظَّفٌ artinya Bukan, aku pegawai.",3),
 ("Cita-citamu menjadi pilot. Mana kalimat yang benar?","أُرِيْدُ أَنْ أَكُوْنَ طَيَّارًا",["أُرِيْدُ أَنْ أَكُوْنَ طَبِيْبًا","أُرِيْدُ أَنْ أَكُوْنَ مُهَنْدِسًا","أُرِيْدُ أَنْ أَكُوْنَ شُرْطِيًّا"],"uriidu an akuuna thayyaaran","Thayyaar artinya pilot.","أُرِيْدُ أَنْ أَكُوْنَ طَيَّارًا artinya Aku ingin menjadi pilot.",3),
 ("Kamu ditanya, \"مِنْ أَيْنَ أَنْتَ؟\" Kamu dari Indonesia. Jawabanmu ...","أَنَا مِنْ إِنْدُوْنِيْسِيَا",["مَا مِهْنَتُكَ؟","أَنَا فَلَّاحٌ","أُرِيْدُ أَنْ أَكُوْنَ طَبِيْبًا"],"anaa min induunisiyaa","Min artinya dari.","أَنَا مِنْ إِنْدُوْنِيْسِيَا artinya Aku dari Indonesia.",2),
 ("Kamu ingin menanyakan alamat temanmu. Mana yang tepat?","مَا عُنْوَانُكَ؟",["مَا مِهْنَتُكَ؟","مَا اسْمُكَ؟","مِنْ أَيْنَ أَنْتَ؟"],"maa 'unwaanuka","'Unwaan artinya alamat.","مَا عُنْوَانُكَ؟ artinya Apa alamatmu?",2),
 ("Kamu ingin menanyakan pekerjaan pamanmu. Mana yang tepat?","مَا مِهْنَتُكَ؟",["مَا عُنْوَانُكَ؟","مَا اسْمُكَ؟","مِنْ أَيْنَ أَنْتَ؟"],"maa mihnatuka","Mihnah artinya pekerjaan.","مَا مِهْنَتُكَ؟ artinya Apa pekerjaanmu?",2),
]

POOLS["arb-B-ket-01"] = """صَدِيْقٌ|shadiiqun|Teman (laki-laki)
صَدِيْقَةٌ|shadiiqatun|Teman (perempuan)
زَهْرَةٌ|zahratun|Bunga
شَجَرَةٌ|syajaratun|Pohon
عُشْبٌ|'usybun|Rumput
فَرَاشَةٌ|faraasyatun|Kupu-kupu
نَحْلَةٌ|nahlatun|Lebah
مِقْعَدٌ|miq'adun|Bangku
مَنْ هٰذَا؟|man haadzaa|Siapa ini? (laki-laki)
مَنْ هٰذِهِ؟|man haadzihi|Siapa ini? (perempuan)
هٰذَا هُوَ أَحْمَدُ|haadzaa huwa ahmadu|Ini dia, Ahmad
هُوَ صَدِيْقِيْ|huwa shadiiqii|Dia temanku (laki-laki)
هِيَ صَدِيْقَتِيْ|hiya shadiiqatii|Dia temanku (perempuan)
هَلْ تِلْكَ تُفَّاحَةٌ؟|hal tilka tuffaahatun|Apakah itu sebuah apel?
نَعَمْ، تِلْكَ تُفَّاحَةٌ|na'am tilka tuffaahatun|Ya, itu sebuah apel
هَلْ أَنْتَ إِنْدُوْنِيْسِيٌّ؟|hal anta induunisiyyun|Apakah kamu orang Indonesia?"""
ORDERS["arb-B-ket-01"] = [
 (["هُوَ","صَدِيْقِيْ","أَحْمَدُ"],"huwa shadiiqii ahmadu","Dia temanku, Ahmad"),
 (["هِيَ","صَدِيْقَتِيْ","فَاطِمَةُ"],"hiya shadiiqatii faathimatu","Dia temanku, Fatimah"),
 (["هَلْ","تِلْكَ","تُفَّاحَةٌ"],"hal tilka tuffaahatun","Apakah itu apel?"),
 (["فِي","الْحَدِيْقَةِ","زَهْرَةٌ"],"fil hadiiqati zahratun","Di kebun ada bunga"),
]
TRICKS["arb-B-ket-01"] = [
 ("Kamu ditanya, \"هَلْ تِلْكَ تُفَّاحَةٌ؟\" Ternyata itu pisang. Jawabanmu ...","لَا، تِلْكَ مَوْزَةٌ",["نَعَمْ، تِلْكَ مَوْزَةٌ","لَا، ذٰلِكَ مَوْزَةٌ","نَعَمْ، تِلْكَ تُفَّاحَةٌ"],"laa, tilka mawzatun","Laa artinya tidak. Mawzah perempuan: tilka.","لَا، تِلْكَ مَوْزَةٌ artinya Bukan, itu pisang.",3),
 ("Siti adalah temanmu. Mana kalimat yang benar?","هِيَ صَدِيْقَتِيْ سِيْتِيْ",["هُوَ صَدِيْقِيْ سِيْتِيْ","هُوَ صَدِيْقَتِيْ سِيْتِيْ","هِيَ صَدِيْقِيْ سِيْتِيْ"],"hiya shadiiqatii siitii","Siti perempuan: hiya dan shadiiqatii.","هِيَ صَدِيْقَتِيْ سِيْتِيْ artinya Dia temanku, Siti.",3),
 ("Budi adalah temanmu. Mana kalimat yang benar?","هُوَ صَدِيْقِيْ بُوْدِيْ",["هِيَ صَدِيْقِيْ بُوْدِيْ","هِيَ صَدِيْقَتِيْ بُوْدِيْ","هُوَ صَدِيْقَتِيْ بُوْدِيْ"],"huwa shadiiqii buudii","Budi laki-laki: huwa dan shadiiqii.","هُوَ صَدِيْقِيْ بُوْدِيْ artinya Dia temanku, Budi.",3),
 ("Kamu ditanya, \"هَلْ أَنْتَ إِنْدُوْنِيْسِيٌّ؟\" Kamu orang Indonesia. Jawabanmu ...","نَعَمْ، أَنَا إِنْدُوْنِيْسِيٌّ",["لَا، أَنَا إِنْدُوْنِيْسِيٌّ","نَعَمْ، أَنَا مُدَرِّسٌ","لَا، أَنَا مُدَرِّسٌ"],"na'am, anaa induunisiyyun","Na'am artinya ya.","نَعَمْ، أَنَا إِنْدُوْنِيْسِيٌّ artinya Ya, aku orang Indonesia.",3),
 ("Kamu bertanya tentang seorang anak laki-laki. Mana yang tepat?","مَنْ هٰذَا؟",["مَنْ هٰذِهِ؟","مَا تِلْكَ؟","مَنْ هِيَ؟"],"man haadzaa","هٰذَا untuk laki-laki.","مَنْ هٰذَا؟ artinya Siapa ini (laki-laki)?",2),
 ("Kamu melihat kebun yang indah. Kata mana yang artinya \"bunga\"?","زَهْرَةٌ",["شَجَرَةٌ","عُشْبٌ","مِقْعَدٌ"],"zahratun","Bunga ada di kebun.","زَهْرَةٌ artinya bunga.",1),
]

POOLS["arb-C-kom-01"] = """رَأْسٌ|ra'sun|Kepala
يَدٌ|yadun|Tangan
رِجْلٌ|rijlun|Kaki
أُذُنٌ|udzunun|Telinga
عَيْنٌ|'ainun|Mata
فَمٌ|famun|Mulut
أَنْفٌ|anfun|Hidung
سِنٌّ|sinnun|Gigi
بَطْنٌ|bathnun|Perut
ظَهْرٌ|zhahrun|Punggung
حَدِيْقَةُ الْحَيَوَانَاتِ|hadiiqatul hayawaanaat|Kebun binatang
زَرَافَةٌ|zaraafatun|Jerapah
قِرْدٌ|qirdun|Monyet
نَمِرٌ|namirun|Harimau
دُبٌّ|dubbun|Beruang
أَنَا أَسْمَعُ بِالْأُذُنِ|anaa asma'u bil-udzuni|Aku mendengar dengan telinga
أَنَا أَرَى بِالْعَيْنِ|anaa araa bil-'aini|Aku melihat dengan mata"""
ORDERS["arb-C-kom-01"] = [
 (["أَنَا","أَسْمَعُ","بِالْأُذُنِ"],"anaa asma'u bil-udzuni","Aku mendengar dengan telinga"),
 (["أَنَا","أَرَى","بِالْعَيْنِ"],"anaa araa bil-'aini","Aku melihat dengan mata"),
 (["فِي","حَدِيْقَةِ","الْحَيَوَانَاتِ","زَرَافَةٌ"],"fii hadiiqatil hayawaanaat zaraafatun","Di kebun binatang ada jerapah"),
 (["ذٰلِكَ","نَمِرٌ","قَوِيٌّ"],"dzaalika namirun qawiyyun","Itu harimau yang kuat"),
]
TRICKS["arb-C-kom-01"] = [
 ("Kamu mendengar dengan apa? Mana kalimat yang benar?","أَسْمَعُ بِالْأُذُنِ",["أَرَى بِالْأُذُنِ","أَسْمَعُ بِالْعَيْنِ","أَرَى بِالْفَمِ"],"asma'u bil-udzuni","Udzun artinya telinga.","أَسْمَعُ بِالْأُذُنِ artinya Aku mendengar dengan telinga.",2),
 ("Kamu melihat dengan apa? Mana kalimat yang benar?","أَرَى بِالْعَيْنِ",["أَسْمَعُ بِالْعَيْنِ","أَرَى بِالْأُذُنِ","أَسْمَعُ بِالْفَمِ"],"araa bil-'aini","'Ain artinya mata.","أَرَى بِالْعَيْنِ artinya Aku melihat dengan mata.",2),
 ("Di kebun binatang ada hewan berleher panjang. Mana namanya?","زَرَافَةٌ",["قِرْدٌ","دُبٌّ","نَمِرٌ"],"zaraafatun","Zaraafah artinya jerapah.","زَرَافَةٌ artinya jerapah.",2),
 ("Kamu menunjuk seekor jerapah yang jauh. Mana kalimat yang benar?","تِلْكَ زَرَافَةٌ",["ذٰلِكَ زَرَافَةٌ","تِلْكَ قِرْدٌ","ذٰلِكَ سَيَّارَةٌ"],"tilka zaraafatun","Zaraafah kata perempuan (ة).","تِلْكَ زَرَافَةٌ artinya Itu jerapah.",3),
 ("Kamu menunjuk seekor monyet yang jauh. Mana kalimat yang benar?","ذٰلِكَ قِرْدٌ",["تِلْكَ قِرْدٌ","ذٰلِكَ زَرَافَةٌ","تِلْكَ دُبٌّ"],"dzaalika qirdun","Qird kata laki-laki.","ذٰلِكَ قِرْدٌ artinya Itu monyet.",3),
 ("Kamu menunjuk seekor beruang yang jauh. Mana kalimat yang benar?","ذٰلِكَ دُبٌّ",["تِلْكَ دُبٌّ","ذٰلِكَ نَمِرَةٌ","تِلْكَ زَرَافَةٌ"],"dzaalika dubbun","Dubb kata laki-laki.","ذٰلِكَ دُبٌّ artinya Itu beruang.",3),
]

POOLS["arb-C-kom-02"] = """السَّاعَةُ|as-saa'atu|Jam
كَمِ السَّاعَةُ الْآنَ؟|kamis saa'atul aana|Jam berapa sekarang?
السَّاعَةُ السَّادِسَةُ|as-saa'atus saadisatu|Jam enam
السَّاعَةُ السَّابِعَةُ|as-saa'atus saabi'atu|Jam tujuh
السَّاعَةُ الْوَاحِدَةُ|as-saa'atul waahidatu|Jam satu
السَّاعَةُ الثَّانِيَةُ|as-saa'atuts tsaaniyatu|Jam dua
السَّاعَةُ السَّادِسَةُ وَالرُّبُعُ|as-saa'atus saadisatu war-rub'u|Jam enam lewat seperempat
السَّاعَةُ السَّادِسَةُ وَالنِّصْفُ|as-saa'atus saadisatu wan-nishfu|Jam enam lewat setengah
صَبَاحًا|shabaahan|Pagi hari
مَسَاءً|masaa'an|Sore atau malam hari
أَذْهَبُ|adzhabu|Aku pergi
أَكْتُبُ|aktubu|Aku menulis
أَقْرَأُ|aqra'u|Aku membaca
أَتَعَلَّمُ|ata'allamu|Aku belajar
أَنَامُ|anaamu|Aku tidur
آكُلُ|aakulu|Aku makan
أَذْهَبُ إِلَى الْمَدْرَسَةِ|adzhabu ilal madrasati|Aku pergi ke madrasah
جَوْعَانُ|jaw'aanu|Lapar (laki-laki)
هَلْ أَنْتَ جَوْعَانُ؟|hal anta jaw'aanu|Apakah kamu lapar?"""
ORDERS["arb-C-kom-02"] = [
 (["أَنَا","أَذْهَبُ","إِلَى","الْمَدْرَسَةِ"],"anaa adzhabu ilal madrasati","Aku pergi ke madrasah"),
 (["كَمِ","السَّاعَةُ","الْآنَ"],"kamis saa'atul aana","Jam berapa sekarang?"),
 (["أَنَا","أَقْرَأُ","الْكِتَابَ"],"anaa aqra'u al-kitaaba","Aku membaca buku"),
 (["أَنَا","أَتَعَلَّمُ","اللُّغَةَ","الْعَرَبِيَّةَ"],"anaa ata'allamu al-lughatal 'arabiyyata","Aku belajar bahasa Arab"),
]
TRICKS["arb-C-kom-02"] = [
 ("Kamu ditanya, \"كَمِ السَّاعَةُ الْآنَ؟\" Sekarang jam tujuh. Jawabanmu ...","السَّاعَةُ السَّابِعَةُ",["السَّاعَةُ السَّادِسَةُ","السَّاعَةُ الْوَاحِدَةُ","السَّاعَةُ الثَّانِيَةُ"],"as-saa'atus saabi'atu","Saabi'ah artinya ketujuh.","السَّاعَةُ السَّابِعَةُ artinya Jam tujuh.",2),
 ("Sekarang pukul 6.15. Mana jawaban yang tepat?","السَّاعَةُ السَّادِسَةُ وَالرُّبُعُ",["السَّاعَةُ السَّادِسَةُ وَالنِّصْفُ","السَّاعَةُ السَّابِعَةُ وَالرُّبُعُ","السَّاعَةُ السَّادِسَةُ"],"as-saa'atus saadisatu war-rub'u","Rub' artinya seperempat.","وَالرُّبُعُ artinya lewat seperempat (15 menit).",3),
 ("Sekarang pukul 6.30. Mana jawaban yang tepat?","السَّاعَةُ السَّادِسَةُ وَالنِّصْفُ",["السَّاعَةُ السَّادِسَةُ وَالرُّبُعُ","السَّاعَةُ السَّابِعَةُ وَالنِّصْفُ","السَّاعَةُ السَّادِسَةُ"],"as-saa'atus saadisatu wan-nishfu","Nishf artinya setengah.","وَالنِّصْفُ artinya lewat setengah (30 menit).",3),
 ("Kamu ingin berkata, \"Aku pergi ke madrasah.\" Mana yang benar?","أَذْهَبُ إِلَى الْمَدْرَسَةِ",["أَذْهَبُ مِنَ الْمَدْرَسَةِ","أَنَامُ إِلَى الْمَدْرَسَةِ","أَقْرَأُ إِلَى الْمَدْرَسَةِ"],"adzhabu ilal madrasati","Ilaa artinya ke.","أَذْهَبُ إِلَى الْمَدْرَسَةِ artinya Aku pergi ke madrasah.",3),
 ("Kamu ditanya, \"هَلْ أَنْتَ جَوْعَانُ؟\" Kamu memang lapar. Jawabanmu ...","نَعَمْ، أَنَا جَوْعَانُ",["لَا، أَنَا جَوْعَانُ","نَعَمْ، أَنَا مَرِيْضٌ","لَا، أَنَا مَرِيْضٌ"],"na'am, anaa jaw'aanu","Jaw'aan artinya lapar.","نَعَمْ، أَنَا جَوْعَانُ artinya Ya, aku lapar.",3),
 ("Malam hari kamu mau tidur. Mana kata kerja yang tepat?","أَنَامُ",["أَقْرَأُ","أَذْهَبُ","أَكْتُبُ"],"anaamu","Naama artinya tidur.","أَنَامُ artinya Aku tidur.",1),
]
