package dev.materialshare.common;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * A project as an Excel workbook (.xlsx, which Google Sheets and LibreOffice open too), written without a library: the
 * file is a zip of a few XML parts. Sheet 1 has one row per item with a "state" column the players can change from a
 * drop-down (collecting / done / nobody), sheet 2 one row per player.
 */
public final class Xlsx {
    private Xlsx() {
    }

    /** One sheet: its name and its rows (the first row is the header and is drawn bold). */
    public record Sheet(String name, List<List<Object>> rows, int stateColumn, List<String> states) {
    }

    public static byte[] project(Project project, Function<UUID, String> playerName, Function<String, String> itemName,
            Translator tr, Map<String, Integer> stock) {
        List<String> states = List.of(tr.tr("litematica_materialshare.xlsx.state.collecting"), tr.tr("litematica_materialshare.xlsx.state.done"), tr.tr("litematica_materialshare.xlsx.state.nobody"));
        List<List<Object>> items = new ArrayList<>();
        items.add(List.of(tr.tr("litematica_materialshare.csv.item"), tr.tr("litematica_materialshare.csv.id"),
                tr.tr("litematica_materialshare.csv.required"), tr.tr("litematica_materialshare.csv.collected"),
                tr.tr("litematica_materialshare.csv.left"), tr.tr("litematica_materialshare.xlsx.state"), tr.tr("litematica_materialshare.xlsx.people"),
                tr.tr("litematica_materialshare.csv.stock"), tr.tr("litematica_materialshare.csv.priority")));
        Map<UUID, int[]> people = new LinkedHashMap<>();
        for (Map.Entry<String, Entry> item : project.items().entrySet()) {
            Entry e = item.getValue();
            int left = Math.max(0, e.required() - e.collectedTotal());
            String state = left == 0 ? states.get(1) : e.claims().isEmpty() ? states.get(2) : states.get(0);
            List<String> names = new ArrayList<>();
            e.claims().forEach((who, n) -> {
                names.add(playerName.apply(who) + " (" + n + ")");
                int[] p = people.computeIfAbsent(who, x -> new int[3]);
                p[0]++;
                p[1] += n;
                p[2] += e.delivered().getOrDefault(who, 0);
            });
            items.add(List.of(itemName.apply(item.getKey()), item.getKey(), e.required(), e.collectedTotal(), left, state,
                    String.join(", ", names), stock.getOrDefault(item.getKey(), 0), e.priority() ? "★" : ""));
        }
        List<List<Object>> byPlayer = new ArrayList<>();
        byPlayer.add(List.of(tr.tr("litematica_materialshare.xlsx.player"), tr.tr("litematica_materialshare.xlsx.items"), tr.tr("litematica_materialshare.csv.collected"),
                tr.tr("litematica_materialshare.csv.delivered")));
        people.forEach((who, p) -> byPlayer.add(List.of(playerName.apply(who), p[0], p[1], p[2])));
        return write(List.of(new Sheet(tr.tr("litematica_materialshare.xlsx.sheet.items"), items, 5, states),
                new Sheet(tr.tr("litematica_materialshare.xlsx.sheet.people"), byPlayer, -1, List.of())));
    }

    public static byte[] write(List<Sheet> sheets) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            StringBuilder types = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                    + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
            StringBuilder book = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                    + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>");
            StringBuilder rels = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
            Set<String> used = new LinkedHashSet<>();
            for (int i = 0; i < sheets.size(); i++) {
                int n = i + 1;
                types.append("<Override PartName=\"/xl/worksheets/sheet").append(n)
                        .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
                book.append("<sheet name=\"").append(esc(sheetName(sheets.get(i).name(), n, used))).append("\" sheetId=\"").append(n)
                        .append("\" r:id=\"rId").append(n).append("\"/>");
                rels.append("<Relationship Id=\"rId").append(n)
                        .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                        .append(n).append(".xml\"/>");
            }
            rels.append("<Relationship Id=\"rId").append(sheets.size() + 1)
                    .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>");
            put(zip, "[Content_Types].xml", types.append("</Types>").toString());
            put(zip, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                    + "</Relationships>");
            put(zip, "xl/workbook.xml", book.append("</sheets></workbook>").toString());
            put(zip, "xl/_rels/workbook.xml.rels", rels.append("</Relationships>").toString());
            put(zip, "xl/styles.xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                    + "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
                    + "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill></fills>"
                    + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                    + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                    + "<cellXfs count=\"2\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                    + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/></cellXfs>"
                    + "</styleSheet>");
            for (int i = 0; i < sheets.size(); i++) {
                put(zip, "xl/worksheets/sheet" + (i + 1) + ".xml", sheet(sheets.get(i)));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return bytes.toByteArray();
    }

    private static String sheet(Sheet s) {
        StringBuilder out = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>"
                + "<cols><col min=\"1\" max=\"1\" width=\"28\" customWidth=\"1\"/><col min=\"2\" max=\"30\" width=\"14\" customWidth=\"1\"/></cols><sheetData>");
        for (int r = 0; r < s.rows().size(); r++) {
            out.append("<row r=\"").append(r + 1).append("\">");
            List<Object> row = s.rows().get(r);
            for (int c = 0; c < row.size(); c++) {
                String ref = column(c) + (r + 1);
                Object v = row.get(c);
                String style = r == 0 ? " s=\"1\"" : "";
                if (v instanceof Number num) {
                    out.append("<c r=\"").append(ref).append("\"").append(style).append("><v>").append(num).append("</v></c>");
                } else {
                    out.append("<c r=\"").append(ref).append("\"").append(style).append(" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                            .append(esc(String.valueOf(v))).append("</t></is></c>");
                }
            }
            out.append("</row>");
        }
        out.append("</sheetData>");
        if (s.stateColumn() >= 0 && s.rows().size() > 1) {
            String col = column(s.stateColumn());
            // a drop-down so the players can mark rows as collecting / done themselves
            out.append("<dataValidations count=\"1\"><dataValidation type=\"list\" allowBlank=\"1\" sqref=\"").append(col).append("2:")
                    .append(col).append(s.rows().size()).append("\"><formula1>\"").append(esc(String.join(",", s.states())))
                    .append("\"</formula1></dataValidation></dataValidations>");
        }
        return out.append("</worksheet>").toString();
    }

    /** Excel refuses sheet names longer than 31 characters, with []:*?/\ in them, or twice the same name. */
    static String sheetName(String name, int n, Set<String> used) {
        String clean = name.replaceAll("[\\[\\]:*?/\\\\]", "_").strip();
        if (clean.isEmpty()) {
            clean = "Sheet" + n;
        }
        if (clean.length() > 31) {
            clean = clean.substring(0, 31);
        }
        while (!used.add(clean.toLowerCase(java.util.Locale.ROOT))) {
            clean = (clean.length() > 28 ? clean.substring(0, 28) : clean) + "_" + n;
        }
        return clean;
    }

    /** A, B, ..., Z, AA, AB, ... */
    static String column(int index) {
        StringBuilder s = new StringBuilder();
        int i = index + 1;
        while (i > 0) {
            int rem = (i - 1) % 26;
            s.insert(0, (char) ('A' + rem));
            i = (i - 1) / 26;
        }
        return s.toString();
    }

    /** XML text: the five special characters, and control characters XML does not allow are dropped. */
    static String esc(String text) {
        StringBuilder out = new StringBuilder();
        for (char ch : text.toCharArray()) {
            switch (ch) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default -> {
                    if (ch >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') {
                        out.append(ch);
                    }
                }
            }
        }
        return out.toString();
    }

    private static void put(ZipOutputStream zip, String name, String text) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
