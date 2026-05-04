import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import java.io.File
import java.io.FileWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.swing.*
import javax.swing.border.EmptyBorder
import javax.swing.border.TitledBorder
import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent

// ========== МОДЕЛЬ ДАННЫХ ==========
@Serializable
data class Note(
    val id: Int,
    var title: String,
    var content: String,
    var category: String,
    var createdAt: String,
    var modifiedAt: String,
    var history: MutableList<String> = mutableListOf()
)

@Serializable
data class Category(
    val name: String,
    val color: String
)

// ========== ХРАНИЛИЩЕ ==========
object NoteStorage {
    private val notesFile = File("notes.json")
    private val categoriesFile = File("categories.json")

    fun loadNotes(): MutableList<Note> {
        return if (notesFile.exists()) {
            try {
                val jsonString = notesFile.readText()
                Json.decodeFromString<List<Note>>(jsonString).toMutableList()
            } catch (_: Exception) {
                getExampleNotes()
            }
        } else {
            getExampleNotes()
        }
    }

    private fun getExampleNotes(): MutableList<Note> {
        val now = LocalDateTime.now().toString()
        return mutableListOf(
            Note(1, "📝 Добро пожаловать!",
                "Это ваша первая заметка!\n\nВы можете:\n• Создавать новые заметки\n• Редактировать их\n• Удалять ненужные\n• Группировать по категориям\n• Искать по тексту",
                "Личное", now, now)
        )
    }

    fun saveNotes(notes: List<Note>) {
        val jsonString = Json.encodeToString(notes)
        notesFile.writeText(jsonString)
    }

    fun loadCategories(): MutableList<Category> {
        return if (categoriesFile.exists()) {
            try {
                val jsonString = categoriesFile.readText()
                Json.decodeFromString<List<Category>>(jsonString).toMutableList()
            } catch (_: Exception) {
                defaultCategories()
            }
        } else {
            defaultCategories()
        }
    }

    private fun defaultCategories(): MutableList<Category> {
        return mutableListOf(
            Category("📚 Личное", "#E8F5E9"),
            Category("💼 Работа", "#E3F2FD"),
            Category("💡 Идеи", "#FFF3E0"),
            Category("⭐ Важное", "#FFEBEE"),
            Category("🎮 Развлечения", "#F3E5F5")
        )
    }

    fun saveCategories(categories: List<Category>) {
        val jsonString = Json.encodeToString(categories)
        categoriesFile.writeText(jsonString)
    }
}

// ========== ГЛАВНОЕ ОКНО ==========
class NotesEditor : JFrame("Мои Заметки Pro") {
    private var notes = NoteStorage.loadNotes()
    private var categories = NoteStorage.loadCategories()
    private var currentCategory = "Все"
    private var searchQuery = ""

    private val notesListModel = DefaultListModel<Note>()
    private val notesList = JList(notesListModel)
    private val searchField = JTextField(25)
    private val categoryCombo = JComboBox<String>()
    private val statusLabel = JLabel("✨ Готов к работе")

    private var currentNote: Note? = null
    private var nextId = (notes.maxOfOrNull { it.id } ?: 0) + 1

    private lateinit var titleField: JTextField
    private lateinit var contentArea: JTextArea
    private lateinit var categoryField: JComboBox<String>

    // Цветовая схема (светлая и приятная)
    private val bgColor = Color(248, 249, 250)
    private val panelColor = Color(255, 255, 255)
    private val accentColor = Color(88, 86, 214)
    private val borderColor = Color(224, 224, 224)
    private val textColor = Color(33, 33, 33)
    private val secondaryTextColor = Color(117, 117, 117)

    init {
        setupUI()
        refreshNotesList()
    }

    private fun setupUI() {
        defaultCloseOperation = EXIT_ON_CLOSE
        setSize(1200, 800)
        setLocationRelativeTo(null)

        val mainPanel = JPanel(BorderLayout())
        mainPanel.background = bgColor

        // Верхняя панель
        val topPanel = createTopPanel()
        mainPanel.add(topPanel, BorderLayout.NORTH)

        // Центральная панель
        val splitPane = createSplitPane()
        mainPanel.add(splitPane, BorderLayout.CENTER)

        // Нижняя панель
        val bottomPanel = createBottomPanel()
        mainPanel.add(bottomPanel, BorderLayout.SOUTH)

        add(mainPanel)
    }

    private fun createTopPanel(): JPanel {
        val panel = JPanel(BorderLayout())
        panel.background = panelColor
        panel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, borderColor),
            EmptyBorder(15, 20, 15, 20)
        )

        // Левая часть - логотип
        val leftPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        leftPanel.background = panelColor

        val titleLabel = JLabel("📝 MyNotes Pro")
        titleLabel.font = Font("Segoe UI", Font.BOLD, 24)
        titleLabel.foreground = accentColor
        leftPanel.add(titleLabel)

        panel.add(leftPanel, BorderLayout.WEST)

        // Правая часть - поиск и фильтр
        val rightPanel = JPanel(FlowLayout(FlowLayout.RIGHT))
        rightPanel.background = panelColor

        // Поиск с иконкой
        val searchPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        searchPanel.background = Color(245, 245, 245)
        searchPanel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderColor),
            EmptyBorder(3, 10, 3, 10)
        )

        val searchIcon = JLabel("🔍")
        searchIcon.font = Font("Segoe UI", Font.PLAIN, 14)
        searchPanel.add(searchIcon)

        searchField.font = Font("Segoe UI", Font.PLAIN, 14)
        searchField.background = Color(245, 245, 245)
        searchField.foreground = textColor
        searchField.border = null
        searchField.caretColor = accentColor

        // Исправленная обработка поиска (без проблемы с вводом)
        searchField.addKeyListener(object : java.awt.event.KeyAdapter() {
            override fun keyReleased(e: java.awt.event.KeyEvent) {
                searchQuery = searchField.text
                refreshNotesList()
            }
        })

        searchPanel.add(searchField)
        rightPanel.add(searchPanel)

        rightPanel.add(Box.createHorizontalStrut(15))

        // Фильтр по категориям
        val filterPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        filterPanel.background = panelColor

        val filterLabel = JLabel("📁 Фильтр:")
        filterLabel.font = Font("Segoe UI", Font.PLAIN, 13)
        filterLabel.foreground = secondaryTextColor
        filterPanel.add(filterLabel)

        categoryCombo.font = Font("Segoe UI", Font.PLAIN, 13)
        categoryCombo.background = Color.WHITE
        categoryCombo.preferredSize = Dimension(120, 30)
        categoryCombo.addActionListener {
            currentCategory = categoryCombo.selectedItem.toString()
            refreshNotesList()
        }
        filterPanel.add(categoryCombo)

        rightPanel.add(filterPanel)
        panel.add(rightPanel, BorderLayout.EAST)

        return panel
    }

    private fun createSplitPane(): JSplitPane {
        // Левая панель - список заметок
        val leftPanel = JPanel(BorderLayout())
        leftPanel.background = panelColor
        leftPanel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 0, 1, borderColor),
            EmptyBorder(0, 0, 0, 0)
        )

        val listHeader = JPanel(BorderLayout())
        listHeader.background = panelColor
        listHeader.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, borderColor),
            EmptyBorder(10, 15, 10, 15)
        )

        val listTitle = JLabel("📋 Все заметки")
        listTitle.font = Font("Segoe UI", Font.BOLD, 16)
        listTitle.foreground = textColor
        listHeader.add(listTitle, BorderLayout.WEST)

        val countLabel = JLabel("0")
        countLabel.font = Font("Segoe UI", Font.PLAIN, 12)
        countLabel.foreground = secondaryTextColor
        listHeader.add(countLabel, BorderLayout.EAST)

        leftPanel.add(listHeader, BorderLayout.NORTH)

        notesList.background = panelColor
        notesList.foreground = textColor
        notesList.selectionBackground = Color(232, 234, 246)
        notesList.selectionForeground = accentColor
        notesList.fixedCellHeight = 70
        notesList.cellRenderer = NoteCellRenderer()
        notesList.addListSelectionListener {
            if (!notesList.valueIsAdjusting) {
                val selected = notesList.selectedValue
                if (selected != null) {
                    loadNoteToEditor(selected)
                }
            }
        }

        val scrollPane = JScrollPane(notesList)
        scrollPane.background = panelColor
        scrollPane.border = null
        leftPanel.add(scrollPane, BorderLayout.CENTER)

        // Правая панель - редактор
        val rightPanel = createEditorPanel()

        val splitPane = JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel)
        splitPane.dividerLocation = 380
        splitPane.background = bgColor
        splitPane.dividerSize = 1

        return splitPane
    }

    private fun createEditorPanel(): JPanel {
        val panel = JPanel(BorderLayout())
        panel.background = panelColor
        panel.border = EmptyBorder(20, 25, 20, 25)

        // Заголовок
        val titlePanel = JPanel(BorderLayout())
        titlePanel.background = panelColor

        val titleLabel = JLabel("✏️ Редактор заметки")
        titleLabel.font = Font("Segoe UI", Font.BOLD, 18)
        titleLabel.foreground = textColor
        titlePanel.add(titleLabel, BorderLayout.NORTH)

        titlePanel.add(Box.createVerticalStrut(15), BorderLayout.CENTER)

        titleField = JTextField()
        titleField.font = Font("Segoe UI", Font.PLAIN, 16)
        titleField.background = Color(250, 250, 250)
        titleField.foreground = textColor
        titleField.border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderColor),
            EmptyBorder(10, 10, 10, 10)
        )
        titlePanel.add(titleField, BorderLayout.SOUTH)

        panel.add(titlePanel, BorderLayout.NORTH)

        // Содержание
        val contentPanel = JPanel(BorderLayout())
        contentPanel.background = panelColor

        val contentLabel = JLabel("📄 Содержание")
        contentLabel.font = Font("Segoe UI", Font.BOLD, 14)
        contentLabel.foreground = textColor
        contentPanel.add(contentLabel, BorderLayout.NORTH)

        contentPanel.add(Box.createVerticalStrut(10), BorderLayout.CENTER)

        contentArea = JTextArea(15, 40)
        contentArea.font = Font("Segoe UI", Font.PLAIN, 14)
        contentArea.background = Color(250, 250, 250)
        contentArea.foreground = textColor
        contentArea.lineWrap = true
        contentArea.wrapStyleWord = true
        contentArea.border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(borderColor),
            EmptyBorder(10, 10, 10, 10)
        )

        val contentScroll = JScrollPane(contentArea)
        contentScroll.border = null
        contentPanel.add(contentScroll, BorderLayout.SOUTH)

        panel.add(contentPanel, BorderLayout.CENTER)

        // Нижняя панель с кнопками
        val bottomPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        bottomPanel.background = panelColor
        bottomPanel.border = EmptyBorder(15, 0, 0, 0)

        // Категория
        val categoryPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        categoryPanel.background = panelColor

        val categoryIcon = JLabel("🏷️")
        categoryIcon.font = Font("Segoe UI", Font.PLAIN, 14)
        categoryPanel.add(categoryIcon)

        categoryField = JComboBox(categories.map { it.name }.toTypedArray())
        categoryField.font = Font("Segoe UI", Font.PLAIN, 13)
        categoryField.background = Color.WHITE
        categoryField.preferredSize = Dimension(150, 30)
        categoryPanel.add(categoryField)

        bottomPanel.add(categoryPanel)

        bottomPanel.add(Box.createHorizontalStrut(20))

        // Кнопки действий
        val saveBtn = createStyledButton("💾 Сохранить", Color(76, 175, 80), Color(56, 142, 60))
        saveBtn.addActionListener { saveNote() }
        bottomPanel.add(saveBtn)

        val newBtn = createStyledButton("➕ Создать", Color(33, 150, 243), Color(25, 118, 210))
        newBtn.addActionListener { newNote() }
        bottomPanel.add(newBtn)

        val deleteBtn = createStyledButton("🗑️ Удалить", Color(244, 67, 54), Color(211, 47, 47))
        deleteBtn.addActionListener { deleteCurrentNote() }
        bottomPanel.add(deleteBtn)

        panel.add(bottomPanel, BorderLayout.SOUTH)

        return panel
    }

    private fun createBottomPanel(): JPanel {
        val panel = JPanel(BorderLayout())
        panel.background = panelColor
        panel.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, borderColor),
            EmptyBorder(8, 15, 8, 15)
        )

        val leftPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        leftPanel.background = panelColor

        val exportBtn = createStyledButton("📄 Экспорт в TXT", Color(156, 39, 176), Color(123, 31, 162))
        exportBtn.addActionListener { exportToTXT() }
        leftPanel.add(exportBtn)

        val historyBtn = createStyledButton("📜 История версий", Color(255, 152, 0), Color(230, 81, 0))
        historyBtn.addActionListener { showHistory() }
        leftPanel.add(historyBtn)

        val categoriesBtn = createStyledButton("🏷️ Управление категориями", Color(96, 125, 139), Color(69, 90, 100))
        categoriesBtn.addActionListener { manageCategories() }
        leftPanel.add(categoriesBtn)

        panel.add(leftPanel, BorderLayout.WEST)

        statusLabel.font = Font("Segoe UI", Font.PLAIN, 12)
        statusLabel.foreground = secondaryTextColor
        panel.add(statusLabel, BorderLayout.EAST)

        return panel
    }

    private fun createStyledButton(text: String, bgColor: Color, hoverColor: Color): JButton {
        val button = JButton(text)
        button.background = bgColor
        button.foreground = Color.WHITE
        button.font = Font("Segoe UI", Font.BOLD, 12)
        button.border = BorderFactory.createEmptyBorder(8, 16, 8, 16)
        button.cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)


        button.addMouseListener(object : MouseAdapter() {
            override fun mouseEntered(e: MouseEvent) {
                button.background = hoverColor
            }
            override fun mouseExited(e: MouseEvent) {
                button.background = bgColor
            }
        })

        return button
    }

    private fun refreshNotesList() {
        notesListModel.clear()

        val filtered = notes.filter { note ->
            val categoryMatch = currentCategory == "Все" || note.category == currentCategory
            val searchMatch = searchQuery.isEmpty() ||
                    note.title.contains(searchQuery, ignoreCase = true) ||
                    note.content.contains(searchQuery, ignoreCase = true)
            categoryMatch && searchMatch
        }.sortedByDescending { it.modifiedAt }

        filtered.forEach { notesListModel.addElement(it) }
        statusLabel.text = "📊 Всего заметок: ${filtered.size}"

        // Обновляем комбобокс категорий
        categoryCombo.removeAllItems()
        categoryCombo.addItem("Все")
        categories.forEach { categoryCombo.addItem(it.name) }

        // Обновляем категории в редакторе
        if (::categoryField.isInitialized) {
            categoryField.removeAllItems()
            categories.forEach { categoryField.addItem(it.name) }
        }
    }

    private fun loadNoteToEditor(note: Note) {
        currentNote = note
        titleField.text = note.title
        contentArea.text = note.content
        categoryField.selectedItem = note.category
        statusLabel.text = "✏️ Редактируем: ${note.title}"
    }

    private fun saveNote() {
        val title = titleField.text.trim()
        val content = contentArea.text
        val category = categoryField.selectedItem.toString()

        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Пожалуйста, введите заголовок заметки!", "Ошибка", JOptionPane.WARNING_MESSAGE)
            return
        }

        val now = LocalDateTime.now().toString()

        if (currentNote == null) {
            // Новая заметка
            val newNote = Note(
                id = nextId++,
                title = title,
                content = content,
                category = category,
                createdAt = now,
                modifiedAt = now
            )
            notes.add(newNote)
            JOptionPane.showMessageDialog(this, "✅ Заметка создана!", "Успех", JOptionPane.INFORMATION_MESSAGE)
        } else {
            // Обновление существующей
            val index = notes.indexOfFirst { it.id == currentNote!!.id }
            if (index != -1) {
                val historyEntry = "📌 ${formatDate(currentNote!!.modifiedAt)}: ${currentNote!!.content.take(100)}"
                currentNote!!.history.add(0, historyEntry)
                if (currentNote!!.history.size > 10) currentNote!!.history.removeAt(10)

                notes[index] = currentNote!!.copy(
                    title = title,
                    content = content,
                    category = category,
                    modifiedAt = now,
                    history = currentNote!!.history
                )
                JOptionPane.showMessageDialog(this, "✅ Заметка сохранена!", "Успех", JOptionPane.INFORMATION_MESSAGE)
            }
        }

        NoteStorage.saveNotes(notes)
        refreshNotesList()

        val savedNote = notes.find { it.title == title && it.modifiedAt == now }
        if (savedNote != null) loadNoteToEditor(savedNote)
    }

    private fun newNote() {
        currentNote = null
        titleField.text = ""
        contentArea.text = ""
        if (categoryField.itemCount > 0) categoryField.selectedIndex = 0
        statusLabel.text = "✨ Создание новой заметки"
        titleField.requestFocus()
    }

    private fun deleteCurrentNote() {
        val noteToDelete = currentNote
        if (noteToDelete == null) {
            JOptionPane.showMessageDialog(this, "Выберите заметку для удаления", "Внимание", JOptionPane.WARNING_MESSAGE)
            return
        }

        val option = JOptionPane.showConfirmDialog(
            this,
            "⚠️ Вы уверены, что хотите удалить заметку\n'${noteToDelete.title}'?\n\nЭто действие нельзя отменить!",
            "Подтверждение удаления",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        )

        if (option == JOptionPane.YES_OPTION) {
            notes.removeIf { it.id == noteToDelete.id }
            NoteStorage.saveNotes(notes)
            refreshNotesList()
            newNote()
            statusLabel.text = "🗑️ Заметка удалена"
            JOptionPane.showMessageDialog(this, "🗑️ Заметка удалена", "Удаление", JOptionPane.INFORMATION_MESSAGE)
        }
    }

    private fun exportToTXT() {
        val note = currentNote
        if (note == null) {
            JOptionPane.showMessageDialog(this, "Выберите заметку для экспорта", "Внимание", JOptionPane.WARNING_MESSAGE)
            return
        }

        val chooser = JFileChooser()
        chooser.selectedFile = File("${note.title.replace(Regex("[^a-zA-Zа-яА-Я0-9]"), "_")}.txt")
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                FileWriter(chooser.selectedFile).use { writer ->
                    writer.write("╔" + "═".repeat(78) + "╗\n")
                    writer.write("║" + " ".repeat(35) + "ЗАМЕТКА" + " ".repeat(35) + "║\n")
                    writer.write("╚" + "═".repeat(78) + "╝\n\n")
                    writer.write("📌 Заголовок: ${note.title}\n")
                    writer.write("🏷️ Категория: ${note.category}\n")
                    writer.write("📅 Создано: ${formatDate(note.createdAt)}\n")
                    writer.write("🔄 Изменено: ${formatDate(note.modifiedAt)}\n")
                    writer.write("─".repeat(80) + "\n\n")
                    writer.write(note.content)
                    writer.write("\n\n" + "─".repeat(80) + "\n")
                    writer.write("📱 Экспортировано из MyNotes Pro")
                }
                JOptionPane.showMessageDialog(this, "✅ Экспорт завершен!\n📁 ${chooser.selectedFile.name}", "Успех", JOptionPane.INFORMATION_MESSAGE)
            } catch (e: Exception) {
                JOptionPane.showMessageDialog(this, "❌ Ошибка: ${e.message}", "Ошибка", JOptionPane.ERROR_MESSAGE)
            }
        }
    }

    private fun showHistory() {
        val note = currentNote
        if (note == null) {
            JOptionPane.showMessageDialog(this, "Выберите заметку для просмотра истории", "Внимание", JOptionPane.WARNING_MESSAGE)
            return
        }

        if (note.history.isEmpty()) {
            JOptionPane.showMessageDialog(this, "У этой заметки нет истории изменений", "Информация", JOptionPane.INFORMATION_MESSAGE)
            return
        }

        val dialog = JDialog(this, "📜 История версий: ${note.title}", true)
        dialog.setSize(500, 400)
        dialog.setLocationRelativeTo(this)

        val historyModel = DefaultListModel<String>()
        note.history.forEach { historyModel.addElement(it) }

        val historyList = JList(historyModel)
        historyList.font = Font("Monospaced", Font.PLAIN, 11)
        historyList.background = Color(250, 250, 250)

        val scrollPane = JScrollPane(historyList)
        scrollPane.border = BorderFactory.createEmptyBorder(10, 10, 10, 10)

        val buttonPanel = JPanel()
        val closeBtn = JButton("Закрыть")
        closeBtn.addActionListener { dialog.dispose() }
        buttonPanel.add(closeBtn)

        dialog.layout = BorderLayout()
        dialog.add(scrollPane, BorderLayout.CENTER)
        dialog.add(buttonPanel, BorderLayout.SOUTH)

        dialog.isVisible = true
    }

    private fun manageCategories() {
        val dialog = JDialog(this, "🏷️ Управление категориями", true)
        dialog.setSize(450, 400)
        dialog.setLocationRelativeTo(this)

        val categoryListModel = DefaultListModel<String>()
        categories.forEach { categoryListModel.addElement("${it.name}  (${it.color})") }
        val list = JList(categoryListModel)
        list.font = Font("Segoe UI", Font.PLAIN, 14)
        list.background = Color.WHITE

        val inputPanel = JPanel(FlowLayout(FlowLayout.LEFT))
        inputPanel.border = EmptyBorder(10, 10, 10, 10)

        val nameField = JTextField(15)
        nameField.font = Font("Segoe UI", Font.PLAIN, 13)

        val colorCombo = JComboBox(arrayOf("#E8F5E9", "#E3F2FD", "#FFF3E0", "#FFEBEE", "#F3E5F5", "#E0F2F1", "#FCE4EC", "#EFEBE9"))
        colorCombo.setRenderer(object : DefaultListCellRenderer() {
            override fun getListCellRendererComponent(list: JList<*>?, value: Any?, index: Int, isSelected: Boolean, cellHasFocus: Boolean): Component {
                val label = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus)
                if (value != null) {
                    (label as JLabel).text = value.toString()
                    label.background = Color.decode(value.toString())
                    label.foreground = Color.BLACK
                }
                return label
            }
        })

        val addBtn = JButton("➕ Добавить")
        addBtn.background = Color(76, 175, 80)
        addBtn.foreground = Color.WHITE
        addBtn.addActionListener {
            val name = nameField.text.trim()
            if (name.isNotEmpty()) {
                val color = colorCombo.selectedItem.toString()
                categories.add(Category(name, color))
                NoteStorage.saveCategories(categories)
                categoryListModel.addElement("$name  ($color)")
                nameField.text = ""
                refreshNotesList()
            }
        }

        inputPanel.add(JLabel("Название:"))
        inputPanel.add(nameField)
        inputPanel.add(Box.createHorizontalStrut(10))
        inputPanel.add(JLabel("Цвет:"))
        inputPanel.add(colorCombo)
        inputPanel.add(Box.createHorizontalStrut(10))
        inputPanel.add(addBtn)

        val deleteBtn = JButton("🗑️ Удалить выбранную")
        deleteBtn.background = Color(244, 67, 54)
        deleteBtn.foreground = Color.WHITE
        deleteBtn.addActionListener {
            val selected = list.selectedValue
            if (selected != null) {
                val name = selected.substringBefore("  (")
                if (name != "📚 Личное" && name != "💼 Работа" && name != "💡 Идеи" && name != "⭐ Важное") {
                    categories.removeIf { it.name == name }
                    NoteStorage.saveCategories(categories)
                    categoryListModel.removeElement(selected)
                    refreshNotesList()
                } else {
                    JOptionPane.showMessageDialog(dialog, "Нельзя удалить стандартную категорию!")
                }
            }
        }

        val mainPanel = JPanel(BorderLayout())
        mainPanel.add(inputPanel, BorderLayout.NORTH)
        mainPanel.add(JScrollPane(list), BorderLayout.CENTER)

        val btnPanel = JPanel(FlowLayout(FlowLayout.RIGHT))
        btnPanel.add(deleteBtn)
        mainPanel.add(btnPanel, BorderLayout.SOUTH)

        dialog.add(mainPanel)
        dialog.isVisible = true
    }

    private fun formatDate(dateStr: String): String {
        return try {
            val date = LocalDateTime.parse(dateStr)
            date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"))
        } catch (_: Exception) {
            dateStr
        }
    }

    // Кастомный рендерер для списка заметок
    private inner class NoteCellRenderer : ListCellRenderer<Note> {
        private val renderer = DefaultListCellRenderer()

        override fun getListCellRendererComponent(
            list: JList<out Note>?,
            value: Note?,
            index: Int,
            isSelected: Boolean,
            cellHasFocus: Boolean
        ): Component {
            val label = renderer.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus) as JLabel
            if (value != null) {
                val category = categories.find { it.name == value.category }
                val bgColor = if (category != null) Color.decode(category.color) else Color.WHITE

                label.text = """
                    <html>
                    <div style='padding: 8px;'>
                        <b style='font-size: 14px;'>${value.title}</b>
                        <div style='font-size: 11px; color: #666; margin-top: 4px;'>
                            🏷️ ${value.category} &nbsp;|&nbsp; 
                            📅 ${formatDate(value.modifiedAt)}
                        </div>
                        <div style='font-size: 12px; color: #888; margin-top: 4px;'>
                            ${value.content.take(80)}${if (value.content.length > 80) "..." else ""}
                        </div>
                    </div>
                    </html>
                """.trimIndent()

                if (!isSelected) {
                    label.background = bgColor
                }
                label.border = BorderFactory.createMatteBorder(0, 0, 1, 0, Color(230, 230, 230))
            }
            return label
        }
    }
}

// ========== ЗАПУСК ==========
fun main() {
    try {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
    } catch (_: Exception) {}

    SwingUtilities.invokeLater {
        NotesEditor().isVisible = true
    }
}
