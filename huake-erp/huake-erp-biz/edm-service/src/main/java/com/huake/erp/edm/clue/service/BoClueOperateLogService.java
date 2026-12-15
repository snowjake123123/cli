package com.huake.erp.edm.clue.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.clue.dao.BoClueOperateLogMapper;
import com.huake.erp.edm.clue.dao.BoClueRelateOperateLogMapper;
import com.huake.erp.bo.dto.BoClueBaseDto;
import com.huake.erp.bo.dto.BoClueOperateLogReqDto;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.entity.BoClueOperateLog;
import com.huake.erp.bo.entity.BoClueRelateOperateLog;
import com.huake.erp.bo.enums.BoClueOperateTypeEnum;
import com.huake.erp.bo.enums.BoClueStageEnum;
import com.huake.erp.bo.enums.BoClueTraceStatusEnum;
import com.huake.erp.bo.vo.BoClueBaseVo;
import com.huake.erp.bo.vo.BoClueContactTypeValueVo;
import com.huake.erp.bo.vo.BoClueOperateLogVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.apache.commons.collections4.MapUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.CommonCachePrefix.SEPARATOR;
import static com.huake.erp.common.tools.util.ColumnUtil.fieldComparison;
import static com.huake.erp.crm.enums.CustomerLevelEnum.getLevelByValue;
import static com.huake.erp.bo.enums.BoClueOperateTypeEnum.CODE_LIST;
import static com.huake.erp.bo.enums.BoClueOperateTypeEnum.DETAILS_CODE;
import static com.huake.erp.bo.enums.BoClueOperateTypeEnum.getOperateContentByCode;
import static com.huake.erp.bo.enums.BoClueStageEnum.getStageEnum;
import static com.huake.erp.bo.enums.BoClueTraceStatusEnum.getTraceStatusEnum;
import static com.huake.erp.edm.clue.service.BoClueContactTypeValueService.getContactTypeCodeMap;
import static com.huake.erp.model.base.enums.GenderTypeEnum.getDescByVal;

/**
 * @Author: rex
 * @Description: 线索日志表 impl
 * @Date: 2025-03-05
 */
@Service("boClueOperateLogService")
public class BoClueOperateLogService extends ServiceImpl<BoClueOperateLogMapper, BoClueOperateLog> {

    @Resource
    private BoClueRelateOperateLogMapper boClueOperateKeyMapper;

    public Page<BoClueOperateLogVo> selectPageList(BoClueOperateLogReqDto condition) {
        setReqDto(condition);
        return baseMapper.selectPageList(new Page<>(condition.getPageNum(), condition.getPageSize()), condition);
    }

    public void setReqDto(BoClueOperateLogReqDto condition) {
        SecurityUserInfo user = SecurityUtil.getUser();
        condition.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(condition.getClueId()) || CollectionUtils.isNotEmpty(condition.getClueIds())) {
            condition.setOperateTypes(CollectionUtils.isNotEmpty(condition.getOperateTypes()) ? condition.getOperateTypes() :
                    DETAILS_CODE);
        } else {
            condition.setOperateTypes(CollectionUtils.isNotEmpty(condition.getOperateTypes()) ? setOperateTypes(condition.getOperateTypes()) :
                    CODE_LIST);
        }

    }

    //处理导入导出条数
    public List<Integer> setOperateTypes(List<Integer> operateTypes) {
        if (CollectionUtils.isNotEmpty(operateTypes) && (operateTypes.contains(BoClueOperateTypeEnum.IMPORT.getCode()) ||
                operateTypes.contains(BoClueOperateTypeEnum.IMPORT_NUMBER.getCode()))) {
            operateTypes.remove(BoClueOperateTypeEnum.IMPORT.getCode());
            operateTypes.remove(BoClueOperateTypeEnum.IMPORT_NUMBER.getCode());
            operateTypes.add(BoClueOperateTypeEnum.IMPORT_NUMBER.getCode());
        }
        if (CollectionUtils.isNotEmpty(operateTypes) && (operateTypes.contains(BoClueOperateTypeEnum.EXPORT.getCode()) ||
                operateTypes.contains(BoClueOperateTypeEnum.EXPORT_NUMBER.getCode()))) {
            operateTypes.remove(BoClueOperateTypeEnum.EXPORT.getCode());
            operateTypes.remove(BoClueOperateTypeEnum.EXPORT_NUMBER.getCode());
            operateTypes.add(BoClueOperateTypeEnum.EXPORT_NUMBER.getCode());
        }
        return operateTypes;
    }

    public List<DownListVo> getClueFunnelOperateType(BoClueOperateLogReqDto condition) {
        setReqDto(condition);
        return baseMapper.getClueFunnelOperateType(condition);
    }

    public List<DownListVo> getClueoFunnelPerateBy(BoClueOperateLogReqDto condition) {
        setReqDto(condition);
        return baseMapper.getClueoFunnelPerateBy(condition);
    }

    public void insertBatch(List<BoClueBase> clueBases, BoClueOperateTypeEnum operateTypeEnum, String operateContent, Date now,
                            SecurityUserInfo user) {
        if (CollUtil.isEmpty(clueBases)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        List<BoClueOperateLog> records = new ArrayList<>();
        for (BoClueBase clueBase : clueBases) {
            BoClueOperateLog operateLog = new BoClueOperateLog();
            operateLog.setId(IdWorker.getId());
            operateLog.setClueId(clueBase.getClueId());
            operateLog.setOperateType(operateTypeEnum.getCode());
            operateLog.setOperateContent(operateContent);
            operateLog.setOperateBy(user.getUserId());
            operateLog.setOperateName(user.getRealName());
            operateLog.setCreateTime(now);
            operateLog.setOrgId(user.getOrgId());
            operateLog.setTenantId(user.getTenantId());
            records.add(operateLog);
        }
        baseMapper.insertBatch(records);
    }

    public void updateBatch(BoClueBaseVo clueBase, BoClueBaseDto dto,
                            BoClueOperateTypeEnum operateTypeEnum, Date now,
                            SecurityUserInfo user, List<String> fieldList, Boolean isContact) {
        List<BoClueOperateLog> records = new ArrayList<>();
        if (Objects.isNull(clueBase) || Objects.isNull(dto)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Map<String, Map<String, String>> fieldComparisonMap = fieldComparison(clueBase.toDto(), dto, fieldList);
        updateOperateLog(clueBase.getClueId(), records, fieldComparisonMap, operateTypeEnum, now, user);
        Map<String, BoClueContactTypeValueVo> typeCodeMap = getContactTypeCodeMap(clueBase.getContactTypeList());
        List<BoClueContactTypeValueVo> contactValueList = dto.toContactTypeValueVo();
        if (CollectionUtils.isNotEmpty(contactValueList)) {
            for (BoClueContactTypeValueVo clueContact : contactValueList) {
                if (!Objects.isNull(clueContact) && typeCodeMap.containsKey(clueContact.getContactTypeCode())) {
                    //修改
                    BoClueContactTypeValueVo newClueContact = typeCodeMap.get(clueContact.getContactTypeCode());
                    Map<String, Map<String, String>> stringMap = fieldComparison(clueContact, newClueContact, fieldList);
                    setValueType(stringMap, newClueContact);
                    updateOperateLog(clueBase.getClueId(), records, stringMap, operateTypeEnum, now, user);
                    typeCodeMap.remove(clueContact.getContactTypeCode());
                } else {
                    //添加
                    operateLog(clueBase.getClueId(), records, clueContact, operateTypeEnum, now, user, "新增");
                }
            }
        }
        //isContact 是否记录修改联系人
        if (MapUtils.isNotEmpty(typeCodeMap) && isContact) {
            for (Map.Entry<String, BoClueContactTypeValueVo> outerEntry : typeCodeMap.entrySet()) {
                //删除
                operateLog(clueBase.getClueId(), records, outerEntry.getValue(), operateTypeEnum, now, user, "删除");
            }
        }
        if (CollectionUtils.isNotEmpty(records)) {
            baseMapper.insertBatch(records);
        }
    }

    public static void updateOperateLog(Long clueId, List<BoClueOperateLog> records,
                                        Map<String, Map<String, String>> fieldComparisonMap,
                                        BoClueOperateTypeEnum operateTypeEnum, Date now, SecurityUserInfo user) {
        if (Objects.isNull(clueId) || MapUtils.isEmpty(fieldComparisonMap)) {
            return;
        }
        for (Map.Entry<String, Map<String, String>> outerEntry : fieldComparisonMap.entrySet()) {
            String outerKey = outerEntry.getKey();
            Map<String, String> innerMap = outerEntry.getValue();
            String innerKey = null;
            String innerValue = null;
            for (Map.Entry<String, String> innerEntry : innerMap.entrySet()) {
                innerKey = innerEntry.getKey();
                innerValue = innerEntry.getValue();
            }
            BoClueOperateLog operateLog = new BoClueOperateLog();
            operateLog.setBeforeEdit(innerKey);
            operateLog.setAfterEdit(innerValue);
            List<String> oList = getValue(outerKey, innerKey, innerValue);
            outerKey = oList.get(NumberConstants.ZERO);
            innerKey = oList.get(NumberConstants.ONE);
            innerValue = oList.get(NumberConstants.TWO);
            operateLog.setOperateContent(getOperateContentByCode(operateTypeEnum.getCode(),
                    !Objects.isNull(outerKey) ? outerKey : "",
                    !Objects.isNull(innerKey) ? innerKey : "", !Objects.isNull(innerValue) ? innerValue : ""));
            operateLog.setFieldName(outerKey);
            setOperateLog(clueId, operateLog, operateTypeEnum, now, user);
            records.add(operateLog);
        }
    }

    public static void operateLog(Long clueId, List<BoClueOperateLog> records,
                                  BoClueContactTypeValueVo contactTypeValue,
                                  BoClueOperateTypeEnum operateTypeEnum, Date now, SecurityUserInfo user, String operateStr) {
        if (Objects.isNull(clueId) || Objects.isNull(contactTypeValue)) {
            return;
        }
        String outerKey = contactTypeValue.getAuxName();
        String innerKey = contactTypeValue.getValue();
        String innerValue = null;
        String str = StrUtil.format(operateStr + "{}：{}", StringUtils.isNotEmpty(outerKey) ? outerKey : "",
                StringUtils.isNotEmpty(innerKey) ? innerKey : "");
        BoClueOperateLog operateLog = new BoClueOperateLog();
        operateLog.setBeforeEdit(innerKey);
        operateLog.setAfterEdit(innerValue);
        operateLog.setOperateContent(str);
        operateLog.setFieldName(outerKey);
        setOperateLog(clueId, operateLog, operateTypeEnum, now, user);
        records.add(operateLog);
    }

    public static void setOperateLog(Long clueId, BoClueOperateLog operateLog, BoClueOperateTypeEnum operateTypeEnum,
                                     Date now, SecurityUserInfo user) {
        operateLog.setId(IdWorker.getId());
        operateLog.setClueId(clueId);
        operateLog.setOperateType(operateTypeEnum.getCode());

        operateLog.setOperateBy(user.getUserId());
        operateLog.setOperateName(user.getRealName());
        operateLog.setCreateTime(now);
        operateLog.setOrgId(user.getOrgId());
        operateLog.setTenantId(user.getTenantId());
    }

    public static List<String> getValue(String outerKey, String innerKey, String innerValue) {
        List<String> list = new ArrayList<>();
        if (outerKey.contains(SEPARATOR + NumberConstants.ZERO)) {
            //线索阶段
            outerKey = outerKey.substring(NumberConstants.ZERO, outerKey.length() - NumberConstants.TWO);
            BoClueStageEnum enInnerkey = StringUtils.isNotEmpty(innerKey) ? getStageEnum(Integer.valueOf(innerKey)) : null;
            BoClueStageEnum enInnerValue = StringUtils.isNotEmpty(innerValue) ? getStageEnum(Integer.valueOf(innerValue)) : null;
            innerKey = !Objects.isNull(enInnerkey) ? enInnerkey.getDesc() : innerKey;
            innerValue = !Objects.isNull(enInnerValue) ? enInnerValue.getDesc() : innerValue;
        } else if (outerKey.contains(SEPARATOR + NumberConstants.ONE)) {
            //线索阶段
            outerKey = outerKey.substring(NumberConstants.ZERO, outerKey.length() - NumberConstants.TWO);
            BoClueTraceStatusEnum enInnerkey = StringUtils.isNotEmpty(innerKey) ? getTraceStatusEnum(Integer.valueOf(innerKey)) : null;
            BoClueTraceStatusEnum enInnerValue = StringUtils.isNotEmpty(innerValue) ? getTraceStatusEnum(Integer.valueOf(innerValue)) : null;
            innerKey = !Objects.isNull(enInnerkey) ? enInnerkey.getDesc() : innerKey;
            innerValue = !Objects.isNull(enInnerValue) ? enInnerValue.getDesc() : innerValue;
        } else if (outerKey.contains(SEPARATOR + NumberConstants.TWO)) {
            //等级
            outerKey = outerKey.substring(NumberConstants.ZERO, outerKey.length() - NumberConstants.TWO);
            String enInnerkey = StringUtils.isNotEmpty(innerKey) ? getLevelByValue(Integer.valueOf(innerKey)) : null;
            String enInnerValue = StringUtils.isNotEmpty(innerValue) ? getLevelByValue(Integer.valueOf(innerValue)) : null;
            innerKey = !Objects.isNull(enInnerkey) ? enInnerkey : innerKey;
            innerValue = !Objects.isNull(enInnerValue) ? enInnerValue : innerValue;
        } else if (outerKey.contains(SEPARATOR + NumberConstants.THREE)) {
            //男女
            outerKey = outerKey.substring(NumberConstants.ZERO, outerKey.length() - NumberConstants.TWO);
            String enInnerkey = StringUtils.isNotEmpty(innerKey) ? getDescByVal(Integer.valueOf(innerKey)) : null;
            String enInnerValue = StringUtils.isNotEmpty(innerValue) ? getDescByVal(Integer.valueOf(innerValue)) : null;
            innerKey = !Objects.isNull(enInnerkey) ? enInnerkey : innerKey;
            innerValue = !Objects.isNull(enInnerValue) ? enInnerValue : innerValue;
        }
        list.add(outerKey);
        list.add(innerKey);
        list.add(innerValue);
        return list;
    }

    public static Map<String, Map<String, String>> setValueType(Map<String, Map<String, String>> stringMap, BoClueContactTypeValueVo newClueContact) {
        if (MapUtils.isEmpty(stringMap)) {
            return stringMap;
        }
        for (Map.Entry<String, Map<String, String>> outerEntry : stringMap.entrySet()) {
            Map<String, String> map = new HashMap<>();
            Map.Entry<String, String> firstEntry = outerEntry.getValue().entrySet().iterator().next();
            map.put(firstEntry.getValue(), firstEntry.getKey());
            stringMap.remove(outerEntry.getKey());
            stringMap.put(newClueContact.getAuxName(), map);
        }
        return stringMap;
    }

    //此方法 导入导出 用
    public void insertLogImportExport(List<BoClueBase> clueBases, BoClueOperateTypeEnum operateTypeEnum, Date now,
                                      SecurityUserInfo user, Long clueId) {
        BoClueOperateLog operateLog = new BoClueOperateLog();
        operateLog.setId(IdWorker.getId());
        operateLog.setClueId(clueId);
        operateLog.setOperateType(operateTypeEnum.getCode());
        operateLog.setBeforeEdit(String.valueOf(clueBases.size()));
        operateLog.setOperateContent(getOperateContentByCode(operateTypeEnum.getCode(), clueBases.size()));
        operateLog.setOperateBy(user.getUserId());
        operateLog.setOperateName(user.getRealName());
        operateLog.setCreateTime(now);
        operateLog.setOrgId(user.getOrgId());
        operateLog.setTenantId(user.getTenantId());
        baseMapper.insert(operateLog);
        boClueOperateKeyMapper.insertBatch(clueBases.stream().map(base -> {
                    BoClueRelateOperateLog operateKey = new BoClueRelateOperateLog();
                    operateKey.setId(IdWorker.getId());
                    operateKey.setClueId(base.getClueId());
                    operateKey.setOperateRecordId(operateLog.getId());
                    return operateKey;
                }).collect(Collectors.toList())
        );
    }
}
