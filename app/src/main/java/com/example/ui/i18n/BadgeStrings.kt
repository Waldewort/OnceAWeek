package com.example.ui.i18n

import com.example.data.BadgeCategory
import com.example.data.BadgeMetric
import com.example.data.BadgeRarity
import com.example.data.BadgeSeries
import com.example.data.BadgeSortMode
import com.example.data.MemoryBadgeDefinition

data class BadgeUiStrings(
    val badgesTitle: String,
    val unlockedOfTotal: (unlocked: Int, total: Int) -> String,
    val yourCollection: String,
    val tapUpToFiveHint: String,
    val searchPlaceholder: String,
    val sortLabel: String,
    val allTopics: String,
    val statusAll: String,
    val statusUnlocked: String,
    val statusLocked: String,
    val emptyFilter: String,
    val maxFiveHint: String,
    val badgeNew: String,
    val activeInProfile: String,
    val unlockedLabel: String,
    val lockedLabel: String,
    val inProfileLabel: String,
    val newBadgeUnlocked: String,
    val newBadgeQueueLeft: (remaining: Int) -> String,
    val showInProfile: String,
    val nextBadge: String,
    val awesome: String,
    val startingClimb: String,
    val noBioYet: String,
    val highestStreak: String,
    val totalMomentsLabel: String,
    val groupSingular: String,
    val groupPlural: String,
    val recentDueDays: String,
    val sinceDate: (date: String) -> String,
    val badgesGlobalNote: String,
    val youSuffix: String,
    val sharedMomentDesc: String,
    val missedDayDesc: String,
    val badgeInfoHint: String,
    val rarityLabels: Map<BadgeRarity, String>,
    val categoryLabels: Map<BadgeCategory, String>,
    val seriesLabels: Map<BadgeSeries, String>,
    val sortLabels: Map<BadgeSortMode, String>
)

private val DeBadgeUi = BadgeUiStrings(
    badgesTitle = "Abzeichen",
    unlockedOfTotal = { u, t -> "$u von $t freigeschaltet" },
    yourCollection = "Deine Sammlung",
    tapUpToFiveHint = "Tippe auf bis zu 5 freigeschaltete Abzeichen fürs Profil",
    searchPlaceholder = "Suchen (z. B. Länder, Video, Serie…)",
    sortLabel = "Sortierung:",
    allTopics = "Alle Themen",
    statusAll = "Alle",
    statusUnlocked = "Freigeschaltet",
    statusLocked = "Offen",
    emptyFilter = "Keine Abzeichen für diesen Filter gefunden.",
    maxFiveHint = "Du zeigst bereits 5 Abzeichen im Profil. Entferne oben eines, um ein anderes zu wählen.",
    badgeNew = "NEU",
    activeInProfile = "Im Profil aktiv",
    unlockedLabel = "Freigeschaltet",
    lockedLabel = "Gesperrt",
    inProfileLabel = "Im Profil",
    newBadgeUnlocked = "Neues Abzeichen!",
    newBadgeQueueLeft = { n -> "Neues Abzeichen · noch $n" },
    showInProfile = "Im Profil zeigen",
    nextBadge = "Nächstes",
    awesome = "Super!",
    startingClimb = "Startet den Aufstieg",
    noBioYet = "Noch keine Beschreibung hinterlegt.",
    highestStreak = "Höchster Streak",
    totalMomentsLabel = "Momente gesamt",
    groupSingular = "Gruppe",
    groupPlural = "Gruppen",
    recentDueDays = "Letzte Sendetage (diese Gruppe)",
    sinceDate = { d -> "Seit $d" },
    badgesGlobalNote = "Memory Points und Abzeichen zählen über alle Gruppen hinweg.",
    youSuffix = "(Du)",
    sharedMomentDesc = "Geteilt",
    missedDayDesc = "Verpasst",
    badgeInfoHint = "Tippe auf eine Person für Beschreibung, Memory Points & Abzeichen.",
    rarityLabels = mapOf(
        BadgeRarity.COMMON to "Gewöhnlich",
        BadgeRarity.RARE to "Selten",
        BadgeRarity.EPIC to "Episch",
        BadgeRarity.LEGENDARY to "Legendär"
    ),
    categoryLabels = mapOf(
        BadgeCategory.MOMENTS to "Momente",
        BadgeCategory.STREAKS to "Gipfel & Punkte",
        BadgeCategory.TRAVEL to "Welt & Länder",
        BadgeCategory.TIME to "Zeit & Saison",
        BadgeCategory.COMMUNITY to "Gruppen & Alben"
    ),
    seriesLabels = mapOf(
        BadgeSeries.MOMENTS_TOTAL to "Momente gesamt",
        BadgeSeries.PHOTOS to "Fotos",
        BadgeSeries.VIDEOS to "Videos",
        BadgeSeries.STREAKS to "Gipfel-Serien",
        BadgeSeries.MEMORY_POINTS to "Memory Points",
        BadgeSeries.COUNTRIES to "Länder",
        BadgeSeries.PLACES to "Orte & Karte",
        BadgeSeries.WORLD_DISTANCE to "Kontinente & Fernreisen",
        BadgeSeries.LOYALTY to "Treue & Jubiläum",
        BadgeSeries.TIME_OF_DAY to "Tageszeiten & Wochenende",
        BadgeSeries.SEASONS to "Jahreszeiten",
        BadgeSeries.GROUPS to "Gruppen",
        BadgeSeries.ALBUMS to "Alben & Geschichten",
        BadgeSeries.SOCIAL to "Kommentare & Reaktionen"
    ),
    sortLabels = mapOf(
        BadgeSortMode.SERIES to "Reihenfolge",
        BadgeSortMode.PROGRESS to "Fortschritt",
        BadgeSortMode.RARITY to "Seltenheit"
    )
)

private val EnBadgeUi = BadgeUiStrings(
    badgesTitle = "Badges",
    unlockedOfTotal = { u, t -> "$u of $t unlocked" },
    yourCollection = "Your collection",
    tapUpToFiveHint = "Tap up to 5 unlocked badges to display on your profile",
    searchPlaceholder = "Search (e.g. countries, video, streak…)",
    sortLabel = "Sort:",
    allTopics = "All topics",
    statusAll = "All",
    statusUnlocked = "Unlocked",
    statusLocked = "Locked",
    emptyFilter = "No badges match this filter.",
    maxFiveHint = "You already show 5 badges on your profile. Remove one above first.",
    badgeNew = "NEW",
    activeInProfile = "Shown on profile",
    unlockedLabel = "Unlocked",
    lockedLabel = "Locked",
    inProfileLabel = "On profile",
    newBadgeUnlocked = "New badge!",
    newBadgeQueueLeft = { n -> "New badge · $n left" },
    showInProfile = "Show on profile",
    nextBadge = "Next",
    awesome = "Awesome!",
    startingClimb = "Starting the climb",
    noBioYet = "No bio added yet.",
    highestStreak = "Best streak",
    totalMomentsLabel = "Total moments",
    groupSingular = "Group",
    groupPlural = "Groups",
    recentDueDays = "Recent share days (this group)",
    sinceDate = { d -> "Since $d" },
    badgesGlobalNote = "Memory Points and badges count across all groups.",
    youSuffix = "(You)",
    sharedMomentDesc = "Shared",
    missedDayDesc = "Missed",
    badgeInfoHint = "Tap someone to view their bio, Memory Points & badges.",
    rarityLabels = mapOf(
        BadgeRarity.COMMON to "Common",
        BadgeRarity.RARE to "Rare",
        BadgeRarity.EPIC to "Epic",
        BadgeRarity.LEGENDARY to "Legendary"
    ),
    categoryLabels = mapOf(
        BadgeCategory.MOMENTS to "Moments",
        BadgeCategory.STREAKS to "Peaks & Points",
        BadgeCategory.TRAVEL to "World & Countries",
        BadgeCategory.TIME to "Time & Seasons",
        BadgeCategory.COMMUNITY to "Groups & Albums"
    ),
    seriesLabels = mapOf(
        BadgeSeries.MOMENTS_TOTAL to "Total moments",
        BadgeSeries.PHOTOS to "Photos",
        BadgeSeries.VIDEOS to "Videos",
        BadgeSeries.STREAKS to "Peak streaks",
        BadgeSeries.MEMORY_POINTS to "Memory Points",
        BadgeSeries.COUNTRIES to "Countries",
        BadgeSeries.PLACES to "Places & map",
        BadgeSeries.WORLD_DISTANCE to "Continents & distance",
        BadgeSeries.LOYALTY to "Loyalty & milestones",
        BadgeSeries.TIME_OF_DAY to "Time of day & weekend",
        BadgeSeries.SEASONS to "Seasons",
        BadgeSeries.GROUPS to "Groups",
        BadgeSeries.ALBUMS to "Albums & stories",
        BadgeSeries.SOCIAL to "Comments & reactions"
    ),
    sortLabels = mapOf(
        BadgeSortMode.SERIES to "Order",
        BadgeSortMode.PROGRESS to "Progress",
        BadgeSortMode.RARITY to "Rarity"
    )
)

fun badgeUiStringsFor(selected: AppLanguage): BadgeUiStrings =
    when (resolveEffectiveLanguage(selected)) {
        AppLanguage.DE -> DeBadgeUi
        AppLanguage.EN -> EnBadgeUi
        AppLanguage.ES -> EnBadgeUi.copy(
            badgesTitle = "Insignias", unlockedOfTotal = { u, t -> "$u de $t desbloqueadas" },
            yourCollection = "Tu colección", tapUpToFiveHint = "Elige hasta 5 insignias para tu perfil",
            searchPlaceholder = "Buscar (países, vídeo, racha…)", sortLabel = "Orden:",
            allTopics = "Todos los temas", statusAll = "Todas", statusUnlocked = "Desbloqueadas",
            statusLocked = "Pendientes", emptyFilter = "No hay insignias para este filtro.",
            maxFiveHint = "Ya muestras 5 insignias. Quita una arriba para cambiarla.",
            badgeNew = "NUEVA", activeInProfile = "Activa en perfil", unlockedLabel = "Desbloqueada",
            lockedLabel = "Bloqueada", inProfileLabel = "En perfil", newBadgeUnlocked = "¡Nueva insignia!",
            newBadgeQueueLeft = { n -> "Nueva insignia · quedan $n" }, showInProfile = "Mostrar",
            nextBadge = "Siguiente", awesome = "¡Genial!", startingClimb = "Iniciando el ascenso",
            noBioYet = "Sin descripción aún.", highestStreak = "Mejor racha",
            totalMomentsLabel = "Momentos totales", groupSingular = "Grupo", groupPlural = "Grupos",
            recentDueDays = "Últimos días programados", sinceDate = { d -> "Desde $d" },
            badgesGlobalNote = "Los Memory Points e insignias cuentan en todos los grupos.",
            youSuffix = "(Tú)", sharedMomentDesc = "Compartido", missedDayDesc = "Omitido",
            badgeInfoHint = "Toca a alguien para ver su perfil e insignias.",
            rarityLabels = mapOf(BadgeRarity.COMMON to "Común", BadgeRarity.RARE to "Rara", BadgeRarity.EPIC to "Épica", BadgeRarity.LEGENDARY to "Legendaria"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "Momentos", BadgeCategory.STREAKS to "Cumbres", BadgeCategory.TRAVEL to "Mundo", BadgeCategory.TIME to "Tiempo", BadgeCategory.COMMUNITY to "Grupos"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "Momentos totales", BadgeSeries.PHOTOS to "Fotos", BadgeSeries.VIDEOS to "Vídeos",
                BadgeSeries.STREAKS to "Rachas", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "Países",
                BadgeSeries.PLACES to "Lugares", BadgeSeries.WORLD_DISTANCE to "Continentes", BadgeSeries.LOYALTY to "Fidelidad",
                BadgeSeries.TIME_OF_DAY to "Horarios", BadgeSeries.SEASONS to "Estaciones", BadgeSeries.GROUPS to "Grupos",
                BadgeSeries.ALBUMS to "Álbumes", BadgeSeries.SOCIAL to "Comentarios"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "Orden", BadgeSortMode.PROGRESS to "Progreso", BadgeSortMode.RARITY to "Rareza")
        )
        AppLanguage.FR -> EnBadgeUi.copy(
            badgesTitle = "Badges", unlockedOfTotal = { u, t -> "$u sur $t débloqués" },
            yourCollection = "Votre collection", tapUpToFiveHint = "Choisissez jusqu'à 5 badges pour votre profil",
            searchPlaceholder = "Rechercher (pays, vidéo, série…)", sortLabel = "Tri :",
            allTopics = "Tous", statusAll = "Tous", statusUnlocked = "Débloqués", statusLocked = "À débloquer",
            emptyFilter = "Aucun badge pour ce filtre.",
            maxFiveHint = "Vous affichez déjà 5 badges. Retirez-en un en haut.",
            badgeNew = "NOUVEAU", activeInProfile = "Affiché", unlockedLabel = "Débloqué",
            lockedLabel = "Verrouillé", inProfileLabel = "Au profil", newBadgeUnlocked = "Nouveau badge !",
            newBadgeQueueLeft = { n -> "Nouveau badge · $n restants" }, showInProfile = "Afficher",
            nextBadge = "Suivant", awesome = "Super !", startingClimb = "Début de l'ascension",
            noBioYet = "Aucune description.", highestStreak = "Meilleure série",
            totalMomentsLabel = "Moments au total", groupSingular = "Groupe", groupPlural = "Groupes",
            recentDueDays = "Derniers jours prévus", sinceDate = { d -> "Depuis $d" },
            badgesGlobalNote = "Les Memory Points et badges comptent dans tous les groupes.",
            youSuffix = "(Vous)", sharedMomentDesc = "Partagé", missedDayDesc = "Manqué",
            badgeInfoHint = "Touchez quelqu'un pour voir son profil et ses badges.",
            rarityLabels = mapOf(BadgeRarity.COMMON to "Commun", BadgeRarity.RARE to "Rare", BadgeRarity.EPIC to "Épique", BadgeRarity.LEGENDARY to "Légendaire"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "Moments", BadgeCategory.STREAKS to "Sommets", BadgeCategory.TRAVEL to "Monde", BadgeCategory.TIME to "Saisons", BadgeCategory.COMMUNITY to "Groupes"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "Moments", BadgeSeries.PHOTOS to "Photos", BadgeSeries.VIDEOS to "Vidéos",
                BadgeSeries.STREAKS to "Séries", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "Pays",
                BadgeSeries.PLACES to "Lieux", BadgeSeries.WORLD_DISTANCE to "Continents", BadgeSeries.LOYALTY to "Fidélité",
                BadgeSeries.TIME_OF_DAY to "Horaires", BadgeSeries.SEASONS to "Saisons", BadgeSeries.GROUPS to "Groupes",
                BadgeSeries.ALBUMS to "Albums", BadgeSeries.SOCIAL to "Réactions"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "Ordre", BadgeSortMode.PROGRESS to "Progrès", BadgeSortMode.RARITY to "Rareté")
        )
        AppLanguage.IT -> EnBadgeUi.copy(
            badgesTitle = "Distintivi", unlockedOfTotal = { u, t -> "$u su $t sbloccati" },
            yourCollection = "La tua collezione", tapUpToFiveHint = "Scegli fino a 5 distintivi per il profilo",
            searchPlaceholder = "Cerca (paesi, video, serie…)", sortLabel = "Ordine:",
            allTopics = "Tutti i temi", statusAll = "Tutti", statusUnlocked = "Sbloccati", statusLocked = "Bloccati",
            emptyFilter = "Nessun distintivo per questo filtro.",
            maxFiveHint = "Mostri già 5 distintivi. Rimuovine uno sopra.",
            badgeNew = "NUOVO", activeInProfile = "Nel profilo", unlockedLabel = "Sbloccato",
            lockedLabel = "Bloccato", inProfileLabel = "Nel profilo", newBadgeUnlocked = "Nuovo distintivo!",
            newBadgeQueueLeft = { n -> "Nuovo · ne restano $n" }, showInProfile = "Mostra",
            nextBadge = "Avanti", awesome = "Fantastico!", startingClimb = "Inizio scalata",
            noBioYet = "Nessuna bio.", highestStreak = "Miglior serie",
            totalMomentsLabel = "Momenti totali", groupSingular = "Gruppo", groupPlural = "Gruppi",
            recentDueDays = "Ultimi giorni previsti", sinceDate = { d -> "Dal $d" },
            badgesGlobalNote = "Punti e distintivi valgono in tutti i gruppi.",
            youSuffix = "(Tu)", sharedMomentDesc = "Condiviso", missedDayDesc = "Saltato",
            badgeInfoHint = "Tocca una persona per vedere bio e distintivi.",
            rarityLabels = mapOf(BadgeRarity.COMMON to "Comune", BadgeRarity.RARE to "Raro", BadgeRarity.EPIC to "Epico", BadgeRarity.LEGENDARY to "Leggendario"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "Momenti", BadgeCategory.STREAKS to "Vette", BadgeCategory.TRAVEL to "Mondo", BadgeCategory.TIME to "Tempo", BadgeCategory.COMMUNITY to "Gruppi"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "Momenti totali", BadgeSeries.PHOTOS to "Foto", BadgeSeries.VIDEOS to "Video",
                BadgeSeries.STREAKS to "Serie", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "Paesi",
                BadgeSeries.PLACES to "Luoghi", BadgeSeries.WORLD_DISTANCE to "Continenti", BadgeSeries.LOYALTY to "Fedeltà",
                BadgeSeries.TIME_OF_DAY to "Orari", BadgeSeries.SEASONS to "Stagioni", BadgeSeries.GROUPS to "Gruppi",
                BadgeSeries.ALBUMS to "Album", BadgeSeries.SOCIAL to "Commenti"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "Ordine", BadgeSortMode.PROGRESS to "Progresso", BadgeSortMode.RARITY to "Rarità")
        )
        AppLanguage.PT -> EnBadgeUi.copy(
            badgesTitle = "Conquistas", unlockedOfTotal = { u, t -> "$u de $t liberadas" },
            yourCollection = "Sua coleção", tapUpToFiveHint = "Escolha até 5 conquistas para o perfil",
            searchPlaceholder = "Buscar (países, vídeo, seq.…)", sortLabel = "Ordem:",
            allTopics = "Todos os temas", statusAll = "Todas", statusUnlocked = "Liberadas", statusLocked = "Bloqueadas",
            emptyFilter = "Nenhuma conquista para este filtro.",
            maxFiveHint = "Você já exibe 5 conquistas. Remova uma acima.",
            badgeNew = "NOVO", activeInProfile = "No perfil", unlockedLabel = "Liberada",
            lockedLabel = "Bloqueada", inProfileLabel = "No perfil", newBadgeUnlocked = "Nova conquista!",
            newBadgeQueueLeft = { n -> "Nova · faltam $n" }, showInProfile = "Mostrar",
            nextBadge = "Próximo", awesome = "Incrível!", startingClimb = "Iniciando a escalada",
            noBioYet = "Sem bio ainda.", highestStreak = "Melhor sequência",
            totalMomentsLabel = "Momentos totais", groupSingular = "Grupo", groupPlural = "Grupos",
            recentDueDays = "Últimos dias marcados", sinceDate = { d -> "Desde $d" },
            badgesGlobalNote = "Pontos e conquistas contam em todos os grupos.",
            youSuffix = "(Você)", sharedMomentDesc = "Enviado", missedDayDesc = "Perdido",
            badgeInfoHint = "Toque em alguém para ver bio e conquistas.",
            rarityLabels = mapOf(BadgeRarity.COMMON to "Comum", BadgeRarity.RARE to "Rara", BadgeRarity.EPIC to "Épica", BadgeRarity.LEGENDARY to "Lendária"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "Momentos", BadgeCategory.STREAKS to "Picos", BadgeCategory.TRAVEL to "Mundo", BadgeCategory.TIME to "Tempo", BadgeCategory.COMMUNITY to "Grupos"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "Momentos", BadgeSeries.PHOTOS to "Fotos", BadgeSeries.VIDEOS to "Vídeos",
                BadgeSeries.STREAKS to "Sequências", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "Países",
                BadgeSeries.PLACES to "Locais", BadgeSeries.WORLD_DISTANCE to "Continentes", BadgeSeries.LOYALTY to "Fidelidade",
                BadgeSeries.TIME_OF_DAY to "Horários", BadgeSeries.SEASONS to "Estações", BadgeSeries.GROUPS to "Grupos",
                BadgeSeries.ALBUMS to "Álbuns", BadgeSeries.SOCIAL to "Reações"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "Ordem", BadgeSortMode.PROGRESS to "Progresso", BadgeSortMode.RARITY to "Raridade")
        )
        AppLanguage.NL -> EnBadgeUi.copy(
            badgesTitle = "Badges", unlockedOfTotal = { u, t -> "$u van $t ontgrendeld" },
            yourCollection = "Jouw collectie", tapUpToFiveHint = "Kies tot 5 badges voor je profiel",
            searchPlaceholder = "Zoeken (landen, video…)", sortLabel = "Sort:",
            allTopics = "Alle thema's", statusAll = "Alle", statusUnlocked = "Ontgrendeld", statusLocked = "Gesloten",
            emptyFilter = "Geen badges voor dit filter.",
            maxFiveHint = "Je toont al 5 badges. Verwijder er eerst een.",
            badgeNew = "NIEUW", activeInProfile = "Op profiel", unlockedLabel = "Ontgrendeld",
            lockedLabel = "Gesloten", inProfileLabel = "Op profiel", newBadgeUnlocked = "Nieuwe badge!",
            newBadgeQueueLeft = { n -> "Nieuw · nog $n" }, showInProfile = "Toon",
            nextBadge = "Volgende", awesome = "Top!", startingClimb = "Start de klim",
            noBioYet = "Nog geen bio.", highestStreak = "Topreeks",
            totalMomentsLabel = "Totaal momenten", groupSingular = "Groep", groupPlural = "Groepen",
            recentDueDays = "Laatste postdagen", sinceDate = { d -> "Sinds $d" },
            badgesGlobalNote = "Punten en badges tellen in alle groepen.",
            youSuffix = "(Jij)", sharedMomentDesc = "Gedeeld", missedDayDesc = "Gemist",
            badgeInfoHint = "Tik op iemand voor bio en badges.",
            rarityLabels = mapOf(BadgeRarity.COMMON to "Gewoon", BadgeRarity.RARE to "Zeldzaam", BadgeRarity.EPIC to "Episch", BadgeRarity.LEGENDARY to "Legendarisch"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "Momenten", BadgeCategory.STREAKS to "Toppen", BadgeCategory.TRAVEL to "Wereld", BadgeCategory.TIME to "Tijd", BadgeCategory.COMMUNITY to "Groepen"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "Momenten", BadgeSeries.PHOTOS to "Foto's", BadgeSeries.VIDEOS to "Video's",
                BadgeSeries.STREAKS to "Reeksen", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "Landen",
                BadgeSeries.PLACES to "Plaatsen", BadgeSeries.WORLD_DISTANCE to "Continenten", BadgeSeries.LOYALTY to "Trouw",
                BadgeSeries.TIME_OF_DAY to "Tijden", BadgeSeries.SEASONS to "Seizoenen", BadgeSeries.GROUPS to "Groepen",
                BadgeSeries.ALBUMS to "Albums", BadgeSeries.SOCIAL to "Reacties"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "Volgorde", BadgeSortMode.PROGRESS to "Voortgang", BadgeSortMode.RARITY to "Zeldzaam")
        )
        AppLanguage.PL -> EnBadgeUi.copy(
            badgesTitle = "Odznaki", unlockedOfTotal = { u, t -> "$u z $t odblokowanych" },
            yourCollection = "Twoja kolekcja", tapUpToFiveHint = "Wybierz do 5 odznak na profil",
            searchPlaceholder = "Szukaj (kraje, film, seria…)", sortLabel = "Sortuj:",
            allTopics = "Wszystkie", statusAll = "Wszystkie", statusUnlocked = "Odblokowane", statusLocked = "Zablokowane",
            emptyFilter = "Brak odznak dla tego filtra.",
            maxFiveHint = "Masz już 5 odznak na profilu. Usuń jedną powyżej.",
            badgeNew = "NOWA", activeInProfile = "Na profilu", unlockedLabel = "Odblokowana",
            lockedLabel = "Zablokowana", inProfileLabel = "Na profilu", newBadgeUnlocked = "Nowa odznaka!",
            newBadgeQueueLeft = { n -> "Nowa · jeszcze $n" }, showInProfile = "Pokaż",
            nextBadge = "Dalej", awesome = "Super!", startingClimb = "Początek wspinaczki",
            noBioYet = "Brak opisu.", highestStreak = "Najlepsza seria",
            totalMomentsLabel = "Chwile razem", groupSingular = "Grupa", groupPlural = "Grupy",
            recentDueDays = "Ostatnie dni postów", sinceDate = { d -> "Od $d" },
            badgesGlobalNote = "Punkty i odznaki liczą się we wszystkich grupach.",
            youSuffix = "(Ty)", sharedMomentDesc = "Dodano", missedDayDesc = "Pominięto",
            badgeInfoHint = "Dotknij osoby, by zobaczyć opis i odznaki.",
            rarityLabels = mapOf(BadgeRarity.COMMON to "Zwykła", BadgeRarity.RARE to "Rzadka", BadgeRarity.EPIC to "Epicka", BadgeRarity.LEGENDARY to "Legendarna"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "Chwile", BadgeCategory.STREAKS to "Szczyty", BadgeCategory.TRAVEL to "Świat", BadgeCategory.TIME to "Czas", BadgeCategory.COMMUNITY to "Grupy"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "Chwile", BadgeSeries.PHOTOS to "Zdjęcia", BadgeSeries.VIDEOS to "Filmy",
                BadgeSeries.STREAKS to "Serie", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "Kraje",
                BadgeSeries.PLACES to "Miejsca", BadgeSeries.WORLD_DISTANCE to "Kontynenty", BadgeSeries.LOYALTY to "Staż",
                BadgeSeries.TIME_OF_DAY to "Pory dnia", BadgeSeries.SEASONS to "Pory roku", BadgeSeries.GROUPS to "Grupy",
                BadgeSeries.ALBUMS to "Albumy", BadgeSeries.SOCIAL to "Reakcje"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "Kolejność", BadgeSortMode.PROGRESS to "Postęp", BadgeSortMode.RARITY to "Rzadkość")
        )
        AppLanguage.TR -> EnBadgeUi.copy(
            badgesTitle = "Rozetler", unlockedOfTotal = { u, t -> "$t rozetten $u açıldı" },
            yourCollection = "Koleksiyonun", tapUpToFiveHint = "Profilinde göstermek için en fazla 5 rozet seç",
            searchPlaceholder = "Ara (ülke, video, seri…)", sortLabel = "Sırala:",
            allTopics = "Tümü", statusAll = "Tümü", statusUnlocked = "Açıldı", statusLocked = "Kilitli",
            emptyFilter = "Bu filtrede rozet yok.",
            maxFiveHint = "Profilde zaten 5 rozet var. Önce birini kaldır.",
            badgeNew = "YENİ", activeInProfile = "Profilde", unlockedLabel = "Açıldı",
            lockedLabel = "Kilitli", inProfileLabel = "Profilde", newBadgeUnlocked = "Yeni rozet!",
            newBadgeQueueLeft = { n -> "Yeni · $n kaldı" }, showInProfile = "Göster",
            nextBadge = "Sonraki", awesome = "Harika!", startingClimb = "Tırmanış başlıyor",
            noBioYet = "Henüz açıklama yok.", highestStreak = "En iyi seri",
            totalMomentsLabel = "Toplam an", groupSingular = "Grup", groupPlural = "Gruplar",
            recentDueDays = "Son paylaşım günleri", sinceDate = { d -> "$d tarihinden beri" },
            badgesGlobalNote = "Puanlar ve rozetler tüm gruplarda geçerlidir.",
            youSuffix = "(Sen)", sharedMomentDesc = "Paylaşıldı", missedDayDesc = "Kaçırıldı",
            badgeInfoHint = "Bilgi ve rozetler için birine dokun.",
            rarityLabels = mapOf(BadgeRarity.COMMON to "Yaygın", BadgeRarity.RARE to "Nadir", BadgeRarity.EPIC to "Epik", BadgeRarity.LEGENDARY to "Efsanevi"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "Anlar", BadgeCategory.STREAKS to "Zirveler", BadgeCategory.TRAVEL to "Dünya", BadgeCategory.TIME to "Zaman", BadgeCategory.COMMUNITY to "Gruplar"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "Toplam an", BadgeSeries.PHOTOS to "Fotoğraf", BadgeSeries.VIDEOS to "Video",
                BadgeSeries.STREAKS to "Seriler", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "Ülkeler",
                BadgeSeries.PLACES to "Yerler", BadgeSeries.WORLD_DISTANCE to "Kıtalar", BadgeSeries.LOYALTY to "Sadakat",
                BadgeSeries.TIME_OF_DAY to "Saatler", BadgeSeries.SEASONS to "Mevsimler", BadgeSeries.GROUPS to "Gruplar",
                BadgeSeries.ALBUMS to "Albümler", BadgeSeries.SOCIAL to "Yorumlar"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "Sıra", BadgeSortMode.PROGRESS to "İlerleme", BadgeSortMode.RARITY to "Nadirlik")
        )
        AppLanguage.RU -> EnBadgeUi.copy(
            badgesTitle = "Значки", unlockedOfTotal = { u, t -> "Открыто $u из $t" },
            yourCollection = "Ваша коллекция", tapUpToFiveHint = "Выберите до 5 значков для профиля",
            searchPlaceholder = "Поиск (страны, видео, серия…)", sortLabel = "Сорт.:",
            allTopics = "Все темы", statusAll = "Все", statusUnlocked = "Открытые", statusLocked = "Закрытые",
            emptyFilter = "Значки не найдены.",
            maxFiveHint = "Уже выбрано 5 значков. Уберите один сверху.",
            badgeNew = "НОВЫЙ", activeInProfile = "В профиле", unlockedLabel = "Открыт",
            lockedLabel = "Закрыт", inProfileLabel = "В профиле", newBadgeUnlocked = "Новый значок!",
            newBadgeQueueLeft = { n -> "Новый · ещё $n" }, showInProfile = "В профиль",
            nextBadge = "Далее", awesome = "Отлично!", startingClimb = "Начало пути",
            noBioYet = "Описание пока пусто.", highestStreak = "Лучшая серия",
            totalMomentsLabel = "Всего моментов", groupSingular = "Группа", groupPlural = "Группы",
            recentDueDays = "Последние дни", sinceDate = { d -> "С $d" },
            badgesGlobalNote = "Очки и значки общие для всех групп.",
            youSuffix = "(Вы)", sharedMomentDesc = "Отправлено", missedDayDesc = "Пропущено",
            badgeInfoHint = "Нажмите на участника для просмотра значков.",
            rarityLabels = mapOf(BadgeRarity.COMMON to "Обычный", BadgeRarity.RARE to "Редкий", BadgeRarity.EPIC to "Эпический", BadgeRarity.LEGENDARY to "Легендарный"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "Моменты", BadgeCategory.STREAKS to "Вершины", BadgeCategory.TRAVEL to "Мир", BadgeCategory.TIME to "Время", BadgeCategory.COMMUNITY to "Группы"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "Моменты", BadgeSeries.PHOTOS to "Фото", BadgeSeries.VIDEOS to "Видео",
                BadgeSeries.STREAKS to "Серии", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "Страны",
                BadgeSeries.PLACES to "Места", BadgeSeries.WORLD_DISTANCE to "Континенты", BadgeSeries.LOYALTY to "Стаж",
                BadgeSeries.TIME_OF_DAY to "Время суток", BadgeSeries.SEASONS to "Сезоны", BadgeSeries.GROUPS to "Группы",
                BadgeSeries.ALBUMS to "Альбомы", BadgeSeries.SOCIAL to "Реакции"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "Порядок", BadgeSortMode.PROGRESS to "Прогресс", BadgeSortMode.RARITY to "Редкость")
        )
        AppLanguage.JA -> EnBadgeUi.copy(
            badgesTitle = "バッジ", unlockedOfTotal = { u, t -> "$t 個中 $u 個獲得" },
            yourCollection = "コレクション", tapUpToFiveHint = "プロフィールに表示するバッジを5個まで選択",
            searchPlaceholder = "検索（国・動画・連続…）", sortLabel = "並び:",
            allTopics = "すべて", statusAll = "すべて", statusUnlocked = "獲得済み", statusLocked = "未獲得",
            emptyFilter = "一致するバッジがありません。",
            maxFiveHint = "すでに5個選択されています。",
            badgeNew = "NEW", activeInProfile = "表示中", unlockedLabel = "獲得済み",
            lockedLabel = "未獲得", inProfileLabel = "表示中", newBadgeUnlocked = "新しいバッジ！",
            newBadgeQueueLeft = { n -> "新バッジ · 残り $n" }, showInProfile = "表示",
            nextBadge = "次へ", awesome = "やったね！", startingClimb = "チャレンジ開始",
            noBioYet = "ひとことはまだありません。", highestStreak = "最高連続",
            totalMomentsLabel = "総投稿数", groupSingular = "グループ", groupPlural = "グループ",
            recentDueDays = "最近の予定日", sinceDate = { d -> "${d}から" },
            badgesGlobalNote = "ポイントとバッジは全グループ共通です。",
            youSuffix = "(あなた)", sharedMomentDesc = "共有済み", missedDayDesc = "未投稿",
            badgeInfoHint = "メンバーをタップするとバッジが見られます。",
            rarityLabels = mapOf(BadgeRarity.COMMON to "コモン", BadgeRarity.RARE to "レア", BadgeRarity.EPIC to "エピック", BadgeRarity.LEGENDARY to "レジェンド"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "投稿", BadgeCategory.STREAKS to "連続", BadgeCategory.TRAVEL to "世界", BadgeCategory.TIME to "時間", BadgeCategory.COMMUNITY to "グループ"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "総投稿", BadgeSeries.PHOTOS to "写真", BadgeSeries.VIDEOS to "動画",
                BadgeSeries.STREAKS to "連続記録", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "国",
                BadgeSeries.PLACES to "場所", BadgeSeries.WORLD_DISTANCE to "大陸", BadgeSeries.LOYALTY to "継続",
                BadgeSeries.TIME_OF_DAY to "時間帯", BadgeSeries.SEASONS to "季節", BadgeSeries.GROUPS to "グループ",
                BadgeSeries.ALBUMS to "アルバム", BadgeSeries.SOCIAL to "リアクション"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "順", BadgeSortMode.PROGRESS to "進捗", BadgeSortMode.RARITY to "レア度")
        )
        AppLanguage.KO -> EnBadgeUi.copy(
            badgesTitle = "배지", unlockedOfTotal = { u, t -> "${t}개 중 ${u}개 획득" },
            yourCollection = "내 컬렉션", tapUpToFiveHint = "프로필에 표시할 배지를 최대 5개 선택하세요",
            searchPlaceholder = "검색 (국가, 영상, 연속…)", sortLabel = "정렬:",
            allTopics = "전체", statusAll = "전체", statusUnlocked = "획득", statusLocked = "잠김",
            emptyFilter = "해당 필터에 배지가 없습니다.",
            maxFiveHint = "이미 5개를 표시 중입니다.",
            badgeNew = "NEW", activeInProfile = "표시 중", unlockedLabel = "획득",
            lockedLabel = "잠김", inProfileLabel = "표시 중", newBadgeUnlocked = "새 배지 획득!",
            newBadgeQueueLeft = { n -> "새 배지 · ${n}개 남음" }, showInProfile = "표시",
            nextBadge = "다음", awesome = "최고!", startingClimb = "도전 시작",
            noBioYet = "소개가 아직 없습니다.", highestStreak = "최고 연속",
            totalMomentsLabel = "총 게시물", groupSingular = "그룹", groupPlural = "그룹",
            recentDueDays = "최근 공유일", sinceDate = { d -> "$d 부터" },
            badgesGlobalNote = "포인트와 배지는 모든 그룹에 합산됩니다.",
            youSuffix = "(나)", sharedMomentDesc = "공유함", missedDayDesc = "놓침",
            badgeInfoHint = "멤버를 눌러 소개와 배지를 확인하세요.",
            rarityLabels = mapOf(BadgeRarity.COMMON to "일반", BadgeRarity.RARE to "희귀", BadgeRarity.EPIC to "영웅", BadgeRarity.LEGENDARY to "전설"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "순간", BadgeCategory.STREAKS to "연속", BadgeCategory.TRAVEL to "세계", BadgeCategory.TIME to "시간", BadgeCategory.COMMUNITY to "그룹"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "총 순간", BadgeSeries.PHOTOS to "사진", BadgeSeries.VIDEOS to "영상",
                BadgeSeries.STREAKS to "연속 기록", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "국가",
                BadgeSeries.PLACES to "장소", BadgeSeries.WORLD_DISTANCE to "대륙", BadgeSeries.LOYALTY to "기념일",
                BadgeSeries.TIME_OF_DAY to "시간대", BadgeSeries.SEASONS to "계절", BadgeSeries.GROUPS to "그룹",
                BadgeSeries.ALBUMS to "앨범", BadgeSeries.SOCIAL to "반응"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "순서", BadgeSortMode.PROGRESS to "진행도", BadgeSortMode.RARITY to "희귀도")
        )
        AppLanguage.ZH -> EnBadgeUi.copy(
            badgesTitle = "徽章", unlockedOfTotal = { u, t -> "已解锁 $u / $t" },
            yourCollection = "我的收藏", tapUpToFiveHint = "最多选择 5 枚徽章展示在主页",
            searchPlaceholder = "搜索（国家、视频、连胜…）", sortLabel = "排序：",
            allTopics = "全部", statusAll = "全部", statusUnlocked = "已解锁", statusLocked = "未解锁",
            emptyFilter = "没有符合条件的徽章。",
            maxFiveHint = "主页已展示 5 枚徽章，请先移除一枚。",
            badgeNew = "新", activeInProfile = "展示中", unlockedLabel = "已解锁",
            lockedLabel = "未解锁", inProfileLabel = "展示中", newBadgeUnlocked = "获得新徽章！",
            newBadgeQueueLeft = { n -> "新徽章 · 剩 $n 枚" }, showInProfile = "展示",
            nextBadge = "下一个", awesome = "太棒了！", startingClimb = "开始攀登",
            noBioYet = "暂未填写简介。", highestStreak = "最高连胜",
            totalMomentsLabel = "总瞬间", groupSingular = "群组", groupPlural = "群组",
            recentDueDays = "最近打卡日", sinceDate = { d -> "始于 $d" },
            badgesGlobalNote = "积分与徽章在所有群组间累计。",
            youSuffix = "(我)", sharedMomentDesc = "已分享", missedDayDesc = "已错过",
            badgeInfoHint = "点击成员查看简介与徽章。",
            rarityLabels = mapOf(BadgeRarity.COMMON to "普通", BadgeRarity.RARE to "稀有", BadgeRarity.EPIC to "史诗", BadgeRarity.LEGENDARY to "传说"),
            categoryLabels = mapOf(BadgeCategory.MOMENTS to "瞬间", BadgeCategory.STREAKS to "巅峰", BadgeCategory.TRAVEL to "世界", BadgeCategory.TIME to "时间", BadgeCategory.COMMUNITY to "群组"),
            seriesLabels = mapOf(
                BadgeSeries.MOMENTS_TOTAL to "总瞬间", BadgeSeries.PHOTOS to "照片", BadgeSeries.VIDEOS to "视频",
                BadgeSeries.STREAKS to "连胜", BadgeSeries.MEMORY_POINTS to "Memory Points", BadgeSeries.COUNTRIES to "国家",
                BadgeSeries.PLACES to "地点", BadgeSeries.WORLD_DISTANCE to "大洲", BadgeSeries.LOYALTY to "纪念",
                BadgeSeries.TIME_OF_DAY to "时段", BadgeSeries.SEASONS to "四季", BadgeSeries.GROUPS to "群组",
                BadgeSeries.ALBUMS to "相册", BadgeSeries.SOCIAL to "互动"
            ),
            sortLabels = mapOf(BadgeSortMode.SERIES to "顺序", BadgeSortMode.PROGRESS to "进度", BadgeSortMode.RARITY to "稀有度")
        )
        AppLanguage.SYSTEM -> DeBadgeUi
    }

object BadgeLocalization {

    private val englishById: Map<String, Pair<String, String>> = mapOf(
        // Core 20
        "first_moment" to ("First Summit" to "Share your 1st photo or video"),
        "moments_10" to ("Collector" to "Share 10 moments"),
        "moments_25" to ("Chronicler" to "Share 25 moments"),
        "moments_50" to ("Master Lens" to "Share 50 moments"),
        "moments_100" to ("Century Eye" to "Share 100 moments"),
        "streak_3" to ("Base Camp" to "Best streak: 3 share days"),
        "streak_12" to ("Summit Chaser" to "Best streak: 12 share days"),
        "streak_26" to ("Half-Year Pass" to "Best streak: 26 share days"),
        "streak_52" to ("Annual Peak 52" to "Best streak: 52 share days"),
        "streak_104" to ("Double Peak 104" to "Best streak: 104 share days"),
        "mp_10" to ("10 Memory Points" to "Earn 10 Memory Points"),
        "mp_52" to ("52 Memory Points" to "Earn 52 Memory Points"),
        "mp_104" to ("104 Memory Points" to "Earn 104 Memory Points"),
        "days_30" to ("1 Month In" to "Active for 30 days"),
        "days_365" to ("1 Year Club" to "Member for 365 days"),
        "days_730" to ("2 Year Club" to "Member for 730 days"),
        "groups_2" to ("Group Friend" to "Member of 2 groups"),
        "groups_5" to ("5 Groups" to "Member of 5 groups"),
        "places_5" to ("Explorer" to "Tag 5 places on the map"),
        "places_15" to ("Globetrotter" to "Tag 15 places on the map"),
        // 1. Moments (+6)
        "moments_5" to ("Photo Spark" to "Share 5 moments"),
        "moments_75" to ("Album Master" to "Share 75 moments"),
        "moments_150" to ("Silver Camera" to "Share 150 moments"),
        "moments_250" to ("Golden Lens" to "Share 250 moments"),
        "moments_365" to ("A Year in Photos" to "Share 365 moments"),
        "moments_500" to ("Living Archive" to "Share 500 moments"),
        // 2. Videos (+6)
        "videos_1" to ("First Scene" to "Share your 1st video"),
        "videos_5" to ("Short Film Fan" to "Share 5 videos"),
        "videos_15" to ("Director" to "Share 15 videos"),
        "videos_30" to ("Cinema Eye" to "Share 30 videos"),
        "videos_60" to ("Film Reel" to "Share 60 videos"),
        "videos_100" to ("Oscar Worthy" to "Share 100 videos"),
        // 3. Photos (+4)
        "photos_1" to ("Click!" to "Share your 1st photo"),
        "photos_20" to ("Polaroid Stack" to "Share 20 photos"),
        "photos_100" to ("Darkroom" to "Share 100 photos"),
        "photos_250" to ("Analog Legend" to "Share 250 photos"),
        // 4. Streaks (+6)
        "streak_2" to ("Second Step" to "Best streak: 2 share days"),
        "streak_6" to ("Forest Trail" to "Best streak: 6 share days"),
        "streak_8" to ("Mountain Ridge" to "Best streak: 8 share days"),
        "streak_18" to ("Alpine Pass" to "Best streak: 18 share days"),
        "streak_36" to ("Sea of Clouds" to "Best streak: 36 share days"),
        "streak_78" to ("Glacier King" to "Best streak: 78 share days"),
        // 5. Memory Points (+6)
        "mp_1" to ("First Point" to "Earn 1 Memory Point"),
        "mp_5" to ("Low Ridge" to "Earn 5 Memory Points"),
        "mp_25" to ("Viewpoint" to "Earn 25 Memory Points"),
        "mp_75" to ("Mountain Guard" to "Earn 75 Memory Points"),
        "mp_150" to ("Matterhorn Spirit" to "Earn 150 Memory Points"),
        "mp_250" to ("Everest Legend" to "Earn 250 Memory Points"),
        // 6. Countries (+7)
        "countries_1" to ("Home Stamp" to "Moments from 1 country"),
        "countries_2" to ("Border Hopper" to "Moments from 2 countries"),
        "countries_3" to ("Tri-Point" to "Moments from 3 countries"),
        "countries_5" to ("5 Countries" to "Moments from 5 different countries"),
        "countries_10" to ("Passport Full" to "Moments from 10 countries"),
        "countries_15" to ("World Citizen" to "Moments from 15 countries"),
        "countries_25" to ("Globe Master" to "Moments from 25 countries"),
        // 7. Places (+6)
        "places_1" to ("First Pin" to "Tag 1 place on the map"),
        "places_3" to ("City Map" to "Tag 3 places on the map"),
        "places_10" to ("Pathfinder" to "Tag 10 places on the map"),
        "places_25" to ("Cartographer" to "Tag 25 places on the map"),
        "places_50" to ("Atlas Keeper" to "Tag 50 places on the map"),
        "places_100" to ("Compass Legend" to "Tag 100 places on the map"),
        // 8. Continents (+4)
        "continents_2" to ("Wanderlust" to "Moments on 2 continents"),
        "continents_3" to ("Three Continents" to "Moments on 3 continents"),
        "continents_4" to ("Ocean Crosser" to "Moments on 4 continents"),
        "continents_5" to ("World Circler" to "Moments on 5 continents"),
        // 9. Distance (+4)
        "hemispheres_2" to ("Equator Jump" to "Shared on North & South hemispheres"),
        "far_meridian" to ("Meridian Trip" to "Shared beyond 100° East or West"),
        "distance_1000km" to ("1,000 km Journey" to "1,000 km between two places"),
        "distance_5000km" to ("Long Haul" to "5,000 km between two places"),
        // 10. Loyalty (+6)
        "days_1" to ("Day One" to "1 day on OnceAWeek"),
        "days_7" to ("First Week" to "Member for 7 days"),
        "days_90" to ("One Quarter" to "Member for 90 days"),
        "days_180" to ("Half a Year" to "Member for 180 days"),
        "days_500" to ("500 Days" to "Member for 500 days"),
        "days_1095" to ("3 Year Club" to "Member for 3 years"),
        // 11. Groups (+4)
        "groups_1" to ("Settled In" to "Active in your 1st group"),
        "groups_3" to ("Small Group" to "Member of 3 groups"),
        "groups_8" to ("Connector" to "Member of 8 groups"),
        "groups_10" to ("Group Founder" to "Member of 10 groups"),
        // 12. Time of day (+6)
        "early_bird_1" to ("Early Bird" to "Moment between 5 and 8 AM"),
        "golden_hour_5" to ("Golden Hour" to "5 moments between 5 and 8 PM"),
        "night_owl_1" to ("Night Owl" to "Moment between 10 PM and 5 AM"),
        "night_owl_10" to ("Starry Sky" to "10 moments at night"),
        "weekend_5" to ("Weekend Hero" to "5 moments on weekends"),
        "sunday_10" to ("Sunday Child" to "10 moments on Sundays"),
        // 13. Seasons (+5)
        "season_spring" to ("Spring Greeting" to "Moment shared in spring"),
        "season_summer" to ("Summer Dream" to "Moment shared in summer"),
        "season_autumn" to ("Golden Autumn" to "Moment shared in autumn"),
        "season_winter" to ("Winter Magic" to "Moment shared in winter"),
        "all_seasons" to ("Four Seasons" to "Shared in spring, summer, autumn & winter"),
        // 14. Albums & Stories (+5)
        "caption_1" to ("First Words" to "1 moment with a caption"),
        "caption_15" to ("Storyteller" to "15 moments with captions"),
        "albums_1" to ("First Album" to "Create 1 album"),
        "albums_5" to ("Bookbinder" to "Create 5 albums"),
        "albums_10" to ("Librarian" to "Create 10 albums"),
        // 15. Social (+5)
        "comments_1" to ("First Comment" to "Write 1 comment"),
        "comments_15" to ("Chatty" to "Write 15 comments"),
        "comments_50" to ("Group Voice" to "Write 50 comments"),
        "reactions_5" to ("Heart Giver" to "Give 5 reactions"),
        "reactions_30" to ("Applause Master" to "Give 30 reactions")
    )

    fun title(def: MemoryBadgeDefinition, language: AppLanguage): String =
        when (resolveEffectiveLanguage(language)) {
            AppLanguage.DE -> def.title
            else -> englishById[def.id]?.first ?: def.title
        }

    fun condition(def: MemoryBadgeDefinition, language: AppLanguage): String =
        when (resolveEffectiveLanguage(language)) {
            AppLanguage.DE -> def.conditionText
            else -> englishById[def.id]?.second ?: def.conditionText
        }

    fun rarityLabel(rarity: BadgeRarity, language: AppLanguage): String =
        badgeUiStringsFor(language).rarityLabels[rarity] ?: rarity.label

    fun categoryLabel(category: BadgeCategory, language: AppLanguage): String =
        badgeUiStringsFor(language).categoryLabels[category] ?: category.label

    fun seriesLabel(series: BadgeSeries, language: AppLanguage): String =
        badgeUiStringsFor(language).seriesLabels[series] ?: series.title

    fun sortLabel(mode: BadgeSortMode, language: AppLanguage): String =
        badgeUiStringsFor(language).sortLabels[mode] ?: mode.label

    fun matchesSearch(def: MemoryBadgeDefinition, query: String, language: AppLanguage): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return title(def, language).lowercase().contains(q) ||
            condition(def, language).lowercase().contains(q) ||
            seriesLabel(def.series, language).lowercase().contains(q) ||
            def.title.lowercase().contains(q)
    }
}
