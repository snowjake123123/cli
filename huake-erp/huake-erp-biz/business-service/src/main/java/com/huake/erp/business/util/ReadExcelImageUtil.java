package com.huake.erp.business.util;

import com.aspose.cells.Cell;
import com.aspose.cells.Cells;
import com.aspose.cells.License;
import com.aspose.cells.Picture;
import com.aspose.cells.PictureCollection;
import com.aspose.cells.Workbook;
import com.aspose.cells.Worksheet;
import com.aspose.cells.WorksheetCollection;
import com.huake.erp.business.print.enity.InputStreamCache;
import com.huake.erp.business.service.print.BizExcelPrintService;
import com.huake.erp.business.vo.ExcelImageInfo;
import lombok.extern.slf4j.Slf4j;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 读取excel图片信息
 *
 * @author heyangyang
 * @since 2026-02-05
 */
@Slf4j
public class ReadExcelImageUtil {

    /**
     * DISPIMG 函数正则表达式，匹配格式: =DISPIMG("ID_xxx",1)
     */
    private static final Pattern DISPIMG_PATTERN = Pattern.compile("=DISPIMG\\(\"([^\\\"]+)\"[^)]*\\)");

    /**
     * 初始化 Aspose License
     */
    private static void initLicense() {
        try {
            License license = new License();
            license.setLicense(BizExcelPrintService.PATH_TEMP + "/Aspose.License.xml");
            log.info("Aspose License 初始化成功");
        } catch (Exception e) {
            log.error("Aspose License 初始化失败: " + e.getMessage());
        }
    }

    /**
     * 获取工作表中所有图片（包括嵌入图片和浮动图片）
     *
     * @param inputStreamCache Excel 文件的输入流（必须支持 mark/reset，或一次性读取）
     * @return 所有图片信息的列表
     */
    public static List<ExcelImageInfo> getAllImages(InputStreamCache inputStreamCache) throws IOException {
        // 将 InputStream 转为 byte[]，以便多次使用（Aspose 和 ZIP 解析都需要）
        byte[] excelBytes = inputStreamCache.getInputStream().readAllBytes();

        List<ExcelImageInfo> allImages = new ArrayList<>();
        Map<String, Integer> contentHashMap = new HashMap<>();

        try {
            initLicense();
            // Aspose 从 byte[] 构建 Workbook
            try (ByteArrayInputStream bis = new ByteArrayInputStream(excelBytes)) {
                Workbook workbook = new Workbook(bis);

                WorksheetCollection worksheets = workbook.getWorksheets();
                for (int sheetIndex = 0; sheetIndex < worksheets.getCount(); sheetIndex++) {
                    Worksheet worksheet = worksheets.get(sheetIndex);
                    String sheetName = worksheet.getName();

                    log.info("\n=== 处理工作表: " + sheetName + " ===");

                    // 1. 获取嵌入图片（DISPIMG）——传入 byte[]
                    List<ExcelImageInfo> embeddedImages = getAllEmbeddedImages(workbook, worksheet, sheetName, excelBytes);
                    log.info("找到 " + embeddedImages.size() + " 个嵌入图片");
                    allImages.addAll(embeddedImages);

                    // 2. 获取浮动图片（Aspose 直接支持）
                    List<ExcelImageInfo> floatingImages = getAllFloatingImages(worksheet, sheetName);
                    log.info("找到 " + floatingImages.size() + " 个浮动图片");
                    allImages.addAll(floatingImages);
                }

                detectDuplicateImages(allImages, contentHashMap);

                log.info("\n=== 图片统计 ===");
                log.info("总图片数量: " + allImages.size());
                log.info("嵌入图片: " + allImages.stream().filter(img -> "embedded".equals(img.getType())).count());
                log.info("浮动图片: " + allImages.stream().filter(img -> "floating".equals(img.getType())).count());

            } catch (Exception e) {
                e.printStackTrace();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return allImages;
    }

    /**
     * 获取工作表中所有嵌入图片（DISPIMG）
     */
    private static List<ExcelImageInfo> getAllEmbeddedImages(Workbook workbook, Worksheet worksheet,
                                                                String sheetName, byte[] excelBytes) {
        List<ExcelImageInfo> embeddedImages = new ArrayList<>();
        Map<String, byte[]> imageCache = new HashMap<>(); // 缓存已提取的图片

        try {
            Cells cells = worksheet.getCells();
            int maxRow = cells.getMaxDataRow();
            int maxCol = cells.getMaxDataColumn();

            log.info("扫描范围: 行[0-" + maxRow + "], 列[0-" + maxCol + "]");

            int foundCount = 0;

            // 遍历所有单元格
            for (int row = 0; row <= maxRow; row++) {
                for (int col = 0; col <= maxCol; col++) {
                    Cell cell = cells.get(row, col);
                    String cellValue = cell.getStringValue();

                    if (cellValue != null && !cellValue.isEmpty()) {
                        String imageId = parseDispImgId(cellValue);
                        if (imageId != null) {
                            foundCount++;
                            log.info("发现DISPIMG: 行" + (row + 1) + ", 列" + (col + 1) + ", ID=" + imageId);

                            // 提取图片数据
                            byte[] imageData;
                            if (imageCache.containsKey(imageId)) {
                                imageData = imageCache.get(imageId);
                                log.info("  使用缓存图片: " + imageId);
                            } else {
                                imageData = extractImageFromXlsx(excelBytes, imageId);
                                if (imageData != null) {
                                    imageCache.put(imageId, imageData);
                                }
                            }

                            if (imageData != null) {
                                // 检测图片类型
                                String mimeType = detectMimeType(imageData);

                                ExcelImageInfo imageInfo = new ExcelImageInfo(
                                        imageData,
                                        "embedded",
                                        row,
                                        col,
                                        imageId,
                                        row,  // 嵌入图片通常只占一个单元格
                                        col,
                                        sheetName,
                                        mimeType,
                                        foundCount,
                                        false  // 临时标记，后面会更新
                                );

                                embeddedImages.add(imageInfo);
                                log.info("  成功提取嵌入图片: " + imageId + ", 大小: " + imageData.length + " bytes");
                            } else {
                                log.info("  提取图片失败: " + imageId);
                            }
                        }
                    }
                }
            }

            log.info("共发现 " + foundCount + " 个DISPIMG函数");

        } catch (Exception e) {
            log.error("获取嵌入图片时出错: " + e.getMessage());
            e.printStackTrace();
        }

        return embeddedImages;
    }

    /**
     * 获取工作表中所有浮动图片
     */
    private static List<ExcelImageInfo> getAllFloatingImages(Worksheet worksheet, String sheetName) {
        List<ExcelImageInfo> floatingImages = new ArrayList<>();

        try {
            PictureCollection pictures = worksheet.getPictures();
            int pictureCount = pictures.getCount();

            log.info("工作表共有 " + pictureCount + " 个浮动图片");

            for (int i = 0; i < pictureCount; i++) {
                Picture pic = pictures.get(i);

                // 获取位置信息
                int upperLeftRow = pic.getUpperLeftRow();
                int upperLeftCol = pic.getUpperLeftColumn();
                int lowerRightRow = pic.getLowerRightRow();
                int lowerRightCol = pic.getLowerRightColumn();

                // 获取图片数据
                byte[] data = pic.getData();

                // 获取图片名称
                String name = pic.getName();
                if (name == null || name.isEmpty()) {
                    name = "floating_image_" + (i + 1);
                }

                // 检测图片类型
                String mimeType = detectMimeType(data);

                log.info(String.format("浮动图片[%d]: 名称=%s, 位置=[%d行%d列]-[%d行%d列], 大小=%d bytes",
                        i + 1, name, upperLeftRow + 1, upperLeftCol + 1,
                        lowerRightRow + 1, lowerRightCol + 1, data.length));

                ExcelImageInfo imageInfo = new ExcelImageInfo(
                        data,
                        "floating",
                        upperLeftRow,
                        upperLeftCol,
                        name,
                        lowerRightRow,
                        lowerRightCol,
                        sheetName,
                        mimeType,
                        i + 1,
                        false  // 临时标记
                );

                floatingImages.add(imageInfo);
            }

        } catch (Exception e) {
            log.error("获取浮动图片时出错: " + e.getMessage());
            e.printStackTrace();
        }

        return floatingImages;
    }

    /**
     * 检测图片的MIME类型
     */
    private static String detectMimeType(byte[] data) {
        if (data == null || data.length < 4) {
            return "unknown";
        }

        // 检查PNG
        if (data[0] == (byte) 0x89 && data[1] == (byte) 0x50 &&
                data[2] == (byte) 0x4E && data[3] == (byte) 0x47) {
            return "image/png";
        }

        // 检查JPEG
        if (data[0] == (byte) 0xFF && data[1] == (byte) 0xD8) {
            return "image/jpeg";
        }

        // 检查GIF
        if (data[0] == (byte) 0x47 && data[1] == (byte) 0x49 &&
                data[2] == (byte) 0x46 && data[3] == (byte) 0x38) {
            return "image/gif";
        }

        // 检查BMP
        if (data[0] == (byte) 0x42 && data[1] == (byte) 0x4D) {
            return "image/bmp";
        }

        return "application/octet-stream";
    }

    /**
     * 检测重复图片
     */
    private static void detectDuplicateImages(List<ExcelImageInfo> allImages,
                                              Map<String, Integer> contentHashMap) {
        for (ExcelImageInfo image : allImages) {
            if (image.getData() != null) {
                String hash = calculateMD5(image.getData());

                if (contentHashMap.containsKey(hash)) {
                    // 标记为重复图片
                    log.info("发现重复图片: " + image.getName() +
                            " 与图片 " + contentHashMap.get(hash) + " 内容相同");
                } else {
                    contentHashMap.put(hash, image.getIndex());
                }
            }
        }
    }

    /**
     * 计算MD5哈希
     */
    private static String calculateMD5(byte[] data) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            return "error";
        }
    }

    /**
     * 解析 DISPIMG 函数，提取图片ID
     */
    public static String parseDispImgId(String cellValue) {
        if (cellValue == null || cellValue.isEmpty()) {
            return null;
        }
        Matcher matcher = DISPIMG_PATTERN.matcher(cellValue);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    /**
     * 从xlsx文件中提取指定ID的内嵌图片
     */
    public static byte[] extractImageFromXlsx(byte[] excelBytes, String imageId) throws Exception {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(excelBytes);
             ZipInputStream zis = new ZipInputStream(bais)) {

            Map<String, String> imageIdToRid = parseCellImages(excelBytes); // 需重载 parseCellImages 接收 ZipInputStream
            if (imageIdToRid.isEmpty()) {
                log.info("未找到 cellimages.xml 或无映射");
                return null;
            }

            String rId = imageIdToRid.get(imageId);
            if (rId == null) {
                log.info("在 cellimages.xml 中未找到图片ID: " + imageId);
                return null;
            }

            // 重新创建 ZipInputStream（因为上面已读完）
            try (ByteArrayInputStream bais2 = new ByteArrayInputStream(excelBytes);
                 ZipInputStream zis2 = new ZipInputStream(bais2)) {
                Map<String, String> ridToTarget = parseCellImagesRels(excelBytes);
                String imagePath = ridToTarget.get(rId);
                if (imagePath == null) {
                    log.info("在 cellimages.xml.rels 中未找到关系ID: " + rId);
                    return null;
                }

                String fullImagePath = "xl/" + imagePath;

                // 再次遍历 ZIP 查找图片
                ZipEntry entry;
                while ((entry = zis2.getNextEntry()) != null) {
                    if (entry.getName().equals(fullImagePath)) {
                        return zis2.readAllBytes();
                    }
                    zis2.closeEntry();
                }
            }
        }
        return null;
    }

    private static Map<String, String> parseCellImages(byte[] excelBytes) throws Exception {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(excelBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("xl/cellimages.xml".equals(entry.getName())) {
                    // 读取整个 entry 内容到内存
                    byte[] content = zis.readAllBytes();
                    zis.closeEntry(); // 关闭当前 entry

                    // 使用独立的 ByteArrayInputStream 解析 XML
                    try (ByteArrayInputStream xmlStream = new ByteArrayInputStream(content)) {
                        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                        factory.setNamespaceAware(true);
                        DocumentBuilder builder = factory.newDocumentBuilder();
                        Document doc = builder.parse(xmlStream); // 不会影响外层 ZipInputStream

                        NodeList cellImages = doc.getElementsByTagName("etc:cellImage");
                        if (cellImages.getLength() == 0) {
                            cellImages = doc.getElementsByTagNameNS("*", "cellImage");
                        }

                        Map<String, String> result = new HashMap<>();
                        for (int i = 0; i < cellImages.getLength(); i++) {
                            Element cellImage = (Element) cellImages.item(i);
                            NodeList pics = cellImage.getElementsByTagNameNS("*", "pic");
                            if (pics.getLength() == 0) {
                                continue;
                            }
                            Element pic = (Element) pics.item(0);
                            NodeList cNvPrs = pic.getElementsByTagNameNS("*", "cNvPr");
                            if (cNvPrs.getLength() == 0) {
                                continue;
                            }
                            Element cNvPr = (Element) cNvPrs.item(0);
                            String name = cNvPr.getAttribute("name");

                            NodeList blips = pic.getElementsByTagNameNS("*", "blip");
                            if (blips.getLength() == 0) {
                                continue;
                            }
                            Element blip = (Element) blips.item(0);
                            String rId = blip.getAttribute("r:embed");
                            if (rId.isEmpty()) {
                                rId = blip.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "embed");
                            }
                            if (!name.isEmpty() && !rId.isEmpty()) {
                                result.put(name, rId);
                            }
                        }
                        return result;
                    }
                } else {
                    zis.closeEntry(); // 跳过其他 entry
                }
            }
        }
        return new HashMap<>();
    }

    private static Map<String, String> parseCellImagesRels(byte[] excelBytes) throws Exception {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(excelBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("xl/_rels/cellimages.xml.rels".equals(entry.getName())) {
                    byte[] content = zis.readAllBytes();
                    zis.closeEntry();

                    try (ByteArrayInputStream xmlStream = new ByteArrayInputStream(content)) {
                        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                        DocumentBuilder builder = factory.newDocumentBuilder();
                        Document doc = builder.parse(xmlStream);

                        NodeList relationships = doc.getElementsByTagName("Relationship");
                        Map<String, String> result = new HashMap<>();
                        for (int i = 0; i < relationships.getLength(); i++) {
                            Element rel = (Element) relationships.item(i);
                            String id = rel.getAttribute("Id");
                            String target = rel.getAttribute("Target");
                            if (!id.isEmpty() && !target.isEmpty()) {
                                result.put(id, target);
                            }
                        }
                        return result;
                    }
                } else {
                    zis.closeEntry();
                }
            }
        }
        return new HashMap<>();
    }
}
