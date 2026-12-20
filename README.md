# Dokumentacja projektu

## Nazwa kursu
Testowanie i Jakość Oprogramowania II

## Autor
Krystian Chaim

## Temat projektu
Maszyna wirtualna CHIP-8

## Opis projektu
Aplikacja desktopowa implementująca emulator 8-bitowej wirtualnej maszyny **CHIP-8** wraz z graficznym narzędziem diagnostycznym (debuggerem).
Rdzeń symulacji odwzorowuje architekturę sprzętową oryginalnego systemu: 4096 bajtów pamięci operacyjnej RAM (z wbudowanym zestawem czcionek szesnastkowych `0–F`),
16 rejestrów ogólnego przeznaczenia (`V0–VF`), 16-bitowy rejestr indeksowy (`I`), licznik rozkazów (`PC`), 16-poziomowy stos wywołań,
dwa timery (`DT`, `ST`), 16-klawiszową klawiaturę szesnastkową oraz monochromatyczny bufor ekranu o rozdzielczości **64×32 piksele** z detekcją kolizji XOR.


## Technologie użyte w projekcie
* **Język programowania:** Java 17
* **Interfejs użytkownika i renderowanie:** Java Swing oraz `java.awt.Canvas`
* **Środowisko programistyczne:** IntelliJ IDEA
* **Kontrola wersji:** Git / GitHub

## Uruchomienie projektu

1. Sklonuj repozytorium:
   ```bash
   git clone https://github.com/KrystianChaim/chip-8
   
2. Odszukaj plik src/com/chip8/Main.java z główną funkcją oraz uruchom go

## Testy

Wszystkie testy automatyczne zostały napisane w frameworku **JUnit 5 (Jupiter 5.14.3)** i ustandaryzowane zgodnie z konwencją **AAA (Arrange–Act–Assert)**. Testują one bezpośrednio rdzeń emulatora (`com.chip8.core`) bez uruchamiania interfejsu graficznego Swing.

**Uruchomienie testów w IntelliJ IDEA:**
1. Upewnij się, że katalog `test` jest oznaczony jako *Test Sources Root* oraz że biblioteka `junit-jupiter-5.14.3` jest dodana do zależności projektu.
2. Kliknij prawym przyciskiem folder `test` w drzewie projektu i wybierz **Run 'All Tests'**.

### Testy jednostkowe (14 testów)
Lokalizacja: [test/com/chip8/unit/Chip8UnitTests.java](test/com/chip8/unit/Chip8UnitTests.java)

Weryfikują pojedyncze klasy rdzenia (`Memory`, `Display`, `Keypad`, `CpuState`, `SamplePrograms`) w pełnej izolacji.

| Metoda testowa | Komponent | Co weryfikuje |
| :--- | :--- | :--- |
| `memoryWriteAndReadShouldMaskValueToSingleByte` | `Memory` | Maskowanie zapisywanej i odczytywanej wartości do pojedynczego bajtu (`0x1AB` → `0xAB`). |
| `memoryReadOutOfBoundsShouldThrowException` | `Memory` | Zgłoszenie `IndexOutOfBoundsException` przy odczycie poza zakresem 4096 bajtów. |
| `memoryLoadRomShouldPlaceBytesAtProgramStartAddress` | `Memory` | Poprawne rozmieszczenie bajtów ROM począwszy od adresu `0x200`. |
| `memoryLoadRomOversizedShouldThrowIllegalArgumentException` | `Memory` | Walidację przekroczenia limitu rozmiaru ROM (`3584` bajty). |
| `memoryLoadRomNullShouldThrowIllegalArgumentException` | `Memory` | Odrzucenie wartości `null` podczas ładowania ROM-u. |
| `memoryResetShouldRestoreBuiltInFontsetAtBaseAddress` | `Memory` | Przywrócenie wbudowanych czcionek szesnastkowych pod adresem `0x050` po wywołaniu `reset()`. |
| `displayTogglePixelShouldDetectCollisionOnSecondToggle` | `Display` | Przełączanie piksela operacją XOR i detekcję kolizji przy drugim przełączeniu. |
| `displayShouldWrapCoordinatesModuloDimensions` | `Display` | Zawijanie współrzędnych modulo rozmiar ekranu `64 × 32` (w tym indeksów ujemnych). |
| `displayClearShouldTurnOffAllPixels` | `Display` | Wyłączenie wszystkich pikseli po wywołaniu `clear()`. |
| `keypadShouldTrackPressedKeysAndReturnLowestPressedIndex` | `Keypad` | Zapamiętywanie stanu klawiszy oraz zwracanie najniższego wciśniętego indeksu przez `getFirstPressedKey()`. |
| `keypadResetShouldReleaseAllKeys` | `Keypad` | Zwolnienie wszystkich 16 klawiszy po resecie. |
| `keypadInvalidIndexShouldThrowException` | `Keypad` | Zgłoszenie `IndexOutOfBoundsException` dla indeksu spoza zakresu `0–15`. |
| `cpuStateShouldDefensivelyCopyRegistersAndStack` | `CpuState` | Defensywne kopiowanie tablic rejestrów i stosu w rekordzie migawki (wzorzec Memento). |
| `sampleProgramsShouldContainSixValidRomsWithinMemoryLimit` | `SamplePrograms` | Obecność 6 niepustych, wbudowanych programów ROM mieszczących się w limicie pamięci. |

### Testy integracyjne (14 testów)
Lokalizacja: [test/com/chip8/integration/Chip8IntegrationTests.java](test/com/chip8/integration/Chip8IntegrationTests.java)

Weryfikują współpracę modułów `Cpu`, `Memory`, `Display`, `Keypad`, `CpuState`, `Chip8Observer` oraz `SamplePrograms` podczas wykonywania sekwencji rozkazów i pełnych programów.

| Metoda testowa | Współpracujące moduły | Co weryfikuje |
| :--- | :--- | :--- |
| `arithmeticAddWithCarryShouldWrapResultAndSetVfFlag` | `Cpu`, `Memory` | Dodawanie `8xy4` z przepełnieniem 8-bitowym i ustawieniem flagi przeniesienia `VF = 1`. |
| `arithmeticSubtractWithBorrowShouldHandleUnderflow` | `Cpu`, `Memory` | Odejmowanie `8xy5` z pożyczką (niedomiarem) i ustawieniem flagi `VF = 0`. |
| `sumLoopSampleProgramShouldComputeSumOneToFive` | `Cpu`, `Memory`, `SamplePrograms` | Wykonanie programu `Arithmetic Loop` i uzyskanie wyniku `V0 = 15`, `V1 = 0`, `PC = 0x20C`. |
| `subroutineCallAndReturnShouldRestoreProgramCounterAndStackPointer` | `Cpu`, `Memory` | Wywołanie podprogramu `CALL` (`2nnn`) i powrót `RET` (`00EE`) z przywróceniem `PC` i `SP`. |
| `nestedCallsExceedingStackLimitShouldThrowOverflowException` | `Cpu`, `Memory` | Zgłoszenie `IllegalStateException` przy przekroczeniu 16 poziomów stosu wywołań. |
| `returnWithEmptyStackShouldThrowUnderflowException` | `Cpu`, `Memory` | Zgłoszenie `IllegalStateException` przy próbie powrotu `RET` z pustym stosem. |
| `drawSpriteShouldRenderPixelDetectCollisionAndNotifyObserver` | `Cpu`, `Memory`, `Display`, `Chip8Observer` | Rysowanie duszka `Dxyn`, wykrycie kolizji XOR (`VF = 1`) oraz powiadomienie obserwatora o zmianach ekranu. |
| `clearScreenOpcodeShouldEraseDisplayAndNotifyObserver` | `Cpu`, `Memory`, `Display`, `Chip8Observer` | Wykonanie instrukcji `CLS` (`00E0`), wyczyszczenie bufora i powiadomienie obserwatora. |
| `waitForKeyInstructionShouldBlockUntilKeyIsPressed` | `Cpu`, `Memory`, `Keypad` | Blokujące oczekiwanie instrukcji `Fx0A` do momentu wciśnięcia klawisza i zapisanie jego kodu w rejestrze. |
| `bcdInstructionShouldStoreHundredsTensAndOnesInMemory` | `Cpu`, `Memory` | Konwersję i zapis cyfr setek, dziesiątek i jedności (`Fx33`) z rejestru do pamięci RAM. |
| `registerDumpAndLoadOpcodesShouldRoundTripThroughMemory` | `Cpu`, `Memory` | Zapis (`Fx55`) oraz ponowny odczyt (`Fx65`) zakresu rejestrów `V0–V2` przez pamięć RAM. |
| `soundTimerShouldTriggerObserverOnlyWhenReachingZero` | `Cpu`, `Memory`, `Chip8Observer` | Odliczanie `soundTimer` w `tickTimers()` i jednorazowe wywołanie `onSoundTriggered()` przy przejściu do `0`. |
| `mementoSnapshotShouldRestoreFullCpuStateAfterFurtherExecution` | `Cpu`, `Memory`, `CpuState` | Pełne przywrócenie rejestrów `V0–VF`, `I`, `DT` oraz `PC` z zapisanej migawki po dalszym wykonaniu programu. |
| `keypadEchoSampleProgramShouldDrawPressedHexDigitAndSkipWhenHeld` | `Cpu`, `Memory`, `Display`, `Keypad`, `Chip8Observer`, `SamplePrograms` | Wykonanie programu `Keypad HEX Echo`: pobranie wciśniętego klawisza `0xC`, wyrenderowanie jego glifu z czcionek, ustawienie `ST = 3` i pętlę oczekiwania na zwolnienie. |

## Przypadki testowe dla testera manualnego (TestCase)

### TC001
| Pole | Opis |
| :--- | :--- |
| **ID** | TC001 |
| **Tytuł** | Uruchomienie aplikacji i inicjalizacja domyślnego stanu debuggera |
| **Warunki początkowe** | Aplikacja jest skompilowana i nie jest uruchomiona. |
| **Kroki testowe** | 1. Uruchom klasę `com.chip8.Main`.<br>2. Sprawdź układ okna oraz początkowe wartości rejestrów po otwarciu aplikacji. |
| **Oczekiwany rezultat** | Otwiera się okno *CHIP-8 Virtual Machine & Debugger* z ekranem `Canvas` u góry, panelami `Program & ROM` i `Execution & State` na dole po lewej oraz `CPU Registers & State` i `Hex Keypad (1-4 / Q-R / A-F / Z-V)` na dole po prawej. Rejestry `V0–VF` wynoszą `0x00 (  0)`, `PC: 0x200`, `I : 0x000`, `SP: 0`, `DT:0 ST:0`, a etykieta statusu wyświetla `Loaded: Catch the Star`. |

### TC002
| Pole | Opis |
| :--- | :--- |
| **ID** | TC002 |
| **Tytuł** | Sterowanie paletką i zliczanie punktów w grze `Catch the Star` |
| **Warunki początkowe** | Aplikacja jest uruchomiona, załadowany jest program `Catch the Star`. |
| **Kroki testowe** | 1. Kliknij przycisk `Run`.<br>2. Używaj przycisków `4` i `6` na `Hex Keypad` (lub klawiszy `Q` i `E` na klawiaturze), aby ustawić paletkę pod spadającą gwiazdką.<br>3. Doprowadź do złapania gwiazdki przez paletkę. |
| **Oczekiwany rezultat** | Status zmienia się na `Status: Running`. Paletka przesuwa się w lewo i w prawo po ekranie. Po zderzeniu gwiazdki z paletką słychać krótki sygnał dźwiękowy, wartość rejestru `V5` zwiększa się o `1`, a u góry pojawia się nowa gwiazdka w losowej kolumnie. |

### TC003
| Pole | Opis |
| :--- | :--- |
| **ID** | TC003 |
| **Tytuł** | Zatrzymanie działającej symulacji przyciskiem `Pause` |
| **Warunki początkowe** | Dowolny program animowany lub gra jest w trakcie wykonywania (`Status: Running`). |
| **Kroki testowe** | 1. Kliknij przycisk `Pause`.<br>2. Obserwuj ekran `Canvas` oraz panel rejestrów przez ok. 2 sekundy. |
| **Oczekiwany rezultat** | Status zmienia się na `Status: Paused`. Animacja zostaje natychmiast zatrzymana, a wartości wszystkich rejestrów oraz licznika `PC` nie ulegają zmianie. |

### TC004
| Pole | Opis |
| :--- | :--- |
| **ID** | TC004 |
| **Tytuł** | Wykonywanie pojedynczych instrukcji przyciskiem `Step` |
| **Warunki początkowe** | Z listy wybrano program `Arithmetic Loop`, kliknięto `Load Sample`, symulacja jest zatrzymana (`PC: 0x200`). |
| **Kroki testowe** | 1. Kliknij przycisk `Step` jeden raz i odczytaj wartość `PC` oraz status.<br>2. Kliknij przycisk `Step` drugi raz i odczytaj wartość `V1` oraz `PC`. |
| **Oczekiwany rezultat** | Po pierwszym kliknięciu status zmienia się na `Status: Single Step`, a `PC` wskazuje `0x202`. Po drugim kliknięciu `V1` przyjmuje wartość `0x05 (  5)`, a `PC` wskazuje `0x204`. |

### TC005
| Pole | Opis |
| :--- | :--- |
| **ID** | TC005 |
| **Tytuł** | Pełne wykonanie programu `Arithmetic Loop` i weryfikacja wyniku |
| **Warunki początkowe** | Załadowano program `Arithmetic Loop`. |
| **Kroki testowe** | 1. Kliknij przycisk `Run`.<br>2. Odczekaj ok. 1 sekundę i kliknij `Pause`.<br>3. Odczytaj wartości rejestrów `V0`, `V1` oraz `PC`. |
| **Oczekiwany rezultat** | Rejestr `V0` zawiera wynik sumowania `0x0F ( 15)`, rejestr `V1` wynosi `0x00 (  0)`, a `PC` zatrzymał się na adresie pętli końcowej `0x20C`. |

### TC006
| Pole | Opis |
| :--- | :--- |
| **ID** | TC006 |
| **Tytuł** | Rysowanie pikseli i czyszczenie ekranu w programie `Pixel Painter` |
| **Warunki początkowe** | Wybrano i załadowano program `Pixel Painter`, a następnie kliknięto `Run`. |
| **Kroki testowe** | 1. Przytrzymaj przycisk `6` (lub klawisz `E`) przez krótką chwilę, a następnie `8` (lub `S`).<br>2. Naciśnij przycisk `0` (lub klawisz `X`). |
| **Oczekiwany rezultat** | Przesuwanie kursora w prawo i w dół zostawia ciągły zielony ślad na ekranie `Canvas`. Po naciśnięciu `0` cały ekran zostaje wyczyszczony. |

### TC007
| Pole | Opis |
| :--- | :--- |
| **ID** | TC007 |
| **Tytuł** | Blokujące oczekiwanie na klawisz i wyświetlanie znaku w `Keypad HEX Echo` |
| **Warunki początkowe** | Wybrano i załadowano program `Keypad HEX Echo`, a następnie kliknięto `Run`. |
| **Kroki testowe** | 1. Obserwuj ekran przed naciśnięciem jakiegokolwiek klawisza.<br>2. Kliknij i zwolnij przycisk `A` na `Hex Keypad` (lub klawisz `Z`).<br>3. Kliknij i zwolnij przycisk `F` (lub klawisz `V`). |
| **Oczekiwany rezultat** | Do momentu wciśnięcia pierwszego klawisza ekran pozostaje pusty. Po kliknięciu `A` na środku pojawia się znak szesnastkowy `A` i słychać sygnał dźwiękowy; po kliknięciu `F` ekran się czyści i wyświetla się znak `F` z sygnałem dźwiękowym. |

### TC008
| Pole | Opis |
| :--- | :--- |
| **ID** | TC008 |
| **Tytuł** | Zapis i przywrócenie migawki stanu CPU (`Save Snapshot` / `Restore Snapshot`) |
| **Warunki początkowe** | Wybrano i załadowano program `Bouncing Square`, kliknięto `Run` i odczekano ok. 1 sekundę. |
| **Kroki testowe** | 1. Kliknij `Pause`, a następnie `Save Snapshot`.<br>2. Zanotuj aktualne wartości `PC`, `V0` oraz `V1`.<br>3. Kliknij `Run`, odczekaj ok. 2 sekundy i kliknij `Pause`.<br>4. Kliknij przycisk `Restore Snapshot`. |
| **Oczekiwany rezultat** | Po kroku 1 status zmienia się na `Status: Snapshot Saved`. Po kroku 4 status zmienia się na `Status: Snapshot Restored`, a `PC` oraz wszystkie rejestry `V0–VF` (w tym `V0` i `V1`) wracają do wartości zanotowanych w kroku 2. Po ponownym kliknięciu `Run` kwadrat dalej porusza się od przywróconych współrzędnych. |

### TC009
| Pole | Opis |
| :--- | :--- |
| **ID** | TC009 |
| **Tytuł** | Resetowanie stanu maszyny wirtualnej przyciskiem `Reset` |
| **Warunki początkowe** | Dowolny program działał przez kilka sekund i zmienił zawartość ekranu oraz rejestrów. |
| **Kroki testowe** | 1. Kliknij przycisk `Reset`. |
| **Oczekiwany rezultat** | Symulacja zostaje zatrzymana, ekran `Canvas` jest wyczyszczony, rejestry `V0–VF` wracają do `0x00 (  0)`, `I : 0x000`, `SP: 0`, `DT:0 ST:0`, `PC: 0x200`, a status wyświetla `Loaded: Current ROM`. |

### TC010
| Pole | Opis |
| :--- | :--- |
| **ID** | TC010 |
| **Tytuł** | Obsługa pliku ROM przekraczającego limit pamięci CHIP-8 |
| **Warunki początkowe** | Aplikacja jest uruchomiona; na dysku przygotowano plik większy niż 3584 bajty (np. 4096 bajtów). |
| **Kroki testowe** | 1. Kliknij przycisk `Open .ch8 File...`.<br>2. W oknie wyboru pliku wskaż przygotowany plik przekraczający 3584 bajty i zatwierdź. |
| **Oczekiwany rezultat** | Aplikacja nie ulega awarii i wyświetla okno błędu `ROM Load Error` z komunikatem `ROM size exceeds 3584 bytes limit.`. |