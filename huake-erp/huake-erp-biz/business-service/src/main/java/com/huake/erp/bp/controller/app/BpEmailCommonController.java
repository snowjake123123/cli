package com.huake.erp.bp.controller.app;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpCategoryService;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.req.app.BpAppArchivesReqVo;
import com.huake.erp.bp.vo.resp.app.BpAppArchivesRespVo;
import com.huake.erp.bp.vo.resp.app.BpAppCategoryRespVo;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 移动端邮件数据获取
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-17
 */
@Api(tags = "移动端邮件数据获取-业务伙伴")
@RestController
@RequestMapping(ApiUrlConstant.BP_APP + "mail")
public class BpEmailCommonController {

    @Resource
    private BpCategoryService categoryService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private BpCarrierArchivesService carrierArchivesService;
    @Resource
    private BpDealingsArchivesService dealingsArchivesService;

    /**
     * 获取业务伙伴分类信息集合
     *
     * @return 业务伙伴分类信息
     */
    @ApiOperation("获取业务伙伴分类信息集合")
    @PostMapping("/list/category/{type}")
    public BaseResult<List<BpAppCategoryRespVo>> listAppCategory(@PathVariable("type") Integer type) {
        return categoryService.listAppCategory(type);
    }

    /**
     * 获取业务伙伴分类信息集合
     *
     * @return 业务伙伴分类信息
     */
    @ApiOperation("获取业务伙伴联系人信息集合")
    @PostMapping("/list/archives")
    public BaseResult<Page<BpAppArchivesRespVo>> listAppArchives(@RequestBody BpAppArchivesReqVo reqVo) {
        Page<BpAppArchivesRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<BpAppArchivesRespVo> iPage = null;
        if (BusinessPartnerEnum.SUPPLIER.getValue().equals(reqVo.getType())) {
            iPage = supplierArchivesService.listAppArchives(page, reqVo);
        }
        if (BusinessPartnerEnum.CARRIER.getValue().equals(reqVo.getType())) {
            iPage = carrierArchivesService.listAppArchives(page, reqVo);
        }
        if (BusinessPartnerEnum.DEALINGS.getValue().equals(reqVo.getType())) {
            iPage = dealingsArchivesService.listAppArchives(page, reqVo);
        }
        return BaseResult.ofSuccess(iPage);
    }

}
