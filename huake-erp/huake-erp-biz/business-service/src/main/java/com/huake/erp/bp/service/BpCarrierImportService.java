package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.bp.dao.BpCarrierArchivesDetailsMapper;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpCarrierArchivesDetails;
import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.util.BpCarrierImportValidUtil;
import com.huake.erp.bp.util.BpDynamicCheckUtil;
import com.huake.erp.bp.vo.req.BpArchivesContactData;
import com.huake.erp.bp.vo.req.BpCarrierArchivesData;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.SysGeographicalArea;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BatchGeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.BizBillIdAndBillCode;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.rule.BatchGetCodeService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.hutool.core.util.ObjectUtil.isNotNull;

/**
 * 承运商导入业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-23
 */
@Service
public class BpCarrierImportService {

    @Resource
    private BpChargeUserService chargeUserService;
    @Resource
    private BpCategoryCorrelationService categoryCorrelationService;
    @Resource
    private BpCarrierArchivesDetailsMapper carrierArchivesDetailsMapper;
    @Resource
    private BpCategoryService categoryService;
    @Resource
    private BpCarrierArchivesService carrierArchivesService;
    /**
     * 导入校验服务
     */
    @Resource
    private BpCarrierImportValidUtil importValidUtil;
    /**
     * 用户信息服务
     */
    @Resource
    private SysUserService userService;
    /**
     * 国家信息服务
     */
    @Resource
    private SysGeographicalCountryService countryService;
    /**
     * 编码服务
     */
    @Resource
    private BatchGetCodeService batchGetCodeService;
    /**
     * 内置辅助资料服务
     */
    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;
    /**
     * 联系人服务
     */
    @Resource
    private SysContactService contactService;
    /**
     * 城市服务
     */
    @Resource
    private SysGeographicalAreaService areaService;
    /**
     * 辅助资料
     */
    @Resource
    private SysAuxiliaryService auxiliaryService;
    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;

    /**
     * 导入
     *
     * @param file 导入文件
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> toChannel(MultipartFile file, HttpServletResponse response) {
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(BpCarrierArchivesData.class);
        importVo.setDataRowIndex(4);
        List<BpCarrierArchivesData> dataList = ExcelImportUtil.read(file, importVo, importValidUtil, response);
        if (CollUtil.isEmpty(dataList)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_EMPTY);
        }

        List<BpArchivesContactData> contactDataList = dynamicCheckUtil.getArchivesContactData(file, response);
        if (ObjectUtil.isNull(contactDataList)) {
            return BaseResult.ofFail(BpErrorCode.BP_IMPORT_DATA_ABNORMAL);
        }
        StringBuilder msg = new StringBuilder();
        BaseResult<Object> validResult = validData(dataList, msg);
        if (!validResult.isSuccess()) {
            return validResult;
        }

        // 持久化供货商基础信息
        Map<String, Long> carrierMap = persistenceCarrierBaseInfo(dataList);
        // 联系人关联编码校验
        validContactCarrierCode(contactDataList, dataList, carrierMap);
        return BaseResult.ofSuccess();
    }

    private void validContactCarrierCode(List<BpArchivesContactData> contactDataList,
                                         List<BpCarrierArchivesData> dataList,
                                         Map<String, Long> carrierMap) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (CollUtil.isNotEmpty(contactDataList)) {
            List<String> carrierCodeList = dataList.stream().map(BpCarrierArchivesData::getCarrierCode).toList();
            List<String> distinctCarrierCodeList = CollUtil.distinct(carrierCodeList);
            Set<String> contactCarrierCodeList = contactDataList.stream()
                    .map(BpArchivesContactData::getArchivesCode).collect(Collectors.toSet());
            List<BpCarrierArchivesBase> carrierArchivesBaseList =
                    carrierArchivesService.list(new LambdaQueryWrapper<BpCarrierArchivesBase>()
                            .eq(BpCarrierArchivesBase::getOrgId, user.getOrgId())
                            .in(BpCarrierArchivesBase::getCarrierCode, contactCarrierCodeList));
            Set<String> sysCarrierCodeList = carrierArchivesBaseList.stream()
                    .map(BpCarrierArchivesBase::getCarrierCode).collect(Collectors.toSet());
            distinctCarrierCodeList.addAll(sysCarrierCodeList);
            List<String> nonexistentCarrierCode =
                    CollUtil.subtractToList(contactCarrierCodeList, distinctCarrierCodeList);
            if (CollUtil.isNotEmpty(nonexistentCarrierCode)
                    && !nonexistentCarrierCode.stream().allMatch(Objects::isNull)) {
                throw new ServiceException(BpErrorCode.E40030, nonexistentCarrierCode);
            } else {
                if (CollUtil.isNotEmpty(carrierArchivesBaseList)) {
                    carrierMap = carrierArchivesBaseList.stream().collect(Collectors
                            .toMap(BpCarrierArchivesBase::getCarrierCode, BpCarrierArchivesBase::getCarrierId));
                }
                Map<String, MAuxiliary> mAuxiliaryMap = auxiliaryService.getContactAuxMap();
                List<SysContact> contactList = new ArrayList<>();
                List<ContactTypeFiledValue> filedValueList = new ArrayList<>();
                // 持久化供货商联系人信息
                Map<String, List<BpArchivesContactData>> contactDataMap = contactDataList.stream().collect(Collectors.groupingBy(BpArchivesContactData::getArchivesCode));
                for (Map.Entry<String, List<BpArchivesContactData>> entry : contactDataMap.entrySet()) {
                    List<BpArchivesContactData> contactDatas = entry.getValue();
                    for (int i = 0; i < contactDatas.size(); i++) {
                        BpArchivesContactData bpArchivesContactData = contactDatas.get(i);
                        SysContact contact = new SysContact();
                        BeanUtils.copyProperties(bpArchivesContactData, contact);
                        long contactId = IdWorker.getId();
                        contact.setContactId(contactId);
                        contact.setContactStatus(EnableDisableEnum.ENABLE.getValue());
                        contact.setOrgId(user.getOrgId());
                        contact.setModuleId(carrierMap.get(bpArchivesContactData.getArchivesCode()));
                        contact.setModuleName(ModuleConstants.CARRIER);
                        if ("男".equals(bpArchivesContactData.getSex())) {
                            contact.setSex("0");
                        } else if ("女".equals(bpArchivesContactData.getSex())) {
                            contact.setSex("1");
                        }
                        contact.setIsDefault(i == 0 ? 0 : 1);
                        List<ContactTypeFiledValue> contactTypeFiledValues = new LinkedList<>();

                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getTelephone())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getTelephone(), mAuxiliaryMap.get(ContactTypeCodeConstants.LANDLINE_PHONE), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getPhone())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getPhone(), mAuxiliaryMap.get(ContactTypeCodeConstants.PHONE), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getAlternatePhone())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getAlternatePhone(), mAuxiliaryMap.get(ContactTypeCodeConstants.WORK_PHONE), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getWechat())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getWechat(), mAuxiliaryMap.get(ContactTypeCodeConstants.WECHAT), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getQq())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getQq(), mAuxiliaryMap.get(ContactTypeCodeConstants.QQ), contactId, user, contactTypeFiledValues);
                        }
                        if (CharSequenceUtil.isNotBlank(bpArchivesContactData.getDingTalk())) {
                            buildContactTypeFiledValue(bpArchivesContactData.getDingTalk(), mAuxiliaryMap.get(ContactTypeCodeConstants.DING_TALK), contactId, user, contactTypeFiledValues);
                        }
                        contactList.add(contact);
                        if (CollUtil.isNotEmpty(contactTypeFiledValues)) {
                            filedValueList.addAll(contactTypeFiledValues);
                        }
                    }
                }
                if (CollUtil.isNotEmpty(contactList)) {
                    contactService.getBaseMapper().insertBatch(contactList);
                }
                if (CollUtil.isNotEmpty(filedValueList)) {
                    contactTypeFiledValueService.getBaseMapper().insertBatch(filedValueList);
                }
            }
        }
    }

    public static void buildContactTypeFiledValue(String value,
                                                  MAuxiliary mAuxiliary,
                                                  Long contactId,
                                                  SecurityUserInfo user,
                                                  List<ContactTypeFiledValue> contactTypeFiledValues) {
        ContactTypeFiledValue contactTypeFiledValue = new ContactTypeFiledValue();
        contactTypeFiledValue.setContactId(contactId);
        contactTypeFiledValue.setModuleName(ModuleConstants.CARRIER);
        contactTypeFiledValue.setAuxId(mAuxiliary.getId());
        contactTypeFiledValue.setAuxName(mAuxiliary.getCnName());
        contactTypeFiledValue.setContactTypeCode(mAuxiliary.getContactTypeCode());
        contactTypeFiledValue.setValue(value);
        if (ContactTypeCodeConstants.PHONE_TYPE.contains(contactTypeFiledValue.getContactTypeCode())) {
            contactTypeFiledValue.setCleanValue(SysContactService.cleanContactPhone(value));
        }
        contactTypeFiledValue.setOrgId(user.getOrgId());
        contactTypeFiledValue.setTenantId(user.getTenantId());
        contactTypeFiledValues.add(contactTypeFiledValue);
    }

    private Map<String, Long> persistenceCarrierBaseInfo(List<BpCarrierArchivesData> dataList) {
        List<BpCarrierArchivesBase> carrierArchivesBases = new LinkedList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        dataList.forEach(i -> {
            BpCarrierArchivesBase archivesBase = new BpCarrierArchivesBase();
            BpCarrierArchivesDetails archivesDetails = new BpCarrierArchivesDetails();
            BeanUtils.copyProperties(i, archivesBase);
            BeanUtils.copyProperties(i, archivesDetails);
            archivesBase.setCarrierId(IdWorker.getId());
            archivesBase.setStatus(BpStatusTypeEnum.ENABLE.getVal());
            archivesBase.setCarrierLevel(Integer.valueOf(i.getLevelName()));
            archivesBase.setOrgId(user.getOrgId());
            carrierArchivesService.save(archivesBase);
            archivesDetails.setCarrierId(archivesBase.getCarrierId());
            carrierArchivesDetailsMapper.insert(archivesDetails);
            // 添加分管人关联信息
            chargeUserService.insertChargeUser(i.getChargeUserIds(), archivesBase.getCarrierId(),
                    BusinessPartnerEnum.CARRIER.getValue());
            // 添加分类关联信息
            categoryCorrelationService.insertBatch(i.getCategoryIds(), archivesBase.getCarrierId(),
                    BusinessPartnerEnum.CARRIER.getValue());
            carrierArchivesBases.add(archivesBase);
        });
        // 自定义编码
        List<BpCarrierArchivesBase> withCodeSpuList = carrierArchivesBases.stream().filter(v -> CharSequenceUtil.isNotBlank(v.getCarrierCode())).collect(Collectors.toList());
        // 无自定义编码 需要系统生成编码的
        List<BpCarrierArchivesBase> withOutCodeSpuList = carrierArchivesBases.stream().filter(v -> CharSequenceUtil.isBlank(v.getCarrierCode())).collect(Collectors.toList());

        if (CollUtil.isNotEmpty(withOutCodeSpuList)) {
            Set<BizBillIdAndBillCode> billIdAndBillCodes = new HashSet<>();
            Set<Long> billIds = new HashSet<>();
            for (BpCarrierArchivesBase archivesBase : withOutCodeSpuList) {
                Long carrierId = archivesBase.getCarrierId();
                if (billIds.contains(carrierId)) {
                    continue;
                }
                billIds.add(carrierId);
                BizBillIdAndBillCode bill = new BizBillIdAndBillCode();
                bill.setBillId(carrierId);
                billIdAndBillCodes.add(bill);
            }
            // 填充承运商编码
            BatchGeneratorCodeParamVo paramVo = new BatchGeneratorCodeParamVo(SysRuleBillCodeEnum.CARRIERS, BizSourceBillTypeEnum.CARRIER,
                    user.getOrgId(), user.getTenantId(), billIdAndBillCodes);
            Set<BizBillIdAndBillCode> bizBillIdAndBillCodes = batchGetCodeService.batchGetCodeThenValidRepeat(paramVo);
            Map<Long, String> billCodeMap = bizBillIdAndBillCodes.stream().collect(Collectors.toMap(BizBillIdAndBillCode::getBillId, BizBillIdAndBillCode::getBillCode));
            for (BpCarrierArchivesBase archivesBase : withOutCodeSpuList) {
                archivesBase.setCarrierCode(billCodeMap.get(archivesBase.getCarrierId()));
            }
        }
        withCodeSpuList.addAll(withOutCodeSpuList);
        return withCodeSpuList.stream()
                .collect(Collectors.toMap(BpCarrierArchivesBase::getCarrierCode, BpCarrierArchivesBase::getCarrierId));
    }

    /**
     * 校验导入数据
     *
     * @param dataList 导入数据
     */
    private BaseResult<Object> validData(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        // 校验重名
        if (validCarrierName(dataList, msg)) {
            return BaseResult.ofFail(BpErrorCode.THE_CARRIER_NAME_IS_DUPLICATED);
        }

        // 校验编码
        if (validCarrierCode(dataList, msg)) {
            return BaseResult.ofFail(BpErrorCode.THE_CARRIER_CODE_IS_DUPLICATED);
        }

        // 校验并处理分管人信息
        String s = validChargeUser(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.PERSON_IN_CHARGE_INFORMATION_IS_INCORRECT, s);
        }

        // 校验并处理供货商分类信息
        String s1 = validCategory(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s1)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.CLASSIFICATION_INFORMATION_IS_INCORRECT, s1);
        }

        // 校验创建人
        String s2 = validCreateUser(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s2)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.CREATOR_INFORMATION_IS_INCORRECT, s2);
        }

        // 校验地理区域
        String s3 = validRegion(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s3)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.GEOGRAPHICAL_REGION_VERIFICATION_DOES_NOT_MATCH, s3);
        }

        // 国家校验
        String s4 = validCountry(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s4)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.COUNTRY_INFORMATION_IS_INCORRECT, s4);
        }

        // 省州校验
        String s5 = validProvince(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s5)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.PROVINCE_STATE_INFORMATION_IS_INCORRECT, s5);
        }

        // 城市校验
        String s6 = validCity(dataList, msg);
        if (CharSequenceUtil.isNotBlank(s6)) {
            return BaseResult.ofFailWithArgs(BpErrorCode.CITY_INFORMATION_IS_INCORRECT, s6);
        }

        return BaseResult.ofSuccess();
    }

    private String validRegion(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        Map<String, Long> regionMap = areaService.continents().stream()
                .collect(Collectors.toMap(DownListVo::getValue, DownListVo::getId));
        for (BpCarrierArchivesData i : dataList) {
            Long regionId = regionMap.get(i.getRegion());
            if (isNotNull(regionId)) {
                i.setRegion(regionId.toString());
            } else {
                msg.append("以下地理区域校验不匹配：").append(i.getRegion()).append(";");
                return i.getRegion();
            }
        }
        return null;
    }

    private String validCity(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        Set<String> importCityNameList = dataList.stream().map(BpCarrierArchivesData::getCityName).filter(ObjectUtil::isNotNull)
                .collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(importCityNameList)) {
            List<SysGeographicalArea> areaList = areaService.list(new LambdaQueryWrapper<SysGeographicalArea>()
                    .in(SysGeographicalArea::getCname, importCityNameList));
            Set<String> cityNameList = areaList.stream().map(SysGeographicalArea::getCname).collect(Collectors.toSet());
            List<String> nonexistentCityNameList = CollUtil.subtractToList(importCityNameList, cityNameList);
            if (CollUtil.isNotEmpty(nonexistentCityNameList)) {
                msg.append("以下城市信息有误：").append(String.join(",", nonexistentCityNameList)).append(";");
                return String.join(",", nonexistentCityNameList);
            } else {
                dataList.forEach(i -> areaList.forEach(e -> {
                    if (CharSequenceUtil.isNotBlank(i.getCityName()) && i.getCityName().equals(e.getCname())) {
                        i.setCityId(e.getId());
                    }
                }));
            }
        }
        return null;
    }

    private String validProvince(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        Set<String> importProvinceNameList = dataList.stream().map(BpCarrierArchivesData::getProvinceName)
                .collect(Collectors.toSet());
        List<DownListVo> provinceList = countryService.getBaseMapper().listProvince(importProvinceNameList);
        Set<String> provinceNameList = provinceList.stream().map(DownListVo::getValue).collect(Collectors.toSet());
        List<String> nonexistentProvinceNameList = CollUtil.subtractToList(importProvinceNameList, provinceNameList);
        if (CollUtil.isNotEmpty(nonexistentProvinceNameList)) {
            msg.append("以下省州信息有误：").append(String.join(",", nonexistentProvinceNameList)).append(";");
            return String.join(",", nonexistentProvinceNameList);
        } else {
            dataList.forEach(i -> provinceList.forEach(e -> {
                if (i.getProvinceName().equals(e.getValue())) {
                    i.setProvinceId(e.getId());
                }
            }));
        }
        return null;
    }

    private String validCountry(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        Set<String> importCountryNameList = dataList.stream().map(BpCarrierArchivesData::getCountryName)
                .collect(Collectors.toSet());
        List<SysGeographicalCountry> countryList = countryService.list(new LambdaQueryWrapper<SysGeographicalCountry>()
                .in(SysGeographicalCountry::getCname, importCountryNameList));
        Set<String> countryNameList = countryList.stream().map(SysGeographicalCountry::getCname)
                .collect(Collectors.toSet());
        List<String> nonexistentCountryNameList = CollUtil.subtractToList(importCountryNameList, countryNameList);
        if (CollUtil.isNotEmpty(nonexistentCountryNameList)) {
            msg.append("以下国家信息有误：").append(String.join(",", nonexistentCountryNameList)).append(";");
            return String.join(",", nonexistentCountryNameList);
        } else {
            dataList.forEach(i -> countryList.forEach(e -> {
                if (i.getCountryName().equals(e.getCname())) {
                    i.setCountryId(e.getId());
                }
            }));
        }
        return null;
    }

    /**
     * 校验导入创建人信息
     *
     * @param dataList 导入数据
     * @param msg      错误信息
     * @return 是否成功
     */
    private String validCreateUser(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        List<String> importCreateUserCodeList = dataList.stream().map(BpCarrierArchivesData::getCreateCode).toList();
        List<SysUser> sysUserList = userService.list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(SysUser::getUserCode, importCreateUserCodeList));
        List<String> sysUserCodeList = sysUserList.stream().map(SysUser::getUserCode).toList();
        List<String> nonexistentCreateUserCodes = CollUtil.subtractToList(importCreateUserCodeList, sysUserCodeList);
        if (CollUtil.isNotEmpty(nonexistentCreateUserCodes)) {
            msg.append("以下创建人信息有误：")
                    .append(String.join(",", nonexistentCreateUserCodes))
                    .append(";");
            return String.join(",", nonexistentCreateUserCodes);
        } else {
            dataList.forEach(i -> {
                for (SysUser sysUser : sysUserList) {
                    if (i.getCreateCode().equals(sysUser.getUserCode())) {
                        i.setCreateBy(sysUser.getUserId());
                        i.setCreateName(sysUser.getRealName());
                    }
                }
            });
        }
        return null;
    }

    /**
     * 校验导入分类信息
     *
     * @param dataList 导入数据
     * @param msg      错误信息
     * @return 是否成功
     */
    private String validCategory(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        List<String> categoryCodeList = dataList.stream().map(BpCarrierArchivesData::getCategoryCode).toList();
        List<String> importCategoryCodeList = new LinkedList<>();
        for (String e : categoryCodeList) {
            importCategoryCodeList.addAll(Arrays.asList(e.split(",")));
        }
        List<BpCategory> categoryList = categoryService.list(new LambdaQueryWrapper<BpCategory>()
                .eq(BpCategory::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(BpCategory::getCategoryCode, importCategoryCodeList));
        List<String> categoryCodes = categoryList.stream().map(BpCategory::getCategoryCode).toList();
        List<String> nonexistentCategoryCode = CollUtil.subtractToList(importCategoryCodeList, categoryCodes);
        if (CollUtil.isNotEmpty(nonexistentCategoryCode)) {
            msg.append("以下分类信息有误：")
                    .append(String.join(",", nonexistentCategoryCode))
                    .append(";");
            return String.join(",", nonexistentCategoryCode);
        } else {
            dataList.forEach(i -> {
                List<Long> categoryIds = new LinkedList<>();
                List<String> categoryCode = Arrays.stream(i.getCategoryCode().split(",")).toList();
                for (BpCategory e : categoryList) {
                    if (categoryCode.contains(e.getCategoryCode())) {
                        categoryIds.add(e.getCategoryId());
                    }
                }
                i.setCategoryIds(categoryIds);
            });
        }
        return null;
    }

    /**
     * 校验导入分管人信息
     *
     * @param dataList 导入数据
     * @param msg      错误信息
     * @return 是否成功
     */
    private String validChargeUser(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        List<String> chargeUserCodeList = dataList.stream().map(BpCarrierArchivesData::getChargeUserCode).toList();
        List<String> importUserCodeList = new LinkedList<>();
        for (String e : chargeUserCodeList) {
            importUserCodeList.addAll(Arrays.asList(e.split(",")));
        }
        List<SysUser> sysUserList = userService.list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(SysUser::getUserCode, importUserCodeList));
        List<String> sysUserCodeList = sysUserList.stream().map(SysUser::getUserCode).toList();
        List<String> nonexistentUserCode = CollUtil.subtractToList(importUserCodeList, sysUserCodeList);
        // 如果集合不为空，则有系统中不存在的用户编码
        if (CollUtil.isNotEmpty(nonexistentUserCode)) {
            // 拼接错误信息
            msg.append("以下分管人信息有误：")
                    .append(String.join(",", nonexistentUserCode))
                    .append(";");
            return String.join(",", nonexistentUserCode);
        } else {
            dataList.forEach(i -> {
                List<Long> userIds = new LinkedList<>();
                List<String> userCode = Arrays.stream(i.getChargeUserCode().split(",")).toList();
                for (SysUser user : sysUserList) {
                    if (userCode.contains(user.getUserCode())) {
                        userIds.add(user.getUserId());
                    }
                }
                i.setChargeUserIds(userIds);
            });
        }
        return null;
    }

    private boolean validCarrierCode(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        List<String> carrierCodeList = dataList.stream().map(BpCarrierArchivesData::getCarrierCode)
                .filter(ObjectUtil::isNotNull).toList();
        if (CollUtil.isEmpty(carrierCodeList)) {
            return false;
        }
        List<String> distinctCarrierCodeList = CollUtil.distinct(carrierCodeList);
        if (carrierCodeList.size() != distinctCarrierCodeList.size()) {
            msg.append("承运商编码重复！");
            return true;
        }
        long carrierCount = carrierArchivesService.count(new LambdaQueryWrapper<BpCarrierArchivesBase>()
                .eq(BpCarrierArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(BpCarrierArchivesBase::getCarrierCode, carrierCodeList));
        if (carrierCount != NumberConstants.LONG_ZERO) {
            msg.append("承运商编码重复！");
            return true;
        }
        return false;
    }

    private boolean validCarrierName(List<BpCarrierArchivesData> dataList, StringBuilder msg) {
        List<String> carrierNameList = dataList.stream().map(BpCarrierArchivesData::getCarrierName).toList();
        List<String> distinctCarrierNameList = CollUtil.distinct(carrierNameList);
        if (carrierNameList.size() != distinctCarrierNameList.size()) {
            msg.append("承运商名称重复！");
            return true;
        }
        long carrierCount = carrierArchivesService.count(new LambdaQueryWrapper<BpCarrierArchivesBase>()
                .eq(BpCarrierArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(BpCarrierArchivesBase::getCarrierName, carrierNameList));
        if (carrierCount != NumberConstants.LONG_ZERO) {
            msg.append("承运商名称重复！");
            return true;
        }
        return false;
    }

}
