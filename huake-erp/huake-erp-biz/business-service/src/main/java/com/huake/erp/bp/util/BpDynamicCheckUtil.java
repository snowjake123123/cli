package com.huake.erp.bp.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.bp.vo.req.BpArchivesContactData;
import com.huake.erp.bp.vo.req.BpArchivesContactExportVo;
import com.huake.erp.bp.vo.req.BpRebeeSupplierArchivesBaseData;
import com.huake.erp.bp.vo.req.BpSupplierArchivesBaseData;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.GenderTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.user.util.ExcelUtil;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 业务伙伴导入动态校验公共字段工具类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-11
 */
@Component
public class BpDynamicCheckUtil extends ExcelImportValidUtil<ContactTypeFiledValue> {

    /**
     * 导入联系人资料校验服务
     */
    @Resource
    private BpContactImportValidUtil contactImportValidUtil;
    /**
     * 联系人联系类型服务
     */
    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;
    /**
     * 联系人服务
     */
    @Resource
    private SysContactService contactService;

    /**
     * 设置联系人联系方式
     *
     * @param i                      联系人导入数据
     * @param contactTypeFiledValues 联系人联系方式
     */
    public void setContactMode(Long contactId,
                               BpSupplierArchivesBaseData i,
                               List<ContactTypeFiledValue> contactTypeFiledValues,
                               Map<String, MAuxiliary> mAuxiliaryMap, SecurityUserInfo user) {
        if (CharSequenceUtil.isNotEmpty(i.getContactTelephone())) {
            buildContactTypeFiledValue(i.getContactTelephone(),
                    contactTypeFiledValues,
                    mAuxiliaryMap.get(ContactTypeCodeConstants.LANDLINE_PHONE),
                    contactId, user);
        }
    }

    /**
     * 设置联系人联系方式（rebee）
     *
     * @param i                      联系人导入数据
     * @param contactTypeFiledValues 联系人联系方式
     */
    public void setContactMode(Long contactId,
                               BpRebeeSupplierArchivesBaseData i,
                               List<ContactTypeFiledValue> contactTypeFiledValues,
                               Map<String, MAuxiliary> mAuxiliaryMap, SecurityUserInfo user) {
        if (CharSequenceUtil.isNotEmpty(i.getContactTelephone())) {
            buildContactTypeFiledValue(i.getContactTelephone(),
                    contactTypeFiledValues,
                    mAuxiliaryMap.get(ContactTypeCodeConstants.LANDLINE_PHONE),
                    contactId, user);
        }
        if (CharSequenceUtil.isNotEmpty(i.getPhone())) {
            buildContactTypeFiledValue(i.getPhone(),
                    contactTypeFiledValues,
                    mAuxiliaryMap.get(ContactTypeCodeConstants.PHONE),
                    contactId, user);
        }
        if (CharSequenceUtil.isNotEmpty(i.getTradeManager())) {
            buildContactTypeFiledValue(i.getTradeManager(),
                    contactTypeFiledValues,
                    mAuxiliaryMap.get(ContactTypeCodeConstants.TRADE_MANAGER),
                    contactId, user);
        }
        if (CharSequenceUtil.isNotEmpty(i.getSkype())) {
            buildContactTypeFiledValue(i.getSkype(),
                    contactTypeFiledValues,
                    mAuxiliaryMap.get(ContactTypeCodeConstants.SKYPE),
                    contactId, user);
        }
        if (CharSequenceUtil.isNotEmpty(i.getQq())) {
            buildContactTypeFiledValue(i.getQq(),
                    contactTypeFiledValues,
                    mAuxiliaryMap.get(ContactTypeCodeConstants.QQ),
                    contactId, user);
        }
    }

    /**
     * 构建联系人联系方式
     *
     * @param contactMode            联系方式
     * @param contactTypeFiledValues 联系方式集合
     * @param mAuxiliary             联系类型编码
     */
    private void buildContactTypeFiledValue(String contactMode,
                                            List<ContactTypeFiledValue> contactTypeFiledValues,
                                            MAuxiliary mAuxiliary,
                                            Long contactId,
                                            SecurityUserInfo user) {
        if (ObjectUtil.isNotNull(mAuxiliary)) {
            ContactTypeFiledValue filedValue = new ContactTypeFiledValue();
            if (ObjectUtil.isNotNull(contactId)) {
                filedValue.setContactId(contactId);
            }
            filedValue.setModuleName(ModuleConstants.BP);
            filedValue.setAuxId(mAuxiliary.getId());
            filedValue.setAuxName(mAuxiliary.getCnName());
            filedValue.setContactTypeCode(mAuxiliary.getContactTypeCode());
            filedValue.setValue(contactMode);
            filedValue.setOrgId(user.getOrgId());
            filedValue.setTenantId(user.getTenantId());
            if (ContactTypeCodeConstants.PHONE_TYPE.contains(filedValue.getContactTypeCode())) {
                filedValue.setCleanValue(SysContactService.cleanContactPhone(filedValue.getValue()));
            }
            contactTypeFiledValues.add(filedValue);
        }
    }

    /**
     * 校验非必填字段长度并拼接错误信息
     *
     * @param data    导入数据
     * @param colName 字段名称
     * @param length  长度规则
     * @param msg     错误信息
     */
    public void verifyLength(String data, String colName, Integer length, StringBuilder msg) {
        BaseResult<Object> result = validLength(data, colName, length);
        if (!result.isSuccess()) {
            msg.append(result.getMsg());
        }
    }

    /**
     * 业务伙伴联系人导入
     *
     * @param file     导入文件
     * @param response 响应
     * @return 导入数据集合
     */
    public List<BpArchivesContactData> getArchivesContactData(MultipartFile file, HttpServletResponse response) {
        ExcelImportVo importContactVo = new ExcelImportVo();
        importContactVo.setClazz(BpArchivesContactData.class);
        importContactVo.setDataRowIndex(6);
        importContactVo.setSheetNo(1);
        return ExcelImportUtil.read(file, importContactVo, contactImportValidUtil, response);
    }

    /**
     * 数据导出
     *
     * @param excelWriter 写入excel
     * @param index       sheet页
     * @param baseList    需要写入的数据
     */
    public void writeSheet(ExcelWriter excelWriter, int index, List<?> baseList) {
        // 写入模板文件的第一个sheet 索引0
        WriteSheet writeSheet = EasyExcelFactory.writerSheet(index)
                .relativeHeadRowIndex(NumberConstants.ZERO)
                .build();
        excelWriter.write(baseList, writeSheet);
    }

    @NotNull
    public List<BpArchivesContactExportVo> getArchivesContactExportVos(Set<String> moduleIds,
                                                                       Map<String, String> moduleMap) {
        List<SysContact> contactList = contactService.list(new LambdaQueryWrapper<SysContact>()
                .eq(SysContact::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(SysContact::getModuleId, moduleIds));
        Set<Long> contactIds = contactList.stream().map(SysContact::getContactId).collect(Collectors.toSet());
        List<BpArchivesContactExportVo> contactExportVos = new LinkedList<>();
        if (CollUtil.isNotEmpty(contactIds)) {
            List<ContactTypeFiledValue> contactTypeList = contactTypeFiledValueService
                    .list(new LambdaQueryWrapper<ContactTypeFiledValue>()
                            .in(ContactTypeFiledValue::getContactId, contactIds));
            contactList.forEach(i -> {
                BpArchivesContactExportVo contactExportVo = new BpArchivesContactExportVo();
                contactExportVo.setArchivesCode(moduleMap.get(i.getModuleId().toString()));
                contactExportVo.setContactName(i.getContactName());
                if (Objects.nonNull(i.getSex())) {
                    contactExportVo.setSex(GenderTypeEnum.getDescByVal(Integer.valueOf(i.getSex())));
                } else {
                    contactExportVo.setSex(GenderTypeEnum.UN_KNOW.getDesc());
                }
                contactExportVo.setDuty(i.getDuty());
                contactExportVo.setCommonMail(i.getCommonMail());
                contactTypeList.forEach(e -> {
                    if (i.getContactId().equals(e.getContactId())) {
                        buildContactInformation(e, contactExportVo);
                    }
                });
                contactExportVos.add(contactExportVo);
            });
        }
        return contactExportVos;
    }

    /**
     * 封装联系人联系方式
     *
     * @param e               联系方式对象
     * @param contactExportVo 导出数据对象
     */
    private void buildContactInformation(ContactTypeFiledValue e, BpArchivesContactExportVo contactExportVo) {
        if (ContactTypeCodeConstants.LANDLINE_PHONE.equals(e.getContactTypeCode())) {
            contactExportVo.setTelephone(e.getValue());
        }
        if (ContactTypeCodeConstants.PHONE.equals(e.getContactTypeCode())) {
            contactExportVo.setPhone(e.getValue());
        }
        if (ContactTypeCodeConstants.WECHAT.equals(e.getContactTypeCode())) {
            contactExportVo.setWechat(e.getValue());
        }
        if (ContactTypeCodeConstants.QQ.equals(e.getContactTypeCode())) {
            contactExportVo.setQq(e.getValue());
        }
        if (ContactTypeCodeConstants.DING_TALK.equals(e.getContactTypeCode())) {
            contactExportVo.setDingTalk(e.getValue());
        }
    }

    /**
     * 获取导出对象
     *
     * @param fileName 文件名称
     * @param response 响应对象
     * @return 导出对象
     * @throws IOException io异常
     */
    public ExcelWriter getExcelWriter(String fileName, HttpServletResponse response) throws IOException {
        ExcelUtil.setMetaData(response);
        org.springframework.core.io.Resource resource = new ClassPathResource("templates/" + fileName + ".xlsx");
        return EasyExcelFactory.write(response.getOutputStream())
                .withTemplate(resource.getInputStream())
                .excelType(ExcelTypeEnum.XLSX)
                .build();
    }

    /**
     * 校验Str参数
     *
     * @param value      参数值
     * @param colName    列名
     * @param length     长度
     * @param strBuilder 信息
     * @return 信息
     */
    public boolean validStr(String value, String colName, Integer length, StringBuilder strBuilder) {
        BaseResult<Object> r1 = validEmpty(value, colName);
        BaseResult<Object> r2 = validLength(value, colName, length);
        if (!r1.isSuccess()) {
            strBuilder.append(r1.getMsg());
        }
        if (!r2.isSuccess()) {
            strBuilder.append(r2.getMsg());
        }
        return r1.isSuccess() && r2.isSuccess();
    }

    @Override
    public BaseResult<Object> valid(ContactTypeFiledValue data) {
        return null;
    }
}
