package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqPurInquirySheetMapper;
import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.service.BizChatGroupService;
import com.huake.erp.business.vo.req.inq.InqPurInquirySheetQueryVo;
import com.huake.erp.business.vo.resp.inq.InqInquiryParticipantRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryDetailRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquirySheetPageRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.model.TypeCountPair;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.service.SysUserCommonService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购询价单信息表(InqPurInquirySheet)表实体类(InqInquiryPerson)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Service
@Slf4j
public class InqPurInquiryQueryService extends ServiceImpl<InqPurInquirySheetMapper, InqPurInquirySheet> {
    @Resource
    private InqPurInquirySheetPermissionQueryService inquiryAccessService;
    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private InqPurInquiryDutyRelationService inqPurInquiryDutyRelationService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private InqPurInquiryProductQuotationService inqPurInquiryProductQuotationService;
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private InqPurInquirySheetService inqPurInquirySheetService;
    @Resource
    private BizChatGroupService bizChatGroupService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private InqInquiryMessageCountService inqInquiryMessageCountService;
    @Resource
    private SysUserCommonService sysUserCommonService;
    @Resource
    private SysParamSettingService paramSettingService;

    public void setData(InqPurInquirySheetQueryVo queryVO, SecurityUserInfo user) {
        if (queryVO.getTab() == null) {
            queryVO.setTab(NumberConstants.INTEGER_ZERO);
        }
        Long userId = user.getUserId();
        queryVO.setUserId(userId);
        // 团队列表中，手动新增单按制单人层级授权；总经理使用现有组织全权占位。
        queryVO.setPersonalUserIds(Objects.equals(queryVO.getTab(), NumberConstants.INTEGER_ZERO)
                ? List.of(userId) : user.isOrgGeneralManager() ? List.of(NumberConstants.LONG_ZERO)
                : new ArrayList<>(inquiryAccessService.currentUserIds()));
        queryVO.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(queryVO.getSheetTimeEnd())) {
            queryVO.setSheetTimeEnd(DateUtil.endOfDay(queryVO.getSheetTimeEnd()));
        }
        boolean keywordSearch = ObjectUtil.isNotEmpty(queryVO.getKeyword()) || ObjectUtil.isNotEmpty(queryVO.getAppKeyword());
        List<Long> permissionUserIds = new ArrayList<>();
        if (user.isOrgGeneralManager()) {
            permissionUserIds.add(NumberConstants.LONG_ZERO);
        } else {
            permissionUserIds.add(userId);
            // 我的页签也可能包含本人负责的单据，搜索时仍按详情权限判断参与人的上级。
            if (keywordSearch || Objects.equals(queryVO.getTab(), 1)) {
                permissionUserIds.addAll(sysUserQueryService.selectUserAsLeader(userId, user.getOrgId()));
            }
        }
        queryVO.setUserIdsPermission(permissionUserIds);
        queryVO.setAllowOtherQuotations(keywordSearch && !Boolean.FALSE.equals(
                paramSettingService.getBooleanValue(SysParamKeyEnum.PURCHASE_RFQ_QUOTATION_ISOLATE, user.getOrgId())));
    }

    public Page<InqPurInquirySheetPageRespVo> pageQuery(InqPurInquirySheetQueryVo queryVO) {
        SecurityUserInfo user = SecurityUtil.getUser();
        RecordTimeUtil.task("采购询价单列表");
        RecordTimeUtil.start("设置数据权限");
        setData(queryVO, user);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询列表");
        Page<InqPurInquirySheetPageRespVo> respVoPage = baseMapper.pageQuery(queryVO, new Page<>(queryVO.getPageNum(), queryVO.getPageSize()));
        List<InqPurInquirySheetPageRespVo> records = respVoPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return respVoPage;
        }
        RecordTimeUtil.stop();
        List<Long> ids = records.stream().map(InqPurInquirySheetPageRespVo::getInquiryId).toList();
        RecordTimeUtil.start("采购询价单未读消息数");
        // 2026-01-07 采购询价单未读消息数
        Map<Long, Integer> unreadCountMap = inqInquiryMessageCountService.unreadCountMap(user.getOriginalUser(), ids);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("采购询价单参与人");
        // 2026-01-07 采购询价单参与人
        Map<Long, List<InqInquiryPerson>> participantsMap = inqInquiryPersonService.purParticipantsMap(ids);
        RecordTimeUtil.stop();
        // 2026-01-07 采购询价单负责人
        RecordTimeUtil.start("负责人");
        List<InqPurInquiryDutyRelation> dutyList = inqPurInquiryDutyRelationService.getBaseMapper().purDutyRelationsByPurInquiryIds(ids);
        Map<Long, String> dutyNameMap = new HashMap<>();
        Map<Long, Map<Long, Integer>> dutyIdMap = new HashMap<>();
        if (CollUtil.isNotEmpty(dutyList)) {
            dutyNameMap.putAll(dutyList.stream()
                    .filter(relation -> Objects.nonNull(relation.getUserId()) && Objects.nonNull(relation.getUserName()))
                    .collect(Collectors
                            .toMap(InqPurInquiryDutyRelation::getUserId, InqPurInquiryDutyRelation::getUserName, (old, newValue) -> old)));
            Map<Long, List<InqPurInquiryDutyRelation>> map = dutyList.stream().collect(Collectors.groupingBy(InqPurInquiryDutyRelation::getInquiryId));
            map.forEach((inquiryId, relations) -> {
                Map<Long, Integer> dutyCountMap = new HashMap<>();
                relations.forEach(relation -> {
                    if (Objects.nonNull(relation.getUserId())) {
                        dutyCountMap.put(relation.getUserId(), dutyCountMap.getOrDefault(relation.getUserId(), 0) + 1);
                    }
                });
                dutyIdMap.put(inquiryId, dutyCountMap);
            });
        }
        RecordTimeUtil.stop();
        RecordTimeUtil.start("查询当前登录人实际负责产品数量/实际报价数量");
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        Map<Long, Integer> inquiryPdCount = queryInquiryPdCountmap(ids, participantsMap, dutyIdMap, subUserIds, user);
        Map<Long, Integer> quotaPdCount = queryQuotaPdCountmap(ids, participantsMap, dutyIdMap, subUserIds, user);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("填充");
        String creator = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
        records.forEach(e -> {
            e.setParticipantNames(CollUtil.join(participantsMap.getOrDefault(e.getInquiryId(),
                    new ArrayList<>()).stream().map(InqInquiryPerson::getUserName).toList(), ","));
            if (Objects.equals(e.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                e.setCreateName(creator);
            }
            //未读消息数
            e.setUnreadMessageCount(unreadCountMap.getOrDefault(e.getInquiryId(), 0));
            Map<Long, Integer> dutyDountMap = dutyIdMap.get(e.getInquiryId());
            if (MapUtil.isNotEmpty(dutyDountMap)) {
                StringBuilder builder = new StringBuilder();
                dutyDountMap.forEach((userId, count) -> {
                    if (!builder.isEmpty()) {
                        builder.append(",");
                    }
                    builder.append(dutyNameMap.get(userId)).append("(").append(count).append(")");
                });
                e.setResponsiblePersons(builder.toString());
            }
            if (!Objects.equals(e.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
                e.setTotalProductCount(inquiryPdCount.getOrDefault(e.getInquiryId(), e.getTotalProductCount()));
                e.setQuotedProductCount(quotaPdCount.getOrDefault(e.getInquiryId(), e.getQuotedProductCount()));
            }
        });
        List<InqPurInquirySheetPageRespVo> existsCreateInquiryList = records.stream()
                .filter(r -> !Objects.equals(InqPurInquirySourceEnum.SALES_GENERATED.getValue(), r.getSource())).toList();
        sysUserCommonService.setUserName(existsCreateInquiryList, InqPurInquirySheetPageRespVo::getCreateBy, InqPurInquirySheetPageRespVo::setCreateName);
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return respVoPage;
    }

    private Map<Long, Integer> queryQuotaPdCountmap(List<Long> ids,
                                                    Map<Long, List<InqInquiryPerson>> participantsMap,
                                                    Map<Long, Map<Long, Integer>> dutyIdMap,
                                                    Set<Long> subUserIds,
                                                    SecurityUserInfo user) {
        Map<Long, Integer> result = new HashMap<>(ids.size());
        // 当前用户已报价产品
        List<InqSaleInquiryProductSpu> quotaPdByPurIds = baseMapper.quotaPdByPurIds(ids, user.getUserId());
        Map<Long, List<InqSaleInquiryProductSpu>> pdMap =
                quotaPdByPurIds.stream().collect(Collectors.groupingBy(InqSaleInquiryProductSpu::getPurInquiryId));
        ids.forEach(id -> {
            List<InqInquiryPerson> personList = participantsMap.getOrDefault(id, new ArrayList<>());
            if (user.isOrgGeneralManager()
                || personList.stream().anyMatch(p -> Objects.equals(p.getUserId(), user.getUserId())
                                                     || subUserIds.contains(p.getUserId()))) {
                return;
            }
            Map<Long, Integer> dutyCountMap = dutyIdMap.getOrDefault(id, new HashMap<>());
            if (!dutyCountMap.containsKey(user.getUserId())) {
                result.put(id, 0);
                return;
            }
            result.put(id, pdMap.getOrDefault(id, new ArrayList<>()).size());
        });

        return result;
    }

    private Map<Long, Integer> queryInquiryPdCountmap(List<Long> ids,
                                                      Map<Long, List<InqInquiryPerson>> participantsMap,
                                                      Map<Long, Map<Long, Integer>> dutyIdMap,
                                                      Set<Long> subUserIds,
                                                      SecurityUserInfo user) {
        Map<Long, Integer> result = new HashMap<>(ids.size());
        ids.forEach(id -> {
            List<InqInquiryPerson> personList = participantsMap.getOrDefault(id, new ArrayList<>());
            if (user.isOrgGeneralManager()
                || personList.stream().anyMatch(p -> Objects.equals(p.getUserId(), user.getUserId())
                                                     || subUserIds.contains(p.getUserId()))) {
                return;
            }
            Map<Long, Integer> dutyCountMap = dutyIdMap.getOrDefault(id, new HashMap<>());
            result.put(id, dutyCountMap.getOrDefault(user.getUserId(), 0));
        });
        return result;
    }

    public BaseResult<Boolean> getPurInquiryDetailBool(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser();
        InqPurInquirySheet sheet = getById(id);
        if (Objects.isNull(sheet) || !Objects.equals(sheet.getOrgId(), user.getOrgId())) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        return BaseResult.ofSuccess(checkDetail(sheet));
    }

    /**
     * 基于真实组织和当前用户层级检查采购单可见性。
     *
     * @param sheet 数据库采购头
     * @return 是否允许查看
     */
    public Boolean checkDetail(InqPurInquirySheet sheet) {
        if (sheet == null) {
            return false;
        }
        log.debug("采购询价详情权限校验开始，inquiryId={}", sheet.getInquiryId());
        // 1. 手动新增单仅按租户、组织、制单人层级和公司总经理校验。
        if (Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            boolean allowed = inquiryAccessService.canViewPersonal(sheet);
            log.debug("手动新增单详情权限校验完成，inquiryId={}，allowed={}", sheet.getInquiryId(), allowed);
            return allowed;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        // 销售生成单沿用原详情权限：总经理、参与人层级、本人负责人或本人报价人。
        if (user.isOrgGeneralManager()) {
            log.debug("采购询价详情权限校验完成，inquiryId={}，allowed=true，reason=generalManager", sheet.getInquiryId());
            return true;
        }
        // 2. 按销售生成单原权限顺序检查参与人、负责人及报价人。
        Long inquiryId = sheet.getInquiryId();
        List<InqInquiryPerson> participants = inqInquiryPersonService.purParticipants(CollUtil.toList(inquiryId));
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        if (participants.stream().anyMatch(item -> Objects.equals(item.getUserId(), user.getUserId())
                || subUserIds.contains(item.getUserId()))) {
            log.debug("采购询价详情权限校验完成，inquiryId={}，allowed=true，reason=participant", inquiryId);
            return true;
        }
        List<InqPurInquiryDutyRelation> responsibleList = inqPurInquiryDutyRelationService
                .responsibleListByPurInquiryId(inquiryId, false);
        if (responsibleList.stream().anyMatch(item -> Objects.equals(item.getUserId(), user.getUserId()))) {
            log.debug("采购询价详情权限校验完成，inquiryId={}，allowed=true，reason=responsible", inquiryId);
            return true;
        }
        List<InqPurInquiryProductQuotation> quotations = inqPurInquiryProductQuotationService.list(
                new LambdaQueryWrapper<InqPurInquiryProductQuotation>()
                        .eq(InqPurInquiryProductQuotation::getInquiryId, inquiryId));
        boolean allowed = quotations.stream().anyMatch(item -> Objects.equals(item.getPurchaseQuoterId(), user.getUserId()));
        log.debug("采购询价详情权限校验完成，inquiryId={}，allowed={}，reason=quoter", inquiryId, allowed);
        return allowed;
    }

    /**
     * 返回经真实权限裁剪的精简详情和操作能力。
     *
     * @param id 采购头主键
     * @return 详情，手动新增单不带销售、客户和正式报价能力
     */
    public BaseResult<InqPurInquiryDetailRespVo> detail(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("采购询价详情查询开始，inquiryId={}，operatorId={}", id, user.getUserId());
        // 1. 读取当前单据并校验详情可见权限。
        InqPurInquirySheet sheet = baseMapper.getDetailById(id, user.getUserId());
        if (Objects.isNull(sheet)) {
            return BaseResult.ofFail(InqErrorCode.E92003);
        }
        if (Boolean.FALSE.equals(checkDetail(sheet))) {
            return BaseResult.ofFail(InqErrorCode.E92055);
        }
        if (Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            sheet.setParticipants(List.of());
            sheet.setOperatorFlag(inquiryAccessService.canOperatePersonal(sheet));
            log.info("采购询价详情查询完成，inquiryId={}，operatorFlag={}", id, sheet.getOperatorFlag());
            return BaseResult.ofSuccess(detailResponse(sheet));
        }
        // 2. 销售生成单继续沿用原参与人层级计算操作能力。
        //参与人
        List<InqInquiryPerson> participants = inqInquiryPersonService.purParticipants(CollUtil.toList(id));
        sheet.setParticipants(participants);
        Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        if (user.isOrgGeneralManager()
            || participants.stream().anyMatch(item -> Objects.equals(item.getUserId(), user.getUserId())
                                                      || subUserIds.contains(item.getUserId()))) {
            sheet.setOperatorFlag(true);
        }
        BizChatGroup chatGroup = bizChatGroupService.selectChatGroupByBillId(sheet.getSourceOrderId());
        if (Objects.nonNull(chatGroup)) {
            sheet.setChatGroupId(chatGroup.getGroupId());
        }
        if (sheet.getSheetStatus() == BizOrderStatusEnum.COMPLETED.getValue()) {
            sheet.setOperatorFlag(false);
        }
        log.info("采购询价详情查询完成，inquiryId={}，operatorFlag={}", id, sheet.getOperatorFlag());
        return BaseResult.ofSuccess(detailResponse(sheet));
    }

    private InqPurInquiryDetailRespVo detailResponse(InqPurInquirySheet sheet) {
        InqPurInquiryDetailRespVo response = BeanUtil.copyProperties(sheet, InqPurInquiryDetailRespVo.class);
        String userName = sysUserQueryService.getUserName(sheet.getCreateBy());
        if (Objects.equals(sheet.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            userName = i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale());
        }
        response.setCreateName(userName);
        boolean personal = Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        boolean formal = Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())
                && !Objects.equals(sheet.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue());
        response.setPersonal(personal);
        boolean operator = Boolean.TRUE.equals(sheet.getOperatorFlag());
        response.setCanEditPersonal(personal && operator);
        response.setCanMerge((personal || formal) && operator);
        response.setCanQuotation(formal && !inquiryAccessService.visibleParentIds(sheet.getInquiryId()).isEmpty());
        response.setCanRecommend(formal && Boolean.TRUE.equals(sheet.getOperatorFlag()));
        response.setParticipants(BeanUtil.copyToList(sheet.getParticipants(), InqInquiryParticipantRespVo.class));
        if (personal) {
            response.setSheetStatus(null);
            response.setQuotationStatus(null);
            response.setSourceOrderId(null);
            response.setSourceOrderCode(null);
            response.setSaleInquirerId(null);
            response.setSaleInquirerName(null);
            response.setCustomerId(null);
            response.setOriginalCustomerId(null);
            response.setCustomerCode(null);
            response.setCountryId(null);
            response.setCountryName(null);
            response.setChatGroupId(null);
        }
        return response;
    }

    public Page<SysUserListVo> funnelResponsible(InqPurInquirySheetQueryVo queryVO) {
        setData(queryVO, SecurityUtil.getUser());
        return fillEmptyFunnelNames(baseMapper.funnelResponsible(queryVO,
                new Page<>(queryVO.getPageNum(), queryVO.getPageSize())));
    }

    public Page<SysUserListVo> funnelPreparedBy(InqPurInquirySheetQueryVo queryVO) {
        setData(queryVO, SecurityUtil.getUser());
        return fillEmptyFunnelNames(baseMapper.funnelPreparedBy(queryVO,
                new Page<>(queryVO.getPageNum(), queryVO.getPageSize())));
    }

    public Page<SysUserListVo> funnelParticipants(InqPurInquirySheetQueryVo queryVO) {
        setData(queryVO, SecurityUtil.getUser());
        return fillEmptyFunnelNames(baseMapper.funnelParticipants(queryVO,
                new Page<>(queryVO.getPageNum(), queryVO.getPageSize())));
    }

    public Page<SysUserListVo> funnelSaleInquirers(InqPurInquirySheetQueryVo queryVO) {
        setData(queryVO, SecurityUtil.getUser());
        return fillEmptyFunnelNames(baseMapper.funnelSaleInquirers(queryVO,
                new Page<>(queryVO.getPageNum(), queryVO.getPageSize())));
    }

    private Page<SysUserListVo> fillEmptyFunnelNames(Page<SysUserListVo> page) {
        if (CollUtil.isNotEmpty(page.getRecords())) {
            String empty = i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale());
            page.getRecords().stream()
                    .filter(user -> Objects.equals(user.getUserId(), NullDefaultConstants.NULL_LONG))
                    .forEach(user -> user.setRealName(empty));
        }
        return page;
    }

    public BaseResult<List<TypeCountPair>> quotationCount(Long id) {
        // 阶梯价/包装数量按报价行sku的产品档案统计；附件计数不变
        List<Long> ids = CollUtil.toList(id);
        Map<Long, Integer> attachmentMap = inqPurInquirySheetService.countSkuAttachment(ids);
        long ladderCount = 0L;
        long packageCount = 0L;
        InqPurInquiryProductQuotation quotation = inqPurInquiryProductQuotationService.getById(id);
        if (Objects.nonNull(quotation) && Objects.nonNull(quotation.getSkuPdId())) {
            ladderCount = inqPurInquiryQuotationLadderService.countLadderMapBySkuPdIds(CollUtil.toList(quotation.getSkuPdId()))
                    .getOrDefault(quotation.getSkuPdId(), 0L);
            packageCount = inqPurInquiryQuotationPackageService.countPackageMapBySkuPdIds(CollUtil.toList(quotation.getSkuPdId()))
                    .getOrDefault(quotation.getSkuPdId(), 0L);
        }
        List<TypeCountPair> list = new ArrayList<>(3);
        list.add(TypeCountPair.of(1, (int) ladderCount));
        list.add(TypeCountPair.of(2, (int) packageCount));
        list.add(TypeCountPair.of(3, attachmentMap.getOrDefault(id, 0)));
        return BaseResult.ofSuccess(list);
    }


}
