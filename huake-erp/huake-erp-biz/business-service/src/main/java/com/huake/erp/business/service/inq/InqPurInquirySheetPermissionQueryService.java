package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.dao.inq.InqPurInquirySheetMapper;
import com.huake.erp.business.entity.inq.InqInquiryPerson;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryStatusEnum;
import com.huake.erp.business.service.inq.model.InqAppQuotationScope;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;
import com.huake.erp.business.service.inq.model.InqLegacyWriteScope;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo.InqPurInquiryAppProductQuotationSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo.InqPurInquiryAppProductSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo.InqPurInquiryAppProductSpuRecommendSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonReqVo;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购询价单信息表(InqPurInquirySheet)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Service
@Slf4j
@PanoramaTemplateData(billType = BizSourceBillTypeEnum.INQ_PUR_INQUIRY)
public class InqPurInquirySheetPermissionQueryService extends ServiceImpl<InqPurInquirySheetMapper, InqPurInquirySheet>
        implements IPanoramaService {

    private static final List<String> APP_PRODUCT_FIELDS = List.of("pdId", "pdCode", "pdCnName", "pdCnModel", "specsCnName",
            "meterUnitName", "meterUnitEnName", "meterUnitSymbol", "saleRemark");

    private static final Set<Integer> TYPES = Set.of(
            FileObjTypeEnum.PURCHASE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
            FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
            FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType(),
            FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType(),
            FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType(),
            FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType());

    @Resource
    private InqInquiryDataMapper dataMapper;
    @Resource
    private InqInquiryWriteMapper writeMapper;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysUserAuthScopeService userAuthScopeService;
    @Resource
    private InqInquiryPersonService personService;
    @Resource
    private SysParamSettingService paramSettingService;

    /**
     * 优先级判断是否走默认逻辑判断
     *
     * @return 是否走全部判断逻辑
     */
    @Override
    public boolean enableAllPermissionFirst() {
        return false;
    }

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<Long> permissionUserIds = new ArrayList<>();
        if (!user.isOrgGeneralManager()) {
            Set<Long> subUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
            permissionUserIds.add(user.getUserId());
            permissionUserIds.addAll(subUserIds);
        } else {
            permissionUserIds.add(NumberConstants.LONG_ZERO);
        }
        permissionVo.setUserIdsPermission(permissionUserIds);
        return baseMapper.isPanoramaPermission(permissionVo);
    }

    /**
     * 查询当前组织层级范围。
     *
     * @return 本人及组织下级用户标识
     */
    public Set<Long> currentUserIds() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> ids = new HashSet<>(sysUserQueryService.selectUserAsLeader(simpleUser.getUserId(), simpleUser.getOrgId()));
        ids.add(simpleUser.getUserId());
        return ids;
    }

    /**
     * 判断当前用户是否具备手动新增单的单据级权限。
     *
     * @param sheet 当前采购询价单
     * @return 是否为制单人、制单人的递归上级或公司总经理
     */
    public boolean hasPersonalOperatorPermission(InqPurInquirySheet sheet) {
        return sheet != null && (SecurityUtil.getUser().isOrgGeneralManager()
                || currentUserIds().contains(sheet.getPreparedBy()));
    }

    /**
     * 使用已加载的层级范围判断手动新增单权限，避免批量流程逐行查询组织关系。
     *
     * @param sheet          当前采购询价单
     * @param userIds        当前用户及递归下属
     * @param generalManager 当前用户是否为公司总经理
     * @return 是否具备手动新增单权限
     */
    public boolean hasPersonalOperatorPermission(InqPurInquirySheet sheet, Set<Long> userIds, boolean generalManager) {
        return sheet != null && (generalManager || userIds.contains(sheet.getPreparedBy()));
    }

    /**
     * 按单据来源批量校验合并权限；销售生成单只认参与人层级，手动新增单只认制单人层级。
     *
     * @param sheets 本次合并选择的全部采购单，包含来源单和保留单
     */
    public void requireMergePermission(Collection<InqPurInquirySheet> sheets) {
        if (sheets == null || sheets.isEmpty() || sheets.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        if (SecurityUtil.getUser().isOrgGeneralManager()) {
            return;
        }
        Set<Long> userIds = currentUserIds();
        List<Long> salesInquiryIds = sheets.stream()
                .filter(sheet -> Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue()))
                .map(InqPurInquirySheet::getInquiryId).toList();
        Set<Long> allowedSalesIds = personService.purParticipants(salesInquiryIds).stream()
                .filter(person -> userIds.contains(person.getUserId()))
                .map(InqInquiryPerson::getPurInquiryId).collect(Collectors.toSet());
        for (InqPurInquirySheet sheet : sheets) {
            if (Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
                if (!userIds.contains(sheet.getPreparedBy())) {
                    throw new ServiceException(InqErrorCode.E92104);
                }
            }
            if (Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())) {
                if (!allowedSalesIds.contains(sheet.getInquiryId())) {
                    throw new ServiceException(InqErrorCode.E92103);
                }
                continue;
            }
            if (!Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
                throw new ServiceException(InqErrorCode.E92015);
            }
        }
    }

    /**
     * 判断当前用户是否可以查看手动新增单。
     *
     * @param sheet 当前采购询价单
     * @return 是否允许查看
     */
    public boolean canViewPersonal(InqPurInquirySheet sheet) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return sheet != null && Objects.equals(sheet.getTenantId(), simpleUser.getTenantId())
                && Objects.equals(sheet.getOrgId(), simpleUser.getOrgId())
                && Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())
                && hasPersonalOperatorPermission(sheet);
    }

    /**
     * 判断当前用户是否可以操作未完成的手动新增单。
     *
     * @param sheet 当前采购询价单
     * @return 是否允许操作
     */
    public boolean canOperatePersonal(InqPurInquirySheet sheet) {
        return canViewPersonal(sheet) && !Objects.equals(sheet.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue());
    }

    /**
     * 文件等批量读取沿用销售单制单人和创建人权限层级，不用采购来源替代销售权限。
     *
     * @param ids 销售头集合
     * @return 可读销售头
     */
    public Set<Long> visibleSaleIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Set.of();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> users = new HashSet<>(userAuthScopeService.getScopeAsLeaderWithSub(simpleUser.getOrgId(), simpleUser.getUserId()));
        users.add(simpleUser.getUserId());
        return new HashSet<>(writeMapper.findVisibleSaleIds(ids, users, simpleUser.getOrgId(),
                SecurityUtil.getUser().isOrgGeneralManager()));
    }

    /**
     * 对已锁手动新增单重新校验组织、租户、来源、状态和制单人层级。
     *
     * @param sheet 当前头
     */
    public void requirePersonal(InqPurInquirySheet sheet) {
        requirePersonal(sheet, currentUserIds(), SecurityUtil.getUser().isOrgGeneralManager());
    }

    /**
     * 使用已加载的层级范围校验手动新增单操作权限。
     *
     * @param sheet          当前头
     * @param userIds        当前用户及递归下属
     * @param generalManager 当前用户是否为公司总经理
     */
    public void requirePersonal(InqPurInquirySheet sheet, Set<Long> userIds, boolean generalManager) {
        requireScope(sheet);
        if (!Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            throw new ServiceException(InqErrorCode.E92089);
        }
        if (Objects.equals(sheet.getSheetStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92014);
        }
        if (!hasPersonalOperatorPermission(sheet, userIds, generalManager)) {
            throw new ServiceException(InqErrorCode.E92015);
        }
    }

    /**
     * 核验真实组织与租户，避免主键接口绕过业务归属。
     *
     * @param sheet 当前单据
     */
    public void requireScope(InqPurInquirySheet sheet) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (sheet == null || !Objects.equals(sheet.getTenantId(), simpleUser.getTenantId())
                || !Objects.equals(sheet.getOrgId(), simpleUser.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92003);
        }
    }

    /**
     * 关联销售头也必须属于当前租户组织。
     *
     * @param sheet 已锁销售头
     */
    public void requireSaleScope(InqSaleInquiry sheet) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (sheet == null || !Objects.equals(sheet.getTenantId(), simpleUser.getTenantId())
                || !Objects.equals(sheet.getOrgId(), simpleUser.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92003);
        }
    }

    /**
     * 全量重验整单修改权限。
     *
     * @param ids 当前采购头集合
     */
    public void requireEditable(Collection<Long> ids) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> allowed = writeMapper.findEditableInquiryIds(ids, currentUserIds(), simpleUser.getOrgId(),
                SecurityUtil.getUser().isOrgGeneralManager());
        if (!new HashSet<>(allowed).containsAll(ids)) {
            log.info("询价整单修改权限拒绝，actor={}，ids={}", simpleUser.getUserId(), ids);
            throw new ServiceException(InqErrorCode.E92015);
        }
    }

    /**
     * APP整单保存前按已锁数据批量校验卡片、报价及推荐的真实归属。
     *
     * @param head    已锁采购询价单
     * @param request APP保存参数
     * @return 当前操作人可编辑的产品权限键
     */
    public Set<String> validateAppSave(InqPurInquirySheet head, InqPurInquiryAppSaveVo request) {
        log.debug("APP询价整单权限校验开始，inquiryId={}，source={}", head.getInquiryId(), head.getSource());
        // 1. 校验单据来源和当前用户范围。
        requireScope(head);
        boolean manual = Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        if (manual) {
            requirePersonal(head);
            if (hasParticipantUpdate(request.getPersonReqVo(), head.getInquiryId())) {
                throw new ServiceException(InqErrorCode.E92089);
            }
        } else if (!Objects.equals(head.getSource(), InqPurInquirySourceEnum.SALES_GENERATED.getValue())) {
            throw new ServiceException(InqErrorCode.E92089);
        }
        // 2. 批量读取当前聚合快照，构建卡片及报价权限。
        List<InqPurInquiryAppProductSaveVo> products = appRows(request.getProductReqVoList());
        if (products.size() > NumberConstants.TWO_HUNDRED) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        Map<Long, InqSaleInquiryProductSpu> originals = dataMapper.products(List.of(head.getInquiryId()), List.of()).stream()
                .collect(Collectors.toMap(InqSaleInquiryProductSpu::getInquiryProductId, Function.identity()));
        Map<Long, InqPurInquiryProductSpuRecommend> recommends = dataMapper.recommendations(List.of(head.getInquiryId())).stream()
                .collect(Collectors.toMap(InqPurInquiryProductSpuRecommend::getId, Function.identity()));
        Map<Long, InqPurInquiryProductQuotation> quotes = dataMapper.quotations(List.of(head.getInquiryId())).stream()
                .collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, Function.identity()));
        Map<String, Map<String, Object>> permissions = manual ? originals.values().stream().collect(Collectors.toMap(
                row -> key(PdSpuSkuEnum.SPU.getType(), row.getInquiryProductId()),
                row -> Map.<String, Object>of("active", !Objects.equals(row.getIsQuoted(),
                        BizInquiryProductQuotationStatusEnum.INVALID.getValue()), "product_edit", true)))
                : permissions(List.of(head.getInquiryId()));
        Set<String> editable = permissions.entrySet().stream().filter(entry -> productEditable(entry.getValue()))
                .map(Map.Entry::getKey).collect(Collectors.toSet());
        // 3. 校验请求卡片、推荐和报价行的真实归属及重复操作。
        Set<Long> productIds = new HashSet<>();
        Set<Long> touchedRecommendations = new HashSet<>();
        Set<Long> touchedQuotes = new HashSet<>();
        Set<Long> users = currentUserIds();
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        for (InqPurInquiryAppProductSaveVo product : products) {
            if (manual && (!appRows(product.getAddRecommendList()).isEmpty() || !appRows(product.getUpdateRecommendList()).isEmpty()
                    || !appRows(product.getDeleteRecommendIdList()).isEmpty())) {
                throw new ServiceException(InqErrorCode.E92089);
            }
            InqSaleInquiryProductSpu original = originals.get(product.getInquiryProductId());
            if (original == null || !productIds.add(product.getInquiryProductId())
                    || Objects.equals(original.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())) {
                throw new ServiceException(InqErrorCode.E92099);
            }
            if (manual && product.getPdId() != null && !Objects.equals(product.getPdId(), original.getPdId())
                    && (!appRows(product.getUpdateQuotationList()).isEmpty()
                    || !appRows(product.getDeleteQuotationIdList()).isEmpty())) {
                // 换产品会清理旧报价，只接受新产品的新增报价，不能继续修改旧产品报价行。
                throw new ServiceException(InqErrorCode.E92098);
            }
            if (manual && JHLongUtil.isNotNullOrZero(original.getPdId())
                    && (product.getPdId() == null || Objects.equals(product.getPdId(), original.getPdId()))) {
                requireUnchanged(product, original, InqErrorCode.E92098);
            }
            String key = key(PdSpuSkuEnum.SPU.getType(), original.getInquiryProductId());
            if (!editable.contains(key)) {
                requireUnchanged(product, original);
            }
            InqAppQuotationScope scope = new InqAppQuotationScope(head.getInquiryId(), original.getInquiryProductId(),
                    PdSpuSkuEnum.SPU.getType(),
                    permissions, quotes, touchedQuotes, users, manager);
            validateQuotes(product.getAddQuotationList(), product.getUpdateQuotationList(), product.getDeleteQuotationIdList(), scope);
            validateRecommendations(product, recommends, touchedRecommendations, scope);
        }
        log.debug("APP询价整单权限校验完成，inquiryId={}，productCount={}，editableCount={}",
                head.getInquiryId(), products.size(), editable.size());
        return editable;
    }

    /**
     * 手动新增单不支持参与人维护；容忍 APP 编辑页无修改内容的默认 personReqVo 外壳。
     *
     * @param request   参与人修改参数，允许为空或仅携带当前采购单 ID
     * @param inquiryId 当前采购询价单 ID
     * @return 是否包含实际参与人修改或其他单据引用
     */
    private boolean hasParticipantUpdate(InqPurInquiryPersonReqVo request, Long inquiryId) {
        return request != null && (request.getSaleInquiryId() != null
                || request.getPurInquiryId() != null && !Objects.equals(request.getPurInquiryId(), inquiryId)
                || request.getInquiryProductIds() != null && !request.getInquiryProductIds().isEmpty()
                || request.getUserIds() != null && !request.getUserIds().isEmpty()
                || request.getIsSeeUnAssign() != null);
    }

    private void validateRecommendations(InqPurInquiryAppProductSaveVo product, Map<Long, InqPurInquiryProductSpuRecommend> originals,
                                         Set<Long> touchedRecommendations, InqAppQuotationScope scope) {
        boolean parentEditable = productEditable(scope.permissions().get(
                key(PdSpuSkuEnum.SPU.getType(), product.getInquiryProductId())));
        if ((!appRows(product.getAddRecommendList()).isEmpty() || !appRows(product.getDeleteRecommendIdList()).isEmpty()) && !parentEditable) {
            throw new ServiceException(InqErrorCode.E92015);
        }
        for (Long id : appRows(product.getDeleteRecommendIdList())) {
            requireRecommendation(originals.get(id), product.getInquiryProductId(), touchedRecommendations);
        }
        for (InqPurInquiryAppProductSpuRecommendSaveVo rec : appRows(product.getUpdateRecommendList())) {
            InqPurInquiryProductSpuRecommend original = originals.get(rec.getId());
            requireRecommendation(original, product.getInquiryProductId(), touchedRecommendations);
            if (!productEditable(scope.permissions().get(
                    key(PdSpuSkuEnum.SKU.getType(), rec.getId())))) {
                requireUnchanged(rec, original);
            }
            if (original.getPdId() != null && rec.getPdId() != null && !Objects.equals(original.getPdId(), rec.getPdId())
                    && (!appRows(rec.getUpdateQuotationList()).isEmpty() || !appRows(rec.getDeleteQuotationIdList()).isEmpty())) {
                // 换档案会清旧报价，只接受新报价，不能把旧报价身份写到新档案。
                throw new ServiceException(InqErrorCode.E92098);
            }
            validateQuotes(rec.getAddQuotationList(), rec.getUpdateQuotationList(), rec.getDeleteQuotationIdList(),
                    new InqAppQuotationScope(original.getInquiryId(), original.getId(), PdSpuSkuEnum.SKU.getType(),
                            scope.permissions(), scope.quotes(),
                            scope.touched(), scope.users(), scope.manager()));
        }
        for (InqPurInquiryAppProductSpuRecommendSaveVo rec : appRows(product.getAddRecommendList())) {
            if (rec.getId() != null || !appRows(rec.getUpdateQuotationList()).isEmpty() || !appRows(rec.getDeleteQuotationIdList()).isEmpty()
                    || appRows(rec.getAddQuotationList()).stream().anyMatch(quote -> quote.getId() != null)) {
                throw new ServiceException(InqErrorCode.E92100);
            }
        }
    }

    private void validateQuotes(List<InqPurInquiryAppProductQuotationSaveVo> added,
                                List<InqPurInquiryAppProductQuotationSaveVo> updated, List<Long> deleted, InqAppQuotationScope scope) {
        Map<String, Object> permission = scope.permissions().get(key(scope.type(), scope.productId()));
        if (!appRows(added).isEmpty() && !canAdd(permission)) {
            throw new ServiceException(InqErrorCode.E92015);
        }
        for (InqPurInquiryAppProductQuotationSaveVo quote : appRows(added)) {
            if (quote.getId() != null) {
                throw new ServiceException(InqErrorCode.E92085);
            }
        }
        for (Long id : ids(updated, deleted)) {
            InqPurInquiryProductQuotation original = scope.quotes().get(id);
            if (original == null || !scope.touched().add(id) || !Objects.equals(original.getInquiryId(), scope.inquiryId())
                    || !Objects.equals(original.getPdInfoId(), scope.productId()) || !Objects.equals(original.getSpuPdType(), scope.type())
                    || Objects.equals(original.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                    || (!scope.manager() && !scope.users().contains(original.getPurchaseQuoterId())
                    && !(original.getPurchaseQuoterId() == null && productEditable(permission)))) {
                throw new ServiceException(InqErrorCode.E92015);
            }
        }
    }

    private List<Long> ids(List<InqPurInquiryAppProductQuotationSaveVo> updated, List<Long> deleted) {
        List<Long> ids = new ArrayList<>(appRows(deleted));
        appRows(updated).stream().map(InqPurInquiryAppProductQuotationSaveVo::getId).forEach(ids::add);
        return ids;
    }

    private void requireRecommendation(InqPurInquiryProductSpuRecommend original, Long parentId, Set<Long> touched) {
        if (original == null || !Objects.equals(original.getInquiryProductId(), parentId) || !touched.add(original.getId())
                || Objects.equals(original.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
    }

    private void requireUnchanged(Object request, Object original) {
        requireUnchanged(request, original, InqErrorCode.E92015);
    }

    /**
     * 复核非空快照字段，按入口区分权限不足与已建档资料禁止直接修改。
     */
    private void requireUnchanged(Object request, Object original, ErrorCodeModel errorCode) {
        BeanWrapperImpl requested = new BeanWrapperImpl(request);
        BeanWrapperImpl persisted = new BeanWrapperImpl(original);
        for (String field : APP_PRODUCT_FIELDS) {
            if (requested.isReadableProperty(field) && persisted.isReadableProperty(field)) {
                Object value = requested.getPropertyValue(field);
                if (value != null && !Objects.equals(value, persisted.getPropertyValue(field))) {
                    throw new ServiceException(errorCode);
                }
            }
        }
    }

    private <T> List<T> appRows(List<T> rows) {
        if (rows != null && rows.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        return rows == null ? List.of() : rows;
    }

    /**
     * 批量查询可见范围；手动新增单按制单人及其权限层级控制。
     *
     * @param ids 查询单据
     * @return 可见标识
     */
    public Set<Long> visibleIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Set.of();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return new HashSet<>(writeMapper.findVisibleInquiryIds(ids, currentUserIds(), simpleUser.getOrgId(),
                SecurityUtil.getUser().isOrgGeneralManager()));
    }

    /**
     * 按一次批量查询构建产品权限，循环组装不访问数据库。
     *
     * @param inquiryIds 采购头
     * @return 产品类型与主键组成的权限索引
     */
    public Map<String, Map<String, Object>> permissions(Collection<Long> inquiryIds) {
        if (inquiryIds.isEmpty()) {
            return Map.of();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return writeMapper.quotationProductPermissions(inquiryIds, currentUserIds(), simpleUser.getOrgId(),
                SecurityUtil.getUser().isOrgGeneralManager()).stream().collect(Collectors.toMap(
                row -> key(((Number) row.get("product_type")).intValue(), ((Number) row.get("product_id")).longValue()),
                row -> row));
    }

    /**
     * 新增报价必须命中当前有效卡片，并拥有保留单的整卡权限。
     *
     * @param head      当前采购头
     * @param productId 普通或推荐主键
     * @param type      0普通，1推荐
     */
    public void requireAdd(InqPurInquirySheet head, Long productId, int type) {
        requireScope(head);
        boolean manual = Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        if (Objects.equals(head.getSource(), InqPurInquirySourceEnum.MIGRATED.getValue())) {
            throw new ServiceException(InqErrorCode.E92072);
        }
        if (manual && !Objects.equals(type, PdSpuSkuEnum.SPU.getType())) {
            throw new ServiceException(InqErrorCode.E92089);
        }
        Map<String, Object> permission = permissions(List.of(head.getInquiryId())).get(key(type, productId));
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        boolean manualOwner = manual && (manager || currentUserIds().contains(head.getPreparedBy()));
        if (!active(permission) || (!manualOwner && !productEditable(permission))) {
            log.debug("询价新增报价拒绝，inquiry={}，product={}，type={}", head.getInquiryId(), productId, type);
            throw new ServiceException(InqErrorCode.E92015);
        }
    }

    /**
     * 编辑报价只允许保留单的本人及下级行或总经理，不另计来源权限。
     *
     * @param head      当前头
     * @param quotation 当前真实报价
     */
    public void requireEdit(InqPurInquirySheet head, InqPurInquiryProductQuotation quotation) {
        requireScope(head);
        boolean manual = Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue());
        if (Objects.equals(head.getSource(), InqPurInquirySourceEnum.MIGRATED.getValue())) {
            throw new ServiceException(InqErrorCode.E92072);
        }
        if (manual && !Objects.equals(quotation.getSpuPdType(), PdSpuSkuEnum.SPU.getType())) {
            throw new ServiceException(InqErrorCode.E92089);
        }
        Map<String, Object> permission = permissions(List.of(head.getInquiryId()))
                .get(key(quotation.getSpuPdType(), quotation.getPdInfoId()));
        Set<Long> users = currentUserIds();
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        boolean manualOwner = manual && (manager || users.contains(head.getPreparedBy()));
        boolean owner = manualOwner || users.contains(quotation.getPurchaseQuoterId())
                || (quotation.getPurchaseQuoterId() == null && productEditable(permission));
        if (!active(permission) || (manual ? !manualOwner : !manager && !owner)
                || !Objects.equals(head.getInquiryId(), quotation.getInquiryId())
                || Objects.equals(quotation.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())) {
            throw new ServiceException(InqErrorCode.E92015);
        }
    }

    /**
     * 判断整卡编辑能力，不因来源归属扩权。
     *
     * @param permission 产品权限
     * @return 可编辑整卡
     */
    public boolean productEditable(Map<String, Object> permission) {
        return active(permission) && flag(permission.get("product_edit"));
    }

    /**
     * 快捷建档保留产品写权限，但不因单据或卡片状态阻止首次档案关联。
     *
     * @param permission 产品权限
     * @return 当前用户是否有产品写权限
     */
    public boolean productArchiveEditable(Map<String, Object> permission) {
        return permission != null && flag(permission.get("inquiry_editable")) && flag(permission.get("product_edit"));
    }

    /**
     * 判断新增本人报价能力，失效产品和完成单据均不可新增。
     *
     * @param permission 产品权限
     * @return 允许新增
     */
    public boolean canAdd(Map<String, Object> permission) {
        return productEditable(permission);
    }

    /**
     * 查询普通卡可见范围，包括推荐卡有本人报价但母卡无报价的情况。
     *
     * @param inquiryId 采购头
     * @return 可见普通卡主键
     */
    public Set<Long> visibleParentIds(Long inquiryId) {
        return permissions(List.of(inquiryId)).values().stream().filter(row -> flag(row.get("product_edit"))
                        || flag(row.get("quotation_owned")))
                .map(row -> ((Number) row.get("parent_id")).longValue()).collect(Collectors.toSet());
    }

    /**
     * 构造普通和推荐卡不会混用的报价权限索引键。
     *
     * @param type      产品类型
     * @param productId 卡片主键
     * @return 索引键
     */
    public String key(Integer type, Long productId) {
        return type + ":" + productId;
    }

    /**
     * 按保留单权限批量确定可查看他人报价的卡，完成/失效仍可查看历史。
     *
     * @param inquiryIds 真实采购头
     * @return 产品类型与卡片主键组成的集合
     */
    public Set<String> readablePriceProducts(Collection<Long> inquiryIds) {
        Set<Long> users = currentUserIds();
        Set<Long> participantHeads = personService.purParticipants(List.copyOf(inquiryIds)).stream()
                .filter(row -> users.contains(row.getUserId())).map(row -> row.getPurInquiryId()).collect(Collectors.toSet());
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        boolean responsibleCanSee = Boolean.TRUE.equals(paramSettingService.getBooleanValue(
                SysParamKeyEnum.PURCHASE_RFQ_QUOTATION_ISOLATE, SecurityUtil.getSimpleUser().getOrgId()));
        return permissions(inquiryIds).entrySet().stream().filter(entry -> manager
                        || participantHeads.contains(((Number) entry.getValue().get("inquiry_id")).longValue())
                        || (responsibleCanSee && flag(entry.getValue().get("product_edit"))))
                .map(Map.Entry::getKey).collect(Collectors.toSet());
    }

    private boolean active(Map<String, Object> permission) {
        return permission != null && flag(permission.get("active"));
    }

    private boolean flag(Object value) {
        return Boolean.TRUE.equals(value) || (value instanceof Number number
                && number.intValue() == YesNoEnum.YES.getValue());
    }

    /**
     * 每次发现均从真实对象读取归属，锁后重读防止并发合并或转换改挂。
     *
     * @param scope 当前请求发现范围
     * @return 文件对象真实归属
     */
    Map<String, Map<String, Object>> discoverFileOwners(InqLegacyWriteScope scope) {
        List<BizFileReq> requests = inquiryFiles(scope.getFiles());
        if (requests.isEmpty()) {
            return Map.of();
        }
        Map<String, BizFileReq> unique = new HashMap<>();
        for (BizFileReq request : requests) {
            if (!JHLongUtil.isNotNullOrZero(request.getObjId())) {
                throw new ServiceException(InqErrorCode.E92099);
            }
            unique.putIfAbsent(key(request), request);
        }
        Map<String, Map<String, Object>> owners = new HashMap<>();
        for (Map<String, Object> owner : writeMapper.fileOwners(unique.values())) {
            String key = owner.get("obj_type") + ":" + owner.get("obj_id");
            if (owners.putIfAbsent(key, owner) != null) {
                throw new ServiceException(InqErrorCode.E92098);
            }
            add(scope.getPurchaseIds(), number(owner.get("purchase_id")));
            add(scope.getSaleIds(), number(owner.get("sale_id")));
        }
        if (!owners.keySet().equals(unique.keySet())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        return owners;
    }

    /**
     * 全批校验权限与文件授权，并只接纳文件可编辑字段。
     *
     * @param scope  原请求范围
     * @param write  已持头锁
     * @param before 当前聚合资料
     */
    void validateFileRequests(InqLegacyWriteScope scope, InqInquiryWriteContext write, InqInquirySnapshot before) {
        Map<String, Map<String, Object>> owners = discoverFileOwners(scope);
        if (owners.isEmpty()) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<Long> users = currentUserIds();
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        Set<Long> products = owners.values().stream().map(owner -> number(owner.get("product_id")))
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        Map<Long, Map<String, Object>> permissions = products.isEmpty() ? Map.of()
                : writeMapper.fileProductPermissions(products, users, simpleUser.getOrgId(), manager).stream()
                .collect(Collectors.toMap(row -> number(row.get("product_id")), Function.identity()));
        List<BizFileReq> requests = inquiryFiles(scope.getFiles());
        Set<Long> fileIds = requests.stream().flatMap(request -> request.getAddFileList().stream())
                .map(SysFileRelated::getFileId).collect(Collectors.toSet());
        Map<Long, SysFile> files = fileIds.isEmpty() ? Map.of() : dataMapper.bindableFiles(fileIds).stream()
                .collect(Collectors.toMap(SysFile::getFileId, Function.identity()));
        if (!files.keySet().containsAll(fileIds)) {
            throw new ServiceException(InqErrorCode.E92099);
        }
        Set<Long> headerEditableIds = new HashSet<>();
        for (BizFileReq request : requests) {
            Map<String, Object> owner = owners.get(key(request));
            Long purchaseId = number(owner.get("purchase_id"));
            Long quotationId = number(owner.get("quotation_id"));
            Long productId = number(owner.get("product_id"));
            Long saleId = number(owner.get("sale_id"));
            boolean sale = Set.of(FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
                            FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType(), FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType())
                    .contains(request.getObjType()) && JHLongUtil.isNotNullOrZero(saleId);
            InqPurInquirySheet head = write.getPurchaseHeads().get(purchaseId);
            if (JHLongUtil.isNotNullOrZero(purchaseId) && !JHLongUtil.isNotNullOrZero(quotationId)
                    && !JHLongUtil.isNotNullOrZero(productId) && !sale
                    && (head == null || !Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue()))) {
                headerEditableIds.add(purchaseId);
            }
        }
        if (!headerEditableIds.isEmpty()) {
            requireEditable(headerEditableIds);
        }
        Set<String> changedObjects = new HashSet<>();
        for (BizFileReq request : requests) {
            if (!changedObjects.add(key(request))) {
                throw new ServiceException(InqErrorCode.E92099);
            }
            Set<Long> additions = new HashSet<>();
            for (SysFileRelated row : request.getAddFileList()) {
                boolean alreadyBound = before.getFiles().values().stream().anyMatch(original ->
                        Objects.equals(original.getFileId(), row.getFileId()) && Objects.equals(original.getObjId(), request.getObjId())
                                && Objects.equals(original.getObjType(), request.getObjType()));
                boolean alsoTouched = request.getUpdateFileList().stream().anyMatch(update -> {
                    SysFileRelated original = before.getFiles().get(update.getRelatedId());
                    return original != null && Objects.equals(original.getFileId(), row.getFileId());
                }) || request.getDeleteIdList().stream().anyMatch(id -> {
                    SysFileRelated original = before.getFiles().get(id);
                    return original != null && Objects.equals(original.getFileId(), row.getFileId());
                });
                if (!additions.add(row.getFileId()) || alsoTouched) {
                    throw new ServiceException(InqErrorCode.E92099);
                }
            }
            Map<String, Object> owner = owners.get(key(request));
            requireFileEditable(owner, permissions, write, before, users, headerEditableIds);
            requireRelations(request, before);
            // 新增关联身份和公共字段由框架/保存服务生成，客户端不能把既有主键搬到别的对象。
            request.getAddFileList().forEach(row -> {
                SysFile file = files.get(row.getFileId());
                row.setRelatedId(null);
                row.setObjId(request.getObjId());
                row.setObjType(request.getObjType());
                row.setFileRealName(file.getFileRealName());
                row.setTenantId(simpleUser.getTenantId());
                row.setOrgId(simpleUser.getOrgId());
            });
        }
    }

    /**
     * 按保留单权限批量返回可读文件对象，报价附件按价格或已发布销售权限读取。
     *
     * @param requests 去重后的真实文件对象
     * @return 文件类型与对象主键组成的可读集合
     */
    Set<String> readableFileObjects(List<BizFileReq> requests) {
        InqLegacyWriteScope scope = new InqLegacyWriteScope();
        scope.setFiles(requests);
        Map<String, Map<String, Object>> owners = discoverFileOwners(scope);
        if (owners.isEmpty()) {
            return Set.of();
        }
        Set<Long> users = currentUserIds();
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        Map<Long, InqPurInquirySheet> heads = scope.getPurchaseIds().isEmpty() ? Map.of()
                : writeMapper.findPurchaseHeads(scope.getPurchaseIds()).stream()
                .collect(Collectors.toMap(InqPurInquirySheet::getInquiryId, Function.identity()));
        if (!heads.keySet().containsAll(scope.getPurchaseIds())) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        heads.values().forEach(head -> {
            requireScope(head);
            add(scope.getSaleIds(), head.getSourceOrderId());
        });
        Set<Long> saleIds = visibleSaleIds(scope.getSaleIds());
        Set<Long> visibleHeads = visibleIds(scope.getPurchaseIds());
        Map<String, Map<String, Object>> permissions = permissions(scope.getPurchaseIds());
        Set<String> priceProducts = scope.getPurchaseIds().isEmpty() ? Set.of()
                : readablePriceProducts(scope.getPurchaseIds());
        Map<Long, InqPurInquiryProductQuotation> quotes = scope.getPurchaseIds().isEmpty() ? Map.of()
                : dataMapper.quotations(scope.getPurchaseIds()).stream()
                .collect(Collectors.toMap(InqPurInquiryProductQuotation::getId, Function.identity()));
        Set<String> readable = new HashSet<>();
        for (BizFileReq request : inquiryFiles(requests)) {
            Map<String, Object> owner = owners.get(key(request));
            Long purchaseId = number(owner.get("purchase_id"));
            InqPurInquirySheet head = heads.get(purchaseId);
            Long saleId = number(owner.get("sale_id"));
            boolean sale = JHLongUtil.isNotNullOrZero(saleId) && saleIds.contains(saleId);
            boolean manualOwner = head != null && Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())
                    && hasPersonalOperatorPermission(head, users, manager);
            if (head != null && Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue()) && !manualOwner) {
                continue;
            }
            Long quotationId = number(owner.get("quotation_id"));
            Long productId = number(owner.get("recommendation_id"));
            int type = productId == null ? PdSpuSkuEnum.SPU.getType() : PdSpuSkuEnum.SKU.getType();
            if (productId == null) {
                productId = number(owner.get("product_id"));
            }
            boolean allowed;
            if (quotationId != null) {
                InqPurInquiryProductQuotation quote = quotes.get(quotationId);
                allowed = quote != null && (manualOwner || users.contains(quote.getPurchaseQuoterId())
                        || priceProducts.contains(key(quote.getSpuPdType(), quote.getPdInfoId())));
                // 报价文件所属发现需从真实采购头补销售归属，未发布手动新增单资料不向销售开放。
                allowed = allowed || (quote != null && head != null
                        && JHLongUtil.isNotNullOrZero(head.getSourceOrderId())
                        && saleIds.contains(head.getSourceOrderId())
                        && !Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue()));
            } else if (productId != null) {
                Map<String, Object> permission = permissions.get(key(type, productId));
                allowed = manualOwner || sale || (permission != null && (flag(permission.get("product_edit"))
                        || flag(permission.get("quotation_owned"))));
            } else {
                allowed = manualOwner || sale || visibleHeads.contains(purchaseId);
            }
            if (allowed) {
                readable.add(key(request));
            }
        }
        return readable;
    }

    private void requireFileEditable(Map<String, Object> owner, Map<Long, Map<String, Object>> permissions,
                                     InqInquiryWriteContext write, InqInquirySnapshot before, Set<Long> users,
                                     Set<Long> headerEditableIds) {
        boolean manager = SecurityUtil.getUser().isOrgGeneralManager();
        Long purchaseId = number(owner.get("purchase_id"));
        if (JHLongUtil.isNotNullOrZero(purchaseId) && Objects.equals(write.getPurchaseHeads().get(purchaseId).getSheetStatus(),
                BizInquiryStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(InqErrorCode.E92014);
        }
        Long quotationId = number(owner.get("quotation_id"));
        InqPurInquirySheet head = write.getPurchaseHeads().get(purchaseId);
        if (head != null && Objects.equals(head.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            // 手动新增单报价人为空，文件操作仍按制单人层级鉴权，不误用正式单报价人条件。
            requirePersonal(head, users, manager);
            InqPurInquiryProductQuotation quote = before.getQuotations().get(quotationId);
            if (quote != null && !Objects.equals(quote.getSpuPdType(), PdSpuSkuEnum.SPU.getType())) {
                throw new ServiceException(InqErrorCode.E92089);
            }
            Long productId = number(owner.get("product_id"));
            if ((JHLongUtil.isNotNullOrZero(quotationId) && (quote == null
                    || Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())))
                    || (JHLongUtil.isNotNullOrZero(productId) && (!before.getProducts().containsKey(productId)
                    || Objects.equals(before.getProducts().get(productId).getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())))) {
                throw new ServiceException(InqErrorCode.E92015);
            }
            return;
        }
        if (JHLongUtil.isNotNullOrZero(quotationId)) {
            InqPurInquiryProductQuotation quote = before.getQuotations().get(quotationId);
            if (quote == null || Objects.equals(quote.getIsQuoted(), BizInquiryProductQuotationStatusEnum.INVALID.getValue())
                    || (!manager && !users.contains(quote.getPurchaseQuoterId()))) {
                throw new ServiceException(InqErrorCode.E92015);
            }
            return;
        }
        Long productId = number(owner.get("product_id"));
        int objectType = ((Number) owner.get("obj_type")).intValue();
        boolean sale = Set.of(FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
                        FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType(), FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType())
                .contains(objectType) && JHLongUtil.isNotNullOrZero(number(owner.get("sale_id")));
        if (JHLongUtil.isNotNullOrZero(productId)) {
            Map<String, Object> permission = permissions.get(productId);
            if (permission == null || Objects.equals(number(permission.get("is_quoted")),
                    BizInquiryProductQuotationStatusEnum.INVALID.getValue().longValue())
                    || !Boolean.TRUE.equals(permission.get(sale ? "sale_edit" : "purchase_edit"))
                    && !Objects.equals(number(permission.get(sale ? "sale_edit" : "purchase_edit")),
                    YesNoEnum.YES.getValue().longValue())) {
                throw new ServiceException(InqErrorCode.E92015);
            }
            if (sale) {
                scopeSalesProduct(write, productId);
            }
        } else if (!manager && sale && !users.contains(write.getSaleHeads().get(number(owner.get("sale_id"))).getPreparedBy())) {
            throw new ServiceException(InqErrorCode.E92015);
        } else if (!sale && JHLongUtil.isNotNullOrZero(purchaseId)) {
            if (!headerEditableIds.contains(purchaseId)) {
                throw new ServiceException(InqErrorCode.E92015);
            }
        }
    }

    private void scopeSalesProduct(InqInquiryWriteContext write, Long productId) {
        write.getSalesFileProductIds().add(productId);
    }

    private void requireRelations(BizFileReq request, InqInquirySnapshot before) {
        Set<Long> changes = new HashSet<>();
        for (Long relatedId : request.getDeleteIdList()) {
            requireRelation(request, before.getFiles().get(relatedId));
            if (!changes.add(relatedId)) {
                throw new ServiceException(InqErrorCode.E92099);
            }
        }
        List<SysFileRelated> sanitized = new ArrayList<>();
        for (SysFileRelated update : request.getUpdateFileList()) {
            SysFileRelated original = before.getFiles().get(update.getRelatedId());
            requireRelation(request, original);
            if (!changes.add(update.getRelatedId()) || (JHLongUtil.isNotNullOrZero(update.getFileId())
                    && !Objects.equals(update.getFileId(), original.getFileId()))) {
                throw new ServiceException(InqErrorCode.E92099);
            }
            // 更新只允许改显示名、备注和主图，不允许借文件接口改归属、上传者或文件身份。
            SysFileRelated safe = BeanUtil.copyProperties(original, SysFileRelated.class);
            safe.setObjFileName(update.getObjFileName());
            safe.setRemarks(update.getRemarks());
            safe.setIsMain(update.getIsMain());
            sanitized.add(safe);
        }
        request.setUpdateFileList(sanitized);
    }

    private void requireRelation(BizFileReq request, SysFileRelated row) {
        if (row == null || !Objects.equals(row.getObjType(), request.getObjType()) || !Objects.equals(row.getObjId(), request.getObjId())) {
            throw new ServiceException(InqErrorCode.E92099);
        }
    }

    private List<BizFileReq> inquiryFiles(List<BizFileReq> requests) {
        if (requests == null || requests.size() > 200 || requests.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        List<BizFileReq> files = requests.stream().filter(request -> request.getObjType() != null && TYPES.contains(request.getObjType())).toList();
        for (BizFileReq file : files) {
            if (file.getAddFileList() == null || file.getUpdateFileList() == null || file.getDeleteIdList() == null
                    || file.getAddFileList().size() + file.getUpdateFileList().size() + file.getDeleteIdList().size() > 500
                    || file.getAddFileList().stream().anyMatch(Objects::isNull)
                    || file.getUpdateFileList().stream().anyMatch(Objects::isNull)
                    || file.getDeleteIdList().stream().anyMatch(Objects::isNull)) {
                throw new ServiceException(InqErrorCode.E92100);
            }
        }
        return files;
    }

    private Long number(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private void add(Collection<Long> ids, Long id) {
        if (JHLongUtil.isNotNullOrZero(id)) {
            ids.add(id);
        }
    }

    private String key(BizFileReq request) {
        return request.getObjType() + ":" + request.getObjId();
    }
}
