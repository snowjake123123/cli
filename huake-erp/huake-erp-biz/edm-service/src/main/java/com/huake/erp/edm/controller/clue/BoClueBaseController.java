package com.huake.erp.edm.controller.clue;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bo.dto.BoClueAllocationReleaseDto;
import com.huake.erp.bo.dto.BoClueArchivesVo;
import com.huake.erp.bo.dto.BoClueBaseDto;
import com.huake.erp.bo.dto.BoClueBasePageReqDto;
import com.huake.erp.bo.dto.BoClueFilingVo;
import com.huake.erp.bo.dto.BoClueRoleDataPermissionVo;
import com.huake.erp.bo.entity.BoClueBase;
import com.huake.erp.bo.enums.BoReleaseTypeEnum;
import com.huake.erp.bo.vo.BoClueBaseCountVo;
import com.huake.erp.bo.vo.BoClueBasePageResVo;
import com.huake.erp.bo.vo.BoClueBaseRelationCountVo;
import com.huake.erp.bo.vo.BoClueBaseVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.crm.vo.req.CrmOpenPoolReceiveReqVo;
import com.huake.erp.edm.clue.service.BoClueBaseService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.entity.SysScheduleInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;


/**
 * @Author: rex
 * @Description: Controller
 * @Date: 2025-03-05
 */
@Api(tags = "商机线索Base Controller")
@RestController
@RequestMapping(ApiUrlConstant.BO_CLUE + "boClueBase")
public class BoClueBaseController {

    @Resource
    private BoClueBaseService boClueBaseService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 列表分页
     */
    @ApiOperation("线索分页查询(排序)")
    @PostMapping("/list")
    public BaseResult<Page<BoClueBaseVo>> list(@RequestBody BoClueBasePageReqDto condition) {
        return BaseResult.ofSuccess(boClueBaseService.list(condition));
    }

    /**
     * 详情查询
     */
    @ApiOperation("线索详情查询")
    @GetMapping("/info/{clueId}")
    public BaseResult<BoClueBaseVo> info(@PathVariable("clueId") Long clueId) {
        return BaseResult.ofSuccess(boClueBaseService.info(clueId));
    }

    /**
     * 新增前根据判重规则校验重复
     */
    @ApiOperation("新增前根据判重规则校验重复")
    @PostMapping("/check/duplicate")
    public BaseResult<List<String>> checkDuplicate(@RequestBody BoClueBaseDto dto) {
        return BaseResult.ofSuccess(boClueBaseService.checkDuplicate(dto));
    }

    /**
     * 校验联系人是否需要同步
     */
    @ApiOperation("校验联系人是否需要同步")
    @PostMapping("/check/contact")
    public BaseResult<Boolean> checkContact(@RequestBody BoClueBaseDto dto) {
        return BaseResult.ofSuccess(boClueBaseService.checkContact(dto));
    }

    /**
     * 新增
     */
    @ApiOperation("线索新增")
    @SysLog(value = "线索新增", logType = LogEnumType.INSERT)
    @PostMapping("/save")
    public BaseResult<Object> save(@RequestBody BoClueBaseDto dto) {
        return boClueBaseService.save(dto);
    }

    /**
     * 获取创建人/所属人是否在当前登录人的数据权限范围
     */
    @ApiOperation("获取创建人/所属人是否在当前登录人的数据权限范围")
    @PostMapping("/getRoleDataPermission")
    public BaseResult<Boolean> getRoleDataPermission(@RequestBody BoClueRoleDataPermissionVo clueRoleDataPermissionVo) {
        return BaseResult.ofSuccess(boClueBaseService.getRoleDataPermission(clueRoleDataPermissionVo));
    }

    /**
     * 修改
     */
    @ApiOperation("线索修改")
    @SysLog(value = "线索修改", logType = LogEnumType.UPDATE)
    @PostMapping("/update")
    public BaseResult<Object> update(@RequestBody BoClueBaseDto dto) {
        return boClueBaseService.update(dto);
    }

    /**
     * 删除
     */
    @ApiOperation("线索删除")
    @SysLog(value = "线索删除", logType = LogEnumType.DEL)
    @PostMapping("/delete")
    public BaseResult<Object> delete(@RequestBody List<Long> clueIds) {
        boClueBaseService.delete(clueIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 客户建档
     */
    @ApiOperation("客户建档")
    @PostMapping("filing")
    public BaseResult<Object> customerFiling(@RequestBody BoClueFilingVo clueFilingVo) {
        return boClueBaseService.customerFiling(clueFilingVo);
    }

    /**
     * 联系人归档
     */
    @ApiOperation("联系人归档")
    @PostMapping("archive")
    public BaseResult<Object> contactArchives(@RequestBody BoClueArchivesVo clueArchivesVo) {
        return boClueBaseService.contactArchives(clueArchivesVo);
    }

    /**
     * 线索状态切换
     */
    @ApiOperation("线索状态切换")
    @SysLog(value = "线索状态切换", logType = LogEnumType.UPDATE)
    @PostMapping("/clueStateSwitching")
    public BaseResult<Object> clueStateSwitching(@RequestBody BoClueBaseDto dto) {
        boClueBaseService.clueStateSwitching(dto);
        return BaseResult.ofSuccess();
    }

    /**
     * 处理线索认领请求
     * <p>
     * 该方法用于接收线索认领的请求信息，并进行处理
     * 请求体中应包含线索相关的必要信息，以便进行后续的处理操作
     *
     * @param vo 包含线索基本信息的请求体，用于线索认领的操作
     * @return 返回处理结果，由于处理逻辑可能涉及多种结果，此处泛型为Object
     */
    @ApiOperation("公海线索领取")
    @SysLog(value = "公海线索领取", logType = LogEnumType.UPDATE)
    @PostMapping("/claim")
    public BaseResult<Object> claim(@RequestBody BoClueBaseVo vo) {

        // 调用服务批量领取线索
        List<BoClueBase> clueBases = boClueBaseService.claim(Arrays.asList(vo.getClueIds()));
        Locale locale = UserLocaleContextHolder.getLocale();
        // 如果需要领取线索对应的客户
        if (vo.isCheckCustomer()) {
            // 准备领取客户请求对象
            CrmOpenPoolReceiveReqVo crmOpenPoolReqVo = new CrmOpenPoolReceiveReqVo();
            Set<Long> customerIds = new HashSet<>();

            // 根据线索ids查询对应的客户ids，若线索对应的客户已建档，且客户在公海,则把客户id放到customerIds中
            for (BoClueBase clueBase : clueBases) {
                Long customerId = clueBase.getCustomerId();
                if (customerId != null) {
                    // 判断客户是否已建档且在公海
                    if (crmOpenPoolService.isCustomerBuiltAndInOpenPool(customerId)) {
                        customerIds.add(customerId);
                    }
                }
            }

            // 设置请求对象的客户ID列表并调用服务领取客户
            crmOpenPoolReqVo.setIds(customerIds.stream().toList());
            if (customerIds.size() > 0) {
                BaseResult<Object> result = crmOpenPoolService.receiveCustomer(crmOpenPoolReqVo);
                if (!result.isSuccess()) {
                    return BaseResult.ofSuccess(i18nConverter.convertConstant(CustomerErrorCode.CUSTOMER_COLLECTION_FAILED.getCode(), locale));
                }
            }
        }

        // 返回操作成功结果
        return BaseResult.ofSuccess(i18nConverter.convertConstant(CustomerErrorCode.CLUE_COLLECTION_SUCCEEDED.getCode(), locale));
    }

    @ApiOperation("公海线索领取前置校验")
    @SysLog(value = "公海线索领取前置校验", logType = LogEnumType.UPDATE)
    @PostMapping("/claimAuth")
    public BaseResult<Object> claimAuth(@RequestBody BoClueBaseVo vo) {

        // 调用服务批量领取线索校验
        List<BoClueBase> clueBases = boClueBaseService.claimAuth(Arrays.asList(vo.getClueIds()));

        // 返回操作成功结果
        return BaseResult.ofSuccess(i18nConverter.convertConstant(CustomerErrorCode.CAN_BE_COLLECTED.getCode(), UserLocaleContextHolder.getLocale()));
    }

    /**
     * 分配
     */
    @ApiOperation("线索分配")
    @SysLog(value = "线索分配", logType = LogEnumType.UPDATE)
    @PostMapping("/doAllocation")
    public BaseResult<Object> doAllocation(@RequestBody BoClueAllocationReleaseDto dto) {
        boClueBaseService.doAllocation(dto);
        return BaseResult.ofSuccess();
    }

    /**
     * 释放
     */
    @ApiOperation("线索释放")
    @SysLog(value = "线索释放", logType = LogEnumType.UPDATE)
    @PostMapping("/doRelease")
    public BaseResult<Object> doRelease(@RequestBody BoClueAllocationReleaseDto dto) {
        boClueBaseService.isDataPermissions(dto.getClueIdList(), NumberConstants.TWO,
                EdmErrorCode.ONLY_OWNER_OR_SUPERVISOR_CAN_PERFORM);
        boClueBaseService.doRelease(dto.getClueIdList(), BoReleaseTypeEnum.MANUAL, SecurityUtil.getUser());
        return BaseResult.ofSuccess();
    }

    /**
     * 关联项数量
     */
    @ApiOperation("关联项数量")
    @PostMapping("/relation/count")
    public BaseResult<BoClueBaseRelationCountVo> relationCount(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.relationCount(reqDto));
    }

    /**
     * 相关线索
     */
    @ApiOperation("相关线索")
    @PostMapping("/relation/list")
    public BaseResult<Page<BoClueBasePageResVo>> relationList(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.relationList(reqDto));
    }

    /**
     * 相关线索所属人漏斗
     */
    @ApiOperation("相关线索所属人漏斗")
    @PostMapping("/relation/funnel/owner")
    public BaseResult<List<DownListVo>> relationFunnelOwner(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.relationFunnelOwner(reqDto));
    }

    /**
     * 相关线索
     */
    @ApiOperation("相关线索漏斗")
    @PostMapping("/relation/funnel/allot")
    public BaseResult<List<DownListVo>> relationFunnelAllot(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.relationFunnelAllot(reqDto));
    }


    /**
     * 商机线索所属人漏斗
     */
    @ApiOperation("商机线索所属人漏斗")
    @PostMapping("/getClueFunnelOwner")
    public BaseResult<List<DownListVo>> getClueFunnelOwner(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.getClueFunnelOwner(reqDto));
    }

    /**
     * 商机线索所属人漏斗
     */
    @ApiOperation("商机线索分配人漏斗")
    @PostMapping("/getClueFunnelAllot")
    public BaseResult<List<DownListVo>> getClueFunnelAllot(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.getClueFunnelAllot(reqDto));
    }

    /**
     * 商机线索创建人漏斗
     */
    @ApiOperation("商机线索创建人漏斗")
    @PostMapping("/getClueFunnelCreate")
    public BaseResult<List<DownListVo>> getClueFunnelCreate(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.getClueFunnelCreate(reqDto));
    }

    /**
     * 商机线索线索来源漏斗
     */
    @ApiOperation("商机线索线索来源漏斗")
    @PostMapping("/getClueSourceType")
    public BaseResult<List<DownListVo>> getClueSourceType(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.getClueSourceType(reqDto));
    }

    /**
     * 商机线索跟进状态数量
     */
    @ApiOperation("商机线索跟进状态数量")
    @PostMapping("/traceCount")
    public BaseResult<BoClueBaseCountVo> traceCount() {
        return BaseResult.ofSuccess(boClueBaseService.traceCount());
    }

    /**
     * 新增数据
     *
     * @param sysScheduleInfo 实体
     * @return 新增结果
     */
    @PostMapping(value = "schedule/add")
    @ApiOperation(value = "新增日程信息")
    @SysLog(value = "新增日程信息", logType = LogEnumType.INSERT)
    public BaseResult<SysScheduleInfo> addSysSchedule(@Validated({InsertGroup.class}) @RequestBody SysScheduleInfo sysScheduleInfo) {
        return boClueBaseService.addSysSchedule(sysScheduleInfo);
    }

    /**
     * 客户线索分页查询
     */
    @ApiOperation("客户线索分页查询")
    @PostMapping("customer/page")
    public BaseResult<Page<BoClueBaseVo>> customerPage(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.customerPage(reqDto));
    }

    /**
     * 客户线索所属人漏斗
     */
    @ApiOperation("客户线索所属人漏斗")
    @PostMapping("customer/funnel/owner")
    public BaseResult<List<DownListVo>> customerFunnelOwner(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.customerFunnelOwner(reqDto));
    }

    /**
     * 客户线索来源漏斗
     */
    @ApiOperation("客户线索来源漏斗")
    @PostMapping("customer/funnel/source")
    public BaseResult<List<DownListVo>> customerFunnelSource(@RequestBody BoClueBasePageReqDto reqDto) {
        return BaseResult.ofSuccess(boClueBaseService.customerFunnelSource(reqDto));
    }

    /**
     * 商机线索数据导出
     */
    @ApiOperation("商机线索数据导出")
    @PostMapping("export")
    @SysLog(value = "导出", logType = LogEnumType.INSERT)
    public void export(@RequestBody BoClueBasePageReqDto condition) {
        boClueBaseService.export(condition);
    }

    /**
     * 商机线索数据导入
     *
     * @param file 商机线索数据导入文件
     * @return 是否成功
     */
    @ApiOperation("商机线索数据导入")
    @PostMapping("/importBoClue")
    @SysLog(value = "导入", logType = LogEnumType.INSERT)
    public BaseResult<Object> importBoClue(@RequestParam("file") MultipartFile file) throws IOException {
        return boClueBaseService.importBoClue(file);
    }
}
