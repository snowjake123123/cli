package com.huake.erp.common.controller;

import com.huake.erp.common.service.BizOrderPreAuthorizeService;
import com.huake.erp.common.vo.BillExistsDataVo;
import com.huake.erp.common.vo.BizAccessVo;
import com.huake.erp.common.vo.BizOrderOperationBatchAuthorizeVo;
import com.huake.erp.common.vo.BizOrderPreAuthorizeVo;
import com.huake.erp.common.vo.BizOrderPreBatchAuthorizeVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * 单据权限校验控制器
 *
 * @author xiaokang
 * @since 2024-11-14
 */

@RestController
@Api(tags = "单据权限校验控制器")
@RequestMapping(ApiUrlConstant.BIZ + "authorize")
public class BizOrderPreAuthorizeController {

    @Resource
    private BizOrderPreAuthorizeService preAuthorizeService;


    /**
     * 单据详情查看权限校验
     *
     * @param authorizeVo 单个数据校验
     * @return true or false
     */
    @PostMapping("")
    @ApiOperation("单据详情查看权限校验")
    public BaseResult<Boolean> check(@Validated @RequestBody BizOrderPreAuthorizeVo authorizeVo) {
        return BaseResult.ofSuccess(preAuthorizeService.check(authorizeVo));
    }

    @PostMapping("/exists/order")
    @ApiOperation("单据详情查看是否存在")
    public BaseResult<Object> checkExistsOrder(@Validated @RequestBody BillExistsDataVo existsDataVo) {
        return preAuthorizeService.checkExistsOrder(existsDataVo);
    }

    @PostMapping("/access")
    @ApiOperation("订单是否存在以及是否存在数据权限")
    public BaseResult<?> checkBizAccess(@Validated @RequestBody BizAccessVo bizAccessVo, HttpServletRequest request) {
        return preAuthorizeService.checkBizAccess(bizAccessVo, request);
    }

    /**
     * 单据详情查看权限校验 按切换前用户校验
     * 指定用户在当前组织下作为直属主管 + 分属主管的所有下属
     *
     * @param batchAuthorizeVo 批量数据调整
     * @return true or false
     */
    @PostMapping("/operation")
    @ApiOperation("单据操作权限校验(无权限报错处理)")
    public BaseResult<Integer> checkOperation(@Validated @RequestBody BizOrderPreBatchAuthorizeVo batchAuthorizeVo) {
        return BaseResult.ofSuccess(preAuthorizeService.checkOperation(batchAuthorizeVo));
    }

    /**
     * 单据详情查看权限校验 按切换后的用户校验
     * 指定用户在当前组织下作为直属主管 + 分属主管的所有下属
     *
     * @param batchAuthorizeVo 批量数据调整
     * @return true or false
     */
    @PostMapping("/operation/withCurrentUser")
    @ApiOperation("单据操作权限校验(无权限报错处理)")
    public BaseResult<Integer> checkOperationWithCurrentUser(@Validated @RequestBody BizOrderPreBatchAuthorizeVo batchAuthorizeVo) {
        return BaseResult.ofSuccess(preAuthorizeService.checkOperationWithCurrentUser(batchAuthorizeVo));
    }

    /**
     * 单据详情查看权限校验
     * 指定用户在当前组织下作为直属主管下属
     *
     * @param batchAuthorizeVo 批量数据调整
     * @return true or false
     */
    @PostMapping("direction/operation")
    @ApiOperation("单据操作权限校验(无权限报错处理)")
    public BaseResult<Integer> checkDirectionLeaderOperation(@Validated @RequestBody BizOrderPreBatchAuthorizeVo batchAuthorizeVo) {
        return BaseResult.ofSuccess(preAuthorizeService.checkDirectionLeaderOperation(batchAuthorizeVo));
    }

    /**
     * 单据操作权限校验(仅以下人员可以进行操作)
     * <p>
     * 制单人的是自己的以及直属上级的
     * 协作人是自己的
     * 创建人是自己以及直属上级的
     * 源单制单人是自己的以及直属上级的
     */
    @PostMapping("/operation/order")
    @ApiOperation("单据操作权限校验(制单人、创建人、协作人)")
    public BaseResult<Object> checkOperationOrder(@Validated @RequestBody BizOrderOperationBatchAuthorizeVo batchAuthorizeVo) {
        return preAuthorizeService.checkOperationOrder(batchAuthorizeVo);
    }

    /**
     * 按当前用户校验单据操作权限校验(仅以下人员可以进行操作)  切换用户后按切换后的用户校验
     * <p>
     * 制单人的是自己的以及直属上级的
     * 协作人是自己的
     * 创建人是自己以及直属上级的
     * 源单制单人是自己的以及直属上级的
     */
    @PostMapping("/operation/order/withCurrentUser")
    @ApiOperation("按当前用户校验单据操作权限校验")
    public BaseResult<Object> checkOperationOrderWithCurrentUser(@Validated @RequestBody BizOrderOperationBatchAuthorizeVo batchAuthorizeVo) {
        return preAuthorizeService.checkOperationOrderWithCurrentUser(batchAuthorizeVo);
    }

    /**
     * 判断当前用户权限是否包含传入的人员
     *
     * @param authorizeVo 批量数据校验
     * @return true or false
     */
    @PostMapping("/current/contain")
    @ApiOperation("判断当前用户权限是否包含传入的人员")
    public BaseResult<Boolean> checkAuthContainCurrent(@RequestBody BizOrderPreBatchAuthorizeVo authorizeVo) {
        return BaseResult.ofSuccess(preAuthorizeService.checkAuthContainCurrent(authorizeVo));
    }
}
