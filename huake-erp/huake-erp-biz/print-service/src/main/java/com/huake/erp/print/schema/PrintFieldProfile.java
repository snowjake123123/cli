package com.huake.erp.print.schema;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 每张单据的打印字段与单据详情对齐（用户 2026-11-18 确认对照表）：几张单据共用一个打印数据类型时，
 * 同一个字段在各单据详情里叫法不同、有的单据没有，按单据写在 print/field-profile.json：
 * <ul>
 *     <li>rename：字段路径 → 详情里的名称；</li>
 *     <li>hide：详情里没有的字段，不出现在字段字典里；</li>
 *     <li>extra：详情有、打印数据类型里没有的单据表头字段，取数时按属性名从单据上读，路径为 根键.extra.属性名；</li>
 *     <li>lists：详情里有、打印数据类型里没有的明细表，取数时从单据详情数据读，路径为 根键.extraLists.列表路径；</li>
 *     <li>guards：按单据补充的受控字段权限映射（相对单据根键路径 → ERP 字段权限键，含特殊键 org.bank）。</li>
 * </ul>
 * 列表里的字段路径写成 列表路径.字段。
 *
 * @author kian
 * @since 2026-11-18
 */
public final class PrintFieldProfile {

    private static final String RESOURCE = "/print/field-profile.json";
    private static final String KEY_FIELDS = "fields";
    private static final String KEY_CODE = "code";
    private static final String KEY_TABLE = "table";
    private static final String EXTRA = "extra";
    private static final String EXTRA_LISTS = "extraLists";
    private static final Map<String, Profile> PROFILES = load();
    private static final Map<String, Map<String, String>> GUARDS = buildGuards(PROFILES);

    private PrintFieldProfile() {
    }

    /**
     * 单据表头的补充字段
     *
     * @param prop   字段在 extra 下的键（没有 path 时也是单据主表上的属性名）
     * @param path   单据详情数据里的路径，例如 finance.bankName（{@link com.huake.erp.print.doc.PrintLoader#detail}）；取主表属性时为空
     * @param name   中文名
     * @param nameEn 英文名
     * @param type   字段类型（text、date、number、image）
     * @param labels 编码值 → 详情里显示的文字；不是编码值时为空
     * @param guard  受控的 ERP 字段权限键（模块编码.字段编码），不受字段权限控制时为空
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Extra(String prop, String path, String name, String nameEn, String type,
                        Map<String, String> labels, String guard) {

        /**
         * 兼容旧 6 参构造（不受字段权限控制）
         *
         * @param prop   字段在 extra 下的键（没有 path 时也是单据主表上的属性名）
         * @param path   单据详情数据里的路径；取主表属性时为空
         * @param name   中文名
         * @param nameEn 英文名
         * @param type   字段类型（text、date、number、image）
         * @param labels 编码值 → 详情里显示的文字；不是编码值时为空
         */
        public Extra(String prop, String path, String name, String nameEn, String type, Map<String, String> labels) {
            this(prop, path, name, nameEn, type, labels, null);
        }
    }

    /**
     * 详情里的明细表
     *
     * @param path    单据详情数据里的路径，中间经过列表时逐层展开，例如 products.positionSelList
     * @param name    中文名
     * @param nameEn  英文名
     * @param columns 列（prop 为行数据上的属性名）
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ExtraList(String path, String name, String nameEn, List<Extra> columns) {

        /**
         * 打印数据里的键：路径里的「.」是字段路径分隔符，换成下划线
         *
         * @return 键
         */
        public String key() {
            return path.replace('.', '_');
        }
    }

    /**
     * 一张单据的字段调整
     *
     * @param rename 字段路径 → 名称
     * @param hide   不显示的字段路径
     * @param extra  补充字段
     * @param lists  补充明细表，没有时为空列表
     * @param guards 相对单据根键路径 → ERP 字段权限键（含特殊键 org.bank），没有时为空表
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Profile(Map<String, String> rename, Set<String> hide, List<Extra> extra,
                          List<ExtraList> lists, Map<String, String> guards) {

        /**
         * 规范化可选集合字段，兼容省略字段的旧 JSON
         */
        public Profile {
            rename = rename == null ? Map.of() : rename;
            hide = hide == null ? Set.of() : hide;
            extra = extra == null ? List.of() : extra;
            lists = lists == null ? List.of() : lists;
            guards = guards == null ? Map.of() : guards;
        }
    }

    /**
     * 单据的补充字段
     *
     * @param docCode 单据编码
     * @return 补充字段，没有时为空
     */
    public static List<Extra> extras(String docCode) {
        Profile p = PROFILES.get(docCode);
        return p == null ? List.of() : p.extra();
    }

    /**
     * 单据的补充明细表
     *
     * @param docCode 单据编码
     * @return 补充明细表，没有时为空
     */
    public static List<ExtraList> lists(String docCode) {
        Profile p = PROFILES.get(docCode);
        return p == null ? List.of() : p.lists();
    }

    /**
     * 单据在配置里声明的全部受控字段权限映射（合并 Profile.guards、带 guard 的 extra 与 extraLists 列）
     *
     * @param docCode 单据编码
     * @return 相对单据根键路径（或 org.*）→ ERP 字段权限键的不可变映射；没有受控字段时为空
     */
    public static Map<String, String> guards(String docCode) {
        return GUARDS.getOrDefault(docCode, Map.of());
    }

    /**
     * 把单据的字段调整应用到字段字典上
     *
     * @param docCode 单据编码
     * @param key     数据根键
     * @param dict    {@link SchemaGenerator} 生成的字段字典
     * @return 调整后的字段字典
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> apply(String docCode, String key, Map<String, Object> dict) {
        Profile p = PROFILES.get(docCode);
        if (p == null) {
            return dict;
        }
        List<Map<String, Object>> groups = new ArrayList<>((List<Map<String, Object>>) dict.get("groups"));
        for (Map<String, Object> g : groups) {
            String table = (String) g.get(KEY_TABLE);
            List<Map<String, Object>> fields = new ArrayList<>();
            for (Map<String, Object> f : (List<Map<String, Object>>) g.get(KEY_FIELDS)) {
                String path = table == null ? (String) f.get(KEY_CODE) : table + "." + f.get(KEY_CODE);
                if (!p.hide().contains(path)) {
                    if (p.rename().containsKey(path)) {
                        f.put("name", p.rename().get(path));
                    }
                    fields.add(f);
                }
            }
            g.put(KEY_FIELDS, fields);
        }
        if (!p.extra().isEmpty() && !groups.isEmpty()) {
            List<Map<String, Object>> head = (List<Map<String, Object>>) groups.get(0).get(KEY_FIELDS);
            for (Extra e : p.extra()) {
                Map<String, Object> f = new LinkedHashMap<>();
                f.put(KEY_CODE, key + "." + EXTRA + "." + e.prop());
                f.put("name", e.name());
                f.put("nameEn", e.nameEn());
                f.put("type", e.type());
                head.add(f);
            }
        }
        for (ExtraList list : lists(docCode)) {
            List<Map<String, Object>> fields = new ArrayList<>();
            for (Extra c : list.columns()) {
                Map<String, Object> f = new LinkedHashMap<>();
                f.put(KEY_CODE, c.prop());
                f.put("name", c.name());
                f.put("nameEn", c.nameEn());
                f.put("type", c.type());
                fields.add(f);
            }
            Map<String, Object> g = new LinkedHashMap<>();
            g.put("name", list.name());
            g.put("nameEn", list.nameEn());
            g.put(KEY_TABLE, key + ".extraLists." + list.key());
            g.put(KEY_FIELDS, fields);
            groups.add(g);
        }
        groups.removeIf(g -> ((List<?>) g.get(KEY_FIELDS)).isEmpty());
        dict.put("groups", groups);
        return dict;
    }

    private static Map<String, Map<String, String>> buildGuards(Map<String, Profile> profiles) {
        Map<String, Map<String, String>> result = new LinkedHashMap<>();
        profiles.forEach((docCode, p) -> {
            Map<String, String> out = new LinkedHashMap<>();
            p.guards().forEach((path, guard) -> {
                if (path != null && !path.isBlank() && guard != null && !guard.isBlank()) {
                    out.put(path, guard);
                }
            });
            for (Extra e : p.extra()) {
                if (e.guard() != null && !e.guard().isBlank()) {
                    out.put(EXTRA + "." + e.prop(), e.guard());
                }
            }
            for (ExtraList list : p.lists()) {
                if (list.columns() == null) {
                    continue;
                }
                String prefix = EXTRA_LISTS + "." + list.key() + ".";
                for (Extra c : list.columns()) {
                    if (c.guard() != null && !c.guard().isBlank()) {
                        out.put(prefix + c.prop(), c.guard());
                    }
                }
            }
            if (!out.isEmpty()) {
                result.put(docCode, Collections.unmodifiableMap(out));
            }
        });
        return result;
    }

    private static Map<String, Profile> load() {
        try (InputStream in = PrintFieldProfile.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("缺少 " + RESOURCE);
            }
            return new ObjectMapper().readValue(in, new TypeReference<>() {
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
