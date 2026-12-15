package com.huake.erp.mail.util;


import lombok.Getter;
import lombok.Setter;

import javax.mail.Address;
import javax.mail.MessagingException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import java.util.ArrayList;
import java.util.List;

/**
 * 邮箱群组解析器
 *
 * @author xiaokang
 * @since 2025-08-19
 */
public class EmailGroupParser {

    /**
     * 解析邮件的发送者信息（支持群组）
     *
     * @param msg MimeMessage对象
     * @return 发送者信息封装类
     * @throws MessagingException 邮件处理异常
     */
    public static SenderInfo parseSender(MimeMessage msg) throws MessagingException {
        SenderInfo senderInfo = new SenderInfo();

        // 获取发件人地址数组
        Address[] fromAddresses = msg.getFrom();
        if (fromAddresses == null || fromAddresses.length == 0) {
            return senderInfo; // 无发件人信息
        }

        // 处理第一个发件人地址（通常邮件只有一个发件人）
        Address fromAddress = fromAddresses[0];
        if (fromAddress instanceof InternetAddress internetAddress) {

            // 解析发送名（个人/群组显示名称）
            String personalName = decodePersonalName(internetAddress.getPersonal());
            senderInfo.setSenderName(personalName);

            // 解析发送账号（邮箱地址）
            senderInfo.setSenderAccount(internetAddress.getAddress());

            // 处理群组邮件
            if (internetAddress.isGroup()) {
                senderInfo.setGroup(true);
                // 解析群组成员
                List<MemberInfo> members = parseGroupMembers(internetAddress.getGroup(true));
                senderInfo.setGroupMembers(members);
            }
        }

        return senderInfo;
    }

    /**
     * 解析群组的成员列表
     *
     * @param groupMembers 群组地址数组
     * @return 成员信息列表
     */
    private static List<MemberInfo> parseGroupMembers(Address[] groupMembers) {
        List<MemberInfo> members = new ArrayList<>();
        if (groupMembers == null) {
            return members;
        }

        for (Address member : groupMembers) {
            if (member instanceof InternetAddress memberAddr) {
                MemberInfo memberInfo = new MemberInfo();
                memberInfo.setMemberName(decodePersonalName(memberAddr.getPersonal()));
                memberInfo.setMemberAccount(memberAddr.getAddress());
                members.add(memberInfo);
            }
        }
        return members;
    }

    /**
     * 解码邮件中的个人名称（处理MIME编码的特殊字符，如中文）
     *
     * @param personal 原始名称
     * @return 解码后的名称
     */
    private static String decodePersonalName(String personal) {
        if (personal == null) {
            return "";
        }
        try {
            // 处理MIME编码的字符串（如=?UTF-8?B?5Lqe6LWi5pyN?= 格式）
            return javax.mail.internet.MimeUtility.decodeText(personal);
        } catch (Exception e) {
            // 解码失败时返回原始字符串
            return personal;
        }
    }

    /**
     * 发送者信息封装类
     */
    @Getter
    @Setter
    public static class SenderInfo {
        private String senderName;      // 发送者名称（个人名或群组名）
        private String senderAccount;   // 发送者账号（邮箱地址）
        private boolean isGroup;        // 是否为群组
        private List<MemberInfo> groupMembers; // 群组成员列表（仅当isGroup为true时有效）

    }

    /**
     * 群组成员信息封装类
     */
    @Getter
    @Setter
    public static class MemberInfo {
        private String memberName;      // 成员名称
        private String memberAccount;   // 成员账号（邮箱地址）
    }
}

