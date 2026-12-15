package com.huake.erp.business.service.printutils;

import com.aspose.cells.Cell;
import com.aspose.cells.License;
import com.aspose.cells.Picture;
import com.aspose.cells.PictureCollection;
import com.aspose.cells.Workbook;
import com.aspose.cells.Worksheet;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Excel 图片读取工具类
 * 支持读取:
 * 1. WPS DISPIMG 内嵌图片（单元格公式嵌入）
 * 2. 浮动图片（普通插入的图片）
 *
 * @author wangkai
 */
public class ReadExcelImageUtil {

    /**
     * DISPIMG 函数正则表达式，匹配格式: =DISPIMG("ID_xxx",1)
     */
    private static final Pattern DISPIMG_PATTERN = Pattern.compile("=DISPIMG\\(\"([^\\\"]+)\"[^)]*\\)");

    /**
     * 读取指定单元格的所有图片（内嵌图片 + 浮动图片）
     *
     * @param xlsxPath Excel文件路径
     * @param row      行号（0-based）
     * @param col      列号（0-based）
     * @return 图片信息列表
     */
    public static List<ImageInfo> readAllImages(String xlsxPath, int row, int col) {
        List<ImageInfo> images = new ArrayList<>();

        try {
            initLicense();
            Workbook workbook = new Workbook(xlsxPath);
            Worksheet worksheet = workbook.getWorksheets().get(0);

            // 1. 尝试读取内嵌图片 (DISPIMG)
            Cell cell = worksheet.getCells().get(row, col);
            String cellValue = cell.getStringValue();
            System.out.println("单元格[" + row + "," + col + "]内容: " + cellValue);

            String imageId = parseDispImgId(cellValue);
            if (imageId != null) {
                System.out.println("检测到 DISPIMG 内嵌图片, ID: " + imageId);
                byte[] embeddedData = extractImageFromXlsx(xlsxPath, imageId);
                if (embeddedData != null) {
                    images.add(new ImageInfo(embeddedData, "embedded", row, col, imageId));
                }
            }

            // 2. 尝试读取浮动图片
            List<ImageInfo> floatingImages = readFloatingImages(worksheet, row, col);
            images.addAll(floatingImages);

        } catch (Exception e) {
            e.printStackTrace();
        }

        return images;
    }

    /**
     * 读取工作表中位于指定单元格位置的浮动图片
     *
     * @param worksheet 工作表
     * @param row       行号（0-based）
     * @param col       列号（0-based）
     * @return 浮动图片列表
     */
    public static List<ImageInfo> readFloatingImages(Worksheet worksheet, int row, int col) {
        List<ImageInfo> images = new ArrayList<>();

        try {
            PictureCollection pictures = worksheet.getPictures();
            System.out.println("工作表中共有 " + pictures.getCount() + " 个浮动图片");

            for (int i = 0; i < pictures.getCount(); i++) {
                Picture pic = pictures.get(i);

                // 检查图片是否覆盖指定单元格
                int picUpperLeftRow = pic.getUpperLeftRow();
                int picUpperLeftCol = pic.getUpperLeftColumn();
                int picLowerRightRow = pic.getLowerRightRow();
                int picLowerRightCol = pic.getLowerRightColumn();

                System.out.println(String.format("图片[%d]: 位置[%d,%d]-[%d,%d]",
                        i, picUpperLeftRow, picUpperLeftCol, picLowerRightRow, picLowerRightCol));

                // 判断指定单元格是否在图片覆盖范围内
                if (row >= picUpperLeftRow && row <= picLowerRightRow &&
                        col >= picUpperLeftCol && col <= picLowerRightCol) {

                    byte[] data = pic.getData();
                    String name = pic.getName();
                    if (name == null || name.isEmpty()) {
                        name = "floating_image_" + i;
                    }

                    System.out.println("找到覆盖单元格的浮动图片: " + name);
                    images.add(new ImageInfo(data, "floating", picUpperLeftRow, picUpperLeftCol, name));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return images;
    }

    /**
     * 读取工作表中的所有浮动图片
     *
     * @param xlsxPath Excel文件路径
     * @return 所有浮动图片列表
     */
    public static List<ImageInfo> readAllFloatingImages(String xlsxPath) {
        List<ImageInfo> images = new ArrayList<>();

        try {
            initLicense();
            Workbook workbook = new Workbook(xlsxPath);
            Worksheet worksheet = workbook.getWorksheets().get(0);

            PictureCollection pictures = worksheet.getPictures();
            System.out.println("工作表中共有 " + pictures.getCount() + " 个浮动图片");

            for (int i = 0; i < pictures.getCount(); i++) {
                Picture pic = pictures.get(i);
                byte[] data = pic.getData();
                String name = pic.getName();
                if (name == null || name.isEmpty()) {
                    name = "floating_image_" + i;
                }

                int picRow = pic.getUpperLeftRow();
                int picCol = pic.getUpperLeftColumn();

                System.out.println(String.format("图片[%d]: %s, 位置[%d,%d], 大小: %d bytes",
                        i, name, picRow, picCol, data.length));

                images.add(new ImageInfo(data, "floating", picRow, picCol, name));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return images;
    }

    /**
     * 读取指定单元格的内嵌图片 (DISPIMG)
     *
     * @param xlsxPath Excel文件路径
     * @param row      行号（0-based）
     * @param col      列号（0-based）
     * @return 图片字节数组，如果没有图片则返回null
     */
    public static byte[] readEmbeddedImage(String xlsxPath, int row, int col) {
        try {
            initLicense();
            Workbook workbook = new Workbook(xlsxPath);
            Worksheet worksheet = workbook.getWorksheets().get(0);
            Cell cell = worksheet.getCells().get(row, col);
            String cellValue = cell.getStringValue();

            System.out.println("单元格内容: " + cellValue);

            String imageId = parseDispImgId(cellValue);
            if (imageId == null) {
                System.out.println("单元格不包含 DISPIMG 函数");
                return null;
            }

            System.out.println("图片ID: " + imageId);
            return extractImageFromXlsx(xlsxPath, imageId);

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 读取指定单元格位置的浮动图片
     *
     * @param xlsxPath Excel文件路径
     * @param row      行号（0-based）
     * @param col      列号（0-based）
     * @return 第一个匹配的浮动图片数据，如果没有则返回null
     */
    public static byte[] readFloatingImage(String xlsxPath, int row, int col) {
        try {
            initLicense();
            Workbook workbook = new Workbook(xlsxPath);
            Worksheet worksheet = workbook.getWorksheets().get(0);

            List<ImageInfo> floatingImages = readFloatingImages(worksheet, row, col);
            if (!floatingImages.isEmpty()) {
                return floatingImages.get(0).getData();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 智能读取指定单元格的图片（优先内嵌图片，其次浮动图片）
     *
     * @param xlsxPath Excel文件路径
     * @param row      行号（0-based）
     * @param col      列号（0-based）
     * @return 图片字节数组，如果没有图片则返回null
     */
    public static byte[] readImage(String xlsxPath, int row, int col) {
        // 1. 优先尝试读取内嵌图片
        byte[] embeddedImage = readEmbeddedImage(xlsxPath, row, col);
        if (embeddedImage != null) {
            return embeddedImage;
        }

        // 2. 尝试读取浮动图片
        return readFloatingImage(xlsxPath, row, col);
    }

    /**
     * 初始化 Aspose License
     */
    private static void initLicense() {
        License license = new License();
        license.setLicense("F:\\workspace\\inner\\microservice\\Aspose.License.xml");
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
    public static byte[] extractImageFromXlsx(String xlsxPath, String imageId) throws Exception {
        try (ZipFile zipFile = new ZipFile(xlsxPath)) {
            Map<String, String> imageIdToRid = parseCellImages(zipFile);
            System.out.println("cellimages.xml 中的图片映射: " + imageIdToRid);

            String rId = imageIdToRid.get(imageId);
            if (rId == null) {
                System.out.println("在 cellimages.xml 中未找到图片ID: " + imageId);
                return null;
            }

            Map<String, String> ridToTarget = parseCellImagesRels(zipFile);
            System.out.println("cellimages.xml.rels 中的关系映射: " + ridToTarget);

            String imagePath = ridToTarget.get(rId);
            if (imagePath == null) {
                System.out.println("在 cellimages.xml.rels 中未找到关系ID: " + rId);
                return null;
            }

            String fullImagePath = "xl/" + imagePath;
            System.out.println("图片完整路径: " + fullImagePath);

            ZipEntry imageEntry = zipFile.getEntry(fullImagePath);
            if (imageEntry == null) {
                System.out.println("未找到图片文件: " + fullImagePath);
                return null;
            }

            try (InputStream is = zipFile.getInputStream(imageEntry)) {
                return is.readAllBytes();
            }
        }
    }

    /**
     * 解析 xl/cellimages.xml，获取图片ID与关系ID的映射
     */
    private static Map<String, String> parseCellImages(ZipFile zipFile) throws Exception {
        Map<String, String> result = new HashMap<>();

        ZipEntry entry = zipFile.getEntry("xl/cellimages.xml");
        if (entry == null) {
            System.out.println("未找到 xl/cellimages.xml");
            return result;
        }

        try (InputStream is = zipFile.getInputStream(entry)) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(is);

            NodeList cellImages = doc.getElementsByTagName("etc:cellImage");
            if (cellImages.getLength() == 0) {
                cellImages = doc.getElementsByTagNameNS("*", "cellImage");
            }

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
        }

        return result;
    }

    /**
     * 解析 xl/_rels/cellimages.xml.rels，获取关系ID与图片路径的映射
     */
    private static Map<String, String> parseCellImagesRels(ZipFile zipFile) throws Exception {
        Map<String, String> result = new HashMap<>();

        ZipEntry entry = zipFile.getEntry("xl/_rels/cellimages.xml.rels");
        if (entry == null) {
            System.out.println("未找到 xl/_rels/cellimages.xml.rels");
            return result;
        }

        try (InputStream is = zipFile.getInputStream(entry)) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(is);

            NodeList relationships = doc.getElementsByTagName("Relationship");
            for (int i = 0; i < relationships.getLength(); i++) {
                Element rel = (Element) relationships.item(i);
                String id = rel.getAttribute("Id");
                String target = rel.getAttribute("Target");
                if (!id.isEmpty() && !target.isEmpty()) {
                    result.put(id, target);
                }
            }
        }

        return result;
    }

    /**
     * 保存图片到文件
     */
    public static boolean saveImage(byte[] imageData, String outputPath) {
        if (imageData == null) {
            return false;
        }
        try (FileOutputStream fos = new FileOutputStream(outputPath)) {
            fos.write(imageData);
            System.out.println("图片已保存到: " + outputPath);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static void main(String[] args) {
        String xlsxPath = "C:\\Users\\Administrator\\Desktop\\test_images.xlsx";
        String outputDir = "C:\\Users\\Administrator\\Desktop\\";

        System.out.println("========== 开始读取 Excel 图片 ==========\n");

        // 1. 读取所有浮动图片
        System.out.println("--- 读取所有浮动图片 ---");
        List<ImageInfo> floatingImages = readAllFloatingImages(xlsxPath);
        for (int i = 0; i < floatingImages.size(); i++) {
            ImageInfo img = floatingImages.get(i);
            System.out.println(img);
            saveImage(img.getData(), outputDir + "floating_" + i + ".png");
        }

        System.out.println();

        // 2. 读取指定单元格(0,0)的所有图片
        System.out.println("--- 读取单元格[0,0]的所有图片 ---");
        List<ImageInfo> cellImages = readAllImages(xlsxPath, 0, 0);
        for (int i = 0; i < cellImages.size(); i++) {
            ImageInfo img = cellImages.get(i);
            System.out.println(img);
            saveImage(img.getData(), outputDir + "cell_0_0_" + i + ".png");
        }

        System.out.println();

        // 3. 智能读取单元格图片（优先内嵌，其次浮动）
        System.out.println("--- 智能读取单元格[0,0]图片 ---");
        byte[] imageData = readImage(xlsxPath, 0, 0);
        if (imageData != null) {
            System.out.println("成功读取图片，大小: " + imageData.length + " bytes");
            saveImage(imageData, outputDir + "smart_read.png");
        } else {
            System.out.println("未能读取到图片");
        }

        System.out.println("\n========== 读取完成 ==========");
    }

    /**
     * 图片信息封装类
     */
    public static class ImageInfo {
        private final byte[] data;
        private final String type;  // 图片类型: embedded(内嵌) 或 floating(浮动)
        private final int row;      // 所在行
        private final int col;      // 所在列
        private final String name;  // 图片名称

        public ImageInfo(byte[] data, String type, int row, int col, String name) {
            this.data = data;
            this.type = type;
            this.row = row;
            this.col = col;
            this.name = name;
        }

        public byte[] getData() {
            return data;
        }

        public String getType() {
            return type;
        }

        public int getRow() {
            return row;
        }

        public int getCol() {
            return col;
        }

        public String getName() {
            return name;
        }

        @Override
        public String toString() {
            return String.format("ImageInfo{type='%s', row=%d, col=%d, name='%s', size=%d bytes}",
                    type, row, col, name, data != null ? data.length : 0);
        }
    }
}

