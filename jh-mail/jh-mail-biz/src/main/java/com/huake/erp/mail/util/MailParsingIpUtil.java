package com.huake.erp.mail.util;

import cn.hutool.core.net.Ipv4Util;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ArrayUtil;
import com.huake.erp.common.tools.util.IpAddressUtils;
import lombok.extern.slf4j.Slf4j;

import javax.mail.Header;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.util.Enumeration;

/**
 * 解析邮箱服务器返回的邮件
 *
 * @author xiaokang
 * @since 2023-02-02
 */
@Slf4j
public final class MailParsingIpUtil {

    private static final String LOCAL_IP = Ipv4Util.LOCAL_IP;
    private static final String LOCALHOST = "localhost";


    /**
     * 获取发件IP
     *
     * @param msg 邮件信息
     * @return ip
     */
    public static String getIpAddress(MimeMessage msg) throws MessagingException {
        String strIp = "";
        String received;
        int index;
        int ipArrLength;
        String[] tempIpArr;
        String[] ipArrs = msg.getHeader("X-Originating-IP");
        if (ArrayUtil.isNotEmpty(ipArrs)) {
            tempIpArr = ipArrs;
            ipArrLength = ipArrs.length;

            for (index = 0; index < ipArrLength; ++index) {
                received = tempIpArr[index];
                if (CharSequenceUtil.isNotEmpty(received) && !received.contains(LOCAL_IP)
                        && !received.contains(LOCALHOST)) {
                    strIp = received;
                }
            }
        }

        if (CharSequenceUtil.isEmpty(strIp) || !IpAddressUtils.isValidV4Address(strIp)) {
            ipArrs = msg.getHeader("X-SENDER-IP");
            if (ArrayUtil.isNotEmpty(ipArrs)) {
                tempIpArr = ipArrs;
                ipArrLength = ipArrs.length;

                for (index = 0; index < ipArrLength; ++index) {
                    received = tempIpArr[index];
                    if (CharSequenceUtil.isNotEmpty(received) && !received.contains(LOCAL_IP)
                            && !received.contains(LOCALHOST)) {
                        strIp = received;
                    }
                }
            }
        }
        if (CharSequenceUtil.isEmpty(strIp) || !IpAddressUtils.isValidV4Address(strIp)) {
            strIp = getIpFromReceived(msg);
        }
        if (CharSequenceUtil.isEmpty(strIp) || !IpAddressUtils.isValidV4Address(strIp)) {
            ipArrs = msg.getHeader("Received");
            if (ArrayUtil.isNotEmpty(ipArrs)) {
                tempIpArr = ipArrs;
                ipArrLength = ipArrs.length;

                for (index = 0; index < ipArrLength; ++index) {
                    received = tempIpArr[index];
                    if (received.contains("[")) {
                        int intnum1 = received.indexOf("[");
                        if (received.contains("]")) {
                            int intnum2 = received.indexOf("]");
                            strIp = received.substring(intnum1 + 1, intnum2);
                        } else {
                            strIp = "";
                        }
                    } else {
                        strIp = "";
                    }

                    if (strIp.contains(LOCAL_IP) || strIp.contains(LOCALHOST)) {
                        strIp = "";
                    }
                    if (!strIp.isEmpty()) {
                        break;
                    }
                }
            }
        }

        if (CharSequenceUtil.isNotEmpty(strIp) && strIp.contains("/")) {
            strIp = strIp.substring(0, strIp.indexOf("/"));
        }
        if (CharSequenceUtil.isEmpty(strIp) || !IpAddressUtils.isValidV4Address(strIp)) {
            strIp = getSendIpAddress(msg);
        }
        strIp = strIp.replace("[", "");
        strIp = strIp.replace("]", "");
        return strIp;
    }


    private static String getIpFromReceived(MimeMessage msg) throws MessagingException {
        String[] addressArr = msg.getHeader("Received");
        if (ArrayUtil.isEmpty(addressArr)) {
            return "";
        }
        for (String address : addressArr) {
            if (CharSequenceUtil.isBlank(address)) {
                continue;
            }
            if (address.contains("ip:")) {
                String[] split = address.split("ip:");
                String ip = split[1];
                if (CharSequenceUtil.isNotBlank(ip)) {
                    String[] split1 = ip.split("          ");
                    if (ArrayUtil.isNotEmpty(split1) && (split1[0].endsWith(")"))) {
                        return split1[0].substring(0, split1[0].length() - 1);
                    }
                }
            }
        }
        return "";
    }

    private static String getSendIpAddress(MimeMessage msg) throws MessagingException {
        Enumeration<Header> allHeaders = msg.getAllHeaders();
        while (allHeaders.hasMoreElements()) {
            Header header = allHeaders.nextElement();
            if (header.getName().equalsIgnoreCase("X-Originating-IP")) {
                return header.getValue();
            }
        }
        return "";
    }


    private MailParsingIpUtil() {
    }
}
