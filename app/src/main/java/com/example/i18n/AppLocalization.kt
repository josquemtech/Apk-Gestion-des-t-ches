package com.example.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.RecurrenceRule
import com.example.data.TaskPriority
import com.example.data.TaskStatus

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val subtitle: String,
    val badge: String
) {
    FRENCH("fr", "Français", "Interface complète en français", "FR"),
    ENGLISH("en", "English", "Full English interface", "EN"),
    EWE("ee", "Eʋegbe (Ewe)", "Eʋegbe me gɔmeɖeɖe blibo", "EE"),
    SPANISH("es", "Español", "Interfaz completa en español", "ES"),
    GERMAN("de", "Deutsch", "Vollständige deutsche Oberfläche", "DE"),
    PORTUGUESE("pt", "Português", "Interface completa em português", "PT");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: FRENCH
    }
}

data class AppStrings(
    val appTitle: String,
    val chooseLanguageTitle: String,
    val chooseLanguageSubtitle: String,
    val continueAction: String,
    val changeLanguage: String,
    val welcomeTitle: String,
    val welcomeSubtitle: String,
    val createAccount: String,
    val continueGuest: String,
    val verifyingAccount: String,
    val creatingAccount: String,
    val workspaceName: String,
    val viewList: String,
    val viewBoard: String,
    val viewCalendar: String,
    val viewAnalytics: String,
    val newTask: String,
    val editTask: String,
    val quickAddPlaceholder: String,
    val searchPlaceholder: String,
    val titleLabel: String,
    val simpleTitleExample: String,
    val descriptionLabel: String,
    val simpleDescriptionExample: String,
    val saveTask: String,
    val updateTask: String,
    val useTemplate: String,
    val saveAsTemplate: String,
    val templatesLabel: String,
    val exportPdf: String,
    val exportPdfSuccess: String,
    val exportPdfEmpty: String,
    val newDatabasePage: String,
    val allTasks: String,
    val generalProject: String,
    val notificationsAlarm: String,
    val focusPomodoro: String,
    val toolsAndSettings: String,
    val themeLabel: String,
    val languageLabel: String,
    val guestMode: String,
    val offlineLabel: String,
    val onlineLabel: String,
    val syncingLabel: String,
    val createCustomTemplate: String,
    val templateNameHint: String,
    val emptyWorkspaceTitle: String,
    val emptyWorkspaceSubtitle: String,
    val emptySearchTitle: String,
    val emptySearchSubtitle: String,
    val resetFilters: String,
    val createTaskButton: String
) {
    fun statusLabel(status: TaskStatus, lang: AppLanguage): String = when (lang) {
        AppLanguage.FRENCH -> status.labelFr
        AppLanguage.ENGLISH -> when (status) {
            TaskStatus.TODO -> "To do"
            TaskStatus.IN_PROGRESS -> "In progress"
            TaskStatus.ON_HOLD -> "On hold"
            TaskStatus.DONE -> "Done"
            TaskStatus.CANCELLED -> "Cancelled"
        }
        AppLanguage.EWE -> when (status) {
            TaskStatus.TODO -> "Wɔwɔ ge"
            TaskStatus.IN_PROGRESS -> "Le wɔwɔ dzi"
            TaskStatus.ON_HOLD -> "Llala me"
            TaskStatus.DONE -> "Wu enu"
            TaskStatus.CANCELLED -> "Tutu ɖa"
        }
        AppLanguage.SPANISH -> when (status) {
            TaskStatus.TODO -> "Por hacer"
            TaskStatus.IN_PROGRESS -> "En curso"
            TaskStatus.ON_HOLD -> "En espera"
            TaskStatus.DONE -> "Completado"
            TaskStatus.CANCELLED -> "Cancelado"
        }
        AppLanguage.GERMAN -> when (status) {
            TaskStatus.TODO -> "Offen"
            TaskStatus.IN_PROGRESS -> "In Arbeit"
            TaskStatus.ON_HOLD -> "Pausiert"
            TaskStatus.DONE -> "Erledigt"
            TaskStatus.CANCELLED -> "Abgebrochen"
        }
        AppLanguage.PORTUGUESE -> when (status) {
            TaskStatus.TODO -> "A fazer"
            TaskStatus.IN_PROGRESS -> "Em curso"
            TaskStatus.ON_HOLD -> "Em espera"
            TaskStatus.DONE -> "Concluído"
            TaskStatus.CANCELLED -> "Cancelado"
        }
    }

    fun priorityLabel(priority: TaskPriority, lang: AppLanguage): String = when (lang) {
        AppLanguage.FRENCH -> priority.labelFr
        AppLanguage.ENGLISH -> when (priority) {
            TaskPriority.HIGH -> "High"
            TaskPriority.MEDIUM -> "Medium"
            TaskPriority.LOW -> "Low"
        }
        AppLanguage.EWE -> when (priority) {
            TaskPriority.HIGH -> "Veviã"
            TaskPriority.MEDIUM -> "Titina"
            TaskPriority.LOW -> "Bɔbɔe"
        }
        AppLanguage.SPANISH -> when (priority) {
            TaskPriority.HIGH -> "Alta"
            TaskPriority.MEDIUM -> "Media"
            TaskPriority.LOW -> "Baja"
        }
        AppLanguage.GERMAN -> when (priority) {
            TaskPriority.HIGH -> "Hoch"
            TaskPriority.MEDIUM -> "Mittel"
            TaskPriority.LOW -> "Niedrig"
        }
        AppLanguage.PORTUGUESE -> when (priority) {
            TaskPriority.HIGH -> "Alta"
            TaskPriority.MEDIUM -> "Média"
            TaskPriority.LOW -> "Baixa"
        }
    }

    fun recurrenceLabel(rule: RecurrenceRule, lang: AppLanguage): String = when (lang) {
        AppLanguage.FRENCH -> rule.labelFr
        AppLanguage.ENGLISH -> when (rule) {
            RecurrenceRule.NONE -> "None"
            RecurrenceRule.DAILY -> "Daily"
            RecurrenceRule.WEEKLY -> "Weekly"
            RecurrenceRule.MONTHLY -> "Monthly"
        }
        AppLanguage.EWE -> when (rule) {
            RecurrenceRule.NONE -> "Ɖeke o"
            RecurrenceRule.DAILY -> "Gbe sia gbe"
            RecurrenceRule.WEEKLY -> "Kwasiɖa sia kwasiɖa"
            RecurrenceRule.MONTHLY -> "Ɣleti sia ɣleti"
        }
        AppLanguage.SPANISH -> when (rule) {
            RecurrenceRule.NONE -> "Ninguna"
            RecurrenceRule.DAILY -> "Diaria"
            RecurrenceRule.WEEKLY -> "Semanal"
            RecurrenceRule.MONTHLY -> "Mensual"
        }
        AppLanguage.GERMAN -> when (rule) {
            RecurrenceRule.NONE -> "Keine"
            RecurrenceRule.DAILY -> "Täglich"
            RecurrenceRule.WEEKLY -> "Wöchentlich"
            RecurrenceRule.MONTHLY -> "Monatlich"
        }
        AppLanguage.PORTUGUESE -> when (rule) {
            RecurrenceRule.NONE -> "Nenhuma"
            RecurrenceRule.DAILY -> "Diária"
            RecurrenceRule.WEEKLY -> "Semanal"
            RecurrenceRule.MONTHLY -> "Mensal"
        }
    }
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.FRENCH -> AppStrings(
        appTitle = "Gestionnaire de Tâches",
        chooseLanguageTitle = "Choisissez votre langue",
        chooseLanguageSubtitle = "Sélectionnez la langue de votre espace de travail. Vous pourrez la modifier à tout moment.",
        continueAction = "Continuer",
        changeLanguage = "Langue",
        welcomeTitle = "Bienvenue.",
        welcomeSubtitle = "Organisez vos priorités, collaborez en temps réel et gardez le contrôle.",
        createAccount = "Créer un compte",
        continueGuest = "Continuer sans compte",
        verifyingAccount = "Vérification…",
        creatingAccount = "Création du compte…",
        workspaceName = "Espace de travail",
        viewList = "Liste",
        viewBoard = "Tableau",
        viewCalendar = "Calendrier",
        viewAnalytics = "Analytique",
        newTask = "Nouvelle tâche",
        editTask = "Modifier la tâche",
        quickAddPlaceholder = "Ex. : Appeler Paul demain matin…",
        searchPlaceholder = "Rechercher une tâche…",
        titleLabel = "Titre *",
        simpleTitleExample = "Ex. : Préparer la réunion de lundi",
        descriptionLabel = "Description",
        simpleDescriptionExample = "Ex. : Noter les 3 points importants et partager le résumé.",
        saveTask = "Créer la tâche",
        updateTask = "Mettre à jour",
        useTemplate = "Utiliser un modèle",
        saveAsTemplate = "Sauver comme modèle",
        templatesLabel = "Modèles de tâches",
        exportPdf = "Exporter en PDF",
        exportPdfSuccess = "Liste exportée en PDF avec succès",
        exportPdfEmpty = "Aucune tâche à exporter en PDF",
        newDatabasePage = "Nouvelle tâche",
        allTasks = "Toutes les tâches",
        generalProject = "Général",
        notificationsAlarm = "Notifications & Alarme",
        focusPomodoro = "Focus Pomodoro",
        toolsAndSettings = "Modèles, Export & Outils",
        themeLabel = "Thème",
        languageLabel = "Langue",
        guestMode = "Mode invité",
        offlineLabel = "Hors-ligne",
        onlineLabel = "Synchronisé",
        syncingLabel = "Synchro…",
        createCustomTemplate = "Créer un modèle personnalisé",
        templateNameHint = "Ex. : Liste de courses, Bilan semaine",
        emptyWorkspaceTitle = "Espace de travail dégagé",
        emptyWorkspaceSubtitle = "Ajoutez une tâche simple ou partez d'un modèle adapté à vos besoins.",
        emptySearchTitle = "Aucune tâche trouvée",
        emptySearchSubtitle = "Ajustez votre recherche, vos étiquettes ou votre filtre projet.",
        resetFilters = "Réinitialiser les filtres",
        createTaskButton = "Créer une tâche"
    )

    AppLanguage.ENGLISH -> AppStrings(
        appTitle = "Task Manager",
        chooseLanguageTitle = "Choose your language",
        chooseLanguageSubtitle = "Select your workspace language. You can switch it anytime in settings.",
        continueAction = "Continue",
        changeLanguage = "Language",
        welcomeTitle = "Welcome.",
        welcomeSubtitle = "Organize your priorities, collaborate in real time, and stay in control.",
        createAccount = "Create account",
        continueGuest = "Continue without account",
        verifyingAccount = "Checking…",
        creatingAccount = "Creating account…",
        workspaceName = "Workspace",
        viewList = "List",
        viewBoard = "Board",
        viewCalendar = "Calendar",
        viewAnalytics = "Analytics",
        newTask = "New task",
        editTask = "Edit task",
        quickAddPlaceholder = "e.g. Call Alex tomorrow morning…",
        searchPlaceholder = "Search tasks…",
        titleLabel = "Title *",
        simpleTitleExample = "e.g. Prepare Monday's meeting",
        descriptionLabel = "Description",
        simpleDescriptionExample = "e.g. List the 3 main points and share the notes afterward.",
        saveTask = "Create task",
        updateTask = "Update task",
        useTemplate = "Use a template",
        saveAsTemplate = "Save as template",
        templatesLabel = "Task templates",
        exportPdf = "Export to PDF",
        exportPdfSuccess = "Task list exported to PDF",
        exportPdfEmpty = "No tasks to export to PDF",
        newDatabasePage = "New task row",
        allTasks = "All tasks",
        generalProject = "General",
        notificationsAlarm = "Notifications & Alarm",
        focusPomodoro = "Pomodoro Focus",
        toolsAndSettings = "Templates, Export & Tools",
        themeLabel = "Theme",
        languageLabel = "Language",
        guestMode = "Guest mode",
        offlineLabel = "Offline",
        onlineLabel = "Synced",
        syncingLabel = "Syncing…",
        createCustomTemplate = "Create custom template",
        templateNameHint = "e.g. Weekly groceries, Client follow-up",
        emptyWorkspaceTitle = "Clean workspace",
        emptyWorkspaceSubtitle = "Add a simple task or start from a template tailored to your workflow.",
        emptySearchTitle = "No matching tasks",
        emptySearchSubtitle = "Adjust your search query, tags, or project filter.",
        resetFilters = "Reset filters",
        createTaskButton = "Create a task"
    )

    AppLanguage.EWE -> AppStrings(
        appTitle = "Dɔwɔwɔwo Dzikpɔla",
        chooseLanguageTitle = "Tia wò gbe",
        chooseLanguageSubtitle = "Tia gbe si nàzã le wò dɔwɔƒe la. Àte ŋu atrɔe ɣesiaɣi le ɖoɖowo me.",
        continueAction = "Yi edzi",
        changeLanguage = "Gbe",
        welcomeTitle = "Wòezɔ.",
        welcomeSubtitle = "Ðo wò dɔ veviwo ɖe ɖoɖo nu, wɔ dɔ kple amewo, eye nàlé ŋku ɖe nusianu ŋu.",
        createAccount = "Wɔ akɔnta",
        continueGuest = "Yi edzi akɔnta manɔmee",
        verifyingAccount = "Kpɔkpɔm…",
        creatingAccount = "Akɔnta wɔwɔm…",
        workspaceName = "Dɔwɔƒe",
        viewList = "Ɖoɖo",
        viewBoard = "Kplɔ̃",
        viewCalendar = "Ŋkekewo",
        viewAnalytics = "Nɔnɔmewo",
        newTask = "Dɔ yeye",
        editTask = "Trɔ asi le dɔa ŋu",
        quickAddPlaceholder = "Kpɔɖeŋu: Yɔ Kofi etsɔ ŋdi…",
        searchPlaceholder = "Di dɔ aɖe…",
        titleLabel = "Tanya *",
        simpleTitleExample = "Kpɔɖeŋu: Dzra Dzoɖagbe kpekpe ɖo",
        descriptionLabel = "Nuŋlɔɖi",
        simpleDescriptionExample = "Kpɔɖeŋu: Ŋlɔ nya vevi etɔ̃ siwo nàwɔ eye nàɖoe ɖa.",
        saveTask = "Dzra dɔa ɖo",
        updateTask = "Trɔ dɔa ɖo",
        useTemplate = "Zã kpɔɖeŋu",
        saveAsTemplate = "Dzra abe kpɔɖeŋu ene",
        templatesLabel = "Dɔ ƒe kpɔɖeŋuwo",
        exportPdf = "Ɖe PDF me",
        exportPdfSuccess = "Woɖe dɔwo ƒe xexlẽme ɖe PDF me nyuie",
        exportPdfEmpty = "Dɔ aɖeke meli woaɖe ɖe PDF me o",
        newDatabasePage = "Dɔ yeye kpekpe",
        allTasks = "Dɔwo katã",
        generalProject = "Gɔmedzedze",
        notificationsAlarm = "Nyadzɔdzɔ & Gaƒoɖokui",
        focusPomodoro = "Susuɖoɖo Ɣeyiɣi",
        toolsAndSettings = "Kpɔɖeŋuwo, PDF & Dɔwɔnuwo",
        themeLabel = "Amadede",
        languageLabel = "Gbe",
        guestMode = "Amedzro",
        offlineLabel = "Mɔ dzi mele o",
        onlineLabel = "Woɖoe ɖo",
        syncingLabel = "Ðoɖom…",
        createCustomTemplate = "Wɔ wò ŋutɔ wò kpɔɖeŋu",
        templateNameHint = "Kpɔɖeŋu: Asiƒeɖoɖo, Kwasiɖa me dɔ",
        emptyWorkspaceTitle = "Wò dɔwɔƒe le kɔkɔe",
        emptyWorkspaceSubtitle = "Kpe dɔ bɔbɔe aɖe ɖe eme alo zã kpɔɖeŋu si sɔ na wò.",
        emptySearchTitle = "Womekpɔ dɔ aɖeke o",
        emptySearchSubtitle = "Trɔ wò didi alo dzesiwo kpɔ.",
        resetFilters = "Trɔ tiawɔwɔwo",
        createTaskButton = "Wɔ dɔ yeye"
    )

    AppLanguage.SPANISH -> AppStrings(
        appTitle = "Gestor de Tareas",
        chooseLanguageTitle = "Elige tu idioma",
        chooseLanguageSubtitle = "Selecciona el idioma de tu espacio de trabajo. Podrás cambiarlo en cualquier momento.",
        continueAction = "Continuar",
        changeLanguage = "Idioma",
        welcomeTitle = "Bienvenido.",
        welcomeSubtitle = "Organiza tus prioridades, colabora en tiempo real y mantén el control.",
        createAccount = "Crear una cuenta",
        continueGuest = "Continuar sin cuenta",
        verifyingAccount = "Verificando…",
        creatingAccount = "Creando cuenta…",
        workspaceName = "Espacio de trabajo",
        viewList = "Lista",
        viewBoard = "Tablero",
        viewCalendar = "Calendario",
        viewAnalytics = "Analítica",
        newTask = "Nueva tarea",
        editTask = "Editar tarea",
        quickAddPlaceholder = "Ej.: Llamar a Carlos mañana…",
        searchPlaceholder = "Buscar una tarea…",
        titleLabel = "Título *",
        simpleTitleExample = "Ej.: Preparar la reunión del lunes",
        descriptionLabel = "Descripción",
        simpleDescriptionExample = "Ej.: Anotar 3 puntos clave y compartir el resumen.",
        saveTask = "Crear tarea",
        updateTask = "Actualizar",
        useTemplate = "Usar plantilla",
        saveAsTemplate = "Guardar como plantilla",
        templatesLabel = "Plantillas de tareas",
        exportPdf = "Exportar a PDF",
        exportPdfSuccess = "Lista exportada a PDF correctamente",
        exportPdfEmpty = "No hay tareas para exportar a PDF",
        newDatabasePage = "Nueva tarea",
        allTasks = "Todas las tareas",
        generalProject = "General",
        notificationsAlarm = "Notificaciones y Alarma",
        focusPomodoro = "Modo Focus Pomodoro",
        toolsAndSettings = "Plantillas, Exportar y Ajustes",
        themeLabel = "Tema",
        languageLabel = "Idioma",
        guestMode = "Modo invitado",
        offlineLabel = "Sin conexión",
        onlineLabel = "Sincronizado",
        syncingLabel = "Sincronizando…",
        createCustomTemplate = "Crear plantilla personalizada",
        templateNameHint = "Ej.: Lista de compras, Revisión semanal",
        emptyWorkspaceTitle = "Espacio despejado",
        emptyWorkspaceSubtitle = "Añade una tarea simple o usa una plantilla adaptada a tus necesidades.",
        emptySearchTitle = "No se encontraron tareas",
        emptySearchSubtitle = "Ajusta tu búsqueda, etiquetas o filtro de proyecto.",
        resetFilters = "Restablecer filtros",
        createTaskButton = "Crear una tarea"
    )

    AppLanguage.GERMAN -> AppStrings(
        appTitle = "Aufgabenmanager",
        chooseLanguageTitle = "Sprache wählen",
        chooseLanguageSubtitle = "Wähle die Sprache für deinen Arbeitsbereich. Du kannst sie jederzeit ändern.",
        continueAction = "Weiter",
        changeLanguage = "Sprache",
        welcomeTitle = "Willkommen.",
        welcomeSubtitle = "Organisiere deine Prioritäten, arbeite im Team und behalte den Überblick.",
        createAccount = "Konto erstellen",
        continueGuest = "Ohne Konto fortfahren",
        verifyingAccount = "Wird geprüft…",
        creatingAccount = "Konto wird erstellt…",
        workspaceName = "Arbeitsbereich",
        viewList = "Liste",
        viewBoard = "Tafel",
        viewCalendar = "Kalender",
        viewAnalytics = "Analyse",
        newTask = "Neue Aufgabe",
        editTask = "Aufgabe bearbeiten",
        quickAddPlaceholder = "z. B. Morgen früh Paul anrufen…",
        searchPlaceholder = "Aufgaben suchen…",
        titleLabel = "Titel *",
        simpleTitleExample = "z. B. Montagsmeeting vorbereiten",
        descriptionLabel = "Beschreibung",
        simpleDescriptionExample = "z. B. 3 wichtige Punkte notieren und teilen.",
        saveTask = "Aufgabe erstellen",
        updateTask = "Aktualisieren",
        useTemplate = "Vorlage verwenden",
        saveAsTemplate = "Als Vorlage speichern",
        templatesLabel = "Aufgabenvorlagen",
        exportPdf = "Als PDF exportieren",
        exportPdfSuccess = "Aufgabenliste als PDF exportiert",
        exportPdfEmpty = "Keine Aufgaben zum Exportieren",
        newDatabasePage = "Neue Aufgabe",
        allTasks = "Alle Aufgaben",
        generalProject = "Allgemein",
        notificationsAlarm = "Mitteilungen & Alarm",
        focusPomodoro = "Pomodoro-Fokus",
        toolsAndSettings = "Vorlagen, Export & Tools",
        themeLabel = "Design",
        languageLabel = "Sprache",
        guestMode = "Gastmodus",
        offlineLabel = "Offline",
        onlineLabel = "Synchronisiert",
        syncingLabel = "Synchronisiere…",
        createCustomTemplate = "Eigene Vorlage erstellen",
        templateNameHint = "z. B. Einkaufsliste, Wochenrückblick",
        emptyWorkspaceTitle = "Alles erledigt",
        emptyWorkspaceSubtitle = "Erstelle eine einfache Aufgabe oder nutze eine passende Vorlage.",
        emptySearchTitle = "Keine Aufgaben gefunden",
        emptySearchSubtitle = "Passe Suche, Tags oder Projektfilter an.",
        resetFilters = "Filter zurücksetzen",
        createTaskButton = "Aufgabe erstellen"
    )

    AppLanguage.PORTUGUESE -> AppStrings(
        appTitle = "Gestor de Tarefas",
        chooseLanguageTitle = "Escolha seu idioma",
        chooseLanguageSubtitle = "Selecione o idioma do seu espaço de trabalho. Você pode mudar a qualquer momento.",
        continueAction = "Continuar",
        changeLanguage = "Idioma",
        welcomeTitle = "Bem-vindo.",
        welcomeSubtitle = "Organize suas prioridades, colabore em tempo real e mantenha o controle.",
        createAccount = "Criar conta",
        continueGuest = "Continuar sem conta",
        verifyingAccount = "Verificando…",
        creatingAccount = "Criando conta…",
        workspaceName = "Espaço de trabalho",
        viewList = "Lista",
        viewBoard = "Quadro",
        viewCalendar = "Calendário",
        viewAnalytics = "Análise",
        newTask = "Nova tarefa",
        editTask = "Editar tarefa",
        quickAddPlaceholder = "Ex.: Ligar para Pedro amanhã…",
        searchPlaceholder = "Pesquisar tarefas…",
        titleLabel = "Título *",
        simpleTitleExample = "Ex.: Preparar reunião de segunda",
        descriptionLabel = "Descrição",
        simpleDescriptionExample = "Ex.: Anotar 3 pontos importantes e enviar o resumo.",
        saveTask = "Criar tarefa",
        updateTask = "Atualizar",
        useTemplate = "Usar modelo",
        saveAsTemplate = "Salvar como modelo",
        templatesLabel = "Modelos de tarefas",
        exportPdf = "Exportar para PDF",
        exportPdfSuccess = "Lista exportada em PDF com sucesso",
        exportPdfEmpty = "Nenhuma tarefa para exportar",
        newDatabasePage = "Nova tarefa",
        allTasks = "Todas as tarefas",
        generalProject = "Geral",
        notificationsAlarm = "Notificações e Alarme",
        focusPomodoro = "Foco Pomodoro",
        toolsAndSettings = "Modelos, Exportar e Ferramentas",
        themeLabel = "Tema",
        languageLabel = "Idioma",
        guestMode = "Modo visitante",
        offlineLabel = "Offline",
        onlineLabel = "Sincronizado",
        syncingLabel = "Sincronizando…",
        createCustomTemplate = "Criar modelo personalizado",
        templateNameHint = "Ex.: Lista de compras, Revisão semanal",
        emptyWorkspaceTitle = "Espaço livre",
        emptyWorkspaceSubtitle = "Adicione uma tarefa simples ou comece com um modelo do seu jeito.",
        emptySearchTitle = "Nenhuma tarefa encontrada",
        emptySearchSubtitle = "Ajuste a busca, as etiquetas ou o filtro do projeto.",
        resetFilters = "Limpar filtros",
        createTaskButton = "Criar tarefa"
    )
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.FRENCH }
val LocalAppStrings = staticCompositionLocalOf { stringsFor(AppLanguage.FRENCH) }
