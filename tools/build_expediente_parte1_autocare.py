from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_ALIGN_VERTICAL, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "entregables" / "Expediente_Tecnico_AutoCare_Parking_Parte_1.docx"

BLUE = RGBColor(46, 116, 181)
DARK_BLUE = RGBColor(31, 77, 120)
NAVY = RGBColor(11, 37, 69)
GRAY = RGBColor(85, 85, 85)
LIGHT_GRAY = "F2F4F7"
LIGHT_BLUE = "E8EEF5"
CALLOUT = "F4F6F9"
WHITE = "FFFFFF"
BLACK = RGBColor(0, 0, 0)


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_margins(table, top=80, start=120, bottom=80, end=120):
    tbl_pr = table._tbl.tblPr
    tbl_cell_mar = tbl_pr.find(qn("w:tblCellMar"))
    if tbl_cell_mar is None:
        tbl_cell_mar = OxmlElement("w:tblCellMar")
        tbl_pr.append(tbl_cell_mar)
    for margin, value in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tbl_cell_mar.find(qn(f"w:{margin}"))
        if node is None:
            node = OxmlElement(f"w:{margin}")
            tbl_cell_mar.append(node)
        node.set(qn("w:w"), str(value))
        node.set(qn("w:type"), "dxa")


def set_table_width(table, widths):
    table.autofit = False
    table.alignment = WD_TABLE_ALIGNMENT.LEFT
    tbl_pr = table._tbl.tblPr

    tbl_w = tbl_pr.find(qn("w:tblW"))
    if tbl_w is None:
        tbl_w = OxmlElement("w:tblW")
        tbl_pr.append(tbl_w)
    tbl_w.set(qn("w:w"), str(sum(widths)))
    tbl_w.set(qn("w:type"), "dxa")

    tbl_ind = tbl_pr.find(qn("w:tblInd"))
    if tbl_ind is None:
        tbl_ind = OxmlElement("w:tblInd")
        tbl_pr.append(tbl_ind)
    tbl_ind.set(qn("w:w"), "120")
    tbl_ind.set(qn("w:type"), "dxa")

    grid = table._tbl.tblGrid
    if grid is None:
        grid = OxmlElement("w:tblGrid")
        table._tbl.insert(0, grid)
    for child in list(grid):
        grid.remove(child)
    for width in widths:
        col = OxmlElement("w:gridCol")
        col.set(qn("w:w"), str(width))
        grid.append(col)

    for row in table.rows:
        for index, cell in enumerate(row.cells):
            cell.width = Inches(widths[index] / 1440)
            cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
            tc_w = cell._tc.get_or_add_tcPr().find(qn("w:tcW"))
            if tc_w is None:
                tc_w = OxmlElement("w:tcW")
                cell._tc.get_or_add_tcPr().append(tc_w)
            tc_w.set(qn("w:w"), str(widths[index]))
            tc_w.set(qn("w:type"), "dxa")


def set_repeat_table_header(row):
    tr_pr = row._tr.get_or_add_trPr()
    tbl_header = OxmlElement("w:tblHeader")
    tbl_header.set(qn("w:val"), "true")
    tr_pr.append(tbl_header)


def set_font(run, size=None, color=None, bold=None, italic=None):
    run.font.name = "Calibri"
    run._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    run._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    if size is not None:
        run.font.size = Pt(size)
    if color is not None:
        run.font.color.rgb = color
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic


def set_paragraph_border_bottom(paragraph, color="D7DBE2", size="8"):
    p_pr = paragraph._p.get_or_add_pPr()
    p_bdr = p_pr.find(qn("w:pBdr"))
    if p_bdr is None:
        p_bdr = OxmlElement("w:pBdr")
        p_pr.append(p_bdr)
    bottom = OxmlElement("w:bottom")
    bottom.set(qn("w:val"), "single")
    bottom.set(qn("w:sz"), size)
    bottom.set(qn("w:space"), "4")
    bottom.set(qn("w:color"), color)
    p_bdr.append(bottom)


def add_page_number(paragraph):
    run = paragraph.add_run()
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")
    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = "PAGE"
    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")
    run._r.append(fld_begin)
    run._r.append(instr)
    run._r.append(fld_end)


def style_doc(doc):
    section = doc.sections[0]
    section.page_width = Inches(8.5)
    section.page_height = Inches(11)
    section.top_margin = Inches(1)
    section.bottom_margin = Inches(1)
    section.left_margin = Inches(1)
    section.right_margin = Inches(1)
    section.header_distance = Inches(0.492)
    section.footer_distance = Inches(0.492)

    styles = doc.styles
    normal = styles["Normal"]
    normal.font.name = "Calibri"
    normal._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    normal._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    normal.font.size = Pt(11)
    normal.paragraph_format.space_after = Pt(6)
    normal.paragraph_format.line_spacing = 1.10

    for name, size, color, before, after in (
        ("Heading 1", 16, BLUE, 16, 8),
        ("Heading 2", 13, BLUE, 12, 6),
        ("Heading 3", 12, DARK_BLUE, 8, 4),
    ):
        style = styles[name]
        style.font.name = "Calibri"
        style._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
        style._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
        style.font.size = Pt(size)
        style.font.color.rgb = color
        style.font.bold = True
        style.paragraph_format.space_before = Pt(before)
        style.paragraph_format.space_after = Pt(after)
        style.paragraph_format.line_spacing = 1.10

    header = section.header.paragraphs[0]
    header.text = "AutoCare Parking - Expediente tecnico Parte 1"
    header.alignment = WD_ALIGN_PARAGRAPH.LEFT
    header.paragraph_format.space_after = Pt(2)
    set_font(header.runs[0], size=9, color=GRAY)
    set_paragraph_border_bottom(header, color="D7DBE2", size="4")

    footer = section.footer.paragraphs[0]
    footer.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    run = footer.add_run("Pagina ")
    set_font(run, size=9, color=GRAY)
    add_page_number(footer)


def add_title_block(doc):
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(10)
    p.paragraph_format.space_after = Pt(2)
    r = p.add_run("EXPEDIENTE TECNICO")
    set_font(r, size=23, color=BLACK, bold=True)

    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(12)
    r = p.add_run("AutoCare Parking - Aplicacion movil Android Parte 1")
    set_font(r, size=14, color=GRAY)

    meta = [
        ("Curso:", "Desarrollo de Aplicaciones Moviles con Android"),
        ("Tecnologias:", "Kotlin, Jetpack Compose, MVVM, Room, Retrofit"),
        ("Equipo:", "Mauricio Rojas y companero por definir"),
        ("Entrega:", "Parte 1 - Aplicacion local con arquitectura MVVM"),
        ("Fecha:", "12 de junio de 2026"),
    ]
    for label, value in meta:
        p = doc.add_paragraph()
        p.paragraph_format.space_after = Pt(2)
        label_run = p.add_run(label + " ")
        set_font(label_run, size=11, color=BLACK, bold=True)
        value_run = p.add_run(value)
        set_font(value_run, size=11, color=BLACK)

    rule = doc.add_paragraph()
    set_paragraph_border_bottom(rule, color="2E74B5", size="12")


def add_callout(doc, title, text):
    table = doc.add_table(rows=1, cols=1)
    set_table_width(table, [9360])
    set_cell_margins(table)
    cell = table.cell(0, 0)
    set_cell_shading(cell, CALLOUT)
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(3)
    r = p.add_run(title)
    set_font(r, size=11, color=NAVY, bold=True)
    p = cell.add_paragraph()
    p.paragraph_format.space_after = Pt(0)
    r = p.add_run(text)
    set_font(r, size=10.5, color=BLACK)
    doc.add_paragraph().paragraph_format.space_after = Pt(4)


def add_table(doc, headers, rows, widths, header_fill=LIGHT_GRAY):
    table = doc.add_table(rows=1, cols=len(headers))
    table.style = "Table Grid"
    set_table_width(table, widths)
    set_cell_margins(table)
    set_repeat_table_header(table.rows[0])

    for i, header in enumerate(headers):
        cell = table.cell(0, i)
        set_cell_shading(cell, header_fill)
        p = cell.paragraphs[0]
        p.paragraph_format.space_after = Pt(0)
        run = p.add_run(header)
        set_font(run, size=10.5, color=BLACK, bold=True)

    for row in rows:
        cells = table.add_row().cells
        for i, value in enumerate(row):
            set_cell_shading(cells[i], WHITE)
            p = cells[i].paragraphs[0]
            p.paragraph_format.space_after = Pt(0)
            run = p.add_run(str(value))
            set_font(run, size=10, color=BLACK)

    return table


def add_bullets(doc, items):
    for item in items:
        p = doc.add_paragraph(style="List Bullet")
        p.paragraph_format.space_after = Pt(4)
        p.paragraph_format.line_spacing = 1.167
        r = p.add_run(item)
        set_font(r, size=11, color=BLACK)


def add_numbered(doc, items):
    for item in items:
        p = doc.add_paragraph(style="List Number")
        p.paragraph_format.space_after = Pt(4)
        p.paragraph_format.line_spacing = 1.167
        r = p.add_run(item)
        set_font(r, size=11, color=BLACK)


def add_paragraph(doc, text):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(6)
    p.paragraph_format.line_spacing = 1.10
    r = p.add_run(text)
    set_font(r, size=11, color=BLACK)


def build_doc():
    OUT.parent.mkdir(parents=True, exist_ok=True)
    doc = Document()
    style_doc(doc)
    doc.core_properties.title = "Expediente Tecnico AutoCare Parking Parte 1"
    doc.core_properties.subject = "Aplicacion Android Kotlin Jetpack Compose MVVM Room Retrofit"
    doc.core_properties.author = "Mauricio Rojas"

    add_title_block(doc)
    add_callout(
        doc,
        "Resumen ejecutivo",
        "AutoCare Parking es una aplicacion Android para administrar gastos y cuidado del auto. "
        "La Parte 1 se limita a funcionamiento local con Room, arquitectura MVVM, interfaz en Jetpack Compose, "
        "navegacion con argumentos y consumo de una API publica de clima mediante Retrofit."
    )

    doc.add_heading("1. Idea de la aplicacion", level=1)
    add_paragraph(
        doc,
        "La app centraliza el seguimiento del vehiculo en un HUD con cuatro accesos: Inicio, Gastos, "
        "Asistente y Rutas. Al primer ingreso se registra el modelo del auto para personalizar el resumen "
        "y el asistente local. El usuario puede registrar gastos de combustible, mantenimiento, limpieza, "
        "partes y garajes, consultar clima guardado/offline, actualizar clima online y abrir rutas externas."
    )
    add_bullets(
        doc,
        [
            "Problema que resuelve: llevar control claro de gastos y mantenimientos del auto sin depender siempre de internet.",
            "Usuario objetivo: propietario de vehiculo que necesita registrar pagos, kilometraje, fechas y proximos mantenimientos.",
            "Valor principal: trazabilidad de gastos, recordatorio via calendario y acceso rapido a rutas y servicios cercanos.",
        ],
    )

    doc.add_heading("2. Alcance de Parte 1", level=1)
    add_table(
        doc,
        ["Incluido en esta entrega", "Fuera de alcance por ahora"],
        [
            ("CRUD local completo con Room sobre gastos/registros del auto.", "Firebase Authentication, Firestore y FCM."),
            ("HUD con Inicio, Gastos, Asistente y Rutas.", "Notificaciones locales o push."),
            ("Clima online con Open-Meteo y ultimo clima cacheado offline.", "Conexion real con OpenAI o almacenamiento de llaves API."),
            ("Rutas externas por Intent hacia app de mapas.", "Mapa con SDK, permisos de ubicacion o geolocalizacion en tiempo real."),
            ("Agregar mantenimiento al calendario del sistema.", "Sincronizacion en nube por usuario."),
        ],
        [4680, 4680],
        LIGHT_BLUE,
    )

    doc.add_heading("3. Caracteristicas funcionales actuales", level=1)
    add_table(
        doc,
        ["Modulo", "Funcionamiento implementado"],
        [
            ("Inicio", "Resumen del modelo del auto, gasto total, gastos por categoria, proximo mantenimiento, clima guardado y ultimos movimientos."),
            ("Gastos", "Lista filtrable por fecha desde/hasta y categoria. Incluye boton flotante para crear un nuevo gasto."),
            ("Formulario", "Creacion y edicion de registros con titulo, categoria, costo, kilometraje, fecha, ubicacion y datos de mantenimiento."),
            ("Detalle", "Consulta por ID, edicion, eliminacion, ruta externa si hay coordenadas y envio de mantenimiento al calendario."),
            ("Asistente", "Chat local de apoyo que orienta al usuario sobre el uso de la app segun el modelo del auto."),
            ("Rutas", "Clima online/offline, servicios cercanos precargados, mapa offline esquematico y apertura de ruta en mapas."),
        ],
        [1900, 7460],
    )

    doc.add_heading("4. Requerimientos funcionales", level=1)
    add_bullets(
        doc,
        [
            "RF01: El sistema debe solicitar y registrar el modelo del vehiculo la primera vez que el usuario ingresa a la aplicacion.",
            "RF02: El sistema debe permitir al usuario editar el modelo del vehiculo desde la pantalla de inicio.",
            "RF03: El sistema debe permitir al usuario cerrar sesion (eliminar el modelo del vehiculo) solicitando confirmacion previa mediante un cuadro de dialogo.",
            "RF04: El sistema debe calcular y mostrar en la pantalla de inicio un resumen financiero: el gasto total acumulado y los subtotales divididos por categoria.",
            "RF05: El sistema debe permitir crear, visualizar, editar y eliminar (CRUD) registros asociados al vehiculo.",
            "RF06: El sistema debe permitir clasificar cada registro en una de las categorias obligatorias: Combustible, Mantenimiento, Limpieza, Partes o Parking.",
            "RF07: El sistema debe permitir al usuario filtrar la lista de gastos visualizados estableciendo un rango de fechas (Desde/Hasta) y seleccionando una categoria especifica.",
            "RF08: El sistema debe permitir guardar de forma opcional las coordenadas (latitud y longitud) al momento de registrar un gasto de tipo Parking.",
            "RF09: El sistema debe permitir registrar el kilometraje actual, el intervalo de mantenimiento y el proximo kilometraje de mantenimiento cuando se selecciona la categoria Mantenimiento.",
            "RF10: El sistema debe exportar los datos de un proximo mantenimiento como un evento programado hacia la aplicacion de Calendario nativa del dispositivo.",
            "RF11: El sistema debe extraer y mostrar en la pantalla de inicio el dato del proximo mantenimiento mas cercano a realizar.",
            "RF12: El sistema debe consumir una API publica (Open-Meteo) para obtener la temperatura, velocidad del viento y nivel de precipitacion actual.",
            "RF13: El sistema debe almacenar (cachear) localmente el ultimo reporte del clima obtenido para mostrarlo cuando el dispositivo no cuente con conexion a internet (Modo Offline).",
            "RF14: El sistema debe renderizar un mapa esquematico local (offline) que marque visualmente las ubicaciones de los garajes guardados y servicios cercanos precargados.",
            "RF15: El sistema debe ser capaz de abrir la aplicacion de navegacion por defecto enviando como parametro las coordenadas de un servicio, un garaje, o una direccion.",
            "RF16: El sistema debe contar con una interfaz de chat simulado que permita interactuar mediante texto en base al modelo del auto registrado inicialmente."
        ],
    )

    doc.add_heading("5. Cumplimiento de la rubrica Parte 1", level=1)
    add_table(
        doc,
        ["Requisito", "Como se cumple", "Evidencia tecnica"],
        [
            ("Compose", "Toda la interfaz se construye con Composables y Material 3.", "ui/screens/*.kt"),
            ("4 pantallas minimo", "Inicio, Gastos, Asistente, Rutas, Detalle y Formulario.", "AutoCareNavHost.kt"),
            ("Navigation Compose", "El detalle recibe el argumento logId y el formulario recibe logId opcional para editar.", "detail/{logId}, form?logId={logId}"),
            ("MVVM", "Cada pantalla principal tiene su ViewModel y UiState expuesto con StateFlow.", "viewmodel/*.kt"),
            ("Room CRUD", "Entity, DAO y Database persisten gastos; se crea, lee, actualiza y elimina.", "VehicleLogEntity, VehicleLogDao, AppDatabase"),
            ("Retrofit API", "Consume Open-Meteo, maneja carga/error y guarda ultimo clima consultado.", "RetrofitClient, WeatherApiService, RoutesViewModel"),
            ("Repository", "AutoRepository centraliza Room, API y preferencias locales.", "data/repository/AutoRepository.kt"),
        ],
        [1900, 4260, 3200],
        LIGHT_BLUE,
    )

    doc.add_heading("6. Arquitectura MVVM", level=1)
    add_paragraph(
        doc,
        "La vista no accede directamente a Room ni a Retrofit. Cada Composable observa un StateFlow con collectAsState(). "
        "Cuando el usuario ejecuta una accion, la vista llama al ViewModel, el ViewModel actualiza el UiState y delega la operacion "
        "al Repository. El Repository decide si consulta Room, Retrofit o preferencias locales."
    )
    add_table(
        doc,
        ["Capa", "Responsabilidad", "Clases principales"],
        [
            ("UI Compose", "Mostrar estado, recibir eventos y navegar.", "HomeScreen, ExpensesScreen, AssistantScreen, RoutesScreen, LogDetailScreen, LogFormScreen"),
            ("ViewModel", "Mantener UiState/StateFlow, validar entradas y ejecutar corrutinas.", "HomeViewModel, ExpensesViewModel, RoutesViewModel, LogFormViewModel"),
            ("Repository", "Ser la unica fuente de datos para los ViewModels.", "AutoRepository"),
            ("Data local", "Persistir gastos y clima cacheado.", "Room: VehicleLogEntity, VehicleLogDao, AppDatabase, WeatherCacheEntity"),
            ("Data remota", "Consumir endpoint publico de clima.", "Retrofit: WeatherApiService, RetrofitClient"),
        ],
        [1700, 4200, 3460],
    )

    doc.add_heading("7. Flujo de datos explicado", level=1)
    add_numbered(
        doc,
        [
            "El usuario presiona el boton flotante + en Gastos y navega al formulario.",
            "El formulario actualiza LogFormUiState mientras el usuario escribe.",
            "Al guardar, LogFormViewModel valida titulo, costo y kilometraje.",
            "El ViewModel llama a AutoRepository.saveLog().",
            "El Repository inserta o actualiza VehicleLogEntity en Room mediante VehicleLogDao.",
            "Room emite la lista actualizada como Flow; el ViewModel recalcula el UiState.",
            "La pantalla observa con collectAsState() y se recompone mostrando el nuevo gasto.",
        ],
    )

    doc.add_heading("8. Persistencia local con Room", level=1)
    add_table(
        doc,
        ["Elemento", "Descripcion"],
        [
            ("VehicleLogEntity", "Entidad principal de gastos/registros: combustible, mantenimiento, limpieza, partes y parking."),
            ("VehicleLogDao", "Expone observar lista, observar por ID, insertar, insertar varios, actualizar, eliminar y contar registros."),
            ("AppDatabase", "Base local autocare_parking.db con VehicleLogEntity y WeatherCacheEntity."),
            ("WeatherCacheEntity", "Guarda el ultimo clima consultado para mostrarlo tambien sin conexion."),
        ],
        [2200, 7160],
        LIGHT_GRAY,
    )
    add_bullets(
        doc,
        [
            "El CRUD principal persiste aunque se cierre y reabra la app.",
            "Las fechas usan formato YYYY-MM-DD para permitir filtros simples por rango.",
            "Los mantenimientos pueden guardar intervalo y proximo kilometraje estimado.",
        ],
    )

    doc.add_heading("9. Consumo de API con Retrofit", level=1)
    add_paragraph(
        doc,
        "La pantalla Rutas consume la API publica Open-Meteo para obtener clima actual de Lima. "
        "RoutesViewModel maneja isLoadingWeather y weatherError; si la llamada falla, se muestra el error y se conserva el ultimo clima cacheado."
    )
    add_table(
        doc,
        ["Aspecto", "Implementacion"],
        [
            ("Endpoint", "https://api.open-meteo.com/v1/forecast"),
            ("Cliente", "Retrofit con GsonConverterFactory y OkHttp logging."),
            ("Estado carga", "isLoadingWeather en RoutesUiState."),
            ("Estado error", "weatherError en RoutesUiState."),
            ("Offline", "WeatherCacheEntity se muestra aunque no haya internet."),
        ],
        [2200, 7160],
    )

    doc.add_heading("10. Navegacion y pantallas", level=1)
    add_table(
        doc,
        ["Ruta", "Pantalla", "Tipo"],
        [
            ("setup", "CarSetupScreen", "Configuracion inicial del modelo del auto."),
            ("home", "HomeScreen", "Pantalla principal del HUD."),
            ("expenses", "ExpensesScreen", "Lista/consulta de gastos."),
            ("assistant", "AssistantScreen", "Pantalla adicional con chat local."),
            ("routes", "RoutesScreen", "Clima, servicios y rutas."),
            ("detail/{logId}", "LogDetailScreen", "Detalle con argumento obligatorio logId."),
            ("form?logId={logId}", "LogFormScreen", "Formulario crear/editar con argumento opcional."),
        ],
        [2200, 3000, 4160],
        LIGHT_BLUE,
    )

    doc.add_heading("11. Offline y online", level=1)
    add_table(
        doc,
        ["Modo", "Funciones"],
        [
            ("Offline", "Ver y gestionar gastos guardados, modelo del auto, ultimo clima cacheado y mapa esquematico local."),
            ("Online", "Actualizar clima con Open-Meteo y abrir rutas externas hacia servicios, garajes o destino escrito por el usuario."),
        ],
        [1600, 7760],
    )

    doc.add_heading("12. Sustentacion recomendada", level=1)
    add_bullets(
        doc,
        [
            "Mostrar el HUD y explicar por que Inicio es la entrada principal despues de configurar el modelo del auto.",
            "Demostrar CRUD: crear gasto, verlo en la lista, abrir detalle, editarlo y eliminarlo.",
            "Explicar el paso de logId desde Gastos hacia Detalle y desde Detalle hacia Formulario.",
            "Explicar StateFlow/UiState y como collectAsState() recompone la pantalla.",
            "Actualizar el clima online y luego explicar que el ultimo clima queda cacheado para uso offline.",
            "Aclarar que Firebase, notificaciones y conexion real con IA quedan para una siguiente fase, no para Parte 1.",
        ],
    )

    doc.add_heading("13. Comandos y entregables", level=1)
    add_table(
        doc,
        ["Elemento", "Detalle"],
        [
            ("Comando de build", ".\\gradlew.bat assembleDebug"),
            ("APK debug", "app/build/outputs/apk/debug/app-debug.apk"),
            ("README", "Incluye tematica, pantallas, MVVM y comandos utiles."),
            ("Repositorio", "Debe subirse a GitHub con commits de ambos integrantes antes de la entrega."),
        ],
        [2200, 7160],
        LIGHT_GRAY,
    )

    add_callout(
        doc,
        "Nota de alcance",
        "Este expediente describe unicamente la Parte 1. No documenta ni promete autenticacion Firebase, Firestore, notificaciones locales, FCM ni integracion real con OpenAI, porque esos elementos corresponden a una etapa posterior."
    )

    doc.save(OUT)
    return OUT


if __name__ == "__main__":
    print(build_doc())
