package com.eval.app.service;

import com.eval.app.exception.BadRequestException;
import com.eval.app.exception.NotFoundException;
import com.eval.app.model.Categoria;
import com.eval.app.model.Producto;
import com.eval.app.repository.CategoriaRepository;
import com.eval.app.repository.ProductoRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ProductoService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ProductoRepository repo;
    private final CategoriaRepository categoriaRepo;

    public ProductoService(ProductoRepository repo, CategoriaRepository categoriaRepo) {
        this.repo = repo;
        this.categoriaRepo = categoriaRepo;
    }

    /* ===================== CRUD + eliminacion logica ===================== */

    public List<Producto> listar(Boolean estado) {
        return repo.findByEstadoOrderByIdAsc(estado);
    }

    public Producto obtener(Integer id) {
        return repo.findById(id).orElseThrow(() -> new NotFoundException("Producto no encontrado: " + id));
    }

    private Categoria resolverCategoria(Categoria ref) {
        if (ref == null || ref.getId() == null) {
            throw new BadRequestException("Debe indicar la categoria con su id");
        }
        Categoria c = categoriaRepo.findById(ref.getId())
                .orElseThrow(() -> new BadRequestException("La categoria no existe: " + ref.getId()));
        if (!Boolean.TRUE.equals(c.getEstado())) {
            throw new BadRequestException("La categoria esta eliminada: " + ref.getId());
        }
        return c;
    }

    @Transactional
    public Producto registrar(Producto p) {
        p.setId(null);
        p.setEstado(true);
        p.setFechaReg(null);
        p.setCategoria(resolverCategoria(p.getCategoria()));
        return repo.save(p);
    }

    @Transactional
    public Producto actualizar(Integer id, Producto datos) {
        Producto p = obtener(id);
        p.setNombre(datos.getNombre());
        p.setPrecio(datos.getPrecio());
        p.setCategoria(resolverCategoria(datos.getCategoria()));
        return repo.save(p);
    }

    @Transactional
    public Producto cambiarEstado(Integer id, boolean estado) {
        Producto p = obtener(id);
        p.setEstado(estado);
        return repo.save(p);
    }

    /* ===================== IMPORTAR CSV / EXCEL ===================== */
    /* Formato: fila 1 = encabezados (se ignora). Columnas: nombre | precio | idCategoria */

    @Transactional
    public Map<String, Object> importar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Debe adjuntar un archivo");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        List<String[]> filas;
        try {
            byte[] bytes = file.getBytes();
            if (name.endsWith(".csv")) {
                filas = leerCsv(bytes);
            } else if (name.endsWith(".xlsx") || name.endsWith(".xls")) {
                filas = leerExcel(bytes);
            } else {
                throw new BadRequestException("Formato no soportado. Use .csv, .xlsx o .xls");
            }
        } catch (IOException e) {
            throw new BadRequestException("No se pudo leer el archivo: " + e.getMessage());
        }

        List<Producto> nuevos = new ArrayList<>();
        int numeroFila = 1; // la fila 1 es el encabezado
        for (String[] f : filas) {
            numeroFila++;
            final int fila = numeroFila;
            String nombre = f[0];
            String precioTxt = f[1];
            String catTxt = f[2];
            if (nombre.isBlank() && precioTxt.isBlank() && catTxt.isBlank()) continue;

            if (nombre.isBlank()) throw new BadRequestException("Fila " + numeroFila + ": el nombre es obligatorio");
            if (nombre.length() > 150) throw new BadRequestException("Fila " + numeroFila + ": el nombre supera 150 caracteres");

            BigDecimal precio;
            try {
                precio = new BigDecimal(precioTxt.replace(",", ".")).setScale(2, RoundingMode.HALF_UP);
            } catch (NumberFormatException e) {
                throw new BadRequestException("Fila " + numeroFila + ": precio invalido '" + precioTxt + "'");
            }
            if (precio.signum() < 0) throw new BadRequestException("Fila " + numeroFila + ": el precio no puede ser negativo");

            final int idCat;
            try {
                idCat = new BigDecimal(catTxt.replace(",", ".")).intValueExact();
            } catch (ArithmeticException | NumberFormatException e) {
                throw new BadRequestException("Fila " + numeroFila + ": idCategoria invalido '" + catTxt + "'");
            }
            Categoria c = categoriaRepo.findById(idCat).orElseThrow(
                    () -> new BadRequestException("Fila " + fila + ": la categoria " + idCat + " no existe"));

            Producto p = new Producto();
            p.setNombre(nombre);
            p.setPrecio(precio);
            p.setCategoria(c);
            p.setEstado(true);
            nuevos.add(p);
        }
        if (nuevos.isEmpty()) {
            throw new BadRequestException("El archivo no contiene registros");
        }
        repo.saveAll(nuevos);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("importados", nuevos.size());
        res.put("mensaje", "Importacion exitosa");
        return res;
    }

    private List<String[]> leerCsv(byte[] bytes) throws IOException {
        String texto = new String(bytes, StandardCharsets.UTF_8);
        if (!texto.isEmpty() && texto.charAt(0) == '\uFEFF') texto = texto.substring(1); // quitar BOM
        int salto = texto.indexOf('\n');
        String primera = salto >= 0 ? texto.substring(0, salto) : texto;
        long puntoComa = primera.chars().filter(ch -> ch == ';').count();
        long coma = primera.chars().filter(ch -> ch == ',').count();
        char delim = puntoComa > coma ? ';' : ',';

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(delim)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .build();

        List<String[]> filas = new ArrayList<>();
        try (CSVParser parser = format.parse(new InputStreamReader(
                new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8))) {
            boolean encabezado = true;
            for (CSVRecord r : parser) {
                if (encabezado) { encabezado = false; continue; }
                filas.add(new String[]{
                        r.size() > 0 ? r.get(0).trim() : "",
                        r.size() > 1 ? r.get(1).trim() : "",
                        r.size() > 2 ? r.get(2).trim() : ""});
            }
        }
        return filas;
    }

    private List<String[]> leerExcel(byte[] bytes) throws IOException {
        List<String[]> filas = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter(Locale.US);
            FormulaEvaluator ev = wb.getCreationHelper().createFormulaEvaluator();
            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) { // salta encabezado
                Row row = sheet.getRow(i);
                if (row == null) continue;
                filas.add(new String[]{valor(row.getCell(0), fmt, ev), valor(row.getCell(1), fmt, ev), valor(row.getCell(2), fmt, ev)});
            }
        }
        return filas;
    }

    private String valor(Cell cell, DataFormatter fmt, FormulaEvaluator ev) {
        if (cell == null) return "";
        return fmt.formatCellValue(cell, ev).trim();
    }

    /* ===================== EXPORTAR EXCEL ===================== */

    public byte[] exportarExcel() {
        List<Producto> datos = repo.findByEstadoOrderByIdAsc(true);
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sh = wb.createSheet("Productos");
            CellStyle head = wb.createCellStyle();
            org.apache.poi.ss.usermodel.Font bold = wb.createFont();
            bold.setBold(true);
            head.setFont(bold);

            String[] cols = {"ID", "Nombre", "Categoria", "Precio", "Fecha registro"};
            Row h = sh.createRow(0);
            for (int i = 0; i < cols.length; i++) {
                Cell c = h.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(head);
            }
            int r = 1;
            for (Producto p : datos) {
                Row row = sh.createRow(r++);
                row.createCell(0).setCellValue(p.getId().doubleValue());
                row.createCell(1).setCellValue(p.getNombre());
                row.createCell(2).setCellValue(p.getCategoria().getNombre());
                row.createCell(3).setCellValue(p.getPrecio().doubleValue());
                row.createCell(4).setCellValue(p.getFechaReg() == null ? "" : p.getFechaReg().format(FMT));
            }
            for (int i = 0; i < cols.length; i++) sh.autoSizeColumn(i);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el Excel: " + e.getMessage(), e);
        }
    }

    /* ===================== EXPORTAR PDF ===================== */

    public byte[] exportarPdf() {
        List<Producto> datos = repo.findByEstadoOrderByIdAsc(true);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font cab = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            Font cel = FontFactory.getFont(FontFactory.HELVETICA, 10);

            doc.add(new Paragraph("Reporte de productos", titulo));
            doc.add(new Paragraph("Total de registros: " + datos.size(), cel));
            doc.add(new Paragraph(" "));

            PdfPTable t = new PdfPTable(5);
            t.setWidthPercentage(100);
            t.setWidths(new float[]{1f, 4f, 3f, 2f, 3f});
            String[] cols = {"ID", "Nombre", "Categoria", "Precio", "Fecha registro"};
            for (String c : cols) {
                PdfPCell hc = new PdfPCell(new Phrase(c, cab));
                hc.setHorizontalAlignment(Element.ALIGN_CENTER);
                hc.setPadding(5);
                t.addCell(hc);
            }
            for (Producto p : datos) {
                t.addCell(new PdfPCell(new Phrase(String.valueOf(p.getId()), cel)));
                t.addCell(new PdfPCell(new Phrase(p.getNombre(), cel)));
                t.addCell(new PdfPCell(new Phrase(p.getCategoria().getNombre(), cel)));
                t.addCell(new PdfPCell(new Phrase(p.getPrecio().toPlainString(), cel)));
                t.addCell(new PdfPCell(new Phrase(p.getFechaReg() == null ? "" : p.getFechaReg().format(FMT), cel)));
            }
            doc.add(t);
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo generar el PDF: " + e.getMessage(), e);
        } finally {
            if (doc.isOpen()) doc.close();
        }
        return out.toByteArray();
    }
}
