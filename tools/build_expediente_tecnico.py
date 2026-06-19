from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_ALIGN_VERTICAL, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Inches, Pt, RGBColor


OUT_DIR = Path("entregables")
OUT_DIR.mkdir(exist_ok=True)
OUT_PATH = OUT_DIR / "Expediente_Tecnico_PulsePlayer.docx"


NAVY = RGBColor(16, 32, 45)
BLUE = RGBColor(46, 116, 181)
DARK_BLUE = RGBColor(31, 77, 120)
GRAY = RGBColor(88, 96, 105)
LIGHT = "F4F6F9"
TABLE_HEADER = "E8EEF5"
MINT = RGBColor(42, 180, 145)
INK = RGBColor(35, 38, 42)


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
            tc_pr = cell._tc.get_or_add_tcPr()
            tc_w = tc_pr.find(qn("w:tcW"))
            if tc_w is None:
                tc_w = OxmlElement("w:tcW")
                tc_pr.append(tc_w)
            tc_w.set(qn("w:w"), str(widths[index]))
            tc_w.set(qn("w:type"), "dxa")
            cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER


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


def paragraph(text="", style=None, align=None, before=None, after=None, line_spacing=None):
    p = doc.add_paragraph(text, style=style)
    if align is not None:
        p.alignment = align
    if before is not None:
        p.paragraph_format.space_before = Pt(before)
    if after is not None:
        p.paragraph_format.space_after = Pt(after)
    if line_spacing is not None:
        p.paragraph_format.line_spacing = line_spacing
    return p


def add_heading(text, level=1):
    p = doc.add_paragraph(style=f"Heading {level}")
    run = p.add_run(text)
    return p


def add_body(text, after=8):
    p = paragraph(after=after, line_spacing=1.25)
    run = p.add_run(text)
    set_font(run, size=11, color=INK)
    return p


def add_bullet(text):
    p = doc.add_paragraph(style="List Bullet")
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.line_spacing = 1.208
    run = p.add_run(text)
    set_font(run, size=10.5, color=INK)
    return p


def add_number(text):
    p = doc.add_paragraph(style="List Number")
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.line_spacing = 1.208
    run = p.add_run(text)
    set_font(run, size=10.5, color=INK)
    return p


def add_callout(title, body):
    table = doc.add_table(rows=1, cols=1)
    set_table_widths(table, [9360])
    set_cell_margins(table, top=150, start=180, bottom=150, end=180)
    cell = table.cell(0, 0)
    set_cell_shading(cell, LIGHT)
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(4)
    title_run = p.add_run(title)
    set_font(title_run, size=11, color=DARK_BLUE, bold=True)
    p2 = cell.add_paragraph()
    p2.paragraph_format.space_after = Pt(0)
    p2.paragraph_format.line_spacing = 1.2
    body_run = p2.add_run(body)
    set_font(body_run, size=10.5, color=INK)
    paragraph(after=6)
    return table


def add_table(headers, rows, widths):
    table = doc.add_table(rows=1, cols=len(headers))
    table.style = "Table Grid"
    set_table_widths(table, widths)
    set_cell_margins(table)
    header_cells = table.rows[0].cells
    for i, header in enumerate(headers):
        set_cell_shading(header_cells[i], TABLE_HEADER)
        p = header_cells[i].paragraphs[0]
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
    paragraph(after=8)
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
normal.paragraph_format.space_after = Pt(8)
normal.paragraph_format.line_spacing = 1.333

for name, size, color, before, after in [
    ("Heading 1", 16, BLUE, 18, 10),
    ("Heading 2", 13, BLUE, 12, 6),
    ("Heading 3", 12, DARK_BLUE, 8, 4),
]:
    style = styles[name]
    style.font.name = "Calibri"
    style._element.rPr.rFonts.set(qn("w:ascii"), "Calibri")
    style._element.rPr.rFonts.set(qn("w:hAnsi"), "Calibri")
    style.font.size = Pt(size)
    style.font.color.rgb = color
    style.font.bold = True
    style.paragraph_format.space_before = Pt(before)
    style.paragraph_format.space_after = Pt(after)
    style.paragraph_format.keep_with_next = True

header_p = section.header.paragraphs[0]
header_p.text = "PulsePlayer | Expediente tecnico comercial"
header_p.alignment = WD_ALIGN_PARAGRAPH.LEFT
set_font(header_p.runs[0], size=9, color=GRAY)

footer_p = section.footer.paragraphs[0]
footer_p.text = "Documento preparado para presentacion a clientes"
footer_p.alignment = WD_ALIGN_PARAGRAPH.RIGHT
set_font(footer_p.runs[0], size=9, color=GRAY)

# Cover page: customer_pack style.
paragraph("EXPEDIENTE TECNICO COMERCIAL", after=4)
doc.paragraphs[-1].runs[0].font.color.rgb = MINT
doc.paragraphs[-1].runs[0].bold = True
doc.paragraphs[-1].runs[0].font.size = Pt(11)

title = paragraph(after=8)
title_run = title.add_run("PulsePlayer")
set_font(title_run, size=31, color=NAVY, bold=True)

subtitle = paragraph(after=22)
subtitle_run = subtitle.add_run(
    "Reproductor movil de musica offline y online con biblioteca local, busqueda por API y controles desde notificacion."
)
set_font(subtitle_run, size=13.5, color=GRAY)

meta = doc.add_table(rows=4, cols=2)
set_table_widths(meta, [2600, 6760])
set_cell_margins(meta, top=100, start=140, bottom=100, end=140)
for label, value in [
    ("Cliente objetivo", "Usuarios que consumen musica en movilidad y necesitan reproduccion continua con modo offline."),
    ("Producto", "Aplicacion Android nativa en Kotlin con Jetpack Compose."),
    ("Estado actual", "Parte 1 implementada: MVVM, Room, Retrofit, reproduccion offline/online y notificacion de playback."),
    ("Proxima etapa", "Firebase Authentication, Firestore, notificaciones push y acabado final de marca."),
]:
    row = meta.rows[len([r for r in meta.rows if r.cells[0].text]) - 1] if False else None
for i, (label, value) in enumerate([
    ("Cliente objetivo", "Usuarios que consumen musica en movilidad y necesitan reproduccion continua con modo offline."),
    ("Producto", "Aplicacion Android nativa en Kotlin con Jetpack Compose."),
    ("Estado actual", "Parte 1 implementada: MVVM, Room, Retrofit, reproduccion offline/online y notificacion de playback."),
    ("Proxima etapa", "Firebase Authentication, Firestore, notificaciones push y acabado final de marca."),
]):
    cells = meta.rows[i].cells
    set_cell_shading(cells[0], TABLE_HEADER)
    p = cells[0].paragraphs[0]
    p.paragraph_format.space_after = Pt(0)
    set_font(p.add_run(label), size=10, color=NAVY, bold=True)
    p2 = cells[1].paragraphs[0]
    p2.paragraph_format.space_after = Pt(0)
    p2.paragraph_format.line_spacing = 1.15
    set_font(p2.add_run(value), size=10, color=INK)

paragraph(after=14)
add_callout(
    "Propuesta de reactivacion",
    "PulsePlayer se presenta como una base funcional lista para demostracion. La recomendacion comercial es invitar al cliente a retomar el proyecto mostrando valor inmediato: reproduccion offline, catalogo online, persistencia local y controles desde notificacion."
)

doc.add_page_break()

add_heading("1. Resumen ejecutivo", 1)
add_body(
    "PulsePlayer es una aplicacion movil Android para reproduccion musical que combina una biblioteca local persistente con busqueda y reproduccion de previews online. El producto esta pensado para clientes que desean una experiencia musical simple, moderna y demostrable, con capacidad de funcionar aun cuando no exista conexion a internet."
)
add_body(
    "El expediente tecnico documenta el alcance implementado, la arquitectura usada y la ruta recomendada para convertir la version actual en una solucion lista para presentacion comercial, retencion de usuarios y continuidad del desarrollo."
)

add_heading("2. Objetivo para el cliente", 1)
add_body(
    "El objetivo principal es recuperar el interes del cliente con una demostracion clara de avance real. En lugar de presentar una idea abstracta, se entrega una aplicacion instalable que reproduce musica, guarda una biblioteca y muestra integracion tecnica con servicios online."
)
add_bullet("Mostrar una experiencia funcional desde el primer minuto: abrir biblioteca, reproducir una pista y controlar el audio desde la notificacion.")
add_bullet("Demostrar que la app no depende totalmente de internet gracias a pistas offline empaquetadas dentro del proyecto.")
add_bullet("Probar escalabilidad tecnica: Room para datos locales, Retrofit para API externa y Media3 para reproduccion profesional.")
add_bullet("Dejar lista una ruta de continuidad para autenticacion, nube, push notifications y personalizacion de marca.")

add_heading("3. Alcance funcional implementado", 1)
add_table(
    ["Modulo", "Funcion para el usuario", "Valor para el cliente"],
    [
        ("Biblioteca", "Lista pistas offline y online guardadas.", "Permite demostrar persistencia local y organizacion de contenido."),
        ("Reproductor", "Reproduce, pausa, avanza y retrocede desde pantalla principal.", "Entrega una experiencia central de producto completa."),
        ("Notificacion", "Muestra controles de playback fuera de la app.", "Genera sensacion de app real, similar a reproductores comerciales."),
        ("Formulario", "Crea y edita pistas manualmente.", "Completa el CRUD requerido y permite adaptar demos rapidamente."),
        ("Busqueda online", "Consulta previews desde iTunes Search API.", "Demuestra integracion con servicios externos y manejo de internet."),
        ("Room", "Guarda la biblioteca aunque la app se cierre.", "Da continuidad de uso y soporte offline."),
    ],
    [1700, 3700, 3960],
)

add_heading("4. Arquitectura tecnica", 1)
add_body(
    "La aplicacion se organiza con arquitectura MVVM para separar responsabilidades y facilitar mantenimiento. Las pantallas Compose solo muestran informacion y disparan eventos; los ViewModel concentran estado y acciones; el Repository actua como unica puerta hacia Room, Retrofit y la logica de datos."
)
add_table(
    ["Capa", "Responsabilidad", "Componentes del proyecto"],
    [
        ("UI", "Pintar pantallas, leer StateFlow y enviar eventos.", "LibraryScreen, PlayerDetailScreen, TrackFormScreen, OnlineSearchScreen."),
        ("ViewModel", "Mantener UiState, lanzar corrutinas y coordinar acciones.", "LibraryViewModel, PlayerDetailViewModel, TrackFormViewModel, OnlineSearchViewModel."),
        ("Repository", "Centralizar acceso a datos locales y remotos.", "MusicRepository."),
        ("Local", "Persistencia offline y CRUD completo.", "MusicTrackEntity, MusicTrackDao, AppDatabase."),
        ("Remoto", "Consumo de API publica con manejo de carga y error.", "MusicApiService, RetrofitClient, ItunesSearchResponse."),
        ("Playback", "Reproduccion y notificacion multimedia.", "MusicPlaybackService, MediaItemMapper, Media3."),
    ],
    [1450, 3400, 4510],
)

add_heading("5. Flujo offline y online", 1)
add_heading("5.1 Modo offline", 2)
add_body(
    "La app incluye archivos de audio locales dentro de la carpeta de recursos. Estas pistas se registran en la base de datos local en el primer inicio y pueden reproducirse aun sin conexion. Este comportamiento es clave para demostraciones en vivo cuando el entorno de red no es confiable."
)
add_heading("5.2 Modo online", 2)
add_body(
    "La pantalla de busqueda consulta una API publica de musica y muestra previews reproducibles. Si la llamada falla, el estado de error se expone desde el ViewModel y se muestra en la interfaz, cumpliendo el manejo esperado de carga y fallos de internet."
)

add_heading("6. Notificaciones y reproduccion en segundo plano", 1)
add_body(
    "PulsePlayer usa Media3 y un MediaSessionService para que Android reconozca la sesion de audio como reproduccion multimedia. Al iniciar una pista, el sistema puede mostrar una notificacion con controles de pausa, anterior y siguiente. Esto permite al usuario controlar la musica sin volver a abrir la aplicacion."
)
add_callout(
    "Punto fuerte para demostracion",
    "Durante la presentacion, reproduzca una pista offline, salga de la app y muestre que los controles siguen disponibles desde la notificacion del sistema."
)

add_heading("7. Cumplimiento tecnico de la Parte 1", 1)
add_table(
    ["Requisito", "Implementacion", "Estado"],
    [
        ("Jetpack Compose", "Todas las pantallas estan construidas con Compose.", "Cumplido"),
        ("4 pantallas", "Biblioteca, reproductor/detalle, formulario y busqueda online.", "Cumplido"),
        ("Navigation Compose", "Paso de argumento trackId hacia reproductor y formulario.", "Cumplido"),
        ("MVVM + StateFlow", "Cada pantalla principal tiene ViewModel y UiState observable.", "Cumplido"),
        ("Room CRUD", "Crear, leer, editar y eliminar MusicTrackEntity.", "Cumplido"),
        ("Retrofit API", "Busqueda online por iTunes Search API con carga/error.", "Cumplido"),
        ("Repository", "MusicRepository centraliza Room y Retrofit.", "Cumplido"),
    ],
    [2200, 5260, 1900],
)

add_heading("8. Propuesta de continuidad comercial", 1)
add_body(
    "Para que el cliente regrese, la conversacion debe enfocarse en el producto que ya puede probar y en una siguiente etapa concreta. La propuesta sugerida es presentar PulsePlayer como una primera version funcional y ofrecer un sprint de cierre para convertirla en una app con identidad propia, usuarios y sincronizacion en la nube."
)
add_number("Demostracion guiada de 5 minutos: biblioteca, pista offline, busqueda online y controles desde notificacion.")
add_number("Validacion con el cliente: definir colores, nombre final, logo y reglas de experiencia musical.")
add_number("Sprint 2: Firebase Authentication, Firestore por usuario, FCM push, icono final y pruebas en dispositivo real.")
add_number("Entrega comercial: APK firmado, README con capturas, repositorio GitHub y checklist de instalacion.")

add_heading("9. Riesgos y mitigaciones", 1)
add_table(
    ["Riesgo", "Impacto", "Mitigacion"],
    [
        ("Sin internet durante demo", "No se podria consultar la API.", "Usar pistas offline y mostrar estado de error controlado."),
        ("Permiso de notificaciones denegado", "No aparece control multimedia en algunos equipos.", "Solicitar permiso al inicio y explicar Android 13+."),
        ("Preview online no disponible", "Algunas canciones no tienen audio.", "Filtrar resultados sin previewUrl desde el Repository."),
        ("Cliente pide cuentas de usuario", "No esta en Parte 1.", "Presentarlo como alcance de Parte 2 con Firebase."),
    ],
    [2400, 2500, 4460],
)

add_heading("10. Guion breve para presentar al cliente", 1)
add_bullet("Abrir PulsePlayer y mostrar que la biblioteca ya contiene pistas locales.")
add_bullet("Reproducir una pista offline y salir de la app para enseñar la notificacion con controles.")
add_bullet("Volver a la app, abrir la busqueda online y consultar un artista.")
add_bullet("Guardar un resultado online en la biblioteca para demostrar persistencia local.")
add_bullet("Editar una pista y luego eliminarla para cerrar el CRUD completo.")
add_bullet("Finalizar explicando la proxima etapa: cuentas, nube, push notifications y branding final.")

add_heading("11. Entregables actuales", 1)
add_bullet("Codigo fuente Android Kotlin con Jetpack Compose.")
add_bullet("APK debug instalable para demostracion interna.")
add_bullet("Base de datos local Room con CRUD funcional.")
add_bullet("Integracion Retrofit con API publica.")
add_bullet("Reproductor Media3 con controles desde pantalla y notificacion.")
add_bullet("README tecnico inicial con descripcion de pantallas y comandos.")

add_heading("12. Cierre", 1)
add_body(
    "PulsePlayer ya cuenta con una base tecnica suficientemente solida para una demostracion de retorno con clientes. La mejor forma de recuperar interes es mostrar una experiencia tangible, explicar que la arquitectura permite evolucionar sin rehacer el proyecto y cerrar la reunion con una siguiente etapa pequena, clara y medible."
)

doc.save(OUT_PATH)
print(OUT_PATH.resolve())
