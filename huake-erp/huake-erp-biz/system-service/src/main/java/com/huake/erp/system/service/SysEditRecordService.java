package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.handler.MybatisEditRecordTableNameHandler;
import com.huake.erp.common.tools.util.ObjectAndFieldUtils;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditCode;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.annotation.SysBatchEdit;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.model.KeyValuePair;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysEditRecord;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysEditRecordReqVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysEditRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 修改记录表(SysEditRecord)表服务实现类
 *
 * @author kimi
 * @since 2023-02-13
 */
@Slf4j
@Service
public class SysEditRecordService extends ServiceImpl<SysEditRecordMapper, SysEditRecord> {
    /**
     * 数字正则：operate_type / plate_name 正常应存枚举value
     */
    private static final Pattern NUMBER_PATTERN = Pattern.compile("^\\d+$");
    @Resource
    private SysFileService fileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private MessageSource messageSource;

    /**
     * 查询
     *
     * @param reqVo 修改记录分页筛选入参
     * @return 查询结果
     */
    public BaseResult<Page<SysEditRecord>> getEditRecordByDataId(SysEditRecordReqVo reqVo) {
        Locale locale = UserLocaleContextHolder.getLocale();
        // 根据字段名称模糊搜索，匹配字段名称
        if (StrUtil.isNotBlank(reqVo.getKeyword())) {
            MybatisEditRecordTableNameHandler.setTablePrefix(TablePreFixEnum.getTablePreFixByTableNo(reqVo.getTableNo()));
            List<String> allFieldNames = baseMapper.selectFiledNamesByDataId(reqVo.getDataId());
            List<String> fieldNames = new ArrayList<>();
            for (String s : allFieldNames) {
                // 兜底：存量脏数据可能直接存中文，取不到i18n时回退原值，避免 NoSuchMessageException 导致接口500
                String cnFiledName = messageSource.getMessage(s, null, s, Locale.forLanguageTag("zh"));
                if (cnFiledName.contains(reqVo.getKeyword())) {
                    fieldNames.add(s);
                }
                String enFiledName = messageSource.getMessage(s, null, s, Locale.forLanguageTag("en"));
                if (enFiledName.contains(reqVo.getKeyword())) {
                    fieldNames.add(s);
                }
            }
            reqVo.setFieldNameList(fieldNames);
            if (CollUtil.isEmpty(fieldNames)) {
                return BaseResult.ofSuccess(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
            }
        }

        MybatisEditRecordTableNameHandler.setTablePrefix(TablePreFixEnum.getTablePreFixByTableNo(reqVo.getTableNo()));
        Page<SysEditRecord> sysEditRecords = baseMapper.queryPage(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        List<SysEditRecord> records = sysEditRecords.getRecords();
        List<Long> ids = records.stream().map(SysEditRecord::getId).toList();
        List<BizFileResp> bizFileResps = fileRelatedSearchService.queryFileRespByObj(ids, FileObjTypeEnum.EDIT_RECORD.getObjType());
        Map<String, BizFileResp> respMap = bizFileResps.stream()
                .collect(Collectors.toMap(f -> "" + f.getObjId() + f.getBizType(), Function.identity(), (p1, p2) -> p2));
        records.forEach(r -> {
            if (Objects.equals(r.getFieldType(), FieldTypeEnum.FILE.getType())) {
                String beforeKey = "" + r.getId() + FileBizTypeEnum.EDIT_RECORD_BEFORE.getBizType();
                if (respMap.containsKey(beforeKey)) {
                    r.setBeforeEdit(respMap.get(beforeKey).getFilePath());
                }
                String afterKey = "" + r.getId() + FileBizTypeEnum.EDIT_RECORD_AFTER.getBizType();
                if (respMap.containsKey(afterKey)) {
                    r.setAfterEdit(respMap.get(afterKey).getFilePath());
                }
            }
            // 以下三项均需兜底：存量脏数据（历史导入写死中文）会导致 i18n 取不到 / Integer.valueOf 抛异常，
            // 从而使整个修改记录接口500。取不到国际化时回退原值并告警，保证页面可正常展示。
            r.setFieldName(getI18nOrDefault(r.getFieldName(), r.getFieldName(), locale));
            r.setOperateType(convertOperateType(r.getOperateType(), locale));
            r.setPlateName(convertPlateName(r.getPlateName(), locale));

        });
        return BaseResult.ofSuccess(sysEditRecords);
    }

    /**
     * 取国际化文案，取不到时回退默认值（不抛 NoSuchMessageException）
     *
     * @param code         国际化key
     * @param defaultValue 取不到时的回退值
     * @param locale       语言
     * @return 国际化文案
     */
    private String getI18nOrDefault(String code, String defaultValue, Locale locale) {
        if (CharSequenceUtil.isBlank(code)) {
            return defaultValue;
        }
        return messageSource.getMessage(code, null, defaultValue, locale);
    }

    /**
     * 转换操作类型：枚举value → 国际化文案
     *
     * @param operateType 库中 operate_type
     * @param locale      语言
     * @return 展示文案
     */
    private String convertOperateType(String operateType, Locale locale) {
        if (CharSequenceUtil.isBlank(operateType)) {
            return operateType;
        }
        if (!NUMBER_PATTERN.matcher(operateType).matches()) {
            log.warn("[修改记录] operate_type 非枚举value，按原值展示: {}", operateType);
            return operateType;
        }
        return getI18nOrDefault(OperateTypeEnum.getI18nKeyByValue(Integer.valueOf(operateType)), operateType, locale);
    }

    /**
     * 转换板块名称：枚举value → 国际化文案
     *
     * @param plateName 库中 plate_name
     * @param locale    语言
     * @return 展示文案
     */
    private String convertPlateName(String plateName, Locale locale) {
        if (CharSequenceUtil.isBlank(plateName)) {
            return plateName;
        }
        if (!NUMBER_PATTERN.matcher(plateName).matches()) {
            // 存量脏数据直接存了中文板块名（如"基础信息"），按名称反查 i18nKey 兜底展示
            String i18nKey = PlateNameEnum.getI18nKeyByName(plateName);
            log.warn("[修改记录] plate_name 非枚举value，按名称反查i18nKey: {}", plateName);
            return CharSequenceUtil.isBlank(i18nKey) ? plateName : getI18nOrDefault(i18nKey, plateName, locale);
        }
        return getI18nOrDefault(PlateNameEnum.getI18nKeyByValue(plateName), plateName, locale);
    }


    /**
     * 保存
     *
     * @param sysEditRecordList list
     * @param tablePreFixEnum   表名
     */
    public void save(List<SysEditRecord> sysEditRecordList, TablePreFixEnum tablePreFixEnum) {
        MybatisEditRecordTableNameHandler.setTablePrefix(tablePreFixEnum.getTablePreFix());
        baseMapper.insertBatch(sysEditRecordList);
    }

    /**
     * 批量修改
     *
     * @param ids             主键信息
     * @param tablePreFixEnum 前缀
     */
    public void deleteByIds(List<Long> ids, TablePreFixEnum tablePreFixEnum) {
        MybatisEditRecordTableNameHandler.setTablePrefix(tablePreFixEnum.getTablePreFix());
        baseMapper.deleteByIds(ids);
    }

    /**
     * 批量
     *
     * @param oldList      旧数据集合
     * @param obj          新数据
     * @param sysBatchEdit 注解
     * @param user         当前用户
     */
    public void insertList(List<EditBase> oldList, Object obj, SysBatchEdit sysBatchEdit, SecurityUserInfo user) {
        if (CollUtil.isEmpty(oldList) || Objects.isNull(obj)) {
            return;
        }
        List<SysEditRecord> sysEditRecordList = new ArrayList<>();
        //通过类对象获取类字段，筛选修改需要记录的字段
        Field[] fields = ReflectUtil.getFields(obj.getClass(),
                field -> {
                    Object fieldValue = BeanUtil.getFieldValue(obj, field.getName());
                    return field.isAnnotationPresent(FieldName.class)
                            && Objects.nonNull(fieldValue)
                            && CharSequenceUtil.isNotBlank(String.valueOf(fieldValue));
                });
        if (ArrayUtil.isEmpty(fields)) {
            return;
        }

        List<BizFileReq> fileReqList = new ArrayList<>();
        oldList.forEach(oldObj -> {
            if (Objects.isNull(oldObj)) {
                return;
            }
            sysEditRecordList.addAll(buildEditRecordList(oldObj, obj, List.of(fields),
                    sysBatchEdit.operateType(), user, fileReqList));
        });
        if (CollUtil.isNotEmpty(sysEditRecordList)) {
            save(sysEditRecordList, sysBatchEdit.tablePreFix());
        }
        if (CollUtil.isNotEmpty(fileReqList)) {
            fileService.updateFileRelated(fileReqList);
        }
    }

    /**
     * 保存数据
     *
     * @param oldObj  旧数据
     * @param newObj  新数据
     * @param cla     类
     * @param sysEdit 注解信息
     * @param user    当前用户
     */
    public void insert(EditBase oldObj, EditBase newObj, Class<?> cla,
                       SysEdit sysEdit, SecurityUserInfo user) {
        if (Objects.isNull(oldObj) || Objects.isNull(newObj)) {
            return;
        }
        //通过类对象获取类字段，筛选修改需要记录的字段
        List<Field> fields = ObjectAndFieldUtils.getEditAllField(cla, CollUtil.newArrayList());

        List<BizFileReq> fileReqList = new ArrayList<>();
        List<SysEditRecord> sysEditRecordList = buildEditRecordList(oldObj, newObj, fields,
                sysEdit.operateType(), user, fileReqList);
        if (CollUtil.isNotEmpty(sysEditRecordList)) {
            save(sysEditRecordList, sysEdit.tablePreFix());
        }
        if (CollUtil.isNotEmpty(fileReqList)) {
            fileService.updateFileRelated(fileReqList);
        }
    }

    /**
     * 组装list
     *
     * @param oldObj      旧数据
     * @param newObj      新数据
     * @param fields      类
     * @param operateType 操作类型
     * @param user        当前用户
     * @return 组装结果
     */
    public List<SysEditRecord> buildEditRecordList(EditBase oldObj, Object newObj,
                                                   List<Field> fields, OperateTypeEnum operateType,
                                                   SecurityUserInfo user, List<BizFileReq> fileReqList) {
        List<SysEditRecord> sysEditRecordList = new ArrayList<>();
        // 获取数据id
        Long dataId = oldObj.getMId();
        // 获取数据id
        Class<? extends EditBase> objClass = oldObj.getClass();
        String dataCode = (String) ObjectAndFieldUtils.getAnnotationFirstField(objClass,
                oldObj, EditCode.class);
        //通过类对象获取类字段，筛选修改需要记录的字段
        for (Field editField : fields) {
            SysEditRecord sysEditRecord = null;
            // 获取原生字段
            Field field = ReflectUtil.getField(objClass, editField.getName());
            String i18nKey = objClass.getSimpleName() + "." + field.getName();
            FieldName fieldName = field.getAnnotation(FieldName.class);
            if (Objects.equals(FieldTypeEnum.KEY_VALUE_PAIR.getType(), fieldName.type().getType())) {
                Object oldFv = BeanUtil.getFieldValue(oldObj, field.getName());
                Object newFv = BeanUtil.getFieldValue(newObj, field.getName());
                if (oldFv instanceof KeyValuePair && newFv instanceof KeyValuePair) {
                    KeyValuePair oldKeyValuePair = (KeyValuePair) oldFv;
                    KeyValuePair newKeyValuePair = (KeyValuePair) newFv;
                    if (!Objects.equals(oldKeyValuePair.getKey(), newKeyValuePair.getKey())) {
                        sysEditRecord = buildEditRecord(oldKeyValuePair.getValue(), newKeyValuePair.getValue(), fieldName, i18nKey, operateType, user);
                    }
                } else {
                    // 兼容非 KeyValuePair 的枚举/编码字段（如 Integer 状态），回退字符串比较
                    String oldValue = oldFv == null ? null : String.valueOf(oldFv);
                    String newValue = newFv == null ? null : String.valueOf(newFv);
                    if (!CharSequenceUtil.equals(newValue, oldValue)) {
                        sysEditRecord = buildEditRecord(oldValue, newValue, fieldName, i18nKey, operateType, user);
                    }
                }
            } else {

                // 获取修改前的值和修改后的值（类型安全：String/Integer 等均转字符串，null 保持 null）
                Object oldFieldValue = BeanUtil.getFieldValue(oldObj, field.getName());
                Object newFieldValue = BeanUtil.getFieldValue(newObj, field.getName());
                String oldValue = oldFieldValue == null ? null : String.valueOf(oldFieldValue);
                String newValue = newFieldValue == null ? null : String.valueOf(newFieldValue);
                if (Objects.equals(FieldTypeEnum.STRING.getType(), fieldName.type().getType())) {
                    oldValue = "".equals(oldValue) ? null : oldValue;
                    newValue = "".equals(newValue) ? null : newValue;
                    if (!CharSequenceUtil.equals(newValue, oldValue)) {
                        sysEditRecord = buildEditRecord(oldValue, newValue, fieldName, i18nKey, operateType, user);
                    }
                }
                if (Objects.equals(FieldTypeEnum.FILE.getType(), fieldName.type().getType())) {
                    Long oldFileId = CharSequenceUtil.isBlank(oldValue) ? null : Long.valueOf(oldValue);
                    Long newFileId = CharSequenceUtil.isBlank(newValue) ? null : Long.valueOf(newValue);
                    if (!Objects.equals(oldFileId, newFileId)) {
                        sysEditRecord = buildEditRecord(oldValue, newValue, fieldName, i18nKey, operateType, user);
                        BizFileReq req = new BizFileReq()
                                .withObjType(FileObjTypeEnum.EDIT_RECORD.getObjType())
                                .withObjId(sysEditRecord.getId());
                        List<SysFileRelated> addFileList = new ArrayList<>();
                        if (Objects.nonNull(oldFileId)) {
                            addFileList.add(new SysFileRelated().withFileId(oldFileId).withBizType(FileBizTypeEnum.EDIT_RECORD_BEFORE.getBizType()));
                        }
                        if (Objects.nonNull(newFileId)) {
                            addFileList.add(new SysFileRelated().withFileId(newFileId).withBizType(FileBizTypeEnum.EDIT_RECORD_AFTER.getBizType()));
                        }
                        req.setAddFileList(addFileList);
                        fileReqList.add(req);
                    }
                }
                if (Objects.equals(FieldTypeEnum.COLL.getType(), fieldName.type().getType())) {

                    List<String> oldList = CharSequenceUtil.isBlank(oldValue)
                            ? CollUtil.newArrayList() : Arrays.stream(oldValue.split(StrPool.COMMA)).toList();
                    List<String> newList = CharSequenceUtil.isBlank(newValue)
                            ? CollUtil.newArrayList() : Arrays.stream(newValue.split(StrPool.COMMA)).toList();
                    if (!(CollUtil.containsAll(oldList, newList)
                            && CollUtil.containsAll(newList, oldList))) {
                        sysEditRecord = buildEditRecord(oldValue, newValue, fieldName, i18nKey, operateType, user);
                    }
                }
                if (Objects.equals(FieldTypeEnum.BIG_DECIMAL.getType(), fieldName.type().getType())) {

                    BigDecimal oldNum = CharSequenceUtil.isBlank(oldValue)
                            ? BigDecimal.ZERO : new BigDecimal(oldValue);
                    BigDecimal newNum = CharSequenceUtil.isBlank(newValue)
                            ? BigDecimal.ZERO : new BigDecimal(newValue);
                    if (oldNum.compareTo(newNum) != 0) {
                        sysEditRecord = buildEditRecord(oldValue, newValue, fieldName, i18nKey, operateType, user);
                    }
                }
            }

            if (Objects.nonNull(sysEditRecord)) {
                sysEditRecord.setDataId(dataId);
                sysEditRecordList.add(sysEditRecord);
            }
        }
        sysEditRecordList.forEach(ed -> ed.setDataCode(dataCode));
        return sysEditRecordList;
    }


    /**
     * 组装数据
     *
     * @param oldValue    旧数据
     * @param newValue    新数据
     * @param fieldName   字段
     * @param operateType 操作类型
     * @param user        当前用户
     * @return 组装好的数据
     */
    public SysEditRecord buildEditRecord(String oldValue, String newValue,
                                         FieldName fieldName,
                                         String i18nKey,
                                         OperateTypeEnum operateType,
                                         SecurityUserInfo user) {

        SysEditRecord sysEditRecord = new SysEditRecord();
        sysEditRecord.setOperateType(operateType.getValue().toString());
        sysEditRecord.setOperateBy(user.getUserId());
        sysEditRecord.setOperateName(user.getRealName());
        sysEditRecord.setOperateAccount(user.getUserNo());
        sysEditRecord.setOperateTime(new Date());
        sysEditRecord.setTenantId(user.getTenantId());
        sysEditRecord.setAfterEdit(newValue);
        sysEditRecord.setBeforeEdit(oldValue);
        sysEditRecord.setFieldName(i18nKey);
        sysEditRecord.setFieldType(fieldName.type().getType());
        sysEditRecord.setId(IdWorker.getId());
        // 填充板块名称
        sysEditRecord.setPlateName(fieldName.plateName().getValue().toString());
        return sysEditRecord;

    }

}
