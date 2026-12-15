package com.huake.erp.mail.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.mail.entity.MailAddressVerifyRecord;
import lombok.extern.slf4j.Slf4j;

import javax.naming.Context;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * 自建邮箱地址有效性校验器：语法校验 + MX 解析 + SMTP RCPT TO 探测。
 *
 * <p>校验流程（不依赖任何第三方校验页面）：
 * <ol>
 *   <li>语法校验：本地部分 + @ + 域名的正则校验；</li>
 *   <li>MX 查询：基于 JDK 自带 JNDI DNS Provider 查询域名 MX 记录（无 MX 时回退 A 记录），
 *       结果按域缓存 30 分钟；</li>
 *   <li>SMTP 探测：与优先级最高的 MX 服务器建立连接，走 EHLO / MAIL FROM / RCPT TO 会话，
 *       依据 RCPT TO 应答码判定（250 接受=有效，5xx 拒绝=无效，4xx=灰名单待确认），
 *       不发送 DATA、不投递任何邮件；</li>
 *   <li>catch-all 检测：对同一域名探测随机本地部分地址，若也被接受则该域为 catch-all，
 *       单个地址无法确认，结果按域缓存 6 小时。</li>
 * </ol>
 *
 * <p>结果映射：1=有效，0=无效，-1=待确认（灰名单 / catch-all / 连接失败等）。
 *
 * @author xiaokang
 * @since 2026-08-19
 */
@Slf4j
public final class MxSmtpEmailVerifier {

    private static final int SMTP_PORT = 25;
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 10000;
    private static final int MX_CACHE_MS = 30 * 60 * 1000;
    private static final int CATCH_ALL_CACHE_MS = 6 * 60 * 60 * 1000;
    private static final int RESULT_MAX_LENGTH = 200;

    /**
     * 探测用发件地址。建议运维配置为可反向解析的专用探测子域，避免影响主发信域信誉。
     */
    private static final String PROBE_MAIL_FROM = "postmaster@jh-mail-verify.huake.com";
    private static final String PROBE_EHLO_DOMAIN = "jh-mail-verify.huake.com";

    private static final int VALID = 1;
    private static final int INVALID = 0;
    private static final int UNKNOWN = -1;

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~.-]{1,64}@[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
                    + "(\\.[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$");

    private static final Map<String, CacheEntry<List<String>>> MX_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, CacheEntry<Boolean>> CATCH_ALL_CACHE = new ConcurrentHashMap<>();

    private static final ExecutorService EXECUTOR = new ThreadPoolExecutor(
            4, 8, 60L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(1024),
            runnable -> {
                Thread thread = new Thread(runnable, "mx-smtp-verify");
                thread.setDaemon(true);
                return thread;
            });

    private MxSmtpEmailVerifier() {
    }

    /**
     * 批量校验邮箱地址有效性（并发执行，阻塞至全部完成）
     *
     * @param verifyVos 待校验记录（结果直接写回记录对象）
     */
    public static void doVerify(List<MailAddressVerifyRecord> verifyVos) {
        if (verifyVos == null || verifyVos.isEmpty()) {
            return;
        }
        List<Future<?>> futures = new ArrayList<>();
        for (MailAddressVerifyRecord verifyVo : verifyVos) {
            futures.add(EXECUTOR.submit(() -> verifyOne(verifyVo)));
        }
        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (Exception e) {
                log.error("doVerify exception", e);
            }
        }
    }

    /**
     * 校验单个邮箱地址
     */
    private static void verifyOne(MailAddressVerifyRecord record) {
        record.setVerifyDate(new Date());
        String mail = record.getMailAddress();
        if (CharSequenceUtil.isBlank(mail) || !EMAIL_PATTERN.matcher(mail).matches()) {
            record.setIsValid(INVALID);
            record.setVerifyResult("地址格式不合法");
            return;
        }
        String domain = mail.substring(mail.indexOf('@') + 1).toLowerCase();
        List<String> mxHosts = lookupMxHosts(domain);
        if (mxHosts == null) {
            record.setIsValid(UNKNOWN);
            record.setVerifyResult("MX查询失败");
            return;
        }
        if (mxHosts.isEmpty()) {
            record.setIsValid(INVALID);
            record.setVerifyResult("域名无MX记录且不可解析,无法收信");
            return;
        }
        boolean catchAll = isCatchAllDomain(domain, mxHosts);
        Integer rcptCode = probeRcpt(mxHosts, mail);
        applyProbeResult(record, rcptCode, catchAll);
    }

    /**
     * 依据 RCPT TO 应答码写入校验结论
     *
     * @param record         校验记录
     * @param rcptCode       RCPT TO 应答码，null 表示所有 MX 均无法完成会话
     * @param catchAllDomain 该域是否为 catch-all 域
     */
    static void applyProbeResult(MailAddressVerifyRecord record, Integer rcptCode, boolean catchAllDomain) {
        if (rcptCode == null) {
            record.setIsValid(UNKNOWN);
            record.setVerifyResult("SMTP会话失败,暂时无法确认");
            return;
        }
        if (rcptCode == 250 || rcptCode == 251) {
            if (catchAllDomain) {
                record.setIsValid(UNKNOWN);
                record.setVerifyResult("catch-all域,接受任意地址,无法确认单个邮箱");
            } else {
                record.setIsValid(VALID);
                record.setVerifyResult("服务器接受该地址,邮箱有效");
            }
            return;
        }
        if (rcptCode >= 500) {
            record.setIsValid(INVALID);
            record.setVerifyResult("服务器拒绝该地址(" + rcptCode + "),邮箱无效");
            return;
        }
        if (rcptCode >= 400) {
            record.setIsValid(UNKNOWN);
            record.setVerifyResult("服务器临时拒绝(" + rcptCode + ",灰名单),建议稍后重试");
            return;
        }
        record.setIsValid(UNKNOWN);
        record.setVerifyResult("服务器应答异常(" + rcptCode + ")");
    }

    /**
     * 依次尝试各 MX 主机，返回第一个完成会话的 RCPT TO 应答码
     *
     * @return 应答码；全部失败返回 null
     */
    private static Integer probeRcpt(List<String> mxHosts, String address) {
        for (String host : mxHosts) {
            try {
                Integer code = probeHost(host, address);
                if (code != null) {
                    return code;
                }
            } catch (Exception e) {
                log.debug("probe host failed, host:{} address:{}", host, address, e);
            }
        }
        return null;
    }

    /**
     * 与单个 MX 主机完成一次 SMTP 探测会话（EHLO / MAIL FROM / RCPT TO / QUIT）
     *
     * @return RCPT TO 应答码；会话无法进行（连接失败、握手被拒等）返回 null
     */
    private static Integer probeHost(String host, String address) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, SMTP_PORT), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(READ_TIMEOUT_MS);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
            BufferedWriter out = new BufferedWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.ISO_8859_1));
            String greeting = readReply(in);
            if (greeting == null) {
                return null;
            }
            sendCmd(out, "EHLO " + PROBE_EHLO_DOMAIN);
            String ehlo = readReply(in);
            if (ehlo != null && ehlo.startsWith("5")) {
                sendCmd(out, "HELO " + PROBE_EHLO_DOMAIN);
                readReply(in);
            }
            sendCmd(out, "MAIL FROM:<" + PROBE_MAIL_FROM + ">");
            String mailFrom = readReply(in);
            if (mailFrom == null || mailFrom.startsWith("4") || mailFrom.startsWith("5")) {
                // 探测发件人被拒（部分服务器要求真实反解域），无法继续判定
                return null;
            }
            sendCmd(out, "RCPT TO:<" + address + ">");
            String rcpt = readReply(in);
            try {
                sendCmd(out, "QUIT");
                readReply(in);
            } catch (IOException e) {
                log.debug("QUIT ignored, host:{}", host);
            }
            if (rcpt == null || rcpt.length() < 3) {
                return null;
            }
            return Integer.parseInt(rcpt.substring(0, 3));
        }
    }

    /**
     * 读取 SMTP 应答（处理 250-xxx 多行应答，直到以 "250 " 结尾的行为止）
     *
     * @return 最终应答行；连接中断返回 null
     */
    private static String readReply(BufferedReader in) throws IOException {
        String line;
        do {
            line = in.readLine();
            if (line == null) {
                return null;
            }
        } while (line.length() >= 4 && line.charAt(3) == '-');
        return line;
    }

    private static void sendCmd(BufferedWriter out, String cmd) throws IOException {
        out.write(cmd + "\r\n");
        out.flush();
    }

    /**
     * 查询域名 MX 主机列表（带缓存）。无 MX 记录时回退尝试域名 A 记录（隐式 MX）。
     *
     * @return 按优先级排序的主机列表；查询异常返回 null；无法收信返回空列表
     */
    private static List<String> lookupMxHosts(String domain) {
        CacheEntry<List<String>> cached = MX_CACHE.get(domain);
        if (cached != null && !cached.expired()) {
            return cached.value;
        }
        List<String> hosts = queryMxRecords(domain);
        if (hosts == null) {
            return null;
        }
        if (hosts.isEmpty()) {
            // RFC 5321: 无 MX 记录时可尝试域名本身的 A 记录作为隐式 MX
            if (isResolvable(domain)) {
                hosts = new ArrayList<>();
                hosts.add(domain);
            }
        }
        MX_CACHE.put(domain, new CacheEntry<>(hosts));
        return hosts;
    }

    /**
     * JNDI DNS 查询 MX 记录
     *
     * @return 按优先级升序的主机列表（已去除末尾点）；查询异常返回 null
     */
    private static List<String> queryMxRecords(String domain) {
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.dns.DnsContextFactory");
        env.put(Context.PROVIDER_URL, "dns:");
        DirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            Attributes attrs = ctx.getAttributes(domain, new String[]{"MX"});
            Attribute mx = attrs.get("MX");
            if (mx == null || mx.size() == 0) {
                return new ArrayList<>();
            }
            List<MxRecord> records = new ArrayList<>();
            for (int i = 0; i < mx.size(); i++) {
                MxRecord record = parseMxEntry(String.valueOf(mx.get(i)));
                if (record != null && !".".equals(record.host)) {
                    records.add(record);
                }
            }
            records.sort(Comparator.comparingInt(record -> record.priority));
            List<String> hosts = new ArrayList<>();
            for (MxRecord record : records) {
                hosts.add(record.host);
            }
            return hosts;
        } catch (Exception e) {
            log.warn("MX query failed, domain:{}", domain, e);
            return null;
        } finally {
            if (ctx != null) {
                try {
                    ctx.close();
                } catch (Exception e) {
                    log.debug("close DirContext failed", e);
                }
            }
        }
    }

    /**
     * 解析单条 MX 记录，如 "10 mail.example.com."
     *
     * @return 解析结果；格式不合法返回 null
     */
    static MxRecord parseMxEntry(String entry) {
        if (CharSequenceUtil.isBlank(entry)) {
            return null;
        }
        String trimmed = entry.trim();
        int spaceIndex = trimmed.indexOf(' ');
        String priorityPart = spaceIndex > 0 ? trimmed.substring(0, spaceIndex) : "0";
        String host = spaceIndex > 0 ? trimmed.substring(spaceIndex + 1).trim() : trimmed;
        if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        int priority;
        try {
            priority = Integer.parseInt(priorityPart);
        } catch (NumberFormatException e) {
            return null;
        }
        return new MxRecord(priority, host.toLowerCase());
    }

    private static boolean isResolvable(String domain) {
        try {
            InetAddress.getByName(domain);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断域名是否为 catch-all 域（接受任意本地部分），结果按域缓存 6 小时
     */
    private static boolean isCatchAllDomain(String domain, List<String> mxHosts) {
        CacheEntry<Boolean> cached = CATCH_ALL_CACHE.get(domain);
        if (cached != null && cached.expired()) {
            CATCH_ALL_CACHE.remove(domain);
            cached = null;
        }
        if (cached != null) {
            return cached.value;
        }
        String randomLocal = "probe-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        Integer code = probeRcpt(mxHosts, randomLocal + "@" + domain);
        boolean catchAll = code != null && (code == 250 || code == 251);
        CATCH_ALL_CACHE.put(domain, new CacheEntry<>(catchAll));
        return catchAll;
    }

    /**
     * MX 记录（优先级 + 主机名）
     */
    static class MxRecord {
        final int priority;
        final String host;

        MxRecord(int priority, String host) {
            this.priority = priority;
            this.host = host;
        }
    }

    /**
     * 简单带过期时间的缓存条目
     *
     * @param <T> 缓存值类型
     */
    private static class CacheEntry<T> {
        final T value;
        final long createTime;

        CacheEntry(T value) {
            this.value = value;
            this.createTime = System.currentTimeMillis();
        }

        boolean expired() {
            return System.currentTimeMillis() - createTime > expiry();
        }

        private long expiry() {
            return value instanceof Boolean ? CATCH_ALL_CACHE_MS : MX_CACHE_MS;
        }
    }
}
