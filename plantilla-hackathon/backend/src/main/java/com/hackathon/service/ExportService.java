package com.hackathon.service;

import com.hackathon.model.Estudiante;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class ExportService {

    // ADAPTAR: titulos de columnas del reporte
    private static final String[] TITULOS = {"DNI", "Nombres", "Apellidos", "Fecha nac.", "Correo", "Telefono"};
    private static final String TITULO_REPORTE = "Reporte de Estudiantes"; // ADAPTAR

    // ADAPTAR: valores de cada fila, en el mismo orden que TITULOS
    private String[] fila(Estudiante e) {
        return new String[]{
                e.getDni(),
                e.getNombres(),
                e.getApellidos(),
                e.getFechaNacimiento() == null ? "" : e.getFechaNacimiento().toString(),
                e.getCorreo() == null ? "" : e.getCorreo(),
                e.getTelefono() == null ? "" : e.getTelefono()
        };
    }

    public byte[] pdf(List<Estudiante> lista) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate());
            PdfWriter.getInstance(doc, out);
            doc.open();

            doc.add(new Paragraph(TITULO_REPORTE, new Font(Font.HELVETICA, 16, Font.BOLD)));
            doc.add(new Paragraph("Fecha de emision: " + LocalDate.now(), new Font(Font.HELVETICA, 10)));
            doc.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(TITULOS.length);
            tabla.setWidthPercentage(100);
            Font fuenteCab = new Font(Font.HELVETICA, 10, Font.BOLD);
            Font fuenteCuerpo = new Font(Font.HELVETICA, 9);

            for (String titulo : TITULOS) {
                PdfPCell celda = new PdfPCell(new Phrase(titulo, fuenteCab));
                celda.setPadding(5);
                tabla.addCell(celda);
            }
            for (Estudiante e : lista) {
                for (String valor : fila(e)) {
                    PdfPCell celda = new PdfPCell(new Phrase(valor, fuenteCuerpo));
                    celda.setPadding(4);
                    tabla.addCell(celda);
                }
            }
            doc.add(tabla);
            doc.close();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public byte[] excel(List<Estudiante> lista) {
        try (XSSFWorkbook libro = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet("Estudiantes"); // ADAPTAR
            CellStyle estiloCab = libro.createCellStyle();
            org.apache.poi.ss.usermodel.Font negrita = libro.createFont();
            negrita.setBold(true);
            estiloCab.setFont(negrita);

            Row cab = hoja.createRow(0);
            for (int i = 0; i < TITULOS.length; i++) {
                org.apache.poi.ss.usermodel.Cell c = cab.createCell(i);
                c.setCellValue(TITULOS[i]);
                c.setCellStyle(estiloCab);
                hoja.setColumnWidth(i, 22 * 256);
            }
            int numFila = 1;
            for (Estudiante e : lista) {
                Row row = hoja.createRow(numFila++);
                String[] valores = fila(e);
                for (int i = 0; i < valores.length; i++) {
                    row.createCell(i).setCellValue(valores[i]);
                }
            }
            libro.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
