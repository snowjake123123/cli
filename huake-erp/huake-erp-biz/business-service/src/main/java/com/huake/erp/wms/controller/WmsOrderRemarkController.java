package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.WmsOrderRemarkLogService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.vo.req.WmsOrderRemarkAddReq;
import com.huake.erp.wms.vo.req.WmsOrderRemarkEditReq;
import com.huake.erp.wms.vo.req.WmsOrderRemarkListReq;
import com.huake.erp.wms.vo.req.WmsOrderRemarkLogPageReq;
import com.huake.erp.wms.vo.resp.WmsOrderRemarkListByGroupVo;
import com.huake.erp.wms.vo.resp.WmsOrderRemarkLogPageVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * @author zhangfan
 * @since 2024-04-15
 */
@RestController
@Api(tags = "订单备注传递")
@RequestMapping(ApiUrlConstant.WMS + "order_remark")
public class WmsOrderRemarkController {

    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;

    @Resource
    private WmsOrderRemarkLogService wmsOrderRemarkLogService;

    /**
     * 单据传递备注列表查询
     *
     * @param req 查询参数
     * @return 结果
     */
    @PostMapping("list")
    @ApiOperation(value = "单据传递备注列表查询")
    public BaseResult<List<WmsOrderRemarkListByGroupVo>> queryRemark(@RequestBody @Valid WmsOrderRemarkListReq req) {
        return this.wmsOrderRemarkService.queryRemark(req);
    }

    /**
     * 单据传递备注执行记录分页查询(操作记录只展示本单据内操作备注的记录)
     *
     * @param req 查询参数
     * @return 结果
     */
    @PostMapping("page/remark/log")
    @ApiOperation(value = "单据传递备注执行记录分页查询")
    public BaseResult<Page<WmsOrderRemarkLogPageVo>> queryPageRemarkLog(@RequestBody @Valid WmsOrderRemarkLogPageReq req) {
        return this.wmsOrderRemarkLogService.queryPageRemarkLog(req);
    }


    /**
     * 保存
     *
     * @param req 保存参数
     * @return 结果
     */
    @PostMapping("save")
    @ApiOperation(value = "内部备注保存")
    @SysLog(value = "内部备注保存", logType = LogEnumType.UPDATE)
    public BaseResult<Object> save(@RequestBody @Valid WmsOrderRemarkAddReq req) {
        return this.wmsOrderRemarkService.insert(req);
    }

    /**
     * 编辑
     *
     * @param req 编辑参数
     * @return 结果
     */
    @PostMapping("edit")
    @ApiOperation(value = "内部备注编辑")
    @SysLog(value = "内部备注编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody @Valid WmsOrderRemarkEditReq req) {
        return this.wmsOrderRemarkService.edit(req);
    }

    /**
     * 删除（批量删除）
     *
     * @param ids 备注id集合
     * @return 是否成功
     */
    @ApiOperation("内部备注删除")
    @SysLog(value = "内部备注删除", logType = LogEnumType.DEL)
    @PostMapping("/delete")
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return this.wmsOrderRemarkService.delete(ids);
    }

}
