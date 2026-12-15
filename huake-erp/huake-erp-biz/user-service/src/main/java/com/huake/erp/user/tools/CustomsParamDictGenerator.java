package com.huake.erp.user.tools;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 海关总署「公共参数服务」→ 系统字典（sys_dict_type / sys_dict_data）通用生成器。
 *
 * <p>适用于该站点全部 53 个参数，例如：
 * <ul>
 *   <li>{@code CusUnit} 计量单位</li>
 *   <li>{@code CusTrade} 监管方式</li>
 *   <li>{@code CusCurr} 币制（货币）</li>
 *   <li>{@code CusTransac} 成交方式</li>
 *   <li>{@code CusPort} 港口</li>
 *   <li>{@code CusWrap} 包装种类</li>
 * </ul>
 *
 * <p>页面：https://online.customs.gov.cn/ociswebserver/pages/cus/#/tgcs/info?paramCode={参数编码}
 *
 * <p>该页面是 Vue SPA，真实数据来自两个 GET 接口：
 * <ul>
 *   <li>{@code /ociswebserver/ocis/openParam/queryParamList}        参数目录</li>
 *   <li>{@code /ociswebserver/ocis/openParam/queryParamDetailPage}  参数明细（分页）</li>
 * </ul>
 * <b>注意：分页参数 {@code offset} 是 0 基「页码」，不是行偏移。</b>
 *
 * <p>响应体是加密串（形如 {@code "Base64..."}）。官网在 menuManger.js 里用
 * {@code loadAESDecryptStr(str, "DesRSuYGFI0pZk8m")} 解密，实际是一个
 * <b>改造版 SM4</b>（ECB + PKCS7），与标准 SM4 有三处差异：
 * <ol>
 *   <li>S 盒、FK、CK 三张表是自定义的；</li>
 *   <li>轮函数的 τ 会把第 1、3 字节位置互换，而密钥扩展的 τ 不互换；</li>
 *   <li>循环左移用算术右移实现 {@code (x<<n)|(x>>(32-n))}，最高位为 1 时与标准 {@code >>>} 不同。</li>
 * </ol>
 * 本类已完整复刻，纯 JDK 实现，不依赖任何第三方库。
 *
 * <h3>用法</h3>
 * <pre>
 *   # 1) 先看有哪些参数（确认参数编码与官方名称）
 *   javac -encoding UTF-8 -d out CustomsParamDictGenerator.java
 *   java -cp out com.huake.erp.user.tools.CustomsParamDictGenerator --list
 *
 *   # 2) 抓取并生成 SQL
 *   java -cp out com.huake.erp.user.tools.CustomsParamDictGenerator \
 *        --param=CusTrade --dict-type=customs_trade --dict-name=监管方式 \
 *        --type-id=1881000006000 --data-id-base=1881000006000 \
 *        --out=customs_trade_dict.sql
 * </pre>
 *
 * <p>可选参数：
 * <ul>
 *   <li>{@code --value-col}/{@code --label-col} 显式指定取哪两列（默认自动识别 code/name 列）</li>
 *   <li>{@code --label-is-name} 让 dict_value 存中文名而非代码</li>
 *   <li>{@code --raw=<file>} 原始数据落盘路径</li>
 * </ul>
 *
 * @author generated for huake-erp
 */
public class CustomsParamDictGenerator {

    /* ===================== 一、站点常量 ===================== */

    private static final String BASE_URL = "https://online.customs.gov.cn";
    private static final String API_PARAM_LIST = BASE_URL + "/ociswebserver/ocis/openParam/queryParamList";
    private static final String API_PARAM_DETAIL = BASE_URL + "/ociswebserver/ocis/openParam/queryParamDetailPage";
    /** 官网响应解密口令 */
    private static final String DECRYPT_KEY = "DesRSuYGFI0pZk8m";
    /** 每页条数（官网接口上限 100） */
    private static final int PAGE_SIZE = 100;
    /** 请求间隔，官网对高频/并发请求不友好 */
    private static final long SLEEP_MS = 1200L;
    /** 默认建单人 */
    private static final long DEFAULT_CREATE_BY = 1681833346817495040L;

    /* ===================== 二、程序入口 ===================== */

    public static void main(String[] args) throws Exception {
        Config cfg = Config.parse(args);
        if (cfg.listMode) {
            listParams();
            return;
        }
        run(cfg);
    }

    /** 打印官方参数目录 */
    private static void listParams() throws IOException {
        List<Map<String, Object>> list = fetchParamList();
        System.out.println("共 " + list.size() + " 个参数：");
        System.out.printf("%-34s %-28s %s%n", "paramCode", "paramName", "note");
        for (Map<String, Object> item : list) {
            System.out.printf("%-34s %-28s %s%n", str(item.get("paramCode")), str(item.get("paramName")),
                    str(item.get("note")));
        }
    }

    /** 抓取 + 生成 SQL */
    private static void run(Config cfg) throws Exception {
        if (isBlank(cfg.paramCode)) {
            throw new IllegalArgumentException("必须指定 --param=<参数编码>，可用 --list 查看全部编码");
        }

        System.out.println("[1/4] 拉取参数目录 ...");
        List<Map<String, Object>> paramList = fetchParamList();
        Map<String, Object> target = null;
        for (Map<String, Object> item : paramList) {
            if (cfg.paramCode.equalsIgnoreCase(str(item.get("paramCode")))) {
                target = item;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("参数目录中不存在 paramCode=" + cfg.paramCode + "，请用 --list 查看");
        }
        if (isBlank(cfg.dictName)) {
            cfg.dictName = str(target.get("paramName"));
        }
        cfg.paramName = str(target.get("paramName"));
        if (isBlank(cfg.dictType)) {
            cfg.dictType = snakeCase(cfg.paramCode);
        }
        if (isBlank(cfg.outSql)) {
            cfg.outSql = cfg.dictType + "_dict.sql";
        }
        if (isBlank(cfg.rawJson)) {
            cfg.rawJson = cfg.paramCode + "_raw.json";
        }
        System.out.println("      目录共 " + paramList.size() + " 项，目标：" + cfg.paramCode
                + " / " + cfg.dictName + " → dict_type=" + cfg.dictType);

        System.out.println("[2/4] 拉取明细（分页） ...");
        Detail detail = fetchAllDetail(cfg.paramCode);
        detail.valueColOverride = cfg.valueCol;
        detail.labelColOverride = cfg.labelCol;
        System.out.println("      共 " + detail.rows.size() + " 条（接口声明 count=" + detail.count + "）");
        System.out.println("      接口列：" + detail.headerText());

        System.out.println("[3/4] 解析列语义 ...");
        String[] cols = resolveColumns(detail);
        if (cols == null) {
            throw new IllegalStateException("无法识别列，请用 --value-col / --label-col 显式指定。接口列：" + detail.headerText());
        }
        System.out.println("      dict_value ← " + cols[0] + "，dict_label ← " + cols[1]
                + (cfg.valueUsesCode ? "" : "（已按 --label-is-name 反转）"));

        System.out.println("[4/4] 生成 SQL ...");
        String sql = buildSql(cfg, detail, cols);
        Path sqlPath = Paths.get(cfg.outSql);
        Files.write(sqlPath, sql.getBytes(StandardCharsets.UTF_8));
        Path rawPath = Paths.get(cfg.rawJson);
        Files.write(rawPath, toJsonForDump(cfg, detail).getBytes(StandardCharsets.UTF_8));
        System.out.println("      已写出 " + sqlPath.toAbsolutePath());
        System.out.println("      已写出 " + rawPath.toAbsolutePath());
        System.out.println("完成。");
    }

    /* ===================== 三、接口调用 ===================== */

    /** 参数目录 */
    static List<Map<String, Object>> fetchParamList() throws IOException {
        Map<String, Object> root = asMap(Json.parse(decryptResponse(httpGet(API_PARAM_LIST))));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Object o : asList(root.get("data"))) {
            list.add(asMap(o));
        }
        return list;
    }

    /** 参数明细，按页拉全量；offset 是 0 基页码 */
    static Detail fetchAllDetail(String paramCode) throws IOException {
        Detail detail = new Detail();
        int count = 0;
        for (int pageNo = 0; ; pageNo++) {
            String url = API_PARAM_DETAIL
                    + "?offset=" + pageNo
                    + "&limit=" + PAGE_SIZE
                    + "&colCode=&colValue="
                    + "&paramCode=" + paramCode;
            Map<String, Object> root = asMap(Json.parse(decryptResponse(httpGet(url))));
            if (!Boolean.TRUE.equals(root.get("ok"))) {
                throw new IOException("接口返回 ok != true，第 " + (pageNo + 1) + " 页");
            }
            Map<String, Object> data = asMap(root.get("data"));
            if (pageNo == 0) {
                count = (int) asLong(data.get("count"));
                for (Object h : asList(data.get("header"))) {
                    detail.header.add(asMap(h));
                }
            }
            List<Object> rows = asList(data.get("rows"));
            for (Object o : rows) {
                detail.rows.add(asMap(o));
            }
            System.out.println("      第 " + (pageNo + 1) + " 页：+" + rows.size()
                    + "，累计 " + detail.rows.size() + "/" + count);
            if (rows.isEmpty() || detail.rows.size() >= count) {
                break;
            }
            sleep(SLEEP_MS);
        }
        detail.count = count;
        return detail;
    }

    /** GET，带重试 */
    private static String httpGet(String urlStr) throws IOException {
        IOException last = null;
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpURLConnection conn = null;
            try {
                URL url = URI.create(urlStr).toURL();
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(40000);
                conn.setRequestProperty("Accept", "application/json, text/plain, */*");
                conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
                conn.setRequestProperty("Referer", BASE_URL + "/ociswebserver/pages/cus/");
                conn.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                                + "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36");
                int code = conn.getResponseCode();
                String body = readAll(code >= 400 ? conn.getErrorStream() : conn.getInputStream());
                if (code != 200 || body.trim().startsWith("<")) {
                    throw new IOException("HTTP " + code + " " + head(body));
                }
                return body;
            } catch (IOException e) {
                last = e;
                System.err.println("      请求失败(" + (attempt + 1) + "/4)：" + e.getMessage());
                sleep(SLEEP_MS * 2);
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }
        throw last == null ? new IOException("请求失败：" + urlStr) : last;
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) {
            return "";
        }
        try (InputStream is = in) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /* ===================== 四、列语义识别 ===================== */

    /** 返回 [valueCol, labelCol]；识别不出返回 null */
    private static String[] resolveColumns(Detail detail) {
        if (!isBlank(detail.valueColOverride) && !isBlank(detail.labelColOverride)) {
            return new String[]{detail.valueColOverride, detail.labelColOverride};
        }
        String codeCol = null;
        String nameCol = null;
        for (Map<String, Object> h : detail.header) {
            String alias = str(h.get("colAlias"));
            String name = str(h.get("colName"));
            if (codeCol == null && (alias.toLowerCase(Locale.ROOT).contains("code")
                    || name.contains("代码") || name.contains("编码"))) {
                codeCol = alias;
            }
            if (nameCol == null && (alias.toLowerCase(Locale.ROOT).contains("name")
                    || name.contains("名称"))) {
                nameCol = alias;
            }
        }
        if (codeCol == null && detail.header.size() >= 1) {
            codeCol = str(detail.header.get(0).get("colAlias"));
        }
        if (nameCol == null && detail.header.size() >= 2) {
            nameCol = str(detail.header.get(1).get("colAlias"));
        }
        if (isBlank(codeCol) || isBlank(nameCol)) {
            return null;
        }
        return new String[]{codeCol, nameCol};
    }

    /* ===================== 五、SQL 生成 ===================== */

    private static String buildSql(Config cfg, Detail detail, String[] cols) {
        List<String> headerAliases = new ArrayList<>();
        List<String> headerNames = new ArrayList<>();
        Map<String, String> aliasToName = new LinkedHashMap<>();
        for (Map<String, Object> h : detail.header) {
            headerAliases.add(str(h.get("colAlias")));
            headerNames.add(str(h.get("colName")));
            aliasToName.put(str(h.get("colAlias")), str(h.get("colName")));
        }
        StringBuilder sb = new StringBuilder(64 * 1024);
        sb.append("-- ==================================================================\n");
        sb.append("-- 海关总署 官方").append(cfg.dictName).append("（公共参数服务 ").append(cfg.paramCode).append("）→ 系统字典\n");
        sb.append("-- 字典类型: ").append(cfg.dictType).append("（").append(cfg.dictName).append("）\n");
        sb.append("-- 数据来源: ").append(API_PARAM_DETAIL).append("?paramCode=").append(cfg.paramCode).append("\n");
        sb.append("-- 数据条数: ").append(detail.rows.size()).append("\n");
        sb.append("-- 接口列  : ").append(detail.headerText()).append("\n");
        String valueAlias = cfg.valueUsesCode ? cols[0] : cols[1];
        String labelAlias = cfg.valueUsesCode ? cols[1] : cols[0];
        sb.append("-- 字段语义: dict_value = ").append(headerNames.get(indexOf(headerAliases, valueAlias)))
                .append("（").append(valueAlias).append("）")
                .append(", dict_label = ").append(headerNames.get(indexOf(headerAliases, labelAlias)))
                .append("（").append(labelAlias).append("）\n");
        sb.append("-- 主键段  : sys_dict_type.dict_id=").append(cfg.typeId)
                .append("（小序号，需与现有数据顺延）, sys_dict_data.dict_code=").append(cfg.dataIdBase + 1)
                .append("~").append(cfg.dataIdBase + detail.rows.size()).append("\n");
        sb.append("-- 幂等    : 字典类型走 NOT EXISTS，字典数据走 INSERT IGNORE + 显式主键，均可重复执行。\n");
        sb.append("--\n");
        sb.append("-- 执行注意：\n");
        sb.append("--   a) 执行前务必先核对 dict_id 是否被占用：\n");
        sb.append("--      SELECT MAX(dict_id) FROM sys_dict_type;\n");
        sb.append("--      SELECT dict_id, dict_name FROM sys_dict_type WHERE dict_id = ").append(cfg.typeId).append(";\n");
        sb.append("--      若已占用，把上面的 ").append(cfg.typeId).append(" 改成下一个空号即可。\n");
        sb.append("--   b) sys_dict_type 继承 BaseModel，正常含 delete_flag 列；\n");
        sb.append("--      若该表没有 delete_flag 列，请连同该列一起从列清单与 SELECT 中删掉。\n");
        sb.append("--   c) dict_code 用的是 ").append(cfg.dataIdBase + 1).append(" 起的高段位，")
                .append("与库中现有小序号不会冲突。\n");
        sb.append("--   d) 需要 dict_value 存中文名时，加 --label-is-name 重新生成。\n");
        sb.append("-- ==================================================================\n\n");

        sb.append("-- 1. 字典类型\n");
        sb.append("--    用 NOT EXISTS 保证幂等；若 dict_id 被别的字典类型占了会直接报主键重复，\n");
        sb.append("--    不会像 INSERT IGNORE 那样静默跳过导致字典不生效。\n");
        sb.append("INSERT INTO `sys_dict_type`\n");
        sb.append("    (`dict_id`, `dict_name`, `dict_type`, `status`, `remark`, `create_by`, `create_time`, `delete_flag`)\n");
        sb.append("SELECT ").append(cfg.typeId).append(", '").append(escape(cfg.dictName))
                .append("', '").append(cfg.dictType).append("', '0', '")
                .append(escape("海关总署公共参数-" + (isBlank(cfg.paramName) ? cfg.dictName : cfg.paramName)
                        + "(" + cfg.paramCode + ")"))
                .append("', ").append(cfg.createBy).append(", NOW(), 0\n");
        sb.append("FROM DUAL\n");
        sb.append("WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM `sys_dict_type` WHERE `dict_type` = '")
                .append(cfg.dictType).append("' LIMIT 1) t);\n\n");

        sb.append("-- 2. 字典数据（").append(detail.rows.size()).append(" 条）\n");
        sb.append("INSERT IGNORE INTO `sys_dict_data`\n");
        sb.append("    (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `is_default`, `status`, `remark`, `create_by`, `create_time`)\n");
        sb.append("VALUES\n");
        String valueCol = cfg.valueUsesCode ? cols[0] : cols[1];
        String labelCol = cfg.valueUsesCode ? cols[1] : cols[0];
        for (int i = 0; i < detail.rows.size(); i++) {
            Map<String, Object> row = detail.rows.get(i);
            int sort = i + 1;
            String label = getIgnoreCase(row, labelCol);
            String value = getIgnoreCase(row, valueCol);
            if (isBlank(label)) {
                // 官网个别记录简称缺失（如监管方式 1775 只有全称），回退到其余列，避免字典标签为空
                label = firstNonBlankExtra(row, cols, aliasToName);
            }
            if (isBlank(value)) {
                value = firstNonBlankExtra(row, cols, aliasToName);
            }
            String remark = buildDataRemark(cfg, row, cols, aliasToName);
            sb.append("    (").append(cfg.dataIdBase + sort).append(", ").append(sort)
                    .append(", '").append(escape(label)).append("', '").append(escape(value))
                    .append("', '").append(cfg.dictType).append("', 'N', '0', '")
                    .append(escape(remark)).append("', ").append(cfg.createBy).append(", NOW())")
                    .append(i == detail.rows.size() - 1 ? ";\n" : ",\n");
        }
        sb.append("\n-- 校验：SELECT dict_code, dict_sort, dict_label, dict_value FROM sys_dict_data WHERE dict_type = '")
                .append(cfg.dictType).append("' ORDER BY dict_sort;\n");
        return sb.toString();
    }

    /**
     * 备注：接口若除代码/名称外还有第 3 列（例如监管方式的「全称」），
     * 用中文列名一并塞进备注，避免丢数据。
     */
    private static String buildDataRemark(Config cfg, Map<String, Object> row, String[] cols,
                                          Map<String, String> aliasToName) {
        StringBuilder extra = new StringBuilder();
        for (Map.Entry<String, String> e : aliasToName.entrySet()) {
            String alias = e.getKey();
            if (alias.equals(cols[0]) || alias.equals(cols[1])) {
                continue;
            }
            String v = getIgnoreCase(row, alias);
            if (!isBlank(v)) {
                extra.append(extra.length() == 0 ? "" : "; ")
                        .append(isBlank(e.getValue()) ? alias : e.getValue())
                        .append('=').append(v);
            }
        }
        String remark = extra.length() == 0
                ? "海关总署" + (isBlank(cfg.paramName) ? cfg.dictName : cfg.paramName) + "代码"
                : extra.toString();
        return remark.length() > 500 ? remark.substring(0, 500) : remark;
    }

    /**
     * 取第一个非空的「额外列」值（代码/名称之外的列，如监管方式的全称）。
     * 用于简称缺失时兜底，避免 dict_label 为空。
     */
    private static String firstNonBlankExtra(Map<String, Object> row, String[] cols,
                                             Map<String, String> aliasToName) {
        for (String alias : aliasToName.keySet()) {
            if (alias.equals(cols[0]) || alias.equals(cols[1])) {
                continue;
            }
            String v = getIgnoreCase(row, alias);
            if (!isBlank(v)) {
                return v;
            }
        }
        return "";
    }

    private static int indexOf(List<String> list, String v) {
        int i = list.indexOf(v);
        return i < 0 ? 0 : i;
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("'", "''");
    }

    /* ===================== 六、改造版 SM4 解密 ===================== */

    static String decryptResponse(String raw) {
        String s = raw.trim();
        // 官网接口返回的是「带引号的 JSON 字符串」
        if (s.startsWith("\"")) {
            s = s.substring(1, s.length() - 1);
        }
        return sm4Decrypt(s, DECRYPT_KEY);
    }

    /** 改造版 SM4 / ECB / PKCS7 解密 */
    public static String sm4Decrypt(String base64Cipher, String key) {
        int[] rk = keySchedule(key.getBytes(StandardCharsets.UTF_8));
        byte[] data = Base64.getDecoder().decode(base64Cipher);
        if (data.length % 16 != 0) {
            throw new IllegalArgumentException("密文长度不是 16 的倍数：" + data.length);
        }
        byte[] plain = new byte[data.length];
        for (int off = 0; off < data.length; off += 16) {
            cryptBlock(rk, data, off, plain, off);
        }
        int pad = plain[plain.length - 1] & 0xff;
        if (pad > 0 && pad <= 16 && pad <= plain.length) {
            plain = Arrays.copyOf(plain, plain.length - pad);
        }
        return new String(plain, StandardCharsets.UTF_8);
    }

    /** 密钥扩展；注意：官方脚本最后对 sk 做了 reverse() */
    private static int[] keySchedule(byte[] key) {
        int[] k = new int[36];
        k[0] = beWord(key, 0) ^ FK[0];
        k[1] = beWord(key, 4) ^ FK[1];
        k[2] = beWord(key, 8) ^ FK[2];
        k[3] = beWord(key, 12) ^ FK[3];
        int[] rk = new int[32];
        for (int i = 0; i < 32; i++) {
            int t = k[i + 1] ^ k[i + 2] ^ k[i + 3] ^ CK[i];
            int b0 = (t >>> 24) & 0xff, b1 = (t >>> 16) & 0xff, b2 = (t >>> 8) & 0xff, b3 = t & 0xff;
            // 密钥扩展的 τ 不做位置互换
            int y = (SBOX[b0] << 24) | (SBOX[b1] << 16) | (SBOX[b2] << 8) | SBOX[b3];
            rk[i] = k[i] ^ y ^ rotl(y, 13) ^ rotl(y, 23);
            k[i + 4] = rk[i];
        }
        for (int i = 0; i < 16; i++) {
            int tmp = rk[i];
            rk[i] = rk[31 - i];
            rk[31 - i] = tmp;
        }
        return rk;
    }

    /** 单分组解密 */
    private static void cryptBlock(int[] rk, byte[] in, int inOff, byte[] out, int outOff) {
        int[] u = new int[36];
        u[0] = beWord(in, inOff);
        u[1] = beWord(in, inOff + 4);
        u[2] = beWord(in, inOff + 8);
        u[3] = beWord(in, inOff + 12);
        for (int i = 0; i < 32; i++) {
            int t = u[i + 1] ^ u[i + 2] ^ u[i + 3] ^ rk[i];
            int b0 = (t >>> 24) & 0xff, b1 = (t >>> 16) & 0xff, b2 = (t >>> 8) & 0xff, b3 = t & 0xff;
            // 轮函数的 τ：第 1、3 字节位置互换
            int y = (SBOX[b0] << 24) | (SBOX[b2] << 16) | (SBOX[b3] << 8) | SBOX[b1];
            u[i + 4] = u[i] ^ y ^ rotl(y, 2) ^ rotl(y, 10) ^ rotl(y, 18) ^ rotl(y, 24);
        }
        putBe(out, outOff, u[35]);
        putBe(out, outOff + 4, u[34]);
        putBe(out, outOff + 8, u[33]);
        putBe(out, outOff + 12, u[32]);
    }

    /** 官网 rotl 用算术右移 >>，最高位为 1 时与标准 (x >>> (32-n)) 结果不同，必须保持一致 */
    private static int rotl(int x, int n) {
        return (x << n) | (x >> (32 - n));
    }

    private static int beWord(byte[] b, int off) {
        return ((b[off] & 0xff) << 24) | ((b[off + 1] & 0xff) << 16) | ((b[off + 2] & 0xff) << 8) | (b[off + 3] & 0xff);
    }

    private static void putBe(byte[] b, int off, int v) {
        b[off] = (byte) (v >>> 24);
        b[off + 1] = (byte) (v >>> 16);
        b[off + 2] = (byte) (v >>> 8);
        b[off + 3] = (byte) v;
    }

    private static final int[] SBOX = {
            0xc7, 0xd3, 0x8d, 0x98, 0x4d, 0x1e, 0x08, 0x69, 0x94, 0x47, 0xf0, 0xec, 0x4b, 0x70, 0x3b, 0xc4,
            0x12, 0x7b, 0x65, 0xc5, 0x47, 0xe4, 0x92, 0x38, 0x1c, 0xd9, 0x3b, 0x7d, 0x83, 0xca, 0xea, 0x18,
            0x6d, 0x20, 0x64, 0xb3, 0x44, 0xa6, 0xd9, 0xd7, 0x95, 0xe0, 0xfd, 0x85, 0xd1, 0xca, 0xe9, 0xdd,
            0x4f, 0x79, 0x58, 0x1f, 0xbf, 0xdd, 0x54, 0x7f, 0x64, 0xc8, 0xc8, 0x51, 0xa8, 0x72, 0x7d, 0x09,
            0x4a, 0x13, 0xb4, 0x41, 0x51, 0xc7, 0xa1, 0x83, 0x35, 0x14, 0x3e, 0x59, 0x48, 0xe8, 0x58, 0xe7,
            0x80, 0x09, 0xc9, 0x3e, 0x81, 0xbe, 0x16, 0xd2, 0xc8, 0x4e, 0x5a, 0x36, 0x64, 0xf2, 0x91, 0xb8,
            0xc3, 0x58, 0x72, 0x2b, 0x69, 0x93, 0x3f, 0x5b, 0x9e, 0x0e, 0xb2, 0x04, 0xa6, 0x89, 0xda, 0xab,
            0x0d, 0xa4, 0xca, 0x1b, 0xdf, 0xc7, 0x9c, 0xc2, 0xb7, 0xb1, 0xf7, 0x8b, 0x74, 0x88, 0x5c, 0xcc,
            0xbb, 0x39, 0x1b, 0xc7, 0x28, 0x2e, 0xdb, 0x6a, 0x80, 0x7a, 0xbf, 0xae, 0xe6, 0x3b, 0xc2, 0x01,
            0xc1, 0x74, 0x93, 0xa2, 0x37, 0xb4, 0xa6, 0x49, 0x66, 0x79, 0x6d, 0x24, 0xbe, 0xef, 0xbe, 0x93,
            0x95, 0xed, 0x21, 0x40, 0x0a, 0x56, 0x9c, 0x8f, 0x89, 0xd9, 0x9e, 0x1a, 0x72, 0xb2, 0xb0, 0x89,
            0x54, 0x91, 0x2b, 0xde, 0xe4, 0x8a, 0xba, 0xb4, 0x9a, 0xde, 0x60, 0x2c, 0xc1, 0x14, 0x14, 0x28,
            0x90, 0x5c, 0x08, 0xd4, 0x62, 0xd8, 0x95, 0x51, 0xc9, 0xa2, 0x72, 0x47, 0xf0, 0xb2, 0xb6, 0x34,
            0x31, 0xe0, 0x2c, 0x53, 0x3f, 0xa8, 0xc5, 0xe5, 0x36, 0xef, 0x34, 0xf4, 0x21, 0x7e, 0xde, 0xc4,
            0x54, 0x3e, 0x6a, 0xc2, 0x73, 0xac, 0xb5, 0xce, 0x19, 0xe7, 0xdd, 0xa7, 0x63, 0x96, 0x4a, 0x97,
            0xb2, 0xaa, 0x04, 0xb6, 0xc2, 0x50, 0xc0, 0x29, 0x04, 0xbc, 0x33, 0x0f, 0x2b, 0x58, 0xef, 0xdd
    };

    private static final int[] CK = {
            0x163f29f8, 0x62874935, 0x55a4ee2b, 0x537f6bb0, 0x5cece99d, 0x962392c5, 0x229e1fef, 0x1c70ef8b,
            0x7e9f2781, 0xdfdaf135, 0xf568e731, 0xea1ea917, 0x7ff9bc, 0x4dc8fa2f, 0xaa5ef1ef, 0x7ff1f8e3,
            0x2a82c33e, 0xecd901f2, 0x41246414, 0xc3b093c0, 0xb8d080e, 0x2b5a94bd, 0xf27c6f7a, 0xd22b0f36,
            0x2e45d880, 0x5a6c5d80, 0xea1cb4d7, 0x16f446fb, 0x1542e32b, 0x878e50e1, 0xbd45321e, 0xf5ea4603
    };

    private static final int[] FK = {
            0x57c4ff78, 0xa8f18ae4, 0xd2f1fce5, 0x340be533
    };

    /* ===================== 七、极简 JSON 解析（避免引入三方依赖） ===================== */

    static final class Json {
        private final String s;
        private int p;

        private Json(String s) {
            this.s = s;
        }

        static Object parse(String text) {
            Json j = new Json(text);
            Object v = j.value();
            j.ws();
            return v;
        }

        private void ws() {
            while (p < s.length() && Character.isWhitespace(s.charAt(p))) {
                p++;
            }
        }

        private Object value() {
            ws();
            char c = s.charAt(p);
            switch (c) {
                case '{':
                    return object();
                case '[':
                    return array();
                case '"':
                    return string();
                case 't':
                    p += 4;
                    return Boolean.TRUE;
                case 'f':
                    p += 5;
                    return Boolean.FALSE;
                case 'n':
                    p += 4;
                    return null;
                default:
                    return number();
            }
        }

        private Map<String, Object> object() {
            Map<String, Object> m = new LinkedHashMap<>();
            p++;
            ws();
            if (s.charAt(p) == '}') {
                p++;
                return m;
            }
            while (true) {
                ws();
                String key = string();
                ws();
                p++; // ':'
                m.put(key, value());
                ws();
                char c = s.charAt(p++);
                if (c == '}') {
                    return m;
                }
            }
        }

        private List<Object> array() {
            List<Object> l = new ArrayList<>();
            p++;
            ws();
            if (s.charAt(p) == ']') {
                p++;
                return l;
            }
            while (true) {
                l.add(value());
                ws();
                char c = s.charAt(p++);
                if (c == ']') {
                    return l;
                }
            }
        }

        private String string() {
            StringBuilder sb = new StringBuilder();
            p++;
            while (true) {
                char c = s.charAt(p++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    char e = s.charAt(p++);
                    switch (e) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            sb.append((char) Integer.parseInt(s.substring(p, p + 4), 16));
                            p += 4;
                            break;
                        default: sb.append(e);
                    }
                } else {
                    sb.append(c);
                }
            }
        }

        private Object number() {
            int st = p;
            while (p < s.length() && "-+.eE0123456789".indexOf(s.charAt(p)) >= 0) {
                p++;
            }
            String n = s.substring(st, p);
            if (n.indexOf('.') >= 0 || n.indexOf('e') >= 0 || n.indexOf('E') >= 0) {
                return Double.parseDouble(n);
            }
            return Long.parseLong(n);
        }
    }

    /* ===================== 八、配置与数据结构 ===================== */

    /** 命令行配置 */
    static final class Config {
        boolean listMode;
        String paramCode;
        /** 官方参数名称，用于生成备注，避免和自定义 dictName 重复 */
        String paramName;
        String dictType;
        String dictName;
        long typeId = 1881000006000L;
        long dataIdBase = 1881000006000L;
        long createBy = DEFAULT_CREATE_BY;
        String outSql;
        String rawJson;
        boolean valueUsesCode = true;
        String valueCol;
        String labelCol;

        static Config parse(String[] args) {
            Config c = new Config();
            for (String a : args) {
                if ("--list".equals(a)) {
                    c.listMode = true;
                } else if ("--help".equals(a) || "-h".equals(a)) {
                    printUsage();
                    System.exit(0);
                } else if ("--label-is-name".equals(a)) {
                    c.valueUsesCode = false;
                } else if (a.startsWith("--param=")) {
                    c.paramCode = a.substring(8).trim();
                } else if (a.startsWith("--dict-type=")) {
                    c.dictType = a.substring(12).trim();
                } else if (a.startsWith("--dict-name=")) {
                    c.dictName = a.substring(12).trim();
                } else if (a.startsWith("--type-id=")) {
                    c.typeId = Long.parseLong(a.substring(10).trim());
                } else if (a.startsWith("--data-id-base=")) {
                    c.dataIdBase = Long.parseLong(a.substring(15).trim());
                } else if (a.startsWith("--create-by=")) {
                    c.createBy = Long.parseLong(a.substring(12).trim());
                } else if (a.startsWith("--out=")) {
                    c.outSql = a.substring(6).trim();
                } else if (a.startsWith("--raw=")) {
                    c.rawJson = a.substring(6).trim();
                } else if (a.startsWith("--value-col=")) {
                    c.valueCol = a.substring(12).trim();
                } else if (a.startsWith("--label-col=")) {
                    c.labelCol = a.substring(12).trim();
                } else if (isBlank(c.paramCode)) {
                    // 兼容位置参数：第一个裸参数当作 paramCode
                    c.paramCode = a.trim();
                }
            }
            return c;
        }

        private static void printUsage() {
            System.out.println("用法：");
            System.out.println("  --list                                列出官方全部参数编码");
            System.out.println("  --param=<编码>                        必填，如 CusTrade");
            System.out.println("  --dict-type=<字典类型>                默认取 paramCode 的下划线小写");
            System.out.println("  --dict-name=<字典名称>                默认取官方参数名称");
            System.out.println("  --type-id=<sys_dict_type 主键>        默认 1881000006000");
            System.out.println("  --data-id-base=<dict_code 基值>       默认 1881000006000（实际 = 基值 + 序号）");
            System.out.println("  --out=<输出 sql 路径>                 默认 <dict-type>_dict.sql");
            System.out.println("  --raw=<原始 json 路径>                默认 <paramCode>_raw.json");
            System.out.println("  --label-is-name                       dict_value 存中文名而不是代码");
            System.out.println("  --value-col=<列> --label-col=<列>     显式指定取哪两列（默认自动识别）");
        }
    }

    /** 一次抓取的结果 */
    static final class Detail {
        final List<Map<String, Object>> rows = new ArrayList<>();
        final List<Map<String, Object>> header = new ArrayList<>();
        int count;
        String valueColOverride;
        String labelColOverride;

        String headerText() {
            StringBuilder sb = new StringBuilder();
            for (Map<String, Object> h : header) {
                sb.append(sb.length() == 0 ? "" : ", ")
                        .append(str(h.get("colName"))).append('(').append(str(h.get("colAlias"))).append(')');
            }
            return sb.toString();
        }
    }

    /* ===================== 九、小工具 ===================== */

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object o) {
        return o instanceof Map ? (Map<String, Object>) o : new LinkedHashMap<>();
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object o) {
        return o instanceof List ? (List<Object>) o : new ArrayList<>();
    }

    private static long asLong(Object o) {
        return o instanceof Number ? ((Number) o).longValue() : 0L;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    static String getIgnoreCase(Map<String, Object> row, String key) {
        Object v = row.get(key);
        if (v != null) {
            return str(v).trim();
        }
        for (Map.Entry<String, Object> e : row.entrySet()) {
            if (e.getKey().equalsIgnoreCase(key)) {
                return str(e.getValue()).trim();
            }
        }
        return "";
    }

    /** CusTrade → cus_trade、CusUnit → cus_unit */
    static String snakeCase(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    sb.append('_');
                }
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String head(String s) {
        return s == null ? "" : s.substring(0, Math.min(120, s.length()));
    }

    /** 把抓取结果落成可读 JSON，便于人工核对 */
    private static String toJsonForDump(Config cfg, Detail detail) {
        List<String> aliases = new ArrayList<>();
        for (Map<String, Object> h : detail.header) {
            aliases.add(str(h.get("colAlias")));
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"paramCode\": \"").append(cfg.paramCode).append("\",\n  \"dictType\": \"")
                .append(cfg.dictType).append("\",\n  \"count\": ").append(detail.rows.size()).append(",\n  \"rows\": [\n");
        for (int i = 0; i < detail.rows.size(); i++) {
            Map<String, Object> r = detail.rows.get(i);
            sb.append("    {");
            for (int j = 0; j < aliases.size(); j++) {
                sb.append(j == 0 ? "" : ", ").append('"').append(aliases.get(j)).append("\": \"")
                        .append(escape(getIgnoreCase(r, aliases.get(j)))).append('"');
            }
            sb.append("}").append(i == detail.rows.size() - 1 ? "\n" : ",\n");
        }
        sb.append("  ]\n}\n");
        return sb.toString();
    }
}
