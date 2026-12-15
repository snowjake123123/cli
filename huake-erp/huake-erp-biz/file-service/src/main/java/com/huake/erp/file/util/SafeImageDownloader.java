package com.huake.erp.file.util;

import com.huake.erp.file.util.ImageDownloadException.Reason;
import okhttp3.Call;
import okhttp3.Dns;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * 按用户填写的链接下载图片（例如产品导入表格里的图片链接）。
 * <p>
 * 链接不可信，防 SSRF：只允许 http / https；每一跳（含重定向）先自行解析域名，
 * 任一解析结果落在本机、内网、链路本地、运营商 NAT（含阿里云元数据 100.100.100.200）等网段即拒绝；
 * 通过校验的地址再交给 OkHttp 作为该域名唯一的解析结果，连接只会落到校验过的地址上，避免校验后 DNS 被换（DNS rebinding）。
 * 不走系统代理，否则域名会由代理解析，校验失效。
 * <p>
 * 整体时限覆盖连接、等待和读完响应体；域名解析走系统解析器，阻塞时长不受时限打断，解析完会再检查时限。
 * <p>
 * 并发由调用方控制，本类不设全局线程池。
 *
 * @author kian
 * @since 2026-11-30
 */
public final class SafeImageDownloader {

    /** 单张图片的大小上限 */
    public static final long MAX_BYTES = 10L * 1024 * 1024;

    /** 单张图片从第一次连接到下载完的整体时限（含所有重定向） */
    private static final long TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(10);

    /** 最多跟随的重定向次数 */
    private static final int MAX_REDIRECTS = 3;

    private static final String TEMP_PREFIX = "pd-import-img-";

    /** 识别图片格式读取的文件头长度，够 WebP 的 RIFF....WEBP */
    private static final int HEADER_LENGTH = 12;

    private static final byte[] JPEG = bytes(0xFF, 0xD8, 0xFF);
    private static final byte[] PNG = bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
    private static final byte[] GIF87A = ascii("GIF87a");
    private static final byte[] GIF89A = ascii("GIF89a");
    private static final byte[] RIFF = ascii("RIFF");
    private static final byte[] WEBP = ascii("WEBP");
    private static final byte[] BMP = ascii("BM");

    /** 重定向自己跟（每跳都要重新校验地址），不用系统代理 */
    private static final OkHttpClient BASE_CLIENT = new OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .proxy(Proxy.NO_PROXY)
            .build();

    private SafeImageDownloader() {
    }

    /**
     * 下载图片到新建的临时文件。成功时由调用方负责删除返回的文件；失败时临时文件已删除。
     *
     * @param url 用户填写的图片链接
     * @return 下载好的临时文件，内容已确认是支持的图片格式
     * @throws ImageDownloadException 链接无效、地址被禁止、超时、过大、HTTP 失败、不是图片或读写失败
     */
    public static Path download(String url) throws ImageDownloadException {
        HttpUrl target = parseUrl(url);
        long deadline = System.nanoTime() + TIMEOUT_NANOS;
        Path file = createTempFile();
        boolean success = false;
        try {
            fetch(target, file, deadline);
            if (detectImageExtension(file).isEmpty()) {
                throw new ImageDownloadException(Reason.NOT_IMAGE, "下载内容不是支持的图片格式");
            }
            success = true;
            return file;
        } finally {
            if (!success) {
                deleteQuietly(file);
            }
        }
    }

    /**
     * 按文件头识别图片格式；Excel 内嵌图片落盘后也可用它判断。文件读不了按不是图片处理。
     *
     * @param file 待识别的文件
     * @return jpg、png、gif、webp、bmp 之一；不是这些格式时为空
     */
    public static Optional<String> detectImageExtension(Path file) {
        byte[] header;
        try (InputStream in = Files.newInputStream(file)) {
            header = in.readNBytes(HEADER_LENGTH);
        } catch (IOException e) {
            return Optional.empty();
        }
        return Optional.ofNullable(extensionOf(header));
    }

    /**
     * 地址是否禁止访问：本机、内网、链路本地、通配、组播、IPv6 唯一本地 fc00::/7、运营商 NAT 100.64.0.0/10、0.0.0.0/8；
     * IPv4 映射 / 兼容形式的 IPv6 地址按其中的 IPv4 判断。
     */
    static boolean isBlockedAddress(InetAddress address) {
        if (address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress()
                || address.isAnyLocalAddress() || address.isMulticastAddress()) {
            return true;
        }
        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            int first = bytes[0] & 0xFF;
            int second = bytes[1] & 0xFF;
            return first == 0 || (first == 100 && (second & 0xC0) == 64);
        }
        InetAddress embedded = embeddedIpv4(bytes);
        return embedded != null ? isBlockedAddress(embedded) : (bytes[0] & 0xFE) == 0xFC;
    }

    /** 从第一跳开始请求，手动跟随重定向，把 2xx 的响应体写入 file */
    private static void fetch(HttpUrl target, Path file, long deadline) throws ImageDownloadException {
        HttpUrl current = target;
        for (int redirects = 0; ; redirects++) {
            try (Response response = execute(current, deadline)) {
                if (!response.isRedirect()) {
                    save(response, file);
                    return;
                }
                if (redirects == MAX_REDIRECTS) {
                    throw new ImageDownloadException(Reason.HTTP_ERROR, "重定向次数超过 " + MAX_REDIRECTS + " 次");
                }
                current = redirectTarget(response);
            } catch (IOException e) {
                throw ioFailure(e, deadline);
            }
        }
    }

    /** 校验地址后发起一跳请求；连接只用校验过的地址，超时取整体时限的剩余部分 */
    private static Response execute(HttpUrl url, long deadline) throws ImageDownloadException, IOException {
        String host = url.host();
        List<InetAddress> addresses = resolveAllowed(host);
        long remaining = deadline - System.nanoTime();
        if (remaining <= 0) {
            throw new ImageDownloadException(Reason.TIMEOUT, "下载超时");
        }
        Dns pinned = hostname -> {
            if (host.equals(hostname)) {
                return addresses;
            }
            throw new UnknownHostException(hostname);
        };
        Call call = BASE_CLIENT.newBuilder().dns(pinned).build()
                .newCall(new Request.Builder().url(url).get().build());
        call.timeout().timeout(remaining, TimeUnit.NANOSECONDS);
        return call.execute();
    }

    /** 解析域名，任一结果被禁止就整体拒绝（攻击者可让同一域名同时解析出公网和内网地址） */
    private static List<InetAddress> resolveAllowed(String host) throws ImageDownloadException {
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            throw new ImageDownloadException(Reason.IO_ERROR, "域名无法解析", e);
        }
        for (InetAddress address : addresses) {
            if (isBlockedAddress(address)) {
                throw new ImageDownloadException(Reason.BLOCKED_ADDRESS, "链接指向禁止访问的地址");
            }
        }
        return Arrays.asList(addresses);
    }

    /** 2xx 才写文件；先看 Content-Length，再边写边计数，防止没声明长度或声明不实 */
    private static void save(Response response, Path file) throws ImageDownloadException, IOException {
        if (!response.isSuccessful()) {
            throw new ImageDownloadException(Reason.HTTP_ERROR, "对方返回 HTTP " + response.code());
        }
        ResponseBody body = response.body();
        if (body.contentLength() > MAX_BYTES) {
            throw tooLarge();
        }
        try (InputStream in = body.byteStream(); OutputStream out = Files.newOutputStream(file)) {
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = in.read(buffer)) != -1) {
                total += read;
                if (total > MAX_BYTES) {
                    throw tooLarge();
                }
                out.write(buffer, 0, read);
            }
        }
    }

    private static HttpUrl redirectTarget(Response response) throws ImageDownloadException {
        String location = response.header("Location");
        if (location == null) {
            throw new ImageDownloadException(Reason.HTTP_ERROR, "重定向缺少目标地址");
        }
        HttpUrl next = response.request().url().resolve(location);
        if (next == null) {
            throw new ImageDownloadException(Reason.INVALID_URL, "重定向目标不是 http / https 链接");
        }
        return next;
    }

    private static HttpUrl parseUrl(String url) throws ImageDownloadException {
        HttpUrl parsed = url == null ? null : HttpUrl.parse(url.trim());
        if (parsed == null) {
            throw new ImageDownloadException(Reason.INVALID_URL, "不是有效的 http / https 链接");
        }
        return parsed;
    }

    /** 过了整体时限的一律算超时：OkHttp 整体超时取消请求时，读响应体可能报的是普通 IOException */
    private static ImageDownloadException ioFailure(IOException e, long deadline) {
        if (e instanceof InterruptedIOException || System.nanoTime() - deadline >= 0) {
            return new ImageDownloadException(Reason.TIMEOUT, "下载超时", e);
        }
        return new ImageDownloadException(Reason.IO_ERROR, "下载失败：" + e.getMessage(), e);
    }

    private static ImageDownloadException tooLarge() {
        return new ImageDownloadException(Reason.TOO_LARGE, "图片超过 " + MAX_BYTES / 1024 / 1024 + "MB");
    }

    /** ::ffff:a.b.c.d（映射）与 ::a.b.c.d（兼容）里的 IPv4；不是这两种形式返回 null */
    private static InetAddress embeddedIpv4(byte[] ipv6) {
        for (int i = 0; i < 10; i++) {
            if (ipv6[i] != 0) {
                return null;
            }
        }
        boolean mapped = ipv6[10] == (byte) 0xFF && ipv6[11] == (byte) 0xFF;
        boolean compatible = ipv6[10] == 0 && ipv6[11] == 0;
        if (!mapped && !compatible) {
            return null;
        }
        try {
            return InetAddress.getByAddress(Arrays.copyOfRange(ipv6, 12, 16));
        } catch (UnknownHostException e) {
            // 4 字节地址不会走到这里
            throw new IllegalStateException(e);
        }
    }

    private static String extensionOf(byte[] header) {
        if (startsWith(header, 0, JPEG)) {
            return "jpg";
        }
        if (startsWith(header, 0, PNG)) {
            return "png";
        }
        if (startsWith(header, 0, GIF87A) || startsWith(header, 0, GIF89A)) {
            return "gif";
        }
        if (startsWith(header, 0, RIFF) && startsWith(header, 8, WEBP)) {
            return "webp";
        }
        if (startsWith(header, 0, BMP)) {
            return "bmp";
        }
        return null;
    }

    private static boolean startsWith(byte[] data, int offset, byte[] expected) {
        int end = offset + expected.length;
        return data.length >= end && Arrays.equals(data, offset, end, expected, 0, expected.length);
    }

    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = (byte) values[i];
        }
        return result;
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    private static Path createTempFile() throws ImageDownloadException {
        try {
            return Files.createTempFile(TEMP_PREFIX, null);
        } catch (IOException e) {
            throw new ImageDownloadException(Reason.IO_ERROR, "创建临时文件失败", e);
        }
    }

    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // 临时目录由系统兜底清理，删除失败不影响下载结果
        }
    }
}
