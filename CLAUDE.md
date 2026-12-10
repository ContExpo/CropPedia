# CropPedia — Contesto di progetto per Claude Code

App Android personale per la gestione dell'orto: knowledge base delle varietà, tracciamento del semenzaio, import CSV in bulk, assistente AI che legge i dati e suggerisce cosa fare.

- Cartella di lavoro: `C:\Users\a.espositoinchiostro\Desktop\CropPedia`
- Sviluppatore: unico utente, conosce web e programmazione tradizionale, usa l'AI per sviluppare. Spiega brevemente le scelte non ovvie.
- Lingua dell'interfaccia: **italiano** (stringhe in `strings.xml`, pronte per eventuale localizzazione). Codice, nomi di classi/campi e commit in **inglese**.
- Solo Android. Nessuna esigenza iOS.

## Stack deciso

- **Kotlin** + **Jetpack Compose** (Material 3)
- **Room** (SQLite) come database locale — approccio **local-first**, l'app deve funzionare offline (nell'orto spesso non c'è campo)
- **Navigation Compose**, architettura **MVVM** (ViewModel + StateFlow), repository per l'accesso ai dati
- **Hilt** per la dependency injection (**deciso**; niente Koin). I `Worker` non usano `hilt-work`: accedono al grafo con un `@EntryPoint` (`WeatherWorkerEntryPoint`)
- **DataStore** per le impostazioni
- **WorkManager** per promemoria e notifiche
- **Ktor client** (motore OkHttp) + **kotlinx-serialization** per le chiamate di rete (meteo, AI); un solo `HttpClient` singleton fornito da `core/network/NetworkModule.kt`. Retrofit scartato
- **Coil** per le foto
- CSV: parser/writer RFC 4180 scritto in casa (`core/csv/Csv.kt`) al posto di `kotlin-csv`: dà numeri di riga esatti per il report, rilevamento del separatore e nessuna dipendenza in più
- `minSdk` 26 circa, `targetSdk` l'ultimo stabile. Usare version catalog (`libs.versions.toml`).

Non aggiungere librerie fuori da questa lista senza dirlo e motivarlo.

## Persistenza: SQLite, non CSV

Il database è **SQLite via Room**. Il CSV serve solo per importare/esportare (bulk, backup, round-trip). Le impostazioni (tema, località, allerte meteo, ultimo controllo meteo) stanno in **DataStore**.

## Ambiente di sviluppo

- Windows. Il progetto è creato/aperto anche con **Android Studio** (preview Compose, Database Inspector, emulatore).
- Build da terminale: `.\gradlew.bat assembleDebug`, test: `.\gradlew.bat test`.
- Installazione su dispositivo: `adb install -r app\build\outputs\apk\debug\app-debug.apk` (se `adb` è nel PATH).
- Dopo ogni modifica significativa: **compila e controlla gli errori** prima di dichiarare il lavoro finito. Se non riesci a compilare, dillo esplicitamente.
- Usa Git. Commit piccoli e descrittivi, uno per funzionalità.

## Modello dati (Room)

### `Variety` — scheda varietà (cuore della knowledge base)
| Campo | Tipo | Note |
|---|---|---|
| `id` | Long PK autogenerate | |
| `name` | String | Nome varietà, es. "Pomodoro Cuore di Bue". **Chiave naturale** per l'upsert da CSV (confronto normalizzato: trim, minuscolo, senza accenti) |
| `nameNormalized` | String | Forma normalizzata di `name` (indice **unique**): calcolata dal repository a ogni salvataggio, non va impostata a mano. Migrazione 1→2 la popola; in caso di nomi duplicati preesistenti aggiunge `#id` |
| `species` | String? | Nome scientifico, es. *Solanum lycopersicum* |
| `family` | String? | Famiglia botanica (serve per le rotazioni) |
| `category` | String? | ortaggio, aromatica, fiore, ecc. |
| `description` | String? | Descrizione approfondita (testo lungo) |
| `cultivationNotes` | String? | Indicazioni di coltivazione (testo lungo) |
| `sowingMonths` | Set<Int> | Mesi 1–12, salvato con TypeConverter come stringa "3,4,5" |
| `transplantMonths` | Set<Int> | idem |
| `harvestMonths` | Set<Int> | idem |
| `sowingDepthCm` | Float? | |
| `spacingPlantCm` | Int? | Distanza sulla fila |
| `spacingRowCm` | Int? | Distanza tra le file |
| `sunExposure` | String? | pieno sole / mezz'ombra / ombra |
| `waterNeeds` | String? | basso / medio / alto |
| `soilNotes` | String? | |
| `germinationDaysMin/Max` | Int? | |
| `harvestDaysMin/Max` | Int? | Giorni dal trapianto/semina alla raccolta |
| `companions` | String? | Consociazioni favorevoli (nomi, separati da `|`) |
| `antagonists` | String? | Consociazioni sfavorevoli |
| `pestsDiseases` | String? | Parassiti e malattie tipici |
| `seedSource` | String? | Provenienza semi |
| `tags` | String? | Separati da `|` |
| `notes` | String? | Note personali |
| `createdAt`, `updatedAt` | Long | epoch millis |

### `SeedCode` — lista chiave → valore delle sigle del semenzaio
Nel semenzaio la varietà è identificata da una sigla (es. `P3`).
| Campo | Tipo | Note |
|---|---|---|
| `code` | String PK (unique, case-insensitive) | La sigla |
| `varietyId` | Long? FK → Variety | Collegamento alla scheda (nullable: la sigla può esistere prima della scheda) |
| `label` | String | Il "valore" leggibile, es. "Pomodoro S. Marzano" (mostrato anche se `varietyId` è null) |
| `notes` | String? | |

Requisiti: ricerca immediata per sigla (da qualsiasi schermata, campo di ricerca veloce); dalla sigla si apre direttamente la scheda della varietà; più sigle possono puntare alla stessa varietà.

### `SowingBatch` — lotto di semina (tracker del semenzaio)
`id`, `varietyId` FK, `seedCode` String? , `sowingDate`, `quantity` Int?, `location` String? (vassoio/cella), `status` (SOWN, GERMINATED, TRANSPLANTED, HARVESTED, FAILED), `germinationDate`?, `germinatedCount`?, `transplantDate`?, `notes`.

### `JournalEntry` — diario
`id`, `date`, `text`, `varietyId`?, `batchId`?, `photoUris` (lista), `type` (semina, trapianto, trattamento, raccolto, nota).

### Da fare in seguito (non MVP)
`SeedInventory` (quantità, scadenza, provenienza), `Bed`/`Planting` (mappa e rotazioni), `Harvest` (rese), `Treatment`.

## Import CSV in bulk

Due importatori, accessibili da una schermata "Importa / Esporta".

**Regole comuni**
- Selezione file con il Storage Access Framework (`ActivityResultContracts.OpenDocument`), niente permessi di storage estesi.
- Codifica UTF-8 (tollerare il BOM). Separatore **`;` di default** (Excel italiano), con rilevamento automatico di `,`.
- Prima riga = intestazioni; i nomi colonna sono quelli sotto, ordine libero, colonne mancanti ammesse, colonne sconosciute ignorate con avviso.
- Flusso: **scegli file → anteprima (prime righe + conteggio) → validazione → conferma → report finale** (inserite / aggiornate / saltate, con numero di riga ed errore per ognuna). Niente import "al buio".
- **Upsert**: se la chiave naturale esiste già, aggiorna solo i campi presenti e non vuoti nel CSV, senza cancellare i dati esistenti.
- Import in un'unica transazione Room (o per blocchi) per non lasciare dati a metà.
- Fornire un pulsante "Scarica CSV modello" e un'**esportazione** nello stesso formato (backup e round-trip).
- Mesi nel CSV: lista separata da `|` di numeri 1–12 (`3|4|5`). Accettare anche abbreviazioni italiane (`mar|apr|mag`).

**`varieties.csv`** — chiave: `name`
```
name;species;family;category;description;cultivationNotes;sowingMonths;transplantMonths;harvestMonths;sowingDepthCm;spacingPlantCm;spacingRowCm;sunExposure;waterNeeds;soilNotes;germinationDaysMin;germinationDaysMax;harvestDaysMin;harvestDaysMax;companions;antagonists;pestsDiseases;seedSource;tags;notes
Pomodoro Cuore di Bue;Solanum lycopersicum;Solanaceae;ortaggio;Varietà a frutto grosso...;Semina in semenzaio a caldo...;2|3;5;7|8|9;0.5;50;100;pieno sole;alto;terreno ricco e drenato;6;10;90;120;basilico|carota;patata|finocchio;peronospora|dorifora;Fornitore X;tradizionale|grosso;
```

**`seedcodes.csv`** — chiave: `code`
```
code;label;varietyName;notes
P3;Pomodoro Cuore di Bue;Pomodoro Cuore di Bue;semi 2025
```
`varietyName` viene risolto sul nome normalizzato; se non esiste, la sigla viene importata con `varietyId = null` e segnalata nel report.

## Integrazione AI

Obiettivo: un assistente che legge le varietà e le semine dell'utente e dice **cosa fare adesso**.

**Principio di progetto: l'app calcola, l'AI spiega.** Il calcolo di "cosa è in finestra" (mesi di semina, trapianto, raccolta rispetto alla data odierna; lotti in attesa di trapianto da troppo tempo) è codice deterministico e testabile. All'AI si passa il risultato già filtrato, non l'intero database, per ridurre errori e costi.

- Provider: **API Anthropic (Claude)**. Nome del modello **configurabile** (impostazione/costante), non cablato nel codice.
- **La chiave API non va mai nel codice né nel repository.** MVP: l'utente la inserisce nelle impostazioni e viene salvata cifrata (EncryptedSharedPreferences / Android Keystore). Evoluzione possibile: un piccolo backend proxy.
- Contesto da inviare: data odierna, zona/località (impostazione utente), meteo recente e previsioni se disponibili, varietà in finestra (campi rilevanti), lotti di semina attivi con stato ed età, ultime voci del diario.
- Casi d'uso: "cosa faccio questa settimana?", "cosa posso seminare ora?", domande libere sulla coltivazione di una varietà, riepilogo del semenzaio.
- Risposte in italiano, concise, con elenco di azioni; indicare sempre a quale varietà/lotto ci si riferisce.
- Se offline o senza chiave: mostrare comunque il calendario calcolato localmente (l'AI è un extra, non un requisito per usare l'app).
- Gestire in modo esplicito errori di rete, timeout, rate limit, e mostrare lo stato di caricamento.
- Fase successiva: diagnosi da foto (parassiti/malattie) e chat che interroga il database tramite tool.

## Calendario e allerte meteo

- **Calendario "cosa fare ora"** (`feature/calendar`): `buildCalendarReport(today, varieties, batches)` è una funzione pura e testata. Restituisce le varietà in finestra questo mese (semina/trapianto/raccolta, con l'indicazione "ultimo mese utile"), quelle che si aprono il mese dopo, e i lotti da controllare: germinazione in ritardo (oltre `germinationDaysMax`, 21 giorni se ignoto), germinati in attesa di trapianto da più di 28 giorni, germinati in stagione di trapianto, trapiantati da almeno `harvestDaysMin`. Sezione di navigazione dedicata (5 tab: Varietà, Sigle, Semenzaio, Calendario, Assistente).
- **Località**: inserimento **manuale** (decisione presa; niente GPS/permessi di posizione). Si cerca per nome con la geocoding di Open-Meteo e si sceglie il risultato; salvata in DataStore (nome + coordinate).
- **Meteo**: **Open-Meteo** (gratuito, senza chiave). Previsione giornaliera a 7 giorni: minima/massima, pioggia, raffiche.
- **Allerte** (`feature/weather`): `WeatherCheckWorker` (WorkManager, periodico ogni giorno attorno alle 07:00, richiede rete) scarica la previsione dei prossimi 7 giorni e `computeAlerts` produce le allerte con soglie fisse (`AlertThresholds`): gelo ≤ 0 °C, caldo ≥ 35 °C, pioggia ≥ 20 mm/giorno, raffiche ≥ 60 km/h. Una notifica per allerta nuova: le chiavi `TIPO|data` già notificate sono salvate per non ripeterle. Può essere disattivato dalle impostazioni; "Controlla ora" aggiorna il calendario senza notificare. Soglie non ancora modificabili dall'utente.
- Android 13+: il permesso `POST_NOTIFICATIONS` si chiede dalla schermata Impostazioni quando si attivano le allerte.

## Funzionalità e roadmap

**MVP (in quest'ordine)**
1. Scheletro progetto, tema Material 3, navigazione, database Room con le entità sopra, test sui DAO.
2. Lista varietà con ricerca e filtri (categoria, mese di semina, tag) + scheda dettaglio + creazione/modifica manuale.
3. Import/export CSV delle varietà (con anteprima e report).
4. ✅ Tabella sigle (`SeedCode`): CRUD, ricerca veloce (icona lente in ogni schermata principale), import/export CSV, collegamento alla scheda (e sigle mostrate nella scheda varietà).
5. ✅ Tracker semenzaio (`SowingBatch`): creazione con sigla, cambio stato (anche con un tocco), età del lotto.
6. ✅ Calendario colturale "cosa fare ora" calcolato localmente + località manuale + allerte meteo giornaliere.
7. Assistente AI sul contesto calcolato.

**Dopo l'MVP**
- Altri promemoria con WorkManager (le allerte meteo ci sono già)
- Diario con foto
- Soglie delle allerte meteo modificabili
- Mappa aiuole e rotazioni colturali (famiglie botaniche)
- Inventario semi, raccolti e statistiche per varietà
- Etichette stampabili con QR code (sigla → scheda)
- Backup su Google Drive, widget "da fare oggi"

## Convenzioni di codice

- Struttura a package per funzionalità (`feature/varieties`, `feature/seedcodes`, `feature/sowing`, `feature/ai`, `data/`, `core/`), non per tipo di classe.
- Una sola fonte di verità per lo stato UI (`StateFlow` nel ViewModel); i composable sono senza logica di business.
- Room: DAO con `Flow` per le liste, migrazioni esplicite quando lo schema cambia (esportare lo schema, `exportSchema = true`).
- Nessuna stringa utente cablata nei composable: usare `strings.xml`.
- Gestione errori esplicita, nessun `catch` che inghiotte le eccezioni in silenzio.
- Test: unit test per parsing CSV, normalizzazione nomi, calcolo delle finestre colturali, mapping mesi; test DAO con Room in-memory.
- Non cancellare né sovrascrivere dati dell'utente senza conferma esplicita.

## Come lavorare con me

- Procedi **un passo della roadmap alla volta**; a fine passo compila, riassumi in poche righe cosa è stato fatto e cosa provare sul telefono.
- Se una scelta è ambigua o cambia lo schema dati, **chiedi prima** invece di decidere da solo.
- Se qualcosa in questo documento è in conflitto con la realtà del progetto, segnalalo e proponi di aggiornare questo file.
- Mantieni questo file aggiornato quando cambiano decisioni importanti (stack, schema, formato CSV).

## Decisioni ancora aperte

- Nome del pacchetto: in uso `contexpo.croppedia.app`
- Campi extra della scheda varietà da aggiungere dopo aver visto i dati reali
