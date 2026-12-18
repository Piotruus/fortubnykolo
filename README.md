# KoloFortuny

Koło Fortuny w 3D (Paper 1.21.4+), z bonami, panelem administracyjnym i edytorem dropu.

## Budowanie
Wymagane: Java 21 + Maven.
    mvn clean package
Gotowy plik: `target/KoloFortuny.jar` -> wrzuć do `plugins/`.

## Paczka tekstur (modele 3D koła + bon)
Gotowa paczka: `KoloFortuny-ResourcePack.zip` (wygenerowana przez `tools/build_pack.py`).
- Wrzuć zip na hosting (wymagany bezpośredni link) i wpisz w `server.properties`
  (`resource-pack=`, `resource-pack-sha1=`) ALBO w `plugins/KoloFortuny/config.yml` (`resource-pack.url`, `sha1`).
- Bez paczki koło wyświetli się jako zwykłe papiery (item_model nie istnieje po stronie klienta).
- Jeśli klient pokazuje ostrzeżenie o formacie paczki, zmień `pack_format` w `pack.mcmeta`.
- Własne tekstury: podmień PNG w `assets/kolo/textures/item/` (nazwy plików muszą zostać).

## Komendy i uprawnienia
| Komenda | Opis |
|---|---|
| `/kolo admin` | panel administracyjny (lista kół, stawianie nowych) |
| `/kolo bon <gracz> [ilość]` | daje bon na zakręcenie kołem |
| `/kolo reload` | przeładowanie config + kół |

| Uprawnienie | Opis |
|---|---|
| `kolo.admin` (op) | panel, bony, Shift + PPM |
| `kolo.use` (wszyscy) | kręcenie kołem |
| `kolo.bypass` | przechodzenie przez koło (bez odbijania) |

## Obsługa
- **PPM z bonem w ręku** na kole = zakręcenie (bon jest zużywany).
- **Shift + PPM** (admin) na kole = GUI dropu.
- W GUI dropu: weź item na kursor i kliknij slot -> nagroda pojawia się od razu na kole.
  LPM/PPM (pusty kursor) = szansa +1/-1, Shift = +-10, Q = usuń.
- `/kolo admin` -> klik w koło -> ustawienia: powiększenie, obrót, wysokość, przeniesienie, teleport, usuwanie, test.

## Odbijanie
Gracz zbliżający się na 0.25 bloku do obrysu koła jest odbijany (`repel.distance`).
Obrys skaluje się z powiększeniem koła.

## Notatki
- Koło ma 8 pól (tak jest narysowana tarcza). Szansa = waga pola / suma wag.
- Losowanie następuje przy starcie kręcenia, nagroda trafia do gracza po animacji
  (jeśli wyjdzie z serwera w trakcie - odbierze ją po wejściu).
- Dane: `wheels.yml` (koła i dropy), `data.yml` (zaległe nagrody).
