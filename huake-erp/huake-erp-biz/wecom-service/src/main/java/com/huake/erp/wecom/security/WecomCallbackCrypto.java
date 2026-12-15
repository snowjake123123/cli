package com.huake.erp.wecom.security;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WecomErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

/**
 * 企业微信回调验签和AES-CBC报文解密。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
public final class WecomCallbackCrypto {

    /**
     * 企业微信回调协议使用32字节块的PKCS#7填充。
     */
    private static final int PKCS7_BLOCK_SIZE = 32;

    private WecomCallbackCrypto() {
    }

    /**
     * 按企微规则对Token、时间戳、随机串和密文排序后计算SHA-1签名。
     * 使用常量时间比较，避免签名比较本身泄露有效前缀。
     */
    public static boolean verifySignature(String token, String timestamp, String nonce,
                                          String encrypted, String signature) {
        try {
            String[] values = {token, timestamp, nonce, encrypted};
            Arrays.sort(values);
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(String.join("", values).getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(toHex(hash).getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 企业微信时间戳为秒级；拒绝超过窗口的报文以降低重放风险。
     */
    public static boolean isTimestampFresh(String timestamp, long maxSkewSeconds) {
        try {
            long eventSeconds = Long.parseLong(timestamp);
            return Math.abs(System.currentTimeMillis() / 1000L - eventSeconds) <= maxSkewSeconds;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * 解密企微回调密文，并验证明文尾部携带的receiveid归属。
     * 企微回调使用EncodingAESKey派生的AES-CBC密钥，与本系统静态密钥加密无关。
     */
    public static String decrypt(String encrypted, String encodingAesKey, String expectedReceiveId) {
        try {
            String normalizedAesKey = encodingAesKey == null ? null : encodingAesKey.trim();
            String normalizedExpectedReceiveId = expectedReceiveId == null
                    ? null : expectedReceiveId.trim();
            if (normalizedExpectedReceiveId == null || normalizedExpectedReceiveId.isBlank()) {
                throw new ServiceException(WecomErrorCode.CALLBACK_DECRYPT_FAILED);
            }
            byte[] aesKey = Base64.getDecoder().decode(normalizedAesKey + "=");
            Cipher cipher = Cipher.getInstance("AES/CBC/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, "AES"),
                    new IvParameterSpec(Arrays.copyOf(aesKey, 16)));
            byte[] paddedPlain = cipher.doFinal(Base64.getDecoder().decode(encrypted));
            byte[] plain = removePkcs7Padding(paddedPlain);
            if (plain.length < 20) {
                throw new ServiceException(WecomErrorCode.CALLBACK_DECRYPT_FAILED);
            }
            ByteBuffer buffer = ByteBuffer.wrap(plain, 16, 4);
            int messageLength = buffer.getInt();
            if (messageLength < 0 || 20 + messageLength > plain.length) {
                throw new ServiceException(WecomErrorCode.CALLBACK_DECRYPT_FAILED);
            }
            String message = new String(plain, 20, messageLength, StandardCharsets.UTF_8);
            String receiveId = new String(plain, 20 + messageLength,
                    plain.length - 20 - messageLength,
                    StandardCharsets.UTF_8);
            if (!normalizedExpectedReceiveId.equals(receiveId)) {
                log.error("企微回调消息接收者ID不匹配，expectedReceiveId={}, actualReceiveId={}",
                        mask(normalizedExpectedReceiveId), mask(receiveId));
                throw new ServiceException(WecomErrorCode.CALLBACK_DECRYPT_FAILED);
            }
            return message;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException(WecomErrorCode.CALLBACK_DECRYPT_FAILED, e);
        }
    }

    /**
     * 按企业微信协议移除32字节块的PKCS#7填充。
     */
    private static byte[] removePkcs7Padding(byte[] paddedPlain) {
        if (paddedPlain == null || paddedPlain.length == 0) {
            throw new ServiceException(WecomErrorCode.CALLBACK_DECRYPT_FAILED);
        }
        int paddingLength = paddedPlain[paddedPlain.length - 1] & 0xff;
        if (paddingLength < 1 || paddingLength > PKCS7_BLOCK_SIZE
                || paddingLength > paddedPlain.length) {
            throw new ServiceException(WecomErrorCode.CALLBACK_DECRYPT_FAILED);
        }
        int contentLength = paddedPlain.length - paddingLength;
        for (int index = contentLength; index < paddedPlain.length; index++) {
            if ((paddedPlain[index] & 0xff) != paddingLength) {
                throw new ServiceException(WecomErrorCode.CALLBACK_DECRYPT_FAILED);
            }
        }
        return Arrays.copyOf(paddedPlain, contentLength);
    }

    /**
     * 脱敏输出企业微信CorpID/SuiteID，避免完整标识进入日志。
     */
    private static String mask(String value) {
        if (value == null || value.length() < 5) {
            return "***";
        }
        return value.substring(0, 2) + "***" + value.substring(value.length() - 2);
    }

    /**
     * 安全解析回调XML的单个文本节点，显式禁用外部实体以防XXE。
     */
    public static String readXmlText(String xml, String tagName) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            NodeList nodes = document.getElementsByTagName(tagName);
            return nodes.getLength() == 0 ? null : nodes.item(0).getTextContent();
        } catch (Exception e) {
            throw new ServiceException(WecomErrorCode.CALLBACK_XML_INVALID, e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(String.format("%02x", value));
        }
        return builder.toString();
    }
}
