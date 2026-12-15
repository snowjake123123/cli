package com.huake.erp.edm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.vo.resp.CrmCustomerInfoForEnquiryVo;
import com.huake.erp.edm.service.BomEnquiryBaseService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.edm.entity.BomEnquiryBase;
import com.huake.erp.model.edm.vo.BomEnquiryArchivesReqVo;
import com.huake.erp.model.edm.vo.BomEnquiryCheckVo;
import com.huake.erp.model.edm.vo.BomEnquiryFilingReqVo;
import com.huake.erp.model.edm.vo.BomEnquiryHandOverVo;
import com.huake.erp.model.edm.vo.BomEnquiryHandoverRecordsPageReqVo;
import com.huake.erp.model.edm.vo.BomEnquiryPageReqVo;
import com.huake.erp.model.edm.vo.BomEnquiryUpsertVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryCheckRespVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryDetailRespVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryHandoverRecordsPageRespVo;
import com.huake.erp.model.edm.vo.resp.BomEnquiryPageRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@RestController
@RequestMapping(ApiUrlConstant.EDM_ENQUIRY)
@Api(tags = "询盘管理")
public class BomEnquiryBaseController {

    @Resource
    private BomEnquiryBaseService baseService;


    /**
     * 分页查询
     *
     * @param pageVo 筛选条件
     * @return 查询结果
     */
    @ApiOperation("分页查询")
    @PostMapping("page")
    public BaseResult<Page<BomEnquiryPageRespVo>> pageQuery(@RequestBody BomEnquiryPageReqVo pageVo) {
        return baseService.pageQuery(pageVo);
    }

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    @ApiOperation("通过ID查询单条数据")
    @GetMapping("detail/{id}")
    public BaseResult<BomEnquiryDetailRespVo> queryById(@PathVariable Long id) {
        return baseService.detail(id);
    }

    /**
     * 国家漏斗信息
     *
     * @return 国家漏斗信息
     */
    @ApiOperation("国家漏斗信息")
    @PostMapping("/countries")
    public BaseResult<List<DownListVo>> countries(@RequestBody BomEnquiryPageReqVo pageVo) {
        return baseService.countries(pageVo);
    }

    /**
     * 客户来源漏斗信息
     *
     * @return 客户来源漏斗信息
     */
    @ApiOperation("客户来源漏斗信息")
    @PostMapping("/sources")
    public BaseResult<List<DownListVo>> sources(@RequestBody BomEnquiryPageReqVo pageVo) {
        return baseService.sources(pageVo);
    }

    /**
     * 分发记录
     *
     * @return 产品信息列表
     */
    @ApiOperation("分发记录")
    @PostMapping("/handover/records")
    public BaseResult<Page<BomEnquiryHandoverRecordsPageRespVo>> handoverRecords(@RequestBody BomEnquiryHandoverRecordsPageReqVo reqVo) {
        return baseService.handoverRecords(reqVo);
    }

    /**
     * 分发
     */
    @ApiOperation("分发")
    @PostMapping("/handover")
    @SysLog(value = "分发", logType = LogEnumType.UPDATE)
    public BaseResult<Object> handover(@RequestBody BomEnquiryHandOverVo upsertVo) {
        return baseService.handover(upsertVo);
    }

    @ApiOperation("分发校验")
    @PostMapping("/handoverCheck/{id}")
    public BaseResult<Object> handoverCheck(@PathVariable Long id) {
        return baseService.handoverCheck(id);
    }

    /**
     * 取消分发
     */
    @ApiOperation("取消分发")
    @PostMapping("/handover/cancel/{id}")
    @SysLog(value = "取消分发", logType = LogEnumType.UPDATE)
    public BaseResult<Object> handoverCancel(@PathVariable("id") Long id) {
        return baseService.handoverCancel(id);
    }

    /**
     * 客户信息及联系人信息校验
     *
     * @return 客户信息及联系人信息校验
     */
    @ApiOperation("客户信息及联系人信息校验")
    @PostMapping("check")
    public BaseResult<BomEnquiryCheckRespVo> checkBeforeUpsert(@RequestBody BomEnquiryCheckVo checkVo) {
        return baseService.checkBeforeUpsert(checkVo);
    }

    /**
     * 新增数据
     *
     * @param upsertVo 实例对象
     * @return 实例对象
     */
    @ApiOperation("新增数据")
    @PostMapping("save")
    public BaseResult<BomEnquiryBase> add(@RequestBody BomEnquiryUpsertVo upsertVo) {
        return baseService.add(upsertVo);
    }

    /**
     * 更新数据
     *
     * @param bomEnquiryBase 实例对象
     * @return 实例对象
     */
    @ApiOperation("更新数据")
    @PostMapping("update")
    public BaseResult<BomEnquiryBase> edit(@RequestBody BomEnquiryUpsertVo bomEnquiryBase) {
        return baseService.edit(bomEnquiryBase);
    }

    /**
     * 通过主键批量删除数据
     *
     * @param idList 主键
     * @return 是否成功
     */
    @ApiOperation("通过主键批量删除数据")
    @PostMapping({"delete"})
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return baseService.deleteById(idList);
    }


    @ApiOperation("建档")
    @PostMapping({"filing"})
    public BaseResult<Object> customerFiling(@RequestBody BomEnquiryFilingReqVo filingReqVo) {
        return baseService.customerFiling(filingReqVo);
    }


    @ApiOperation("归档")
    @PostMapping({"archives"})
    public BaseResult<Boolean> contactArchives(@RequestBody BomEnquiryArchivesReqVo archivesReqVo) {
        return baseService.contactArchives(archivesReqVo);
    }

    /**
     * 查询客户信息
     *
     * @return 查询客户信息
     */
    @PostMapping(value = "customers")
    @ApiOperation("模糊搜索客户名称获取客户信息")
    public BaseResult<List<CrmCustomerInfoForEnquiryVo>> customerList(@RequestBody KeywordVo keyword) {
        return baseService.customerList(keyword);
    }
}
