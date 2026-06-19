from pathlib import Path

from docx import Document
from docx.enum.table import WD_ALIGN_VERTICAL, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


OUT_DIR = Path("entregables")
OUT_DIR.mkdir(exist_ok=True)
OUT_PATH = OUT_DIR / "Expediente_Tecnico_AutoCare_Parking.docx"

NAVY = RGBColor(16, 32, 45)
BLUE = RGBColor(46, 116, 181)
DARK_BLUE = RGBColor(31, 77, 120)
GRAY = RGBColor(88, 96, 105)
INK = RGBColor(35, 38, 42)
GREEN = RGBColor(47, 107, 79)
AMBER = RGBColor(150, 93, 25)
HEADER_FILL = "F2F4F7"
CALLOUT_FILL = "F4F6F9"


def set_font(run, name="Calibri", size=None, color=None, bold=None, italic=None):
    run.font.name = name
    run._element.rPr.rFonts.set(qn("w:ascii"), name)
    run._element.rPr.rFonts.set(qn("w:hAnsi"), name)
    if size is not None:
        run.font.size = Pt(size)
    if color is not None:
        run.font.color.rgb = color
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_margins(table, top=80, start=120, bottom=80, end=120):
    tbl_pr = table._tbl.tblPr
    margins = tbl_pr.find(qn("w:tblCellMar"))
    if margins is None:
        margins = OxmlElement("w:tblCellMar")
        tbl_pr.append(margins)
    for side, value in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = margins.find(qn(f"w:{side}"))
        if node is None:
            node = OxmlElement(f"w:{side}")
            margins.append(node)
        node.set(qn("w:w"), str(value))
        node.set(qn("w:type"), "dxa")


def set_table_widths(table, widths):
    table.alignment = WD_TABLE_ALIGNMENT.LEFT
    table.autofit = False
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
            tc_pr = cell._tc.get_or_add_tcPr()
            tc_w = tc_pr.find(qn("w:tcW"))
            if tc_w is None:
                tc_w = OxmlElement("w:tcW")
                tc_pr.append(tc_w)
            tc_w.set(qn("w:w"), str(widths[index]))
            tc_w.set(qn("w:type"), "dxa")


def add_para(doc, text="", size=11, color=INK, bold=False, italic=False, after=6, line=1.10, align=None):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    p.paragraph_format.space_after = Pt(after)
    p.paragraph_format.line_spacing = line
    run = p.add_run(text)
    set_font(run, size=size, color=color, bold=bold, italic=italic)
    return p


def add_heading(doc, text, level=1):
    p = doc.add_paragraph(style=f"Heading {level}")
    p.add_run(text)
    return p


def add_bullet(doc, text):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.space_after = Pt(8)
    p.paragraph_format.line_spacing = 1.167
    run = p.add_run(text)
    set_font(run, size=10.5, color=INK)
    return p


def add_number(doc, text):
    p = doc.add_paragraph(style="List Number")
    p.paragraph_format.space_after = Pt(8)
    p.paragraph_format.line_spacing = 1.167
    run = p.add_run(text)
    set_font(run, size=10.5, color=INK)
    return p


def add_table(doc, headers, rows, widths):
    table = doc.add_table(rows=1, cols=len(headers))
    table.style = "Table Grid"
    set_table_widths(table, widths)
    set_cell_margins(table)

    for i, header in enumerate(headers):
        cell = table.rows[0].cells[i]
        set_cell_shading(cell, HEADER_FILL)
        p = cell.paragraphs[0]
        p.paragraph_format.space_after = Pt(0)
        run = p.add_run(header)
        set_font(run, size=10, color=NAVY, bold=True)

    for row in rows:
        cells = table.add_row().cells
        for i, value in enumerate(row):
            p = cells[i].paragraphs[0]
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.line_spacing = 1.15
            run = p.add_run(value)
            set_font(run, size=9.5, color=INK)

    add_para(doc, "", after=6)
    return table


def add_callout(doc, title, body, fill=CALLOUT_FILL):
    table = doc.add_table(rows=1, cols=1)
    set_table_widths(table, [9360])
    set_cell_margins(table, top=150, start=180, bottom=150, end=180)
    cell = table.cell(0, 0)
    set_cell_shading(cell, fill)
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(4)
    title_run = p.add_run(title)
    set_font(title_run, size=11, color=DARK_BLUE, bold=True)
    p2 = cell.add_paragraph()
    p2.paragraph_format.space_after = Pt(0)
    p2.paragraph_format.line_spacing = 1.15
    body_run = p2.add_run(body)
    set_font(body_run, size=10.5, color=INK)
    add_para(doc, "", after=6)
    return table


doc = Document()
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

for style_name, size, color, before, after in [
    ("Heading 1", 16, BLUE, 16, 8),
    ("Heading 2", 13, BLUE, 12, 6),
    ("Heading 3", 12, DARK_BLUE, 8, 4),
]:
    style = styles[style_name]
    style.font.name = "Calibri"
    style._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    style._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    style.font.size = Pt(size)
    style.font.color.rgb = color
    style.font.bold = True
    style.paragraph_format.space_before = Pt(before)
    style.paragraph_format.space_after = Pt(after)
    style.paragraph_format.keep_with_next = True

header = section.header.paragraphs[0]
header.text = "AutoCare Parking | Expediente tecnico"
header.alignment = WD_ALIGN_PARAGRAPH.LEFT
set_font(header.runs[0], size=9, color=GRAY)

footer = section.footer.paragraphs[0]
footer.text = "Parte 1 - Aplicacion local MVVM con Room y Retrofit"
footer.alignment = WD_ALIGN_PARAGRAPH.RIGHT
set_font(footer.runs[0], size=9, color=GRAY)

# Cover.
add_para(doc, "EXPEDIENTE TECNICO", size=11, color=GREEN, bold=True, after=4)
title = doc.add_paragraph()
title.paragraph_format.space_after = Pt(8)
title_run = title.add_run("AutoCare Parking")
set_font(title_run, size=31, color=NAVY, bold=True)

subtitle = doc.add_paragraph()
subtitle.paragraph_format.space_after = Pt(20)
subtitle.paragraph_format.line_spacing = 1.15
subtitle_run = subtitle.add_run(
    "Aplicacion Android para control de gastos vehiculares, mantenimientos, limpieza, parking, clima y rutas."
)
set_font(subtitle_run, size=13.5, color=GRAY)

meta = doc.add_table(rows=5, cols=2)
set_table_widths(meta, [2500, 6860])
set_cell_margins(meta, top=100, start=140, bottom=100, end=140)
metadata_rows = [
    ("Proyecto", "AutoCare Parking"),
    ("Curso", "Desarrollo de Aplicaciones Moviles con Android"),
    ("Alcance", "Parte 1: aplicacion local con arquitectura MVVM"),
    ("Stack", "Kotlin, Jetpack Compose, Navigation Compose, Room, Retrofit, StateFlow"),
    ("Estado", "Compila correctamente y genera APK debug"),
]
for i, (label, value) in enumerate(metadata_rows):
    cells = meta.rows[i].cells
    set_cell_shading(cells[0], HEADER_FILL)
    p = cells[0].paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    set_font(p.add_run(label), size=10, color=NAVY, bold=True)
    p2 = cells[1].paragraphs[0]
    p2.paragraph_format.space_after = Pt(0)
    p2.paragraph_format.line_spacing = 1.15
    set_font(p2.add_run(value), size=10, color=INK)

add_callout(
    doc,
    "Resumen de propuesta",
    "AutoCare Parking resuelve el registro diario del vehiculo: combustible, mantenimientos, limpieza y ubicaciones de estacionamiento. La app trabaja offline con Room y complementa la experiencia con clima online, rutas externas y calculo referencial de combustible."
)

doc.add_page_break()

add_heading(doc, "1. Descripcion general", 1)
add_para(
    doc,
    "AutoCare Parking es una aplicacion movil Android orientada a propietarios de vehiculos que desean llevar control local de gastos, servicios realizados y ubicaciones de parking. El producto fue desarrollado para cumplir la Parte 1 del trabajo final: interfaz Compose, navegacion, MVVM, persistencia local con Room, consumo de API con Retrofit y Repository como fuente unica de datos."
)
add_para(
    doc,
    "La aplicacion es offline-first. Los registros principales se guardan localmente y se mantienen al cerrar y reabrir la app. La conectividad se usa solo para funciones complementarias, como actualizar el clima desde Open-Meteo o abrir rutas online con coordenadas guardadas."
)

add_heading(doc, "2. Objetivos del proyecto", 1)
add_bullet(doc, "Registrar combustible, mantenimientos, limpieza y estacionamientos desde un formulario unico.")
add_bullet(doc, "Consultar el detalle de cada registro y editarlo o eliminarlo.")
add_bullet(doc, "Configurar cada cuantos kilometros se realiza mantenimiento y calcular el proximo kilometraje.")
add_bullet(doc, "Agregar un mantenimiento al calendario del sistema mediante Intent.")
add_bullet(doc, "Mostrar clima cacheado offline y actualizarlo online usando Retrofit.")
add_bullet(doc, "Mostrar un mapa offline esquematico con parkings guardados y abrir rutas online cuando haya coordenadas.")

add_heading(doc, "3. Alcance funcional de Parte 1", 1)
add_table(
    doc,
    ["Modulo", "Funcion implementada", "Modo"],
    [
        ("Garaje", "Lista los registros del vehiculo y resume gasto total, combustible y proximo mantenimiento.", "Offline"),
        ("Detalle", "Muestra datos del registro, permite eliminar, abrir ruta o agregar mantenimiento al calendario.", "Offline/Intent"),
        ("Formulario", "Crea y edita combustible, mantenimiento, limpieza y parking.", "Offline"),
        ("Servicios auto", "Muestra ultimo clima guardado, actualiza clima online, calcula combustible y dibuja mapa offline.", "Offline/Online"),
        ("Repository", "Centraliza Room y Retrofit para evitar acceso directo desde la UI.", "Arquitectura"),
    ],
    [1700, 5600, 2060],
)

add_heading(doc, "4. Arquitectura tecnica", 1)
add_para(
    doc,
    "La arquitectura se organiza con MVVM. Las vistas Compose observan estado con collectAsState(), los ViewModel exponen StateFlow y ejecutan acciones con viewModelScope, y el Repository concentra el acceso a Room y Retrofit."
)
add_table(
    doc,
    ["Capa", "Responsabilidad", "Archivos principales"],
    [
        ("UI Compose", "Mostrar pantallas y disparar eventos sin acceder a base de datos.", "GarageScreen, LogDetailScreen, LogFormScreen, ServicesScreen"),
        ("Navigation", "Definir rutas y pasar logId como argumento.", "AutoCareNavHost"),
        ("ViewModel", "Exponer UiState con StateFlow y coordinar corrutinas.", "GarageViewModel, LogDetailViewModel, LogFormViewModel, ServicesViewModel"),
        ("Repository", "Ser fuente unica de datos para ViewModel.", "AutoRepository"),
        ("Room", "Persistir registros y clima cacheado.", "VehicleLogEntity, VehicleLogDao, WeatherCacheEntity, WeatherCacheDao, AppDatabase"),
        ("Retrofit", "Consumir clima online desde API publica.", "WeatherApiService, RetrofitClient, WeatherResponse"),
    ],
    [1550, 3500, 4310],
)

add_heading(doc, "5. Modelo de datos local", 1)
add_para(
    doc,
    "La entidad principal de la aplicacion es VehicleLogEntity. Esta entidad cubre los cuatro tipos de registro del negocio: combustible, mantenimiento, limpieza y parking."
)
add_table(
    doc,
    ["Entidad", "Uso", "Campos relevantes"],
    [
        ("VehicleLogEntity", "Registro principal del auto.", "id, title, type, description, cost, odometerKm, date, locationName, latitude, longitude, maintenanceEveryKm, nextMaintenanceKm"),
        ("WeatherCacheEntity", "Ultimo clima guardado para consulta offline.", "placeName, latitude, longitude, temperature, windSpeed, precipitation, fetchedAt"),
    ],
    [2000, 2800, 4560],
)

add_heading(doc, "6. CRUD con Room", 1)
add_para(
    doc,
    "El CRUD completo se realiza sobre VehicleLogEntity. La lista observa registros con Flow, el detalle observa un registro por id, el formulario inserta o actualiza y el detalle elimina registros."
)
add_table(
    doc,
    ["Operacion", "DAO/Repository", "Pantalla"],
    [
        ("Crear", "vehicleLogDao.insert() desde AutoRepository.saveLog()", "LogFormScreen"),
        ("Leer lista", "vehicleLogDao.observeLogs()", "GarageScreen"),
        ("Leer detalle", "vehicleLogDao.observeLogById(logId)", "LogDetailScreen"),
        ("Actualizar", "vehicleLogDao.update() desde AutoRepository.saveLog()", "LogFormScreen"),
        ("Eliminar", "vehicleLogDao.delete()", "LogDetailScreen"),
    ],
    [1700, 4300, 3360],
)

add_heading(doc, "7. Consumo de API con Retrofit", 1)
add_para(
    doc,
    "La app consume Open-Meteo mediante Retrofit. La pantalla Servicios Auto ejecuta la actualizacion de clima, muestra estado de carga y enseña un mensaje de error cuando la llamada falla. Si no hay internet, el usuario conserva el ultimo clima guardado en Room."
)
add_callout(
    doc,
    "Demostracion sin internet",
    "Antes de la sustentacion, actualiza el clima una vez con internet. Luego puedes desactivar la red y mostrar que el ultimo clima queda disponible en la pantalla de servicios."
)

add_heading(doc, "8. Navegacion y pantallas", 1)
add_table(
    doc,
    ["Pantalla", "Ruta", "Argumentos"],
    [
        ("Garaje", "garage", "Sin argumentos"),
        ("Detalle", "detail/{logId}", "logId: id del registro seleccionado"),
        ("Formulario", "form?logId={logId}", "logId opcional para editar; sin logId crea nuevo registro"),
        ("Servicios auto", "services", "Sin argumentos"),
    ],
    [2200, 2900, 4260],
)

add_heading(doc, "9. Cumplimiento de rubrica Parte 1", 1)
add_table(
    doc,
    ["Criterio", "Evidencia en el proyecto", "Estado"],
    [
        ("Interfaz y navegacion", "4 pantallas Compose; Navigation Compose; paso de logId a detalle y formulario.", "Cumple"),
        ("Arquitectura MVVM", "ViewModel por pantalla, UiState/StateFlow, vistas observan con collectAsState().", "Cumple"),
        ("CRUD con Room", "VehicleLogEntity, VehicleLogDao, AppDatabase y operaciones crear, leer, editar, eliminar.", "Cumple"),
        ("Consumo de API", "Open-Meteo con Retrofit, carga/error y cache local del ultimo clima.", "Cumple"),
        ("Repository", "AutoRepository separa Room y Retrofit de los ViewModel.", "Cumple"),
        ("Calidad de codigo", "Paquetes data/local, data/remote, data/repository, ui, viewmodel; sin Firebase ni FCM en Parte 1.", "Cumple"),
    ],
    [2100, 5600, 1660],
)

add_heading(doc, "10. Lo que no se incluye en Parte 1", 1)
add_para(
    doc,
    "Para respetar el alcance de la entrega actual, el proyecto no incluye Firebase Authentication, Cloud Firestore, FCM ni permisos de notificaciones. Esas funciones pertenecen a la Parte 2 del trabajo final."
)
add_bullet(doc, "No hay Firebase Authentication.")
add_bullet(doc, "No hay Cloud Firestore.")
add_bullet(doc, "No hay Firebase Cloud Messaging.")
add_bullet(doc, "No hay permiso POST_NOTIFICATIONS.")
add_bullet(doc, "No hay sincronizacion en nube; Room es la persistencia principal de Parte 1.")

add_heading(doc, "11. Flujo de datos MVVM para sustentar", 1)
add_number(doc, "El usuario presiona Guardar en LogFormScreen.")
add_number(doc, "LogFormViewModel valida titulo, costo y kilometraje.")
add_number(doc, "El ViewModel crea un VehicleLogEntity y llama a AutoRepository.saveLog().")
add_number(doc, "AutoRepository decide insertar o actualizar usando VehicleLogDao.")
add_number(doc, "Room emite el nuevo estado por Flow.")
add_number(doc, "GarageViewModel recibe la lista actualizada y recalcula gastos/resumen.")
add_number(doc, "GarageScreen observa uiState con collectAsState() y se recompone automaticamente.")

add_heading(doc, "12. Guia rapida de demostracion", 1)
add_bullet(doc, "Abrir Garaje y explicar el resumen de gastos y proximo mantenimiento.")
add_bullet(doc, "Crear un registro de combustible desde el formulario y volver al detalle.")
add_bullet(doc, "Editar el registro y demostrar que la lista se actualiza.")
add_bullet(doc, "Crear o abrir un mantenimiento y usar Agregar mantenimiento al calendario.")
add_bullet(doc, "Abrir Servicios Auto, actualizar clima online y luego explicar el clima offline cacheado.")
add_bullet(doc, "Abrir una ruta online desde un registro de tipo PARKING con coordenadas.")

add_heading(doc, "13. Riesgos y recomendaciones", 1)
add_table(
    doc,
    ["Riesgo", "Impacto", "Recomendacion"],
    [
        ("Sin internet en sustentacion", "No actualiza clima ni ruta online.", "Mostrar clima cacheado y explicar que Retrofit maneja error."),
        ("No hay app de calendario instalada", "El Intent puede no abrir destino.", "Probar en el emulador/dispositivo antes de presentar."),
        ("Coordenadas mal ingresadas", "Ruta externa no ubicara bien el parking.", "Usar datos de ejemplo o validar coordenadas en demo."),
        ("Base de datos anterior instalada", "Podrian aparecer datos viejos.", "Desinstalar la app antes de la demo final si se cambio la estructura."),
    ],
    [2500, 2600, 4260],
)

add_heading(doc, "14. Entregables actuales", 1)
add_bullet(doc, "Codigo fuente Android completo.")
add_bullet(doc, "APK debug generado en app/build/outputs/apk/debug/app-debug.apk.")
add_bullet(doc, "README.md actualizado con tematica, pantallas, MVVM y comandos.")
add_bullet(doc, "Expediente tecnico en Word para documentar la Parte 1.")

add_heading(doc, "15. Cierre tecnico", 1)
add_para(
    doc,
    "AutoCare Parking cumple el alcance de la Parte 1 y queda preparado para una evolucion ordenada hacia la Parte 2. La estructura actual permite reemplazar o complementar Room con Firestore en el futuro, agregar autenticacion por usuario y extender recordatorios/notificaciones sin rehacer la arquitectura base."
)

doc.save(OUT_PATH)
print(OUT_PATH.resolve())
