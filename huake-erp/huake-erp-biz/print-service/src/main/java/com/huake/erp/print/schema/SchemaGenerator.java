package com.huake.erp.print.schema;

import com.huake.erp.print.common.PrintCommon;
import com.huake.erp.print.common.SealCode;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 从单据的打印数据类型生成 ql-print 的字段字典（格式见 ql-print server/catalog/fields.js）：
 * <ul>
 *     <li>单据上直接的 {@link PrintField} → 「单据信息」分组，路径 根键.字段；</li>
 *     <li>{@link PrintGroup} → 一个分组，路径 根键.组件.字段；</li>
 *     <li>{@link PrintList} → 列表分组（table 为列表路径，字段为相对路径）；</li>
 *     <li>所有单据共用的公司、制单人、打印信息、审批记录（{@link PrintCommon}）和印章。</li>
 * </ul>
 *
 * @author kian
 * @since 2026-11-02
 */
public final class SchemaGenerator {

    private static final String KEY_NAME = "name";
    private static final String KEY_NAME_EN = "nameEn";
    private static final String KEY_FIELDS = "fields";
    private static final String KEY_CODE = "code";

    private SchemaGenerator() {
    }

    /**
     * 生成一张单据的字段字典
     *
     * @param type   单据的打印数据类型
     * @param key    数据根键（字段路径的第一段）
     * @param name   单据中文名
     * @param nameEn 单据英文名
     * @return 字段字典
     */
    public static Map<String, Object> generate(Class<? extends Record> type, String key, String name, String nameEn) {
        List<Map<String, Object>> groups = new ArrayList<>();
        List<Map<String, Object>> copyFields = new ArrayList<>();
        List<Map<String, Object>> recordSources = new ArrayList<>();
        List<Map<String, Object>> maps = new ArrayList<>();
        addGroups(type, key, "单据信息", "Document", new Out(groups, copyFields, recordSources, maps));
        // 共用部分没有根键，路径从 org、preparer、meta、approvals 开始
        addGroups(PrintCommon.class, null, null, null, new Out(groups, copyFields, recordSources, maps));

        List<Map<String, Object>> seals = new ArrayList<>();
        for (SealCode seal : SealCode.values()) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put(KEY_CODE, seal.getCode());
            s.put(KEY_NAME, seal.getName());
            if (seal.getHint() != null) {
                s.put("hint", seal.getHint());
            }
            seals.add(s);
        }

        Map<String, Object> dict = new LinkedHashMap<>();
        dict.put(KEY_NAME, name);
        dict.put(KEY_NAME_EN, nameEn);
        dict.put("groups", groups);
        dict.put("columnSets", List.of());
        dict.put("seals", seals);
        dict.put("copyFields", copyFields);
        dict.put("recordSources", recordSources);
        if (!maps.isEmpty()) {
            dict.put("maps", maps);
        }
        return dict;
    }

    /**
     * 一个 record 的组件分成：直接字段（一组）、分组、列表
     *
     * @param type          record 类型
     * @param base          路径前缀，null 表示没有前缀
     * @param headName      直接字段所在分组的中文名，null 时不生成这一组
     * @param headNameEn    直接字段所在分组的英文名
     * @param out           输出：分组、标签份数字段、标签记录来源、键由数据决定的字段
     */
    private static void addGroups(Class<?> type, String base, String headName, String headNameEn, Out out) {
        List<Map<String, Object>> groups = out.groups();
        List<Map<String, Object>> copyFields = out.copyFields();
        List<Map<String, Object>> recordSources = out.recordSources();
        List<Map<String, Object>> headFields = new ArrayList<>();
        List<Map<String, Object>> later = new ArrayList<>();
        for (RecordComponent c : type.getRecordComponents()) {
            String path = join(base, c.getName());
            PrintField field = c.getAnnotation(PrintField.class);
            PrintGroup group = c.getAnnotation(PrintGroup.class);
            PrintList list = c.getAnnotation(PrintList.class);
            PrintMap map = c.getAnnotation(PrintMap.class);
            if (map != null) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put(KEY_CODE, path);
                m.put(KEY_NAME, map.name());
                m.put(KEY_NAME_EN, map.nameEn());
                if (!map.hint().isEmpty()) {
                    m.put("hint", map.hint());
                }
                out.maps().add(m);
            } else if (field != null) {
                headFields.add(field(type, c, path, field));
            } else if (group != null) {
                List<Map<String, Object>> fields = new ArrayList<>();
                flatten(c.getType(), path, fields);
                later.add(group(group.name(), group.nameEn(), null, fields));
            } else if (list != null) {
                Class<?> item = listItemType(c);
                List<Map<String, Object>> fields = new ArrayList<>();
                flatten(item, null, fields);
                later.add(group(list.name(), list.nameEn(), path, fields));
                // 标签的记录来源和份数字段：只有声明为标签记录来源的列表才有
                if (list.labelSource()) {
                    recordSources.add(Map.of(KEY_CODE, path, KEY_NAME, "每条" + list.name() + "一张"));
                    for (RecordComponent ic : item.getRecordComponents()) {
                        PrintField f = ic.getAnnotation(PrintField.class);
                        if (f != null && f.copies()) {
                            copyFields.add(Map.of(KEY_CODE, ic.getName(), KEY_NAME, f.name()));
                        }
                    }
                }
            }
        }
        if (headName != null && !headFields.isEmpty()) {
            groups.add(group(headName, headNameEn, null, headFields));
        }
        groups.addAll(later);
    }

    /** 分组里的字段：嵌套分组展开到同一组，路径继续拼接 */
    private static void flatten(Class<?> type, String base, List<Map<String, Object>> out) {
        for (RecordComponent c : type.getRecordComponents()) {
            String path = join(base, c.getName());
            PrintField field = c.getAnnotation(PrintField.class);
            if (field != null) {
                out.add(field(type, c, path, field));
            } else if (c.getAnnotation(PrintGroup.class) != null) {
                flatten(c.getType(), path, out);
            }
        }
    }

    private static Map<String, Object> field(Class<?> type, RecordComponent c, String code, PrintField f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(KEY_CODE, code);
        m.put(KEY_NAME, f.name());
        m.put(KEY_NAME_EN, f.nameEn());
        m.put("type", f.type().getCode());
        if (f.sum()) {
            m.put("sum", true);
        }
        if (f.en()) {
            requireEnComponent(type, c);
            m.put("en", true);
        }
        return m;
    }

    /** 标了 en 的字段，同一个 record 里必须有「组件名 + En」的 String 组件（启动时就报错，不等打印出空值） */
    private static void requireEnComponent(Class<?> type, RecordComponent c) {
        String enName = c.getName() + "En";
        boolean ok = Arrays.stream(type.getRecordComponents())
                .anyMatch(x -> x.getName().equals(enName) && x.getType() == String.class);
        if (!ok) {
            throw new IllegalArgumentException(type.getName() + "." + c.getName() + " 标了 en，缺少英文组件 String " + enName);
        }
    }

    private static Map<String, Object> group(String name, String nameEn, String table, List<Map<String, Object>> fields) {
        Map<String, Object> g = new LinkedHashMap<>();
        g.put(KEY_NAME, name);
        g.put(KEY_NAME_EN, nameEn);
        if (table != null) {
            g.put("table", table);
        }
        g.put(KEY_FIELDS, fields);
        return g;
    }

    /** List&lt;X&gt; 组件的元素类型，必须是 record */
    private static Class<?> listItemType(RecordComponent c) {
        Type t = c.getGenericType();
        if (t instanceof ParameterizedType p && p.getActualTypeArguments()[0] instanceof Class<?> item && item.isRecord()) {
            return item;
        }
        throw new IllegalArgumentException(c.getDeclaringRecord().getName() + "." + c.getName() + " 标了 @PrintList，类型必须是 List<record>");
    }

    private static String join(String base, String name) {
        return base == null ? name : base + "." + name;
    }

    /**
     * 生成字典时的输出
     *
     * @param groups        分组
     * @param copyFields    标签份数字段
     * @param recordSources 标签记录来源
     * @param maps          键由数据决定的字段
     */
    private record Out(List<Map<String, Object>> groups, List<Map<String, Object>> copyFields,
                       List<Map<String, Object>> recordSources, List<Map<String, Object>> maps) {
    }
}
