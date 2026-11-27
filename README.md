# MyVisuals (Fabric 1.21.4)

Budowanie: `./gradlew build` (Java 21, dostep do sieci) albo `gradle build`. Gotowy jar: `build/libs/myvisuals-0.2.0.jar`.
Gradle wrapper: jesli brakuje `gradlew`, wykonaj `gradle wrapper --gradle-version 8.11.1`.

Menu: RightShift (config w `config/myvisuals.json`), zoom: C.

Funkcje:
- hitmarker (inny kolor przy krytyku), napis CRIT, wignieta, blysk po obrazeniach, animacja zabojstwa, piorun
- animowany HUD: plynne wejscie/wyjscie elementow, pasek zdrowia celu ze sladem obrazen, animacja klawiszy, "pop" combo
- animowany baner ekranu smierci (WASTED / YOU DIED / ELIMINATED / GAME OVER)
- dzwieki: trafienie, krytyk, zabojstwo, totem, smierc; 5 stylow i regulacja glosnosci
- wlasne dzwieki: podmien zdarzenia `myvisuals:hit|crit|kill|totem|death` w paczce zasobow
  (`assets/myvisuals/sounds.json` + wlasne pliki .ogg)
