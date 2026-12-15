package com.huake.erp.common.tools.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ClassUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.annotation.FieldComparison;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.ResultCode;
import org.springframework.util.ReflectionUtils;

import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import static com.huake.erp.model.base.constants.CharacterConstants.PLUS;

/**
 * Java8通过Function函数获取字段名称(获取实体类的字段名称)
 *
 * @author wangkai
 * @since 2023-05-25
 */
public final class ColumnUtil {
    private ColumnUtil() {
    }

    /**
     * 下划线命名校验正则
     */
    private static final Pattern UNDERLINE_PATTERN = Pattern.compile("^[a-zA-Z]+\\d*(_+[a-zA-Z0-9]+){1,10}$");

    // 邮箱正则表达式
    private static final Pattern STRICT_PATTERN = Pattern.compile("^(?=.{1,64}@)[A-Za-z0-9_-]+(\\.[A-Za-z0-9_-]+)*@"
            + "[^-][A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*(\\.[A-Za-z]{2,})$");

    /**
     * 根据属性名获取get方法
     *
     * @param fieldName 属性名
     * @return get方法
     */
    public static String getGetterMethodName(String fieldName) {
        String fName = fieldName;
        if (UNDERLINE_PATTERN.matcher(fName).matches()) {
            // 下划线格式，转驼峰
            fName = CharSequenceUtil.toCamelCase(fName);
        }
        // 首字母大写
        fName = CharSequenceUtil.upperFirst(fName);
        return CharSequenceUtil.format("get{}", fName);
    }

    /**
     * 获取实体类的字段名称(实体声明的字段名称)
     *
     * @param fns 参数
     * @param <T> T
     * @return 字段名集合
     */
    @SafeVarargs
    public static <T, R> List<String> getFieldNames(SFunction<T, ? extends R>... fns) {
        if (fns == null || fns.length == 0) {
            return new ArrayList<>();
        }
        List<SFunction<T, ? extends R>> colList = CollUtil.toList(fns);
        return colList.stream().map(ColumnUtil::getFieldName).toList();
    }

    /**
     * 获取实体类的字段名称(实体声明的字段名称)
     *
     * @param fns 参数
     * @param <T> T
     * @return 字段名集合
     */
    @SafeVarargs
    public static <T, R> List<String> getFieldNamesToUnderlineCase(SFunction<T, ? extends R>... fns) {
        List<String> list = getFieldNames(fns);
        return list.stream().map(CharSequenceUtil::toUnderlineCase).toList();
    }

    /**
     * 获取实体类的字段名称(实体声明的字段名称)
     *
     * @param fn  参数
     * @param <T> T
     * @return 字段名集合
     */

    public static <T, R> String getFieldName(SFunction<T, ? extends R> fn) {
        SerializedLambda serializedLambda = getSerializedLambda(fn);
        // 从lambda信息取出field等
        String fieldName = serializedLambda.getImplMethodName().substring("get".length());
        fieldName = fieldName.replaceFirst(fieldName.charAt(0) + "", (fieldName.charAt(0) + "")
                .toLowerCase());
        return fieldName;
    }

    /**
     * 获取Class
     *
     * @param fn  参数
     * @param <T> T
     * @param <R> R
     * @param <N> N
     * @return Class
     */
    public static <T, R, N> Class<N> getClass(SFunction<T, ? extends R> fn) {
        SerializedLambda serializedLambda = getSerializedLambda(fn);
        return ClassUtil.loadClass(serializedLambda.getImplClass());
    }

    /**
     * 获取实体类的字段名称(实体声明的字段名称)
     *
     * @param fn  参数
     * @param <T> T
     * @return 字段名集合
     */
    public static <T, R> String getFieldNameToUnderlineCase(SFunction<T, ? extends R> fn) {
        return CharSequenceUtil.toUnderlineCase(getFieldName(fn));
    }

    /**
     * 序列化lambda
     *
     * @param fn  参数
     * @param <T> T
     * @return 序列化的lambda信息
     */
    private static <T, R> SerializedLambda getSerializedLambda(SFunction<T, ? extends R> fn) {
        // 从function取出序列化方法
        Method writeReplaceMethod;
        try {
            writeReplaceMethod = fn.getClass().getDeclaredMethod("writeReplace");
        } catch (NoSuchMethodException e) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }

        try {
            ReflectionUtils.makeAccessible(writeReplaceMethod);
            return (SerializedLambda) writeReplaceMethod.invoke(fn);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * 获取 Entity 的主键字段名
     *
     * @param clazz Entity Class
     * @return 字段名
     */
    public static String getPkId(Class<?> clazz) {
        // 从当前类开始，向上遍历父类层次结构
        Class<?> currentClass = clazz;
        while (currentClass != null && currentClass != Object.class) {
            Field[] fields = currentClass.getDeclaredFields();
            for (Field field : fields) {
                if (field.isAnnotationPresent(TableId.class)) {
                    return field.getName();
                }
            }
            currentClass = currentClass.getSuperclass();
        }
        return null;
    }

    /**
     * 获取Entity的主键字段名
     *
     * @param clazz Entity Class
     * @return 字段名
     */
    public static String getPkIdToUnderlineCase(Class<?> clazz) {
        String idName = getPkId(clazz);
        if (CharSequenceUtil.isBlank(idName)) {
            return idName;
        }
        return CharSequenceUtil.toUnderlineCase(idName);
    }

    /**
     * 获取 Entity 的主键字段名（找不到按照父类去找）
     *
     * @param clazz Entity Class
     * @return 字段名
     */
    public static String getSuperPkId(Class<?> clazz) {
        // 从当前类开始，向上遍历父类层次结构
        Class<?> currentClass = clazz;
        while (currentClass != null && currentClass != Object.class) {
            String idName = getPkId(clazz);
            if (StringUtils.isNotBlank(idName)) {
                return CharSequenceUtil.toUnderlineCase(idName);
            }
            currentClass = currentClass.getSuperclass();
        }
        return null;
    }

    /**
     * 记录字段的改动
     *
     * @param oldObj 旧对象
     * @param newObj 新对象
     */
    public static Map<String, Map<String, String>> fieldComparison(Object oldObj, Object newObj, List<String> fieldList) {
        if (oldObj == null || (newObj != null && !oldObj.getClass().equals(newObj.getClass()))) {
            throw new IllegalArgumentException("对象不能为空，且类型必须相同");
        }
        Map<String, Map<String, String>> changes = new HashMap<>();
        Class<?> clazz = oldObj.getClass();

        // 从当前类开始，向上遍历父类层次结构
        Class<?> currentClass = clazz;
        while (currentClass != null && currentClass != Object.class) {
            Field[] fields = currentClass.getDeclaredFields();
            for (Field field : fields) {
                if (field.isAnnotationPresent(FieldComparison.class)) {
                    field.setAccessible(true);
                    FieldComparison annotation = field.getAnnotation(FieldComparison.class);
                    String fieldName = annotation.valueName().isEmpty() ? field.getName() : annotation.valueName();
                    if (CollectionUtils.isNotEmpty(fieldList) && StringUtils.isNotEmpty(fieldName) &&
                            !fieldList.contains(fieldName.substring(fieldName.length() - NumberConstants.TWO))) {
                        continue;
                    }
                    try {
                        String oldValue = Objects.isNull(oldObj) || Objects.isNull(field.get(oldObj)) ? null : field.get(oldObj).toString();
                        String newValue = Objects.isNull(newObj) || Objects.isNull(field.get(newObj)) ? null : field.get(newObj).toString();
                        // 比较字段值是否发生变化
                        if (!isEqual(newValue, oldValue)) {
                            Map<String, String> map = new HashMap<>();
                            map.put(oldValue, newValue);
                            changes.put(fieldName, map);
                        }
                    } catch (IllegalAccessException e) {
                        e.printStackTrace();
                    }
                }
            }
            currentClass = currentClass.getSuperclass();
        }
        return changes;
    }

    /**
     * 比较两个值
     *
     * @param oldValue 旧值
     * @param newValue 新值
     * @return 是否相等
     */
    private static boolean isEqual(Object oldValue, Object newValue) {
        if (oldValue instanceof String) {
            oldValue = StringUtils.isNotEmpty(oldValue.toString()) ?
                    oldValue.toString() : null;
        }
        if (newValue instanceof String) {
            newValue = StringUtils.isNotEmpty(newValue.toString()) ?
                    newValue.toString() : null;
        }
        if (oldValue == null && newValue == null) {
            return true;
        }
        if ((Objects.isNull(oldValue) && !Objects.isNull(newValue)) ||
                (!Objects.isNull(oldValue) && Objects.isNull(newValue)) || (oldValue == null || newValue == null)) {
            return false;
        }
        // 处理基本数据类型的比较
        if (oldValue instanceof Number && newValue instanceof Number) {
            return ((Number) oldValue).doubleValue() == ((Number) newValue).doubleValue();
        }
        if (oldValue instanceof Character && newValue instanceof Character) {
            return (oldValue).equals(newValue);
        }
        if (oldValue instanceof Boolean && newValue instanceof Boolean) {
            return (oldValue).equals(newValue);
        }
        return oldValue.equals(newValue);
    }

    /**
     * 严格的邮箱格式校验（包含顶级域名校验）
     *
     * @param email 待校验邮箱地址
     * @return 是否有效
     */
    public static boolean isStrictValid(String email) {
        if (StringUtils.isBlank(email)) {
            return false;
        }
        return STRICT_PATTERN.matcher(email).matches();
    }

    //字符串添加“+”号
    public static String addPlus(String str) {
        if (StringUtils.isBlank(str)) {
            return str;
        }
        str = replacePlus(str);
        if (str.startsWith(PLUS)) {
            return str;
        }
        return PLUS + str;
    }

    //字符串replace“+”号
    public static String replacePlus(String str) {
        if (StringUtils.isBlank(str)) {
            return str;
        }
        if (str.startsWith(PLUS)) {
            return str.replaceFirst("^\\" + PLUS + PLUS, "");
        }
        return str;
    }

}

