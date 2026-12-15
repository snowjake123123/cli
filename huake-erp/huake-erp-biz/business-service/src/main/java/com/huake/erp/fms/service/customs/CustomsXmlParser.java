package com.huake.erp.fms.service.customs;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FmsErrorCode;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 安全解析 RtxMessage 电子报关 XML。
 * 禁止 DTD、外部实体、XInclude 和外部 Schema，避免 XXE 与实体膨胀攻击。
 *
 * @author sunxk
 * @since 2026-09-07
 */
final class CustomsXmlParser {
    private static final int MAX_TEXT_LENGTH = 4_000;
    private static final String DATE_PATTERN = "yyyyMMdd";

    private CustomsXmlParser() {
    }

    static List<CustomsXmlDocument> parse(byte[] xmlBytes) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setEntityResolver((publicId, systemId) -> new InputSource(new ByteArrayInputStream(new byte[0])));
            Document document = builder.parse(new ByteArrayInputStream(xmlBytes));
            Element root = document.getDocumentElement();
            if (root == null || !"RtxMessage".equals(root.getNodeName())) {
                throw new ServiceException(FmsErrorCode.E70824);
            }
            NodeList decNodes = root.getElementsByTagName("Dec");
            List<CustomsXmlDocument> documents = new ArrayList<>(decNodes.getLength());
            for (int i = 0; i < decNodes.getLength(); i++) {
                try {
                    documents.add(parseDec((Element) decNodes.item(i)));
                } catch (Exception e) {
                    // 单张单据失败不影响同一文件内其余 Dec 的处理。
                    CustomsXmlDocument invalid = new CustomsXmlDocument();
                    invalid.setParseError(e.getMessage());
                    documents.add(invalid);
                }
            }
            return documents;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException(FmsErrorCode.E70824);
        }
    }

    private static CustomsXmlDocument parseDec(Element dec) throws ParseException {
        Element head = child(dec, "DecHead");
        if (head == null) {
            throw new IllegalArgumentException("DecHead missing");
        }
        CustomsXmlDocument result = new CustomsXmlDocument();
        result.setCustomsNo(required(text(head, "bgd_no"), "bgd_no"));
        result.setExportDate(parseDate(required(text(head, "lj_date"), "lj_date")));
        result.setContractNo(text(head, "ht_no"));
        String tradeType = text(head, "cj_type");
        result.setTradeType(tradeType == null ? text(head, "cl_type") : tradeType);
        result.setTradeMode(text(head, "my_type"));
        result.setTransportName(text(head, "traf_name"));
        result.setInspectionNo(text(head, "hgdjc_no"));
        result.setVerificationNo(text(head, "Hxd_no"));
        // 报文样例使用小写 yf_type；费用类型节点大小写并不完全统一，解析时兼容两种写法。
        result.setFreight(parseFee(head, "yf", new String[]{"yf_type", "Yf_type"}, "Yf_bz"));
        result.setInsurance(parseFee(head, "bf", new String[]{"Bf_type", "bf_type"}, "Bf_bz"));
        result.setOtherFee(parseFee(head, "zf", new String[]{"Zf_type", "zf_type"}, "Zf_bz"));
        NodeList itemNodes = dec.getElementsByTagName("DecList");
        if (itemNodes.getLength() == 0) {
            throw new IllegalArgumentException("DecList missing");
        }
        for (int i = 0; i < itemNodes.getLength(); i++) {
            result.getItems().add(parseItem((Element) itemNodes.item(i)));
        }
        return result;
    }

    private static CustomsXmlDocument.Fee parseFee(Element head, String nodeName, String[] typeNames, String currencyName) {
        CustomsXmlDocument.Fee fee = new CustomsXmlDocument.Fee();
        // 样例 XML 的费用、标志和币种均为 DecHead 的直接子节点。
        fee.setAmount(decimal(text(head, nodeName)));
        fee.setType(textAny(head, typeNames));
        fee.setCurrency(text(head, currencyName));
        return fee;
    }

    private static String textAny(Element parent, String[] childNames) {
        for (String childName : childNames) {
            String value = text(parent, childName);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static CustomsXmlDocument.Item parseItem(Element element) {
        CustomsXmlDocument.Item item = new CustomsXmlDocument.Item();
        item.setItemNo(required(text(element, "spxh"), "spxh"));
        item.setHsCode(text(element, "cmcode"));
        item.setProductName(text(element, "cm_name"));
        item.setCurrency(text(element, "Yb_bz"));
        item.setAmount(decimal(text(element, "yb_amt")));
        item.setDeclaredQuantity(decimal(text(element, "Cj_qnt")));
        item.setDeclaredUnit(text(element, "Cj_unit"));
        item.setFirstQuantity(decimal(text(element, "Fd_qnt")));
        item.setFirstUnit(text(element, "Fd_unit"));
        item.setSecondQuantity(decimal(text(element, "No2_Fd_qnt")));
        item.setSecondUnit(text(element, "No2_Fd_unit"));
        return item;
    }

    private static Element child(Element parent, String name) {
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE && name.equals(node.getNodeName())) {
                return (Element) node;
            }
        }
        return null;
    }

    private static String text(Element parent, String childName) {
        Element element = childName == null ? parent : child(parent, childName);
        if (element == null) {
            return null;
        }
        String value = element.getTextContent();
        if (value == null) {
            return null;
        }
        value = value.trim();
        if (value.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("XML node text too long");
        }
        return value.isEmpty() ? null : value;
    }

    private static String required(String value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " missing");
        }
        return value;
    }

    private static BigDecimal decimal(String value) {
        return value == null ? null : new BigDecimal(value.trim());
    }

    private static Date parseDate(String value) throws ParseException {
        SimpleDateFormat format = new SimpleDateFormat(DATE_PATTERN);
        format.setLenient(false);
        return format.parse(value);
    }
}
