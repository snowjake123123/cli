package com.huake.erp.mail.util;


import com.sun.mail.iap.Response;
import com.sun.mail.imap.IMAPFolder;
import lombok.extern.slf4j.Slf4j;

import javax.mail.Message;
import javax.mail.MessagingException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;


/**
 * 文件夹uid工具类
 *
 * @author xiaokang
 * @since 2025-08-27
 */
@Slf4j
public class MailFolderUidUtil {

    private static final String IMAP_DATE_PATTERN = "dd-MMM-yyyy";

    private static final Locale IMAP_DATE_LOCALE = Locale.ENGLISH;


    /**
     * 批量获取指定文件夹的全部 UID
     *
     * @param folder    已打开的 IMAPFolder
     * @param batchSize 每次拉取的 UID 范围大小（建议 5000-10000）
     * @return Set<Long> 文件夹下的所有 UID
     */
    public static Set<Long> searchAllUid(IMAPFolder folder, int batchSize) throws Exception {
        if (folder == null || !folder.isOpen()) {
            throw new IllegalArgumentException("IMAPFolder 未打开");
        }
        Set<Long> allUids = new HashSet<>();
        // 文件夹里总共有多少封邮件
        int messageCount = folder.getMessageCount();
        if (messageCount == 0) {
            return allUids;
        }

        // 使用 doCommand 直接执行 IMAP 命令
        folder.doCommand(protocol -> {
            long start = 1;
            while (start <= messageCount) {
                long end = Math.min(start + batchSize - 1, messageCount);
                String command = String.format("UID SEARCH %d:%d", start, end);

                Response[] responses = protocol.command(command, null);
                for (Response r : responses) {
                    if (r.isOK() || r.isNO() || r.isBAD()) {
                        continue;
                    }

                    String line = r.toString();
                    if (line.startsWith("* SEARCH")) {
                        String[] parts = line.split(" ");
                        for (int i = 2; i < parts.length; i++) {
                            try {
                                allUids.add(Long.parseLong(parts[i]));
                            } catch (NumberFormatException ignore) {
                            }
                        }
                    }
                }
                start = end + 1;
            }
            return null;
        });
        return allUids;
    }

    /**
     * 获取指定文件夹中 lastSyncUid 之后的所有 UID
     *
     * @param folder      已打开的 IMAPFolder
     * @param lastSyncUid 上一次同步的最后 UID
     * @return Set<Long> 大于 lastSyncUid 的 UID 集合
     */
    public static Set<Long> searchUidSinceLastSyncUid(IMAPFolder folder, long lastSyncUid) {
        if (folder == null || !folder.isOpen()) {
            throw new IllegalArgumentException("IMAPFolder 未打开");
        }
        Set<Long> uids = new HashSet<>();
        try {
            // 文件夹里总共有多少封邮件
            int messageCount = folder.getMessageCount();
            if (messageCount == 0) {
                return uids;
            }

            // 使用 doCommand 执行 UID SEARCH
            folder.doCommand(protocol -> {
                // IMAP 命令：UID SEARCH {lastSyncUid+1}:*
                String command = String.format("UID SEARCH %d:*", lastSyncUid + 1);
                Response[] responses = protocol.command(command, null);
                for (Response r : responses) {
                    if (r.isOK() || r.isNO() || r.isBAD()) {
                        continue;
                    }
                    String line = r.toString();
                    if (line.startsWith("* SEARCH")) {
                        String[] parts = line.split(" ");
                        for (int i = 2; i < parts.length; i++) {
                            try {
                                uids.add(Long.parseLong(parts[i]));
                            } catch (NumberFormatException ignore) {
                            }
                        }
                    }
                }
                return null;
            });
        } catch (MessagingException e) {
            log.error("获取指定文件夹中 lastSyncUid 之后的所有 UID 失败", e);
        }
        return uids;
    }


    /**
     * 获取指定文件夹中 lastSyncDate 之后的所有 UID
     * 自动适配服务器是否支持 UID SEARCH SINCE
     *
     * @param folder       已打开的 IMAPFolder
     * @param lastSyncDate 上一次同步时间
     * @return Set<Long> 大于 lastSyncDate 的 UID 集合
     */
    public static Set<Long> searchUidSinceLastSyncTime(IMAPFolder folder, Date lastSyncDate) {
        if (folder == null || !folder.isOpen()) {
            throw new IllegalArgumentException("IMAPFolder 未打开");
        }
        Set<Long> uids = new HashSet<>();
        try {
            if (folder.getMessageCount() == 0) {
                return uids;
            }

            // 格式化日期为 IMAP 格式 (dd-MMM-yyyy)，如 01-Sep-2025
            String dateStr = new SimpleDateFormat(IMAP_DATE_PATTERN, IMAP_DATE_LOCALE).format(lastSyncDate);

            folder.doCommand(protocol -> {
                String command = String.format("UID SEARCH SINCE %s", dateStr);
                Response[] responses = protocol.command(command, null);

                boolean badCommand = false;
                for (Response r : responses) {
                    if (r.isBAD()) {
                        badCommand = true; // 服务器不支持 UID SEARCH SINCE
                        break;
                    }
                    if (r.toString().startsWith("* SEARCH")) {
                        String[] parts = r.toString().split(" ");
                        for (int i = 2; i < parts.length; i++) {
                            try {
                                uids.add(Long.parseLong(parts[i]));
                            } catch (NumberFormatException ignore) {
                                log.error("UID SEARCH SINCE 命令失败", ignore);
                            }
                        }
                    }
                }

                // 如果命令 BAD，降级为 SEARCH SINCE（返回 message sequence number）
                if (badCommand) {
                    String fallback = String.format("SEARCH SINCE %s", dateStr);
                    Response[] fbResponses = protocol.command(fallback, null);
                    for (Response r : fbResponses) {
                        if (r.toString().startsWith("* SEARCH")) {
                            String[] parts = r.toString().split(" ");
                            for (int i = 2; i < parts.length; i++) {
                                try {
                                    int msgSeq = Integer.parseInt(parts[i]);
                                    Message msg = folder.getMessage(msgSeq);
                                    long uid = folder.getUID(msg);
                                    uids.add(uid);
                                } catch (Exception ignore) {
                                }
                            }
                        }
                    }
                }

                return null;
            });
        } catch (MessagingException e) {
            log.error("获取指定文件夹中 lastSyncDate 之后的所有 UID 失败", e);
        }
        return uids;
    }


}

