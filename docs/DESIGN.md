# Catch the Fish VR: tasarım taslağı (v0)

Kaynak: M. Akif Acar, *Catch the Fish: The Evolutionary Playbook of Problem Solving Techniques* (2023, ISBN 979-8-338-27805-5). Haklar yazarda.
Hedef: PICO Space Program 2027, "yeni proje" olarak Best/Runner-Up + Best Use of Agentic Workflow / Frontier Models.
Teslim: 2027-02-01 12:00 PT. Kod dondurma 28 Ocak, gönderim 31 Ocak.

## Fikir
Oyuncu masasının üstünde bir problemle karşılaşır ve 23 tekniğin her birini fiziksel bir "alet" olarak kullanarak çözer.
Doğru teknik, probleme göre seçilir. Oyunun asıl öğrettiği şey cevap değil, **hangi aleti seçeceğidir** (kitabın "Make a plan and choose a technique" adımı).
Kitabın 4 adımı oyun döngüsüdür: Anla, Plan yap, Uygula, Geri bak.

## Döngü
1. **Anla:** Problem masada 3D sahne olarak belirir. Oyuncu "veri / bilinmeyen / koşul" üçünü ilgili nesnelere dokunarak işaretler.
2. **Plan:** Alet rafından bir teknik seçer. Yanlış seçim cezalandırılmaz, alet kısa bir ipucuyla geri döner.
3. **Uygula:** Aleti elle kullanır.
4. **Geri bak:** Çözüm, başka bir teknikle doğrulanır veya "bunu başka nasıl çözerdin?" sorulur. Ustalık puanı verilir.

## Teknik, alet ve etkileşim eşlemesi (ilk dilim)
| Teknik (kitaptaki bölüm) | Alet | Etkileşim | Kitaptan örnek |
|---|---|---|---|
| Draw a diagram | Işıklı kalem | Havada çizer, düğüm ve ok bırakır | Wolf, Goat and Cabbage |
| Use a model | Tangram parçaları | Tutar, döndürür, birleştirir | Tangram |
| Make a list/table | Tablo ızgarası | Nesneleri hücrelere bırakır | Chessboard |
| Use symmetry | Ayna düzlemi | Düzlemi tutup sahnede gezdirir | Pumpjacks, Keys |
| Do a simulation | Zaman kaydırıcı | Sahneyi ileri sarar, sonucu izler | Robot Vacuum Cleaner |
| Working backwards | Geri sarma kolu | Sahneyi sondan başa çevirir | Marble Game, Winning Strategy |

Sonraki dilim: Guess and Test (Chips, Cryptarithmetic), Draw a picture (Tetrahedron), Use coordinates (The Archaeologist), Considering extreme cases (Treasure Hunt), Look for a pattern (Triangular numbers), Identify subgoals (The Island).
Geri kalan 23 tekniğin hepsi aynı çerçevede genişletilebilir.

## MVP (kapsam)
- 6 teknik × 2–3 problem = yaklaşık 15 seviye.
- 1 giriş eğitimi (30 saniye): masayı bulma, alet alma, ilk problem.
- Ustalık ekranı: 6 aletin seviyesi.
- Sesli ve görsel geri bildirim.
- Jüri modu: tek dokunuşla kısa tur.

## Karar bekleyenler
- **Motor: KARAR VERİLDİ (2026-12-24): Native Spatial SDK, Kotlin.** Emulator'de el takibi, simüle passthrough ve plane detection Kotlin'de çalışıyor.
- **Yapay zeka:** Frontier Models kategorisi için oyunun içinde bir model gerekir. Öneri: "koç" ipucu sistemi, oyuncunun seçtiği tekniğe göre sokratik soru sorar.
- **Backend:** İpucu için sunucu gerekir. Çevrimdışı fallback (önceden üretilmiş ipuçları) zorunlu.

## Riskler
- Emulator'de passthrough ve göz takibi simüle. Videoda gerçek odayı iddia etme.
- Jüri APK'yı kendi emulator'ünde çalıştıracak. Her şey çevrimdışı çalışabilmeli.
- "Yeni proje" onayı için Sponsor'a kısa bir e-posta gönder (hello@picospaceprogram.com).
- Marka kuralı: arayüzde ve videoda üçüncü taraf ürün adı yok.

## Main menu (Tool Wall) - draft 2026-12-28

Flow: Title scene -> Tool Wall -> technique shelf item -> problem list -> stage. Every stage has a Menu button back to the Tool Wall.

Placement (Meta MR design guideline, 2025): content about 1 m away, slightly below eye line, world-locked, billboarded, sized by angular size, direct (press/grab) and indirect (ray/pinch) input both work, no head-locked UI.

Shelves (book chapter in brackets), 22 techniques plus the intro:
- Intro: How to Solve [1] (Data / Unknown / Condition), pinned on the left.
- Picture it (6): Draw a Picture [5], Draw a Diagram [6], Make a List/Table [7], Use a Model [18], Use Coordinates [20], Use Symmetry [21].
- Try it (8): Guess and Test [2], Use a Variable [3], Solve an Equation [4], Look for a Pattern [8], Use Properties of Numbers [12], Look for a Formula [17], Use Dimensional Analysis [19], Do a Simulation [23].
- Reason it (8): Solve a Simpler Problem [9], Use Logic [10], Use Indirect Reasoning [11], Solve an Equivalent Problem [13], Work Backwards [14], Use Cases [15], Identify Subgoals [16], Consider Extreme Cases [22].

States: playable (lit), coming soon (dim, tag), solved count as fish icons. First build: only Guess and Test is lit.
