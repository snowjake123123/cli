package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.dao.inq.InqInquiryDataMapper;
import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.dao.inq.InqPurInquirySheetMapper;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.InqPurInquirySourceEnum;
import com.huake.erp.business.enums.sale.BizInquiryProductQuotationStatusEnum;
import com.huake.erp.business.enums.sale.BizInquiryQuotationStatusEnum;
import com.huake.erp.business.service.inq.model.InqInquiryArchives;
import com.huake.erp.business.service.inq.model.InqInquirySnapshot;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo.InqPurInquiryAppProductQuotationSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppSaveVo.InqPurInquiryAppProductSaveVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonalCreateReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonalDeleteReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonalProductCreateReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonalProductDeleteReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPreparedByReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquirySheetQueryVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryPersonalCreateRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryPersonalProductCreateRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileMainImgEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.UserStatusEnum;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 手动新增单独立建单与原子删除，不进入销售生成、群聊或报价流程。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Service
public class InqPurInquiryPersonalService {

    @Resource
    private InqInquiryWriteGuardService guardService;
    @Resource
    private InqPurInquirySheetPermissionQueryService accessService;
    @Resource
    private InqInquirySnapshotService snapshotService;
    @Resource
    private InqInquiryWriteMapper writeMapper;
    @Resource
    private InqPurInquirySheetMapper sheetMapper;
    @Resource
    private InqInquiryDataMapper dataMapper;
    @Resource
    private SysCodeRuleBillService codeService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private InqPurInquiryProductSpuService productService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private InqPurInquiryQuotationLadderService ladderService;
    @Resource
    private InqPurInquiryQuotationPackageService packageService;
    @Resource
    private InqPurInquirySheetService sheetService;

    /**
     * APP 编辑手动新增单时追加普通产品卡，复用首次新增的组装、校验、报价及公共附件保存。
     *
     * @param head     已锁定的手动新增单
     * @param requests 新普通产品卡及初始报价，不接受任何已有行主键
     */
    @Transactional(rollbackFor = Exception.class)
    public void addAppProducts(InqPurInquirySheet head, List<InqPurInquiryAppProductSaveVo> requests) {
        // 1. 复核单据权限，按首次新增规则生成新产品、报价身份及文件关联。
        accessService.requirePersonal(head);
        if (requests == null || requests.isEmpty() || requests.size() > NumberConstants.TWO_HUNDRED) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        log.info("APP手动新增单追加产品开始，inquiryId={}，productCount={}", head.getInquiryId(), requests.size());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<InqSaleInquiryProductSpu> products = new ArrayList<>();
        List<InqPurInquiryProductQuotation> quotations = new ArrayList<>();
        List<BizFileReq> files = new ArrayList<>();
        for (InqPurInquiryAppProductSaveVo request : requests) {
            validateCreateProduct(request);
            InqSaleInquiryProductSpu product = buildProduct(request, head, simpleUser);
            products.add(product);
            files.addAll(buildProductFiles(request, product.getInquiryProductId()));
            quotations.addAll(buildQuotations(request, product, head, simpleUser, files));
        }
        if (quotations.size() > NumberConstants.TWO_HUNDRED) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        prepareManualQuotations(products, quotations);
        if (!quotations.isEmpty() && !dataMapper.duplicateFinalQuotations(quotations).isEmpty()) {
            throw new ServiceException(InqErrorCode.E92059);
        }
        // 2. 整批写入并复用 SKU 档案、公共附件关联；沿用外层编辑事务统一提交。
        if (dataMapper.insertProducts(products) != products.size()
                || !quotations.isEmpty() && dataMapper.insertQuotations(quotations) != quotations.size()) {
            throw new ServiceException(InqErrorCode.E92097);
        }
        saveQuotationArchives(quotations);
        if (!files.isEmpty()) {
            sysFileService.updateFileRelated(files);
        }
        InqInquirySnapshot snapshot = snapshotService.load(List.of(head.getInquiryId()), List.of());
        dataMapper.updatePersonalCount(head.getInquiryId(), activeProductCount(snapshot.getProducts().values()));
        log.info("APP手动新增单追加产品完成，inquiryId={}，productCount={}", head.getInquiryId(), products.size());
    }

    /**
     * APP 手动新增单换产品，保留卡片身份并从新档案回填资料，旧报价及关联资料统一清理。
     *
     * @param head     已锁定并通过整单修改权限校验的手动新增单
     * @param requests 本次普通产品卡修改增量
     */
    @Transactional(rollbackFor = Exception.class)
    public void replaceAppProducts(InqPurInquirySheet head, List<InqPurInquiryAppProductSaveVo> requests) {
        if (requests == null || requests.isEmpty()) {
            return;
        }
        log.info("APP手动新增单换产品开始，inquiryId={}，requestCount={}", head.getInquiryId(), requests.size());
        // 1. 仅允许当前手动单换到有效档案，未传或传回原 pdId 均不修改已建档资料。
        accessService.requirePersonal(head);
        Map<Long, InqSaleInquiryProductSpu> originals = dataMapper.products(List.of(head.getInquiryId()), List.of()).stream()
                .collect(Collectors.toMap(InqSaleInquiryProductSpu::getInquiryProductId, Function.identity()));
        List<InqPurInquiryAppProductSaveVo> replacements = requests.stream()
                .filter(row -> row.getPdId() != null && originals.containsKey(row.getInquiryProductId())
                        && !Objects.equals(row.getPdId(), originals.get(row.getInquiryProductId()).getPdId()))
                .toList();
        if (replacements.isEmpty()) {
            return;
        }
        if (replacements.stream().anyMatch(row -> !JHLongUtil.isNotNullOrZero(row.getPdId()) || row.getPdId() < 0
                || row.getUpdateQuotationList() != null && !row.getUpdateQuotationList().isEmpty()
                || row.getDeleteQuotationIdList() != null && !row.getDeleteQuotationIdList().isEmpty())) {
            throw new ServiceException(InqErrorCode.E92098);
        }
        InqInquiryArchives archives = productService.inquiryArchives(
                replacements.stream().map(InqPurInquiryAppProductSaveVo::getPdId).toList(), List.of(), List.of(), List.of(), true);
        List<InqSaleInquiryProductSpu> updates = new ArrayList<>();
        for (InqPurInquiryAppProductSaveVo request : replacements) {
            InqSaleInquiryProductSpu product = originals.get(request.getInquiryProductId());
            PdInfoSpu archive = archives.getProducts().get(request.getPdId());
            PdInfoDetail unit = archives.getUnits().get(request.getPdId());
            product.setPdId(archive.getPdId());
            product.setPdCode(archive.getPdCode());
            product.setPdCnName(archive.getPdCnName());
            product.setPdCnModel(archive.getPdCnModel());
            product.setSpecsCnName(archive.getSpecsCnName());
            product.setMeterUnitName(unit == null ? null : unit.getMeterUnitName());
            product.setMeterUnitEnName(unit == null ? null : unit.getMeterUnitEnName());
            product.setMeterUnitSymbol(unit == null ? null : unit.getMeterUnitSymbol());
            updates.add(product);
        }
        // 2. 复用既有清理及批量写入；先清旧报价，再由外层保存新产品报价，异常随整单回滚。
        List<Long> productIds = updates.stream().map(InqSaleInquiryProductSpu::getInquiryProductId).toList();
        List<Long> quotationIds = dataMapper.quotations(List.of(head.getInquiryId())).stream()
                .filter(row -> Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType()) && productIds.contains(row.getPdInfoId()))
                .map(InqPurInquiryProductQuotation::getId).toList();
        if (!quotationIds.isEmpty()) {
            sheetService.deleteQuotationRelatedDataByQuotationIds(quotationIds);
            dataMapper.deleteQuotations(quotationIds);
        }
        dataMapper.updateProducts(updates);
        log.info("APP手动新增单换产品完成，inquiryId={}，productCount={}", head.getInquiryId(), updates.size());
    }

    /**
     * APP 新增复用编辑契约，仅适配单头字段，整单保存复用 PC 新增流程。
     *
     * @param request APP 产品卡及初始报价，不接受编辑或推荐品操作
     * @return 新单主键及实际单号
     * @throws ServiceException 请求含不适用的操作时拒绝新增
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InqPurInquiryPersonalCreateRespVo createApp(InqPurInquiryAppSaveVo request) {
        if (request == null || request.getPersonReqVo() != null
                || request.getAddProductList() != null && !request.getAddProductList().isEmpty()
                || request.getDeleteProductIds() != null && !request.getDeleteProductIds().isEmpty()) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        InqPurInquiryPersonalCreateReqVo createRequest = new InqPurInquiryPersonalCreateReqVo();
        createRequest.setSheetCode(request.getSheetCode());
        createRequest.setSheetDate(request.getSheetDate());
        createRequest.setPreparedBy(request.getPreparedBy());
        createRequest.setProducts(request.getProductReqVoList());
        // 本入口已开启整单事务；内部复用 create，不拆成先建单再编辑的两个事务。
        return create(createRequest);
    }

    /**
     * 创建独立手动新增单，业务身份由服务端固定。
     *
     * @param request 本次建单请求
     * @return 可用于继续编辑的精简结果
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InqPurInquiryPersonalCreateRespVo create(InqPurInquiryPersonalCreateReqVo request) {
        // 1. 校验请求与制单人，并初始化单据主表。
        if (request == null) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SecurityUserInfo permissionUser = permissionUser();
        log.info("手动新增单创建开始，operatorId={}", simpleUser.getUserId());
        LocalDate date = request.getSheetDate() == null ? LocalDate.now(ZoneId.of("Asia/Shanghai")) : request.getSheetDate();
        // 制单人只能在当前授权主体本人及递归下级范围内选择；未指定时使用本人。
        Long preparedBy = permissionUser.getUserId();
        String preparedName = permissionUser.getRealName();
        if (request.getPreparedBy() != null) {
            if (!JHLongUtil.isNotNullOrZero(request.getPreparedBy())
                    || !preparedByCandidateIds(permissionUser).contains(request.getPreparedBy())) {
                throw new ServiceException(InqErrorCode.E92107);
            }
            SysUser preparer = sysUserQueryService.getUserByIds(Collections.singletonList(request.getPreparedBy())).stream()
                    .findFirst().orElse(null);
            if (preparer == null || !Objects.equals(preparer.getUserStatus(), UserStatusEnum.NORMAL.getValue())
                    || !Objects.equals(preparer.getOrgId(), permissionUser.getOrgId())
                    || !Objects.equals(preparer.getTenantId(), permissionUser.getTenantId())) {
                throw new ServiceException(InqErrorCode.E92102);
            }
            preparedBy = preparer.getUserId();
            preparedName = preparer.getRealName();
        }
        InqPurInquirySheet sheet = new InqPurInquirySheet();
        // 编号规则以采购询价单主键生成，因此在保存主表前预生成主键。
        sheet.setInquiryId(IdWorker.getId());
        // 沿销售询价新增方式统一处理：传入编号校验重复，空白编号按采购询价规则生成。
        sheet.setSheetCode(codeService.getCodeAndValidRepeat(new GeneratorCodeParamVo(SysRuleBillCodeEnum.INQ_PUR_INQUIRY,
                BizSourceBillTypeEnum.INQ_PUR_INQUIRY, sheet.getInquiryId(), request.getSheetCode(),
                simpleUser.getOrgId(), simpleUser.getTenantId())));
        sheet.setSheetTime(Date.from(date.atStartOfDay(ZoneId.of("Asia/Shanghai")).toInstant()));
        sheet.setSource(InqPurInquirySourceEnum.MANUAL.getValue());
        sheet.setPreparedBy(preparedBy);
        sheet.setPreparedName(preparedName);
        sheet.setOrgId(simpleUser.getOrgId());
        sheet.setSheetStatus(BizOrderStatusEnum.EMPTY.getValue());
        sheet.setQuotationStatus(BizInquiryQuotationStatusEnum.EMPTY.getValue());

        // 2. 组装普通产品、quotationInfos 报价行及附件，批量校验档案和重复行。
        List<InqSaleInquiryProductSpu> products = new ArrayList<>();
        List<InqPurInquiryProductQuotation> quotations = new ArrayList<>();
        List<BizFileReq> fileRequests = new ArrayList<>();
        List<InqPurInquiryAppProductSaveVo> productRequests = request.getProducts();
        if (productRequests != null) {
            if (productRequests.size() > NumberConstants.TWO_HUNDRED) {
                throw new ServiceException(InqErrorCode.E92100);
            }
            for (InqPurInquiryAppProductSaveVo productRequest : productRequests) {
                validateCreateProduct(productRequest);
                InqSaleInquiryProductSpu product = buildProduct(productRequest, sheet, simpleUser);
                products.add(product);
                fileRequests.addAll(buildProductFiles(productRequest, product.getInquiryProductId()));
                quotations.addAll(buildQuotations(productRequest, product, sheet, simpleUser, fileRequests));
            }
        }
        if (quotations.size() > NumberConstants.TWO_HUNDRED) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        prepareManualQuotations(products, quotations);
        if (!quotations.isEmpty() && !dataMapper.duplicateFinalQuotations(quotations).isEmpty()) {
            throw new ServiceException(InqErrorCode.E92059);
        }
        sheet.setTotalProductCount(products.size());
        sheet.setQuotedProductCount(NumberConstants.INTEGER_ZERO);

        // 3. 在同一事务内保存单据、产品、报价和附件关系。
        sheetMapper.insert(sheet);
        if (!products.isEmpty()) {
            if (dataMapper.insertProducts(products) != products.size()) {
                throw new ServiceException(InqErrorCode.E92097);
            }
        }
        if (!quotations.isEmpty() && dataMapper.insertQuotations(quotations) != quotations.size()) {
            throw new ServiceException(InqErrorCode.E92097);
        }
        saveQuotationArchives(quotations);
        if (!fileRequests.isEmpty()) {
            sysFileService.updateFileRelated(fileRequests);
        }

        // 4. 返回已持久化的单据主键和编号。
        // 新增接口只返回前端继续查询所需的真实单据主键和编号。
        InqPurInquiryPersonalCreateRespVo response = new InqPurInquiryPersonalCreateRespVo();
        response.setInquiryId(sheet.getInquiryId());
        response.setSheetCode(sheet.getSheetCode());
        log.info("手动新增单建单成功，id={}，preparedBy={}", sheet.getInquiryId(), preparedBy);
        return response;
    }

    /**
     * 分页查询新增手动单可选制单人，仅返回当前授权主体本人及递归下级。
     *
     * @param query 分页和模糊搜索条件
     * @return 可选制单人分页
     */
    public Page<SysUserListVo> funnelPreparedByCandidates(InqPurInquirySheetQueryVo query) {
        if (query == null || query.getPageNum() == null || query.getPageNum() < 1
                || query.getPageSize() == null || query.getPageSize() < 1 || query.getPageSize() > 100) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        SecurityUserInfo permissionUser = permissionUser();
        Set<Long> candidateIds = preparedByCandidateIds(permissionUser);
        return sheetMapper.personalPreparedByCandidates(new ArrayList<>(candidateIds), permissionUser.getOrgId(),
                permissionUser.getUserId(), query.getFunnelKeyword(),
                new Page<>(query.getPageNum(), query.getPageSize()));
    }

    private SecurityUserInfo permissionUser() {
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        return SecurityUtil.isCheckLoginUser() && currentUser.getOriginalUser() != null
                ? currentUser.getOriginalUser() : currentUser;
    }

    private Set<Long> preparedByCandidateIds(SecurityUserInfo permissionUser) {
        Set<Long> userIds = new HashSet<>(sysUserQueryService.selectUserAsLeader(
                permissionUser.getUserId(), permissionUser.getOrgId()));
        userIds.add(permissionUser.getUserId());
        return userIds;
    }

    /**
     * 即时修改未完成手动新增单的制单人。
     *
     * @param request 单据及新制单人
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void editPreparedBy(InqPurInquiryPreparedByReqVo request) {
        if (request == null || !JHLongUtil.isNotNullOrZero(request.getPurInquiryId())
                || !JHLongUtil.isNotNullOrZero(request.getPreparedBy())) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        InqInquiryWriteContext context = guardService.lock(Collections.singleton(request.getPurInquiryId()));
        InqPurInquirySheet sheet = context.getPurchaseHeads().get(request.getPurInquiryId());
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        SecurityUserInfo originalUser = currentUser.getOriginalUser() == null ? currentUser : currentUser.getOriginalUser();
        SecurityUserInfo permissionUser = SecurityUtil.isCheckLoginUser() ? originalUser : currentUser;
        Set<Long> permissionUserIds = new HashSet<>(sysUserQueryService.selectUserAsLeader(
                permissionUser.getUserId(), permissionUser.getOrgId()));
        permissionUserIds.add(permissionUser.getUserId());
        accessService.requirePersonal(sheet, permissionUserIds, permissionUser.isOrgGeneralManager());

        SysUser preparer = sysUserQueryService.getUserByIds(Collections.singletonList(request.getPreparedBy()))
                .stream().filter(user -> Objects.equals(user.getUserId(), request.getPreparedBy()))
                .findFirst().orElse(null);
        if (preparer == null || !Objects.equals(preparer.getUserStatus(), UserStatusEnum.NORMAL.getValue())
                || !Objects.equals(preparer.getOrgId(), permissionUser.getOrgId())
                || !Objects.equals(preparer.getTenantId(), permissionUser.getTenantId())
                || !permissionUser.isOrgGeneralManager() && !permissionUserIds.contains(preparer.getUserId())) {
            throw new ServiceException(InqErrorCode.E92015);
        }
        if (sheetMapper.update(null, new LambdaUpdateWrapper<InqPurInquirySheet>()
                .eq(InqPurInquirySheet::getInquiryId, sheet.getInquiryId())
                .set(InqPurInquirySheet::getPreparedBy, preparer.getUserId())
                .set(InqPurInquirySheet::getPreparedName, preparer.getRealName())) != 1) {
            throw new ServiceException(InqErrorCode.E92097);
        }
    }

    /**
     * 新增只接收新普通卡和新增报价，拒绝复用编辑契约中不适用于新增的变更。
     *
     * @param request 首次新增产品卡
     */
    private void validateCreateProduct(InqPurInquiryAppProductSaveVo request) {
        if (request == null || request.getInquiryProductId() != null
                || request.getUpdateQuotationList() != null && !request.getUpdateQuotationList().isEmpty()
                || request.getDeleteQuotationIdList() != null && !request.getDeleteQuotationIdList().isEmpty()
                || request.getAddRecommendList() != null && !request.getAddRecommendList().isEmpty()
                || request.getUpdateRecommendList() != null && !request.getUpdateRecommendList().isEmpty()
                || request.getDeleteRecommendIdList() != null && !request.getDeleteRecommendIdList().isEmpty()) {
            throw new ServiceException(InqErrorCode.E92100);
        }
    }

    /**
     * 将前端普通产品卡转换为采购询价普通产品记录，忽略客户端传入的系统字段。
     *
     * @param request    产品卡请求
     * @param sheet      手动新增单
     * @param simpleUser 当前用户
     * @return 待保存产品记录
     */
    private InqSaleInquiryProductSpu buildProduct(
            InqPurInquiryAppProductSaveVo request, InqPurInquirySheet sheet, SimpleUserInfo simpleUser) {
        InqSaleInquiryProductSpu product = new InqSaleInquiryProductSpu();
        BeanUtil.copyProperties(request, product);
        // 报价行与附件需要在产品卡插入前引用产品卡主键，因此提前生成雪花主键。
        product.setInquiryProductId(IdWorker.getId());
        product.setSaleInquiryId(null);
        product.setPurInquiryId(sheet.getInquiryId());
        product.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
        product.setIsInquired(false);
        product.setMergeFlag(YesNoEnum.NO.getValue());
        product.setSaleIntervened(YesNoEnum.NO.getValue());
        product.setCreateTime(new Date());
        product.setOrgId(simpleUser.getOrgId());
        product.setTenantId(simpleUser.getTenantId());
        return product;
    }

    /**
     * 统一补齐产品卡附件的对象类型和真实主键，只接收新增附件。
     *
     * @param request   产品卡请求
     * @param productId 产品卡主键
     * @return 待绑定附件
     */
    private List<BizFileReq> buildProductFiles(
            InqPurInquiryAppProductSaveVo request, Long productId) {
        List<BizFileReq> files = new ArrayList<>();
        addProductFile(files, request.getFileAttachment(), productId, FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType());
        addProductFile(files, request.getPdImgFileReq(), productId, FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType());
        addProductFile(files, request.getCustomerImgFileReq(), productId,
                FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType());
        if (request.getFileReq() != null) {
            // APP 产品 fileReq 沿用原编辑语义：产品图片；不信任请求中的对象归属。
            for (BizFileReq file : request.getFileReq()) {
                addProductFile(files, file, productId, FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType());
            }
        }
        return files;
    }

    /**
     * 预生成初始报价行主键，并把报价行附件绑定到报价行主键。
     *
     * @param request    普通产品及报价请求
     * @param product    普通产品卡
     * @param sheet      手动新增单
     * @param simpleUser 当前用户
     * @param files      待保存附件
     * @return 待保存报价行
     */
    private List<InqPurInquiryProductQuotation> buildQuotations(
            InqPurInquiryAppProductSaveVo request, InqSaleInquiryProductSpu product,
            InqPurInquirySheet sheet, SimpleUserInfo simpleUser, List<BizFileReq> files) {
        List<InqPurInquiryProductQuotation> quotations = new ArrayList<>();
        if (request.getAddQuotationList() == null) {
            return quotations;
        }
        if (request.getAddQuotationList().size() > NumberConstants.TWO_HUNDRED) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        for (InqPurInquiryAppProductQuotationSaveVo requestQuotation : request.getAddQuotationList()) {
            if (requestQuotation == null || requestQuotation.getId() != null) {
                throw new ServiceException(InqErrorCode.E92100);
            }
            InqPurInquiryProductQuotation quotation = new InqPurInquiryProductQuotation();
            // 报价行需要在附件关联前取得主键，因此在批量插入前预分配雪花主键。
            quotation.setId(IdWorker.getId());
            quotation.setInquiryId(sheet.getInquiryId());
            quotation.setPdInfoId(product.getInquiryProductId());
            quotation.setSpuPdType(PdSpuSkuEnum.SPU.getType());
            quotation.setPdNumber(requestQuotation.getPdNumber());
            quotation.setMeterUnitName(requestQuotation.getMeterUnitName() == null
                    ? null : requestQuotation.getMeterUnitName().trim());
            quotation.setSkuPdId(requestQuotation.getSkuPdId());
            quotation.setSupplierId(requestQuotation.getSupplierId());
            quotation.setSaleGuidancePrice(requestQuotation.getSaleGuidancePrice());
            quotation.setPurchaseGuidancePrice(requestQuotation.getPurchaseGuidancePrice());
            quotation.setQuotationValidity(requestQuotation.getQuotationValidity());
            quotation.setDeliveryCycle(requestQuotation.getDeliveryCycle());
            quotation.setFactoryProductNo(requestQuotation.getFactoryProductNo());
            quotation.setPurchaseRemark(requestQuotation.getPurchaseRemark());
            quotation.setLadderList(requestQuotation.getLadderList());
            quotation.setPackageList(requestQuotation.getPackageList());
            quotation.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
            quotation.setIsRecommendQuotation(false);
            quotation.setOrgId(simpleUser.getOrgId());
            quotation.setTenantId(simpleUser.getTenantId());
            if (requestQuotation.getFileReq() != null) {
                for (BizFileReq file : requestQuotation.getFileReq()) {
                    addQuotationFile(files, file, quotation.getId());
                }
            }
            quotations.add(quotation);
        }
        return quotations;
    }

    /**
     * 复用既有档案合并及差异日志；同一 SKU 的阶梯价、包装分别取首个实际提交，沿用 APP 编辑口径。
     *
     * @param quotations 已校验归属并保存的报价行；调用方须持有整单保存事务
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveQuotationArchives(List<InqPurInquiryProductQuotation> quotations) {
        // 1. 阶梯价和包装分别按 SKU 选取首份提交，未传的资料不参与覆盖。
        Map<Long, InqPurInquiryProductQuotation> ladders = quotations.stream()
                .filter(row -> JHLongUtil.isNotNullOrZero(row.getSkuPdId()) && row.getLadderList() != null)
                .collect(Collectors.toMap(InqPurInquiryProductQuotation::getSkuPdId, Function.identity(), (first, next) -> first));
        Map<Long, InqPurInquiryProductQuotation> packages = quotations.stream()
                .filter(row -> JHLongUtil.isNotNullOrZero(row.getSkuPdId()) && row.getPackageList() != null)
                .collect(Collectors.toMap(InqPurInquiryProductQuotation::getSkuPdId, Function.identity(), (first, next) -> first));
        // 每个 SKU 复用档案领域已有的覆盖保存，避免把阶梯价/包装重新存到询价报价附表。
        for (InqPurInquiryProductQuotation quotation : ladders.values()) {
            ladderService.mergeLadderToPdArchive(quotation, quotation.getLadderList());
        }
        for (InqPurInquiryProductQuotation quotation : packages.values()) {
            packageService.mergePackageToPdArchive(quotation, quotation.getPackageList());
        }
        log.debug("手动新增单SKU资料保存完成，ladderSkuCount={}，packageSkuCount={}", ladders.size(), packages.size());
    }

    /**
     * 新增及 APP 手动单编辑共用档案校验和未报价初始化；调用前须完成单据权限及对象归属检查。
     *
     * @param products   普通产品卡
     * @param quotations 报价行
     */
    public void prepareManualQuotations(List<InqSaleInquiryProductSpu> products,
                                        List<InqPurInquiryProductQuotation> quotations) {
        // 1. 批量校验产品、供货商和 SKU 的档案归属与状态。
        Set<Long> productIds = products.stream().map(InqSaleInquiryProductSpu::getPdId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        Set<Long> supplierIds = quotations.stream().map(InqPurInquiryProductQuotation::getSupplierId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        Set<Long> skuIds = quotations.stream().map(InqPurInquiryProductQuotation::getSkuPdId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        InqInquiryArchives archives = productService.inquiryArchives(productIds, supplierIds, skuIds, quotations, true);
        Map<Long, InqSaleInquiryProductSpu> productsById = products.stream().collect(
                Collectors.toMap(InqSaleInquiryProductSpu::getInquiryProductId, Function.identity()));
        // 2. 以可信档案回填快照，统一清除报价人及正式报价状态。
        for (InqPurInquiryProductQuotation quotation : quotations) {
            if (!JHLongUtil.isNotNullOrZero(quotation.getSkuPdId())
                    && (quotation.getLadderList() != null && !quotation.getLadderList().isEmpty()
                    || quotation.getPackageList() != null && !quotation.getPackageList().isEmpty())) {
                throw new ServiceException(InqErrorCode.E92099);
            }
            if (JHLongUtil.isNotNullOrZero(quotation.getSupplierId())) {
                var supplier = archives.getSuppliers().get(quotation.getSupplierId());
                quotation.setSupplierName(supplier.getSupplierName());
                quotation.setSupplierCode(supplier.getSupplierCode());
            } else {
                quotation.setSupplierName(null);
                quotation.setSupplierCode(null);
            }
            if (JHLongUtil.isNotNullOrZero(quotation.getSkuPdId())) {
                PdInfoSku sku = archives.getSkus().get(quotation.getSkuPdId());
                InqSaleInquiryProductSpu product = productsById.get(quotation.getPdInfoId());
                if (product == null || !JHLongUtil.isNotNullOrZero(product.getPdId())
                        || !Objects.equals(sku.getPdId(), product.getPdId())
                        || !Objects.equals(sku.getSupplierId(), quotation.getSupplierId())) {
                    throw new ServiceException(InqErrorCode.E92099);
                }
                quotation.setSkuPdCode(sku.getSkuPdCode());
            } else {
                quotation.setSkuPdCode(null);
            }
            quotation.setMeterUnitName(quotation.getMeterUnitName() == null ? null : quotation.getMeterUnitName().trim());
            quotation.setGrossMargin(calculateMargin(quotation));
            quotation.setPurchaseQuoterId(null);
            quotation.setPurchaseQuoterName(null);
            quotation.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
            quotation.setUnitPrice(null);
        }
        log.debug("手动新增单报价档案准备完成，productCount={}，quotationCount={}", products.size(), quotations.size());
    }

    /**
     * 计算报价行毛利率。
     *
     * @param quotation 报价行
     * @return 毛利率
     */
    private BigDecimal calculateMargin(InqPurInquiryProductQuotation quotation) {
        if (quotation.getSaleGuidancePrice() == null || quotation.getSaleGuidancePrice().signum() == 0) {
            return null;
        }
        return AmountUtil.grossMarginCalculation(
                quotation.getSaleGuidancePrice(), quotation.getPurchaseGuidancePrice());
    }

    /**
     * 处理一个产品卡的单类附件请求。
     *
     * @param files     汇总附件
     * @param file      文件请求
     * @param productId 产品卡主键
     * @param objType   附件对象类型
     */
    private void addProductFile(List<BizFileReq> files, BizFileReq file, Long productId, Integer objType) {
        if (file == null || (file.getAddFileList() == null || file.getAddFileList().isEmpty())
                && (file.getDeleteIdList() == null || file.getDeleteIdList().isEmpty())
                && (file.getUpdateFileList() == null || file.getUpdateFileList().isEmpty())) {
            return;
        }
        if ((file.getDeleteIdList() != null && !file.getDeleteIdList().isEmpty())
                || (file.getUpdateFileList() != null && !file.getUpdateFileList().isEmpty())
                || file.getAddFileList() == null || file.getAddFileList().isEmpty()
                || file.getAddFileList().stream().anyMatch(row -> row == null || !JHLongUtil.isNotNullOrZero(row.getFileId())
                || row.getIsMain() != null && !FileMainImgEnum.checkValue(row.getIsMain()))) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        file.setObjId(productId);
        file.setObjType(objType);
        file.getAddFileList().forEach(row -> {
            row.setRelatedId(null);
            if (row.getIsMain() == null) {
                row.setIsMain(FileMainImgEnum.NOT_FILE_MAIN.getValue());
            }
        });
        files.add(file);
    }

    /**
     * 将报价附件纳入新增事务，关联到服务端生成的报价行主键。
     *
     * @param files       汇总附件
     * @param file        报价行附件请求
     * @param quotationId 报价行主键
     */
    private void addQuotationFile(List<BizFileReq> files, BizFileReq file, Long quotationId) {
        addProductFile(files, file, quotationId,
                FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType());
    }

    /**
     * 只读批量检查；任一对象不可删除时直接抛出对应业务错误。
     *
     * @param request 待检查对象
     * @return 检查通过标志
     */
    @Transactional(readOnly = true)
    public boolean deleteCheck(InqPurInquiryPersonalDeleteReqVo request) {
        List<Long> ids = request.getInquiryIds();
        requireDistinctIds(ids);
        Map<Long, InqPurInquirySheet> heads = writeMapper.findPurchaseHeads(ids).stream()
                .collect(Collectors.toMap(InqPurInquirySheet::getInquiryId, Function.identity()));
        Set<Long> users = accessService.currentUserIds();
        boolean generalManager = SecurityUtil.getUser().isOrgGeneralManager();
        for (Long id : ids) {
            InqPurInquirySheet sheet = heads.get(id);
            ErrorCodeModel reason = deleteReason(sheet, users, generalManager);
            if (reason != null) {
                throw new ServiceException(reason);
            }
        }
        return true;
    }

    /**
     * 持全量头锁后重新校验，任何一张失败均回滚全部删除。
     *
     * @param request 待删除单据
     * @return 删除成功结果
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.INQ_PUR_INQUIRY,
            operateType = BizOrderOperateTypeEnum.DELETE, ids = "#request.inquiryIds")
    public void delete(InqPurInquiryPersonalDeleteReqVo request) {
        // 1. 头锁与批量权限校验。
        List<Long> ids = request.getInquiryIds();
        requireDistinctIds(ids);
        InqInquiryWriteContext context = guardService.lock(ids);
        accessService.requireEditable(ids);
        for (Long id : ids) {
            InqPurInquirySheet sheet = context.getPurchaseHeads().get(id);
            if (!Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
                throw new ServiceException(InqErrorCode.E92089);
            }
        }
        // 2. 只清理本业务资料。
        InqInquirySnapshot data = snapshotService.load(ids, List.of());
        snapshotService.removeManualInquiryData(ids, data);
        context.getDeletedInquiryIds().addAll(ids);
        log.info("手动新增单批量删除成功，count={}", ids.size());
    }

    /**
     * 为已保存手动新增单新增一张业务字段为空的普通产品卡。
     *
     * @param request 手动新增单主键
     * @return 新卡真实主键和创建时间
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public InqPurInquiryPersonalProductCreateRespVo createProduct(InqPurInquiryPersonalProductCreateReqVo request) {
        InqInquiryWriteContext context = guardService.lock(List.of(request.getInquiryId()));
        InqPurInquirySheet head = context.getPurchaseHeads().get(request.getInquiryId());
        accessService.requirePersonal(head);
        accessService.requireEditable(List.of(head.getInquiryId()));
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        InqSaleInquiryProductSpu product = new InqSaleInquiryProductSpu();
        product.setInquiryProductId(IdWorker.getId());
        product.setPurInquiryId(head.getInquiryId());
        product.setIsQuoted(BizInquiryProductQuotationStatusEnum.NO_QUOTATION.getValue());
        product.setIsInquired(false);
        product.setOrgId(simpleUser.getOrgId());
        product.setTenantId(simpleUser.getTenantId());
        product.setCreateTime(new Date());
        if (dataMapper.insertProducts(List.of(product)) != NumberConstants.INTEGER_ONE) {
            throw new ServiceException(InqErrorCode.E92097);
        }
        InqInquirySnapshot snapshot = snapshotService.load(List.of(head.getInquiryId()), List.of());
        dataMapper.updatePersonalCount(head.getInquiryId(), activeProductCount(snapshot.getProducts().values()));
        InqPurInquiryPersonalProductCreateRespVo response = new InqPurInquiryPersonalProductCreateRespVo();
        response.setInquiryProductId(product.getInquiryProductId());
        response.setCreateTime(product.getCreateTime());
        log.info("手动新增单普通产品卡新增成功，inquiryId={}，productId={}", head.getInquiryId(), product.getInquiryProductId());
        return response;
    }

    /**
     * 校验整批卡片归属后，原子删除产品、报价和附件关联。
     *
     * @param request 单据主键和普通产品主键
     * @return 已删除的产品主键
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void deleteProducts(InqPurInquiryPersonalProductDeleteReqVo request) {
        List<Long> productIds = request.getProductIds();
        requireDistinctProductIds(productIds);
        InqInquiryWriteContext context = guardService.lock(List.of(request.getInquiryId()));
        InqPurInquirySheet head = context.getPurchaseHeads().get(request.getInquiryId());
        accessService.requirePersonal(head);
        accessService.requireEditable(List.of(head.getInquiryId()));
        InqInquirySnapshot snapshot = snapshotService.load(List.of(head.getInquiryId()), List.of());
        Set<Long> productIdSet = new HashSet<>(productIds);
        if (productIds.stream().anyMatch(id -> {
            InqSaleInquiryProductSpu product = snapshot.getProducts().get(id);
            return product == null || !Objects.equals(product.getPurInquiryId(), head.getInquiryId());
        })) {
            throw new ServiceException(InqErrorCode.E92092);
        }
        List<Long> quotationIds = snapshot.getQuotations().values().stream()
                .filter(row -> Objects.equals(row.getSpuPdType(), PdSpuSkuEnum.SPU.getType())
                        && productIdSet.contains(row.getPdInfoId()))
                .map(InqPurInquiryProductQuotation::getId).toList();
        Set<Integer> productFileTypes = Set.of(FileObjTypeEnum.INQ_SALE_ATTACHMENT.getObjType(),
                FileObjTypeEnum.PURCHASE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
                FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType(),
                FileObjTypeEnum.INQ_SALE_PD_IMG.getObjType(), FileObjTypeEnum.INQ_SALE_PD_CUSTOMER_IMG.getObjType());
        snapshotService.deleteFileRelations(snapshot.getFiles().values().stream()
                .filter(file -> (productIdSet.contains(file.getObjId()) && productFileTypes.contains(file.getObjType()))
                        || (quotationIds.contains(file.getObjId()) && Objects.equals(file.getObjType(),
                        FileObjTypeEnum.PURCHASE_INQUIRY_PRODUCT_SKU_ATTACHMENT.getObjType())))
                .toList());
        if (!quotationIds.isEmpty()) {
            dataMapper.deleteQuotations(quotationIds);
        }
        dataMapper.deleteProducts(productIds);
        int count = (int) snapshot.getProducts().values().stream()
                .filter(row -> !productIdSet.contains(row.getInquiryProductId()) && !Objects.equals(row.getIsQuoted(),
                        BizInquiryProductQuotationStatusEnum.INVALID.getValue())).count();
        dataMapper.updatePersonalCount(head.getInquiryId(), count);
        log.info("手动新增单普通产品卡批量删除成功，inquiryId={}，count={}", head.getInquiryId(), productIds.size());
    }

    private int activeProductCount(Collection<InqSaleInquiryProductSpu> products) {
        return (int) products.stream().filter(row -> !Objects.equals(row.getIsQuoted(),
                BizInquiryProductQuotationStatusEnum.INVALID.getValue())).count();
    }

    private void requireDistinctProductIds(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > NumberConstants.TWO_HUNDRED
                || new HashSet<>(ids).size() != ids.size()
                || ids.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id) || id < 0)) {
            throw new ServiceException(InqErrorCode.E92100);
        }
    }

    private ErrorCodeModel deleteReason(InqPurInquirySheet sheet, Set<Long> users, boolean generalManager) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (sheet == null || !Objects.equals(sheet.getOrgId(), simpleUser.getOrgId())
                || !Objects.equals(sheet.getTenantId(), simpleUser.getTenantId())) {
            return InqErrorCode.E92003;
        }
        if (!Objects.equals(sheet.getSource(), InqPurInquirySourceEnum.MANUAL.getValue())) {
            return InqErrorCode.E92089;
        }
        return accessService.hasPersonalOperatorPermission(sheet, users, generalManager) ? null : InqErrorCode.E92015;
    }

    private void requireDistinctIds(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > 100 || new HashSet<>(ids).size() != ids.size()
                || ids.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id))) {
            throw new ServiceException(InqErrorCode.E92100);
        }
    }

}
