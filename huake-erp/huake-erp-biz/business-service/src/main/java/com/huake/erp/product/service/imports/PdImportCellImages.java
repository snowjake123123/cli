package com.huake.erp.product.service.imports;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 读取 xlsx 第 1 个工作表里插入的图片，按单元格定位到压缩包里的图片文件，不把图片读进内存。支持三种插法：
 * <ol>
 *   <li>浮动图片：左上角落在哪一格就算哪一格（合并单元格按左上格）；</li>
 *   <li>WPS「嵌入单元格」图片：单元格公式 DISPIMG("ID_xxx")，图片登记在 xl/cellimages.xml；</li>
 *   <li>Excel「放置在单元格中」图片：单元格带 vm 属性，经 metadata、richData 找到图片。</li>
 * </ol>
 * 直接解析 OOXML 而不是用 POI 整本载入：文件可能有上千张图，整本载入内存放不下。
 *
 * @author kian
 * @since 2026-11-30
 */
public final class PdImportCellImages implements AutoCloseable {

    private static final Pattern DISPIMG = Pattern.compile("DISPIMG\\(\\s*\"([^\"]+)\"");
    private static final Pattern CELL_REF = Pattern.compile("([A-Z]+)(\\d+)");
    private static final XMLInputFactory XML = newXmlFactory();

    private final ZipFile zip;
    /**
     * 单元格（行号从 1 开始，列从 0 开始）→ 图片在压缩包里的路径，按出现顺序
     */
    private final Map<Long, List<String>> images = new LinkedHashMap<>();

    private PdImportCellImages(ZipFile zip) {
        this.zip = zip;
    }

    /**
     * 打开 xlsx 并定位第 1 个工作表里的所有图片
     *
     * @param xlsx xlsx 文件
     * @return 图片定位结果，用完要关闭
     * @throws IOException 文件不是合法的 xlsx、或结构读不出来
     */
    public static PdImportCellImages open(Path xlsx) throws IOException {
        PdImportCellImages result = new PdImportCellImages(new ZipFile(xlsx.toFile()));
        try {
            result.locate();
            return result;
        } catch (XMLStreamException | RuntimeException e) {
            result.close();
            throw new IOException("读取 Excel 图片失败", e);
        }
    }

    /**
     * 某格的图片
     *
     * @param rowNumber Excel 行号（从 1 开始）
     * @param col       列序号（从 0 开始）
     * @return 图片在压缩包里的路径，没有为空列表
     */
    public List<String> at(int rowNumber, int col) {
        return images.getOrDefault(key(rowNumber, col), List.of());
    }

    /**
     * 有图片的全部单元格
     *
     * @param consumer 行号（从 1 开始）、列序号（从 0 开始）
     */
    public void forEachCell(CellConsumer consumer) {
        images.keySet().forEach(k -> consumer.accept((int) (k >> 32), (int) (k & 0xFFFFFFFFL)));
    }

    /**
     * 打开图片内容
     *
     * @param entryName 图片在压缩包里的路径
     * @return 输入流，调用方关闭
     * @throws IOException 读取失败
     */
    public InputStream openImage(String entryName) throws IOException {
        ZipEntry entry = zip.getEntry(entryName);
        if (entry == null) {
            throw new IOException("图片不存在：" + entryName);
        }
        return zip.getInputStream(entry);
    }

    @Override
    public void close() throws IOException {
        zip.close();
    }

    private void locate() throws IOException, XMLStreamException {
        String sheet = firstSheetPath();
        if (sheet == null) {
            return;
        }
        Map<String, String> sheetRels = relationships(sheet);
        for (Map.Entry<String, String> rel : sheetRels.entrySet()) {
            if (rel.getKey().endsWith("/drawing")) {
                locateFloating(rel.getValue());
            }
        }
        locateInCell(sheet);
    }

    private String firstSheetPath() throws IOException, XMLStreamException {
        String[] firstSheetRelId = new String[1];
        parse("xl/workbook.xml", reader -> {
            if (firstSheetRelId[0] == null && "sheet".equals(reader.getLocalName())) {
                firstSheetRelId[0] = attribute(reader, "id");
            }
        });
        if (firstSheetRelId[0] == null) {
            return null;
        }
        return relationshipTargets("xl/workbook.xml").get(firstSheetRelId[0]);
    }

    private void locateFloating(String drawing) throws IOException, XMLStreamException {
        Map<String, String> media = relationshipTargets(drawing);
        int[] anchor = new int[2];
        String[] section = new String[1];
        boolean[] inAnchor = new boolean[1];
        parseEvents(drawing, (reader, event) -> {
            String name = reader.getLocalName();
            if (event == XMLStreamConstants.START_ELEMENT) {
                if ("twoCellAnchor".equals(name) || "oneCellAnchor".equals(name)) {
                    inAnchor[0] = true;
                } else if (inAnchor[0] && ("from".equals(name) || "to".equals(name))) {
                    section[0] = name;
                } else if (inAnchor[0] && "from".equals(section[0]) && ("row".equals(name) || "col".equals(name))) {
                    anchor["row".equals(name) ? 0 : 1] = Integer.parseInt(reader.getElementText().strip());
                } else if (inAnchor[0] && "blip".equals(name)) {
                    String target = media.get(attribute(reader, "embed"));
                    if (target != null) {
                        add(anchor[0] + 1, anchor[1], target);
                    }
                }
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                if ("from".equals(name) || "to".equals(name)) {
                    section[0] = null;
                } else if ("twoCellAnchor".equals(name) || "oneCellAnchor".equals(name)) {
                    inAnchor[0] = false;
                }
            }
        });
    }

    private void locateInCell(String sheet) throws IOException, XMLStreamException {
        Map<String, String> wpsImages = wpsCellImages();
        List<String> richImages = excelRichImages();
        if (wpsImages.isEmpty() && richImages.isEmpty()) {
            return;
        }
        String[] cellRef = new String[1];
        parse(sheet, reader -> {
            String name = reader.getLocalName();
            if ("c".equals(name)) {
                cellRef[0] = attribute(reader, "r");
                String vm = attribute(reader, "vm");
                if (vm != null && cellRef[0] != null) {
                    int index = Integer.parseInt(vm) - 1;
                    if (index >= 0 && index < richImages.size() && richImages.get(index) != null) {
                        addCell(cellRef[0], richImages.get(index));
                    }
                }
            } else if ("f".equals(name) && cellRef[0] != null && !wpsImages.isEmpty()) {
                Matcher matcher = DISPIMG.matcher(reader.getElementText());
                if (matcher.find() && wpsImages.containsKey(matcher.group(1))) {
                    addCell(cellRef[0], wpsImages.get(matcher.group(1)));
                }
            }
        });
    }

    /**
     * WPS 嵌入单元格的图片：图片名（ID_xxx）→ 图片路径
     */
    private Map<String, String> wpsCellImages() throws IOException, XMLStreamException {
        String part = "xl/cellimages.xml";
        Map<String, String> result = new HashMap<>();
        if (zip.getEntry(part) == null) {
            return result;
        }
        Map<String, String> media = relationshipTargets(part);
        String[] imageName = new String[1];
        parse(part, reader -> {
            if ("cNvPr".equals(reader.getLocalName())) {
                imageName[0] = attribute(reader, "name");
            } else if ("blip".equals(reader.getLocalName()) && imageName[0] != null) {
                String target = media.get(attribute(reader, "embed"));
                if (target != null) {
                    result.put(imageName[0], target);
                }
            }
        });
        return result;
    }

    /**
     * Excel 放置在单元格中的图片：下标为单元格 vm 属性减 1，值为图片路径（不是图片的为 null）
     */
    private List<String> excelRichImages() throws IOException, XMLStreamException {
        String richValues = "xl/richData/rdrichvalue.xml";
        String relPart = "xl/richData/richValueRel.xml";
        if (zip.getEntry(richValues) == null || zip.getEntry(relPart) == null) {
            return List.of();
        }
        Map<String, String> relTargets = relationshipTargets(relPart);
        List<String> relImages = new ArrayList<>();
        parse(relPart, reader -> {
            if ("rel".equals(reader.getLocalName())) {
                relImages.add(relTargets.get(attribute(reader, "id")));
            }
        });
        List<Integer> imageKeyIndexes = localImageKeyIndexes();
        List<String> valueImages = new ArrayList<>();
        int[] keyIndex = new int[2];
        parseEvents(richValues, (reader, event) -> {
            if (event != XMLStreamConstants.START_ELEMENT) {
                return;
            }
            if ("rv".equals(reader.getLocalName())) {
                String structure = attribute(reader, "s");
                int s = structure == null ? 0 : Integer.parseInt(structure);
                keyIndex[0] = s < imageKeyIndexes.size() ? imageKeyIndexes.get(s) : -1;
                keyIndex[1] = 0;
                valueImages.add(null);
            } else if ("v".equals(reader.getLocalName())) {
                String text = reader.getElementText().strip();
                if (keyIndex[1]++ == keyIndex[0]) {
                    int rel = Integer.parseInt(text);
                    valueImages.set(valueImages.size() - 1, rel < relImages.size() ? relImages.get(rel) : null);
                }
            }
        });
        return cellValueImages(valueImages);
    }

    /**
     * 每种富值结构里「本地图片」键是第几个值；不是图片的结构为 -1
     */
    private List<Integer> localImageKeyIndexes() throws IOException, XMLStreamException {
        String part = "xl/richData/rdrichvaluestructure.xml";
        List<Integer> result = new ArrayList<>();
        if (zip.getEntry(part) == null) {
            return result;
        }
        int[] keyCount = new int[1];
        parse(part, reader -> {
            if ("s".equals(reader.getLocalName())) {
                result.add(-1);
                keyCount[0] = 0;
            } else if ("k".equals(reader.getLocalName()) && !result.isEmpty()) {
                if ("_rvRel:LocalImageIdentifier".equals(attribute(reader, "n"))) {
                    result.set(result.size() - 1, keyCount[0]);
                }
                keyCount[0]++;
            }
        });
        return result;
    }

    /**
     * 单元格 vm 编号 → 富值编号要经 metadata.xml 转一次；没有 metadata 时两者一一对应
     */
    private List<String> cellValueImages(List<String> valueImages) throws IOException, XMLStreamException {
        String part = "xl/metadata.xml";
        if (zip.getEntry(part) == null) {
            return valueImages;
        }
        List<Integer> futureToValue = new ArrayList<>();
        List<Integer> cellToFuture = new ArrayList<>();
        String[] block = new String[1];
        parse(part, reader -> {
            String name = reader.getLocalName();
            if ("futureMetadata".equals(name) || "valueMetadata".equals(name)) {
                block[0] = name;
            } else if ("rvb".equals(name) && "futureMetadata".equals(block[0])) {
                futureToValue.add(Integer.parseInt(attribute(reader, "i")));
            } else if ("rc".equals(name) && "valueMetadata".equals(block[0])) {
                cellToFuture.add(Integer.parseInt(attribute(reader, "v")));
            }
        });
        List<String> result = new ArrayList<>();
        for (Integer future : cellToFuture) {
            Integer value = future < futureToValue.size() ? futureToValue.get(future) : null;
            result.add(value != null && value < valueImages.size() ? valueImages.get(value) : null);
        }
        return result;
    }

    private Map<String, String> relationshipTargets(String part) throws IOException, XMLStreamException {
        Map<String, String> byId = new HashMap<>();
        String relsPart = relsPath(part);
        if (zip.getEntry(relsPart) == null) {
            return byId;
        }
        parse(relsPart, reader -> {
            if ("Relationship".equals(reader.getLocalName())) {
                byId.put(attribute(reader, "Id"), resolve(part, attribute(reader, "Target")));
            }
        });
        return byId;
    }

    /**
     * 关系类型 → 目标路径
     */
    private Map<String, String> relationships(String part) throws IOException, XMLStreamException {
        Map<String, String> byType = new LinkedHashMap<>();
        String relsPart = relsPath(part);
        if (zip.getEntry(relsPart) == null) {
            return byType;
        }
        parse(relsPart, reader -> {
            if ("Relationship".equals(reader.getLocalName())) {
                byType.putIfAbsent(attribute(reader, "Type"), resolve(part, attribute(reader, "Target")));
            }
        });
        return byType;
    }

    private void parse(String part, StartConsumer onStart) throws IOException, XMLStreamException {
        parseEvents(part, (reader, event) -> {
            if (event == XMLStreamConstants.START_ELEMENT) {
                onStart.accept(reader);
            }
        });
    }

    private void parseEvents(String part, EventConsumer consumer) throws IOException, XMLStreamException {
        ZipEntry entry = zip.getEntry(part);
        if (entry == null) {
            return;
        }
        try (InputStream in = zip.getInputStream(entry)) {
            XMLStreamReader reader = XML.createXMLStreamReader(in);
            try {
                while (reader.hasNext()) {
                    int event = reader.next();
                    if (event == XMLStreamConstants.START_ELEMENT || event == XMLStreamConstants.END_ELEMENT) {
                        consumer.accept(reader, event);
                    }
                }
            } finally {
                reader.close();
            }
        }
    }

    private void addCell(String cellRef, String target) {
        Matcher matcher = CELL_REF.matcher(cellRef);
        if (matcher.matches()) {
            add(Integer.parseInt(matcher.group(2)), columnIndex(matcher.group(1)), target);
        }
    }

    private void add(int rowNumber, int col, String target) {
        images.computeIfAbsent(key(rowNumber, col), k -> new ArrayList<>()).add(target);
    }

    private static long key(int rowNumber, int col) {
        return ((long) rowNumber << 32) | (col & 0xFFFFFFFFL);
    }

    static int columnIndex(String letters) {
        int index = 0;
        for (char c : letters.toCharArray()) {
            index = index * 26 + (c - 'A' + 1);
        }
        return index - 1;
    }

    private static String attribute(XMLStreamReader reader, String localName) {
        for (int i = 0; i < reader.getAttributeCount(); i++) {
            if (localName.equals(reader.getAttributeLocalName(i))) {
                return reader.getAttributeValue(i);
            }
        }
        return null;
    }

    private static String relsPath(String part) {
        int slash = part.lastIndexOf('/');
        return part.substring(0, slash + 1) + "_rels/" + part.substring(slash + 1) + ".rels";
    }

    /**
     * 关系里的目标路径按来源部件所在目录解析成压缩包内路径
     */
    static String resolve(String sourcePart, String target) {
        if (target == null) {
            return null;
        }
        if (target.startsWith("/")) {
            return target.substring(1);
        }
        Path base = Path.of("/" + sourcePart).getParent();
        return base.resolve(target).normalize().toString().replace('\\', '/').substring(1);
    }

    private static XMLInputFactory newXmlFactory() {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        return factory;
    }

    /**
     * 单元格回调
     */
    @FunctionalInterface
    public interface CellConsumer {
        /**
         * 处理一个有图片的单元格
         *
         * @param rowNumber 行号（从 1 开始）
         * @param col       列序号（从 0 开始）
         */
        void accept(int rowNumber, int col);
    }

    @FunctionalInterface
    private interface StartConsumer {
        void accept(XMLStreamReader reader) throws XMLStreamException;
    }

    @FunctionalInterface
    private interface EventConsumer {
        void accept(XMLStreamReader reader, int event) throws XMLStreamException;
    }
}
