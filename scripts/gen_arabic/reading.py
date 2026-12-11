# -*- coding: utf-8 -*-
import json
OUT="/Users/hosnirachmani/Documents/Claude/haho-learn/app/src/main/assets/content/barab/items"
def q(tid,n,fase,prompt,opts,ans,hint,expl,d,audio=None,latin=""):
    import re
    audio = audio or prompt
    runs=[m.group().strip() for m in re.finditer(r'[؀-ۿ][؀-ۿ\s]*',audio) if m.group().strip()]
    return {"id":f"{tid}-q{n}","skill_id":f"{tid}-s1","cp_ref":f"9941/2025:arb-C-keterampilan","type":"mcq",
      "prompt":prompt,"audio_text":audio,"audio_lang":"ar","audio_ar":" ، ".join(runs),"latin":latin,
      "options":opts,"answer":ans,"hint":hint,"explanation":expl,"difficulty":d}

L1=dict(
 id="arb-C-ket-01", cp_ref="9941/2025:arb-C-keterampilan", title="Hiwar: Di Perpustakaan dan Kantin", scene="library",
 paragraphs=[
 "فَاطِمَةُ: مَرْحَبًا يَا أَحْمَدُ! إِلَى أَيْنَ تَذْهَبُ؟",
 "أَحْمَدُ: مَرْحَبًا يَا فَاطِمَةُ! أَذْهَبُ إِلَى الْمَكْتَبَةِ. أُرِيْدُ كِتَابًا عَنِ الْحَيَوَانَاتِ.",
 "فَاطِمَةُ: كِتَابٌ جَمِيْلٌ! وَأَنَا جَائِعَةٌ، فَأَذْهَبُ إِلَى الْمَقْصِفِ.",
 "أَحْمَدُ: هَلْ تُحِبِّيْنَ الْعَصِيْرَ؟",
 "فَاطِمَةُ: نَعَمْ، أُحِبُّ عَصِيْرَ الْبُرْتُقَالِ.",
 "أَحْمَدُ: بَعْدَ الْمَكْتَبَةِ، أَذْهَبُ إِلَى الْمَقْصِفِ أَيْضًا.",
 "فَاطِمَةُ: حَسَنًا، إِلَى اللِّقَاءِ يَا أَحْمَدُ!",
 "أَحْمَدُ: إِلَى اللِّقَاءِ يَا فَاطِمَةُ!"],
 paragraphs_latin=[
 "Faathimatu: Marhaban yaa Ahmadu! Ilaa aina tadzhabu?",
 "Ahmadu: Marhaban yaa Faathimatu! Adzhabu ilal maktabah. Uriidu kitaaban 'anil hayawaanaat.",
 "Faathimatu: Kitaabun jamiilun! Wa anaa jaa'i'atun, fa-adzhabu ilal maqshif.",
 "Ahmadu: Hal tuhibbiinal 'ashiira?",
 "Faathimatu: Na'am, uhibbu 'ashiirul burtuqaal.",
 "Ahmadu: Ba'dal maktabah, adzhabu ilal maqshif aidhan.",
 "Faathimatu: Hasanan, ilal liqaa'i yaa Ahmadu!",
 "Ahmadu: Ilal liqaa'i yaa Faathimatu!"],
 paragraphs_id=[
 "Fatimah: Halo, Ahmad! Kamu pergi ke mana?",
 "Ahmad: Halo, Fatimah! Aku pergi ke perpustakaan. Aku mau buku tentang hewan.",
 "Fatimah: Buku yang bagus! Aku lapar, jadi aku pergi ke kantin.",
 "Ahmad: Apakah kamu suka jus?",
 "Fatimah: Ya, aku suka jus jeruk.",
 "Ahmad: Setelah dari perpustakaan, aku juga pergi ke kantin.",
 "Fatimah: Baik, sampai jumpa, Ahmad!",
 "Ahmad: Sampai jumpa, Fatimah!"],
 vocabulary=[
 {"word":"الْمَكْتَبَةُ","meaning":"Perpustakaan"},
 {"word":"الْمَقْصِفُ","meaning":"Kantin"},
 {"word":"جَائِعَةٌ","meaning":"Lapar (perempuan)"},
 {"word":"الْعَصِيْرُ","meaning":"Jus"},
 {"word":"إِلَى اللِّقَاءِ","meaning":"Sampai jumpa"}],
)
L1["audio_text"]=" ".join(L1["paragraphs"])
T="arb-C-ket-01"
L1["questions"]=[
 q(T,1,"C","Ke mana Ahmad pergi lebih dulu?",["Ke perpustakaan","Ke kantin","Ke rumah","Ke kebun"],"Ke perpustakaan","Cari kalimat أَذْهَبُ إِلَى الْمَكْتَبَةِ.","Ahmad berkata: أَذْهَبُ إِلَى الْمَكْتَبَةِ, artinya Aku pergi ke perpustakaan.",1),
 q(T,2,"C","Apa arti kata الْمَقْصِفُ?",["Kantin","Perpustakaan","Kelas","Kebun"],"Kantin","Fatimah lapar. Ia pergi ke tempat makan.","الْمَقْصِفُ (al-maqshif) artinya kantin.",1,audio="Apa arti kata الْمَقْصِفُ?",latin="al-maqshifu"),
 q(T,3,"C","Urutan mana yang benar sesuai hiwar?",["Ahmad ke perpustakaan, lalu ke kantin","Ahmad ke kantin, lalu ke perpustakaan","Ahmad pulang, lalu ke kantin","Ahmad ke kebun, lalu ke perpustakaan"],"Ahmad ke perpustakaan, lalu ke kantin","Baca kalimat Ahmad: بَعْدَ الْمَكْتَبَةِ (setelah perpustakaan).","Ahmad berkata ia ke perpustakaan dulu, setelah itu ke kantin.",2),
 q(T,4,"C","Mengapa Fatimah pergi ke kantin?",["Karena ia lapar","Karena ia ingin meminjam buku","Karena ia ingin bertemu guru","Karena ia ingin menulis"],"Karena ia lapar","Cari kata جَائِعَةٌ.","Fatimah berkata أَنَا جَائِعَةٌ (aku lapar), jadi ia pergi ke kantin.",2),
 q(T,5,"C","Apa isi utama hiwar ini?",["Dua teman bercerita tentang tujuan mereka di madrasah","Dua teman belajar menghitung jam","Dua teman berbelanja di pasar","Dua teman bermain di pantai"],"Dua teman bercerita tentang tujuan mereka di madrasah","Pikirkan di mana mereka berada dan apa yang mereka bicarakan.","Mereka membicarakan ke mana mereka pergi: perpustakaan dan kantin.",3),
 q(T,6,"C","Di akhir hiwar, mereka berkata إِلَى اللِّقَاءِ. Mengapa itu baik?",["Karena itu cara sopan untuk berpisah","Karena itu cara meminta makanan","Karena itu cara marah","Karena itu cara menolak buku"],"Karena itu cara sopan untuk berpisah","إِلَى اللِّقَاءِ artinya sampai jumpa.","Mengucapkan sampai jumpa dengan ramah adalah sikap yang baik.",1,latin="ilal liqaa'i"),
]
for it in L1["questions"]:
    pass

L2=dict(
 id="arb-C-ket-02", cp_ref="9941/2025:arb-C-keterampilan", title="Hiwar: Cerita Liburan", scene="beach",
 paragraphs=[
 "بُوْدِيْ: مَرْحَبًا يَا سِيْتِيْ! كَيْفَ قَضَيْتِ الْعُطْلَةَ؟",
 "سِيْتِيْ: قَضَيْتُ الْعُطْلَةَ بِزِيَارَةِ بَيْتِ جَدِّيْ.",
 "بُوْدِيْ: إِلَى أَيْنَ ذَهَبْتِ؟",
 "سِيْتِيْ: ذَهَبْتُ إِلَى شَاطِئِ الْبَحْرِ مَعَ جَدِّيْ وَجَدَّتِيْ.",
 "بُوْدِيْ: هَلْ سَبَحْتِ فِي الْبَحْرِ؟",
 "سِيْتِيْ: نَعَمْ، سَبَحْتُ وَلَعِبْتُ بِالْكُرَةِ. وَأَنْتَ يَا بُوْدِيْ؟",
 "بُوْدِيْ: قَضَيْتُ الْعُطْلَةَ فِي بَيْتِيْ. قَرَأْتُ كُتُبًا كَثِيْرَةً.",
 "سِيْتِيْ: جَمِيْلٌ جِدًّا!"],
 paragraphs_latin=[
 "Buudii: Marhaban yaa Siitii! Kaifa qadhaita al-'utlah?",
 "Siitii: Qadhaitu al-'utlah bi-ziyaarati baiti jaddii.",
 "Buudii: Ilaa aina dzahabti?",
 "Siitii: Dzahabtu ilaa syaathi'il bahri ma'a jaddii wa jaddatii.",
 "Buudii: Hal sabahti fil bahri?",
 "Siitii: Na'am, sabahtu wa la'ibtu bil-kurah. Wa anta yaa Buudii?",
 "Buudii: Qadhaitu al-'utlah fii baitii. Qara'tu kutuban katsiiratan.",
 "Siitii: Jamiilun jiddan!"],
 paragraphs_id=[
 "Budi: Halo, Siti! Bagaimana kamu melewatkan liburan?",
 "Siti: Aku melewatkan liburan dengan mengunjungi rumah kakekku.",
 "Budi: Ke mana kamu pergi?",
 "Siti: Aku pergi ke pantai bersama kakek dan nenekku.",
 "Budi: Apakah kamu berenang di laut?",
 "Siti: Ya, aku berenang dan bermain bola. Kalau kamu, Budi?",
 "Budi: Aku melewatkan liburan di rumahku. Aku membaca banyak buku.",
 "Siti: Bagus sekali!"],
 vocabulary=[
 {"word":"الْعُطْلَةُ","meaning":"Liburan"},
 {"word":"شَاطِئُ الْبَحْرِ","meaning":"Pantai"},
 {"word":"سَبَحْتُ","meaning":"Aku berenang"},
 {"word":"قَرَأْتُ","meaning":"Aku membaca (sudah lalu)"},
 {"word":"جَمِيْلٌ جِدًّا","meaning":"Bagus sekali"}],
)
L2["audio_text"]=" ".join(L2["paragraphs"])
T="arb-C-ket-02"
L2["questions"]=[
 q(T,1,"C","Ke mana Siti pergi bersama kakek dan neneknya?",["Ke pantai","Ke kantin","Ke perpustakaan","Ke gunung"],"Ke pantai","Cari kata شَاطِئِ الْبَحْرِ.","Siti berkata: ذَهَبْتُ إِلَى شَاطِئِ الْبَحْرِ, artinya Aku pergi ke pantai.",1),
 q(T,2,"C","Apa arti kata الْعُطْلَةُ?",["Liburan","Pelajaran","Pekerjaan","Alamat"],"Liburan","Budi bertanya bagaimana Siti melewatkan ...","الْعُطْلَةُ (al-'utlah) artinya liburan.",1,audio="Apa arti kata الْعُطْلَةُ?",latin="al-'utlatu"),
 q(T,3,"C","Urutan mana yang benar menurut cerita Siti?",["Mengunjungi rumah kakek, lalu ke pantai","Ke pantai, lalu pulang tanpa kakek","Membaca buku, lalu ke pantai","Berenang, lalu mengunjungi Budi"],"Mengunjungi rumah kakek, lalu ke pantai","Siti menceritakan rumah kakek dulu.","Siti mengunjungi rumah kakeknya, lalu pergi ke pantai bersama kakek dan nenek.",2),
 q(T,4,"C","Mengapa Siti bertanya, \"وَأَنْتَ يَا بُوْدِيْ؟\"",["Karena ia ingin tahu liburan Budi","Karena ia ingin pulang","Karena ia lupa nama Budi","Karena ia ingin berenang lagi"],"Karena ia ingin tahu liburan Budi","وَأَنْتَ artinya dan kamu?","Siti bertanya balik supaya Budi bercerita tentang liburannya.",2,audio="Mengapa Siti bertanya, وَأَنْتَ يَا بُوْدِيْ؟",latin="wa anta yaa buudii"),
 q(T,5,"C","Apa isi utama hiwar ini?",["Dua teman bercerita tentang liburan mereka","Dua teman belajar nama hewan","Dua teman menanyakan jam","Dua teman memesan makanan"],"Dua teman bercerita tentang liburan mereka","Lihat kata الْعُطْلَةَ di awal percakapan.","Siti dan Budi saling bercerita tentang liburan.",3),
 q(T,6,"C","Budi melewatkan liburan di rumah sambil membaca. Pendapat mana yang paling baik?",["Liburan bisa menyenangkan di mana saja, termasuk di rumah sambil membaca","Liburan harus selalu ke pantai","Membaca buku itu membuang waktu","Liburan hanya untuk bermain"],"Liburan bisa menyenangkan di mana saja, termasuk di rumah sambil membaca","Pikirkan: apakah semua orang harus berlibur dengan cara yang sama?","Setiap orang boleh menikmati liburan dengan caranya sendiri.",2),
]
for L in (L1,L2):
    json.dump(L,open(f"{OUT}/{L['id']}.json","w",encoding="utf8"),ensure_ascii=False,indent=2)
